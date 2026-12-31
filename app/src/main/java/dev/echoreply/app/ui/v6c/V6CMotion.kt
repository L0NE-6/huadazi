package dev.echoreply.app.ui.v6c

import android.os.Build
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin

/**
 * EchoReply · UI v6c「动效与流式」动效令牌与可复用动效组件。
 *
 * 参数全部取自 design_refs/vibe/C_motion_streaming.md（vibedesign 030 / 031 / 035 / 027 / 011）：
 * - 流式文字：110 字/秒、Blur in 400ms（模糊 1.5dp 在前 60% 清零）、Rise 500ms / 2dp；
 * - Agent 加载：Rose 曲线三态（Thinking 60 / Working 96 / Waiting 26 单位/秒）；
 * - 数字：Count up 1200ms expo-out、Pop 420ms（计数放大 1.21×）；
 * - 入场：spring 阻尼比 0.68（≈5% 过冲）+ 透明度 170ms 先完成。
 */
object V6CMotion {
    // —— 流式文字（030）——
    const val StreamSpeedCps: Float = 110f
    const val StreamLagSeconds: Float = 0.4f
    const val StreamEndBudgetMs: Int = 300
    const val BlurInMs: Int = 400
    const val BlurInRadiusDp: Float = 1.5f
    const val BlurClearShare: Float = 0.6f
    const val RiseMs: Int = 500
    const val RiseDistanceDp: Float = 2f

    // —— Agent 加载（031）——
    const val AgentMorphMs: Int = 520
    const val AgentFadeOutMs: Int = 240
    const val AgentWriteMs: Int = 420
    const val AgentMarkWidth: Float = 4.8f
    const val AgentShakeUnits: Float = 1.6f

    // —— 数字动效（035）——
    const val CountUpMs: Int = 1200
    const val OdometerMs: Int = 700
    const val PopMs: Int = 420
    const val PopCountScale: Float = 1.21f

    // —— 入场 / 缓动（027 / 011）——
    const val EnterMs: Int = 360
    const val EnterFadeMs: Int = 170
    const val ExitMs: Int = 140
    const val StaggerMs: Int = 40

    /** 进入/退场通用 ease-out。 */
    val EaseOut: Easing = CubicBezierEasing(0f, 0f, 0.2f, 1f)

    /** 011 的 --ease-out：浮层入场。 */
    val EaseOutSoft: Easing = CubicBezierEasing(0f, 0f, 0.58f, 1f)

    /** 011 的 --ease-out-strong：点击后小元素迅速落位。 */
    val EaseOutStrong: Easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

    /** 011 的 --ease-in：只用于退场。 */
    val EaseIn: Easing = CubicBezierEasing(0.42f, 0f, 1f, 1f)

    /** 011 的 --ease-in-out：原地位移。 */
    val EaseInOut: Easing = CubicBezierEasing(0.42f, 0f, 0.58f, 1f)

    /** 011 的 --ease-overshoot：仅小元素确认反馈。 */
    val EaseOvershoot: Easing = CubicBezierEasing(0.34f, 1.56f, 0.64f, 1f)

    /** 027 菜单/小浮层回弹（约 +6.6% 过冲）。 */
    val MenuOvershoot: Easing = CubicBezierEasing(0.2f, 1.45f, 0.35f, 1f)

    /** 035 Count up 的 expo-out（1 − 2^(−10t) 近似）。 */
    val ExpoOut: Easing = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)
}

/** 流式文字的入场粒度（030 §2）。 */
enum class StreamUnit { Character, Word, Phrase }

/** 流式文字的出现效果（030 §4）。 */
enum class StreamEffect { BlurIn, Rise }

/** Agent 加载动画的 5 种状态（031 §1）。 */
enum class AgentState(val label: String) {
    Thinking("思考中"),
    Working("生成中"),
    Waiting("等待确认"),
    Done("已就绪"),
    Error("出错"),
}

/* =========================================================================
 * StreamingText —— 逐字 / 逐词 / 逐句出现，Blur in 或 Rise
 * ========================================================================= */

/**
 * 流式文字。
 *
 * [StreamEffect.BlurIn]：全量文字先以 alpha=0 占位（**折行与字号始终不变**），
 * 每个字符按「出生时间」从 0 淡到 1（400ms ease-out）；最新字符仍在 240ms 内时
 * 整段文字叠加最多 1.5dp 的模糊，模糊先于淡入清零。
 * [StreamEffect.Rise]：按 [unit] 切成短句放进 [FlowRow]，每句上移 2dp 淡入（500ms）。
 *
 * 文本追加（流式 delta）时已有字符的出生时间不变，不重播；[replayKey] 变化才重播。
 */
@Composable
fun StreamingText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.bodyLarge,
    color: Color = MaterialTheme.colorScheme.onSurface,
    effect: StreamEffect = StreamEffect.BlurIn,
    unit: StreamUnit = StreamUnit.Character,
    speedCps: Float = V6CMotion.StreamSpeedCps,
    showCaret: Boolean = false,
    replayKey: Any? = Unit,
    onFinished: (() -> Unit)? = null,
) {
    if (effect == StreamEffect.Rise) {
        StreamingRise(
            text = text,
            modifier = modifier,
            style = style,
            color = color,
            unit = if (unit == StreamUnit.Character) StreamUnit.Phrase else unit,
            speedCps = speedCps,
            replayKey = replayKey,
            onFinished = onFinished,
        )
        return
    }

    val times = remember(text, unit, speedCps) { computeRevealTimes(text, unit, speedCps) }
    var startNanos by remember(replayKey) { mutableLongStateOf(0L) }
    var clockNanos by remember(replayKey) { mutableLongStateOf(0L) }
    var finished by remember(replayKey) { mutableStateOf(false) }

    LaunchedEffect(text, replayKey) {
        if (text.isEmpty()) {
            finished = true
            onFinished?.invoke()
            return@LaunchedEffect
        }
        if (startNanos == 0L) startNanos = withFrameNanos { it }
        finished = false
        val totalSec = times.lastOrNull() ?: 0f
        val settleSec = if (showCaret) 0.34f else 0.42f
        while (true) {
            val now = withFrameNanos { it }
            clockNanos = now
            val elapsed = (now - startNanos) / 1_000_000_000f
            if (elapsed >= totalSec + settleSec) break
        }
        clockNanos = withFrameNanos { it }
        finished = true
        onFinished?.invoke()
    }

    val elapsed = if (startNanos == 0L || clockNanos == 0L) {
        0f
    } else {
        (clockNanos - startNanos) / 1_000_000_000f
    }
    val fadeSec = V6CMotion.BlurInMs / 1000f
    val blurSec = fadeSec * V6CMotion.BlurClearShare

    var newestAge = Float.MAX_VALUE
    val annotated = buildAnnotatedString {
        for (i in text.indices) {
            val age = elapsed - times.getOrElse(i) { 0f }
            if (age >= 0f && age < newestAge) newestAge = age
            val a = when {
                age <= 0f -> 0f
                age >= fadeSec -> 1f
                else -> V6CMotion.EaseOut.transform(age / fadeSec)
            }
            if (a >= 0.999f) {
                append(text[i])
            } else {
                pushStyle(SpanStyle(color = color.copy(alpha = color.alpha * a)))
                append(text[i])
                pop()
            }
        }
        if (showCaret) {
            val arrived = elapsed >= (times.lastOrNull() ?: 0f)
            val blink = if (finished) 1f else if (((elapsed * 2f) % 1f) < 0.5f) 1f else 0.3f
            val caretAlpha = if (arrived) blink else 0f
            pushStyle(SpanStyle(color = color.copy(alpha = color.alpha * caretAlpha)))
            append("▍")
            pop()
        }
    }

    val blurPx = if (newestAge == Float.MAX_VALUE) {
        0f
    } else {
        (1f - (newestAge / blurSec).coerceIn(0f, 1f)) * V6CMotion.BlurInRadiusDp
    }
    val blurModifier = if (blurPx > 0.05f && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        Modifier.blur(blurPx.dp)
    } else {
        Modifier
    }
    Text(
        text = annotated,
        modifier = modifier.then(blurModifier),
        style = style,
        color = color,
    )
}

/** 按粒度算出每个字符的「出生时间」（秒，相对开始时刻）。 */
private fun computeRevealTimes(text: String, unit: StreamUnit, speedCps: Float): FloatArray {
    val n = text.length
    val out = FloatArray(n)
    if (n == 0) return out
    val cps = speedCps.coerceAtLeast(1f)
    var i = 0
    while (i < n) {
        val end = unitEnd(text, i, unit)
        val t = (end + 1) / cps
        for (k in i..end) out[k] = t
        i = end + 1
    }
    return out
}

/** 从 [start] 起一个入场单元的最后一个字符下标。 */
private fun unitEnd(text: String, start: Int, unit: StreamUnit): Int {
    val n = text.length
    return when (unit) {
        StreamUnit.Character -> start
        StreamUnit.Word -> when {
            isCjk(text[start]) -> {
                var e = start
                while (e + 1 < n && isClosingPunct(text[e + 1])) e++
                e
            }
            text[start].isWhitespace() -> start
            else -> {
                var j = start
                while (j + 1 < n && !text[j + 1].isWhitespace() && !isCjk(text[j + 1])) j++
                j
            }
        }
        StreamUnit.Phrase -> {
            var j = start
            while (j < n && !isPhraseBreak(text[j])) j++
            if (j < n) j++
            (j - 1).coerceIn(start, n - 1)
        }
    }
}

/** 把文本按粒度切成入场单元（Rise 用）。 */
private fun splitUnits(text: String, unit: StreamUnit): List<String> {
    if (text.isEmpty()) return emptyList()
    val out = ArrayList<String>()
    var i = 0
    while (i < text.length) {
        val end = unitEnd(text, i, unit)
        out.add(text.substring(i, end + 1))
        i = end + 1
    }
    return out
}

private fun isCjk(ch: Char): Boolean {
    val c = ch.code
    return (c in 0x4E00..0x9FFF) || (c in 0x3400..0x4DBF) ||
        (c in 0x3040..0x30FF) || (c in 0xAC00..0xD7AF)
}

private fun isClosingPunct(ch: Char): Boolean = "，。！？；：、,.!?;:）)】」』\"'".contains(ch)

private fun isPhraseBreak(ch: Char): Boolean = "。！？；.!?;\n".contains(ch)

/** Rise：短句上移 2dp + 淡入（500ms ease-out）。 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StreamingRise(
    text: String,
    modifier: Modifier,
    style: TextStyle,
    color: Color,
    unit: StreamUnit,
    speedCps: Float,
    replayKey: Any?,
    onFinished: (() -> Unit)?,
) {
    val units = remember(text, unit) { splitUnits(text, unit) }
    var revealed by remember(replayKey) { mutableIntStateOf(0) }

    LaunchedEffect(units, replayKey) {
        if (units.isEmpty()) {
            onFinished?.invoke()
            return@LaunchedEffect
        }
        while (revealed < units.size) {
            val u = units[revealed]
            val waitMs = ((u.length.coerceAtLeast(1) / speedCps.coerceAtLeast(1f)) * 1000f).toLong()
            delay(waitMs.coerceIn(40L, 400L))
            revealed += 1
        }
        delay(V6CMotion.RiseMs.toLong())
        onFinished?.invoke()
    }

    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.Start,
    ) {
        units.forEachIndexed { index, piece ->
            val progress by animateFloatAsState(
                targetValue = if (index < revealed) 1f else 0f,
                animationSpec = tween(durationMillis = V6CMotion.RiseMs, easing = V6CMotion.EaseOut),
                label = "v6cRiseUnit",
            )
            Text(
                text = piece,
                style = style,
                color = color,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.graphicsLayer {
                    alpha = progress
                    translationY = (1f - progress) * V6CMotion.RiseDistanceDp * density
                },
            )
        }
    }
}

/* =========================================================================
 * AnimatedNumber —— 数字计数（Count up 1200ms expo-out）+ Pop 弹动
 * ========================================================================= */

/**
 * 数字变化：
 * - 数值计数：`animateIntAsState` 1200ms expo-out（035 Count up）；
 * - 弹动：用户触发变化时放大到 1.21× 再 420ms 回落（035 Pop 的数字幅度）；
 * - 等宽数字 `tnum` 防止左右抖动；容器宽度用 `animateContentSize` 平滑过渡。
 *
 * [countFromZero] = true 时首次出现从 0 数向目标值（报表型场景）。
 */
@Composable
fun AnimatedNumber(
    value: Int,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.headlineLarge,
    color: Color = MaterialTheme.colorScheme.onSurface,
    pop: Boolean = true,
    countFromZero: Boolean = false,
    durationMillis: Int = V6CMotion.CountUpMs,
) {
    var target by remember { mutableIntStateOf(if (countFromZero) 0 else value) }
    LaunchedEffect(value) { target = value }

    val animated by animateIntAsState(
        targetValue = target,
        animationSpec = tween(durationMillis = durationMillis, easing = V6CMotion.ExpoOut),
        label = "v6cCountUp",
    )

    val scale = remember { Animatable(1f) }
    var last by remember { mutableIntStateOf(value) }
    LaunchedEffect(value) {
        if (value != last) {
            last = value
            if (pop) {
                scale.snapTo(V6CMotion.PopCountScale)
                scale.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = V6CMotion.PopMs, easing = V6CMotion.EaseOut),
                )
            } else {
                scale.snapTo(1f)
            }
        }
    }

    Text(
        text = animated.toString(),
        style = style.copy(fontFeatureSettings = "tnum"),
        color = color,
        maxLines = 1,
        modifier = modifier
            .animateContentSize(
                animationSpec = tween(durationMillis = V6CMotion.EnterMs, easing = V6CMotion.EaseInOut),
            )
            .graphicsLayer {
                scaleX = scale.value
                scaleY = scale.value
            },
    )
}

/* =========================================================================
 * AgentLoader —— 玫瑰线单曲线，5 种状态
 * ========================================================================= */

private data class AgentParams(
    val petals: Float,
    val thetaSpan: Float,
    val trailShare: Float,
    val guide: Float,
)

private fun agentParams(state: AgentState): AgentParams = when (state) {
    AgentState.Thinking -> AgentParams(petals = 3f, thetaSpan = 2f * PI.toFloat(), trailShare = 0.28f, guide = 1f)
    AgentState.Working -> AgentParams(petals = 5f, thetaSpan = 4f * PI.toFloat(), trailShare = 0.22f, guide = 1f)
    AgentState.Waiting -> AgentParams(petals = 2f, thetaSpan = PI.toFloat(), trailShare = 0.42f, guide = 0.6f)
    AgentState.Done, AgentState.Error -> AgentParams(petals = 2f, thetaSpan = PI.toFloat(), trailShare = 0.42f, guide = 0f)
}

/**
 * Agent 状态加载动画（031）：`r = 26 cos kθ` 玫瑰线。
 *
 * - Thinking 3 瓣 · Working 5 瓣（旋转）· Waiting 2 瓣（慢、轨道 60% 变淡）；
 * - 轨道宽 2.8 单位（墨色 16%），拖尾 `tone 16%+84%·s^1.6`、`width 2.8+2.4·s^1.1`、头部 5.2 单位；
 * - Done 逐笔写对勾（420ms）；Error 逐笔写叉号并在写完后按 `1.6·sin(2π·7t)·e^(−7t)` 轻晃一次。
 *
 * 颜色只取文字墨色 [ink]（不为状态上彩色），符合「只用墨色」的无障碍要求。
 */
@Composable
fun AgentLoader(
    state: AgentState,
    modifier: Modifier = Modifier,
    size: Dp = 30.dp,
    ink: Color = MaterialTheme.colorScheme.onSurface,
    showLabel: Boolean = true,
    label: String? = null,
    labelStyle: TextStyle = MaterialTheme.typography.bodyMedium,
    trailing: String? = null,
) {
    val transition = rememberInfiniteTransition(label = "v6cAgent")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "v6cAgentPhase",
    )

    val isMark = state == AgentState.Done || state == AgentState.Error
    val markProgress by animateFloatAsState(
        targetValue = if (isMark) 1f else 0f,
        animationSpec = tween(durationMillis = V6CMotion.AgentWriteMs, easing = V6CMotion.EaseOut),
        label = "v6cAgentMark",
    )
    val shake = remember { Animatable(0f) }
    LaunchedEffect(state) {
        if (state == AgentState.Error) {
            delay(V6CMotion.AgentWriteMs.toLong())
            shake.snapTo(1f)
            shake.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = 520, easing = LinearEasing),
            )
        } else {
            shake.snapTo(0f)
        }
    }

    val params = agentParams(state)
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val side = this.size.minDimension
            val center = Offset(this.size.width / 2f, this.size.height / 2f)
            val unit = side / 64f
            val radius = 26f * unit

            if (isMark) {
                // 叉号写完后横向轻晃一次：1.6 · sin(2π·7t) · e^(−7t) 单位（t: 0→1）
                val markT = 1f - shake.value
                val dx = V6CMotion.AgentShakeUnits * sin(2f * PI.toFloat() * 7f * markT) *
                    exp(-7f * markT) * unit
                translate(left = dx, top = 0f) {
                    drawMark(
                        state = state,
                        center = center,
                        unit = unit,
                        progress = markProgress,
                        color = ink,
                        widthPx = V6CMotion.AgentMarkWidth * unit,
                    )
                }
            } else if (params.guide > 0f) {
                val spinDeg = if (state == AgentState.Working) phase * 360f else 0f
                rotate(degrees = spinDeg, pivot = center) {
                    // 轨道：整条玫瑰线淡淡画出
                    val k = params.petals
                    val guidePath = Path()
                    val samples = 240
                    for (i in 0..samples) {
                        val th = (i / samples.toFloat()) * 2f * PI.toFloat()
                        val r = radius * cos(k * th)
                        val p = Offset(center.x + r * cos(th), center.y + r * sin(th))
                        if (i == 0) guidePath.moveTo(p.x, p.y) else guidePath.lineTo(p.x, p.y)
                    }
                    drawPath(
                        path = guidePath,
                        color = ink.copy(alpha = ink.alpha * 0.16f * params.guide),
                        style = Stroke(width = 2.8f * unit, cap = StrokeCap.Round),
                    )

                    // 拖尾：从尾 s=0 到头 s=1
                    val head = phase * params.thetaSpan
                    val trail = params.trailShare * params.thetaSpan
                    val steps = 36
                    var prev: Offset? = null
                    for (i in 0..steps) {
                        val s = i / steps.toFloat()
                        val th = head - trail * (1f - s)
                        val r = radius * cos(k * th)
                        val p = Offset(center.x + r * cos(th), center.y + r * sin(th))
                        val last = prev
                        if (last != null) {
                            val tone = 0.16f + 0.84f * s.pow(1.6f)
                            val w = (2.8f + 2.4f * s.pow(1.1f)) * unit
                            drawLine(
                                color = ink.copy(alpha = ink.alpha * tone),
                                start = last,
                                end = p,
                                strokeWidth = w,
                                cap = StrokeCap.Round,
                            )
                        }
                        prev = p
                    }
                }
            }
        }
        if (showLabel) {
            Spacer(Modifier.width(8.dp))
            Text(
                text = label ?: state.label,
                style = labelStyle,
                color = if (state == AgentState.Error) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
            if (!trailing.isNullOrEmpty()) {
                Spacer(Modifier.width(8.dp))
                Text(
                    text = trailing,
                    style = labelStyle.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/** 64 单位方框内的对勾 / 叉号路径点（031 §3）。 */
private fun markContours(state: AgentState, center: Offset, unit: Float): List<List<Offset>> {
    fun pt(x: Float, y: Float): Offset =
        Offset(center.x + (x - 32f) * unit, center.y + (y - 32f) * unit)

    return if (state == AgentState.Done) {
        listOf(
            listOf(pt(17f, 33f), pt(27f, 43f), pt(47f, 22f)),
        )
    } else {
        listOf(
            listOf(pt(21f, 21f), pt(43f, 43f)),
            listOf(pt(43f, 21f), pt(21f, 43f)),
        )
    }
}

/** 按进度逐笔写出符号（总长度 × progress）。 */
private fun DrawScope.drawMark(
    state: AgentState,
    center: Offset,
    unit: Float,
    progress: Float,
    color: Color,
    widthPx: Float,
) {
    val contours = markContours(state, center, unit)
    val total = contours.sumOf { contour ->
        var sum = 0.0
        for (i in 1 until contour.size) sum += (contour[i] - contour[i - 1]).getDistance()
        sum
    }.toFloat()
    var remaining = total * progress.coerceIn(0f, 1f)
    for (contour in contours) {
        for (i in 1 until contour.size) {
            if (remaining <= 0f) return
            val a = contour[i - 1]
            val b = contour[i]
            val segLen = (b - a).getDistance()
            if (segLen <= 0f) continue
            val take = minOf(remaining, segLen)
            val ratio = take / segLen
            val end = Offset(a.x + (b.x - a.x) * ratio, a.y + (b.y - a.y) * ratio)
            drawLine(
                color = color,
                start = a,
                end = end,
                strokeWidth = widthPx,
                cap = StrokeCap.Round,
            )
            remaining -= take
        }
    }
}

/* =========================================================================
 * ElasticIn —— 弹性入场（spring 阻尼比 0.68 ≈ 5% 过冲）
 * ========================================================================= */

/**
 * 弹性入场（027 / 011）。
 *
 * - 缩放与位移走 `spring(dampingRatio = 0.68, stiffness = 700)`：约 180ms 落位、约 5% 过冲；
 * - 透明度走 `tween(170ms, ease-out)`：**比形变先完成**，避免半透明晃动；
 * - [delayMillis] 用于容器先入、内容后到的错开（040ms 一级）；
 * - 回弹幅度克制在 0.94 → 1.0 之间（大面板不回弹：把 [bounce] 设为 false）。
 */
@Composable
fun ElasticIn(
    visible: Boolean,
    modifier: Modifier = Modifier,
    delayMillis: Int = 0,
    fromScale: Float = 0.94f,
    fromOffsetY: Dp = 8.dp,
    bounce: Boolean = true,
    content: @Composable () -> Unit,
) {
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(visible, delayMillis) {
        if (visible) {
            if (delayMillis > 0) delay(delayMillis.toLong())
            shown = true
        } else {
            shown = false
        }
    }

    val scale by animateFloatAsState(
        targetValue = if (shown) 1f else fromScale,
        animationSpec = if (bounce) {
            spring<Float>(dampingRatio = 0.68f, stiffness = 700f, visibilityThreshold = 0.001f)
        } else {
            tween(durationMillis = V6CMotion.EnterMs, easing = V6CMotion.EaseOutStrong)
        },
        label = "v6cElasticScale",
    )
    val alpha by animateFloatAsState(
        targetValue = if (shown) 1f else 0f,
        animationSpec = tween(durationMillis = V6CMotion.EnterFadeMs, easing = V6CMotion.EaseOutSoft),
        label = "v6cElasticAlpha",
    )
    val rise by animateFloatAsState(
        targetValue = if (shown) 0f else 1f,
        animationSpec = if (bounce) {
            spring<Float>(dampingRatio = 0.72f, stiffness = 600f, visibilityThreshold = 0.001f)
        } else {
            tween(durationMillis = V6CMotion.EnterMs, easing = V6CMotion.EaseOutStrong)
        },
        label = "v6cElasticRise",
    )

    val density = LocalDensity.current
    val offsetPx = with(density) { fromOffsetY.toPx() }
    Box(
        modifier = modifier.graphicsLayer {
            scaleX = scale
            scaleY = scale
            this.alpha = alpha
            translationY = rise * offsetPx
        },
    ) {
        content()
    }
}
