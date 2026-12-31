package dev.echoreply.app.ui.v8

import android.graphics.RenderEffect as AndroidRenderEffect
import android.os.Build
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RenderEffect as ComposeRenderEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp as lerpDp
import androidx.compose.ui.unit.sp
import dev.echoreply.app.ui.glass.rememberLiquidGlassShader
import kotlinx.coroutines.delay

/**
 * EchoReply · UI v8 组件库。
 *
 * 四个来源的落点：
 * - **方案 A 简洁版**：大标题 [V8PageTitle]、分组标签 [V8SectionLabel]、白卡 [V8Card]（20dp 圆角，无玻璃）、
 *   列表行 [V8Row]、分隔线 [V8Divider]、状态卡 [V8StatusCard]；
 * - **方向 A 拟物**：按键 [V8Button]（五层材质：面渐变 → 1px rim → 顶部高光 → 底部暗线 → 外投影；
 *   按下 translateY 1.5dp + 渐变翻转 + 顶部内阴影，120ms cubic-bezier(.22,1,.36,1)）；
 * - **方向 B 液态玻璃**：[V8GlassCard]（API 33+ AGSL 折射 / API 31–32 blur 16dp / 更低半透明降级），
 *   背景层复用 [drawV8Scene] 并按元素绝对位置平移；
 * - **方向 C 动效流式**：[V8AnimatedNumber]（1200ms expo-out + tnum）、[V8StreamingText]（按字符出生时间
 *   + 前 60% 清 1.5dp 模糊）、[V8AgentLoader]（环形旋转 / ✓ / !）、[V8ElasticIn]（spring 0.68 / 700 + 8dp + alpha 170ms）。
 *
 * 颜色一律取 [LocalV8Colors] 或 `MaterialTheme.colorScheme`，不写死色值（`Color.Transparent` 除外）。
 */

/** 站点缓动 `cubic-bezier(.22, 1, .36, 1)`（--ease-out）。 */
private val V8CompEaseOut: Easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

/** Count up 的 expo-out（1 − 2^(−10t) 近似）。 */
private val V8CompExpoOut: Easing = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)

// ---------------------------------------------------------------------------
// 一、方案 A：页标题 / 分组标签 / 白卡 / 行 / 分隔线
// ---------------------------------------------------------------------------

/** 页标题：30sp Bold 大标题 + 可选 13sp 灰色副标题（直接印在页面底色上）。 */
@Composable
fun V8PageTitle(title: String, subtitle: String? = null) {
    val colors = LocalV8Colors.current
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = title,
            style = V8Type.display,
            color = colors.text,
        )
        if (!subtitle.isNullOrBlank()) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = V8Type.small,
                color = colors.textSecondary,
            )
        }
    }
}

/** 分组标签：13sp 灰（放在卡片上方，间距交给外层 Column 的 Arrangement）。 */
@Composable
fun V8SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        modifier = modifier,
        style = V8Type.small,
        color = LocalV8Colors.current.textSecondary,
    )
}

/** 白卡：方案 A 的纯白 20dp 圆角卡（无玻璃、无描边、极轻阴影），内边距 16dp。 */
@Composable
fun V8Card(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = LocalV8Colors.current
    val shape = RoundedCornerShape(20.dp)
    Surface(
        modifier = modifier,
        shape = shape,
        color = colors.surface,
        tonalElevation = 0.dp,
        shadowElevation = 0.5.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (onClick != null) {
                        Modifier
                            .clip(shape)
                            .clickable(onClick = onClick)
                    } else {
                        Modifier
                    }
                )
                .padding(16.dp),
            content = content,
        )
    }
}

/** 列表行：图标（可选）+ 标题 + 副标题 + 尾部（值 / 箭头）。放在 [V8Card] 里时不用再加左右内边距。 */
@Composable
fun V8Row(
    icon: ImageVector? = null,
    title: String,
    subtitle: String? = null,
    value: String? = null,
    showChevron: Boolean = false,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val colors = LocalV8Colors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) {
                    Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onClick)
                } else {
                    Modifier
                }
            )
            .heightIn(min = 52.dp)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(colors.accentSubtle),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = colors.accent,
                    modifier = Modifier.size(18.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = V8Type.title,
                color = colors.text,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = V8Type.small,
                    color = colors.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (!value.isNullOrBlank()) {
            Spacer(Modifier.width(8.dp))
            Text(
                text = value,
                style = V8Type.small,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (showChevron) {
            Spacer(Modifier.width(4.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = colors.textTertiary,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

/** 卡片内行间分隔线：1dp，取 [V8Colors.border]。 */
@Composable
fun V8Divider() {
    HorizontalDivider(
        modifier = Modifier.fillMaxWidth(),
        thickness = 1.dp,
        color = LocalV8Colors.current.border,
    )
}

// ---------------------------------------------------------------------------
// 二、方案 A + 方向 B：液态玻璃卡
// ---------------------------------------------------------------------------

/** 四角圆角（px），顺序与 AGSL `cornerRadii` = (tl, tr, bl, br) 一致。 */
private data class V8CornerRadii(val tl: Float, val tr: Float, val bl: Float, val br: Float)

/** 从 [Shape] 提取四角圆角（px）；取不到时回退 24dp。 */
private fun v8CornerRadii(shape: Shape, density: Density, layerSize: IntSize): V8CornerRadii {
    val fallback = with(density) { 24.dp.toPx() }
    val rounded = shape as? CornerBasedShape
        ?: return V8CornerRadii(fallback, fallback, fallback, fallback)
    return runCatching {
        val s = Size(layerSize.width.toFloat(), layerSize.height.toFloat())
        V8CornerRadii(
            tl = rounded.topStart.toPx(s, density),
            tr = rounded.topEnd.toPx(s, density),
            bl = rounded.bottomStart.toPx(s, density),
            br = rounded.bottomEnd.toPx(s, density),
        )
    }.getOrElse { V8CornerRadii(fallback, fallback, fallback, fallback) }
}

/**
 * 液态玻璃卡（方向 B，圆角默认 24dp，内容不加内边距，由调用方自己 `padding(16.dp)`）。
 *
 * 结构（外层 Box 内三层）：
 * 1. **背景层**（`matchParentSize`）：按元素在窗口里的绝对位置平移重画 [drawV8Scene]，
 *    API 33+ 走 AGSL 液态玻璃着色器（边缘折射 + 色散 + 磨砂 + 边缘高光），
 *    API 31–32 用 `Modifier.blur(16.dp)` 磨砂，API < 31 直接画场景 + 半透明 surface 降级；
 * 2. **叠层**（`matchParentSize`）：tint（[V8Colors.glassTint]）+ 顶部高光渐变 + 1dp [V8Colors.glassBorder]；
 * 3. **content**：正常参与布局（撑开高度），绘制在玻璃之上，**不参与折射**，保证文字清晰。
 */
@Composable
fun V8GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    content: @Composable BoxScope.() -> Unit,
) {
    val colors = LocalV8Colors.current
    val scheme = MaterialTheme.colorScheme
    val sceneSize = rememberV8SceneSize()
    val density = LocalDensity.current
    val shader = rememberLiquidGlassShader()
    val sdkInt = Build.VERSION.SDK_INT

    var origin by remember { mutableStateOf(Offset.Zero) }
    var layerSize by remember { mutableStateOf(IntSize.Zero) }
    var shaderFailed by remember { mutableStateOf(false) }

    val radii = remember(shape, density, layerSize) { v8CornerRadii(shape, density, layerSize) }
    val tintColor = colors.glassTint

    // 三条路径：AGSL（API 33+ 且 shader 可用）→ blur（API 31–32）→ 半透明 surface（API 26–30 或 shader 失败）。
    val useShader = sdkInt >= Build.VERSION_CODES.TIRAMISU && shader != null && !shaderFailed
    val useBlur = sdkInt >= Build.VERSION_CODES.S && sdkInt < Build.VERSION_CODES.TIRAMISU
    val useSolid = !useShader && !useBlur

    // 尺寸 / 参数 / 主题色变化时重设 uniform 并重建 RenderEffect（同一个 shader 实例）。
    val effect: ComposeRenderEffect? = remember(useShader, shader, layerSize, radii, tintColor, density) {
        val activeShader = shader
        if (!useShader || activeShader == null || layerSize.width <= 0 || layerSize.height <= 0) {
            null
        } else {
            runCatching {
                val scale = density.density
                activeShader.setFloatUniform("size", layerSize.width.toFloat(), layerSize.height.toFloat())
                activeShader.setFloatUniform("cornerRadii", radii.tl, radii.tr, radii.bl, radii.br)
                activeShader.setFloatUniform("refractionHeight", 20f * scale)
                activeShader.setFloatUniform("refractionAmount", 7f * scale)
                activeShader.setFloatUniform("depthEffect", 0.34f)
                activeShader.setFloatUniform("chromaticAberration", 0.22f)
                activeShader.setFloatUniform("frost", 0.12f)
                activeShader.setFloatUniform("highlight", 0.55f)
                // glassTint 的 alpha 给导航做半透明底用；玻璃折射里只取很淡的一层着色
                val tintAlpha = (tintColor.alpha * 0.28f).coerceIn(0f, 0.35f)
                activeShader.setFloatUniform(
                    "tint",
                    tintColor.red,
                    tintColor.green,
                    tintColor.blue,
                    tintAlpha,
                )
                AndroidRenderEffect
                    .createRuntimeShaderEffect(activeShader, "content")
                    .asComposeRenderEffect()
            }.getOrNull()
        }
    }

    // shader 路径创建 RenderEffect 失败 → 永久降级到 blur / 半透明，不再重试。
    if (useShader && layerSize.width > 0 && layerSize.height > 0 && effect == null) {
        SideEffect { shaderFailed = true }
    }

    Box(modifier = modifier) {
        // 1) 背景层：与 V8Backdrop 同一场景，按元素绝对位置平移进本层，再折射 / 磨砂 / 原样。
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
                        useBlur -> Modifier.blur(16.dp, BlurredEdgeTreatment(shape))
                        else -> Modifier
                    }
                )
                .drawBehind {
                    runCatching {
                        translate(left = -origin.x, top = -origin.y) {
                            drawV8Scene(scheme, sceneSize)
                        }
                    }
                }
        )

        // 2) 叠层：tint + 顶部高光 + 1dp 玻璃描边。
        Box(
            modifier = Modifier
                .matchParentSize()
                .clip(shape)
                .drawBehind {
                    val w = size.width
                    val h = size.height
                    if (w <= 0f || h <= 0f) return@drawBehind

                    // 着色 / 降级底
                    when {
                        useShader -> drawRect(color = tintColor.copy(alpha = tintColor.alpha * 0.18f))
                        useBlur -> drawRect(color = tintColor.copy(alpha = (tintColor.alpha * 0.85f).coerceAtMost(0.8f)))
                        else -> drawRect(color = colors.surface.copy(alpha = 0.86f))
                    }

                    // 顶部高光（玻璃厚度）
                    val topH = h * 0.48f
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                scheme.surfaceBright.copy(alpha = if (useShader) 0.26f else 0.20f),
                                Color.Transparent,
                            ),
                            startY = 0f,
                            endY = topH,
                        ),
                        topLeft = Offset.Zero,
                        size = Size(w, topH),
                    )

                    // 1dp 玻璃描边
                    val outline = shape.createOutline(size, layoutDirection, this)
                    drawOutline(
                        outline = outline,
                        color = colors.glassBorder,
                        style = Stroke(width = 1.dp.toPx()),
                    )
                }
        )

        // 3) 内容：正常参与布局（撑开高度），绘制在玻璃之上，不参与折射。
        content()
    }
}

// ---------------------------------------------------------------------------
// 三、方向 A 拟物：按键（五层材质 + 按压位移 + 渐变翻转）
// ---------------------------------------------------------------------------

/** v8 按键样式：Primary 强调色实心拟物键 / Secondary 浅色键面 + 描边 / Subtle 文本按钮。 */
enum class V8ButtonKind { Primary, Secondary, Subtle }

/**
 * 拟物按键（方向 A）：
 *
 * - 五层材质：面（垂直渐变）→ 1px rim → 顶部 1px 高光 → 底部 1px 暗线 → 外投影（接触影 + 抬升影）；
 * - 按下同步：`translateY(1.5dp)`、渐变翻转、顶部高光翻成内阴影、外投影收拢，位移 120ms
 *   `cubic-bezier(.22, 1, .36, 1)`；`indication = null`，不用 Material ripple；
 * - Primary：强调色实心（渐变由 accent 与 surfaceBright / scrim 混出，不写死色值）+ onAccent 文字；
 * - Secondary：keyFace 浅色键面 + outlineVariant 描边 + 主文字色；
 * - Subtle：纯文字按钮，accent 文字，无面、无投影。
 */
@Composable
fun V8Button(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    kind: V8ButtonKind = V8ButtonKind.Primary,
    enabled: Boolean = true,
    icon: ImageVector? = null,
) {
    val colors = LocalV8Colors.current
    val scheme = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val press by animateFloatAsState(
        targetValue = if (pressed && enabled) 1f else 0f,
        animationSpec = tween(durationMillis = 120, easing = V8CompEaseOut),
        label = "v8ButtonPress",
    )
    val density = LocalDensity.current
    val pressOffsetPx = with(density) { 1.5.dp.toPx() }
    val shape = RoundedCornerShape(12.dp)

    // ── Subtle：文本按钮 ────────────────────────────────────────────────
    if (kind == V8ButtonKind.Subtle) {
        val contentColor = if (enabled) colors.accent else colors.textTertiary
        Box(
            modifier = modifier
                .graphicsLayer { alpha = if (enabled) 1f else 0.55f }
                .clip(shape)
                .clickable(
                    interactionSource = interaction,
                    indication = null,
                    enabled = enabled,
                    role = Role.Button,
                    onClick = onClick,
                )
                .heightIn(min = 44.dp)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center,
        ) {
            V8ButtonContent(text = text, icon = icon, color = contentColor)
        }
        return
    }

    // ── Primary / Secondary：五层材质 ──────────────────────────────────
    val faceTop: Color
    val faceBottom: Color
    val downTop: Color
    val downBottom: Color
    val contentColor: Color
    if (kind == V8ButtonKind.Primary) {
        faceTop = lerp(colors.accent, scheme.surfaceBright, 0.16f)
        faceBottom = lerp(colors.accent, scheme.scrim, 0.08f)
        downTop = lerp(colors.accent, scheme.scrim, 0.12f)
        downBottom = lerp(colors.accent, scheme.surfaceBright, 0.08f)
        contentColor = colors.onAccent
    } else {
        faceTop = lerp(colors.keyFace, scheme.surfaceBright, 0.55f)
        faceBottom = colors.keyFacePressed
        downTop = colors.keyFacePressed
        downBottom = colors.keyFace
        contentColor = colors.text
    }
    val topColor = lerp(faceTop, downTop, press)
    val bottomColor = lerp(faceBottom, downBottom, press)
    val highlight = scheme.surfaceBright
    val shade = scheme.scrim
    val rimColor = if (kind == V8ButtonKind.Secondary) scheme.outlineVariant else colors.keyRim

    Box(
        modifier = modifier
            .graphicsLayer {
                translationY = press * pressOffsetPx
                alpha = if (enabled) 1f else 0.45f
            }
            .shadow(
                elevation = lerpDp(2.dp, 0.5.dp, press),
                shape = shape,
                clip = false,
                ambientColor = shade.copy(alpha = 0.10f),
                spotColor = shade.copy(alpha = 0.18f),
            )
            .shadow(
                elevation = lerpDp(1.dp, 0.25.dp, press),
                shape = shape,
                clip = false,
                ambientColor = shade.copy(alpha = 0.14f),
                spotColor = shade.copy(alpha = 0.14f),
            )
            .clip(shape)
            .background(Brush.verticalGradient(listOf(topColor, bottomColor)))
            .drawBehind {
                val inset = 0.5.dp.toPx()
                val corner = CornerRadius(12.dp.toPx() - inset, 12.dp.toPx() - inset)

                // 按下：顶部内阴影（常态高光翻转成暗部）
                if (press > 0.01f) {
                    drawRect(
                        brush = Brush.verticalGradient(
                            0f to shade.copy(alpha = 0.26f * press),
                            0.42f to Color.Transparent,
                        ),
                        size = size,
                    )
                }
                // 常态：顶部 1px 高光 + 底部 1px 暗线
                if (press < 0.99f) {
                    val rest = 1f - press
                    drawRect(
                        brush = Brush.verticalGradient(
                            0f to highlight.copy(
                                alpha = (if (kind == V8ButtonKind.Primary) 0.55f else 0.95f) * rest,
                            ),
                            0.46f to Color.Transparent,
                        ),
                        size = size,
                    )
                    drawRect(
                        brush = Brush.verticalGradient(
                            0.86f to Color.Transparent,
                            1f to shade.copy(alpha = 0.18f * rest),
                        ),
                        size = size,
                    )
                }
                // 按下：底边 1px 亮线（键压入面里的反光）
                if (press > 0.01f) {
                    val y = size.height - 1.dp.toPx()
                    val insetX = 12.dp.toPx()
                    drawLine(
                        color = highlight.copy(alpha = 0.35f * press),
                        start = Offset(insetX, y),
                        end = Offset(size.width - insetX, y),
                        strokeWidth = 1.dp.toPx(),
                    )
                }
                // 1px rim：上亮下暗
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        listOf(
                            highlight.copy(alpha = if (kind == V8ButtonKind.Primary) 0.35f else 0.85f),
                            rimColor,
                        ),
                    ),
                    topLeft = Offset(inset, inset),
                    size = Size(size.width - inset * 2f, size.height - inset * 2f),
                    cornerRadius = corner,
                    style = Stroke(width = 1.dp.toPx()),
                )
            }
            .heightIn(min = 44.dp)
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = 20.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        V8ButtonContent(text = text, icon = icon, color = contentColor)
    }
}

/** 按键内容：可选图标 + 15sp SemiBold 文案（居中）。 */
@Composable
private fun V8ButtonContent(text: String, icon: ImageVector?, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(6.dp))
        }
        Text(
            text = text,
            style = V8Type.title.copy(fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold),
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

// ---------------------------------------------------------------------------
// 四、方案 A：状态卡 / 开关
// ---------------------------------------------------------------------------

/** 状态卡：primaryContainer 底 + 左侧标题 / 副标题 + 右侧大号 ✓ / !。 */
@Composable
fun V8StatusCard(title: String, subtitle: String, ok: Boolean, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = scheme.primaryContainer,
        contentColor = scheme.onPrimaryContainer,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = V8Type.title,
                    color = scheme.onPrimaryContainer,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (subtitle.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = subtitle,
                        style = V8Type.small,
                        color = scheme.onPrimaryContainer.copy(alpha = 0.74f),
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(scheme.primary.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (ok) Icons.Default.Check else Icons.Default.Warning,
                    contentDescription = if (ok) "正常" else "注意",
                    tint = scheme.primary,
                    modifier = Modifier.size(26.dp),
                )
            }
        }
    }
}

/** 开关：M3 Switch，颜色全部取 v8 语义色。 */
@Composable
fun V8Toggle(checked: Boolean, onCheckedChange: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    val colors = LocalV8Colors.current
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = modifier,
        colors = SwitchDefaults.colors(
            checkedThumbColor = colors.onAccent,
            checkedTrackColor = colors.accent,
            checkedBorderColor = Color.Transparent,
            uncheckedThumbColor = colors.surface,
            uncheckedTrackColor = colors.surfaceSunken,
            uncheckedBorderColor = colors.borderStrong,
        ),
    )
}

// ---------------------------------------------------------------------------
// 五、方向 C：数字滚动 / 流式文字 / Agent 加载 / 弹性入场
// ---------------------------------------------------------------------------

/** 数字滚动：`animateIntAsState` 1200ms expo-out + 等宽数字 `tnum`。 */
@Composable
fun V8AnimatedNumber(
    value: Int,
    style: TextStyle = V8Type.display,
    color: Color = LocalV8Colors.current.text,
    modifier: Modifier = Modifier,
) {
    val animated by animateIntAsState(
        targetValue = value,
        animationSpec = tween(durationMillis = 1200, easing = V8CompExpoOut),
        label = "v8AnimatedNumber",
    )
    Text(
        text = animated.toString(),
        style = style.copy(fontFeatureSettings = "tnum"),
        color = color,
        maxLines = 1,
        modifier = modifier,
    )
}

/** 流式文字的出现效果：BlurIn（淡入 + 前 60% 清 1.5dp 模糊）/ Rise（淡入 + 轻微上移）。 */
enum class V8StreamEffect { BlurIn, Rise }

/**
 * 流式文字（方向 C）：
 *
 * - 按字符出生时间（第 i 个字在 `(i + 1) / speedCps` 秒出生）用 `buildAnnotatedString`
 *   逐字做 alpha 渐显（400ms ease-out）；未出生的字符仍占位，折行与字号始终不变；
 * - [V8StreamEffect.BlurIn]：最新字符还在前 60% 淡入窗口时，整段文字叠加最多 1.5dp 模糊
 *   （API 31+ 才有 `Modifier.blur`，低版本自动跳过）；
 * - [V8StreamEffect.Rise]：500ms 淡入 + 整段最多 2dp 的上移；
 * - 文本追加（流式 delta）时已出生字符的出生时间不变、不重播；[animateKey] 变化才重播。
 */
@Composable
fun V8StreamingText(
    text: String,
    style: TextStyle = V8Type.body,
    color: Color = LocalV8Colors.current.text,
    modifier: Modifier = Modifier,
    speedCps: Int = 40,
    effect: V8StreamEffect = V8StreamEffect.BlurIn,
    animateKey: Any? = null,
) {
    val cps = speedCps.coerceAtLeast(1).toFloat()
    val times = remember(text, cps) {
        FloatArray(text.length) { i -> (i + 1) / cps }
    }
    var startNanos by remember(animateKey) { mutableLongStateOf(0L) }
    var clockNanos by remember(animateKey) { mutableLongStateOf(0L) }

    LaunchedEffect(text, animateKey) {
        if (text.isEmpty()) return@LaunchedEffect
        if (startNanos == 0L) startNanos = withFrameNanos { it }
        val totalSec = times.lastOrNull() ?: 0f
        val settleSec = 0.45f
        while (true) {
            val now = withFrameNanos { it }
            clockNanos = now
            val elapsed = (now - startNanos) / 1_000_000_000f
            if (elapsed >= totalSec + settleSec) break
        }
        clockNanos = withFrameNanos { it }
    }

    val elapsed = if (startNanos == 0L || clockNanos == 0L) {
        0f
    } else {
        (clockNanos - startNanos) / 1_000_000_000f
    }
    val fadeSec = if (effect == V8StreamEffect.BlurIn) 0.40f else 0.50f
    val blurSec = fadeSec * 0.6f

    var newestAge = Float.MAX_VALUE
    val annotated = buildAnnotatedString {
        for (i in text.indices) {
            val age = elapsed - times.getOrElse(i) { 0f }
            if (age >= 0f && age < newestAge) newestAge = age
            val a = when {
                age <= 0f -> 0f
                age >= fadeSec -> 1f
                else -> V8CompEaseOut.transform(age / fadeSec)
            }
            if (a >= 0.999f) {
                append(text[i])
            } else {
                pushStyle(SpanStyle(color = color.copy(alpha = color.alpha * a)))
                append(text[i])
                pop()
            }
        }
    }

    val blurDp = if (effect == V8StreamEffect.BlurIn && newestAge != Float.MAX_VALUE) {
        (1f - (newestAge / blurSec).coerceIn(0f, 1f)) * 1.5f
    } else {
        0f
    }
    val density = LocalDensity.current
    val risePx = if (effect == V8StreamEffect.Rise && newestAge != Float.MAX_VALUE) {
        (1f - (newestAge / fadeSec).coerceIn(0f, 1f)) * with(density) { 2.dp.toPx() }
    } else {
        0f
    }

    val blurModifier = if (blurDp > 0.05f && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        Modifier.blur(blurDp.dp)
    } else {
        Modifier
    }
    Text(
        text = annotated,
        modifier = modifier
            .then(blurModifier)
            .graphicsLayer { translationY = risePx },
        style = style,
        color = color,
    )
}

/** Agent 加载状态：Ready 画 ✓、Working 转环、Error 画 !。 */
enum class V8AgentState { Ready, Working, Error }

/**
 * Agent 加载动画（方向 C 简化版）：
 * - Working：环形旋转（`rememberInfiniteTransition` 线性相位，底环 + 两段亮弧）；
 * - Ready：画 ✓（success 色）；
 * - Error：画 !（danger 色）。
 */
@Composable
fun V8AgentLoader(state: V8AgentState, modifier: Modifier = Modifier, size: Dp = 20.dp) {
    val colors = LocalV8Colors.current
    val transition = rememberInfiniteTransition(label = "v8AgentLoader")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1100, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "v8AgentPhase",
    )
    Canvas(modifier = modifier.size(size)) {
        val side = this.size.minDimension
        if (side <= 0f) return@Canvas
        val center = Offset(this.size.width / 2f, this.size.height / 2f)
        val stroke = side * 0.11f
        when (state) {
            V8AgentState.Working -> {
                val r = side / 2f - stroke
                if (r <= 0f) return@Canvas
                drawCircle(
                    color = colors.accent.copy(alpha = 0.18f),
                    radius = r,
                    center = center,
                    style = Stroke(width = stroke),
                )
                rotate(degrees = phase * 360f, pivot = center) {
                    drawArc(
                        color = colors.accent,
                        startAngle = -90f,
                        sweepAngle = 110f,
                        useCenter = false,
                        topLeft = Offset(center.x - r, center.y - r),
                        size = Size(r * 2f, r * 2f),
                        style = Stroke(width = stroke, cap = StrokeCap.Round),
                    )
                    drawArc(
                        color = colors.accent.copy(alpha = 0.45f),
                        startAngle = 40f,
                        sweepAngle = 55f,
                        useCenter = false,
                        topLeft = Offset(center.x - r, center.y - r),
                        size = Size(r * 2f, r * 2f),
                        style = Stroke(width = stroke, cap = StrokeCap.Round),
                    )
                }
            }

            V8AgentState.Ready -> {
                val p1 = Offset(center.x - side * 0.22f, center.y + side * 0.02f)
                val p2 = Offset(center.x - side * 0.06f, center.y + side * 0.18f)
                val p3 = Offset(center.x + side * 0.24f, center.y - side * 0.16f)
                drawLine(colors.success, p1, p2, strokeWidth = stroke, cap = StrokeCap.Round)
                drawLine(colors.success, p2, p3, strokeWidth = stroke, cap = StrokeCap.Round)
            }

            V8AgentState.Error -> {
                drawLine(
                    color = colors.danger,
                    start = Offset(center.x, center.y - side * 0.24f),
                    end = Offset(center.x, center.y + side * 0.06f),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round,
                )
                drawCircle(
                    color = colors.danger,
                    radius = stroke * 0.62f,
                    center = Offset(center.x, center.y + side * 0.27f),
                )
            }
        }
    }
}

/**
 * 弹性入场（方向 C）：`AnimatedVisibility` + spring(dampingRatio 0.68 / stiffness 700)
 * + 位移 8dp + 透明度 170ms ease-out；[delayMillis] 用于同屏多块内容的错峰入场。
 */
@Composable
fun V8ElasticIn(
    visible: Boolean = true,
    delayMillis: Int = 0,
    modifier: Modifier = Modifier,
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
    val density = LocalDensity.current
    val offsetPx = with(density) { 8.dp.roundToPx() }
    AnimatedVisibility(
        visible = shown,
        modifier = modifier,
        enter = fadeIn(tween(durationMillis = 170, easing = V8CompEaseOut)) +
            slideInVertically(
                animationSpec = spring(dampingRatio = 0.68f, stiffness = 700f),
                initialOffsetY = { offsetPx },
            ) +
            scaleIn(
                animationSpec = spring(dampingRatio = 0.68f, stiffness = 700f),
                initialScale = 0.96f,
            ),
        exit = fadeOut(tween(durationMillis = 120)) +
            slideOutVertically(tween(durationMillis = 120)) { it / 4 } +
            scaleOut(tween(durationMillis = 120), targetScale = 0.97f),
    ) {
        content()
    }
}
