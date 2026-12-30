package com.sunff.fastcode

// 页面 chrome —— 严格按 NEXIOUI_SOFTGLASS_UI_GUIDE.md 模板一 + 模板三接线：
//   MainLayerTransition 内：layerBackdrop(mainBackdrop) 录制主层 → 外部兄弟层放顶栏与底栏；
//   MainLayerTransition 外：每个二级页各自 layerBackdrop(pageBackdrop) 录制本页 → 外部兄弟层放顶栏。
//
// 三层约束全部满足：
//   1. 不透明底色在 layerBackdrop 内部首个全屏子节点（红线 4），采样层 alpha 恒不为 0；
//   2. 玻璃控件与录制层互为兄弟（红线 5），绝不进自己采样的子树（无 RenderNode 成环）；
//   3. layerBackdrop 带 recordKey + mustRecord（§2.3），滚动/转场/主题变化时实时重录，
//      静止时 0 重录 —— 顶栏渐进模糊与底栏 live shader 才能真正「踩到」当前画面。
//
// 为什么二级页不再共用主层 backdrop：
//   主层在二级页打开时会被 MainLayerTransition 左移 20%，共享同一张采样图会让主层顶栏、
//   底栏与二级页顶栏互相踩错坐标；一旦某个二级页状态异常，所有玻璃一起失效。
//   现在主层与每个二级页各有独立采样层，互不干扰。

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import kotlin.math.abs
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.haooz.chedule.ui.navigation.TabSwitchState
import com.haooz.chedule.ui.navigation.navTranslate
import com.haooz.chedule.ui.utils.AppMaterialSettings
import com.haooz.chedule.ui.utils.isAppDarkTheme
import com.haooz.chedule.ui.utils.schedulePageBackgroundColor
import com.haooz.nexioui.bottombar.BottomBar
import com.haooz.nexioui.bottombar.BottomBarItem
import com.haooz.nexioui.icon.NexioIcons
import com.haooz.nexioui.icon.extended.ChevronBackward as NexioChevronBackward
import com.haooz.nexioui.icon.extended.Home
import com.haooz.nexioui.iconbutton.IconButton
import com.haooz.nexioui.material.LocalMaterialNoneEnabled
import com.haooz.nexioui.material.LocalUseFakeProgressiveBlur
import com.haooz.nexioui.progressiveblurtopbar.ProgressiveBlurTopBar
import com.haooz.nexioui.topappbar.CollapsibleTopAppBar
import com.haooz.nexioui.topappbar.SharedScrollBehavior
import com.haooz.softglass.backdrop.GlassBackdrop
import com.haooz.softglass.backdrop.backdrops.LayerBackdrop
import com.haooz.softglass.backdrop.backdrops.layerBackdrop
import com.haooz.softglass.backdrop.backdrops.rememberLayerBackdrop
import top.yukonga.miuix.kmp.utils.MiuixOverlayHostProvider as LegacyOverlayHostProvider
import top.yukonga.miuix.kmp.utils.MiuixOverlayHostState as LegacyOverlayHostState
import top.yukonga.miuix.kmp.utils.MiuixPopupUtils.Companion.MiuixPopupHost as LegacyMiuixPopupHost

/**
 * draw 期信号跟踪器：比较滚动/转场数值，有变化才让 layerBackdrop 重录一帧，静止 0 开销。
 * 在 [mustRecord] 谓词里调用（draw 阶段），不进组合。
 */
class NexioRecordTracker {
    private var last = FloatArray(8) { Float.NaN }

    fun changed(vararg signals: Float): Boolean {
        if (signals.size > last.size) last = FloatArray(signals.size) { Float.NaN }
        var changed = false
        for (i in signals.indices) {
            if (signals[i] != last[i]) {
                changed = true
                last[i] = signals[i]
            }
        }
        return changed
    }
}

/** 任意 NexioUI / 存量 miuix 滚动行为的当前真实滚动信号。 */
fun scrollSignals(behavior: Any?): FloatArray = when (behavior) {
    is SharedScrollBehavior -> floatArrayOf(
        behavior.edge.scrolledPx,
        behavior.edge.overScrollPx,
        behavior.state.heightOffset,
    )
    is top.yukonga.miuix.kmp.layout.SharedScrollBehavior -> floatArrayOf(
        behavior.postCollapseScrollOffset,
        0f,
        behavior.state.heightOffset,
    )
    else -> floatArrayOf(0f, 0f, 0f)
}

/** 主层信号：两个页签的滚动 + 翻页 + 二级页视差。 */
fun mainRecordSignals(
    homeScroll: Any?,
    settingsScroll: Any?,
    tabSwitch: TabSwitchState,
    navProgress: Float,
    mainProgress: Float,
): FloatArray = scrollSignals(homeScroll) + scrollSignals(settingsScroll) +
    floatArrayOf(tabSwitch.value, navProgress, mainProgress)

/**
 * 根壳层 —— 模板一：
 *   外层统一 CompositionLocal；[mainLayer] 在 MainLayerTransition 内自带录制层与兄弟 chrome；
 *   [overlayLayer] 在 MainLayerTransition 之外，各自独立录制，绝不串味。
 */
@Composable
fun NexioGlassRoot(
    mainRecordKey: Any?,
    mainMustRecord: () -> Boolean,
    mainLayer: @Composable (backdrop: LayerBackdrop, backgroundBackdrop: LayerBackdrop) -> Unit,
    overlayLayer: @Composable () -> Unit,
) {
    val backdrop = rememberLayerBackdrop(recordScale = 0.5f)
    val backgroundBackdrop = rememberLayerBackdrop(recordScale = 0.35f)
    val isDark = isAppDarkTheme()
    // miuix 存量弹层宿主（首页仍用旧弹层）
    val overlayHost = remember { LegacyOverlayHostState() }
    CompositionLocalProvider(
        LocalNexioBackdrop provides backdrop,
        LocalNexioBackgroundBackdrop provides backgroundBackdrop,
        LocalMaterialNoneEnabled provides (
            AppMaterialSettings.lockedLevel == AppMaterialSettings.NONE ||
                AppMaterialSettings.level == AppMaterialSettings.NONE
            ),
        LocalUseFakeProgressiveBlur provides !AppMaterialSettings.trueProgressiveBlur,
    ) {
        LegacyOverlayHostProvider(overlayHost) {
            Box(modifier = Modifier.fillMaxSize()) {
                mainLayer(backdrop, backgroundBackdrop)
                overlayLayer()
                LegacyMiuixPopupHost()
            }
        }
    }
}

/** 主层录制子树：只含不透明底色 + 两页签内容，顶栏/底栏在外部兄弟层。 */
@Composable
fun NexioMainLayerContent(
    backdrop: LayerBackdrop,
    backgroundBackdrop: LayerBackdrop,
    isDark: Boolean,
    recordKey: Any?,
    mustRecord: () -> Boolean,
    backgroundMustRecord: () -> Boolean,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .layerBackdrop(
                backdrop = backdrop,
                recordKey = recordKey,
                mustRecord = mustRecord,
            ),
    ) {
        // 页面内下拉菜单专用的背景录制层（红线 5：无自采样环路）
        Box(
            modifier = Modifier
                .fillMaxSize()
                .layerBackdrop(
                    backdrop = backgroundBackdrop,
                    recordKey = recordKey,
                    mustRecord = backgroundMustRecord,
                ),
        ) {
            NexioPageBackground(isDark = isDark)
        }
        content()
    }
}

/** 不透明底色，恒在 layerBackdrop 内部绘制，保证采样层 alpha 不透明。 */
@Composable
private fun NexioPageBackground(isDark: Boolean) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(schedulePageBackgroundColor(isDark)),
    )
}

/**
 * 二级设置页外壳 —— 模板三标准骨架：
 *   Scaffold 不透明 surface → layerBackdrop(pageBackdrop, recordKey, mustRecord) 录本页
 *   → 外部兄弟层 ProgressiveBlurTopBar + CollapsibleTopAppBar 采本页 backdrop。
 *   每个二级页独立采样层，滚动时顶栏模糊实时跟手，且不会污染主页底栏/顶栏。
 */
@Composable
fun NexioSecondaryPageShell(
    title: String,
    scrollBehavior: Any?,
    onBack: () -> Unit,
    recordKey: Any?,
    mustRecord: () -> Boolean,
    content: @Composable () -> Unit,
) {
    val pageBackdrop = rememberLayerBackdrop(recordScale = 0.5f)
    val scheme = com.haooz.nexioui.theme.NexioTheme.colorScheme
    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .layerBackdrop(
                    backdrop = pageBackdrop,
                    recordKey = recordKey,
                    mustRecord = mustRecord,
                ),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(scheme.surface),
            )
            content()
        }
        NexioSettingsTopBar(
            title = title,
            liquidGlassBackdrop = pageBackdrop,
            scrollBehavior = scrollBehavior,
            onBack = onBack,
        )
    }
}

/**
 * 主层顶栏 —— 与 [TabPage] 一样用 Modifier.layout 平移（不用 graphicsLayer），
 * 这样 LayerBackdrop.localPositionOf 得到的坐标与下方页面严格一致，采样不会错位。
 */
@Composable
fun NexioMainTopBar(
    backdrop: GlassBackdrop,
    tab: Int,
    tabSwitch: TabSwitchState,
    homeTitle: String,
    homeScroll: Any?,
    settingsScroll: Any?,
) {
    val pos = tabSwitch.value
    Box(Modifier.fillMaxWidth().clipToBounds()) {
        for (index in 0..1) {
            if (index == tab || abs(index - pos) < 1f) {
                Box(Modifier.fillMaxWidth().navTranslate { index - tabSwitch.value }) {
                    NexioSettingsTopBar(
                        title = if (index == 0) homeTitle else "我的",
                        liquidGlassBackdrop = backdrop,
                        scrollBehavior = if (index == 0) homeScroll else settingsScroll,
                        onBack = null,
                    )
                }
            }
        }
    }
}

/**
 * 顶栏 —— ProgressiveBlurTopBar + CollapsibleTopAppBar（模板三：两者为兄弟节点）。
 * 设置体系走 NexioUI 组件库；存量首页 / 入口排序沿用 miuix 顶栏，
 * 两路各自绑定自己的 SharedScrollBehavior，折叠互不影响。
 */
@Composable
fun NexioSettingsTopBar(
    title: String,
    liquidGlassBackdrop: GlassBackdrop?,
    scrollBehavior: Any? = null,
    onBack: (() -> Unit)? = null,
) {
    if (liquidGlassBackdrop == null) return
    val statusBarTop = WindowInsets.systemBars
        .only(WindowInsetsSides.Top)
        .asPaddingValues()
        .calculateTopPadding()
    Box(Modifier.fillMaxWidth()) {
        if (scrollBehavior is SharedScrollBehavior) {
            // 传入 height 时组件内部统一减 8dp（COUI 收窄），故 +8dp 抵消后糊带 = statusBar + 96dp
            ProgressiveBlurTopBar(
                backdrop = liquidGlassBackdrop,
                height = statusBarTop + 96.dp + 8.dp,
                modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth(),
            ) {}
            CollapsibleTopAppBar(
                title = title,
                largeTitle = title,
                modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth(),
                scrollBehavior = scrollBehavior,
                startAction = if (onBack != null) {
                    { backdropAlpha, shadowAlpha ->
                        IconButton(
                            onClick = onBack,
                            backdrop = liquidGlassBackdrop,
                            icon = NexioIcons.NexioChevronBackward,
                            contentDescription = "返回",
                            performHapticFeedback = false,
                            iconSize = 24.dp,
                            iconOffset = DpOffset(x = (-2).dp, y = 0.dp),
                            backdropAlpha = backdropAlpha,
                            shadowAlpha = shadowAlpha,
                        )
                    }
                } else {
                    null
                },
            )
            return
        }
        // 存量首页 / 入口排序：miuix 顶栏与 miuix SharedScrollBehavior
        top.yukonga.miuix.kmp.layout.ProgressiveBlurTopBar(
            backdrop = liquidGlassBackdrop,
            modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth(),
        ) {}
        top.yukonga.miuix.kmp.layout.CollapsibleTopAppBar(
            title = title,
            largeTitle = title,
            modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth(),
            scrollBehavior = scrollBehavior as? top.yukonga.miuix.kmp.layout.SharedScrollBehavior,
            startAction = if (onBack != null) {
                { backdropAlpha, shadowAlpha ->
                    com.haooz.chedule.ui.basic.LiquidTopBarButton(
                        onClick = onBack,
                        backdrop = liquidGlassBackdrop,
                        icon = NexioIcons.NexioChevronBackward,
                        contentDescription = "返回",
                        performHapticFeedback = false,
                        iconSize = 24.dp,
                        iconOffset = DpOffset(x = (-2).dp, y = 0.dp),
                        backdropAlpha = backdropAlpha,
                        shadowAlpha = shadowAlpha,
                    )
                }
            } else {
                null
            },
        )
    }
}

/**
 * 手机端底部导航 —— 严格使用 NexioUI BottomBar（SoftGlass live shader 材质）。
 * 两页签「首页 / 我的」，图标为同源实心：NexioIcons.Home + FastDENavIcons.SettingsFilled。
 * 胶囊长度按旧版 0.21 × 2 = 42% 屏宽（比模板一 2 页签的 0.42 × 2 收短一半），
 * 厚度维持 62.dp、图标 27.dp、标签 13.sp，与系统手势线上缘等距。
 */
@Composable
fun NexioBottomBar(
    backdrop: GlassBackdrop,
    selectedTab: Int,
    onTabSelected: (Int) -> Unit,
) {
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val items = remember {
        listOf(
            BottomBarItem(icon = NexioIcons.Home, label = "首页"),
            BottomBarItem(icon = FastDENavIcons.SettingsFilled, label = "我的"),
        )
    }
    BottomBar(
        items = items,
        selectedIndex = selectedTab.coerceIn(0, items.lastIndex),
        onSelect = onTabSelected,
        backdrop = backdrop,
        height = 62.dp,
        tabWidthFraction = 0.21f,
        iconSize = 27.dp,
        labelFontSize = 13.sp,
        modifier = Modifier
            .padding(start = 8.dp, end = 8.dp, bottom = navBarBottom.coerceAtLeast(8.dp)),
    )
}

/** 顶栏 / 底栏共用的整页采样源（由 [NexioGlassRoot] 提供）。 */
val LocalNexioBackdrop = androidx.compose.runtime.staticCompositionLocalOf<GlassBackdrop?> { null }

/** 页面内玻璃控件（SearchBar / OptionDropdownMenu）专用的背景采样源。 */
val LocalNexioBackgroundBackdrop =
    androidx.compose.runtime.staticCompositionLocalOf<GlassBackdrop?> { null }
