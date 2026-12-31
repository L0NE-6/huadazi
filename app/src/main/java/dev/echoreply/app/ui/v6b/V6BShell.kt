package dev.echoreply.app.ui.v6b

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.echoreply.app.EchoRepo
import dev.echoreply.app.ui.ModelScreen
import dev.echoreply.app.ui.PlaygroundScreen
import dev.echoreply.app.ui.SettingsScreen

/** 导航目的地：图标 + 名称（顺序即 tab 下标）。只用 core 图标。 */
private data class V6BDestination(val label: String, val icon: ImageVector)

private val V6BDestinations: List<V6BDestination> = listOf(
    V6BDestination("总览", Icons.Default.Home),
    V6BDestination("试答", Icons.Default.Edit),
    V6BDestination("模型", Icons.Default.Star),
    V6BDestination("设置", Icons.Default.Settings),
)

/**
 * v6b 液态玻璃与景深 · 根壳。
 *
 * 结构：
 * - 背景：[V6BBackdrop] 铺满整屏（深蓝黑 / 浅灰蓝底 + 色团 + 波形光 + 点阵），给玻璃提供折射内容；
 * - 内容：`statusBarsPadding` + `navigationBarsPadding`，底部 / 右侧给浮动导航让位；
 * - 导航：窄屏（< 600dp）底部浮动玻璃胶囊，选中项展开文字、未选只图标；
 *   宽屏（>= 600dp）改右侧玻璃竖轨（036：折叠成图标栏的悬浮玻璃版）。
 *
 * 必须在 `V6BTheme { ... }` 内使用：`V6BRoot(repo)`。
 */
@Composable
fun V6BRoot(repo: EchoRepo) {
    val config by repo.config.collectAsState()
    var tab by rememberSaveable { mutableIntStateOf(0) }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val wide = maxWidth >= 600.dp

        // 1) 背景场景（放在最底层）
        V6BBackdrop(modifier = Modifier.matchParentSize())

        // 2) 内容区：安全区 + 给浮动导航让位
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(
                    bottom = if (wide) 12.dp else 88.dp,
                    end = if (wide) 92.dp else 0.dp,
                ),
        ) {
            // 宽屏时内容限宽 760dp 居中，避免玻璃卡被拉得过宽（036：减少视觉跳动）
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .widthIn(max = 760.dp)
                    .fillMaxWidth()
                    .align(Alignment.TopCenter),
            ) {
                when (tab) {
                    0 -> V6BHome(config, repo) { tab = it }
                    1 -> PlaygroundScreen(config, repo)
                    2 -> ModelScreen(config, repo)
                    else -> SettingsScreen(config, repo)
                }
            }
        }

        // 3) 导航：外层 Box 负责安全区与让位，玻璃本体只拿自己的尺寸（阴影才贴合胶囊）
        if (!wide) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 12.dp),
            ) {
                V6BBottomBar(
                    selected = tab,
                    onSelect = { tab = it },
                )
            }
        } else {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(end = 12.dp),
            ) {
                V6BRail(
                    selected = tab,
                    onSelect = { tab = it },
                )
            }
        }
    }
}

/** 底部浮动玻璃胶囊导航：选中项展开为「图标 + 名称」，未选只留图标。 */
@Composable
private fun V6BBottomBar(
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalV6BColors.current
    val pill = RoundedCornerShape(999.dp)
    V6BGlassSurface(
        modifier = modifier,
        shape = pill,
        params = V6BGlassDefaults.nav,
        glow = colors.accentViolet,
        elevation = 16.dp,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            V6BDestinations.forEachIndexed { index, dest ->
                V6BBottomBarItem(
                    dest = dest,
                    selected = selected == index,
                    onClick = { onSelect(index) },
                )
            }
        }
    }
}

@Composable
private fun V6BBottomBarItem(
    dest: V6BDestination,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = LocalV6BColors.current
    val pill = RoundedCornerShape(999.dp)
    val itemBg by animateColorAsState(
        targetValue = if (selected) colors.accent.copy(alpha = 0.18f) else Color.Transparent,
        animationSpec = tween(durationMillis = 220),
        label = "v6bNavItemBg",
    )
    val tint by animateColorAsState(
        targetValue = if (selected) colors.accent else colors.textSecondary,
        animationSpec = tween(durationMillis = 220),
        label = "v6bNavTint",
    )
    val horizontalPadding by animateDpAsState(
        targetValue = if (selected) 16.dp else 13.dp,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 380f),
        label = "v6bNavPad",
    )
    Row(
        modifier = Modifier
            .height(48.dp)
            .widthIn(min = 48.dp)
            .clip(pill)
            .background(itemBg)
            .clickable(role = Role.Tab, onClick = onClick)
            .padding(horizontal = horizontalPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = dest.icon,
            contentDescription = dest.label,
            tint = tint,
            modifier = Modifier.size(22.dp),
        )
        AnimatedVisibility(
            visible = selected,
            enter = fadeIn(tween(200)) + expandHorizontally(tween(220), expandFrom = Alignment.Start),
            exit = fadeOut(tween(120)) + shrinkHorizontally(tween(160), shrinkTowards = Alignment.Start),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Spacer(Modifier.width(7.dp))
                Text(
                    text = dest.label,
                    style = V6BType.label.copy(fontWeight = FontWeight.SemiBold),
                    color = tint,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
    }
}

/** 宽屏（>= 600dp）右侧玻璃竖轨：选中项纵向展开文字，未选只图标。 */
@Composable
private fun V6BRail(
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalV6BColors.current
    val pill = RoundedCornerShape(999.dp)
    V6BGlassSurface(
        modifier = modifier,
        shape = pill,
        params = V6BGlassDefaults.nav,
        glow = colors.accentViolet,
        elevation = 16.dp,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            V6BDestinations.forEachIndexed { index, dest ->
                V6BRailItem(
                    dest = dest,
                    selected = selected == index,
                    onClick = { onSelect(index) },
                )
            }
        }
    }
}

@Composable
private fun V6BRailItem(
    dest: V6BDestination,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = LocalV6BColors.current
    val pill = RoundedCornerShape(999.dp)
    val itemBg by animateColorAsState(
        targetValue = if (selected) colors.accent.copy(alpha = 0.18f) else Color.Transparent,
        animationSpec = tween(durationMillis = 220),
        label = "v6bRailItemBg",
    )
    val tint by animateColorAsState(
        targetValue = if (selected) colors.accent else colors.textSecondary,
        animationSpec = tween(durationMillis = 220),
        label = "v6bRailTint",
    )
    Column(
        modifier = Modifier
            .width(56.dp)
            .heightIn(min = 48.dp)
            .clip(pill)
            .background(itemBg)
            .clickable(role = Role.Tab, onClick = onClick)
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = dest.icon,
            contentDescription = dest.label,
            tint = tint,
            modifier = Modifier.size(22.dp),
        )
        AnimatedVisibility(
            visible = selected,
            enter = fadeIn(tween(200)) + expandVertically(tween(220), expandFrom = Alignment.Top),
            exit = fadeOut(tween(120)) + shrinkVertically(tween(160), shrinkTowards = Alignment.Top),
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = dest.label,
                    style = V6BType.caption.copy(fontWeight = FontWeight.Medium),
                    color = tint,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
    }
}
