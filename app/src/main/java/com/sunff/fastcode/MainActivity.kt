package com.sunff.fastcode

// 主界面 —— 严格按 NEXIOUI_SOFTGLASS_UI_GUIDE.md 模板一 + 模板三接线：
// CourseScheduleTheme + NexioTheme → NexioGlassRoot
//   ├ MainLayerTransition（主层）：layerBackdrop 录制两页签内容 → 外部兄弟层 NexioMainTopBar + NexioBottomBar
//   └ NavPageLayer（二级页栈）：每页各自 layerBackdrop 录本页 → 外部兄弟层 ProgressiveBlurTopBar + CollapsibleTopAppBar
//
// 转场照搬 Nexio：
//   1) 翻页（页签切换）：TabSwitchState + `(index - position) × 宽度` 摆位，弹簧 spring(NoBouncy, 320)；
//   2) 打开二级页：SecondaryNav + NavPageLayer，入场 600ms、出场 320ms、下层视差 0.24、黑幕 0.42。
//   与 Nexio 1.7 不同的只是：设置合并入页签，只剩「首页 / 我的」两个 tab；
//   二级页（入口排序 / 四项设置）走叠加栈，进入时底栏收起。

import android.app.ActivityManager
import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.haooz.chedule.data.storage.StorageBootstrap
import com.haooz.chedule.ui.navigation.MainLayerTransition
import com.haooz.chedule.ui.navigation.NAV_BG_DIM
import com.haooz.chedule.ui.navigation.NAV_PARALLAX
import com.haooz.chedule.ui.navigation.NavPageLayer
import com.haooz.chedule.ui.navigation.navTranslate
import com.haooz.chedule.ui.navigation.rememberSecondaryNav
import com.haooz.chedule.ui.navigation.rememberTabSwitchState
import com.haooz.chedule.ui.navigation.rememberTransitionCornerShape
import com.haooz.chedule.ui.navigation.layers
import com.haooz.chedule.ui.theme.CourseScheduleTheme
import com.haooz.chedule.ui.utils.isAppDarkTheme
import com.haooz.nexioui.theme.NexioTheme
import com.haooz.nexioui.topappbar.SharedScrollBehavior as NexioSharedScrollBehavior
import com.haooz.nexioui.topappbar.rememberSharedScrollBehavior as rememberNexioSharedScrollBehavior
import com.haooz.softglass.shape.ContinuousRoundedRectangle
import kotlin.math.abs
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text as MiuixText
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.ChevronBackward
import top.yukonga.miuix.kmp.layout.SharedScrollBehavior
import top.yukonga.miuix.kmp.layout.rememberSharedScrollBehavior
import top.yukonga.miuix.kmp.theme.MiuixTheme

class MainActivity : ComponentActivity() {

    private val codesState: MutableState<List<Entry>> = mutableStateOf(emptyList())
    private val queriesState: MutableState<List<Entry>> = mutableStateOf(emptyList())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        StorageBootstrap.init(this)
        refreshOrder()
        enableEdgeToEdge()

        setContent {
            CourseScheduleTheme {
                // 顶栏 / 底栏 / 设置体系共用同一 NexioTheme 色板，随 theme_mode 实时联动
                NexioTheme(isDark = isAppDarkTheme()) {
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

                    // 页签（主层）：0 = 首页、1 = 设置（含应用个性化）。二级页走叠加栈。
                    var tab by rememberSaveable { mutableIntStateOf(0) }
                    val nav = rememberSecondaryNav()
                    val tabSwitch = rememberTabSwitchState(tab)
                    val scope = rememberCoroutineScope()
                    LaunchedEffect(tab) { tabSwitch.animateTo(tab) }

                    BackHandler(enabled = nav.depth > 0 || tab != 0) {
                        if (nav.depth > 0) scope.launch { nav.pop() } else tab = 0
                    }

                    // 每页独立滚动状态：顶栏跟着自己的页面走（Nexio 1.7 里顶栏是页面第一行），
                    // 折叠比例必须各算各的 —— 共用一份的话二级页一进来会继承首页的折叠态。
                    val homeScroll = rememberSharedScrollBehavior()
                    val settingsScroll = rememberNexioSharedScrollBehavior()
                    val appearanceScroll = rememberNexioSharedScrollBehavior()
                    val generalScroll = rememberNexioSharedScrollBehavior()
                    val aboutScroll = rememberNexioSharedScrollBehavior()
                    val sortingScroll = rememberNexioSharedScrollBehavior()

                    // 主层录制指纹：主题、页签与入口顺序变化时补录一帧；
                    // 滚动 / 翻页 / 视差由 mustRecord 在 draw 期逐帧比对信号，静止 0 重录。
                    val mainRecordKey = remember(
                        isDark,
                        tab,
                        codesState.value,
                        queriesState.value,
                    ) {
                        listOf(
                            isDark,
                            tab,
                            codesState.value,
                            queriesState.value,
                        )
                    }
                    val mainTracker = remember { NexioRecordTracker() }
                    val mainMustRecord = remember(homeScroll, settingsScroll, tabSwitch, nav) {
                        {
                            val sig = mainRecordSignals(
                                homeScroll = homeScroll,
                                settingsScroll = settingsScroll,
                                tabSwitch = tabSwitch,
                                navProgress = nav.progress.value,
                                mainProgress = nav.mainProgress.value,
                            )
                            mainTracker.changed(*sig)
                        }
                    }
                    val backgroundMustRecord: () -> Boolean = remember { { false } }

                    NexioGlassRoot(
                        mainRecordKey = mainRecordKey,
                        mainMustRecord = mainMustRecord,
                        mainLayer = { backdrop, backgroundBackdrop ->
                            MainLayerTransition(state = nav.mainProgress) {
                                Box(Modifier.fillMaxSize()) {
                                    // ── 1. 主层录制层（仅底色 + 壁纸 + 两页签内容）──
                                    NexioMainLayerContent(
                                        backdrop = backdrop,
                                        backgroundBackdrop = backgroundBackdrop,
                                        isDark = isDark,
                                        recordKey = mainRecordKey,
                                        mustRecord = mainMustRecord,
                                        backgroundMustRecord = backgroundMustRecord,
                                    ) {
                                        Box(Modifier.fillMaxSize()) {
                                            for (index in 0..1) {
                                                if (index == tab || abs(index - tabSwitch.value) < 1f) {
                                                    key(index) {
                                                        TabPage(
                                                            index = index,
                                                            offsetPages = { index - tabSwitch.value },
                                                            codes = codesState.value,
                                                            queries = queriesState.value,
                                                            scrollBehavior = if (index == 0) homeScroll else settingsScroll,
                                                            onEntryClick = { entry ->
                                                                JumpManager.jump(this@MainActivity, entry)
                                                            },
                                                            onOpenRoute = { route -> scope.launch { nav.push(route) } },
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    // ── 2. 主层顶栏（录制层外部兄弟层，随页签同步平移）──
                                    NexioMainTopBar(
                                        backdrop = backdrop,
                                        tab = tab,
                                        tabSwitch = tabSwitch,
                                        homeTitle = getString(R.string.home_title),
                                        homeScroll = homeScroll,
                                        settingsScroll = settingsScroll,
                                    )

                                    // ── 3. 底部导航栏（录制层外部兄弟层，二级页收起）──
                                    AnimatedVisibility(
                                        visible = nav.depth == 0,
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
                                        NexioBottomBar(
                                            backdrop = backdrop,
                                            selectedTab = tab,
                                            onTabSelected = { index -> tab = index },
                                        )
                                    }
                                }
                            }
                        },
                        overlayLayer = {
                            // ── 4. 二级页栈（在 MainLayerTransition 之外，逐页独立采样）──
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
                                        // 不能用「0<p<1」判：push 起始帧 p 恰好=0、栈顶还在屏外，
                                        // 那一帧下层必须画，否则会闪出主界面（Nexio 实测结论）
                                        paused = {
                                            when {
                                                isTop -> false
                                                index == topIndex - 1 -> nav.progress.value >= 1f
                                                else -> true
                                            }
                                        },
                                        clipShape = if (isTop) cornerShape else null,
                                        scrimAlpha = if (isTop) scrimAlpha else null,
                                        inFlight = inFlight,
                                    ) {
                                        val secondaryBehavior: Any? = when (route) {
                                            ROUTE_SORTING -> sortingScroll
                                            ROUTE_APPEARANCE -> appearanceScroll
                                            ROUTE_GENERAL -> generalScroll
                                            else -> aboutScroll
                                        }
                                        val secondaryTracker = remember { NexioRecordTracker() }
                                        val secondaryMustRecord = remember(secondaryBehavior, nav) {
                                            {
                                                val sig = scrollSignals(secondaryBehavior) + nav.progress.value
                                                secondaryTracker.changed(*sig)
                                            }
                                        }
                                        NexioSecondaryPageShell(
                                            title = when (route) {
                                                ROUTE_SORTING -> getString(R.string.order_section)
                                                ROUTE_APPEARANCE -> "外观与玻璃材质"
                                                ROUTE_GENERAL -> "通用偏好"
                                                ROUTE_ABOUT -> "关于 FastDE"
                                                else -> ""
                                            },
                                            scrollBehavior = secondaryBehavior,
                                            onBack = { scope.launch { nav.pop() } },
                                            recordKey = listOf(isDark, route),
                                            mustRecord = secondaryMustRecord,
                                        ) {
                                            when (route) {
                                                ROUTE_SORTING -> EntrySortingScreen(
                                                    scrollBehavior = sortingScroll,
                                                    bottomInset = 24.dp,
                                                    onOrderChanged = { refreshOrder() },
                                                )
                                                ROUTE_APPEARANCE -> AppearanceSettingsScreen(
                                                    scrollBehavior = appearanceScroll,
                                                    bottomInset = 24.dp,
                                                )
                                                ROUTE_GENERAL -> GeneralSettingsScreen(
                                                    scrollBehavior = generalScroll,
                                                    bottomInset = 24.dp,
                                                    onSetTaskExcludedFromRecents = { excluded ->
                                                        val am = getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
                                                        am.appTasks.forEach { it.setExcludeFromRecents(excluded) }
                                                    },
                                                )
                                                else -> AboutSettingsScreen(
                                                    scrollBehavior = aboutScroll,
                                                    bottomInset = 24.dp,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        },
                    )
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
 * 一个页签页：按「页」为单位横向摆位（Nexio 主 tab 的 `delta × 宽度` 公式）。
 */
@Composable
private fun TabPage(
    index: Int,
    offsetPages: () -> Float,
    codes: List<Entry>,
    queries: List<Entry>,
    scrollBehavior: Any?,
    onEntryClick: (Entry) -> Unit,
    onOpenRoute: (Int) -> Unit,
) {
    Box(Modifier.fillMaxSize().navTranslate(offsetPages)) {
        when (index) {
            0 -> HomeScreen(
                codes = codes,
                queries = queries,
                onEntryClick = onEntryClick,
                settingsScrollBehavior = scrollBehavior as? SharedScrollBehavior,
            )
            else -> SettingsScreen(
                settingsScrollBehavior = scrollBehavior as? NexioSharedScrollBehavior,
                bottomInset = 96.dp,
                                                            onOpenRoute = onOpenRoute,
                                                        )
        }
    }
}
