package com.sunff.fastcode

import android.os.Build

/**
 * 机型 / 系统识别与返回动画策略。
 * HyperOS 会写系统属性 ro.mi.os.version.name（MIUI 时代只有 ro.miui.ui.version.name），
 * 用它的存在性区分 HyperOS 与其它系统。
 */
object DeviceProfile {

    private const val KEY_HYPER_OS = "ro.mi.os.version.name"
    private const val KEY_MIUI = "ro.miui.ui.version.name"

    private val manufacturer: String = Build.MANUFACTURER.orEmpty()
    private val brand: String = Build.BRAND.orEmpty()

    val isXiaomi: Boolean = listOf(manufacturer, brand).any { value ->
        val v = value.lowercase()
        v.contains("xiaomi") || v.contains("redmi") || v.contains("poco")
    }

    private val hyperOsVersion: String? = systemProperty(KEY_HYPER_OS)
    private val miuiVersion: String? = systemProperty(KEY_MIUI)

    val isHyperOs: Boolean = isXiaomi && !hyperOsVersion.isNullOrBlank()
    val isMiui: Boolean = isXiaomi && !isHyperOs && !miuiVersion.isNullOrBlank()

    /** 系统栏显示的内容：只写系统版本号，不写机型。 */
    val osVersionLabel: String
        get() = when {
            isHyperOs -> "HyperOS " + hyperOsVersion
            isMiui -> "MIUI " + miuiVersion
            else -> "Android " + Build.VERSION.RELEASE
        }

    /** 小米设备（HyperOS / MIUI）完全交给系统自己的返回动画。 */
    val useSystemBack: Boolean get() = isXiaomi

    /** 非小米 + Android 14 及以上：用系统预测性返回，能拿到真实手势进度。 */
    val usePredictiveBack: Boolean get() = !isXiaomi && Build.VERSION.SDK_INT >= 34

    /** 非小米 + Android 13 及以下：系统没有预测性返回进度，改用自建边缘滑动返回。 */
    val useSwipeBack: Boolean get() = !isXiaomi && Build.VERSION.SDK_INT < 34

    private fun systemProperty(key: String): String? = try {
        val clazz = Class.forName("android.os.SystemProperties")
        val get = clazz.getMethod("get", String::class.java)
        (get.invoke(null, key) as? String)?.trim()?.takeIf { it.isNotEmpty() }
    } catch (t: Throwable) {
        null
    }
}
