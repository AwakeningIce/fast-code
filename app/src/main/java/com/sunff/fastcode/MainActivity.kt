package com.sunff.fastcode

// 主界面 —— Nexio chrome 接线：CourseScheduleTheme（照搬 Theme.kt）→ NexioGlassRoot（采样源）
// → NexioSettingsTopBar（ProgressiveBlurTopBar + CollapsibleTopAppBar）→ 页面内容
// → NexioBottomBar（照搬 ScheduleBottomBar）。功能层（Jump/EntryOrder）不动。
//
// 【v2.3】转场改成照搬 Nexio 的两套动画：
//   1) 翻页（页签切换）：TabSwitchState + `(index - position) × 宽度` 摆位，
//      弹簧 spring(NoBouncy, 320) —— Nexio `SwitchSpecPosition.animateTo`。
//      两页同时在场，滑过去的不是缩略图，是真的下一页在动。
//   2) 打开设置（二级页 push/pop）：NavPageLayer + NavTransitionState，
//      入场 600ms OobeQuartOutSoftStart、出场 320ms SecondaryPageExit、下层视差 0.24、
//      黑幕 0.42、转场期圆角卡片裁切 —— 与 Nexio AppNavHost 逐条对齐。
//   页面栈 0 = 首页 / 1 = 个性化（页签层），2 = 设置、3 = 入口排序（叠加层）。

import android.app.ActivityManager
import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import com.haooz.chedule.ui.theme.CourseScheduleTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text as MiuixText
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.ChevronBackward
import top.yukonga.miuix.kmp.theme.MiuixTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import com.haooz.chedule.data.storage.StorageBootstrap
import com.haooz.chedule.i18n.ChromeStr
import com.haooz.chedule.ui.activities.PreferenceSettingsScreen
import com.haooz.chedule.ui.navigation.MainLayerTransition
import com.haooz.chedule.ui.navigation.NAV_BG_DIM
import com.haooz.chedule.ui.navigation.NAV_PARALLAX
import com.haooz.chedule.ui.navigation.NavPageLayer
import com.haooz.chedule.ui.navigation.navTranslate
import com.haooz.chedule.ui.navigation.layers
import com.haooz.chedule.ui.navigation.rememberSecondaryNav
import com.haooz.chedule.ui.navigation.rememberTabSwitchState
import com.haooz.chedule.ui.navigation.rememberTransitionCornerShape
import com.haooz.chedule.ui.utils.isAppDarkTheme
import com.haooz.chedule.ui.utils.rememberScreenCornerRadiiPx
import com.haooz.chedule.ui.utils.schedulePageBackgroundColor
import com.haooz.softglass.shape.ContinuousRoundedRectangle
import com.haooz.softglass.backdrop.GlassBackdrop
import kotlin.math.abs
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.layout.SharedScrollBehavior
import top.yukonga.miuix.kmp.layout.rememberSharedScrollBehavior

class MainActivity : ComponentActivity() {

    private val codesState: MutableState<List<Entry>> = mutableStateOf(emptyList())
    private val queriesState: MutableState<List<Entry>> = mutableStateOf(emptyList())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        StorageBootstrap.init(this)
        // 应用背景壁纸：启动时同步加载（首帧前就位，避免闪底色）
        com.haooz.chedule.data.appearance.WallpaperStore.init(this)
        refreshOrder()
        enableEdgeToEdge()

        setContent {
            CourseScheduleTheme {
                val isDark = isAppDarkTheme()
                LaunchedEffect(isDark) {
                    val transparent = Color.Transparent.toArgb()
                    enableEdgeToEdge(
                        statusBarStyle = if (isDark) {
                            SystemBarStyle.dark(transparent)
                        } else {
                            SystemBarStyle.light(transparent, transparent)
                        },
                        navigationBarStyle = if (isDark) {
                            SystemBarStyle.dark(transparent)
                        } else {
                            SystemBarStyle.light(transparent, transparent)
                        },
                    )
                }

                // 页签（主层）：0 = 首页、1 = 应用个性化。二级页（设置 / 排序）走叠加栈。
                var tab by rememberSaveable { mutableIntStateOf(0) }
                val nav = rememberSecondaryNav()
                val tabSwitch = rememberTabSwitchState(tab)
                val scope = rememberCoroutineScope()
                // 二级页转场由 SecondaryNav 自己驱动（600ms 入场 / 320ms 出场），
                // 不另建时间轴；顶栏、底栏、下层视差都读同一个 progress。
                // 翻页：目标页一变就开始弹，连点时接当前速度续播（Nexio 弹簧规格）
                LaunchedEffect(tab) { tabSwitch.animateTo(tab) }

                BackHandler(enabled = nav.depth > 0 || tab != 0) {
                    if (nav.depth > 0) scope.launch { nav.pop() } else tab = 0
                }

                // 每个页面一份滚动状态：顶栏跟着自己的页面走（Nexio 1.7 里顶栏是页面第一行），
                // 折叠比例必须各算各的 —— 共用一份的话二级页一进来会继承首页的折叠态，
                // 表现为标题突然从 30sp 大标题变成 19sp 小标题。
                val mainScroll = rememberSharedScrollBehavior()
                val settingsScroll = rememberSharedScrollBehavior()
                val sortingScroll = rememberSharedScrollBehavior()

                NexioGlassRoot(
                    topBar = { backdrop ->
                        // ── 顶栏：一页一份，跟着页面一起滑 ──
                        // 玻璃节点必须画在 layerBackdrop 采样子树之外（否则 RenderNode 成环），
                        // 所以顶栏只能整体叠在所有内容之上，没法真的被上层页面挡住。
                        // 这里用两个几何量还原 1.7 的遮挡关系：
                        //   shift —— 与本层页面同样的位移；
                        //   clip  —— 上一层页面的左边界，超出部分裁掉（等价「被上层盖住」）；
                        //   dim   —— 非栈顶层的顶栏同样被黑幕压暗。
                        val routes = nav.layers
                        val topIdx = routes.lastIndex
                        val shiftOf: (Int) -> Float = { index ->
                            when {
                                index < 0 -> -NAV_PARALLAX * nav.mainProgress.value
                                index == topIdx -> 1f - nav.progress.value
                                index == topIdx - 1 -> -NAV_PARALLAX * nav.progress.value
                                else -> -NAV_PARALLAX
                            }
                        }
                        val dimOf: () -> Float = {
                            val p = nav.progress.value
                            if (p < 0.999f) NAV_BG_DIM * p else 0f
                        }
                        // 主层（页签层）顶栏
                        NexioFloatingTopBar(
                            backdrop = backdrop,
                            title = if (tab == 1) ChromeStr.appPreferences() else getString(R.string.home_title),
                            scrollBehavior = mainScroll,
                            onBack = null,
                            shift = { shiftOf(-1) },
                            clip = { if (routes.isEmpty()) 1f else shiftOf(0) },
                            dim = { if (routes.isEmpty()) 0f else dimOf() },
                        )
                        // 叠加栈各层顶栏：栈顶那份不裁不压，其余按上面那层的左边界裁切
                        for (index in routes.indices) {
                            val route = routes[index]
                            key(route) {
                                NexioFloatingTopBar(
                                    backdrop = backdrop,
                                    title = when (route) {
                                        2 -> getString(R.string.settings_title)
                                        3 -> getString(R.string.order_section)
                                        else -> ""
                                    },
                                    // 二级界面：左上角液态玻璃返回圆钮
                                    onBack = { scope.launch { nav.pop() } },
                                    scrollBehavior = if (route == 2) settingsScroll else sortingScroll,
                                    shift = { shiftOf(index) },
                                    clip = { if (index == topIdx) 1f else shiftOf(index + 1) },
                                    dim = { if (index == topIdx) 0f else dimOf() },
                                )
                            }
                        }
                    },
                    // 二级界面收起底部导航栏，回到页签层后恢复
                    bottomBarVisible = nav.depth == 0,
                    bottomBar = { _ ->
                        NexioBottomBar(
                            selectedTab = tab,
                            onTabSelected = { index -> tab = index },
                            onOpenSettings = { scope.launch { nav.push(2) } },
                        )
                    },
                ) {
                    Box(Modifier.fillMaxSize()) {
                        // ── 主层：页签翻页（Nexio SwitchMainTabPosition）──
                        // 二级页打开时整层被推左 NAV_PARALLAX 个屏宽（Nexio MainLayerTransition 原样）；
                        // 压暗不在这里做，统一交给叠加层的全屏黑幕，否则会 42% 叠 42%。
                        MainLayerTransition(state = nav.mainProgress) {
                            Box(Modifier.fillMaxSize()) {
                                // 只组合「当前页或正在滑入/滑出的邻居」：另一页到位后立刻退出组合，
                                // 不白跑它的列表与玻璃采样。
                                for (index in 0..1) {
                                    if (index == tab || abs(index - tabSwitch.value) < 1f) {
                                        key(index) {
                                            TabPage(
                                                index = index,
                                                offsetPages = { index - tabSwitch.value },
                                                codes = codesState.value,
                                                queries = queriesState.value,
                                                scrollBehavior = mainScroll,
                                                onEntryClick = { entry ->
                                                    JumpManager.jump(this@MainActivity, entry)
                                                },
                                                onSetTaskExcludedFromRecents = { excluded ->
                                                    val am = getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
                                                    am.appTasks.forEach { it.setExcludeFromRecents(excluded) }
                                                },
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // ── 叠加层：设置 / 入口排序（Nexio AppNavHost 的横推摆位）──
                        // 栈顶 1-p、直接下层 -0.24p、更深层停在 -0.24；黑幕画在栈顶内容之下，
                        // 被完全盖住的层暂停绘制（三档策略照 AppNavHost）。
                        val layers = nav.layers
                        val topIndex = layers.lastIndex
                        val cornerShape = rememberTransitionCornerShape()
                        val inFlight: () -> Boolean = {
                            nav.progress.value > 0f && nav.progress.value < 1f
                        }
                        val scrimAlpha: () -> Float = {
                            if (nav.progress.value < 0.999f) NAV_BG_DIM * nav.progress.value else 0f
                        }
                        for (index in layers.indices) {
                            val route = layers[index]
                            val isTop = index == topIndex
                            key(route) {
                                NavPageLayer(
                                    fraction = {
                                        val p = nav.progress.value
                                        when {
                                            isTop -> 1f - p
                                            index == topIndex - 1 -> -NAV_PARALLAX * p
                                            else -> -NAV_PARALLAX
                                        }
                                    },
                                    // ⚠ 不能用「0<p<1」判：push 起始帧 p 恰好=0、栈顶还在屏外，
                                    // 那一帧下层必须画，否则会闪出主界面（Nexio 实测结论）
                                    paused = {
                                        when {
                                            isTop -> false
                                            index == topIndex - 1 -> nav.progress.value >= 1f
                                            else -> true
                                        }
                                    },
                                    // 圆角只给栈顶：下层是被揭开的，不该有轮廓
                                    clipShape = if (isTop) cornerShape else null,
                                    scrimAlpha = if (isTop) scrimAlpha else null,
                                    inFlight = inFlight,
                                ) {
                                    when (route) {
                                        2 -> SettingsScreen(
                                            settingsScrollBehavior = settingsScroll,
                                            // 二级界面底部导航栏已收起，列表可用到底部
                                            bottomInset = 24.dp,
                                            onOpenSorting = { scope.launch { nav.push(3) } },
                                        )
                                        else -> EntrySortingScreen(
                                            settingsScrollBehavior = sortingScroll,
                                            bottomInset = 24.dp,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        refreshOrder()
    }

    private fun refreshOrder() {
        codesState.value = EntryOrder.codes(this)
        queriesState.value = EntryOrder.queries(this)
    }
}

/**
 * 一份「跟着页面走的顶栏」。
 *
 * Nexio 1.7 里顶栏是页面的第一行：打开设置时整条顶栏随页面滑入、跟着页面左移，
 * 所以根本不存在「换字」这个动作，也就不会闪。我们照这个语义来 —— 每个页面一份顶栏。
 *
 * ⚠ 为什么不是把顶栏直接放进页面里：softglass 规定玻璃节点必须在 `layerBackdrop`
 *   采样子树之外（否则 RenderNode 成环 → 直接 SIGSEGV），而页面内容正是被采样的那棵树。
 *   于是顶栏只能整体叠在所有内容之上，没法真的被上层页面挡住。用两个几何量还原遮挡关系：
 *   - [shift]：与本层页面完全相同的位移（屏宽比例）；
 *   - [clip]：上一层页面的左边界，超出部分裁掉 —— 等价于「被上层盖住」；
 *   - [dim]：非栈顶层的顶栏同样被黑幕压暗，与 NavPageLayer 那条曲线同源。
 */
@Composable
private fun NexioFloatingTopBar(
    backdrop: GlassBackdrop?,
    title: String,
    scrollBehavior: SharedScrollBehavior?,
    onBack: (() -> Unit)?,
    shift: () -> Float,
    clip: () -> Float,
    dim: () -> Float,
) {
    Box(
        Modifier
            .fillMaxWidth()
            .graphicsLayer { translationX = shift() * size.width }
            .drawWithContent {
                // 裁切边界给的是「屏幕比例」，本节点已按 shift 平移过，换算回自己的坐标
                val right = ((clip() - shift()) * size.width).coerceIn(0f, size.width)
                // 已被上层完全盖住：直接不画，省掉这一份玻璃的采样
                if (right <= 0f) return@drawWithContent
                clipRect(right = right) {
                    this@drawWithContent.drawContent()
                    val d = dim()
                    if (d > 0f) drawRect(Color.Black.copy(alpha = d), size = size)
                }
            },
    ) {
        NexioSettingsTopBar(
            title = title,
            liquidGlassBackdrop = backdrop,
            scrollBehavior = scrollBehavior,
            onBack = onBack,
        )
    }
}

/**
 * 一个页签页：按「页」为单位横向摆位（Nexio 主 tab 的 `delta × 宽度` 公式）。
 */
@Composable
private fun TabPage(
    index: Int,
    offsetPages: () -> Float,
    codes: List<Entry>,
    queries: List<Entry>,
    scrollBehavior: top.yukonga.miuix.kmp.layout.SharedScrollBehavior?,
    onEntryClick: (Entry) -> Unit,
    onSetTaskExcludedFromRecents: (Boolean) -> Unit,
) {
    Box(Modifier.fillMaxSize().navTranslate(offsetPages)) {
        when (index) {
            0 -> HomeScreen(
                codes = codes,
                queries = queries,
                onEntryClick = onEntryClick,
                settingsScrollBehavior = scrollBehavior,
            )
            else -> PreferenceSettingsScreen(
                scrollBehavior = scrollBehavior,
                liquidGlassBackdrop = LocalNexioBackdrop.current,
                onSetTaskExcludedFromRecents = onSetTaskExcludedFromRecents,
            )
        }
    }
}
