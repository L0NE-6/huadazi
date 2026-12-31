package dev.echoreply.app.ui.v7b

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import android.view.Window
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import dev.echoreply.app.EchoRepo
import dev.echoreply.app.ui.ModelScreen
import dev.echoreply.app.ui.PlaygroundScreen
import dev.echoreply.app.ui.SettingsScreen

/**
 * v7b「移动网页风」根壳。必须在 [V7BTheme] 内使用：
 *
 * ```
 * V7BTheme { V7BRoot(repo) }
 * ```
 *
 * 结构（从下往上）：
 * 1. 内容层：录进 [mainLayer]（正常显示）与 [blurLayer]（带 18dp BlurEffect，供底栏毛玻璃采样），
 *    整屏 edge-to-edge；总览页 [V7BHome] 自己管滚动（`LazyColumn` + `rememberCollapseState`），
 *    其余 3 个 tab 复用 [PlaygroundScreen] / [ModelScreen] / [SettingsScreen]。
 * 2. 顶边 4dp 取色细条（细节 3）：与内容顶边同色（总览页 hero 色），让状态栏无缝承接页面主色；
 *    页面一开始滚动就淡出并**从组合树移除**（对应站点「不用时必须 visibility: hidden，不能只把
 *    透明度调为 0」——这里干脆不留透明层）。同时用 `window.statusBarColor` 兜底（API < 35 生效，
 *    API 35 已废弃，用 runCatching 包住），并设置状态栏 / 导航栏图标深浅。
 * 3. 底部 [V7BBottomBar]：完整形态 ↔ 收起胶囊（水平居中、底部位置不变），由总览页的
 *    [CollapseState] 驱动；轻点胶囊调 `expand()`；内容底部的滚动安全区由各页自己留出
 *    （总览页 `contentPadding.bottom = V7BBarRoom + 导航栏安全区`，复用屏由 [V7BTabHost] 留白）。
 *
 * 细节 3 的另外两条在 v7b 里的落点：
 * - 底栏毛玻璃画在内层（[v7bPlateBackground]），外框本身不带底色（站点 4b）；
 * - 没有任何固定全屏遮罩：PWA 详情就地展开在列表里（文档流内），不压暗、不固定；
 *   全屏层不保留 `alpha = 0` 的占位（顶边细条、底栏的展开 / 收起内容都用 AnimatedVisibility
 *   在退出动画结束后从组合树移除）。
 */
@Composable
fun V7BRoot(repo: EchoRepo) {
    val config by repo.config.collectAsState()
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var homeScrolled by remember { mutableStateOf(false) }
    var homeCollapse by remember { mutableStateOf<CollapseState?>(null) }
    var homeTopTick by remember { mutableIntStateOf(0) }
    var mousePresent by remember { mutableStateOf(false) }

    val scheme = MaterialTheme.colorScheme
    val dark = LocalV7BDarkTheme.current
    val heroColor = if (dark) V7BPalette.DarkHero else V7BPalette.LightHero

    // 顶边细条只在总览页顶部显示：与 hero 同色；一旦滚动就撤除
    val stripVisible = tab == 0 && !homeScrolled
    val statusTint = if (stripVisible) heroColor else scheme.background

    // ── 细节 3：状态栏取色（LocalView → Activity.window）────────────────────
    val view = LocalView.current
    val window = remember(view) { view.context.findActivity()?.window }
    SideEffect {
        val w = window ?: return@SideEffect
        runCatching { WindowCompat.setDecorFitsSystemWindows(w, false) }
        applyWindowColors(w, statusTint.toArgb(), Color.Transparent.toArgb())
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            // 导航栏不要系统加的半透明对比底，让页面内容透到底
            runCatching { w.isNavigationBarContrastEnforced = false }
        }
        runCatching {
            val controller = WindowCompat.getInsetsController(w, view)
            controller.isAppearanceLightStatusBars = !dark
            controller.isAppearanceLightNavigationBars = !dark
        }
    }

    // 内容层录制：底栏毛玻璃按需采样（API < 31 没有 BlurEffect，自动降级为半透明底）
    val mainLayer = rememberGraphicsLayer()
    val blurLayer = rememberGraphicsLayer()
    val canBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val density = LocalDensity.current
    val blurEffect = remember(canBlur, density) {
        if (canBlur) {
            val radius = with(density) { 18.dp.toPx() }
            BlurEffect(radiusX = radius, radiusY = radius, edgeTreatment = TileMode.Clamp)
        } else {
            null
        }
    }
    if (blurEffect != null && blurLayer.renderEffect != blurEffect) {
        blurLayer.renderEffect = blurEffect
    }

    val collapsed = tab == 0 && homeCollapse?.collapsed == true

    // 切到别的 tab 时把总览页的收放状态清空：回来时从完整形态重新开始
    val selectTab: (Int) -> Unit = { next ->
        if (next != 0) homeCollapse = null
        tab = next
    }

    V7BNoRipple {
        CompositionLocalProvider(LocalV7BMousePresent provides mousePresent) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(scheme.background)
                    // 悬停样式只在有可悬停指针（鼠标 / 触控板）时生效，等价于 @media (hover: hover)
                    .pointerInput(Unit) {
                        awaitPointerEventScope {
                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                when (event.type) {
                                    PointerEventType.Enter -> mousePresent = true
                                    PointerEventType.Exit -> mousePresent = false
                                    else -> Unit
                                }
                            }
                        }
                    },
            ) {
                // 1) 内容层：背景色画在录制层内部，模糊采样时才是整屏不透明像素
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(scheme.background)
                        .drawWithContent {
                            mainLayer.record { this@drawWithContent.drawContent() }
                            if (canBlur) {
                                blurLayer.record { this@drawWithContent.drawContent() }
                            }
                            drawLayer(mainLayer)
                        },
                ) {
                    when (tab) {
                        0 -> V7BHome(
                            config = config,
                            repo = repo,
                            onNavigate = selectTab,
                            modifier = Modifier.fillMaxSize(),
                            onScrolled = { homeScrolled = it },
                            onCollapseState = { homeCollapse = it },
                            topTick = homeTopTick,
                        )

                        1 -> V7BTabHost { PlaygroundScreen(config, repo) }
                        2 -> V7BTabHost { ModelScreen(config, repo) }
                        else -> V7BTabHost { SettingsScreen(config, repo) }
                    }
                }

                // 2) 顶边 4dp 取色细条：滚动即撤除（退出动画结束后从组合树移除）
                AnimatedVisibility(
                    visible = stripVisible,
                    enter = fadeIn(animationSpec = tween(durationMillis = 120)),
                    exit = fadeOut(animationSpec = tween(durationMillis = 120)),
                    modifier = Modifier.align(Alignment.TopCenter),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .background(heroColor),
                    )
                }

                // 3) 底部浮动底栏：完整 ↔ 收起胶囊
                V7BBottomBar(
                    selected = tab,
                    onSelect = selectTab,
                    collapsed = collapsed,
                    onExpand = { homeCollapse?.expand() },
                    modifier = Modifier.align(Alignment.BottomCenter),
                    blurLayer = if (canBlur) blurLayer else null,
                    onSelectCurrent = if (tab == 0) ({ homeTopTick += 1 }) else null,
                )
            }
        }
    }
}

/** 复用屏宿主：吃状态栏 / 导航栏安全区，并给浮动底栏留出底部空间。 */
@Composable
private fun V7BTabHost(content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(bottom = V7BBarRoom),
    ) {
        content()
    }
}

/**
 * 状态栏 / 导航栏取色。
 * API 35 起 `statusBarColor` 已废弃（edge-to-edge 强制），调用失败时由顶边 4dp 细条与
 * 页面自身背景兜底，所以整段用 runCatching 包住。
 */
@Suppress("DEPRECATION")
private fun applyWindowColors(window: Window, statusColor: Int, navigationColor: Int) {
    runCatching { window.statusBarColor = statusColor }
    runCatching { window.navigationBarColor = navigationColor }
}

/** 从 Compose 的 Context 里往上找 Activity，拿它的 Window。 */
private fun Context.findActivity(): Activity? {
    var ctx: Context? = this
    while (ctx != null) {
        if (ctx is Activity) return ctx
        ctx = (ctx as? ContextWrapper)?.baseContext
    }
    return null
}
