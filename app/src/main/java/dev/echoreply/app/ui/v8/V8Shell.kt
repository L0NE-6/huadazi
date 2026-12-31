package dev.echoreply.app.ui.v8

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import android.view.Window
import android.widget.Toast
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import dev.echoreply.app.EchoRepo
import dev.echoreply.app.ui.ModelScreen
import dev.echoreply.app.ui.SettingsScreen
import dev.echoreply.app.ui.v7b.V7BNoIndication

/**
 * v8 主壳（方案 A 简洁版 + 方向 A 拟物 + 方向 B 液态玻璃 + 方向 C 动效流式 + v7b 移动端网页）。
 *
 * 必须在 [V8Theme] 内使用（读取 [LocalV8Colors]）：
 * ```
 * V8Theme { V8Root(repo) }
 * ```
 *
 * 结构（从下往上）：
 * 1. [V8Backdrop] 铺满整屏，并画在录制层**内部**：内容层（背景 + 页面）整屏录进 [mainLayer]
 *    （正常显示）与 [blurLayer]（API 31+ 带 28dp BlurEffect，供底栏 / 竖轨做毛玻璃采样）。
 *    录制从根原点 (0,0) 开始、整屏尺寸，导航侧按自身 positionInRoot 反向平移即可对齐；
 *    背景也在录制层内，模糊采样时才是整屏不透明像素（液态玻璃更实）。
 * 2. 内容层留白：窄屏底部 84dp（避开浮动底栏），宽屏右侧 76dp（避开竖轨）；顶部吃状态栏安全区。
 * 3. 顶边 4dp 取色细条 + `window.statusBarColor`（API 35+ 已废弃，用 runCatching 兜底）：
 *    状态栏与页面底色无缝衔接，并按底色亮度切状态栏图标深浅。
 * 4. 导航浮在内容之上：
 *    - 窄屏（< 600dp）：底部 [V8BottomBar]（随 [rememberV8CollapseState] 收放）+ 右上横排 [V8QuickActions]；
 *    - 宽屏（≥ 600dp）：右侧 [V8Rail] + 竖轨左侧竖排 [V8QuickActions]。
 * 5. 无点击高亮：用 v7b 的 [V7BNoIndication] 把 [LocalIndication] 置空，整棵子树不留水波纹。
 *
 * 4 个 tab：0 总览 [V8Home] / 1 试答 [V8Playground] / 2 模型 [ModelScreen] / 3 设置 [SettingsScreen]。
 */
@Composable
fun V8Root(repo: EchoRepo) {
    val config by repo.config.collectAsState()
    var tab by remember { mutableIntStateOf(0) }
    val ctx = LocalContext.current
    val colors = LocalV8Colors.current

    // ── 内容层录制：mainLayer 正常显示，blurLayer 供导航毛玻璃采样 ──────────────
    val mainLayer = rememberGraphicsLayer()
    val blurLayer = rememberGraphicsLayer()
    val canBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val density = LocalDensity.current
    val blurEffect = remember(canBlur, density) {
        if (canBlur) {
            val radius = with(density) { 28.dp.toPx() }
            BlurEffect(radiusX = radius, radiusY = radius, edgeTreatment = TileMode.Clamp)
        } else {
            null
        }
    }
    if (blurEffect != null && blurLayer.renderEffect != blurEffect) {
        blurLayer.renderEffect = blurEffect
    }

    // ── 状态栏取色：LocalView → Activity.window ──────────────────────────────
    val view = LocalView.current
    val window = remember(view) { view.context.v8FindActivity()?.window }
    SideEffect {
        val w = window ?: return@SideEffect
        runCatching { WindowCompat.setDecorFitsSystemWindows(w, false) }
        v8ApplyStatusBarColor(w, colors.background.toArgb())
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            runCatching { w.isNavigationBarContrastEnforced = false }
        }
        runCatching {
            WindowCompat.getInsetsController(w, view).isAppearanceLightStatusBars =
                colors.background.luminance() > 0.5f
        }
    }

    // ── 滚动折叠：总览与试答各持有一个 LazyListState，底栏跟着当前 tab 的列表收放 ──
    val homeList = rememberLazyListState()
    val playList = rememberLazyListState()
    val homeCollapse = rememberV8CollapseState(homeList)
    val playCollapse = rememberV8CollapseState(playList)
    val collapse = when (tab) {
        0 -> homeCollapse
        1 -> playCollapse
        else -> V8CollapseState(collapsed = false, expand = {})
    }

    CompositionLocalProvider(LocalIndication provides V7BNoIndication) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val wide = maxWidth >= 600.dp
            val blur = if (canBlur) blurLayer else null

            // 内容层：整屏录制（根坐标原点、整屏尺寸），模糊采样与导航侧 -positionInRoot 对齐
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithContent {
                        mainLayer.record { this@drawWithContent.drawContent() }
                        if (canBlur) {
                            blurLayer.record { this@drawWithContent.drawContent() }
                        }
                        drawLayer(mainLayer)
                    },
            ) {
                // 底景画在录制层内部：毛玻璃采样到的才是整屏不透明像素
                V8Backdrop(Modifier.matchParentSize())
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(
                            bottom = if (wide) 0.dp else 84.dp,
                            end = if (wide) 76.dp else 0.dp,
                        )
                        .statusBarsPadding(),
                ) {
                    when (tab) {
                        0 -> V8Home(
                            config = config,
                            repo = repo,
                            onNavigate = { tab = it },
                            listState = homeList,
                        )

                        1 -> V8Playground(
                            config = config,
                            repo = repo,
                            listState = playList,
                        )

                        2 -> ModelScreen(config, repo)
                        else -> SettingsScreen(config, repo)
                    }
                }
            }

            // 顶边 4dp 取色细条：与状态栏 / 页面底色同色，API 35+ statusBarColor 失效时兜底
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .height(4.dp)
                    .background(colors.background),
            )

            if (!wide) {
                V8BottomBar(
                    selected = tab,
                    onSelect = { tab = it },
                    collapsed = collapse.collapsed,
                    onExpand = { collapse.expand() },
                    blurLayer = blur,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(bottom = 10.dp),
                )
                V8QuickActions(
                    onNewReply = { tab = 1 },
                    onExport = { v8ExportToClipboard(ctx, repo) },
                    vertical = false,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .statusBarsPadding()
                        .padding(top = 6.dp, end = 12.dp),
                )
            } else {
                V8Rail(
                    selected = tab,
                    onSelect = { tab = it },
                    blurLayer = blur,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 8.dp),
                )
                V8QuickActions(
                    onNewReply = { tab = 1 },
                    onExport = { v8ExportToClipboard(ctx, repo) },
                    vertical = true,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 76.dp),
                )
            }
        }
    }
}

/** 导出当前配置 JSON 到剪贴板，并给出轻量提示。 */
private fun v8ExportToClipboard(ctx: Context, repo: EchoRepo) {
    runCatching {
        val json = repo.exportJson()
        val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText("echoreply-config", json))
        Toast.makeText(ctx, "配置已复制到剪贴板", Toast.LENGTH_SHORT).show()
    }.onFailure {
        Toast.makeText(ctx, "导出失败：" + (it.message ?: "未知错误"), Toast.LENGTH_SHORT).show()
    }
}

/** 状态栏取色：API 35 起 statusBarColor 已废弃（edge-to-edge 强制），失败时由顶边细条兜底。 */
@Suppress("DEPRECATION")
private fun v8ApplyStatusBarColor(window: Window, color: Int) {
    runCatching { window.statusBarColor = color }
}

/** 从 Compose 的 Context 里往上找 Activity，拿它的 Window。 */
private fun Context.v8FindActivity(): Activity? {
    var c: Context? = this
    while (c != null) {
        if (c is Activity) return c
        c = (c as? ContextWrapper)?.baseContext
    }
    return null
}
