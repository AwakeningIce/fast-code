package com.haooz.chedule.data.appearance

import com.haooz.chedule.data.platform.DisplayLang

// ── 课表页主题枚举：照搬自 Nexio core（AppearanceConfig.kt 的 ThemeMode） ──

/**
 * 课表外观自定义页「默认主题」下拉的取值。
 *
 * ⚠ 与全局应用主题（`app_theme_prefs` 的 `theme_mode`，system/light/dark）**刻意隔离**：
 * 这里只决定今日页 / 课程表页跟随谁，全局开关不受影响 —— 所以 [FOLLOW_APP] 的 prefsValue
 * 复用了 "system" 字面量，但落在 [SCHEDULE_THEME_MODE_KEY] 这个不同的键上。
 *
 * ⚠ 落盘只走 [prefsValue]（数据键，勿本地化）；[label] 是展示名，随应用语言。
 */
enum class ThemeMode(val prefsValue: String) {
    FOLLOW_WALLPAPER("follow_wallpaper"),
    FOLLOW_APP("system"),
    LIGHT("light"),
    DARK("dark");

    val label: String
        get() = when (this) {
            FOLLOW_WALLPAPER -> if (DisplayLang.isZh) "跟随壁纸" else "Follow Wallpaper"
            FOLLOW_APP -> if (DisplayLang.isZh) "跟随应用" else "Follow App"
            LIGHT -> if (DisplayLang.isZh) "浅色模式" else "Light Mode"
            DARK -> if (DisplayLang.isZh) "深色模式" else "Dark Mode"
        }

    companion object {
        /** 课表页主题专用 key，与全局主题开关隔离（见 [ThemeMode]） */
        const val SCHEDULE_THEME_MODE_KEY = "schedule_theme_mode"

        fun fromPrefsValue(value: String?): ThemeMode =
            entries.find { it.prefsValue == value } ?: FOLLOW_WALLPAPER
    }
}
