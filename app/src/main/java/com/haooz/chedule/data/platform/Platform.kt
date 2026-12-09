package com.haooz.chedule.data.platform

import android.os.Build
import kotlin.concurrent.Volatile

/**
 * core 层显示文案的语言镜像 —— 照搬自 Nexio core（DisplayLang.kt）。
 * 默认 true（中文）：未初始化时输出与历史行为逐字一致。
 */
object DisplayLang {
    @Volatile
    var isZh: Boolean = true
}

/** core 层的最小双语取词，语义等同 `L(zh, en)`。 */
fun displayText(zh: String, en: String): String = if (DisplayLang.isZh) zh else en

/**
 * 设备与系统信息 —— 照搬自 Nexio core（Platform.kt / Platform.android.kt）。
 * fastcode 为纯 Android，直接给具体实现（无 expect/actual）。
 */
data class DeviceInfo(
    val model: String,
    val brand: String,
    val manufacturer: String,
    val osVersion: String,
    /** Android 的 `Build.VERSION.SDK_INT`；非 Android 平台为 0 */
    val sdkLevel: Int,
)

fun currentDeviceInfo(): DeviceInfo = DeviceInfo(
    model = Build.MODEL,
    brand = Build.BRAND,
    manufacturer = Build.MANUFACTURER,
    osVersion = Build.VERSION.RELEASE,
    sdkLevel = Build.VERSION.SDK_INT,
)
