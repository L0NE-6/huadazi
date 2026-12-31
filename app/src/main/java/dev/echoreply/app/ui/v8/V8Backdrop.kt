package dev.echoreply.app.ui.v8

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.IntSize

/**
 * EchoReply · UI v8 背景（方案 A 底色 + 方向 B 景深色团）。
 *
 * 方案 A 的干净底色（`colorScheme.background`）之上叠三个很淡的柔和色团
 * （primary / tertiary / secondary，深色 alpha 0.14 / 浅色 alpha 0.08）与一层极淡斜纹：
 * - 色团只负责景深，不抢内容，玻璃卡（[V8GlassCard]）折射出来才有层次；
 * - 斜纹给玻璃折射提供可读的细节线索（否则纯色背景上折射看不出来）。
 *
 * 同一份 [drawV8Scene] 被 [V8Backdrop]（全屏）与 [V8GlassCard]（按元素绝对位置平移进玻璃层）
 * 共用，玻璃里折出来的就是背后真实的那块画面。
 */

/** 场景尺寸（px）：优先窗口容器尺寸，其次 displayMetrics，最后回退 1080×2400。 */
@Composable
internal fun rememberV8SceneSize(): IntSize {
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

/** 一个柔和色团：径向渐变，中心最浓、边缘归零。 */
private fun DrawScope.drawV8Blob(color: Color, center: Offset, radius: Float, alpha: Float) {
    if (radius <= 0f || alpha <= 0f) return
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                color.copy(alpha = alpha),
                color.copy(alpha = alpha * 0.45f),
                Color.Transparent,
            ),
            center = center,
            radius = radius,
        ),
        radius = radius,
        center = center,
    )
}

/** 极淡斜纹：等距 45° 斜线，只给玻璃折射一点可读的细节。 */
private fun DrawScope.drawV8Stripes(w: Float, h: Float, color: Color, alpha: Float, spacing: Float) {
    if (w <= 0f || h <= 0f || spacing <= 0f || alpha <= 0f) return
    val line = color.copy(alpha = alpha)
    val slope = 0.55f
    var x = -h * slope
    while (x < w) {
        drawLine(
            color = line,
            start = Offset(x, 0f),
            end = Offset(x + h * slope, h),
            strokeWidth = 1f,
        )
        x += spacing
    }
}

/**
 * v8 背景场景：底色 + 三个柔和色团 + 极淡斜纹。
 *
 * 坐标一律用场景绝对坐标（[sceneSize] 为整屏 px），因此玻璃层只要
 * `translate(-origin) { drawV8Scene(scheme, sceneSize) }` 就能重画「自己背后」的那一块。
 *
 * @param scheme 当前 MD3 配色（DrawScope 里不读 CompositionLocal）
 * @param sceneSize 场景尺寸（px；<= 0 时退回 `DrawScope.size`）
 */
fun DrawScope.drawV8Scene(scheme: ColorScheme, sceneSize: IntSize) {
    val w = if (sceneSize.width > 0) sceneSize.width.toFloat() else size.width
    val h = if (sceneSize.height > 0) sceneSize.height.toFloat() else size.height
    if (w <= 0f || h <= 0f) return
    val dark = scheme.background.luminance() < 0.5f
    val blobAlpha = if (dark) 0.14f else 0.08f

    // 1) 底色：方案 A 的浅灰 / 近黑
    drawRect(color = scheme.background, topLeft = Offset.Zero, size = Size(w, h))

    // 2) 三个柔和色团（primary / tertiary / secondary）
    drawV8Blob(scheme.primary, Offset(w * 0.14f, h * 0.10f), w * 0.72f, blobAlpha)
    drawV8Blob(scheme.tertiary, Offset(w * 0.92f, h * 0.36f), w * 0.68f, blobAlpha)
    drawV8Blob(scheme.secondary, Offset(w * 0.26f, h * 0.88f), w * 0.74f, blobAlpha)

    // 3) 极淡斜纹：给玻璃折射提供细节
    drawV8Stripes(
        w = w,
        h = h,
        color = scheme.onBackground,
        alpha = if (dark) 0.035f else 0.028f,
        spacing = maxOf(w, h) / 26f,
    )
}

/**
 * 全屏背景：放在页面最底层（`V8Backdrop(Modifier.matchParentSize())`）。
 * 静态场景，不做无限动画：玻璃层只在布局 / 状态变化时重绘。
 */
@Composable
fun V8Backdrop(modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val sceneSize = rememberV8SceneSize()
    Canvas(modifier = modifier.fillMaxSize()) {
        drawV8Scene(scheme, sceneSize)
    }
}
