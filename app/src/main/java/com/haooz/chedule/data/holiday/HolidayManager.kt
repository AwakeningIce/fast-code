package com.haooz.chedule.data.holiday

// 【fastcode 接缝】HolidayManager 数据层 shim —— 同名同签名（照搬 Nexio core 的常量与 API 面），
// 后端换 SharedPreferences。PreferenceSettingsScreen「节假日数据源」下拉照常工作（仅持久化取值）。

import com.haooz.chedule.data.storage.AppStorage

object HolidayManager {

    const val SOURCE_APIHUBS = "apihubs"
    const val SOURCE_HOLIDAY_CALENDAR = "holiday_calendar"
    const val DEFAULT_SOURCE = SOURCE_HOLIDAY_CALENDAR

    private val prefs = AppStorage.store("holiday_prefs")

    fun holidaySource(): String =
        prefs.getString("holiday_source", DEFAULT_SOURCE)

    fun setHolidaySource(source: String) {
        prefs.edit { putString("holiday_source", source) }
    }
}
