package com.haooz.chedule.i18n

// 导航栏文案 —— 与 Nexio ChromeStr 同名同签名（照搬其取值）。
// fastcode 页签映射：今日→首页、课程表→设置（见 UI_REDESIGN.md v3 的底栏映射表）。

object ChromeStr {
    val schedule = L("设置", "Settings")
    val shiftSchedule = L("首页", "Home")
    // Nexio ChromeStr.appPreferences 原值：应用个性化（底栏第二页签）
    val appPreferences = L("应用个性化", "Personalization")
    // 底栏页签短标签（顶栏标题仍用 appPreferences）
    val appPreferencesTab = L("个性化", "Personalization")
}
