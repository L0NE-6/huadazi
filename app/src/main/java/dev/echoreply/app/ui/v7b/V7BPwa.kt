package dev.echoreply.app.ui.v7b

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * v7b · PWA 规格（细节 4：manifest / 图标 / 主题色）。
 *
 * 站点规则（vibedesign.tips No.023）：
 * - manifest：id / start_url "/"、scope、name、short_name ≤ 12 字符、description、lang、
 *   display: standalone、background_color / theme_color 取页面自身背景（浅深各一条），
 *   launch_handler { client_mode: ["navigate-existing", "auto"] }、2–4 个 shortcuts、截图；
 * - 图标：基于自己的标记重画（不是把 favicon 放大）——192×192 与 512×512（any）、
 *   512×512 maskable（标记居中 80% 内）、180×180 apple-touch-icon 不带透明通道；
 * - 页头：manifest link、apple-touch-icon、theme-color（浅深各一条）、
 *   mobile-web-app-capable、apple-mobile-web-app-title（= short_name）、
 *   apple-mobile-web-app-status-bar-style default；
 * - 离线：service worker 网络优先、约 4 秒超时回退缓存，只缓存指纹化静态资源，不缓存接口；
 * - 独立窗口没有浏览器工具栏：所有贴边元素都要吃安全区，底栏用 iOS 原生 Tab 的度量
 *   （距边 / 距底 21、高 62、图标 24、标签 10/13、收起胶囊 44）——即 v7b 底栏采用的尺寸。
 *
 * Android 端落点：v7b 是原生 Compose 变体，系统本身就以 standalone 方式启动，
 * 因此这里把 manifest 的字段固化成可读规格（首页「添加到主屏幕」卡片直接展示），
 * 并提供 [manifestJson] / [headTags] 供 WebView 或托管页直接引用；应用图标用
 * [V7BAppIcon] 在 Compose 里重画（实底、无透明）。
 */
object V7BPwa {
    const val ID: String = "/"
    const val START_URL: String = "/"
    const val SCOPE: String = "/"
    const val NAME: String = "话搭子"
    const val SHORT_NAME: String = "话搭子" // 9 个字符（≤ 12），桌面图标下不会被截断
    const val DESCRIPTION: String = "把想说的话，说得刚刚好。"
    const val LANG: String = "zh-CN"
    const val DISPLAY: String = "standalone"
    const val THEME_COLOR_LIGHT: String = "#ffffff"
    const val THEME_COLOR_DARK: String = "#000000"
    const val BACKGROUND_COLOR_LIGHT: String = "#ffffff"
    const val BACKGROUND_COLOR_DARK: String = "#000000"
    const val APPLE_TOUCH_ICON: String = "icons/apple-touch-icon-180.png" // 180×180，无透明通道

    /** manifest 图标条目。 */
    data class Icon(
        val src: String,
        val sizes: String,
        val type: String = "image/png",
        val purpose: String = "any",
    )

    /** manifest 快捷入口。 */
    data class Shortcut(
        val name: String,
        val url: String,
        val description: String,
        val icon: String,
    )

    val icons: List<Icon> = listOf(
        Icon("icons/icon-192.png", "192x192"),
        Icon("icons/icon-512.png", "512x512"),
        Icon("icons/icon-maskable-512.png", "512x512", purpose = "maskable"),
    )

    val shortcuts: List<Shortcut> = listOf(
        Shortcut("总览", "/?tab=0", "今日回复与当前方案", "icons/shortcut-home.png"),
        Shortcut("试答", "/?tab=1", "输入一句话，生成候选回复", "icons/shortcut-try.png"),
        Shortcut("模型", "/?tab=2", "接口、Key 与模型名", "icons/shortcut-model.png"),
        Shortcut("设置", "/?tab=3", "语气、范围与钩子", "icons/shortcut-settings.png"),
    )

    /** 主题色（与页面自身背景一致）：`theme-color` 浅深各一条，也给状态栏取色用。 */
    fun themeColor(dark: Boolean): Color = if (dark) Color(0xFF000000) else Color(0xFFFFFFFF)

    /** 十六进制主题色（写进 manifest 的 theme_color / background_color）。 */
    fun themeColorHex(dark: Boolean): String = if (dark) THEME_COLOR_DARK else THEME_COLOR_LIGHT

    fun backgroundColorHex(dark: Boolean): String =
        if (dark) BACKGROUND_COLOR_DARK else BACKGROUND_COLOR_LIGHT

    /** 完整 Web App Manifest（JSON）。 */
    fun manifestJson(dark: Boolean = false): String = buildString {
        appendLine("{")
        appendLine("  \"id\": \"$ID\",")
        appendLine("  \"start_url\": \"$START_URL\",")
        appendLine("  \"scope\": \"$SCOPE\",")
        appendLine("  \"name\": \"$NAME\",")
        appendLine("  \"short_name\": \"$SHORT_NAME\",")
        appendLine("  \"description\": \"$DESCRIPTION\",")
        appendLine("  \"lang\": \"$LANG\",")
        appendLine("  \"display\": \"$DISPLAY\",")
        appendLine("  \"theme_color\": \"${themeColorHex(dark)}\",")
        appendLine("  \"background_color\": \"${backgroundColorHex(dark)}\",")
        appendLine("  \"launch_handler\": { \"client_mode\": [\"navigate-existing\", \"auto\"] },")
        appendLine("  \"icons\": [")
        icons.forEachIndexed { index, icon ->
            val comma = if (index == icons.lastIndex) "" else ","
            appendLine(
                "    { \"src\": \"${icon.src}\", \"sizes\": \"${icon.sizes}\", " +
                    "\"type\": \"${icon.type}\", \"purpose\": \"${icon.purpose}\" }$comma",
            )
        }
        appendLine("  ],")
        appendLine("  \"shortcuts\": [")
        shortcuts.forEachIndexed { index, shortcut ->
            val comma = if (index == shortcuts.lastIndex) "" else ","
            appendLine(
                "    { \"name\": \"${shortcut.name}\", \"url\": \"${shortcut.url}\", " +
                    "\"description\": \"${shortcut.description}\", " +
                    "\"icons\": [{ \"src\": \"${shortcut.icon}\", \"sizes\": \"96x96\" }] }$comma",
            )
        }
        appendLine("  ],")
        appendLine("  \"screenshots\": [")
        appendLine("    { \"src\": \"screenshots/phone.png\", \"sizes\": \"1080x2340\", \"form_factor\": \"narrow\" },")
        appendLine("    { \"src\": \"screenshots/wide.png\", \"sizes\": \"1920x1080\", \"form_factor\": \"wide\" }")
        appendLine("  ]")
        append("}")
    }

    /** 每个页面 `<head>` 里要引入的标签（浅深各一条 theme-color）。 */
    fun headTags(): String = buildString {
        appendLine("<link rel=\"manifest\" href=\"/manifest.webmanifest\">")
        appendLine("<link rel=\"apple-touch-icon\" sizes=\"180x180\" href=\"/$APPLE_TOUCH_ICON\">")
        appendLine("<meta name=\"theme-color\" content=\"$THEME_COLOR_LIGHT\" media=\"(prefers-color-scheme: light)\">")
        appendLine("<meta name=\"theme-color\" content=\"$THEME_COLOR_DARK\" media=\"(prefers-color-scheme: dark)\">")
        appendLine("<meta name=\"mobile-web-app-capable\" content=\"yes\">")
        appendLine("<meta name=\"apple-mobile-web-app-title\" content=\"$SHORT_NAME\">")
        appendLine("<meta name=\"apple-mobile-web-app-status-bar-style\" content=\"default\">")
    }

    /** 首页「添加到主屏幕」卡片里展示的 manifest 摘要（键 → 值）。 */
    fun summaryLines(dark: Boolean): List<Pair<String, String>> = listOf(
        "id / start_url" to ID,
        "scope" to SCOPE,
        "name / short_name" to "$NAME / $SHORT_NAME（${SHORT_NAME.length} 字符）",
        "display" to DISPLAY,
        "theme_color" to themeColorHex(dark),
        "background_color" to backgroundColorHex(dark),
        "icons" to "192 · 512 · maskable 512 · apple-touch 180",
        "shortcuts" to shortcuts.joinToString(" · ") { it.name },
        "launch_handler" to "navigate-existing · auto",
        "offline" to "service worker 网络优先，约 4 秒回退缓存",
    )
}

/**
 * v7b 应用标记：实底圆角方块 + 蓝色渐变 + 白色「回声」圆点与两道弧。
 * 实底、无透明像素（等价于 iOS apple-touch-icon 不能带透明通道的要求），
 * 任意尺寸重画，不靠放大位图。
 */
@Composable
fun V7BAppIcon(
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(size * 0.235f))
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF0A84FF), Color(0xFF0071E3)),
                ),
            ),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(size * 0.64f)) {
            val minSide = this.size.minDimension
            val stroke = Stroke(width = minSide * 0.105f, cap = StrokeCap.Round)
            val center = Offset(this.size.width * 0.34f, this.size.height * 0.5f)
            val dotRadius = minSide * 0.095f
            val innerRadius = minSide * 0.19f
            val outerRadius = minSide * 0.35f
            drawCircle(color = Color.White, radius = dotRadius, center = center)
            drawArc(
                color = Color.White,
                startAngle = -52f,
                sweepAngle = 104f,
                useCenter = false,
                topLeft = Offset(center.x - innerRadius, center.y - innerRadius),
                size = Size(innerRadius * 2f, innerRadius * 2f),
                style = stroke,
            )
            drawArc(
                color = Color.White.copy(alpha = 0.78f),
                startAngle = -52f,
                sweepAngle = 104f,
                useCenter = false,
                topLeft = Offset(center.x - outerRadius, center.y - outerRadius),
                size = Size(outerRadius * 2f, outerRadius * 2f),
                style = stroke,
            )
        }
    }
}
