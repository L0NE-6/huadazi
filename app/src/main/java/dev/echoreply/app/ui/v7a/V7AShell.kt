package dev.echoreply.app.ui.v7a

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import dev.echoreply.app.EchoRepo
import dev.echoreply.app.ui.ModelScreen
import dev.echoreply.app.ui.PlaygroundScreen
import dev.echoreply.app.ui.SettingsScreen
import dev.echoreply.core.config.EchoConfig

/** 底部标签栏条目（顺序即 tab 下标）。只用 core 图标。 */
private val V7ATabs: List<V7ATabItem> = listOf(
    V7ATabItem("总览", Icons.Default.Home),
    V7ATabItem("试答", Icons.Default.Edit),
    V7ATabItem("模型", Icons.Default.Star),
    V7ATabItem("设置", Icons.Default.Settings),
)

/**
 * v7a「iOS 风格 + 界面连续性」根壳。
 *
 * 结构：
 * - [V7AContinuityHost] 包一层 `SharedTransitionLayout`：列表页与详情页的共享元素（标题、卡片、图标、
 *   顶栏标题、搜索框）都在同一个 scope 里对上 key；
 * - `AnimatedContent(targetState = detailId)` 负责「列表 ↔ 详情」两态切换：进入详情从右侧轻推 + 淡入，
 *   返回时列表从左侧回位，共享元素由 `SharedTransitionLayout` 沿原路收回；
 * - 底部固定 [V7ATabBar]：4 个 tab（总览 [V7AHome] / 试答 [PlaygroundScreen] / 模型 [ModelScreen] /
 *   设置 [SettingsScreen]），选中胶囊先伸展再落位；点任意 tab 时若在详情页则先返回列表；
 * - 内容区 `statusBarsPadding()`，标签栏内部 `navigationBarsPadding()`。
 *
 * 用法（主代理在 MainActivity 按 `BuildConfig.UI_VARIANT == "7a"` 调用）：
 * ```
 * V7ATheme { V7ARoot(repo) }
 * ```
 */
@Composable
fun V7ARoot(repo: EchoRepo) {
    val config by repo.config.collectAsState()
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var detailId by rememberSaveable { mutableStateOf<String?>(null) }
    val colors = LocalV7AColors.current

    V7AContinuityHost(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                AnimatedContent(
                    targetState = detailId,
                    transitionSpec = {
                        val enteringDetail = targetState != null && initialState == null
                        if (enteringDetail) {
                            // 列表轻微左移淡出，详情从右侧推入
                            (fadeIn(tween(durationMillis = 260, easing = V7AMotion.EaseQuick)) +
                                slideInHorizontally(tween(durationMillis = 420, easing = V7AMotion.EaseOut)) { it / 10 }) togetherWith
                                (fadeOut(tween(durationMillis = 220, easing = V7AMotion.EaseQuick)) +
                                    slideOutHorizontally(tween(durationMillis = 420, easing = V7AMotion.EaseOut)) { -it / 16 })
                        } else {
                            // 返回：列表从左侧回位，详情向右退出（共享元素沿原路收回）
                            (fadeIn(tween(durationMillis = 260, easing = V7AMotion.EaseQuick)) +
                                slideInHorizontally(tween(durationMillis = 420, easing = V7AMotion.EaseOut)) { -it / 16 }) togetherWith
                                (fadeOut(tween(durationMillis = 220, easing = V7AMotion.EaseQuick)) +
                                    slideOutHorizontally(tween(durationMillis = 420, easing = V7AMotion.EaseOut)) { it / 10 })
                        }
                    },
                    label = "v7a-detail",
                ) { target ->
                    if (target == null) {
                        V7ATabContent(
                            tab = tab,
                            config = config,
                            repo = repo,
                            onNavigate = { tab = it },
                            onOpenScenario = { detailId = it },
                            animatedVisibilityScope = this,
                        )
                    } else {
                        val scenario = V7AScenarios.firstOrNull { it.id == target }
                        if (scenario != null) {
                            V7ADetailScreen(
                                scenario = scenario,
                                config = config,
                                onBack = { detailId = null },
                                animatedVisibilityScope = this,
                            )
                        } else {
                            LaunchedEffect(target) { detailId = null }
                        }
                    }
                }
            }

            V7ATabBar(
                items = V7ATabs,
                selected = tab,
                onSelect = { index ->
                    tab = index
                    if (detailId != null) detailId = null
                },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/** tab 内容分发：0 总览 / 1 试答 / 2 模型 / 3 设置。 */
@Composable
private fun V7ATabContent(
    tab: Int,
    config: EchoConfig,
    repo: EchoRepo,
    onNavigate: (Int) -> Unit,
    onOpenScenario: (String) -> Unit,
    animatedVisibilityScope: AnimatedVisibilityScope,
) {
    when (tab) {
        0 -> V7AHome(
            config = config,
            repo = repo,
            onNavigate = onNavigate,
            onOpenScenario = onOpenScenario,
            animatedVisibilityScope = animatedVisibilityScope,
        )
        1 -> PlaygroundScreen(config, repo)
        2 -> ModelScreen(config, repo)
        else -> SettingsScreen(config, repo)
    }
}
