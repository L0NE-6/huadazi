package dev.echoreply.app.ui.v6a

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp as lerpDp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.pow

/** 按压位移曲线：cubic-bezier(.22, 1, .36, 1)（tip 001 的 --ease-out）。 */
private val V6AEaseOut = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

/** 冲击波四道色环（tip 013 的 Halo 配色，内 → 外）：[0] 浅色，[1] 深色。 */
private val V6AHaloRings: List<List<Color>> = listOf(
    listOf(
        Color(0xFFFF8C32),
        Color(0xFFFFAF3C),
        Color(0xFFF5C850),
        Color(0xFFFFE196),
    ),
    listOf(
        Color(0xFFFF963C),
        Color(0xFFFFBE46),
        Color(0xFFFFE178),
        Color(0xFFFFF5D2),
    ),
)

/**
 * 拟物按键（tip 001）：
 *
 * - 五层材质：面（180° 渐变）→ 1px rim → 顶部高光 → 底部暗线 → 接触影 + 抬升影；
 * - 按下四处同步：`translateY 1.5dp`、渐变翻转（上深下浅）、外投影收拢、顶部高光翻成内阴影；
 *   浅色按键底边保留 1px 白线（压入纸面的亮边）；
 * - 位移 120ms、颜色/阴影 160ms；`indication = null`，不用 Material ripple；
 * - [primary] = true 为墨键（浅色主题深灰 / 深色主题浅灰），false 为凸起的浅色键。
 */
@Composable
fun V6AButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    primary: Boolean = true,
    enabled: Boolean = true,
) {
    val t = LocalV6ATokens.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val hovered by interaction.collectIsHoveredAsState()

    val press by animateFloatAsState(
        targetValue = if (pressed && enabled) 1f else 0f,
        animationSpec = tween(durationMillis = 120, easing = V6AEaseOut),
        label = "v6a-key-press",
    )
    val hover by animateFloatAsState(
        targetValue = if (hovered && enabled && !pressed) 1f else 0f,
        animationSpec = tween(durationMillis = 160),
        label = "v6a-key-hover",
    )

    val shape = RoundedCornerShape(12.dp)
    val density = LocalDensity.current
    val pressOffsetPx = with(density) { 1.5.dp.toPx() }
    val labelShadowOffset = with(density) {
        Offset(0f, (if (t.dark) 1f else -1f).dp.toPx())
    }

    // 面色：rest → hover → pressed（按下时渐变翻转：上深下浅）
    val restTop = if (primary) t.inkTop else t.keyTop
    val restBottom = if (primary) t.inkBottom else t.keyBottom
    val hoverTop = if (primary) t.inkHoverTop else t.keyHoverTop
    val hoverBottom = if (primary) t.inkHoverBottom else t.keyHoverBottom
    val downTop = if (primary) t.inkDownTop else t.keyDownTop
    val downBottom = if (primary) t.inkDownBottom else t.keyDownBottom
    val topColor = lerp(lerp(restTop, hoverTop, hover), downTop, press)
    val bottomColor = lerp(lerp(restBottom, hoverBottom, hover), downBottom, press)

    val labelColor = if (primary) t.inkText else t.text
    val rim = if (primary) t.inkRim else t.keyRim
    val rimLow = if (primary) t.inkRimLow else t.keyRimLow
    val highlight = if (primary) t.inkHighlight else t.keyHighlight
    val shade = if (primary) t.inkShade else t.keyShade
    val pressedInset = if (primary) t.inkPressedInset else t.keyPressedInset
    val rimLight = if (primary) t.inkRimLight else t.keyRimLight
    val contact = if (primary) t.inkContactShadow else t.keyContactShadow
    val ambient = if (primary) t.inkAmbientShadow else t.keyAmbientShadow

    // 外投影：常态 抬升 4dp + 接触 1.5dp；悬停略抬到 5dp；按下收拢到 1dp + 0dp
    val lift = lerpDp(lerpDp(4.dp, 5.dp, hover), 1.dp, press)
    val contactLift = lerpDp(1.5.dp, 0.dp, press)
    val contentAlpha = if (enabled) 1f else 0.45f

    Box(
        modifier = modifier
            .graphicsLayer {
                translationY = press * pressOffsetPx
                alpha = contentAlpha
            }
            .shadow(
                elevation = lift,
                shape = shape,
                clip = false,
                ambientColor = ambient,
                spotColor = ambient,
            )
            .shadow(
                elevation = contactLift,
                shape = shape,
                clip = false,
                ambientColor = contact,
                spotColor = contact,
            )
            .clip(shape)
            .background(Brush.verticalGradient(listOf(topColor, bottomColor)))
            .drawBehind {
                val inset = 0.5.dp.toPx()
                val corner = CornerRadius(12.dp.toPx() - inset, 12.dp.toPx() - inset)

                // 按下：顶部内阴影（顶部高光翻转）
                if (press > 0.01f) {
                    drawRect(
                        brush = Brush.verticalGradient(
                            0f to pressedInset.copy(alpha = pressedInset.alpha * press),
                            0.38f to Color.Transparent,
                        ),
                        size = size,
                    )
                }
                // 常态：顶部高光 + 底部暗线
                if (press < 0.99f) {
                    val rest = 1f - press
                    drawRect(
                        brush = Brush.verticalGradient(
                            0f to highlight.copy(alpha = highlight.alpha * rest),
                            0.45f to Color.Transparent,
                        ),
                        size = size,
                    )
                    drawRect(
                        brush = Brush.verticalGradient(
                            0.86f to Color.Transparent,
                            1f to shade.copy(alpha = shade.alpha * rest),
                        ),
                        size = size,
                    )
                }
                // 按下：底边 1px 亮线（浅色键压入纸面的白边；墨键保留一道微光）
                if (press > 0.01f) {
                    val y = size.height - 1.dp.toPx()
                    val insetX = 12.dp.toPx()
                    drawLine(
                        color = rimLight.copy(alpha = rimLight.alpha * press),
                        start = Offset(insetX, y),
                        end = Offset(size.width - insetX, y),
                        strokeWidth = 1.dp.toPx(),
                    )
                }
                // 1px rim：上浅下深
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(rim, rimLow)),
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
        Text(
            text = text,
            style = TextStyle(
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp,
                lineHeight = 20.sp,
                letterSpacing = 0.1.sp,
                shadow = if (primary) {
                    Shadow(color = t.inkLabelShadow, offset = labelShadowOffset)
                } else {
                    null
                },
            ),
            color = labelColor,
            maxLines = 1,
            textAlign = TextAlign.Center,
        )
    }
}

/**
 * 拟物卡片：浅色（深色）面 + 1px rim + 柔阴影（接触影 + 环境影）+ 顶部高光 / 底部暗线。
 * 圆角 24dp、内边距 12dp，按 tip 004 的 `r = R − p` 内层圆角正好是 12dp（与按键一致）。
 */
@Composable
fun V6ACard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val t = LocalV6ATokens.current
    val shape = RoundedCornerShape(24.dp)
    Box(
        modifier = modifier
            .shadow(
                elevation = 5.dp,
                shape = shape,
                clip = false,
                ambientColor = t.cardAmbientShadow,
                spotColor = t.cardAmbientShadow,
            )
            .shadow(
                elevation = 1.dp,
                shape = shape,
                clip = false,
                ambientColor = t.cardContactShadow,
                spotColor = t.cardContactShadow,
            )
            .clip(shape)
            .background(Brush.verticalGradient(listOf(t.cardTop, t.cardBottom)))
            .drawBehind {
                val inset = 0.5.dp.toPx()
                drawRect(
                    brush = Brush.verticalGradient(
                        0f to t.cardHighlight,
                        0.35f to Color.Transparent,
                    ),
                    size = size,
                )
                drawRect(
                    brush = Brush.verticalGradient(
                        0.88f to Color.Transparent,
                        1f to t.cardShade,
                    ),
                    size = size,
                )
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(t.cardRim, t.cardRimLow)),
                    topLeft = Offset(inset, inset),
                    size = Size(size.width - inset * 2f, size.height - inset * 2f),
                    cornerRadius = CornerRadius(24.dp.toPx() - inset, 24.dp.toPx() - inset),
                    style = Stroke(width = 1.dp.toPx()),
                )
            },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            content = content,
        )
    }
}

/**
 * 拟物胶囊（tip 004：胶囊与圆形不参与圆角递减，始终保持全圆）：
 * [selected] = true 用墨键材质，false 用凸起的浅色键材质；[onClick] 非空时可点、按下下沉 1dp。
 */
@Composable
fun V6APill(
    text: String,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    val t = LocalV6ATokens.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val press by animateFloatAsState(
        targetValue = if (pressed && onClick != null) 1f else 0f,
        animationSpec = tween(durationMillis = 120, easing = V6AEaseOut),
        label = "v6a-pill-press",
    )
    val shape = CircleShape
    val density = LocalDensity.current
    val pressPx = with(density) { 1.dp.toPx() }

    val restTop = if (selected) t.inkTop else t.keyTop
    val restBottom = if (selected) t.inkBottom else t.keyBottom
    val downTop = if (selected) t.inkDownTop else t.keyDownTop
    val downBottom = if (selected) t.inkDownBottom else t.keyDownBottom
    val topColor = lerp(restTop, downTop, press)
    val bottomColor = lerp(restBottom, downBottom, press)
    val labelColor = if (selected) t.inkText else t.textSecondary
    val rim = if (selected) t.inkRim else t.keyRim
    val rimLow = if (selected) t.inkRimLow else t.keyRimLow
    val highlight = if (selected) t.inkHighlight else t.keyHighlight
    val ambient = if (selected) t.inkAmbientShadow else t.keyAmbientShadow

    Box(
        modifier = modifier
            .graphicsLayer { translationY = press * pressPx }
            .shadow(
                elevation = lerpDp(1.5.dp, 0.5.dp, press),
                shape = shape,
                clip = false,
                ambientColor = ambient,
                spotColor = ambient,
            )
            .clip(shape)
            .background(Brush.verticalGradient(listOf(topColor, bottomColor)))
            .drawBehind {
                val inset = 0.5.dp.toPx()
                drawRect(
                    brush = Brush.verticalGradient(
                        0f to highlight.copy(alpha = highlight.alpha * (1f - press)),
                        0.5f to Color.Transparent,
                    ),
                    size = size,
                )
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(rim, rimLow)),
                    topLeft = Offset(inset, inset),
                    size = Size(size.width - inset * 2f, size.height - inset * 2f),
                    cornerRadius = CornerRadius(size.height / 2f - inset, size.height / 2f - inset),
                    style = Stroke(width = 1.dp.toPx()),
                )
            }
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
            .padding(horizontal = 12.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            color = labelColor,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            lineHeight = 16.sp,
            maxLines = 1,
        )
    }
}

/**
 * 拟物开关：凹槽轨道（顶部内阴影 + rim）+ 凸起旋钮（渐变 + 阴影 + rim）。
 * 选中时轨道渐变到克制的强调色；旋钮用 spring（damping 0.62 / stiffness 560）轻微过冲。
 */
@Composable
fun V6AToggle(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val t = LocalV6ATokens.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val progress by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = 560f),
        label = "v6a-toggle-progress",
    )
    val press by animateFloatAsState(
        targetValue = if (pressed && enabled) 1f else 0f,
        animationSpec = tween(durationMillis = 120, easing = V6AEaseOut),
        label = "v6a-toggle-press",
    )
    val knobOffset by animateDpAsState(
        targetValue = if (checked) 26.dp else 4.dp,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = 560f),
        label = "v6a-toggle-knob",
    )
    val trackShape = RoundedCornerShape(16.dp)
    val trackTop = lerp(t.wellTop, t.accentTop, progress)
    val trackBottom = lerp(t.wellBottom, t.accentBottom, progress)
    val insetColor = lerp(t.wellInset, Color(0x33000000), progress)

    Box(
        modifier = modifier
            .size(width = 54.dp, height = 32.dp)
            .graphicsLayer { alpha = if (enabled) 1f else 0.45f }
            .clip(trackShape)
            .background(Brush.verticalGradient(listOf(trackTop, trackBottom)))
            .drawBehind {
                val inset = 0.5.dp.toPx()
                drawRect(
                    brush = Brush.verticalGradient(
                        0f to insetColor,
                        0.55f to Color.Transparent,
                    ),
                    size = size,
                )
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(t.wellRim, t.keyRim)),
                    topLeft = Offset(inset, inset),
                    size = Size(size.width - inset * 2f, size.height - inset * 2f),
                    cornerRadius = CornerRadius(16.dp.toPx() - inset, 16.dp.toPx() - inset),
                    style = Stroke(width = 1.dp.toPx()),
                )
            }
            .toggleable(
                value = checked,
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                role = Role.Switch,
                onValueChange = onCheckedChange,
            ),
    ) {
        Box(
            modifier = Modifier
                .offset(x = knobOffset, y = 4.dp)
                .size(24.dp)
                .graphicsLayer {
                    val scale = 1f - 0.05f * press
                    scaleX = scale
                    scaleY = scale
                }
                .shadow(
                    elevation = 2.dp,
                    shape = CircleShape,
                    clip = false,
                    ambientColor = t.knobShadow,
                    spotColor = t.knobShadow,
                )
                .clip(CircleShape)
                .background(Brush.verticalGradient(listOf(t.knobTop, t.knobBottom)))
                .drawBehind {
                    val inset = 0.5.dp.toPx()
                    drawCircle(
                        color = t.knobRim,
                        radius = size.minDimension / 2f - inset,
                        center = Offset(size.width / 2f, size.height / 2f),
                        style = Stroke(width = 1.dp.toPx()),
                    )
                },
        )
    }
}

/**
 * 点击冲击波光晕（tip 013 的 overlay-only 降级版）：
 *
 * - 在内容之上叠四道色环（Halo 配色，内 → 外），从点击点向外扩散 1000ms；
 * - 半径增长 `(1 − 2^(−9t)) / (1 − 2^(−9))`，强度 `min(1, t/0.03) × (1 − t^2.2)`；
 * - 每环权重 `exp(−1.1 × (偏移/2)²)`；深色用 `BlendMode.Screen` 加光，浅色用普通 alpha；
 * - 不采样页面，因此不做透镜扭曲与色散；`clipToBounds` 保证只在内容区内扩散。
 */
@Composable
fun V6ATapHaloBox(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val t = LocalV6ATokens.current
    val density = LocalDensity.current
    val progress = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    var origin by remember { mutableStateOf(Offset.Zero) }
    var maxRadius by remember { mutableFloatStateOf(0f) }
    val ringWidth = with(density) { 72.dp.toPx() }
    val rings = if (t.dark) V6AHaloRings[1] else V6AHaloRings[0]
    val baseAlpha = if (t.dark) 0.40f else 0.22f
    val blend = if (t.dark) BlendMode.Screen else BlendMode.SrcOver

    Box(
        modifier = modifier
            .clipToBounds()
            .pointerInput(Unit) {
                detectTapGestures(onTap = { position ->
                    origin = position
                    val w = size.width.toFloat()
                    val h = size.height.toFloat()
                    // 以点击点到最远角的距离作为终半径：整段 1s 内色环都留在屏幕里
                    maxRadius = maxOf(
                        hypot(position.x, position.y),
                        hypot(w - position.x, position.y),
                        hypot(position.x, h - position.y),
                        hypot(w - position.x, h - position.y),
                    )
                    scope.launch {
                        progress.snapTo(0f)
                        progress.animateTo(
                            targetValue = 1f,
                            animationSpec = tween(durationMillis = 1000, easing = LinearEasing),
                        )
                    }
                })
            }
            .drawWithContent {
                drawContent()
                val time = progress.value
                if (time > 0f && time < 1f && maxRadius > 0f) {
                    val strength = min(1f, time / 0.03f) * (1f - time.pow(2.2f))
                    val growth = (1f - 2f.pow(-9f * time)) / (1f - 2f.pow(-9f))
                    val radius = maxRadius * growth
                    for (i in 0..3) {
                        val slot = i - 1.5f
                        val weight = exp(-1.1f * (slot / 2f) * (slot / 2f))
                        val ringRadius = radius + slot * ringWidth * 0.55f
                        if (ringRadius > 0f) {
                            drawCircle(
                                color = rings[i],
                                radius = ringRadius,
                                center = origin,
                                alpha = (strength * weight * baseAlpha).coerceIn(0f, 1f),
                                style = Stroke(width = ringWidth * 0.75f),
                                blendMode = blend,
                            )
                        }
                    }
                }
            },
        content = content,
    )
}
