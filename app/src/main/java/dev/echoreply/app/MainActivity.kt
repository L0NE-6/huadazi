package dev.echoreply.app

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import dev.echoreply.app.ui.EchoTheme
import dev.echoreply.app.ui.HomeScreen
import dev.echoreply.app.ui.ModelScreen
import dev.echoreply.app.ui.PlaygroundScreen
import dev.echoreply.app.ui.SettingsScreen
import dev.echoreply.app.ui.nav.EchoBottomBar
import dev.echoreply.app.ui.nav.EchoQuickActions
import dev.echoreply.app.ui.nav.EchoRail

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val repo = EchoRepo.get(this)
        setContent {
            when (BuildConfig.UI_VARIANT) {
                "ds" -> dev.echoreply.app.ui.ds.DsTheme { dev.echoreply.app.ui.ds.DsRoot(repo) }
                "a" -> dev.echoreply.app.ui.v6a.V6ATheme { dev.echoreply.app.ui.v6a.V6ARoot(repo) }
                "b" -> dev.echoreply.app.ui.v6b.V6BTheme { dev.echoreply.app.ui.v6b.V6BRoot(repo) }
                "c" -> dev.echoreply.app.ui.v6c.V6CTheme { dev.echoreply.app.ui.v6c.V6CRoot(repo) }
                "7a" -> dev.echoreply.app.ui.v7a.V7ATheme { dev.echoreply.app.ui.v7a.V7ARoot(repo) }
                "7b" -> dev.echoreply.app.ui.v7b.V7BTheme { dev.echoreply.app.ui.v7b.V7BRoot(repo) }
                "8" -> dev.echoreply.app.ui.v8.V8Theme { dev.echoreply.app.ui.v8.V8Root(repo) }
                else -> EchoTheme { EchoRoot(repo) }
            }
        }
    }
}

/**
 * UI v4 主壳：没有 Scaffold、没有顶栏底色。
 *
 * 内容区整屏录制到两个 GraphicsLayer（`mainLayer` 用于正常显示，`blurLayer` 带 28dp
 * BlurEffect，供导航做毛玻璃采样）；导航浮在内容之上：
 * - 窄屏：底部毛玻璃胶囊 [EchoBottomBar] + 页头右上角横排快捷操作；
 * - 宽屏（>= 600dp）：右侧毛玻璃竖轨 [EchoRail] + 竖轨左侧竖排快捷操作。
 */
@Composable
private fun EchoRoot(repo: EchoRepo) {
    val config by repo.config.collectAsState()
    var tab by remember { mutableIntStateOf(0) }
    val ctx = LocalContext.current
    val density = LocalDensity.current
    val mainLayer = rememberGraphicsLayer()
    val blurLayer = rememberGraphicsLayer()
    val canBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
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

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        val wide = maxWidth >= 600.dp
        val blur = if (canBlur) blurLayer else null

        // 内容层：节点铺满整屏且位于根原点，录制的 GraphicsLayer 坐标与根坐标系一致，
        // 导航侧按自身 positionInRoot 反向平移后即可对齐。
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
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    // 背景色画在录制层内部，模糊采样时才是整屏不透明像素（毛玻璃更实）
                    .background(MaterialTheme.colorScheme.background)
                    .padding(
                        bottom = if (wide) 0.dp else 84.dp,
                        end = if (wide) 124.dp else 0.dp,
                    )
                    .statusBarsPadding(),
            ) {
                when (tab) {
                    0 -> HomeScreen(config, repo) { tab = it }
                    1 -> PlaygroundScreen(config, repo)
                    2 -> ModelScreen(config, repo)
                    else -> SettingsScreen(config, repo)
                }
            }
        }

        if (!wide) {
            EchoBottomBar(
                selected = tab,
                onSelect = { tab = it },
                blurLayer = blur,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 10.dp),
            )
            EchoQuickActions(
                onNewReply = { tab = 1 },
                onExport = { exportToClipboard(ctx, repo) },
                vertical = false,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(top = 6.dp, end = 12.dp),
            )
        } else {
            EchoRail(
                selected = tab,
                onSelect = { tab = it },
                blurLayer = blur,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 8.dp),
            )
            EchoQuickActions(
                onNewReply = { tab = 1 },
                onExport = { exportToClipboard(ctx, repo) },
                vertical = true,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 76.dp),
            )
        }
    }
}

/** 导出当前配置 JSON 到剪贴板，并给出轻量提示。 */
private fun exportToClipboard(ctx: Context, repo: EchoRepo) {
    runCatching {
        val json = repo.exportJson()
        val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText("echoreply-config", json))
        Toast.makeText(ctx, "配置已复制到剪贴板", Toast.LENGTH_SHORT).show()
    }.onFailure {
        Toast.makeText(ctx, "导出失败：" + (it.message ?: "未知错误"), Toast.LENGTH_SHORT).show()
    }
}
