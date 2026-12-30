package com.sunff.fastcode

// FastDE 设置页 —— 严格按 NEXIOUI_SOFTGLASS_UI_GUIDE.md 模板二「我的 / 设置总入口页」
// 与模板四「外观与视觉预览」构建，控件全部来自 third_party/NexioUI-main（只读复合构建）。
//
// - 主入口：大标题「我的」+ 纯 NexioUI SearchBar（无 SoftGlass 玻璃采样）+ 分组 Card +
//   32.dp 彩色 G2 图标底块 ArrowPreference，图标全部取 NexioIcons 自带矢量，风格统一。
// - 二级页：外观与玻璃材质（4）/ 通用偏好（6）/ 关于与声明（7）；入口排序沿用独立叠加层（3）。
// - 卡片内不使用分隔线；不透明 surface 底色，设置体系绝不透出壁纸。

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.haooz.nexioui.arrowpreference.ArrowPreference
import com.haooz.nexioui.card.Card
import com.haooz.nexioui.cardexpand.cardContentSize
import com.haooz.nexioui.dropdown.DropdownEntry
import com.haooz.nexioui.dropdown.DropdownItem
import com.haooz.nexioui.dropdown.OptionDropdownMenu
import com.haooz.nexioui.icon.NexioIcons
import com.haooz.nexioui.icon.basic.Close
import com.haooz.nexioui.scaffold.Scaffold
import com.haooz.nexioui.scrolledge.scrollEdge
import com.haooz.nexioui.scrollhaptic.scrollEndHaptic
import com.haooz.nexioui.searchbar.InputField
import com.haooz.nexioui.searchbar.SearchBar
import com.haooz.nexioui.smalltitle.SmallTitle
import com.haooz.nexioui.switchpreference.SwitchPreference
import com.haooz.nexioui.text.NexioText
import com.haooz.nexioui.theme.NexioTheme
import com.haooz.nexioui.topappbar.CollapsibleTopAppBarDefaults
import com.haooz.nexioui.topappbar.SharedScrollBehavior
import com.haooz.nexioui.topappbar.collapsibleTopInset
import com.haooz.nexioui.topappbar.topBarContentTopPadding
import com.haooz.softglass.shape.continuousBackground
import com.haooz.softglass.shape.continuousBorder
import com.haooz.softglass.shape.continuousClip
import com.haooz.chedule.data.storage.AppStorage
import com.haooz.chedule.i18n.PreferenceStr
import com.haooz.chedule.ui.theme.KEY_MONET_COLOR
import com.haooz.chedule.ui.theme.LocalSystemDarkTheme
import com.haooz.chedule.ui.theme.isMonetColorAvailable
import com.haooz.chedule.ui.utils.AppMaterialSettings
import com.haooz.chedule.ui.utils.FeatureLog

// ── 二级页路由（与 MainActivity 叠加栈一致）──
const val ROUTE_SORTING = 3
const val ROUTE_APPEARANCE = 4
const val ROUTE_GENERAL = 6
const val ROUTE_ABOUT = 7

@Immutable
private data class FastDESettingEntry(
    val title: String,
    val keywords: String,
    @DrawableRes val iconRes: Int,
    val trailingText: String? = null,
    val group: Int = 0,
    val route: Int,
)

@Composable
fun SettingsScreen(
    settingsScrollBehavior: SharedScrollBehavior? = null,
    bottomInset: Dp = 96.dp,
    onOpenRoute: (Int) -> Unit = {},
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val versionName = remember(context) {
        @Suppress("DEPRECATION")
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }
            .getOrNull() ?: ""
    }

    val themePrefs = remember { AppStorage.store("app_theme_prefs") }
    val themeMode by remember { mutableStateOf(themePrefs.getString("theme_mode", "system")) }
    val systemDark = LocalSystemDarkTheme.current ?: isSystemInDarkTheme()
    val effectiveDark = when (themeMode) {
        "dark" -> true
        "light" -> false
        else -> systemDark
    }
    val appPrefs = remember { AppStorage.store("app_preferences") }
    val appMaterialLevel by remember {
        mutableStateOf(
            appPrefs.getString(
                AppMaterialSettings.KEY_APP_MATERIAL,
                AppMaterialSettings.BALANCED,
            )
        )
    }

    NexioTheme(isDark = effectiveDark) {
        val scheme = NexioTheme.colorScheme
        var searchQuery by remember { mutableStateOf("") }
        var searchExpanded by remember { mutableStateOf(false) }
        val listState = rememberLazyListState()

        val materialLabel = remember(appMaterialLevel) { AppMaterialSettings.labelOf(appMaterialLevel) }
        val entries = remember(materialLabel, versionName) {
            listOf(
                FastDESettingEntry(
                    title = "外观与玻璃材质",
                    keywords = "外观 材质 玻璃 柔光 液态 磨砂 深浅 深色 浅色 主题 颜色 取色",
                    iconRes = R.drawable.ic_fd_appearance,
                    trailingText = materialLabel,
                    group = 0,
                    route = ROUTE_APPEARANCE,
                ),
                FastDESettingEntry(
                    title = "入口排序",
                    keywords = "排序 入口 顺序 首页 拖拽",
                    iconRes = R.drawable.ic_fd_sort,
                    group = 0,
                    route = ROUTE_SORTING,
                ),
                FastDESettingEntry(
                    title = "通用偏好",
                    keywords = "偏好 触感 震动 反馈 后台 隐藏 多任务",
                    iconRes = R.drawable.ic_fd_general,
                    trailingText = "标准",
                    group = 0,
                    route = ROUTE_GENERAL,
                ),
                FastDESettingEntry(
                    title = "关于 FastDE",
                    keywords = "关于 版本 作者 系统",
                    iconRes = R.drawable.ic_fd_about,
                    trailingText = versionName,
                    group = 1,
                    route = ROUTE_ABOUT,
                ),
                FastDESettingEntry(
                    title = "隐私与声明",
                    keywords = "隐私 声明 免责 权限 数据 安全",
                    iconRes = R.drawable.ic_fd_privacy,
                    group = 1,
                    route = ROUTE_ABOUT,
                ),
            )
        }

        val searchHits = remember(searchQuery, entries) {
            val q = searchQuery.trim()
            if (q.isEmpty()) emptyList()
            else entries.filter {
                it.title.contains(q, ignoreCase = true) ||
                    it.keywords.contains(q, ignoreCase = true) ||
                    "FastDE $it.title".contains(q, ignoreCase = true)
            }
        }

        LaunchedEffect(searchExpanded) {
            if (searchExpanded) listState.animateScrollToItem(0)
        }

        // 与 GLAZE meTopPadding 一致：状态栏 + 折叠顶栏高 + 8dp + 8dp；
        // 大标题展开的额外高度由 collapsibleTopInset 在 layout 期无重组补齐。
        val statusBarTop = WindowInsets.systemBars
            .only(WindowInsetsSides.Top)
            .asPaddingValues()
            .calculateTopPadding()

        Scaffold(
            topBar = {},
            containerColor = scheme.surface,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
        ) { paddingValues ->
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .background(scheme.surface)
                    .then(
                        settingsScrollBehavior?.let {
                            Modifier
                                .collapsibleTopInset(it)
                                .nestedScroll(it.nestedScrollConnection)
                                .scrollEdge(listState, it)
                        } ?: Modifier
                    )
                    .scrollEndHaptic(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = paddingValues.calculateTopPadding() + statusBarTop +
                        CollapsibleTopAppBarDefaults.CollapsedHeight + 8.dp + 8.dp,
                    bottom = bottomInset,
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item(key = "me_search_bar") {
                    SearchBar(
                        inputField = {
                            InputField(
                                query = searchQuery,
                                onQueryChange = { searchQuery = it },
                                onSearch = {},
                                expanded = searchExpanded,
                                onExpandedChange = { searchExpanded = it },
                                label = "搜索设置项",
                                backdropAlpha = 0f,
                            )
                        },
                        expanded = searchExpanded,
                        onExpandedChange = { searchExpanded = it },
                        actionIcon = NexioIcons.Basic.Close,
                        onActionClick = {
                            searchExpanded = false
                            searchQuery = ""
                        },
                        backdropAlpha = 0f,
                        insideMargin = DpSize(0.dp, 6.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {}
                }

                if (searchExpanded) {
                    item(key = "me_search_results") {
                        AnimatedVisibility(
                            visible = searchExpanded,
                            enter = fadeIn(),
                            exit = fadeOut(),
                        ) {
                            if (searchQuery.isBlank()) {
                                Box(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 40.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    NexioText(
                                        text = "输入设置项名称或关键词",
                                        style = NexioTheme.textStyles.body2,
                                        color = scheme.onSurfaceVariantSummary,
                                    )
                                }
                            } else if (searchHits.isEmpty()) {
                                Box(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 40.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    NexioText(
                                        text = "未找到相关设置项",
                                        style = NexioTheme.textStyles.body2,
                                        color = scheme.onSurfaceVariantSummary,
                                    )
                                }
                            } else {
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    insideMargin = PaddingValues(vertical = 2.dp),
                                ) {
                                    searchHits.forEach { entry ->
                                        FastDESettingRow(entry = entry) {
                                            searchExpanded = false
                                            searchQuery = ""
                                            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                            onOpenRoute(entry.route)
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    for (groupIndex in 0..1) {
                        val groupItems = entries.filter { it.group == groupIndex }
                        if (groupItems.isEmpty()) continue
                        item(key = "me_group_$groupIndex") {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                insideMargin = PaddingValues(vertical = 2.dp),
                            ) {
                                if (groupIndex == 0) {
                                    ArrowPreference(
                                        title = "FastDE",
                                        summary = "本地自用 · 无需登录",
                                        insideMargin = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                                        startAction = {
                                            Box(
                                                modifier = Modifier
                                                    .size(48.dp)
                                                    .continuousBackground(Color.White, 24.dp),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Image(
                                                    painter = painterResource(R.drawable.ic_launcher_fg),
                                                    contentDescription = null,
                                                    modifier = Modifier.size(44.dp),
                                                )
                                            }
                                        },
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                            onOpenRoute(ROUTE_ABOUT)
                                        },
                                    )
                                }
                                groupItems.forEach { entry ->
                                    FastDESettingRow(entry = entry) {
                                        haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                        onOpenRoute(entry.route)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** 分类设置行：32.dp 实心彩色 G2 圆角图标 + 标题 + 轻尾值 + 箭头（模板二 MeSettingCategoryRow）。 */
@Composable
private fun FastDESettingRow(
    entry: FastDESettingEntry,
    onClick: () -> Unit,
) {
    val scheme = NexioTheme.colorScheme
    ArrowPreference(
        title = entry.title,
        summary = null,
        insideMargin = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        startAction = {
            AccentIconTile(iconRes = entry.iconRes)
        },
        endActions = {
            if (entry.trailingText != null) {
                NexioText(
                    text = entry.trailingText,
                    style = NexioTheme.textStyles.footnote1,
                    color = scheme.onSurfaceVariantActions,
                )
            }
        },
        onClick = onClick,
    )
}

@Composable
private fun AccentIconTile(@DrawableRes iconRes: Int) {
    Image(
        painter = painterResource(iconRes),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = Modifier
            .size(32.dp)
            .continuousClip(9.dp),
    )
}

/** 通用二级设置页骨架（模板三）：不透明底色 + 折叠顶距 + 分组卡片。 */
@Composable
private fun SecondarySettingsShell(
    scrollBehavior: SharedScrollBehavior?,
    bottomInset: Dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val scheme = NexioTheme.colorScheme
    val listState = rememberLazyListState()
    Scaffold(
        topBar = {},
        containerColor = scheme.surface,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { paddingValues ->
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .background(scheme.surface)
                .then(
                    scrollBehavior?.let {
                        Modifier
                            .nestedScroll(it.nestedScrollConnection)
                            .scrollEdge(listState, it)
                    } ?: Modifier
                )
                .scrollEndHaptic(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = paddingValues.calculateTopPadding() + topBarContentTopPadding(scrollBehavior),
                bottom = bottomInset,
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "secondary_content") {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    content = content,
                )
            }
        }
    }
}

/** 路由 4：外观与玻璃材质（模板四，卡片内无分隔线）。 */
@Composable
fun AppearanceSettingsScreen(
    scrollBehavior: SharedScrollBehavior? = null,
    bottomInset: Dp = 24.dp,
) {
    val themePrefs = remember { AppStorage.store("app_theme_prefs") }
    var themeMode by remember { mutableStateOf(themePrefs.getString("theme_mode", "system")) }
    var monetEnabled by remember { mutableStateOf(themePrefs.getBoolean(KEY_MONET_COLOR, false)) }
    val systemDark = LocalSystemDarkTheme.current ?: isSystemInDarkTheme()
    val effectiveDark = when (themeMode) {
        "dark" -> true
        "light" -> false
        else -> systemDark
    }

    val appPrefs = remember { AppStorage.store("app_preferences") }
    var appMaterialLevel by remember {
        mutableStateOf(
            appPrefs.getString(
                AppMaterialSettings.KEY_APP_MATERIAL,
                AppMaterialSettings.BALANCED,
            )
        )
    }
    var trueProgressiveBlurEnabled by remember {
        mutableStateOf(appPrefs.getBoolean(AppMaterialSettings.KEY_TRUE_PROGRESSIVE_BLUR, true))
    }
    val materialLocked = !com.haooz.softglass.platform.isRenderEffectSupported()
    val effectiveMaterialLevel = if (materialLocked) AppMaterialSettings.NONE else appMaterialLevel
    LaunchedEffect(Unit) {
        AppMaterialSettings.apply(effectiveMaterialLevel)
        AppMaterialSettings.applyTrueProgressiveBlur(trueProgressiveBlurEnabled)
    }

    NexioTheme(isDark = effectiveDark) {
        SecondarySettingsShell(scrollBehavior = scrollBehavior, bottomInset = bottomInset) {
            SmallTitle(text = PreferenceStr.appMaterialEffect())
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                ThemeSelectionBox(
                    label = PreferenceStr.lightMode(),
                    drawableRes = R.drawable.theme_preview_light,
                    selected = !effectiveDark,
                    onClick = onClick@ {
                        if (themeMode == "system" && !systemDark) return@onClick
                        themeMode = "light"
                        themePrefs.edit { putString("theme_mode", "light") }
                    },
                    modifier = Modifier.weight(1f),
                )
                ThemeSelectionBox(
                    label = PreferenceStr.darkMode(),
                    drawableRes = R.drawable.theme_preview_night,
                    selected = effectiveDark,
                    onClick = onClick@ {
                        if (themeMode == "system" && systemDark) return@onClick
                        themeMode = "dark"
                        themePrefs.edit { putString("theme_mode", "dark") }
                    },
                    modifier = Modifier.weight(1f),
                )
            }

            Card(
                modifier = Modifier.fillMaxWidth().cardContentSize(),
                insideMargin = PaddingValues(0.dp),
            ) {
                SwitchPreference(
                    title = PreferenceStr.autoDarkMode(),
                    checked = themeMode == "system",
                    onCheckedChange = { on ->
                        themeMode = if (on) "system" else "light"
                        themePrefs.edit { putString("theme_mode", themeMode) }
                    },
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
                    },
                )
            }

            Card(
                modifier = Modifier.fillMaxWidth().cardContentSize(),
                insideMargin = PaddingValues(0.dp),
            ) {
                if (AppMaterialSettings.lockedLevel == null) {
                    val materialEntry = DropdownEntry(
                        items = (if (materialLocked) {
                            listOf(AppMaterialSettings.NONE to AppMaterialSettings.labelOf(AppMaterialSettings.NONE))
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
                                    appPrefs.edit { putString(AppMaterialSettings.KEY_APP_MATERIAL, value) }
                                },
                            )
                        },
                    )
                    OptionDropdownMenu(
                        title = PreferenceStr.appMaterialEffect(),
                        summary = if (materialLocked) PreferenceStr.materialLockedSummary() else null,
                        entry = materialEntry,
                        collapseOnSelection = true,
                        liquidGlassBackdrop = LocalNexioBackgroundBackdrop.current,
                    )
                }
                SwitchPreference(
                    title = PreferenceStr.trueProgressiveBlur(),
                    summary = if (effectiveMaterialLevel == AppMaterialSettings.NONE) {
                        PreferenceStr.trueProgressiveBlurDisabled()
                    } else null,
                    checked = trueProgressiveBlurEnabled,
                    enabled = effectiveMaterialLevel != AppMaterialSettings.NONE,
                    onCheckedChange = { enabled ->
                        FeatureLog.preference("true_progressive_blur=$enabled")
                        trueProgressiveBlurEnabled = enabled
                        AppMaterialSettings.applyTrueProgressiveBlur(enabled)
                        appPrefs.edit {
                            putBoolean(AppMaterialSettings.KEY_TRUE_PROGRESSIVE_BLUR, enabled)
                        }
                    },
                )
            }
            Spacer(Modifier.height(4.dp))
        }
    }
}

/** 路由 6：通用偏好。 */
@Composable
fun GeneralSettingsScreen(
    scrollBehavior: SharedScrollBehavior? = null,
    bottomInset: Dp = 24.dp,
    onSetTaskExcludedFromRecents: (Boolean) -> Unit = {},
) {
    val appPrefs = remember { AppStorage.store("app_preferences") }
    var hapticFeedbackEnabled by remember {
        mutableStateOf(appPrefs.getBoolean(com.haooz.chedule.ui.theme.KEY_HAPTIC_FEEDBACK, true))
    }
    var hideBackground by remember { mutableStateOf(appPrefs.getBoolean("hide_background", false)) }
    val themePrefs = remember { AppStorage.store("app_theme_prefs") }
    val themeMode by remember { mutableStateOf(themePrefs.getString("theme_mode", "system")) }
    val systemDark = LocalSystemDarkTheme.current ?: isSystemInDarkTheme()
    val effectiveDark = when (themeMode) {
        "dark" -> true
        "light" -> false
        else -> systemDark
    }

    NexioTheme(isDark = effectiveDark) {
        SecondarySettingsShell(scrollBehavior = scrollBehavior, bottomInset = bottomInset) {
            SmallTitle(text = PreferenceStr.appSettings())
            Card(
                modifier = Modifier.fillMaxWidth().cardContentSize(),
                insideMargin = PaddingValues(0.dp),
            ) {
                SwitchPreference(
                    title = PreferenceStr.hapticFeedback(),
                    summary = PreferenceStr.hapticFeedbackSummary(),
                    checked = hapticFeedbackEnabled,
                    onCheckedChange = {
                        hapticFeedbackEnabled = it
                        appPrefs.edit {
                            putBoolean(com.haooz.chedule.ui.theme.KEY_HAPTIC_FEEDBACK, it)
                        }
                    },
                )
                SwitchPreference(
                    title = PreferenceStr.hideFromRecents(),
                    summary = PreferenceStr.hideFromRecentsSummary(),
                    checked = hideBackground,
                    onCheckedChange = {
                        hideBackground = it
                        appPrefs.edit { putBoolean("hide_background", it) }
                        onSetTaskExcludedFromRecents(it)
                    },
                )
            }
        }
    }
}

/** 路由 7：关于与声明。 */
@Composable
fun AboutSettingsScreen(
    scrollBehavior: SharedScrollBehavior? = null,
    bottomInset: Dp = 24.dp,
) {
    val context = LocalContext.current
    val versionName = remember(context) {
        @Suppress("DEPRECATION")
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }
            .getOrNull() ?: ""
    }
    val themePrefs = remember { AppStorage.store("app_theme_prefs") }
    val themeMode by remember { mutableStateOf(themePrefs.getString("theme_mode", "system")) }
    val systemDark = LocalSystemDarkTheme.current ?: isSystemInDarkTheme()
    val effectiveDark = when (themeMode) {
        "dark" -> true
        "light" -> false
        else -> systemDark
    }

    NexioTheme(isDark = effectiveDark) {
        SecondarySettingsShell(scrollBehavior = scrollBehavior, bottomInset = bottomInset) {
            SmallTitle(text = stringResource(R.string.about_title))
            Card(
                modifier = Modifier.fillMaxWidth(),
                insideMargin = PaddingValues(0.dp),
            ) {
                InfoRow(
                    title = stringResource(R.string.account_label),
                    value = stringResource(R.string.account_name),
                    iconRes = R.drawable.ic_fd_brand,
                )
                InfoRow(
                    title = stringResource(R.string.version_label),
                    value = versionName,
                    tnum = true,
                )
                InfoRow(
                    title = stringResource(R.string.device_label),
                    value = DeviceProfile.osVersionLabel,
                )
            }
            SmallTitle(text = stringResource(R.string.declaration_title))
            Card(insideMargin = PaddingValues(16.dp)) {
                Declaration(stringResource(R.string.decl_usage))
                Declaration(stringResource(R.string.decl_affiliation))
                Declaration(stringResource(R.string.decl_trademark))
                Declaration(stringResource(R.string.decl_privacy))
                Declaration(stringResource(R.string.decl_jump))
                Declaration(stringResource(R.string.decl_liability), last = true)
            }
        }
    }
}

/** 深浅色选择框：统一预留 5.dp 外环 + 选中态 2.5.dp G2 连续描边（模板四）。 */
@Composable
private fun ThemeSelectionBox(
    label: String,
    drawableRes: Int,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = NexioTheme.colorScheme
    Column(
        modifier = modifier
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            )
            .padding(vertical = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .continuousBorder(
                    width = if (selected) 2.5.dp else 0.dp,
                    color = if (selected) scheme.primary else Color.Transparent,
                    cornerRadius = 24.dp,
                )
                .padding(5.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .continuousClip(20.dp),
            ) {
                Image(
                    painter = painterResource(drawableRes),
                    contentDescription = label,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        NexioText(
            text = label,
            color = if (selected) scheme.primary else scheme.onSurfaceSecondary,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun InfoRow(
    title: String,
    value: String,
    tnum: Boolean = false,
    @DrawableRes iconRes: Int? = null,
) {
    val scheme = NexioTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (iconRes != null) {
            AccentIconTile(iconRes = iconRes)
            Spacer(Modifier.size(12.dp))
        }
        NexioText(
            text = title,
            style = NexioTheme.textStyles.headline1,
            color = scheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        NexioText(
            text = value,
            style = NexioTheme.textStyles.footnote1.copy(
                fontFeatureSettings = if (tnum) "tnum" else null,
            ),
            color = scheme.onSurfaceVariantActions,
            maxLines = 1,
        )
    }
}

@Composable
private fun Declaration(text: String, last: Boolean = false) {
    NexioText(
        text = text,
        fontSize = 14.sp,
        lineHeight = 21.sp,
        color = NexioTheme.colorScheme.onSurfaceVariantSummary,
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = if (last) 0.dp else 12.dp),
    )
}
