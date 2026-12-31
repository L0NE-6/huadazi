package dev.echoreply.app.ui.v8

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlin.math.abs
import kotlin.math.min

/**
 * EchoReply · UI v8 导航（方案 A 简洁版 + v7b 移动端网页）。
 *
 * - **方案 A**：底部浮动毛玻璃胶囊（选中项展开文字，未选只图标）；宽屏（>= 600dp）右侧毛玻璃竖轨
 *   + 悬停提示（Popup）+ 快捷操作（新建试答 / 导出配置）。毛玻璃与 v4 `ui/nav/EchoNav.kt` 同法：
 *   `drawBehind { clipPath(pill) { translate(-origin) { drawLayer(blurLayer) } } }` + 半透明底 + 描边。
 * - **v7b 移动端网页**：底部胶囊随滚动收放 —— [rememberV8CollapseState] 用 v7b 的规则
 *   （下滚累计 > 8dp 收起、上滚 > 8dp / 近顶 <= 48dp / expand() 展开；停顿 120ms 新段；
 *   280ms 动画 + 320ms 冷却；单次 |dy| > 视口忽略）驱动；`collapsed = true` 时收成底部居中的
 *   小胶囊（只显示当前项图标 + 名称，约 80×44dp，点击 `onExpand()`），宽 / 高 / 透明度用
 *   `animateDpAsState` / `AnimatedVisibility` 280ms ease-out `cubic-bezier(.22,1,.36,1)` 过渡。
 */

private data class V8NavEntry(val label: String, val icon: ImageVector)

/** 四个入口（顺序即 tab 下标）：总览 / 试答 / 模型 / 设置。只用 core 图标。 */
private val v8NavEntries: List<V8NavEntry> = listOf(
    V8NavEntry("总览", Icons.Default.Home),
    V8NavEntry("试答", Icons.Default.Edit),
    V8NavEntry("模型", Icons.Default.Star),
    V8NavEntry("设置", Icons.Default.Settings),
)

/** 站点缓动 `cubic-bezier(.22, 1, .36, 1)`（--ease-out）。 */
private val V8NavEaseOut: Easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

/** 收起 / 展开动画时长（v7b：280ms）。 */
private const val V8_FOLD_ANIM_MS: Int = 280

/** 动画结束后的冷却（v7b：320ms）。 */
private const val V8_FOLD_HOLD_MS: Long = 320L

/** 手指停顿间隔：超过它算新的一段滚动（v7b：120ms）。 */
private const val V8_FOLD_RESTART_GAP_NANOS: Long = 120_000_000L

/** 同方向累计阈值（v7b：8dp）。 */
private val V8FoldThreshold: Dp = 8.dp

/** 顶部「附近」范围：首项可见且偏移 <= 它时始终展开（v7b：48dp）。 */
private val V8FoldTopZone: Dp = 48.dp

/** 底栏尺寸：展开 56dp（4 项）/ 收起 44dp（小胶囊，约 80×44dp）。 */
private val V8BarHeightExpanded: Dp = 56.dp
private val V8BarHeightCollapsed: Dp = 44.dp
private val V8BarPad: Dp = 5.dp
private val V8BarItemHeightExpanded: Dp = 46.dp
private val V8BarItemHeightCollapsed: Dp = 34.dp

// ---------------------------------------------------------------------------
// 一、滚动收放状态机（v7b 逻辑，输入只有 LazyListState）
// ---------------------------------------------------------------------------

/** 底栏收放状态：`collapsed` 是否收起；`expand()` 轻点收起后的胶囊立即展开。 */
data class V8CollapseState(val collapsed: Boolean, val expand: () -> Unit)

/**
 * 给 [LazyListState] 挂上 v7b 的滚动收放规则（只观察这一个列表的滚动）：
 *
 * 1. 向下滚动累计超过 8dp → 收起；向上滚动累计超过 8dp → 展开；
 * 2. 回到顶部附近（首项可见且偏移 <= 48dp）→ 始终展开，向下也不收起；
 * 3. 轻点收起后的胶囊 → [V8CollapseState.expand] 立即展开（不等冷却）；
 * 4. 同方向累计位移判定，抖动不误触发；方向翻转就重新累计；
 * 5. 每次收起 / 展开后 320ms 冷却（对应 280ms 的折叠动画），冷却期内忽略方向切换；
 * 6. 停顿超过 120ms 视为新的一段滚动；一次超过一屏的位移（恢复位置 / 跳转）不计数。
 *
 * 滚动位移直接由 [LazyListState.layoutInfo] 的首个可见项（index / offset / size）推导：
 * `offset = 起始位置 - 滚动量 + 常量`，相邻两次采样的差值就是这一帧的滚动量；
 * 首项切换（index ± 1）时用上一项 / 当前项的 `size` 补齐跨项部分；多项跳变按程序跳转忽略。
 */
@Composable
fun rememberV8CollapseState(listState: LazyListState): V8CollapseState {
    val density = LocalDensity.current
    val thresholdPx = with(density) { V8FoldThreshold.toPx() }
    val topZonePx = with(density) { V8FoldTopZone.toPx() }
    val machine = remember(listState, thresholdPx, topZonePx) {
        V8CollapseMachine(
            thresholdPx = thresholdPx,
            viewportHeightPx = { listState.layoutInfo.viewportSize.height },
            nearTop = {
                listState.firstVisibleItemIndex == 0 &&
                    listState.firstVisibleItemScrollOffset <= topZonePx
            },
        )
    }
    LaunchedEffect(listState, machine) {
        snapshotFlow {
            val first = listState.layoutInfo.visibleItemsInfo.firstOrNull()
            if (first == null) {
                null
            } else {
                Triple(first.index, first.offset, first.size)
            }
        }
            .filterNotNull()
            .distinctUntilChanged()
            .collect { sample -> machine.onSample(sample.first, sample.second, sample.third) }
    }
    // collapsed 是快照状态：在调用方作用域里被读取，变化时调用方重组拿到新的 V8CollapseState。
    return V8CollapseState(
        collapsed = machine.collapsed,
        expand = { machine.expand() },
    )
}

/** v7b 滚动收放状态机：`dy > 0` 向下滚（收起），`dy < 0` 向上滚（展开）。 */
private class V8CollapseMachine(
    private val thresholdPx: Float,
    private val viewportHeightPx: () -> Int,
    private val nearTop: () -> Boolean,
) {
    var collapsed: Boolean by mutableStateOf(false)
        private set

    private var hasPrev = false
    private var prevIndex = 0
    private var prevOffset = 0
    private var prevSize = 0
    private var accumulated = 0f
    private var lockedUntilNanos = 0L
    private var lastEventNanos = 0L

    /** 收到一帧首个可见项采样：推导出滚动量后交给规则判定。 */
    fun onSample(index: Int, offset: Int, size: Int) {
        val now = System.nanoTime()
        // 顶部 48dp 内：始终展开（含程序跳回顶部）
        if (nearTop()) {
            accumulated = 0f
            if (collapsed) open(lock = false)
        }
        if (hasPrev) {
            val dy = when {
                index == prevIndex -> (prevOffset - offset).toFloat()
                index == prevIndex + 1 -> (prevSize + prevOffset - offset).toFloat()
                index == prevIndex - 1 -> (-size + prevOffset - offset).toFloat()
                else -> Float.NaN
            }
            if (!dy.isNaN()) onDelta(dy, now)
        }
        prevIndex = index
        prevOffset = offset
        prevSize = size
        hasPrev = true
    }

    private fun onDelta(dyPx: Float, now: Long) {
        if (dyPx == 0f) return
        // 一次超过一屏的位移：恢复位置 / 跳转章节之类的程序跳转，不计数
        val viewport = viewportHeightPx()
        if (viewport > 0 && abs(dyPx) > viewport) {
            accumulated = 0f
            return
        }
        // 顶部 48dp 内：始终展开，向下滚也不收起
        if (nearTop()) {
            accumulated = 0f
            if (collapsed) open(lock = false)
            return
        }
        // 停顿超过 120ms：新的一段，不把上一段的累计带进来
        if (now - lastEventNanos > V8_FOLD_RESTART_GAP_NANOS) accumulated = 0f
        lastEventNanos = now
        // 动画 + 冷却还没走完：忽略方向切换
        if (now < lockedUntilNanos) {
            accumulated = 0f
            return
        }
        // 方向翻转就重新累计：等价于「同方向连续滚动超过阈值」，抖动不会误触发
        if (accumulated != 0f && (accumulated > 0f) != (dyPx > 0f)) accumulated = 0f
        accumulated += dyPx
        when {
            accumulated >= thresholdPx -> {
                accumulated = 0f
                if (!collapsed) fold()
            }

            accumulated <= -thresholdPx -> {
                accumulated = 0f
                if (collapsed) open(lock = true)
            }
        }
    }

    /** 轻点收起后的胶囊：立即展开（不等冷却）。 */
    fun expand() {
        if (collapsed) open(lock = true)
    }

    private fun fold() {
        collapsed = true
        accumulated = 0f
        lockedUntilNanos = System.nanoTime() + V8_FOLD_HOLD_MS * 1_000_000L
    }

    private fun open(lock: Boolean) {
        collapsed = false
        accumulated = 0f
        lockedUntilNanos = if (lock) System.nanoTime() + V8_FOLD_HOLD_MS * 1_000_000L else 0L
    }
}

// ---------------------------------------------------------------------------
// 二、毛玻璃背景（与 v4 EchoNav 同法）
// ---------------------------------------------------------------------------

/**
 * 毛玻璃背景：圆角路径内重绘模糊内容层 → 叠半透明底（[V8Colors.glassTint]）→ 顶部高光 → 1dp 描边。
 *
 * [origin] 记录导航节点在根坐标系里的位置：内容层是在根原点 (0,0) 录制的，而 drawBehind 的坐标
 * 以节点自身左上角为原点，所以先按 (-origin) 平移再画，模糊出的内容才与导航背后的真实内容对齐。
 */
@Composable
private fun v8GlassBackground(
    blurLayer: GraphicsLayer?,
    origin: State<Offset>,
    corner: Dp,
): Modifier {
    val scheme = MaterialTheme.colorScheme
    val colors = LocalV8Colors.current
    val scrim = colors.glassTint
    val outline = colors.glassBorder
    val density = LocalDensity.current
    val cornerPx = with(density) { corner.toPx() }
    val strokePx = with(density) { 1.dp.toPx() }
    return Modifier.drawBehind {
        val r = min(cornerPx, size.minDimension / 2f)
        val radius = CornerRadius(r, r)
        val pill = Path().apply {
            addRoundRect(
                RoundRect(
                    left = 0f,
                    top = 0f,
                    right = size.width,
                    bottom = size.height,
                    topLeftCornerRadius = radius,
                    topRightCornerRadius = radius,
                    bottomRightCornerRadius = radius,
                    bottomLeftCornerRadius = radius,
                ),
            )
        }
        if (blurLayer != null) {
            val offset = origin.value
            clipPath(pill) {
                translate(left = -offset.x, top = -offset.y) {
                    drawLayer(blurLayer)
                }
            }
        }
        // 半透明底
        drawRoundRect(color = scrim, cornerRadius = radius)
        // 顶部高光（玻璃厚度）
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    scheme.surfaceBright.copy(alpha = 0.30f),
                    Color.Transparent,
                ),
                startY = 0f,
                endY = size.height * 0.55f,
            ),
            cornerRadius = radius,
        )
        // 1dp 描边
        drawRoundRect(color = outline, cornerRadius = radius, style = Stroke(width = strokePx))
    }
}

// ---------------------------------------------------------------------------
// 三、底部浮动毛玻璃胶囊（选中项展开文字；滚动收起成 80×44 小胶囊）
// ---------------------------------------------------------------------------

/**
 * 底部浮动毛玻璃胶囊导航（方案 A + v7b 滚动收放）。
 *
 * - `collapsed = false`：完整 4 项；选中项展开为「图标 + 名称」胶囊（accentSubtle 底 + accent 文字），
 *   未选只留图标（textSecondary）；
 * - `collapsed = true`：收成底部居中的小胶囊（只显示当前项图标 + 名称，约 80×44dp），整颗胶囊可点，
 *   点击调 [onExpand]；
 * - 宽 / 高走 `animateDpAsState`（280ms `cubic-bezier(.22,1,.36,1)`），条目的显隐与文字展开走
 *   `AnimatedVisibility`（fade + expand/shrink horizontally）。
 *
 * @param selected 当前 tab 下标
 * @param onSelect 切到另一个 tab
 * @param collapsed 是否收起（由 [rememberV8CollapseState] 驱动）
 * @param onExpand 轻点收起后的胶囊 → 展开
 * @param blurLayer 壳层录制的内容层（API < 31 传 null，自动降级为半透明底）
 */
@Composable
fun V8BottomBar(
    selected: Int,
    onSelect: (Int) -> Unit,
    collapsed: Boolean,
    onExpand: () -> Unit,
    blurLayer: GraphicsLayer?,
    modifier: Modifier = Modifier,
) {
    val origin = remember { mutableStateOf(Offset.Zero) }
    val shape = RoundedCornerShape(999.dp)
    val selectedIndex = selected.coerceIn(0, v8NavEntries.lastIndex)
    val barInteraction = remember { MutableInteractionSource() }
    val barPressed by barInteraction.collectIsPressedAsState()

    val barHeight by animateDpAsState(
        targetValue = if (collapsed) V8BarHeightCollapsed else V8BarHeightExpanded,
        animationSpec = tween(durationMillis = V8_FOLD_ANIM_MS, easing = V8NavEaseOut),
        label = "v8BarHeight",
    )
    val itemHeight by animateDpAsState(
        targetValue = if (collapsed) V8BarItemHeightCollapsed else V8BarItemHeightExpanded,
        animationSpec = tween(durationMillis = V8_FOLD_ANIM_MS, easing = V8NavEaseOut),
        label = "v8BarItemHeight",
    )
    val pillScale by animateFloatAsState(
        targetValue = if (collapsed && barPressed) 0.96f else 1f,
        animationSpec = tween(durationMillis = 120, easing = V8NavEaseOut),
        label = "v8BarPillScale",
    )

    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Box(
            modifier = Modifier
                .graphicsLayer {
                    scaleX = pillScale
                    scaleY = pillScale
                }
                .onGloballyPositioned { origin.value = it.positionInRoot() }
                .shadow(elevation = 12.dp, shape = shape, clip = false)
                .then(v8GlassBackground(blurLayer = blurLayer, origin = origin, corner = 999.dp))
                .height(barHeight)
                .clip(shape)
                .then(
                    if (collapsed) {
                        Modifier.clickable(
                            interactionSource = barInteraction,
                            indication = null,
                            role = Role.Button,
                            onClickLabel = "展开导航栏",
                            onClick = onExpand,
                        )
                    } else {
                        Modifier
                    }
                )
                .padding(V8BarPad),
            contentAlignment = Alignment.Center,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                v8NavEntries.forEachIndexed { index, entry ->
                    AnimatedVisibility(
                        visible = !collapsed || index == selectedIndex,
                        enter = fadeIn(
                            tween(durationMillis = V8_FOLD_ANIM_MS, easing = V8NavEaseOut),
                        ) + expandHorizontally(
                            animationSpec = tween(durationMillis = V8_FOLD_ANIM_MS, easing = V8NavEaseOut),
                            expandFrom = Alignment.Start,
                        ),
                        exit = fadeOut(tween(durationMillis = 120)) + shrinkHorizontally(
                            animationSpec = tween(durationMillis = V8_FOLD_ANIM_MS, easing = V8NavEaseOut),
                            shrinkTowards = Alignment.Start,
                        ),
                    ) {
                        V8BottomBarItem(
                            entry = entry,
                            selected = index == selectedIndex,
                            height = itemHeight,
                            onClick = if (collapsed) null else ({ onSelect(index) }),
                        )
                    }
                }
            }
        }
    }
}

/** 底部胶囊的一项：选中项展开「图标 + 名称」，未选只留图标；收起形态下整颗胶囊由外层接管点击。 */
@Composable
private fun V8BottomBarItem(
    entry: V8NavEntry,
    selected: Boolean,
    height: Dp,
    onClick: (() -> Unit)?,
) {
    val colors = LocalV8Colors.current
    val interaction = remember { MutableInteractionSource() }
    val background by animateColorAsState(
        targetValue = if (selected) colors.accentSubtle else Color.Transparent,
        animationSpec = tween(durationMillis = 220),
        label = "v8BottomBarItemBg",
    )
    val foreground by animateColorAsState(
        targetValue = if (selected) colors.accent else colors.textSecondary,
        animationSpec = tween(durationMillis = 220),
        label = "v8BottomBarItemFg",
    )
    val horizontalPadding by animateDpAsState(
        targetValue = if (selected) 12.dp else 0.dp,
        animationSpec = tween(durationMillis = 220, easing = V8NavEaseOut),
        label = "v8BottomBarItemPad",
    )
    Box(
        modifier = Modifier
            .height(height)
            .widthIn(min = 44.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(background)
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = interaction,
                        indication = null,
                        role = Role.Button,
                        onClick = onClick,
                    )
                } else {
                    Modifier
                }
            )
            .padding(horizontal = horizontalPadding),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = entry.icon,
                contentDescription = entry.label,
                tint = foreground,
                modifier = Modifier.size(22.dp),
            )
            AnimatedVisibility(
                visible = selected,
                enter = fadeIn(tween(durationMillis = 180, delayMillis = 40)) + expandHorizontally(
                    animationSpec = spring(dampingRatio = 0.75f, stiffness = 400f),
                    expandFrom = Alignment.Start,
                ),
                exit = fadeOut(tween(durationMillis = 90)) + shrinkHorizontally(
                    animationSpec = tween(durationMillis = 160),
                    shrinkTowards = Alignment.Start,
                ),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = entry.label,
                        style = V8Type.small,
                        color = foreground,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// 四、宽屏右侧毛玻璃竖轨 + 悬停提示 + 快捷操作
// ---------------------------------------------------------------------------

/** 宽屏右侧浮动毛玻璃竖轨：只留图标，鼠标 / 触控笔悬停时在图标左侧弹出名称提示。 */
@Composable
fun V8Rail(
    selected: Int,
    onSelect: (Int) -> Unit,
    blurLayer: GraphicsLayer?,
    modifier: Modifier = Modifier,
) {
    val origin = remember { mutableStateOf(Offset.Zero) }
    val shape = RoundedCornerShape(30.dp)
    val selectedIndex = selected.coerceIn(0, v8NavEntries.lastIndex)
    Column(
        modifier = modifier
            .onGloballyPositioned { origin.value = it.positionInRoot() }
            .shadow(elevation = 12.dp, shape = shape, clip = false)
            .then(v8GlassBackground(blurLayer = blurLayer, origin = origin, corner = 30.dp))
            .width(60.dp)
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        v8NavEntries.forEachIndexed { index, entry ->
            V8RailItem(
                entry = entry,
                selected = index == selectedIndex,
                onClick = { onSelect(index) },
            )
        }
    }
}

@Composable
private fun V8RailItem(entry: V8NavEntry, selected: Boolean, onClick: () -> Unit) {
    val colors = LocalV8Colors.current
    val scheme = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val background by animateColorAsState(
        targetValue = if (selected) colors.accentSubtle else Color.Transparent,
        animationSpec = tween(durationMillis = 200),
        label = "v8RailItemBg",
    )
    val foreground by animateColorAsState(
        targetValue = if (selected) colors.accent else colors.textSecondary,
        animationSpec = tween(durationMillis = 200),
        label = "v8RailItemFg",
    )
    val tooltip = remember { MutableTransitionState(false) }
    tooltip.targetState = hovered
    val density = LocalDensity.current

    Box(
        modifier = Modifier
            .size(46.dp)
            .clip(CircleShape)
            .background(background)
            .hoverable(interaction)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = entry.icon,
            contentDescription = entry.label,
            tint = foreground,
            modifier = Modifier.size(22.dp),
        )
        if (tooltip.currentState || tooltip.targetState) {
            Popup(
                alignment = Alignment.CenterEnd,
                offset = IntOffset(x = -with(density) { 54.dp.roundToPx() }, y = 0),
                properties = PopupProperties(focusable = false),
            ) {
                AnimatedVisibility(
                    visibleState = tooltip,
                    enter = fadeIn(tween(durationMillis = 120)),
                    exit = fadeOut(tween(durationMillis = 90)),
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = scheme.inverseSurface,
                    ) {
                        Text(
                            text = entry.label,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            color = scheme.inverseOnSurface,
                            style = V8Type.label,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

/** 导航旁的快捷操作：新建试答 / 导出配置。宽屏竖排（竖轨左侧），窄屏横排（页头右上）。 */
@Composable
fun V8QuickActions(
    onNewReply: () -> Unit,
    onExport: () -> Unit,
    vertical: Boolean,
    modifier: Modifier = Modifier,
) {
    if (vertical) {
        Column(
            modifier = modifier,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            V8QuickActionButton(icon = Icons.Default.Add, label = "新建试答", onClick = onNewReply)
            V8QuickActionButton(icon = Icons.Default.Share, label = "导出配置", onClick = onExport)
        }
    } else {
        Row(
            modifier = modifier,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            V8QuickActionButton(icon = Icons.Default.Add, label = "新建试答", onClick = onNewReply)
            V8QuickActionButton(icon = Icons.Default.Share, label = "导出配置", onClick = onExport)
        }
    }
}

@Composable
private fun V8QuickActionButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
) {
    val colors = LocalV8Colors.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.92f else 1f,
        animationSpec = tween(durationMillis = 120, easing = V8NavEaseOut),
        label = "v8QuickActionScale",
    )
    Box(
        modifier = Modifier
            .size(40.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .background(colors.surface)
            .border(width = 1.dp, color = colors.border, shape = CircleShape)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = colors.textSecondary,
            modifier = Modifier.size(20.dp),
        )
    }
}
