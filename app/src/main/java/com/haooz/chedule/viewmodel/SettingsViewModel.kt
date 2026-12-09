package com.haooz.chedule.viewmodel

// 【fastcode 接缝】settingsViewModel 数据层 shim —— 同名同签名（照搬 Nexio SettingsViewModel 的 API 面）。
// - defaultHomepage：SharedPreferences 持久化（app_preferences/default_homepage）
// - islandNotification：恒 false（取件快码无小米超级岛）→ PreferenceSettingsScreen 的岛光行
//   按 Nexio 原逻辑（CardExpand visible=islandNotification）自动隐藏，UI 行为与 Nexio 一致。

import com.haooz.chedule.data.storage.AppStorage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class SettingsViewModel internal constructor() {

    private val appPrefs = AppStorage.store("app_preferences")

    private val _defaultHomepage = MutableStateFlow(
        appPrefs.getString("default_homepage", "今日")
    )
    val defaultHomepage: StateFlow<String> = _defaultHomepage.asStateFlow()

    private val _islandNotification = MutableStateFlow(false)
    val islandNotification: StateFlow<Boolean> = _islandNotification.asStateFlow()

    fun setDefaultHomepage(homepage: String) {
        _defaultHomepage.value = homepage
        appPrefs.edit { putString("default_homepage", homepage) }
    }
}

private val settingsViewModelInstance: SettingsViewModel by lazy { SettingsViewModel() }

/** 与 Nexio `expect fun settingsViewModel()` 同签名（Nexio androidMain 走 viewModel() 进 ViewModelStore）。 */
fun settingsViewModel(): SettingsViewModel = settingsViewModelInstance
