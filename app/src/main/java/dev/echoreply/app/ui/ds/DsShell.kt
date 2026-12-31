package dev.echoreply.app.ui.ds

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import dev.echoreply.app.EchoRepo
import dev.echoreply.app.ui.ModelScreen
import dev.echoreply.app.ui.PlaygroundScreen
import dev.echoreply.app.ui.SettingsScreen

/** 导航目的地：图标 + 名称（顺序即 tab 下标）。 */
private data class DsDestination(val label: String, val icon: ImageVector)

private val DsDestinations: List<DsDestination> = listOf(
    DsDestination("总览", Icons.Default.Home),
    DsDestination("试答", Icons.Default.Edit),
    DsDestination("记录", Icons.AutoMirrored.Filled.List),
    DsDestination("模型", Icons.Default.Star),
    DsDestination("设置", Icons.Default.Settings),
)

/**
 * v5 设计系统版 · 根壳（Apple HIG 自适应 + 安全区域）：
 *
 * - compact（< 600dp）：底部 [NavigationBar]，内容区走 [Scaffold] 的安全区 padding；
 * - medium（600–839dp）：左侧 [NavigationRail]，内容占满剩余宽度；
 * - expanded（≥ 840dp）：左侧 [NavigationRail] + 内容最大宽度 960dp 居中（阅读宽度）。
 *
 * 同一份 `when (tab)` 内容在三档间复用；试答 / 模型 / 设置直接调用 v4 的现有屏幕，
 * 在 [DsTheme] 下自动吃 token 配色。必须在 `DsTheme { ... }` 内使用。
 */
@Composable
fun DsRoot(repo: EchoRepo) {
    val config by repo.config.collectAsState()
    var tab by remember { mutableIntStateOf(0) }
    val c = LocalDsColors.current

    BoxWithConstraints(modifier = Modifier.fillMaxSize().background(c.background)) {
        val wide = maxWidth >= 600.dp
        val expanded = maxWidth >= 840.dp

        val content: @Composable () -> Unit = {
            when (tab) {
                0 -> DsHome(config, repo) { tab = it }
                1 -> PlaygroundScreen(config, repo)
                2 -> DsHistory(config, repo)
                3 -> ModelScreen(config, repo)
                else -> SettingsScreen(config, repo)
            }
        }

        if (!wide) {
            Scaffold(
                containerColor = c.background,
                contentWindowInsets = WindowInsets.safeDrawing,
                bottomBar = {
                    NavigationBar(
                        containerColor = c.surface,
                        tonalElevation = 0.dp,
                    ) {
                        DsDestinations.forEachIndexed { index, dest ->
                            NavigationBarItem(
                                selected = tab == index,
                                onClick = { tab = index },
                                icon = { Icon(dest.icon, dest.label) },
                                label = { Text(dest.label) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = c.accent,
                                    selectedTextColor = c.accent,
                                    indicatorColor = c.accentSubtle,
                                    unselectedIconColor = c.textSecondary,
                                    unselectedTextColor = c.textSecondary,
                                ),
                            )
                        }
                    }
                },
            ) { padding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                ) {
                    content()
                }
            }
        } else {
            Row(modifier = Modifier.fillMaxSize()) {
                NavigationRail(
                    containerColor = c.surface,
                    header = { Spacer(Modifier.height(8.dp)) },
                ) {
                    DsDestinations.forEachIndexed { index, dest ->
                        NavigationRailItem(
                            selected = tab == index,
                            onClick = { tab = index },
                            icon = { Icon(dest.icon, dest.label) },
                            label = { Text(dest.label) },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = c.accent,
                                selectedTextColor = c.accent,
                                indicatorColor = c.accentSubtle,
                                unselectedIconColor = c.textSecondary,
                                unselectedTextColor = c.textSecondary,
                            ),
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .windowInsetsPadding(WindowInsets.safeDrawing),
                ) {
                    Box(
                        modifier = if (expanded) {
                            // widthIn 放在 fillMaxWidth 之前：先限宽 960dp，再填满限宽后的空间，
                            // 最后在父 Box 中水平居中（expanded 档的阅读宽度）。
                            Modifier
                                .widthIn(max = 960.dp)
                                .fillMaxWidth()
                                .align(Alignment.TopCenter)
                        } else {
                            Modifier.fillMaxWidth()
                        },
                    ) {
                        content()
                    }
                }
            }
        }
    }
}
