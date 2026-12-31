package dev.echoreply.app.ui.glass

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.IntSize

/**
 * EchoReply UI v4 · 纯色背板。
 *
 * v3 的彩色色团（primary / tertiary / secondary 径向渐变）与斜纹已全部去掉：
 * 背板只剩 `colorScheme.background` 纯底色，视觉与 LSPosed / KernelSU 浅色界面一致。
 *
 * 保留 [drawEchoScene] 与 [EchoBackdrop] 的公开签名：`GlassSurface`（以及旧调用方）
 * 仍然按原签名调用，避免编译断裂。
 *
 * @param scheme 当前 MD3 配色（由调用方从 `MaterialTheme.colorScheme` 传入；
 *   DrawScope 里不读 CompositionLocal）
 * @param sceneSize 场景尺寸（px，窗口大小；<= 0 时退回 `DrawScope.size`）
 * @param time 兼容旧签名的动画相位参数，v4 纯色背板不再使用
 */
@Suppress("UNUSED_PARAMETER")
fun DrawScope.drawEchoScene(
    scheme: ColorScheme,
    sceneSize: IntSize,
    time: Float = 0f,
) {
    val sceneW = if (sceneSize.width > 0) sceneSize.width.toFloat() else size.width
    val sceneH = if (sceneSize.height > 0) sceneSize.height.toFloat() else size.height
    if (sceneW <= 0f || sceneH <= 0f) return
    drawRect(color = scheme.background, topLeft = Offset.Zero, size = Size(sceneW, sceneH))
}

/**
 * 场景尺寸（px）：优先 `LocalWindowInfo.current.containerSize`，
 * 其次 `displayMetrics`，最后回退 1080×2400。
 */
@Composable
internal fun rememberEchoSceneSize(): IntSize {
    val windowInfo = LocalWindowInfo.current
    val context = LocalContext.current
    val container = runCatching { windowInfo.containerSize }.getOrNull()
    if (container != null && container.width > 0 && container.height > 0) {
        return container
    }
    val metrics = context.resources.displayMetrics
    if (metrics.widthPixels > 0 && metrics.heightPixels > 0) {
        return IntSize(metrics.widthPixels, metrics.heightPixels)
    }
    return IntSize(1080, 2400)
}

/**
 * 全屏背景：只画 `colorScheme.background` 纯底色。放在页面最底层。
 */
@Composable
fun EchoBackdrop(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    )
}
