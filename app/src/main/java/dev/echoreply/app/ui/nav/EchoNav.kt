package dev.echoreply.app.ui.nav

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animateDpAsState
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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.runtime.State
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
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import dev.echoreply.app.ui.EchoType
import kotlin.math.min

/**
 * EchoReply UI v4 · 导航外壳。
 *
 * 玻璃只用于导航：底部浮动胶囊 [EchoBottomBar] 与宽屏右侧竖轨 [EchoRail]。
 * 两者都把 MainActivity 录制的内容层（[blurLayer]，API 31+ 已带 BlurEffect）在
 * 圆角路径内重绘，再叠一层半透明 surface 底与 1dp outlineVariant 描边；
 * API < 31（[blurLayer] 为 null）时自动降级为纯半透明底。
 */

private data class NavEntry(val label: String, val icon: ImageVector)

private val navEntries: List<NavEntry> = listOf(
    NavEntry("总览", Icons.Default.Home),
    NavEntry("试答", Icons.Default.Edit),
    NavEntry("模型", Icons.Default.Star),
    NavEntry("设置", Icons.Default.Settings),
)

/**
 * 毛玻璃背景：圆角路径内重绘模糊内容层 + 半透明底 + 1dp 描边。
 *
 * [origin] 记录导航节点在根坐标系中的位置：内容层是在根原点 (0,0) 录制的，
 * 而 drawBehind 的坐标以节点自身左上角为原点，所以先按 (-origin) 平移再画，
 * 模糊出的内容才与导航背后的真实内容对齐。
 */
@Composable
private fun glassBackground(
    blurLayer: GraphicsLayer?,
    origin: State<Offset>,
    corner: Dp,
): Modifier {
    val scheme = MaterialTheme.colorScheme
    val scrim = scheme.surface.copy(alpha = 0.72f)
    val outline = scheme.outlineVariant
    val density = LocalDensity.current
    val cornerPx = with(density) { corner.toPx() }
    val strokePx = with(density) { 1.dp.toPx() }
    return Modifier.drawBehind {
        val r = min(cornerPx, size.minDimension / 2f)
        val radius = CornerRadius(r, r)
        val widthPx = size.width
        val heightPx = size.height
        val pill = Path().apply {
            addRoundRect(
                RoundRect(
                    left = 0f,
                    top = 0f,
                    right = widthPx,
                    bottom = heightPx,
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
        drawRoundRect(color = scrim, cornerRadius = radius)
        drawRoundRect(color = outline, cornerRadius = radius, style = Stroke(width = strokePx))
    }
}

/** 底部浮动毛玻璃胶囊导航：选中项展开为「图标 + 名称」，未选中只留图标。 */
@Composable
fun EchoBottomBar(
    selected: Int,
    onSelect: (Int) -> Unit,
    blurLayer: GraphicsLayer?,
    modifier: Modifier = Modifier,
) {
    val origin = remember { mutableStateOf(Offset.Zero) }
    val shape = RoundedCornerShape(999.dp)
    Row(
        modifier = modifier
            .onGloballyPositioned { origin.value = it.positionInRoot() }
            .shadow(elevation = 12.dp, shape = shape, clip = false)
            .then(glassBackground(blurLayer = blurLayer, origin = origin, corner = 999.dp))
            .padding(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        navEntries.forEachIndexed { index, entry ->
            BottomBarItem(
                entry = entry,
                selected = selected == index,
                onClick = { onSelect(index) },
            )
        }
    }
}

@Composable
private fun BottomBarItem(
    entry: NavEntry,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val background by animateColorAsState(
        targetValue = if (selected) scheme.secondaryContainer else Color.Transparent,
        animationSpec = tween(durationMillis = 220),
        label = "bottomBarItemBackground",
    )
    val foreground by animateColorAsState(
        targetValue = if (selected) scheme.onSecondaryContainer else scheme.onSurfaceVariant,
        animationSpec = tween(durationMillis = 220),
        label = "bottomBarItemForeground",
    )
    val horizontalPadding by animateDpAsState(
        targetValue = if (selected) 16.dp else 0.dp,
        animationSpec = spring(dampingRatio = 0.75f, stiffness = 400f),
        label = "bottomBarItemPadding",
    )
    Box(
        modifier = Modifier
            .height(46.dp)
            .widthIn(min = 46.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(background)
            .clickable(onClick = onClick)
            .animateContentSize(animationSpec = spring(dampingRatio = 0.75f, stiffness = 400f))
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
                enter = fadeIn(tween(durationMillis = 180, delayMillis = 40)) +
                    expandHorizontally(
                        animationSpec = spring(dampingRatio = 0.75f, stiffness = 400f),
                        expandFrom = Alignment.Start,
                    ),
                exit = fadeOut(tween(durationMillis = 90)) +
                    shrinkHorizontally(
                        animationSpec = tween(durationMillis = 160),
                        shrinkTowards = Alignment.Start,
                    ),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = entry.label,
                        style = EchoType.small,
                        color = foreground,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }
    }
}

/** 宽屏右侧浮动毛玻璃竖轨：只留图标，悬停时在左侧弹出名称提示。 */
@Composable
fun EchoRail(
    selected: Int,
    onSelect: (Int) -> Unit,
    blurLayer: GraphicsLayer?,
    modifier: Modifier = Modifier,
) {
    val origin = remember { mutableStateOf(Offset.Zero) }
    val shape = RoundedCornerShape(30.dp)
    Column(
        modifier = modifier
            .onGloballyPositioned { origin.value = it.positionInRoot() }
            .shadow(elevation = 12.dp, shape = shape, clip = false)
            .then(glassBackground(blurLayer = blurLayer, origin = origin, corner = 30.dp))
            .width(60.dp)
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        navEntries.forEachIndexed { index, entry ->
            RailItem(
                entry = entry,
                selected = selected == index,
                onClick = { onSelect(index) },
            )
        }
    }
}

@Composable
private fun RailItem(
    entry: NavEntry,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val background by animateColorAsState(
        targetValue = if (selected) scheme.secondaryContainer else Color.Transparent,
        animationSpec = tween(durationMillis = 200),
        label = "railItemBackground",
    )
    val foreground by animateColorAsState(
        targetValue = if (selected) scheme.onSecondaryContainer else scheme.onSurfaceVariant,
        animationSpec = tween(durationMillis = 200),
        label = "railItemForeground",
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
            .clickable(onClick = onClick),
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
                            style = EchoType.small,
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
fun EchoQuickActions(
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
            QuickActionButton(icon = Icons.Default.Add, label = "新建试答", onClick = onNewReply)
            QuickActionButton(icon = Icons.Default.Share, label = "导出配置", onClick = onExport)
        }
    } else {
        Row(
            modifier = modifier,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            QuickActionButton(icon = Icons.Default.Add, label = "新建试答", onClick = onNewReply)
            QuickActionButton(icon = Icons.Default.Share, label = "导出配置", onClick = onExport)
        }
    }
}

@Composable
private fun QuickActionButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(scheme.surface)
            .border(width = 1.dp, color = scheme.outlineVariant, shape = CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = scheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
        )
    }
}
