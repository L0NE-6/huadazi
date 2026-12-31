package dev.echoreply.app.ui.v6b

import android.graphics.RenderEffect as AndroidRenderEffect
import android.os.Build
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.RenderEffect as ComposeRenderEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import dev.echoreply.app.ui.glass.GlassDefaults
import dev.echoreply.app.ui.glass.GlassParams
import dev.echoreply.app.ui.glass.rememberLiquidGlassShader
import kotlin.math.PI
import kotlin.math.sin

/**
 * EchoReply UI v6b · 液态玻璃与景深组件库。
 *
 * 设计来源（design_refs/vibe/B_liquid_depth.md）：
 * - 010 液态玻璃 6 层：模糊提亮 / 边缘折射 / 着色 / 边缘光 / 文字着色 / 克制投影；
 * - 021 环卡：圆形渐变描边 + 内发光，不投影、不加倒影；
 * - 034 分层波形光：背景里的多层波形光 + 色团 + 细点阵，给玻璃提供可折射的内容；
 * - 004 递进圆角：外 28dp、内 padding 20dp → 内层 8dp；胶囊与圆永远全圆。
 *
 * 关于复用：v4 已把 `ui.glass.EchoBackdrop` 固定为纯底色，`GlassSurface` 内部会按
 * `drawEchoScene` 重画纯底色，从而盖住 v6b 的彩色背景（玻璃将无内容可折）。因此 v6b 在
 * 本包内实现 [V6BGlassSurface]：沿用 `ui.glass` 的 AGSL 着色器（[rememberLiquidGlassShader]）
 * 与 [GlassParams] / [GlassDefaults] 参数结构，但把折射源换成 [drawV6BScene]。
 */

// ---------------------------------------------------------------------------
// 一、玻璃参数（单位 dp，运行时 × density 换算成 px 喂 AGSL uniform）
// ---------------------------------------------------------------------------

/**
 * v6b 三档玻璃参数（相对 v3 冻结参数改写：`refractionHeight` / `refractionAmount`
 * 在 v6b 语义为 dp，由 [V6BGlassSurface] 乘 density 转成 px）。
 */
object V6BGlassDefaults {
    /** 28dp 玻璃卡：折射带 20dp / 位移 7dp / 色散 0.22 / 深度 0.34 / 轻度磨砂 0.12。 */
    val card: GlassParams = GlassDefaults.card.copy(
        refractionHeight = 20f,
        refractionAmount = 7f,
        dispersion = 0.22f,
        depth = 0.34f,
        frost = 0.12f,
        highlight = 0.55f,
        tintAlpha = 0.20f,
    )

    /** 底部胶囊导航 / 右侧竖轨：更宽的折射带 + 更强色散。 */
    val nav: GlassParams = GlassDefaults.navBar.copy(
        refractionHeight = 20f,
        refractionAmount = 8f,
        dispersion = 0.42f,
        depth = 0.42f,
        frost = 0.08f,
        highlight = 0.55f,
        tintAlpha = 0.16f,
    )

    /** 小玻璃元件（玻璃按钮 / 状态胶囊）：小尺寸不做强折射。 */
    val chip: GlassParams = GlassDefaults.chip.copy(
        refractionHeight = 12f,
        refractionAmount = 4f,
        dispersion = 0.15f,
        depth = 0.24f,
        frost = 0.22f,
        highlight = 0.50f,
        tintAlpha = 0.22f,
    )
}

// ---------------------------------------------------------------------------
// 二、背景场景（V6BBackdrop / drawV6BScene）
// ---------------------------------------------------------------------------

/** 场景尺寸（px）：优先窗口容器尺寸，其次 displayMetrics，最后回退 1080×2400。 */
@Composable
internal fun rememberV6BSceneSize(): IntSize {
    val windowInfo = LocalWindowInfo.current
    val context = LocalContext.current
    val container = runCatching { windowInfo.containerSize }.getOrNull()
    if (container != null && container.width > 0 && container.height > 0) {
        return container
    }
    val metrics = context.resources.displayMetrics
    if (metrics.widthPixels > 0 && metrics.heightPixels > 0) {
        return IntSize(metrics.widthPixels, metrics.heightPixels)
    }
    return IntSize(1080, 2400)
}

/** 一个柔和色团：径向渐变，中心最浓、边缘归零。 */
private fun DrawScope.drawV6BBlob(color: Color, center: Offset, radius: Float, alpha: Float) {
    if (radius <= 0f) return
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                color.copy(alpha = alpha),
                color.copy(alpha = alpha * 0.42f),
                Color.Transparent,
            ),
            center = center,
            radius = radius,
        ),
        radius = radius,
        center = center,
    )
}

/**
 * 一条分层波形光（034 的五层简化）：宽而淡 → 中 → 窄而亮，三遍叠加近似柔光。
 * 波在页面坐标里（sin(x)），与卡片轮廓无关，因此没有接缝。
 */
private fun DrawScope.drawV6BWave(
    color: Color,
    yBase: Float,
    amplitude: Float,
    cycles: Float,
    phase: Float,
    stroke: Float,
    alpha: Float,
    sceneW: Float,
) {
    if (sceneW <= 0f || stroke <= 0f) return
    val k = 2f * PI.toFloat() * cycles / sceneW
    val path = Path()
    val steps = 56
    for (i in 0..steps) {
        val x = sceneW * i / steps
        val y = yBase + amplitude * sin(k * x + phase)
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    val brush = Brush.horizontalGradient(
        colors = listOf(
            Color.Transparent,
            color.copy(alpha = alpha),
            color.copy(alpha = alpha * 0.78f),
            Color.Transparent,
        ),
        startX = 0f,
        endX = sceneW,
    )
    drawPath(
        path = path,
        brush = brush,
        alpha = 0.22f,
        style = Stroke(width = stroke * 1.9f, cap = StrokeCap.Round, join = StrokeJoin.Round),
    )
    drawPath(
        path = path,
        brush = brush,
        alpha = 0.42f,
        style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round),
    )
    drawPath(
        path = path,
        brush = brush,
        alpha = 0.88f,
        style = Stroke(width = stroke * 0.42f, cap = StrokeCap.Round, join = StrokeJoin.Round),
    )
}

/** 很轻的细点阵（034 外围点阵的静态版）：给背景一点秩序感与景深线索。 */
private fun DrawScope.drawV6BDots(colors: V6BColors, sceneW: Float, sceneH: Float) {
    val pitch = sceneW / 11f
    if (pitch <= 0f) return
    val radius = (sceneW * 0.0018f).coerceAtLeast(1.2f)
    val baseAlpha = if (colors.isDark) 0.075f else 0.55f
    val cols = (sceneW / pitch).toInt() + 1
    val rows = (sceneH / pitch).toInt() + 1
    for (row in 0..rows) {
        for (col in 0..cols) {
            val x = col * pitch + pitch * 0.5f
            val y = row * pitch + pitch * 0.5f
            if (x > sceneW || y > sceneH) continue
            drawCircle(
                color = colors.dot.copy(alpha = baseAlpha),
                radius = radius,
                center = Offset(x, y),
            )
        }
    }
}

/**
 * v6b 背景场景：深蓝黑 / 浅灰蓝底 + 五个柔和色团 + 五条分层波形光 + 细点阵 + 深色底部压暗。
 *
 * 同一份绘制函数被 [V6BBackdrop]（全屏）与 [V6BGlassSurface]（按元素位置平移进玻璃层）
 * 共用，玻璃里折出来的就是背后真实的那块画面。
 */
internal fun DrawScope.drawV6BScene(colors: V6BColors, sceneW: Float, sceneH: Float) {
    if (sceneW <= 0f || sceneH <= 0f) return
    val dark = colors.isDark

    // 1) 底色：深蓝黑 / 浅灰蓝的垂直渐变
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(colors.baseTop, colors.baseBottom),
            startY = 0f,
            endY = sceneH,
        ),
        topLeft = Offset.Zero,
        size = Size(sceneW, sceneH),
    )

    // 2) 柔和色团：青 / 紫 / 粉 / 暖（010：玻璃的质感全靠透出背后画面的色彩）
    drawV6BBlob(colors.blobCyan, Offset(sceneW * 0.14f, sceneH * 0.10f), sceneW * 0.72f, if (dark) 0.56f else 0.52f)
    drawV6BBlob(colors.blobViolet, Offset(sceneW * 0.96f, sceneH * 0.30f), sceneW * 0.78f, if (dark) 0.50f else 0.46f)
    drawV6BBlob(colors.blobPink, Offset(sceneW * 0.08f, sceneH * 0.62f), sceneW * 0.52f, if (dark) 0.24f else 0.32f)
    drawV6BBlob(colors.blobCyan, Offset(sceneW * 0.62f, sceneH * 0.88f), sceneW * 0.82f, if (dark) 0.30f else 0.30f)
    drawV6BBlob(colors.blobWarm, Offset(sceneW * 0.86f, sceneH * 0.08f), sceneW * 0.36f, if (dark) 0.20f else 0.36f)

    // 3) 分层波形光：五条不同节奏的波（宽淡 → 窄亮）
    drawV6BWave(colors.waveA, sceneH * 0.22f, sceneH * 0.030f, 1.6f, 0.4f, sceneW * 0.30f, if (dark) 0.17f else 0.42f, sceneW)
    drawV6BWave(colors.waveB, sceneH * 0.35f, sceneH * 0.045f, 1.2f, 1.9f, sceneW * 0.22f, if (dark) 0.21f else 0.40f, sceneW)
    drawV6BWave(colors.waveA, sceneH * 0.57f, sceneH * 0.050f, 1.0f, 3.1f, sceneW * 0.16f, if (dark) 0.15f else 0.32f, sceneW)
    drawV6BWave(colors.waveB, sceneH * 0.73f, sceneH * 0.040f, 1.4f, 4.6f, sceneW * 0.24f, if (dark) 0.18f else 0.36f, sceneW)
    drawV6BWave(colors.waveA, sceneH * 0.90f, sceneH * 0.030f, 1.8f, 5.8f, sceneW * 0.20f, if (dark) 0.14f else 0.28f, sceneW)

    // 4) 细点阵
    drawV6BDots(colors, sceneW, sceneH)

    // 5) 深色底部压暗：给画面一个重心
    if (dark) {
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.32f)),
                startY = sceneH * 0.55f,
                endY = sceneH,
            ),
            topLeft = Offset(0f, sceneH * 0.55f),
            size = Size(sceneW, sceneH * 0.45f),
        )
    }
}

/**
 * 全屏背景：放在页面最底层（`V6BBackdrop(Modifier.matchParentSize())`）。
 * 静态场景，不做无限动画：玻璃层只在布局 / 状态变化时重绘，滚动不烧 GPU。
 */
@Composable
fun V6BBackdrop(modifier: Modifier = Modifier) {
    val colors = LocalV6BColors.current
    val sceneSize = rememberV6BSceneSize()
    Canvas(modifier = modifier) {
        val w = if (sceneSize.width > 0) sceneSize.width.toFloat() else size.width
        val h = if (sceneSize.height > 0) sceneSize.height.toFloat() else size.height
        drawV6BScene(colors, w, h)
    }
}

// ---------------------------------------------------------------------------
// 三、液态玻璃容器（V6BGlassSurface）
// ---------------------------------------------------------------------------

private data class V6BCornerRadii(val tl: Float, val tr: Float, val bl: Float, val br: Float)

/** 从 [Shape] 提取四角圆角（px），顺序与 AGSL `cornerRadii` = (tl, tr, bl, br) 一致。 */
private fun v6bCornerRadii(shape: Shape, density: Density, layerSize: IntSize): V6BCornerRadii {
    val fallback = with(density) { 28.dp.toPx() }
    val rounded = shape as? CornerBasedShape
        ?: return V6BCornerRadii(fallback, fallback, fallback, fallback)
    return runCatching {
        val s = Size(layerSize.width.toFloat(), layerSize.height.toFloat())
        V6BCornerRadii(
            tl = rounded.topStart.toPx(s, density),
            tr = rounded.topEnd.toPx(s, density),
            bl = rounded.bottomStart.toPx(s, density),
            br = rounded.bottomEnd.toPx(s, density),
        )
    }.getOrElse { V6BCornerRadii(fallback, fallback, fallback, fallback) }
}

/**
 * v6b 液态玻璃容器。
 *
 * 结构（外层 Box 内三层）：
 * 1. **折射层**（`matchParentSize`）：按元素在窗口中的绝对位置平移重画 [drawV6BScene]，
 *    API 33+ 走 AGSL 着色器（边缘折射 + 色散 + 磨砂 + 边缘高光），API 31–32 用
 *    `Modifier.blur` 磨砂，其余降级为半透明底。
 * 2. **高光叠层**（`matchParentSize`）：左上径向高光（010 Inner light）、底部内阴影、
 *    可选内发光（034 色相层简化）、1.4dp 渐变边缘光 + 0.6dp 外轮廓。
 * 3. **content**：正常参与布局，撑开高度并绘制在玻璃之上。
 *
 * @param shape 形状（卡片 28dp；导航 / 按钮传全圆胶囊）
 * @param params v6b 三档参数之一（[V6BGlassDefaults]）
 * @param glow 非透明时在右上角铺一层径向色（bento 色相层）
 * @param elevation 阴影高度；null = 卡片默认（深色 10dp / 浅色 12dp），小元件传 4dp
 */
@Composable
fun V6BGlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(28.dp),
    params: GlassParams = V6BGlassDefaults.card,
    glow: Color = Color.Transparent,
    elevation: Dp? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val colors = LocalV6BColors.current
    val sceneSize = rememberV6BSceneSize()
    val density = LocalDensity.current
    val shader = rememberLiquidGlassShader()
    val sdkInt = Build.VERSION.SDK_INT

    var origin by remember { mutableStateOf(Offset.Zero) }
    var layerSize by remember { mutableStateOf(IntSize.Zero) }
    var shaderFailed by remember { mutableStateOf(false) }

    val radii = remember(shape, density, layerSize) { v6bCornerRadii(shape, density, layerSize) }

    // v6b 参数单位是 dp → 乘 density 换成 px 喂 AGSL uniform。
    val pxParams = remember(params, density) {
        val scale = density.density
        params.copy(
            refractionHeight = params.refractionHeight * scale,
            refractionAmount = params.refractionAmount * scale,
        )
    }

    val useShader = sdkInt >= Build.VERSION_CODES.TIRAMISU && shader != null && !shaderFailed
    val useBlur = sdkInt >= Build.VERSION_CODES.S && sdkInt < Build.VERSION_CODES.TIRAMISU

    val effect: ComposeRenderEffect? = remember(
        useShader,
        shader,
        layerSize,
        pxParams,
        radii,
        colors.glassTint,
        colors.glassTintAlpha,
    ) {
        val activeShader = shader
        if (!useShader || activeShader == null || layerSize.width <= 0 || layerSize.height <= 0) {
            null
        } else {
            runCatching {
                activeShader.setFloatUniform("size", layerSize.width.toFloat(), layerSize.height.toFloat())
                activeShader.setFloatUniform("cornerRadii", radii.tl, radii.tr, radii.bl, radii.br)
                activeShader.setFloatUniform("refractionHeight", pxParams.refractionHeight)
                activeShader.setFloatUniform("refractionAmount", pxParams.refractionAmount)
                activeShader.setFloatUniform("depthEffect", pxParams.depth)
                activeShader.setFloatUniform("chromaticAberration", pxParams.dispersion)
                activeShader.setFloatUniform("frost", pxParams.frost)
                activeShader.setFloatUniform("highlight", pxParams.highlight)
                activeShader.setFloatUniform(
                    "tint",
                    colors.glassTint.red,
                    colors.glassTint.green,
                    colors.glassTint.blue,
                    colors.glassTintAlpha,
                )
                AndroidRenderEffect
                    .createRuntimeShaderEffect(activeShader, "content")
                    .asComposeRenderEffect()
            }.getOrNull()
        }
    }

    // shader 创建失败 → 永久降级，不再重试。
    if (useShader && layerSize.width > 0 && layerSize.height > 0 && effect == null) {
        SideEffect { shaderFailed = true }
    }

    // 阴影放在最外层（先于调用方 modifier）：调用方的 clip(pill) 不会把阴影裁掉。
    Box(
        modifier = Modifier
            .shadow(
                elevation = elevation ?: if (colors.isDark) 10.dp else 12.dp,
                shape = shape,
                clip = false,
                ambientColor = colors.shadow,
                spotColor = colors.shadow,
            )
            .then(modifier),
    ) {
        // 1) 折射层：重画与 V6BBackdrop 同款的场景，按元素绝对位置平移进本层。
        Box(
            modifier = Modifier
                .matchParentSize()
                .onSizeChanged { layerSize = it }
                .onGloballyPositioned { origin = it.positionInRoot() }
                .clip(shape)
                .then(
                    when {
                        useShader -> Modifier.graphicsLayer {
                            renderEffect = effect
                            this.shape = shape
                            clip = true
                        }
                        useBlur -> Modifier.blur(18.dp, BlurredEdgeTreatment(shape))
                        else -> Modifier
                    }
                )
                .drawBehind {
                    runCatching {
                        translate(-origin.x, -origin.y) {
                            drawV6BScene(colors, sceneSize.width.toFloat(), sceneSize.height.toFloat())
                        }
                    }
                }
        )

        // 2) 高光 / 着色 / 边缘光叠层
        Box(
            modifier = Modifier
                .matchParentSize()
                .clip(shape)
                .drawBehind {
                    val w = size.width
                    val h = size.height
                    if (w <= 0f || h <= 0f) return@drawBehind
                    val dark = colors.isDark

                    // 非 shader 路径：着色 + 半透明底（低版本也能读出玻璃）
                    if (!useShader) {
                        val baseAlpha = if (useBlur) {
                            (colors.glassTintAlpha + 0.12f).coerceAtMost(0.72f)
                        } else {
                            (colors.glassTintAlpha + 0.62f).coerceAtMost(0.94f)
                        }
                        drawRect(color = colors.glassTint.copy(alpha = baseAlpha))
                    }

                    // 左上径向高光（010：白 30% → 55% 淡出；深色约 1/3 强度）
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                colors.highlight.copy(alpha = if (dark) 0.16f else 0.38f),
                                Color.Transparent,
                            ),
                            center = Offset(0f, 0f),
                            radius = maxOf(w, h) * 0.72f,
                        ),
                        topLeft = Offset.Zero,
                        size = Size(w, h),
                    )

                    // 底部内阴影：给玻璃一点厚度
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.Black.copy(alpha = if (dark) 0.16f else 0.05f),
                            ),
                            startY = h * 0.62f,
                            endY = h,
                        ),
                        topLeft = Offset(0f, h * 0.62f),
                        size = Size(w, h * 0.38f),
                    )

                    // 可选内发光（034 色相层简化）：右上角一层径向色
                    if (glow != Color.Transparent) {
                        drawRect(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    glow.copy(alpha = if (dark) 0.30f else 0.22f),
                                    glow.copy(alpha = 0.10f),
                                    Color.Transparent,
                                ),
                                center = Offset(w * 0.88f, h * 0.12f),
                                radius = maxOf(w, h) * 0.88f,
                            ),
                            topLeft = Offset.Zero,
                            size = Size(w, h),
                        )
                    }

                    // 边缘光：左上亮、右下弱（010 边缘光）
                    val outline = shape.createOutline(size, layoutDirection, this)
                    drawOutline(
                        outline = outline,
                        brush = Brush.linearGradient(
                            colors = listOf(
                                colors.rimLight.copy(alpha = if (dark) 0.62f else 0.92f),
                                colors.rimLight.copy(alpha = 0.08f),
                                colors.rimShade.copy(alpha = if (dark) 0.30f else 0.42f),
                            ),
                            start = Offset(0f, 0f),
                            end = Offset(w, h),
                        ),
                        style = Stroke(width = 1.4.dp.toPx()),
                    )
                    // 0.6dp 外轮廓：把玻璃与背景微微分开
                    drawOutline(
                        outline = outline,
                        color = colors.hairline,
                        style = Stroke(width = 0.6.dp.toPx()),
                    )
                }
        )

        // 3) 内容：正常参与布局，绘制在玻璃之上。
        content()
    }
}

// ---------------------------------------------------------------------------
// 四、玻璃卡 / 环卡 / 按钮 / 分隔线
// ---------------------------------------------------------------------------

/**
 * 28dp 圆角玻璃卡（内容 padding 20dp）。圆角递进：28 − 20 = 8dp，卡内按钮 / 小元件用 8dp 或全圆。
 *
 * @param glow 右上角内发光的颜色（默认透明 = 不发光）
 */
@Composable
fun V6BGlassCard(
    modifier: Modifier = Modifier,
    glow: Color = Color.Transparent,
    contentPadding: PaddingValues = PaddingValues(20.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    V6BGlassSurface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        params = V6BGlassDefaults.card,
        glow = glow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(contentPadding),
            content = content,
        )
    }
}

/**
 * 环卡（021）：圆形渐变描边 + 光晕 + 内发光圆盘，用于「今日回复」大数字。
 *
 * - 外发光晕：青 → 紫的径向渐变；
 * - 内发光圆盘：左上青、右下紫；
 * - 渐变主环：`Brush.sweepGradient` 三遍描边（宽淡 / 中 / 主环），旋转 −90° 让渐变从顶部起；
 * - 顶部高光弧 + 内圈细线；不投影、不加倒影（021 规范）。
 */
@Composable
fun V6BRingCard(
    value: String,
    modifier: Modifier = Modifier,
    label: String = "今日回复",
    caption: String? = null,
    size: Dp = 148.dp,
) {
    val colors = LocalV6BColors.current
    val dark = colors.isDark
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val w = this.size.width
            val h = this.size.height
            val c = Offset(w / 2f, h / 2f)
            val r = minOf(w, h) / 2f - 7.dp.toPx()
            if (r <= 0f) return@Canvas
            val ringStroke = 3.5.dp.toPx()

            // 外发光晕
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        colors.accent.copy(alpha = if (dark) 0.24f else 0.20f),
                        colors.accentViolet.copy(alpha = 0.10f),
                        Color.Transparent,
                    ),
                    center = c,
                    radius = r * 1.18f,
                ),
                radius = r * 1.18f,
                center = c,
            )
            // 内发光圆盘
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        colors.accent.copy(alpha = if (dark) 0.22f else 0.18f),
                        colors.accentViolet.copy(alpha = 0.10f),
                        Color.Transparent,
                    ),
                    center = Offset(c.x - r * 0.36f, c.y - r * 0.42f),
                    radius = r * 1.15f,
                ),
                radius = r * 0.88f,
                center = c,
            )
            // 轨道
            drawCircle(
                color = colors.rimLight.copy(alpha = if (dark) 0.10f else 0.60f),
                radius = r,
                center = c,
                style = Stroke(width = ringStroke),
            )
            // 渐变主环 + 光晕（旋转 −90° 让 sweep 从顶部起）
            rotate(degrees = -90f, pivot = c) {
                val sweep = Brush.sweepGradient(
                    colors = listOf(
                        colors.accent,
                        colors.accentViolet,
                        colors.accentPink,
                        colors.accentViolet,
                        colors.accent,
                    ),
                    center = c,
                )
                drawCircle(
                    brush = sweep,
                    radius = r,
                    center = c,
                    alpha = 0.16f,
                    style = Stroke(width = ringStroke * 3.6f, cap = StrokeCap.Round),
                )
                drawCircle(
                    brush = sweep,
                    radius = r,
                    center = c,
                    alpha = 0.32f,
                    style = Stroke(width = ringStroke * 1.9f, cap = StrokeCap.Round),
                )
                drawCircle(
                    brush = sweep,
                    radius = r,
                    center = c,
                    style = Stroke(width = ringStroke, cap = StrokeCap.Round),
                )
                // 顶部高光弧
                drawArc(
                    color = Color.White.copy(alpha = if (dark) 0.62f else 0.85f),
                    startAngle = 20f,
                    sweepAngle = 70f,
                    useCenter = false,
                    topLeft = Offset(c.x - r, c.y - r),
                    size = Size(r * 2f, r * 2f),
                    style = Stroke(width = ringStroke * 0.65f, cap = StrokeCap.Round),
                )
            }
            // 内圈细线
            drawCircle(
                color = colors.rimLight.copy(alpha = if (dark) 0.16f else 0.75f),
                radius = r * 0.80f,
                center = c,
                style = Stroke(width = 1.dp.toPx()),
            )
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = value,
                style = V6BType.stat,
                color = colors.textPrimary,
                maxLines = 1,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = label,
                style = V6BType.label,
                color = colors.textSecondary,
                maxLines = 1,
            )
            if (!caption.isNullOrBlank()) {
                Spacer(Modifier.height(3.dp))
                Text(
                    text = caption,
                    style = V6BType.caption,
                    color = colors.accent,
                    maxLines = 1,
                )
            }
        }
    }
}

/**
 * v6b 玻璃胶囊按钮。
 *
 * @param primary true = 实心主按钮（青→紫渐变 + 顶部白高光 + 彩色光晕）；
 *   false = 玻璃胶囊（[V6BGlassDefaults.chip] 折射 + 边缘光）。
 */
@Composable
fun V6BButton(
    text: String,
    onClick: () -> Unit,
    primary: Boolean = false,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = LocalV6BColors.current
    val pill = RoundedCornerShape(999.dp)
    if (primary) {
        Box(
            modifier = modifier
                .height(50.dp)
                .alpha(if (enabled) 1f else 0.5f)
                .shadow(
                    elevation = 12.dp,
                    shape = pill,
                    clip = false,
                    ambientColor = colors.accent.copy(alpha = if (colors.isDark) 0.55f else 0.30f),
                    spotColor = colors.accent.copy(alpha = if (colors.isDark) 0.55f else 0.30f),
                )
                .clip(pill)
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(colors.buttonStart, colors.buttonEnd),
                    )
                )
                .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
                .drawBehind {
                    // 顶部白高光
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(Color.White.copy(alpha = 0.36f), Color.Transparent),
                            startY = 0f,
                            endY = size.height * 0.62f,
                        ),
                        topLeft = Offset.Zero,
                        size = Size(size.width, size.height * 0.62f),
                    )
                    // 内描边
                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.42f),
                        cornerRadius = CornerRadius(size.height / 2f, size.height / 2f),
                        style = Stroke(width = 1.dp.toPx()),
                    )
                },
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = text,
                style = V6BType.title,
                color = colors.onButton,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
        }
    } else {
        V6BGlassSurface(
            modifier = modifier
                .height(50.dp)
                .alpha(if (enabled) 1f else 0.5f)
                .clip(pill)
                .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
            shape = pill,
            params = V6BGlassDefaults.chip,
            elevation = 4.dp,
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = text,
                    style = V6BType.title,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

/**
 * 玻璃发丝分隔线：横 / 竖自动选渐变方向，两端透明、中间是边缘光色。
 * 用于三格玻璃卡与当前方案卡的行间分隔（004：只用一种方式分隔）。
 */
@Composable
fun V6BGlassDivider(modifier: Modifier = Modifier) {
    val colors = LocalV6BColors.current
    Box(
        modifier = modifier.drawBehind {
            val mid = colors.rimLight.copy(alpha = if (colors.isDark) 0.22f else 0.75f)
            val brush = if (size.width >= size.height) {
                Brush.horizontalGradient(
                    colors = listOf(Color.Transparent, mid, Color.Transparent),
                    startX = 0f,
                    endX = size.width,
                )
            } else {
                Brush.verticalGradient(
                    colors = listOf(Color.Transparent, mid, Color.Transparent),
                    startY = 0f,
                    endY = size.height,
                )
            }
            drawRect(brush = brush)
        }
    )
}

/** 小圆点（状态指示 / 三格卡的色标）：非玻璃元件，纯色 + 柔光外圈。 */
@Composable
internal fun V6BDot(color: Color, size: Dp = 8.dp, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(size * 1.9f)
                .clip(CircleShape)
                .background(color.copy(alpha = 0.22f))
        )
        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(color)
        )
    }
}
