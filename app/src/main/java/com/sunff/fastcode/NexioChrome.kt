package com.sunff.fastcode

// 页面 chrome 接线 —— 照搬 Nexio 的 SettingsTopBar / ScheduleBottomBar 组合方式：
// rememberLayerBackdrop 采样源 → ProgressiveBlurTopBar{CollapsibleTopAppBar} + ScheduleBottomBar。
// 出处：ui-shared/.../main/CourseScheduleChrome.kt（SettingsTopBar）、components/ScheduleBottomBar.kt。

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.haooz.chedule.data.appearance.ThemeMode
import com.haooz.chedule.data.appearance.WallpaperStore
import com.haooz.chedule.ui.basic.LiquidTopBarButton
import com.haooz.chedule.ui.components.ScheduleBottomBar
import com.haooz.chedule.ui.utils.LocalForcedDarkTheme
import com.haooz.chedule.ui.utils.isAppDarkTheme
import com.haooz.chedule.ui.utils.schedulePageBackgroundColor
import com.haooz.softglass.backdrop.GlassBackdrop
import com.haooz.softglass.backdrop.backdrops.layerBackdrop
import com.haooz.softglass.backdrop.backdrops.rememberLayerBackdrop
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.ChevronBackward
import top.yukonga.miuix.kmp.layout.CollapsibleTopAppBar
import top.yukonga.miuix.kmp.layout.ProgressiveBlurTopBar
import top.yukonga.miuix.kmp.layout.SharedScrollBehavior
import top.yukonga.miuix.kmp.utils.MiuixOverlayHostProvider
import top.yukonga.miuix.kmp.utils.MiuixOverlayHostState
import top.yukonga.miuix.kmp.utils.MiuixPopupUtils.Companion.MiuixPopupHost

/**
 * 页面根 —— 照搬 Nexio 的采样/玻璃分层（CourseScheduleApp.kt + CourseScheduleAppMainContent.kt）。
 *
 * ⚠ softglass 约束（违反即 RenderNode 成环 → RenderThread 栈溢出 SIGSEGV）：
 *   采样层（[Modifier.layerBackdrop]）的子树里**只能有被采样的页面内容**；
 *   玻璃节点（顶栏 / 底栏，内部 drawBackdrop 采样该 backdrop）必须画在采样子树**之外**。
 *   Nexio 原版中 Scaffold 的 topBar/bottomBar 槽位就在内容录制层之外，chrome 采样的是内容层。
 *
 * 采样源是页面底色（Nexio schedulePageBackgroundColor：浅 #F7F7F7 / 深 #000000）。
 */
@Composable
fun NexioGlassRoot(
    topBar: @Composable (backdrop: GlassBackdrop?) -> Unit = {},
    bottomBar: @Composable (backdrop: GlassBackdrop?) -> Unit = {},
    bottomBarVisible: Boolean = true,
    pageContent: @Composable () -> Unit,
) {
    val backdrop = rememberLayerBackdrop()
    // ── 壁纸主题：「默认主题」档位 → LocalForcedDarkTheme（照搬 Nexio 语义）──
    // 跟随壁纸 = 按测光亮暗锁定；浅/深 = 强制；跟随应用 = 不锁定（走全局 theme_mode）。
    val forcedDark: Boolean? = when (WallpaperStore.themeMode) {
        ThemeMode.FOLLOW_WALLPAPER -> WallpaperStore.wallpaperIsLight?.not()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.FOLLOW_APP -> null
    }
    val isDark = forcedDark ?: isAppDarkTheme()
    // 弹层共享宿主（miuix MiuixOverlayHostState）：下拉/弹窗统一注册到这里，
    // 由采样子树之外的 MiuixPopupHost 渲染 —— 否则弹层玻璃（drawBackdrop）落在
    // layerBackdrop 录制子树内，与 §8 同因成环（表现为点开下拉即 ANR / SIGSEGV）。
    val overlayHost = remember { MiuixOverlayHostState() }
    CompositionLocalProvider(
        LocalNexioBackdrop provides backdrop,
        LocalForcedDarkTheme provides forcedDark,
    ) {
        MiuixOverlayHostProvider(overlayHost) {
            Box(modifier = Modifier.fillMaxSize()) {
                // ── 采样子树：仅页面内容（玻璃 chrome / 弹层宿主不得进入）──
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .layerBackdrop(backdrop)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(schedulePageBackgroundColor(isDark))
                    )
                    // 壁纸层（照搬 Nexio CourseScheduleAppMainContent 共享壁纸层）：
                    // 铺在页底色之上、页面内容之下；亮度 ColorFilter + 模糊 RenderEffect。
                    val wallpaper = WallpaperStore.cached
                    if (wallpaper != null) {
                        val density = androidx.compose.ui.platform.LocalDensity.current
                        val brightness = WallpaperStore.wallpaperBrightness
                        val brightnessFilter = remember(brightness) {
                            if (brightness != 0f) {
                                val b = (1f + brightness / 50f).coerceIn(0f, 2f)
                                androidx.compose.ui.graphics.ColorFilter.colorMatrix(
                                    androidx.compose.ui.graphics.ColorMatrix(
                                        floatArrayOf(
                                            b, 0f, 0f, 0f, 0f,
                                            0f, b, 0f, 0f, 0f,
                                            0f, 0f, b, 0f, 0f,
                                            0f, 0f, 0f, 1f, 0f
                                        )
                                    )
                                )
                            } else null
                        }
                        val blurEffect = remember(WallpaperStore.wallpaperBlur) {
                            val blurRadiusPx = 24f * density.density
                            if (WallpaperStore.wallpaperBlur && blurRadiusPx > 0f &&
                                com.haooz.softglass.platform.isRenderEffectSupported()
                            ) {
                                androidx.compose.ui.graphics.BlurEffect(
                                    null, blurRadiusPx, blurRadiusPx,
                                    androidx.compose.ui.graphics.TileMode.Clamp
                                )
                            } else null
                        }
                        androidx.compose.foundation.Image(
                            bitmap = wallpaper,
                            contentDescription = null,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    clip = true
                                    renderEffect = blurEffect
                                },
                            contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                            colorFilter = brightnessFilter,
                        )
                    }
                    pageContent()
                }
                // ── 玻璃 chrome：采样子树之外的兄弟节点（叠在内容之上）──
                // 顶栏吸顶、底栏吸底（ScheduleBottomBar 自带 bottomFloatingPadding 导航条让位）
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                ) {
                    topBar(backdrop)
                }
                // 底栏：二级界面（设置页）时收起（下滑 + 淡出），返回后滑出恢复
                AnimatedVisibility(
                    visible = bottomBarVisible,
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter),
                    enter = slideInVertically(
                        animationSpec = tween(320, easing = FastOutSlowInEasing),
                        initialOffsetY = { it },
                    ) + fadeIn(animationSpec = tween(260, delayMillis = 60)),
                    exit = slideOutVertically(
                        animationSpec = tween(320, easing = FastOutSlowInEasing),
                        targetOffsetY = { it },
                    ) + fadeOut(animationSpec = tween(200)),
                ) {
                    bottomBar(backdrop)
                }
                // ── 弹层宿主：全屏 overlay 槽，必须在采样子树之外（miuix 注释规定画在上根）──
                MiuixPopupHost()
            }
        }
    }
}

/**
 * 设置页顶栏 —— 照搬 CourseScheduleChrome.SettingsTopBar（去掉平板 / 宿主分支）：
 * ProgressiveBlurTopBar（真·渐进模糊糊带）内嵌 CollapsibleTopAppBar（大标题折叠）。
 * [onBack] 非空时在左侧渲染液态玻璃返回圆钮（照搬 Nexio 的 LiquidTopBarButton 用法），
 * 用于二级界面（设置页）返回上一页。
 */
@Composable
fun NexioSettingsTopBar(
    title: String,
    liquidGlassBackdrop: GlassBackdrop?,
    scrollBehavior: SharedScrollBehavior? = null,
    onBack: (() -> Unit)? = null,
) {
    if (liquidGlassBackdrop == null) return
    ProgressiveBlurTopBar(
        backdrop = liquidGlassBackdrop,
    ) {
        CollapsibleTopAppBar(
            title = title,
            largeTitle = title,
            modifier = Modifier.zIndex(1f),
            scrollBehavior = scrollBehavior,
            startAction = if (onBack != null) {
                { backdropAlpha, shadowAlpha ->
                    LiquidTopBarButton(
                        onClick = onBack,
                        backdrop = liquidGlassBackdrop,
                        icon = MiuixIcons.ChevronBackward,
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
 * 手机端底部导航 —— 调用照搬的 ScheduleBottomBar（LiquidTabsBar + 右侧圆钮）。
 * 页签映射：今日→首页、课程表→设置（见 i18n/ChromeStr.kt）；圆钮与「设置」页签同开设置页。
 */
@Composable
fun NexioBottomBar(
    selectedTab: Int,
    onTabSelected: (Int) -> Unit,
    onOpenSettings: () -> Unit,
) {
    ScheduleBottomBar(
        navBarStyle = "standard",
        isShiftMode = false,
        selectedTab = selectedTab,
        onTabSelected = onTabSelected,
        onOpenSettings = onOpenSettings,
        liquidGlassBackdrop = LocalNexioBackdrop.current,
    )
}

/** 顶栏 / 底栏共用的采样源（由 [NexioGlassRoot] 提供）。 */
val LocalNexioBackdrop = androidx.compose.runtime.staticCompositionLocalOf<GlassBackdrop?> { null }
