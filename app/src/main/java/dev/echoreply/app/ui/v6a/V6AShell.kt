package dev.echoreply.app.ui.v6a

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp as lerpDp
import androidx.compose.ui.unit.sp
import dev.echoreply.app.EchoRepo
import dev.echoreply.app.ui.ModelScreen
import dev.echoreply.app.ui.PlaygroundScreen
import dev.echoreply.app.ui.SettingsScreen
import dev.echoreply.core.config.EchoConfig

/** 导航目的地：图标 + 名称（顺序即 tab 下标）。 */
private data class V6ADestination(val label: String, val icon: ImageVector)

private val V6ADestinations: List<V6ADestination> = listOf(
    V6ADestination("总览", Icons.Default.Home),
    V6ADestination("试答", Icons.Default.Edit),
    V6ADestination("模型", Icons.Default.Star),
    V6ADestination("设置", Icons.Default.Settings),
)

/**
 * v6a 拟物质感版 · 根壳：
 *
 * - 窄屏（< 600dp）：底部拟物胶囊导航条（凹槽托盘 + 选中项墨键凸起），内容区 `statusBarsPadding`；
 * - 宽屏（≥ 600dp）：左侧拟物竖轨，内容区 `statusBarsPadding` + `navigationBarsPadding`；
 * - 4 个 tab：总览（[V6AHome]）/ 试答（复用 [PlaygroundScreen]）/ 模型（复用 [ModelScreen]）/
 *   设置（复用 [SettingsScreen]）。复用屏只读 `MaterialTheme.colorScheme.*`，在 [V6ATheme] 下自动适配。
 */
@Composable
fun V6ARoot(repo: EchoRepo) {
    val config by repo.config.collectAsState()
    var tab by remember { mutableIntStateOf(0) }
    val t = LocalV6ATokens.current

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(t.background),
    ) {
        val wide = maxWidth >= 600.dp
        if (wide) {
            Row(modifier = Modifier.fillMaxSize()) {
                V6ARail(
                    selected = tab,
                    onSelect = { tab = it },
                    modifier = Modifier
                        .align(Alignment.CenterVertically)
                        .padding(start = 16.dp, end = 4.dp)
                        .statusBarsPadding()
                        .navigationBarsPadding(),
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .statusBarsPadding()
                        .navigationBarsPadding(),
                ) {
                    V6AContent(tab, config, repo) { tab = it }
                }
            }
        } else {
            Column(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .statusBarsPadding(),
                ) {
                    V6AContent(tab, config, repo) { tab = it }
                }
                V6ABottomBar(
                    selected = tab,
                    onSelect = { tab = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                )
            }
        }
    }
}

/** tab 内容分发：0 总览 / 1 试答 / 2 模型 / 3 设置。 */
@Composable
private fun V6AContent(tab: Int, config: EchoConfig, repo: EchoRepo, onNavigate: (Int) -> Unit) {
    when (tab) {
        0 -> V6AHome(config, repo, onNavigate)
        1 -> PlaygroundScreen(config, repo)
        2 -> ModelScreen(config, repo)
        else -> SettingsScreen(config, repo)
    }
}

/** 底部拟物胶囊导航条：外壳是凸起的卡片材质托盘，选中项是下沉的墨键胶囊。 */
@Composable
private fun V6ABottomBar(
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val t = LocalV6ATokens.current
    val shape = RoundedCornerShape(30.dp)
    Box(
        modifier = modifier
            .shadow(
                elevation = 8.dp,
                shape = shape,
                clip = false,
                ambientColor = t.cardAmbientShadow,
                spotColor = t.cardAmbientShadow,
            )
            .shadow(
                elevation = 2.dp,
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
                        0.4f to Color.Transparent,
                    ),
                    size = size,
                )
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(t.cardRim, t.cardRimLow)),
                    topLeft = Offset(inset, inset),
                    size = Size(size.width - inset * 2f, size.height - inset * 2f),
                    cornerRadius = CornerRadius(30.dp.toPx() - inset, 30.dp.toPx() - inset),
                    style = Stroke(width = 1.dp.toPx()),
                )
            }
            .padding(6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            V6ADestinations.forEachIndexed { index, dest ->
                V6ANavItem(
                    dest = dest,
                    selected = selected == index,
                    onClick = { onSelect(index) },
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp),
                )
            }
        }
    }
}

/** 宽屏左侧拟物竖轨：与底部条同一套材质，项目纵向排列、图标 + 标签。 */
@Composable
private fun V6ARail(
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val t = LocalV6ATokens.current
    val shape = RoundedCornerShape(32.dp)
    Box(
        modifier = modifier
            .width(84.dp)
            .shadow(
                elevation = 8.dp,
                shape = shape,
                clip = false,
                ambientColor = t.cardAmbientShadow,
                spotColor = t.cardAmbientShadow,
            )
            .shadow(
                elevation = 2.dp,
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
                        0.4f to Color.Transparent,
                    ),
                    size = size,
                )
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(t.cardRim, t.cardRimLow)),
                    topLeft = Offset(inset, inset),
                    size = Size(size.width - inset * 2f, size.height - inset * 2f),
                    cornerRadius = CornerRadius(32.dp.toPx() - inset, 32.dp.toPx() - inset),
                    style = Stroke(width = 1.dp.toPx()),
                )
            }
            .padding(6.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            V6ADestinations.forEachIndexed { index, dest ->
                V6ANavItem(
                    dest = dest,
                    selected = selected == index,
                    onClick = { onSelect(index) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp),
                )
            }
        }
    }
}

/**
 * 单个导航项：选中 = 墨键胶囊（渐变 + 顶高光 + rim + 外投影）；
 * 未选中 = 透明，按下时浮出凹槽底色；按下整体下沉 1dp。
 */
@Composable
private fun V6ANavItem(
    dest: V6ADestination,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val t = LocalV6ATokens.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val press by animateFloatAsState(
        targetValue = if (pressed) 1f else 0f,
        animationSpec = tween(durationMillis = 120, easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)),
        label = "v6a-nav-press",
    )
    val shape = RoundedCornerShape(22.dp)
    val density = LocalDensity.current
    val pressPx = with(density) { 1.dp.toPx() }

    val topColor = if (selected) {
        lerp(t.inkTop, t.inkDownTop, press)
    } else {
        lerp(Color.Transparent, t.well, press)
    }
    val bottomColor = if (selected) {
        lerp(t.inkBottom, t.inkDownBottom, press)
    } else {
        lerp(Color.Transparent, t.well, press)
    }
    val contentColor = if (selected) t.inkText else t.textSecondary
    val shadowModifier = if (selected) {
        Modifier.shadow(
            elevation = lerpDp(3.dp, 1.dp, press),
            shape = shape,
            clip = false,
            ambientColor = t.inkAmbientShadow,
            spotColor = t.inkAmbientShadow,
        )
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .graphicsLayer { translationY = press * pressPx }
            .then(shadowModifier)
            .clip(shape)
            .background(Brush.verticalGradient(listOf(topColor, bottomColor)))
            .drawBehind {
                if (selected) {
                    val inset = 0.5.dp.toPx()
                    drawRect(
                        brush = Brush.verticalGradient(
                            0f to t.inkHighlight.copy(alpha = t.inkHighlight.alpha * (1f - press)),
                            0.5f to Color.Transparent,
                        ),
                        size = size,
                    )
                    drawRoundRect(
                        brush = Brush.verticalGradient(listOf(t.inkRim, t.inkRimLow)),
                        topLeft = Offset(inset, inset),
                        size = Size(size.width - inset * 2f, size.height - inset * 2f),
                        cornerRadius = CornerRadius(22.dp.toPx() - inset, 22.dp.toPx() - inset),
                        style = Stroke(width = 1.dp.toPx()),
                    )
                }
            }
            .selectable(
                selected = selected,
                interactionSource = interaction,
                indication = null,
                role = Role.Tab,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = dest.icon,
                contentDescription = dest.label,
                tint = contentColor,
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = dest.label,
                color = contentColor,
                fontSize = 11.sp,
                lineHeight = 14.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                maxLines = 1,
            )
        }
    }
}
