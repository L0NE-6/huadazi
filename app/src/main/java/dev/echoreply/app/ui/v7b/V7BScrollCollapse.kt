package dev.echoreply.app.ui.v7b

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlin.math.abs

/** 收起 / 展开动画时长：站点一步 280ms（ease-out，对称）。 */
internal const val V7B_FOLD_ANIM_MS: Int = 280

/** 动画结束后再多等的冷却：320ms 后才允许反向切换（站点：320ms for a 280ms fold）。 */
internal const val V7B_FOLD_HOLD_MS: Long = 320L

/** 站点缓动 `cubic-bezier(.22, 1, .36, 1)`（--ease-out）。 */
internal val V7BEaseOut: Easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

/**
 * v7b · 底栏随滚动收放的状态机（严格按站点规则实现）。
 *
 * 规则（vibedesign.tips No.023 · 把顶部 Tab 移到底部，随滚动收放）：
 * 1. 向下滚动累计超过 [threshold]（8dp）→ 收起；
 * 2. 向上滚动累计超过 [threshold]（8dp）→ 展开；
 * 3. 回到顶部附近（首项可见且偏移 ≤ 48dp）→ 始终展开，向下也不收起；
 * 4. 轻点收起后的胶囊 → 立即展开（[expand]）；
 * 5. 忽略手指轻微抖动：用「同方向累计位移」判定，而不是每帧 dy 的正负；
 * 6. 动画期间不响应反方向切换：每次收起 / 展开后 320ms 冷却，冷却结束才接受反向；
 * 7. 一次超过一屏的位移（恢复位置、跳转章节等程序跳转）与两端回弹（列表消费为 0）不计数。
 *
 * 计数来源是列表自己的嵌套滚动回调（`onPostScroll` 的 consumed.y），所以只统计
 * 底栏所属页面的滚动；正值 = 向下滚动（内容上移），负值 = 向上滚动。
 */
@Stable
class CollapseState internal constructor(
    private val enabled: Boolean,
    private val thresholdPx: Float,
    private val holdMillis: Long,
    private val nearTop: () -> Boolean,
    private val viewportHeightPx: () -> Int,
) {
    /** 是否处于收起形态（底栏收拢为屏幕正中的小胶囊）。 */
    var collapsed: Boolean by mutableStateOf(false)
        private set

    /** 当前方向累计的滚动位移（px，向下为正）。 */
    private var accumulated: Float = 0f

    /** 冷却截止时间（System.nanoTime）：冷却期内不响应反向切换。 */
    private var lockedUntilNanos: Long = 0L

    /** 上一次滚动事件的时间：停顿超过 120ms 视为新的一段。 */
    private var lastEventNanos: Long = 0L

    /** 挂到 LazyColumn 上的嵌套滚动连接：只观察它消费掉的滚动量。 */
    internal val connection: NestedScrollConnection = object : NestedScrollConnection {
        override fun onPostScroll(
            consumed: Offset,
            available: Offset,
            source: NestedScrollSource,
        ): Offset {
            if (consumed.y != 0f) onScrollDelta(consumed.y)
            return Offset.Zero
        }
    }

    internal fun onScrollDelta(dyPx: Float) {
        if (!enabled || dyPx == 0f) return
        val now = System.nanoTime()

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
        if (now - lastEventNanos > RESTART_GAP_NANOS) accumulated = 0f
        lastEventNanos = now

        // 动画（280ms）+ 余量（合计 320ms）还没走完：忽略方向切换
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

    /** 回到顶部附近（由 [rememberCollapseState] 的 snapshotFlow 推送）。 */
    internal fun onNearTopChanged(value: Boolean) {
        if (!value) return
        accumulated = 0f
        if (collapsed) open(lock = false)
    }

    private fun fold() {
        collapsed = true
        accumulated = 0f
        lockedUntilNanos = System.nanoTime() + holdMillis * 1_000_000L
    }

    private fun open(lock: Boolean) {
        collapsed = false
        accumulated = 0f
        lockedUntilNanos = if (lock) System.nanoTime() + holdMillis * 1_000_000L else 0L
    }

    private companion object {
        /** 手指停顿间隔：超过它算新的一段滚动。 */
        const val RESTART_GAP_NANOS: Long = 120_000_000L
    }
}

/**
 * 给列表挂上滚动收放：返回 [CollapseState]，把 `Modifier.v7bCollapseScroll(state)`
 * 加在 `LazyColumn` 上即可（观察的是该列表自己的滚动）。
 *
 * @param listState 页面自己的 [LazyListState]
 * @param enabled false 时始终展开且不计数
 * @param threshold 收起 / 展开的同方向累计阈值（站点 8px）
 * @param topZone 顶部「附近」范围：首项可见且偏移 ≤ 它时始终展开（站点 48px）
 * @param holdMillis 每次切换后的冷却（站点 320ms，对应 280ms 的折叠动画）
 */
@Composable
fun rememberCollapseState(
    listState: LazyListState,
    enabled: Boolean = true,
    threshold: Dp = 8.dp,
    topZone: Dp = 48.dp,
    holdMillis: Long = V7B_FOLD_HOLD_MS,
): CollapseState {
    val density = LocalDensity.current
    val thresholdPx = with(density) { threshold.toPx() }
    val topZonePx = with(density) { topZone.toPx() }
    val state = remember(listState, enabled, thresholdPx, topZonePx, holdMillis) {
        CollapseState(
            enabled = enabled,
            thresholdPx = thresholdPx,
            holdMillis = holdMillis,
            nearTop = {
                listState.firstVisibleItemIndex == 0 &&
                    listState.firstVisibleItemScrollOffset <= topZonePx
            },
            viewportHeightPx = { listState.layoutInfo.viewportSize.height },
        )
    }
    LaunchedEffect(listState, state) {
        snapshotFlow {
            listState.firstVisibleItemIndex == 0 &&
                listState.firstVisibleItemScrollOffset <= topZonePx
        }
            .distinctUntilChanged()
            .collect { near -> state.onNearTopChanged(near) }
    }
    return state
}

/** 把 [CollapseState] 的嵌套滚动连接挂到列表上：`LazyColumn(modifier = Modifier.v7bCollapseScroll(state))`。 */
fun Modifier.v7bCollapseScroll(state: CollapseState): Modifier = this.nestedScroll(state.connection)
