package com.haooz.chedule.ui.navigation

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.layout.layout
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.platform.LocalDensity
import com.haooz.chedule.ui.effects.motion.OobeQuartOutSoftStartEasing
import com.haooz.chedule.ui.effects.motion.SecondaryPageExitEasing
import com.haooz.chedule.ui.utils.rememberScreenCornerRadiiPx
import com.haooz.chedule.ui.utils.toShape
import kotlin.math.roundToInt
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

// ─────────────────────────────────────────────────────────────────────────────
// 二级页转场：整块从 Nexio 1.7.0 搬来，未做任何参数或曲线上的改动。
//
// 来源（逐字对照，可 diff）：
//   nexio_schedule-v1.7.0-1113/ui-shared/src/commonMain/kotlin/com/haooz/chedule/ui/navigation/
//       NavTransitionState.kt   ← NavTransitionState / MainLayerTransition / NAV_PARALLAX
//       AppNavHost.kt           ← PageLayer / skipDrawWhen / NAV_* 常量 / 视差与黑幕摆位
//
// 唯一的改动是把路由类型从 AppRoute 换成 Int（本项目只有「设置 / 入口排序」两页），
// 以及把 SaveableStateHolder 那套换成 MainActivity 里的 key(route)。几何、时长、
// 缓动、黑幕、圆角裁切、暂停绘制策略全部与 1.7.0 一致。
// ─────────────────────────────────────────────────────────────────────────────

/**
 * 主界面转场的「静止脉冲」。
 *
 * [MainLayerTransition] 用 `Modifier.layout` 平移整棵主界面树：**转场进行中整层向左平移是设计**，
 * 卡片玻璃要相对卡片不动（纹理跟着整层一起走），逐帧重绘没有意义。
 */
val LocalMainLayerRedrawSignal = staticCompositionLocalOf<() -> Unit> { {} }

/** 主界面整层的转场位移（px，负 = 左移），供「按窗口坐标采壁纸」的玻璃补回。 */
@Stable
class MainLayerTranslation {
    var dxPx: Float = 0f
}

val LocalMainLayerTranslation = staticCompositionLocalOf { MainLayerTranslation() }

/**
 * 转场进度持有者（0 = 起始，1 = 完成）。两份：[SecondaryNav] 的栈顶进度，和主界面（main）的首层进度
 * —— 主界面是常驻底座、不进转场容器，视差只能由宿主施加，故进度提到两边都够得着的高度。
 *
 * 主界面那份只有 depth 跨越 0/1 的转场才驱动；更深的 push/pop 期间保持不变。
 */
@Stable
class NavTransitionState(initialValue: Float = 0f) {
    // 显式 .floatValue：委托操作符只在 @Composable 上下文可用，这是个普通类
    private val raw = mutableFloatStateOf(initialValue)

    /**
     * 当前进度 0..1。
     *
     * ⚠ 只能在 layout / draw 的 lambda 里读 —— 组合期读会让整页每帧重组。
     */
    val value: Float get() = raw.floatValue

    /**
     * 突变代数：每次 [snapTo] / 新的一次 [animateTo] 都自增；正在跑的动画发现代数变了就不再落值，返回 false。
     *
     * 没有它，被打断的入场动画下一帧会把手势落的值盖回去（等价于旧版 `Animatable` 的 `MutatorMutex`）。
     */
    private var mutation = 0

    /**
     * 从**当前值**续播到 [target]，不跳回起点。
     *
     * @return true = 完整播到了 [target]；false = 中途被 [snapTo] 或新的一次 [animateTo] 挤掉。
     */
    suspend fun animateTo(target: Float, spec: AnimationSpec<Float>): Boolean {
        val token = ++mutation
        animate(
            initialValue = raw.floatValue,
            targetValue = target,
            initialVelocity = 0f,
            animationSpec = spec,
        ) { value, _ -> if (token == mutation) raw.floatValue = value }
        return token == mutation
    }

    /** 直接落值（不播动画），并挤掉正在跑的动画。 */
    fun snapTo(target: Float) {
        mutation++
        raw.floatValue = target.coerceIn(0f, 1f)
    }
}

/**
 * 转场视差系数。主界面的 [MainLayerTransition] 与栈内下层页视差必须共用同一个值，
 * 否则 push 时两层位移对不上、看着像「底下滑了一半」。
 */
const val NAV_PARALLAX = 0.24f

/**
 * 记住一个 [NavTransitionState]。
 *
 * `initialValue` 只在首次组合时生效：栈被恢复成非空时应已是「被盖住」的 1，不能从 0 起步白播一次进入动画。
 */
@Composable
fun rememberNavTransitionState(initialValue: Float = 0f): NavTransitionState =
    remember { NavTransitionState(initialValue) }

/**
 * 二级页转场的观感常量（Nexio 1.7.0 原值）。
 */
const val NAV_ENTER_DURATION = 600
const val NAV_EXIT_DURATION = 320
const val NAV_BG_DIM = 0.42f

/** 入场：更晚进入减速，尾段拖得更长更慢（Nexio `OobeQuartOutSoftStartEasing`）。 */
val NAV_ENTER_EASING = OobeQuartOutSoftStartEasing

/** 退出：起步更缓，后段正常滑出（Nexio `SecondaryPageExitEasing`）。 */
val NAV_EXIT_EASING = SecondaryPageExitEasing

/**
 * 主界面外层容器：按 [NavTransitionState] 施加视差，把子页之间的转场观感补到 main ↔ 首层子页这一段。
 * 压暗不在这里做 —— 统一由叠加层的全屏黑幕负责，否则首层会 42% 叠 42%。
 *
 * ⚠ 位移用 `Modifier.layout` 自己 place：`offset` 把位移写进 constraints 导致整棵主界面树每帧
 * re-measure（pager / 玻璃采样跟着重测必掉帧）；`graphicsLayer { translationX }` 不重测但套离屏
 * layer，可能干扰页内 `layerBackdrop` 采样。
 */
@Composable
fun MainLayerTransition(
    state: NavTransitionState,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    // 只在「转场结束、主界面回到 0」时递增一次。draw 期订阅的是这个离散值：
    // 转场中间帧它不变 ⇒ 卡片一次都不重绘；动画落到 0 才补一帧重采样。
    val settledEpoch = remember { mutableIntStateOf(0) }
    LaunchedEffect(state) {
        var wasSettled = true
        snapshotFlow { state.value }.collect { v ->
            val settled = v <= 0.001f
            if (settled && !wasSettled) settledEpoch.intValue++
            wasSettled = settled
        }
    }
    // 稳定引用：组合期绝不读快照值（否则整棵主界面随转场每帧重组）
    val redraw: () -> Unit = remember(state) { { settledEpoch.intValue } }
    // 当前整层位移，写在 layout 期、由玻璃在 draw 期读
    val translation = remember { MainLayerTranslation() }
    CompositionLocalProvider(
        LocalMainLayerRedrawSignal provides redraw,
        LocalMainLayerTranslation provides translation,
    ) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .layout { measurable, constraints ->
                    // 原样 measure：不把位移写进 constraints，子节点才不会被迫重测
                    val placeable = measurable.measure(constraints)
                    val dx = (-NAV_PARALLAX * state.value * placeable.width).roundToInt()
                    // 供玻璃采样补偿；非快照写，不触发任何失效
                    translation.dxPx = dx.toFloat()
                    layout(placeable.width, placeable.height) {
                        placeable.place(dx, 0)
                    }
                },
        ) { content() }
    }
}

/**
 * 二级页栈 + 转场驱动。
 *
 * 与 Nexio 的差别只有一处：Nexio 的栈是 `AppRoute` 全集、每层 saveable 状态由
 * `SaveableStateHolder` 托管；这里只有「设置 / 入口排序」两页，路由直接用 Int
 * （2 = 设置、3 = 排序），栈本身按列表存盘。push / pop 的进度推进与收尾逻辑照 [AppNavHost]。
 */
@Stable
class SecondaryNav(initial: List<Int> = emptyList()) {

    val routes: MutableList<Int> = mutableStateListOf<Int>().also { it.addAll(initial) }

    val progress = NavTransitionState(if (initial.isEmpty()) 0f else 1f)

    /**
     * 主界面（页签层）的首层进度：主界面不在转场容器里，它的视差只能由宿主自己施加。
     * 只在 depth 跨越 0/1 时驱动，更深的 push/pop 期间保持不变。
     */
    val mainProgress = NavTransitionState(if (initial.isEmpty()) 0f else 1f)

    /** pop 期间还在播退场的那一层：已出栈，但要把它画完。 */
    var exiting by mutableStateOf<Int?>(null)
        private set

    val depth: Int get() = routes.size

    val topRoute: Int? get() = routes.lastOrNull()

    suspend fun push(route: Int) {
        if (routes.lastOrNull() == route) return
        val first = routes.isEmpty()
        // 出场没播完又点进别的页：同帧摘掉那一层；换了 route 才归零推入（Nexio 同款处理）
        val interrupted = exiting
        exiting = null
        if (interrupted != route) progress.snapTo(0f)
        if (first) mainProgress.snapTo(0f)
        routes.add(route)
        coroutineScope {
            launch { progress.animateTo(1f, tween(NAV_ENTER_DURATION, easing = NAV_ENTER_EASING)) }
            // 首层 push：被推的是主界面（常驻底座），视差由宿主施加
            if (first) {
                launch { mainProgress.animateTo(1f, tween(NAV_ENTER_DURATION, easing = NAV_ENTER_EASING)) }
            }
        }
    }

    suspend fun pop() {
        val popped = routes.removeLastOrNull() ?: return
        // 出栈只是「移出栈」，不立刻销毁：那一层还要把退出动画画完
        exiting = popped
        settleExit()
    }

    /** 出场收尾：从当前进度续播到 0，**完整播完**才把这一层摘掉。 */
    private suspend fun settleExit() {
        val layer = exiting ?: return
        val finished = coroutineScope {
            val exit = async {
                progress.animateTo(0f, tween(NAV_EXIT_DURATION, easing = NAV_EXIT_EASING))
            }
            // 首层 pop：被推的是主界面（常驻底座），视差由宿主施加
            if (routes.isEmpty()) {
                launch { mainProgress.animateTo(0f, tween(NAV_EXIT_DURATION, easing = NAV_EXIT_EASING)) }
            }
            exit.await()
        }
        // 播到一半又 push 了新页时不比对，会把新页的入场动画掐掉
        if (layer != exiting) return
        if (finished) {
            // 同帧收尾：只清 exiting 而 p 停在 0 的话，新栈顶会被摆到屏外
            exiting = null
            progress.snapTo(1f)
        }
    }
}

@Composable
fun rememberSecondaryNav(): SecondaryNav {
    val saver: Saver<SecondaryNav, Any> = listSaver(
        save = { it.routes.toList() },
        restore = { SecondaryNav(it) },
    )
    return rememberSaveable(saver = saver) { SecondaryNav() }
}

/** 转场的层级视图：栈内各层 +（pop 期间）正在退场的那层，末位 = 最上层。 */
val SecondaryNav.layers: List<Int>
    get() = buildList {
        addAll(routes)
        exiting?.let { add(it) }
    }

// ─────────────────────────── 层容器 ───────────────────────────

/**
 * 按「占自身宽度的比例」横向摆位的一层（Nexio `PageLayer`，逐字）。
 *
 * ⚠ 修饰符顺序不能改（Nexio 踩过的坑）：
 * - 黑幕放最外层：内层坐标系跟着页面平移，放里面黑幕会跟着滑走；
 *   同时黑幕画在内容**之下**，页面滑进来时才把它盖住 —— 正好是「先压暗、再揭开」。
 * - 圆角裁切放最内层：圆角才长在页面自己的角上，放外层则锚在屏幕四角，看起来等于没生效。
 */
@Composable
fun NavPageLayer(
    fraction: () -> Float,
    paused: () -> Boolean = { false },
    clipShape: Shape? = null,
    /** 非 null 时在本层内容**之下**画一层全屏黑幕（只给栈顶传）。 */
    scrimAlpha: (() -> Float)? = null,
    inFlight: () -> Boolean = { false },
    content: @Composable () -> Unit,
) {
    Box(
        Modifier
            .fillMaxSize()
            // 暂停绘制：层还在组合里（状态、协程全活着），只是不进渲染管线 —— 等价 stop 的
            // Activity 不画窗口。放最外层：暂停时连内层 clip 都跳过。
            .skipDrawWhen(paused)
            .then(
                if (scrimAlpha == null) {
                    Modifier
                } else {
                    Modifier.drawBehind {
                        val a = scrimAlpha()
                        if (a > 0.001f) drawRect(Color.Black.copy(alpha = a))
                    }
                },
            )
            .navTranslate(fraction)
            .clipDuringTransition(clipShape, inFlight),
    ) { content() }
}

/**
 * 按「占自身宽度的比例」横向摆位。
 *
 * ⚠ 用 `Modifier.layout` 自己 place：`offset` 把位移写进 constraints，子节点每帧真正 re-measure
 * （列表 / 玻璃采样跟着重测必掉帧）；`graphicsLayer { translationX }` 不重测但套离屏 layer，
 * 会干扰页内 layerBackdrop 采样。
 */
fun Modifier.navTranslate(fraction: () -> Float): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints)
    layout(placeable.width, placeable.height) {
        placeable.place((fraction() * placeable.width).roundToInt(), 0)
    }
}

/** 转场中间态才把页面裁成 [shape]，到位后恢复直角。 */
fun Modifier.clipDuringTransition(shape: Shape?, inFlight: () -> Boolean): Modifier =
    if (shape == null) this else this then TransitionClipElement(shape, inFlight)

private data class TransitionClipElement(
    private val shape: Shape,
    private val inFlight: () -> Boolean,
) : ModifierNodeElement<TransitionClipNode>() {
    override fun create() = TransitionClipNode(shape, inFlight)

    override fun update(node: TransitionClipNode) {
        node.shape = shape
        node.inFlight = inFlight
    }
}

private class TransitionClipNode(
    var shape: Shape,
    var inFlight: () -> Boolean,
) : Modifier.Node(), DrawModifierNode {
    private val path = Path()

    // inFlight() 在这里读进度 → 只 invalidate draw，不触发重组
    override fun ContentDrawScope.draw() {
        if (!inFlight() || size.isEmpty()) {
            drawContent()
            return
        }
        path.rewind()
        path.addOutline(shape.createOutline(size, layoutDirection, this))
        clipPath(path) { this@draw.drawContent() }
    }
}

/**
 * 暂停绘制（「整栈常驻」策略的一半，另一半是栈内每层都保持组合）。
 *
 * [paused] 在 draw 阶段读，恢复时由快照观察自动失效重画；[SkipDrawElement.update] 里还要显式
 * `invalidateDraw()`：pop 刚结束时某层从「更深层」升为「栈顶」，paused lambda 换了引用但没有任何
 * 进度帧在跑，不显式失效就没人重画。
 */
fun Modifier.skipDrawWhen(paused: () -> Boolean): Modifier = this then SkipDrawElement(paused)

private data class SkipDrawElement(
    private val paused: () -> Boolean,
) : ModifierNodeElement<SkipDrawNode>() {
    override fun create() = SkipDrawNode(paused)

    override fun update(node: SkipDrawNode) {
        node.paused = paused
        node.invalidateDraw()
    }
}

private class SkipDrawNode(
    var paused: () -> Boolean,
) : Modifier.Node(), DrawModifierNode {
    override fun ContentDrawScope.draw() {
        if (!paused()) drawContent()
        // paused 时什么都不画：组合、状态、协程全部保留，只是不进渲染
    }
}

/**
 * 转场中间态的屏幕圆角（Nexio `AppNavHost` 原样）：
 * 读系统物理圆角，读不到（直角屏）就不裁 —— 不自己补一个兜底半径。
 */
@Composable
fun rememberTransitionCornerShape(): Shape? {
    val cornerRadiusPx = rememberScreenCornerRadiiPx()
    val density = LocalDensity.current
    return remember(cornerRadiusPx, density) {
        if (cornerRadiusPx.maxRadius > 0f) cornerRadiusPx.toShape(density) else null
    }
}

/**
 * 页签「翻页」动画：Nexio `SwitchSpecPages` —— 无回弹弹簧、刚度 320。
 *
 * 页签切换不是 tween 而是弹簧：连点两下时第二下接的是当前速度，不会顿一下重头播。
 */
val TAB_SWITCH_SPEC: AnimationSpec<Float> = spring(
    dampingRatio = Spring.DampingRatioNoBouncy,
    stiffness = 320f,
    visibilityThreshold = 5e-5f,
)

/** 页签位置持有者：位移单位是「页」，屏上位置 = [value]。 */
@Stable
class TabSwitchState(initialPage: Int) {

    val position = Animatable(initialPage.toFloat())

    val value: Float get() = position.value

    /** 当前页（过半即算翻过去）。 */
    val currentPage: Int by derivedStateOf { value.roundToInt() }

    val isAnimating: Boolean get() = position.isRunning

    suspend fun animateTo(page: Int) {
        if (position.value != page.toFloat()) {
            position.animateTo(page.toFloat(), TAB_SWITCH_SPEC)
        }
    }

    suspend fun snapTo(page: Int) = position.snapTo(page.toFloat())
}

@Composable
fun rememberTabSwitchState(initialPage: Int): TabSwitchState = remember { TabSwitchState(initialPage) }
