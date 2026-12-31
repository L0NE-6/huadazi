package dev.echoreply.app.ui

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * EchoReply · 回声 —— UI v4 字体令牌（干净留白 + 白卡片 + 大标题）。
 *
 * 所有样式都不写死颜色：颜色由 MaterialTheme 的 LocalContentColor 或调用处的
 * `color = MaterialTheme.colorScheme.*` 决定，保证动态取色（Material You）与深浅色都能生效。
 */
object EchoType {
    /** 大标题：30sp / Bold。 */
    val display: TextStyle = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 30.sp,
        lineHeight = 36.sp,
    )

    /** 页标题：22sp / SemiBold。 */
    val headline: TextStyle = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
    )

    /** 列表行标题：16sp / SemiBold。 */
    val title: TextStyle = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
    )

    /** 正文：15sp。 */
    val body: TextStyle = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp,
    )

    /** 辅助文字：13sp。 */
    val small: TextStyle = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp,
    )

    /** 小标签：12sp / Medium。 */
    val eyebrow: TextStyle = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 1.sp,
    )

    /** 分组标签：13sp（卡片上方小灰字）。 */
    val sectionLabel: TextStyle = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp,
    )
}

/** M3 Typography：以 EchoType 覆盖各档，颜色保持 Color.Unspecified，避免覆盖 contentColor。 */
private val EchoTypography = Typography(
    displayLarge = EchoType.display.copy(color = Color.Unspecified),
    displayMedium = EchoType.headline.copy(color = Color.Unspecified),
    displaySmall = EchoType.headline.copy(color = Color.Unspecified),
    headlineLarge = EchoType.display.copy(color = Color.Unspecified),
    headlineMedium = EchoType.headline.copy(color = Color.Unspecified),
    headlineSmall = EchoType.headline.copy(color = Color.Unspecified),
    titleLarge = EchoType.headline.copy(color = Color.Unspecified),
    titleMedium = EchoType.title.copy(color = Color.Unspecified),
    titleSmall = EchoType.title.copy(color = Color.Unspecified),
    bodyLarge = EchoType.body.copy(color = Color.Unspecified),
    bodyMedium = EchoType.body.copy(color = Color.Unspecified),
    bodySmall = EchoType.small.copy(color = Color.Unspecified),
    labelLarge = EchoType.body.copy(color = Color.Unspecified, fontWeight = FontWeight.Medium),
    labelMedium = EchoType.eyebrow.copy(color = Color.Unspecified),
    labelSmall = EchoType.small.copy(color = Color.Unspecified),
)

/**
 * 覆盖中性色为截图配色：浅色 = 浅灰底 + 纯白卡片；深色 = 近黑底 + 深灰卡片。
 * 只改中性色（background / surface / on* / outline*），primary / secondary / tertiary / error
 * 等强调色保留动态取色（Material You）的结果。
 */
private fun ColorScheme.withEchoNeutrals(dark: Boolean): ColorScheme = if (dark) {
    copy(
        background = Color(0xFF0E0F11),
        surface = Color(0xFF1C1C1F),
        surfaceContainerLowest = Color(0xFF141416),
        surfaceContainerLow = Color(0xFF1C1C1F),
        surfaceContainer = Color(0xFF1C1C1F),
        surfaceContainerHigh = Color(0xFF252528),
        surfaceContainerHighest = Color(0xFF2E2E32),
        onSurface = Color(0xFFECECEE),
        onSurfaceVariant = Color(0xFF9A9AA0),
        onBackground = Color(0xFFECECEE),
        outline = Color(0xFF55555C),
        outlineVariant = Color(0xFF33333A),
    )
} else {
    copy(
        background = Color(0xFFF5F5F7),
        surface = Color(0xFFFFFFFF),
        surfaceContainerLowest = Color(0xFFFFFFFF),
        surfaceContainerLow = Color(0xFFFFFFFF),
        surfaceContainer = Color(0xFFFFFFFF),
        surfaceContainerHigh = Color(0xFFF2F2F5),
        surfaceContainerHighest = Color(0xFFE9E9EE),
        onSurface = Color(0xFF111114),
        onSurfaceVariant = Color(0xFF6B6B72),
        onBackground = Color(0xFF111114),
        outline = Color(0xFFC9C9CF),
        outlineVariant = Color(0xFFE4E4E9),
    )
}

/**
 * 应用主题：Android 12+ 用动态取色（壁纸取色），低版本回退 M3 基线浅/深色板；
 * 随后把中性色覆盖成截图配色（v4：干净留白 + 白卡片）。
 */
@Composable
fun EchoTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val base = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && dynamicColor) {
        if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else {
        if (darkTheme) darkColorScheme() else lightColorScheme()
    }
    val scheme = base.withEchoNeutrals(darkTheme)
    MaterialTheme(
        colorScheme = scheme,
        typography = EchoTypography,
        content = content,
    )
}
