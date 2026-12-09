package com.haooz.chedule.data.appearance

// 应用背景壁纸存储 —— 照搬自 Nexio ui-shared/data/WallpaperStore.kt + androidApp/data/ScheduleAppearance.kt
// （Android 单端简化：后端接口折叠为 Android 实现，亮度测光逐字保留）。
// 文件名 appearance_wallpaper.webp 为数据契约，勿改。

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toPixelMap
import com.haooz.chedule.data.storage.AppStorage
import com.haooz.chedule.data.storage.getStringOrNull
import java.io.ByteArrayOutputStream
import java.io.File

object WallpaperStore {

    /** 壁纸文件名；数据兼容契约，勿改。 */
    const val FILE_NAME = "appearance_wallpaper.webp"

    /** 测光网格边长（16×16）。 */
    private const val GRID = 16

    /** 亮度/模糊/测光持久化键（app_preferences）。 */
    private const val KEY_BRIGHTNESS = "wallpaper_brightness"
    private const val KEY_BLUR = "wallpaper_blur"
    private const val KEY_IS_LIGHT = "wallpaper_is_light"

    /** 当前壁纸；null = 无壁纸。Compose 可观察。 */
    var cached: ImageBitmap? by mutableStateOf(null)
        private set

    /** 壁纸亮度（-50~+50）。 */
    var wallpaperBrightness: Float by mutableFloatStateOf(0f)
        private set

    /** 壁纸模糊开关。 */
    var wallpaperBlur: Boolean by mutableStateOf(false)
        private set

    /** 壁纸测光结果（true=亮图）；null = 未测光/无壁纸。 */
    var wallpaperIsLight: Boolean? by mutableStateOf(null)
        private set

    /**
     * 「默认主题」档位（ThemeMode）。与全局应用主题隔离（键见 ThemeMode.SCHEDULE_THEME_MODE_KEY，
     * 落盘契约与 Nexio ThemeUtils.load/saveScheduleThemeMode 同一键）。
     */
    var themeMode: ThemeMode by mutableStateOf(ThemeMode.FOLLOW_WALLPAPER)
        private set

    private fun file(context: Context): File = File(context.filesDir, FILE_NAME)

    private fun prefs() = AppStorage.store("app_preferences")

    /** 启动时同步加载：壁纸文件 + 参数。 */
    fun init(context: Context) {
        prefs().let { p ->
            wallpaperBrightness = p.getFloat(KEY_BRIGHTNESS, 0f)
            wallpaperBlur = p.getBoolean(KEY_BLUR, false)
            wallpaperIsLight = when (p.getString(KEY_IS_LIGHT, "")) {
                "true" -> true
                "false" -> false
                else -> null
            }
        }
        themeMode = ThemeMode.fromPrefsValue(
            AppStorage.store("app_theme_prefs")
                .getStringOrNull(ThemeMode.SCHEDULE_THEME_MODE_KEY)
        )
        val f = file(context)
        if (!f.exists()) {
            cached = null
            return
        }
        cached = runCatching {
            val opts = BitmapFactory.Options().apply { inPreferredConfig = Bitmap.Config.ARGB_8888 }
            BitmapFactory.decodeFile(f.absolutePath, opts)?.asImageBitmap()
        }.getOrNull()
        // 旧值缺失时补测一次
        if (cached != null && wallpaperIsLight == null) {
            wallpaperIsLight = measureLightness(cached)
            persistIsLight()
        }
    }

    /** 保存壁纸（cover 到屏幕后编码 webp80 落盘），成功返回 true。 */
    fun save(context: Context, image: ImageBitmap): Boolean {
        return try {
            val src = image.asAndroidBitmap()
            val (targetW, targetH) = saveTargetSize(context, src.width, src.height)
            val scaled = if (targetW == src.width && targetH == src.height) {
                src
            } else {
                android.graphics.Bitmap.createScaledBitmap(src, targetW, targetH, true)
            }
            val bytes = ByteArrayOutputStream().use { out ->
                scaled.compress(android.graphics.Bitmap.CompressFormat.WEBP, 80, out)
                out.toByteArray()
            }
            file(context).writeBytes(bytes)
            cached = scaled.asImageBitmap()
            wallpaperIsLight = measureLightness(cached)
            persistIsLight()
            true
        } catch (_: Exception) {
            false
        }
    }

    /** 删磁盘文件并清内存态（持久化清除）。 */
    fun clear(context: Context) {
        cached = null
        wallpaperIsLight = null
        persistIsLight()
        try {
            file(context).delete()
        } catch (_: Exception) {
            // 删除失败不影响内存态已清
        }
    }

    fun saveBrightness(value: Float) {
        wallpaperBrightness = value
        prefs().edit { putFloat(KEY_BRIGHTNESS, value) }
    }

    fun saveBlur(enabled: Boolean) {
        wallpaperBlur = enabled
        prefs().edit { putBoolean(KEY_BLUR, enabled) }
    }

    fun saveThemeMode(mode: ThemeMode) {
        themeMode = mode
        AppStorage.store("app_theme_prefs").edit {
            putString(ThemeMode.SCHEDULE_THEME_MODE_KEY, mode.prefsValue)
        }
    }

    private fun persistIsLight() {
        prefs().edit {
            when (val v = wallpaperIsLight) {
                true -> putString(KEY_IS_LIGHT, "true")
                false -> putString(KEY_IS_LIGHT, "false")
                null -> putString(KEY_IS_LIGHT, "")
            }
        }
    }

    /**
     * 保存尺寸策略（照搬 WallpaperBackend.saveTargetSize）：cover 到当前屏幕，
     * 只缩不扩，长边封顶 2×屏幕长边。
     */
    private fun saveTargetSize(context: Context, width: Int, height: Int): Pair<Int, Int> {
        if (width <= 0 || height <= 0) return width to height
        val dm = context.resources.displayMetrics
        val targetW = dm.widthPixels
        val targetH = dm.heightPixels
        val cover = maxOf(
            targetW / width.toFloat(),
            targetH / height.toFloat()
        )
        if (cover > 1f) return width to height
        val maxLong = 2 * maxOf(targetW, targetH)
        val longSide = maxOf(width, height)
        if (longSide <= maxLong) return width to height
        val s = maxLong / longSide.toFloat()
        return (width * s).toInt().coerceAtLeast(1) to (height * s).toInt().coerceAtLeast(1)
    }

    /**
     * 16×16 网格**感知加权平均亮度**（0.299R + 0.587G + 0.114B），阈值 128。
     * ⚠ 与 Nexio 侧一致 —— 阈值改了会让「跟随壁纸」的主题在临界图上翻转。
     *
     * @return null = 无壁纸或尺寸非法（调用方按「未测光」处理）
     */
    fun measureLightness(image: ImageBitmap?): Boolean? {
        if (image == null || image.width <= 0 || image.height <= 0) return null
        return try {
            val pixels = image.toPixelMap()
            var sum = 0.0
            for (x in 0 until GRID) {
                for (y in 0 until GRID) {
                    // 网格中心点采样，等比映射到原图坐标
                    val px = ((x + 0.5f) / GRID * image.width).toInt()
                        .coerceIn(0, image.width - 1)
                    val py = ((y + 0.5f) / GRID * image.height).toInt()
                        .coerceIn(0, image.height - 1)
                    // PixelMap 返回 Color（分量 0f~1f），不是打包的 Int
                    val c = pixels[px, py]
                    val r = c.red * 255f
                    val g = c.green * 255f
                    val b = c.blue * 255f
                    sum += 0.299 * r + 0.587 * g + 0.114 * b
                }
            }
            (sum / (GRID * GRID)) >= 128
        } catch (_: Exception) {
            null
        }
    }
}
