/** 偏好设置页面 - Screen */
package com.haooz.chedule.ui.activities

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.haooz.chedule.data.storage.AppStorage
import com.haooz.chedule.data.storage.getStringOrNull
import com.haooz.chedule.data.appearance.ThemeMode
import com.haooz.chedule.data.appearance.WallpaperStore
import com.haooz.chedule.i18n.PreferenceStr
import com.haooz.chedule.i18n.SchedStr
import com.haooz.chedule.ui.basic.OverlayDropdownMenu
import com.haooz.chedule.ui.components.CardExpand
import com.haooz.chedule.ui.components.text.material.Text as Text
import com.haooz.chedule.ui.screens.SliderItem
import com.haooz.chedule.ui.theme.KEY_MONET_COLOR
import com.haooz.chedule.ui.theme.LocalSystemDarkTheme
import com.haooz.chedule.ui.theme.isMonetColorAvailable
import com.haooz.chedule.ui.utils.AppMaterialSettings
import com.haooz.chedule.ui.utils.FeatureLog
import com.sunff.fastcode.R


import com.haooz.chedule.viewmodel.settingsViewModel
// 【fastcode 接缝】compose resources → Android drawable（同两张 PNG，像素一致）
import androidx.compose.ui.res.painterResource
// 壁纸选择（照抄 Nexio MainActivity：系统选图器 + 三级降采样解码）
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.DropdownDefaults
import top.yukonga.miuix.kmp.basic.DropdownEntry
import top.yukonga.miuix.kmp.basic.DropdownItem
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.layout.CollapsibleTopAppBarDefaults
import top.yukonga.miuix.kmp.layout.SharedScrollBehavior
import top.yukonga.miuix.kmp.layout.collapsibleTopInset
import top.yukonga.miuix.kmp.layout.isTabletWidth
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.basic.Switch
import com.haooz.softglass.shape.continuousBorder
import com.haooz.softglass.shape.continuousClip
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

@Composable
fun PreferenceSettingsScreen(
    scrollBehavior: SharedScrollBehavior? = null,
    liquidGlassBackdrop: com.haooz.softglass.backdrop.GlassBackdrop? = null,
    /** 是否已授予定位权限（Android 宿主注入权限检查；桌面/iOS 恒 false） */
    hasLocationPermission: () -> Boolean = { false },
    /** 清空天气缓存（Android 宿主注入；桌面/iOS 空实现） */
    onInvalidateWeatherCache: () -> Unit = {},
    /** 隐藏最近任务卡片（Android 专有能力；宿主注入） */
    onSetTaskExcludedFromRecents: (Boolean) -> Unit = {},
) {

    val themePrefs = remember { AppStorage.store("app_theme_prefs") }
    var themeMode by remember { mutableStateOf(themePrefs.getString("theme_mode", "system")) }
    var monetEnabled by remember { mutableStateOf(themePrefs.getBoolean(KEY_MONET_COLOR, false)) }
    // 自动（跟随系统）模式下，用系统当前主题决定高亮哪个色框
    val systemDark = LocalSystemDarkTheme.current ?: isSystemInDarkTheme()
    val effectiveDark = when (themeMode) {
        "dark" -> true
        "light" -> false
        else -> systemDark
    }

    // SettingsViewModel 已去掉 Application（提醒时刻算法抠进 :core 后不再需要 Context），统一走 viewModel() 进 ViewModelStore
    val settingsViewModel = settingsViewModel()
    val islandNotification by settingsViewModel.islandNotification.collectAsState()
    val reminderPrefs = remember { AppStorage.store("course_reminder_prefs") }
    // 默认值必须与 IslandNotificationHelper.DEFAULT_ISLAND_EXPAND_GLOW 保持一致
    var islandExpandGlowEnabled by remember {
        mutableStateOf(reminderPrefs.getBoolean("island_expand_glow_enabled", false))
    }
    val appPrefs = remember { AppStorage.store("app_preferences") }
    var hideBackground by remember {
        mutableStateOf(appPrefs.getBoolean("hide_background", false))
    }
    var hapticFeedbackEnabled by remember {
        mutableStateOf(
            appPrefs.getBoolean(com.haooz.chedule.ui.theme.KEY_HAPTIC_FEEDBACK, true)
        )
    }
    var appMaterialLevel by remember {
        mutableStateOf(
            appPrefs.getString(
                AppMaterialSettings.KEY_APP_MATERIAL,
                AppMaterialSettings.BALANCED
            )
        )
    }
    // 「真·渐进模糊」默认开；与档位同存 app_preferences，切换时同步全局状态
    var trueProgressiveBlurEnabled by remember {
        mutableStateOf(
            appPrefs.getBoolean(AppMaterialSettings.KEY_TRUE_PROGRESSIVE_BLUR, true)
        )
    }
    // 统一限制：模糊能力不可用（Android API < 31）一律锁进无材质档；桌面 / iOS 恒支持不锁
    val materialLocked = !com.haooz.softglass.platform.isRenderEffectSupported()
    val effectiveMaterialLevel = if (materialLocked) {
        AppMaterialSettings.NONE
    } else {
        appMaterialLevel
    }
    // 启动时同步到全局，后续材质效果直接读 AppMaterialSettings.level；
    // 渐进模糊开关也在这里兜一次（未调 load() 的入口靠它对齐）。
    LaunchedEffect(Unit) {
        AppMaterialSettings.apply(effectiveMaterialLevel)
        AppMaterialSettings.applyTrueProgressiveBlur(trueProgressiveBlurEnabled)
    }

    // ── 应用背景（照抄 Nexio 更改应用背景系列：壁纸 / 默认主题 / 壁纸亮度 / 壁纸模糊）──
    val context = androidx.compose.ui.platform.LocalContext.current
    val hasWallpaper = WallpaperStore.cached != null
    val scope = rememberCoroutineScope()
    // 相册选壁纸：系统选图器 + 三级降采样解码（照抄 Nexio MainActivity）
    val wallpaperPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val dm = context.resources.displayMetrics
            val bitmap = withContext(Dispatchers.IO) {
                decodeWallpaperSampled(context, uri, dm.widthPixels.toFloat(), dm.heightPixels.toFloat())
            }
            if (bitmap != null) {
                WallpaperStore.save(context, bitmap.asImageBitmap())
            }
        }
    }

    val isTablet = isTabletWidth()
    val tabletHorizontalPadding = if (isTablet) 20.dp else 16.dp
    // 液态玻璃效果的透明下拉颜色
    val liquidGlassDropdownColors = DropdownDefaults.dropdownColors(
        containerColor = Color.Transparent,
        selectedContainerColor = Color.Transparent,
    )

    // 有共享壁纸时页面透明叠上（照抄 Nexio useSharedWallpaper → containerColor = Transparent）
    Scaffold(
        topBar = {},
        containerColor = if (WallpaperStore.cached != null) Color.Transparent
        else MiuixTheme.colorScheme.surface,
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
        ) {
            val listState = rememberLazyListState()
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .overScrollVertical()
                    .scrollEndHaptic(
                        hapticFeedbackType = HapticFeedbackType.TextHandleMove
                    )
                    .collapsibleTopInset(scrollBehavior)
                    .then(
                        scrollBehavior?.let { Modifier.nestedScroll(it.nestedScrollConnection) } ?: Modifier
                    ),
                contentPadding = PaddingValues(
                    start = tabletHorizontalPadding,
                    end = tabletHorizontalPadding,
                    top = paddingValues.calculateTopPadding() + CollapsibleTopAppBarDefaults.CollapsedHeight,
                    bottom = 60.dp
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        ThemeSelectionBox(
                            label = PreferenceStr.lightMode(),
                            drawableRes = R.drawable.theme_preview_light,
                            selected = !effectiveDark,
                            onClick = onClick@ {
                                // 自动模式下点了与当前系统一致的框，保持自动
                                if (themeMode == "system" && !systemDark) return@onClick
                                themeMode = "light"
                                themePrefs.edit { putString("theme_mode", "light") }
                            },
                            modifier = Modifier.weight(1f)
                        )
                        ThemeSelectionBox(
                            label = PreferenceStr.darkMode(),
                            drawableRes = R.drawable.theme_preview_night,
                            selected = effectiveDark,
                            onClick = onClick@ {
                                // 自动模式下点了与当前系统一致的框，保持自动
                                if (themeMode == "system" && systemDark) return@onClick
                                themeMode = "dark"
                                themePrefs.edit { putString("theme_mode", "dark") }
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        insideMargin = PaddingValues(0.dp)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            SwitchPreference(
                                title = PreferenceStr.autoDarkMode(),
                                checked = themeMode == "system",
                                onCheckedChange = { on ->
                                    if (on) {
                                        themeMode = "system"
                                        themePrefs.edit { putString("theme_mode", "system") }
                                    } else {
                                        themeMode = "light"
                                        themePrefs.edit { putString("theme_mode", "light") }
                                    }
                                }
                            )
                            SwitchPreference(
                                title = PreferenceStr.monetColor(),
                                summary = if (isMonetColorAvailable()) {
                                    PreferenceStr.monetColorSummary()
                                } else {
                                    PreferenceStr.monetColorUnavailable()
                                },
                                checked = monetEnabled && isMonetColorAvailable(),
                                enabled = isMonetColorAvailable(),
                                onCheckedChange = {
                                    monetEnabled = it
                                    themePrefs.edit { putBoolean(KEY_MONET_COLOR, it) }
                                }
                            )
                        }
                    }
                }
                // 材质卡片：档位行在平台锁定时隐藏，真·渐进模糊与岛光开关按各自条件显示
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        insideMargin = PaddingValues(0.dp)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            // 平台锁定档位时不给切换入口（鸿蒙：玻璃能力固定）
                            if (AppMaterialSettings.lockedLevel == null) {
                                val appMaterialEntry = DropdownEntry(
                                    items = (if (materialLocked) {
                                        // 锁定态只留无材质一项，其余档位点不到
                                        listOf(
                                            AppMaterialSettings.NONE to
                                                AppMaterialSettings.labelOf(AppMaterialSettings.NONE)
                                        )
                                    } else {
                                        AppMaterialSettings.entries
                                    }).map { (value, label) ->
                                        DropdownItem(
                                            text = label,
                                            selected = effectiveMaterialLevel == value,
                                            onClick = {
                                                FeatureLog.preference("app_material=$value")
                                                appMaterialLevel = value
                                                AppMaterialSettings.apply(value)
                                                appPrefs.edit {
                                                    putString(AppMaterialSettings.KEY_APP_MATERIAL, value)
                                                }
                                            }
                                        )
                                    }
                                )
                                OverlayDropdownMenu(
                                    title = PreferenceStr.appMaterialEffect(),
                                    // summary 为空时自动显示当前选中档位；锁定态给出原因
                                    summary = if (materialLocked) PreferenceStr.materialLockedSummary() else null,
                                    entry = appMaterialEntry,
                                    collapseOnSelection = true,
                                    liquidGlassBackdrop = liquidGlassBackdrop,
                                    dropdownColors = liquidGlassDropdownColors,
                                )
                            }
                            // 与「应用材质效果」同一张卡片：默认开启，无材质档（含能力锁定）时禁用
                            SwitchPreference(
                                title = PreferenceStr.trueProgressiveBlur(),
                                summary = if (effectiveMaterialLevel == AppMaterialSettings.NONE) {
                                    PreferenceStr.trueProgressiveBlurDisabled()
                                } else { null },
                                checked = trueProgressiveBlurEnabled,
                                enabled = effectiveMaterialLevel != AppMaterialSettings.NONE,
                                onCheckedChange = { enabled ->
                                    FeatureLog.preference("true_progressive_blur=$enabled")
                                    trueProgressiveBlurEnabled = enabled
                                    AppMaterialSettings.applyTrueProgressiveBlur(enabled)
                                    appPrefs.edit {
                                        putBoolean(AppMaterialSettings.KEY_TRUE_PROGRESSIVE_BLUR, enabled)
                                    }
                                }
                            )
                            CardExpand(visible = islandNotification) {
                                SwitchPreference(
                                    title = PreferenceStr.superIslandGlow(),
                                    summary = PreferenceStr.superIslandGlowSummary(),
                                    checked = islandExpandGlowEnabled,
                                    onCheckedChange = {
                                        islandExpandGlowEnabled = it
                                        reminderPrefs.edit { putBoolean("island_expand_glow_enabled", it) }
                                    }
                                )
                            }
                        }
                    }
                }

                // ── 应用背景：照抄 Nexio 更改应用背景系列（壁纸 / 默认主题 / 壁纸亮度 / 壁纸模糊）──
                item {
                    SmallTitle(
                        text = SchedStr.appBackground(),
                    )
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        insideMargin = PaddingValues(0.dp)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            // 壁纸行：Nexio 工具栏按钮语义 —— 无壁纸=更改壁纸（选图），有壁纸=清除壁纸
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        if (hasWallpaper) {
                                            WallpaperStore.clear(context)
                                        } else {
                                            wallpaperPicker.launch(
                                                PickVisualMediaRequest(
                                                    ActivityResultContracts.PickVisualMedia.ImageOnly
                                                )
                                            )
                                        }
                                    }
                                    .padding(start = 16.dp, end = 13.dp, top = 14.dp, bottom = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = if (hasWallpaper) SchedStr.clearWallpaper() else SchedStr.changeWallpaper(),
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = if (hasWallpaper) Color(0xFFE53935)
                                    else MiuixTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            // 默认主题：ThemeMode 下拉（跟随壁纸/跟随应用/浅色/深色）；无壁纸时禁用，固定显示「跟随应用」
                            val themeModeEntry = if (hasWallpaper) {
                                DropdownEntry(
                                    items = ThemeMode.entries.map { mode ->
                                        DropdownItem(
                                            text = mode.label,
                                            selected = WallpaperStore.themeMode == mode,
                                            onClick = {
                                                FeatureLog.preference("schedule_theme_mode=${mode.prefsValue}")
                                                WallpaperStore.saveThemeMode(mode)
                                            }
                                        )
                                    }
                                )
                            } else {
                                DropdownEntry(
                                    items = listOf(
                                        DropdownItem(
                                            text = SchedStr.followApp(),
                                            selected = true,
                                            onClick = {}
                                        )
                                    )
                                )
                            }
                            OverlayDropdownMenu(
                                title = SchedStr.defaultTheme(),
                                entry = themeModeEntry,
                                collapseOnSelection = true,
                                enabled = hasWallpaper,
                                liquidGlassBackdrop = liquidGlassBackdrop,
                                dropdownColors = liquidGlassDropdownColors,
                            )
                            // 壁纸亮度（-50~+50，整数吸附；显示带符号）
                            SliderItem(
                                label = SchedStr.wallpaperBrightness(),
                                value = WallpaperStore.wallpaperBrightness,
                                valueRange = -50f..50f,
                                keyPoints = listOf(0f),
                                enabled = hasWallpaper,
                                onValueChange = { WallpaperStore.saveBrightness(it) },
                                quantize = { it.roundToInt().toFloat() },
                                displayValue = { v ->
                                    v.roundToInt().let { n -> if (n > 0) "+$n" else n.toString() }
                                },
                                parseInput = { it.toFloatOrNull()?.coerceIn(-50f, 50f) },
                            )
                            // 壁纸模糊
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = SchedStr.wallpaperBlur(),
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 17.sp,
                                    color = if (hasWallpaper) MiuixTheme.colorScheme.onSurface
                                    else MiuixTheme.colorScheme.onSurface.copy(alpha = 0.4f),
                                )
                                Switch(
                                    checked = WallpaperStore.wallpaperBlur && hasWallpaper,
                                    enabled = hasWallpaper,
                                    onCheckedChange = { if (hasWallpaper) WallpaperStore.saveBlur(it) },
                                )
                            }
                        }
                    }
                }

                item {
                    SmallTitle(
                        text = PreferenceStr.appSettings(),
                    )
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        insideMargin = PaddingValues(0.dp)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            SwitchPreference(
                                title = PreferenceStr.hapticFeedback(),
                                summary = PreferenceStr.hapticFeedbackSummary(),
                                checked = hapticFeedbackEnabled,
                                onCheckedChange = {
                                    hapticFeedbackEnabled = it
                                    appPrefs.edit {
                                        putBoolean(
                                            com.haooz.chedule.ui.theme.KEY_HAPTIC_FEEDBACK,
                                            it
                                        )
                                    }
                                }
                            )
                            SwitchPreference(
                                title = PreferenceStr.hideFromRecents(),
                                summary = PreferenceStr.hideFromRecentsSummary(),
                                checked = hideBackground,
                                onCheckedChange = {
                                    hideBackground = it
                                    appPrefs.edit { putBoolean("hide_background", it) }
                                    onSetTaskExcludedFromRecents(it)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

/** 深浅色选择框：内嵌图片，点击手动切换 */
@Composable
private fun ThemeSelectionBox(
    label: String,
    drawableRes: Int,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // 选中态：沿图片外圈空出 6dp，绘制一圈蓝色描边（G2 超椭圆圆角）
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .continuousBorder(
                    width = 3.dp,
                    color = if (selected) MiuixTheme.colorScheme.primary else Color.Transparent,
                    cornerRadius = 26.dp
                )
                .padding(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .continuousClip(20.dp)
            ) {
                Image(
                    painter = painterResource(drawableRes),
                    contentDescription = label,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = label,
            color = if (selected) MiuixTheme.colorScheme.primary
            else MiuixTheme.colorScheme.onSurfaceSecondary,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center
        )
    }
}

// ── 壁纸解码（照抄 Nexio androidApp/MainActivity.kt 的 decodeWallpaperSampled）──
// 三级降采样：1) URI 直接解码 2) ImageDecoder（HEIC/云图，API 28+）3) 复制缓存再解码。
private fun decodeWallpaperSampled(
    context: android.content.Context,
    uri: android.net.Uri,
    screenWPx: Float,
    screenHPx: Float,
): android.graphics.Bitmap? {
    val targetW = screenWPx.toInt().coerceAtLeast(1)
    val targetH = screenHPx.toInt().coerceAtLeast(1)

    fun sampleSizeFromBounds(outW: Int, outH: Int): Int {
        var sample = 1
        while ((outW / 2 / sample) >= targetW && (outH / 2 / sample) >= targetH) {
            sample *= 2
        }
        return sample
    }

    fun downscaleIfNeeded(decoded: android.graphics.Bitmap?): android.graphics.Bitmap? {
        decoded ?: return null
        if (decoded.width <= 0 || decoded.height <= 0) return null
        // cover：按「缩后仍覆盖屏幕」的倍率缩（max）。用 fit（min）会把横图砍到屏宽以内，
        // 显示侧再放大更糊（Nexio 原注释，语义保留）。
        val cover = maxOf(
            targetW / decoded.width.toFloat(),
            targetH / decoded.height.toFloat(),
        )
        if (cover >= 1f) return decoded
        val scaled = android.graphics.Bitmap.createScaledBitmap(
            decoded,
            (decoded.width * cover).toInt().coerceAtLeast(1),
            (decoded.height * cover).toInt().coerceAtLeast(1),
            true,
        )
        if (scaled !== decoded) decoded.recycle()
        return scaled
    }

    // 1) 直接 URI 解码
    try {
        val bounds = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            android.graphics.BitmapFactory.decodeStream(stream, null, bounds)
        }
        if (bounds.outWidth > 0 && bounds.outHeight > 0) {
            val sampleOpts = android.graphics.BitmapFactory.Options().apply {
                inSampleSize = sampleSizeFromBounds(bounds.outWidth, bounds.outHeight)
            }
            val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
                android.graphics.BitmapFactory.decodeStream(stream, null, sampleOpts)
            }
            downscaleIfNeeded(decoded)?.let { return it }
        }
    } catch (_: Exception) { }

    // 2) ImageDecoder（HEIC/部分云图更稳，API 28+）
    if (android.os.Build.VERSION.SDK_INT >= 28) {
        try {
            val decoded = android.graphics.ImageDecoder.decodeBitmap(
                android.graphics.ImageDecoder.createSource(context.contentResolver, uri)
            ) { decoder, _, _ ->
                decoder.allocator = android.graphics.ImageDecoder.ALLOCATOR_SOFTWARE
            }
            downscaleIfNeeded(decoded)?.let { return it }
        } catch (_: Exception) { }
    }

    // 3) 复制到缓存再解码：规避 content URI 只能读一次 / 权限瞬时失效
    val cacheFile = java.io.File(context.cacheDir, "wallpaper_pick_${System.currentTimeMillis()}.img")
    try {
        val copied = context.contentResolver.openInputStream(uri)?.use { input ->
            cacheFile.outputStream().use { output -> input.copyTo(output) }
            true
        } == true
        if (copied && cacheFile.exists() && cacheFile.length() > 0) {
            val bounds = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
            android.graphics.BitmapFactory.decodeFile(cacheFile.absolutePath, bounds)
            if (bounds.outWidth > 0 && bounds.outHeight > 0) {
                val sampleOpts = android.graphics.BitmapFactory.Options().apply {
                    inSampleSize = sampleSizeFromBounds(bounds.outWidth, bounds.outHeight)
                }
                val decoded = android.graphics.BitmapFactory.decodeFile(cacheFile.absolutePath, sampleOpts)
                downscaleIfNeeded(decoded)?.let { return it }
            }
        }
    } catch (_: Exception) { } finally {
        cacheFile.delete()
    }
    return null
}
