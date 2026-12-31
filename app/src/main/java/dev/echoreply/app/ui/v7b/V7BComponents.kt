package dev.echoreply.app.ui.v7b

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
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
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// ─────────────────────────────────────────────────────────────────────────────
// 细节 1：去掉点击高亮与残留悬停
// ─────────────────────────────────────────────────────────────────────────────

/**
 * 空指示器：等价于 `-webkit-tap-highlight-color: transparent`。
 * 点击时只画内容本身，不叠任何水波纹 / 高亮方块；按下反馈交给各组件自己的 pressed 状态。
 * 用 [IndicationNodeFactory] 实现（不依赖已废弃的 rememberUpdatedInstance），节点什么都不画。
 */
object V7BNoIndication : IndicationNodeFactory {
    override fun create(interactionSource: InteractionSource): DelegatableNode = V7BNoIndicationNode()

    override fun equals(other: Any?): Boolean = other === this

    override fun hashCode(): Int = -1

    private class V7BNoIndicationNode : Modifier.Node()
}

/** 把 [LocalIndication] 置空：整棵子树里的 `clickable` 都不会再画默认点击高亮。 */
@Composable
fun V7BNoRipple(content: @Composable () -> Unit) {
    CompositionLocalProvider(
        LocalIndication provides V7BNoIndication,
        content = content,
    )
}

/**
 * 是否有可悬停的指针（鼠标 / 触控板）。等价于 CSS `@media (hover: hover)`：
 * 触屏上恒为 false，所有悬停样式只在它为 true 时生效，避免「点一下 hover 粘住」。
 */
val LocalV7BMousePresent = compositionLocalOf { false }

// ─────────────────────────────────────────────────────────────────────────────
// 细节 2：底部滚动收放 Tab
// ─────────────────────────────────────────────────────────────────────────────

/** 底栏入口（顺序即 tab 下标）。只用 core 图标。 */
internal data class V7BDestination(val label: String, val icon: ImageVector)

internal val V7BDestinations: List<V7BDestination> = listOf(
    V7BDestination("总览", Icons.Default.Home),
    V7BDestination("试答", Icons.Default.Edit),
    V7BDestination("模型", Icons.Default.Star),
    V7BDestination("设置", Icons.Default.Settings),
)

/** 底部留给浮动底栏的高度：foot-gap 21 + bar 62 + 8（站点 --foot-bar-room）。 */
internal val V7BBarRoom: Dp = 91.dp

// 站点 standalone（已安装 App）口径：21px 边距、62px 高、24px 图标、10/13 标签、44px 收起胶囊
private val BarHeight: Dp = 62.dp
private val BarHeightFolded: Dp = 44.dp
private val BarGap: Dp = 21.dp
private val BarPadding: Dp = 4.dp
private val BarIconSize: Dp = 24.dp
private val FoldPad: Dp = 14.dp
private val FoldGap: Dp = 6.dp

private val V7BBarLabelStyle = TextStyle(fontSize = 10.sp, lineHeight = 13.sp, fontWeight = FontWeight.Medium)
private val V7BFoldLabelStyle = TextStyle(fontSize = 11.sp, lineHeight = 14.sp, fontWeight = FontWeight.Medium)

/**
 * v7b 底部浮动 Tab 栏（毛玻璃胶囊）。
 *
 * - 完整形态：底部居中浮动，距底 21dp + 导航栏安全区，高 62dp、4dp 内边距、胶囊圆角；
 *   4 个入口（总览 / 试答 / 模型 / 设置）平分宽度，选中项坐在一块会滑动的浅色滑块上。
 * - 收起形态（[collapsed] = true）：水平居中收拢成 44dp 高的小胶囊，只保留当前项的
 *   图标（左）+ 名称（1.1×），两侧 14dp、间距 6dp；只有胶囊本身接收点击，点它 → [onExpand]。
 * - 毛玻璃画在内层：外框本身不带底色，[v7bPlateBackground] 在胶囊路径内重绘模糊内容层
 *   + 82% 表面色 + 0.5dp hairline（站点 4b：背景 / 模糊 / 阴影移到内层，外框无底色）。
 * - 形态切换：宽 / 高 280ms ease-out 对称收放，内容先淡出（约 100ms），展开时等板子
 *   基本打开再淡入（延迟 140ms）。
 *
 * @param selected 当前 tab 下标
 * @param onSelect 切到另一个 tab
 * @param collapsed 是否收起（由 [rememberCollapseState] 驱动）
 * @param onExpand 轻点收起后的胶囊 → 展开
 * @param blurLayer 壳层录制的模糊内容层（API < 31 传 null，降级为半透明底）
 * @param onSelectCurrent 轻点当前 tab：页面回到顶部（总览页实现）
 */
@Composable
fun V7BBottomBar(
    selected: Int,
    onSelect: (Int) -> Unit,
    collapsed: Boolean,
    onExpand: () -> Unit,
    modifier: Modifier = Modifier,
    blurLayer: GraphicsLayer? = null,
    onSelectCurrent: (() -> Unit)? = null,
) {
    val scheme = MaterialTheme.colorScheme
    val dark = LocalV7BDarkTheme.current
    val density = LocalDensity.current
    val selectedIndex = selected.coerceIn(0, V7BDestinations.lastIndex)
    val selectedDest = V7BDestinations[selectedIndex]

    // 收起胶囊宽度：14 + 24 + 6 + 标签宽（2 字 × 10sp × 1.1）+ 14
    val foldedLabelWidth = with(density) { 22.sp.toDp() }
    val foldedWidth = FoldPad * 2 + BarIconSize + FoldGap + foldedLabelWidth

    val origin = remember { mutableStateOf(Offset.Zero) }
    val capsuleShape = RoundedCornerShape(50)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(bottom = BarGap),
    ) {
        val expandedWidth = (maxWidth - BarGap * 2).coerceAtLeast(0.dp)
        val barWidth by animateDpAsState(
            targetValue = if (collapsed) foldedWidth.coerceAtMost(expandedWidth) else expandedWidth,
            animationSpec = tween(durationMillis = V7B_FOLD_ANIM_MS, easing = V7BEaseOut),
            label = "v7bBarWidth",
        )
        val barHeight by animateDpAsState(
            targetValue = if (collapsed) BarHeightFolded else BarHeight,
            animationSpec = tween(durationMillis = V7B_FOLD_ANIM_MS, easing = V7BEaseOut),
            label = "v7bBarHeight",
        )

        // 选中滑块：展开态可见；切换 tab 时 320ms 滑过去（站点 view-mark）
        val markAlpha by animateFloatAsState(
            targetValue = if (collapsed) 0f else 1f,
            animationSpec = tween(durationMillis = 100),
            label = "v7bMarkAlpha",
        )
        val innerWidth = (barWidth - BarPadding * 2).coerceAtLeast(0.dp)
        val markWidth = innerWidth / V7BDestinations.size
        val markOffset by animateDpAsState(
            targetValue = markWidth * selectedIndex,
            animationSpec = tween(durationMillis = 320, easing = V7BEaseOut),
            label = "v7bMarkOffset",
        )

        // 收起胶囊的按下反馈（无高亮、无阴影，只有轻微回缩）
        val capsuleInteraction = remember { MutableInteractionSource() }
        val capsulePressed by capsuleInteraction.collectIsPressedAsState()

        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .width(barWidth)
                .height(barHeight)
                .onGloballyPositioned { origin.value = it.positionInRoot() }
                .shadow(
                    elevation = 8.dp,
                    shape = capsuleShape,
                    clip = false,
                    ambientColor = Color.Black.copy(alpha = 0.16f),
                    spotColor = Color.Black.copy(alpha = 0.16f),
                )
                .then(v7bPlateBackground(blurLayer = blurLayer, origin = origin, dark = dark))
                .then(
                    if (collapsed) {
                        Modifier
                            .clickable(
                                interactionSource = capsuleInteraction,
                                indication = null,
                                role = Role.Button,
                                onClickLabel = "展开导航栏",
                                onClick = onExpand,
                            )
                            .graphicsLayer {
                                val s = if (capsulePressed) 0.96f else 1f
                                scaleX = s
                                scaleY = s
                            }
                    } else {
                        Modifier
                    },
                ),
        ) {
            // ── 展开态：滑块 + 4 个入口 ──
            AnimatedVisibility(
                visible = !collapsed,
                enter = fadeIn(tween(durationMillis = 140, delayMillis = 140)),
                exit = fadeOut(tween(durationMillis = 100)),
                modifier = Modifier.matchParentSize(),
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .padding(start = BarPadding)
                            .offset(x = markOffset)
                            .width(markWidth)
                            .height((barHeight - BarPadding * 2).coerceAtLeast(0.dp))
                            .graphicsLayer { alpha = markAlpha }
                            .then(
                                if (dark) {
                                    Modifier
                                } else {
                                    Modifier.shadow(
                                        elevation = 2.dp,
                                        shape = capsuleShape,
                                        clip = false,
                                        ambientColor = Color.Black.copy(alpha = 0.08f),
                                        spotColor = Color.Black.copy(alpha = 0.14f),
                                    )
                                },
                            )
                            .clip(capsuleShape)
                            .background(if (dark) V7BPalette.DarkMark else V7BPalette.LightMark),
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(BarPadding),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        V7BDestinations.forEachIndexed { index, dest ->
                            V7BBarItem(
                                dest = dest,
                                selected = index == selectedIndex,
                                onClick = {
                                    if (index == selectedIndex) {
                                        onSelectCurrent?.invoke()
                                    } else {
                                        onSelect(index)
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
                            )
                        }
                    }
                }
            }

            // ── 收起态：只保留当前项的图标 + 名称（1.1×）──
            AnimatedVisibility(
                visible = collapsed,
                enter = fadeIn(tween(durationMillis = 140, delayMillis = 160)),
                exit = fadeOut(tween(durationMillis = 80)),
                modifier = Modifier.align(Alignment.Center),
            ) {
                Row(
                    modifier = Modifier
                        .padding(horizontal = FoldPad)
                        .height(BarHeightFolded),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = selectedDest.icon,
                        contentDescription = null,
                        tint = scheme.primary,
                        modifier = Modifier.size(BarIconSize),
                    )
                    Spacer(Modifier.width(FoldGap))
                    Text(
                        text = selectedDest.label,
                        style = V7BFoldLabelStyle,
                        color = scheme.primary,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

/**
 * 毛玻璃板：在胶囊路径内重绘模糊内容层 → 叠 82% 表面色 → 0.5dp hairline。
 *
 * [origin] 是底栏节点在根坐标系里的位置；内容层是在根原点 (0,0) 录制的，
 * 所以先按 (-origin) 平移再画，模糊出的内容才与底栏背后的真实内容对齐。
 */
@Composable
private fun v7bPlateBackground(
    blurLayer: GraphicsLayer?,
    origin: State<Offset>,
    dark: Boolean,
): Modifier {
    val scheme = MaterialTheme.colorScheme
    val tint = scheme.surface.copy(alpha = if (blurLayer != null) 0.82f else 0.94f)
    val hairline = if (dark) V7BPalette.DarkHairline else V7BPalette.LightHairline
    val density = LocalDensity.current
    val strokePx = with(density) { 0.5.dp.toPx() }
    return Modifier.drawBehind {
        val radius = CornerRadius(size.minDimension / 2f, size.minDimension / 2f)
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
        drawRoundRect(color = tint, cornerRadius = radius)
        drawRoundRect(color = hairline, cornerRadius = radius, style = Stroke(width = strokePx))
    }
}

/** 底栏单个入口：图标在上、标签在下（间距 2dp），选中项用强调色；按下回缩、悬停仅在鼠标下生效。 */
@Composable
private fun V7BBarItem(
    dest: V7BDestination,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val mousePresent = LocalV7BMousePresent.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val hovered by interaction.collectIsHoveredAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 900f),
        label = "v7bBarItemScale",
    )
    val tint = if (selected) scheme.primary else scheme.onSurfaceVariant
    val bg = when {
        pressed -> scheme.onSurface.copy(alpha = 0.08f)
        mousePresent && hovered -> scheme.onSurface.copy(alpha = 0.05f)
        else -> Color.Transparent
    }
    Column(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(50))
            .background(bg)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Tab,
                onClick = onClick,
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = dest.icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(BarIconSize),
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = dest.label,
            style = V7BBarLabelStyle,
            color = tint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// 网页风基础组件
// ─────────────────────────────────────────────────────────────────────────────

/** 网页式页头：小眉标 + 大标题 + 说明。 */
@Composable
fun V7BPageHeader(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    eyebrow: String? = null,
) {
    val scheme = MaterialTheme.colorScheme
    Column(modifier = modifier) {
        if (!eyebrow.isNullOrBlank()) {
            Text(
                text = eyebrow,
                style = MaterialTheme.typography.labelMedium,
                color = scheme.primary,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(6.dp))
        }
        Text(
            text = title,
            style = MaterialTheme.typography.headlineLarge.copy(
                fontSize = 34.sp,
                lineHeight = 40.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.6).sp,
            ),
            color = scheme.onBackground,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 24.sp),
            color = scheme.onSurfaceVariant,
        )
    }
}

/**
 * 网页风卡片：16dp 圆角、surfaceContainer 底（浅色 #F5F5F7 / 深色 #1C1C1E）。
 * 传 [onClick] 时整卡可点：无高亮，只有按下变深 + 鼠标悬停变浅（触屏不触发悬停）。
 */
@Composable
fun V7BCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val dark = LocalV7BDarkTheme.current
    val mousePresent = LocalV7BMousePresent.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val hovered by interaction.collectIsHoveredAsState()
    val bg = when {
        onClick == null -> scheme.surfaceContainer
        pressed -> if (dark) V7BPalette.DarkCardPressed else V7BPalette.LightCardPressed
        mousePresent && hovered -> if (dark) V7BPalette.DarkCardHover else V7BPalette.LightCardHover
        else -> scheme.surfaceContainer
    }
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(bg)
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
                },
            )
            .padding(contentPadding),
        content = content,
    )
}

/** 卡片小标题（次要文字色、半粗）。 */
@Composable
fun V7BCardTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        modifier = modifier,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        fontWeight = FontWeight.SemiBold,
    )
}

/** 信息行：左标签（次要色）+ 右值（主色、右对齐）。 */
@Composable
fun V7BInfoRow(label: String, value: String, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = scheme.onSurfaceVariant,
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = scheme.onSurface,
            fontWeight = FontWeight.Medium,
            textAlign = androidx.compose.ui.text.style.TextAlign.End,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
    }
}

/** 0.5dp 分隔线（站点 hairline）。 */
@Composable
fun V7BSeparator(modifier: Modifier = Modifier) {
    HorizontalDivider(
        modifier = modifier,
        thickness = 0.5.dp,
        color = MaterialTheme.colorScheme.outlineVariant,
    )
}

/**
 * 胶囊标签。浅色下是白底小胶囊（压在 #F5F5F7 卡片上）；[highlighted] 用强调色浅底。
 * 传 [onClick] 时可点：无高亮，按下变淡。
 */
@Composable
fun V7BPill(
    text: String,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
    leading: ImageVector? = null,
    onClick: (() -> Unit)? = null,
) {
    val scheme = MaterialTheme.colorScheme
    val dark = LocalV7BDarkTheme.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val bg = when {
        highlighted -> scheme.primary.copy(alpha = 0.14f)
        dark -> Color(0xFF2C2C2E)
        else -> Color(0xFFFFFFFF)
    }
    val fg = if (highlighted) scheme.primary else scheme.onSurfaceVariant
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(bg)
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
                },
            )
            .then(
                if (onClick != null && pressed) {
                    Modifier.graphicsLayer { alpha = 0.7f }
                } else {
                    Modifier
                },
            )
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leading != null) {
            Icon(
                imageVector = leading,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(14.dp),
            )
            Spacer(Modifier.width(4.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = fg,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
        )
    }
}

/**
 * v7b 按钮：自绘（不用 Material3 Button 自带的水波纹），indication = null。
 * [primary] = true 实心强调色；false 为卡片底 + hairline 描边。
 */
@Composable
fun V7BButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    primary: Boolean = true,
    enabled: Boolean = true,
    icon: ImageVector? = null,
) {
    val scheme = MaterialTheme.colorScheme
    val dark = LocalV7BDarkTheme.current
    val mousePresent = LocalV7BMousePresent.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val hovered by interaction.collectIsHoveredAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.97f else 1f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 900f),
        label = "v7bButtonScale",
    )
    val shape = RoundedCornerShape(12.dp)
    val bg = when {
        !enabled -> scheme.surfaceContainerHighest
        primary -> if (pressed) scheme.primary.copy(alpha = 0.86f) else scheme.primary
        pressed -> if (dark) V7BPalette.DarkCardPressed else V7BPalette.LightCardPressed
        mousePresent && hovered -> if (dark) V7BPalette.DarkCardHover else V7BPalette.LightCardHover
        else -> scheme.surfaceContainer
    }
    val fg = when {
        !enabled -> scheme.onSurfaceVariant
        primary -> scheme.onPrimary
        else -> scheme.onSurface
    }
    Row(
        modifier = modifier
            .height(48.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(bg)
            .then(
                if (primary) {
                    Modifier
                } else {
                    Modifier.border(0.5.dp, scheme.outlineVariant, shape)
                },
            )
            .clickable(
                enabled = enabled,
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = 18.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** 圆形图标底（快捷入口 / 列表行用）：强调色 12% 浅底 + 强调色图标。 */
@Composable
internal fun V7BIconDisc(icon: ImageVector, size: Dp = 32.dp) {
    val scheme = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(scheme.primary.copy(alpha = 0.12f)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = scheme.primary,
            modifier = Modifier.size(size * 0.56f),
        )
    }
}
