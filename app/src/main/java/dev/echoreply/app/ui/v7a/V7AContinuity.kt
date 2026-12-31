@file:OptIn(androidx.compose.animation.ExperimentalSharedTransitionApi::class)

package dev.echoreply.app.ui.v7a

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

/**
 * v7a 的界面连续性核心（vibedesign.tips/zh/015-ui-continuity）。
 *
 * 三条通用原则落成可复用的积木：
 * 1. 识别共享元素 —— [v7aSharedElement] / [v7aSharedBounds] 走 Compose 的
 *    `SharedTransitionLayout`：同一个 key 的元素直接从旧坐标过渡到新坐标；
 * 2. 新内容延后进场 —— [V7ADelayedReveal]：共享元素移动过半（≈290ms）后，正文才淡入上移；
 * 3. 返回沿原路还原 —— 共享元素在反向状态切换时沿同一轨迹逆向收回；
 *    详情页另有顶部下拉（见 V7AHome.kt 的 V7ADetailScreen）触发同一条逆向过渡。
 *
 * 节奏取自参考页面：`580ms cubic-bezier(.32,.72,0,1)`（起步快、收尾长，全程 < 1 秒），
 * 分段控件 / 标签栏胶囊用参考站点的 `--ease-out`（`.22,1,.36,1`）与双 spring 实现
 * 「选中胶囊先伸展，再落位」。
 */
object V7AMotion {
    /** 参考页面签名曲线：起步快、收尾长。 */
    val EaseOut: CubicBezierEasing = CubicBezierEasing(0.32f, 0.72f, 0f, 1f)

    /** 参考站点的 `--ease-out`（分段胶囊 / 颜色过渡用）。 */
    val EaseQuick: CubicBezierEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

    /** 共享元素全程：580ms（参考 demo 的 `580ms cubic-bezier(.32,.72,0,1)`）。 */
    const val ContinuityMillis: Int = 580

    /** 新内容延后进场：等共享元素移动过半（580 / 2 ≈ 290ms）后再淡入。 */
    const val RevealDelayMillis: Int = 280

    /** 参考 demo：滚动 64 → 标题收入顶栏。 */
    val CollapseDistance: Dp = 64.dp

    /** 共享元素边界的统一时间曲线。 */
    val BoundsTransform: BoundsTransform = object : BoundsTransform {
        override fun transform(initialBounds: Rect, targetBounds: Rect): FiniteAnimationSpec<Rect> =
            tween(durationMillis = ContinuityMillis, easing = EaseOut)
    }

    /** 胶囊前缘（运动方向的那条边）：快 spring，先冲出去。 */
    val StretchFast: SpringSpec<Float> = spring(dampingRatio = 0.74f, stiffness = 820f)

    /** 胶囊后缘：慢 spring，慢半拍跟上 → 胶囊先被拉长，再落位。 */
    val StretchSlow: SpringSpec<Float> = spring(dampingRatio = 0.92f, stiffness = 200f)

    /** 共享元素容器在状态切换时的内容淡入 / 淡出。 */
    val SharedEnter: EnterTransition = fadeIn(tween(durationMillis = 260, easing = EaseQuick))
    val SharedExit: ExitTransition = fadeOut(tween(durationMillis = 160, easing = EaseQuick))

    /** 新内容收起的淡出（进场由 [V7ADelayedReveal] 带延迟构造）。 */
    val RevealExit: ExitTransition = fadeOut(tween(durationMillis = 140, easing = EaseQuick))
}

/** 共享元素的 key 约定：列表行与详情页用同一个 key 才能对上。 */
object V7AContinuityKeys {
    /** 列表页顶栏标题 ↔ 详情页返回按钮文字。 */
    const val NAV_TITLE: String = "v7a:nav-title"

    /** 内容区搜索框 ↔ 顶栏搜索框（Search 场景）。 */
    const val SEARCH_FIELD: String = "v7a:search-field"

    /** 行标题 ↔ 详情页大标题。 */
    fun title(scenarioId: String): String = "v7a:title:$scenarioId"

    /** 行卡片 ↔ 详情页头图卡片。 */
    fun card(scenarioId: String): String = "v7a:card:$scenarioId"

    /** 行图标方块 ↔ 头图图标方块。 */
    fun icon(scenarioId: String): String = "v7a:icon:$scenarioId"
}

/** 当前组合树里的 [SharedTransitionScope]（由 [V7AContinuityHost] 提供）。 */
@OptIn(ExperimentalSharedTransitionApi::class)
val LocalV7ASharedTransitionScope = staticCompositionLocalOf<SharedTransitionScope?> { null }

/**
 * 连续性宿主：包一层 `SharedTransitionLayout` 并把 scope 放进 CompositionLocal，
 * 这样列表行、详情页、搜索框等任意深度的组件都能直接挂共享元素修饰符。
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun V7AContinuityHost(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    SharedTransitionLayout(modifier = modifier) {
        CompositionLocalProvider(LocalV7ASharedTransitionScope provides this) {
            content()
        }
    }
}

/**
 * 共享元素（`Modifier.sharedElement`）：元素本身在两个状态里都存在，
 * 边界按 [V7AMotion.BoundsTransform]（580ms 起步快收尾长）从旧坐标过渡到新坐标，内容随之缩放。
 *
 * 不在 [V7AContinuityHost] 内、或没有 [AnimatedVisibilityScope] 时原样返回（优雅退化）。
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun Modifier.v7aSharedElement(
    key: Any,
    animatedVisibilityScope: AnimatedVisibilityScope?,
    boundsTransform: BoundsTransform = V7AMotion.BoundsTransform,
    placeHolderSize: SharedTransitionScope.PlaceHolderSize = SharedTransitionScope.PlaceHolderSize.animatedSize,
): Modifier {
    if (animatedVisibilityScope == null) return this
    val shared = LocalV7ASharedTransitionScope.current ?: return this
    val state = shared.rememberSharedContentState(key)
    return with(shared) {
        this@v7aSharedElement.sharedElement(
            state,
            animatedVisibilityScope,
            boundsTransform,
            placeHolderSize,
        )
    }
}

/**
 * 共享容器（`Modifier.sharedBounds`）：容器在两个状态里都存在，但内部内容不同
 * （行卡片 → 详情页头图卡片、内容区搜索框 → 顶栏搜索框）。
 * 边界连续变形，内容按 [enter] / [exit] 淡入淡出。
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun Modifier.v7aSharedBounds(
    key: Any,
    animatedVisibilityScope: AnimatedVisibilityScope?,
    boundsTransform: BoundsTransform = V7AMotion.BoundsTransform,
    enter: EnterTransition = V7AMotion.SharedEnter,
    exit: ExitTransition = V7AMotion.SharedExit,
    resizeMode: SharedTransitionScope.ResizeMode = SharedTransitionScope.ResizeMode.ScaleToBounds(),
    placeHolderSize: SharedTransitionScope.PlaceHolderSize = SharedTransitionScope.PlaceHolderSize.animatedSize,
): Modifier {
    if (animatedVisibilityScope == null) return this
    val shared = LocalV7ASharedTransitionScope.current ?: return this
    val state = shared.rememberSharedContentState(key)
    return with(shared) {
        this@v7aSharedBounds.sharedBounds(
            state,
            animatedVisibilityScope,
            enter,
            exit,
            boundsTransform,
            resizeMode,
            placeHolderSize,
        )
    }
}

/**
 * 选中胶囊（分段控件 / 标签栏共用）：**选中胶囊先伸展，再落位**。
 *
 * 做法：胶囊有两条边（前缘 / 后缘）。切换时运动方向的那条边用快 spring 先冲出去，
 * 另一条边用慢 spring 慢半拍跟上——胶囊先被拉长跨过旧位置与新位置，再收缩落进新槽位。
 * 位置与宽度都在 `graphicsLayer` 里读状态，动画帧不触发重组。
 *
 * 调用方在 Box 里用 `Modifier.matchParentSize()` 铺满，胶囊按 [itemCount] 等分槽位。
 */
@Composable
fun V7AStretchCapsule(
    selectedIndex: Int,
    itemCount: Int,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    shape: Shape = RoundedCornerShape(18.dp),
    fastSpec: SpringSpec<Float> = V7AMotion.StretchFast,
    slowSpec: SpringSpec<Float> = V7AMotion.StretchSlow,
) {
    if (itemCount <= 0) return
    val colors = LocalV7AColors.current
    val fill = if (color == Color.Unspecified) colors.primary.copy(alpha = 0.12f) else color

    // 两条边在「槽位坐标」里的位置：胶囊占 [lead, trail]，宽度 = trail - lead 个槽位。
    val lead = remember { Animatable(selectedIndex.toFloat()) }
    val trail = remember { Animatable(selectedIndex + 1f) }
    var previous by remember { mutableIntStateOf(selectedIndex) }

    LaunchedEffect(selectedIndex) {
        if (selectedIndex == previous) return@LaunchedEffect
        val forward = selectedIndex > previous
        previous = selectedIndex
        coroutineScope {
            if (forward) {
                // 向右移动：右缘（前缘）先冲，左缘（后缘）慢半拍 → 先伸展，再落位
                launch { trail.animateTo(selectedIndex + 1f, fastSpec) }
                launch { lead.animateTo(selectedIndex.toFloat(), slowSpec) }
            } else {
                // 向左移动：左缘（前缘）先冲，右缘（后缘）慢半拍
                launch { lead.animateTo(selectedIndex.toFloat(), fastSpec) }
                launch { trail.animateTo(selectedIndex + 1f, slowSpec) }
            }
        }
    }

    BoxWithConstraints(modifier = modifier) {
        val slot: Dp = maxWidth / itemCount
        val slotPx = with(LocalDensity.current) { slot.toPx() }
        Box(
            modifier = Modifier
                .width(slot)
                .fillMaxHeight()
                .graphicsLayer {
                    translationX = slotPx * lead.value
                    scaleX = (trail.value - lead.value).coerceAtLeast(0.01f)
                    transformOrigin = TransformOrigin(0f, 0.5f)
                }
                .clip(shape)
                .background(fill),
        )
    }
}

/**
 * 新内容延后进场：仅在详情页出现的内容（正文、数据卡、要点）等共享元素移动过半后再淡入上移，
 * 避免同时变化分散注意力。
 */
@Composable
fun V7ADelayedReveal(
    visible: Boolean,
    modifier: Modifier = Modifier,
    delayMillis: Int = V7AMotion.RevealDelayMillis,
    content: @Composable ColumnScope.() -> Unit,
) {
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = fadeIn(
            tween(durationMillis = 300, delayMillis = delayMillis, easing = V7AMotion.EaseQuick),
        ) + slideInVertically(
            animationSpec = tween(durationMillis = 300, delayMillis = delayMillis, easing = V7AMotion.EaseQuick),
        ) { height -> height / 14 },
        exit = V7AMotion.RevealExit,
    ) {
        Column(content = content)
    }
}
