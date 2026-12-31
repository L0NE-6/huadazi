package dev.echoreply.app.ui.v7b

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * EchoReply · UI v7b「移动网页风」配色。
 *
 * 取自移动端网页的浅色 / 深色 tokens：
 * - 浅色：#FFFFFF 底、#F5F5F7 卡片、#111 文字、#0071E3 / #0A84FF 强调、#D2D2D7 分隔线；
 * - 深色：#000 底、#1C1C1E 卡片、#F5F5F7 文字、#0A84FF 强调、#38383A 分隔线。
 *
 * 只提供颜色与极简 Typography，不覆盖字体族；ModelScreen / SettingsScreen / PlaygroundScreen
 * 等复用屏直接读 MaterialTheme.colorScheme，因此在 V7BTheme 下自动吃到同一套配色。
 */
object V7BPalette {
    // ── 浅色 ──────────────────────────────────────────────────────────────
    val LightBackground = Color(0xFFFFFFFF)
    val LightCard = Color(0xFFF5F5F7)
    val LightHero = Color(0xFFF5F5F7)
    val LightText = Color(0xFF111111)
    val LightSecondaryText = Color(0xFF6E6E73)
    val LightAccent = Color(0xFF0071E3)
    val LightAccentAlt = Color(0xFF0A84FF)
    val LightSeparator = Color(0xFFD2D2D7)
    val LightHairline = Color(0x0F000000) // 6% 黑：站点描边 0 0 0 0.5px
    val LightMark = Color(0xFFFFFFFF) // 选中滑块：--view-block = --bg（白）+ 轻阴影
    val LightCardPressed = Color(0xFFE8E8ED)
    val LightCardHover = Color(0xFFEFEFF2)

    // ── 深色 ──────────────────────────────────────────────────────────────
    val DarkBackground = Color(0xFF000000)
    val DarkCard = Color(0xFF1C1C1E)
    val DarkHero = Color(0xFF1C1C1E)
    val DarkText = Color(0xFFF5F5F7)
    val DarkSecondaryText = Color(0xFF98989D)
    val DarkAccent = Color(0xFF0A84FF)
    val DarkSeparator = Color(0xFF38383A)
    val DarkHairline = Color(0x24FFFFFF) // 14% 白：站点 #ffffff24
    val DarkMark = Color(0x24FFFFFF)
    val DarkCardPressed = Color(0xFF2C2C2E)
    val DarkCardHover = Color(0xFF242426)

    val LightError = Color(0xFFFF3B30)
    val DarkError = Color(0xFFFF453A)
}

/** v7b 浅色配色：白底 + 浅灰卡片 + 苹果蓝强调。 */
val V7BLightColorScheme: ColorScheme = lightColorScheme(
    primary = V7BPalette.LightAccent,
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE1F0FF),
    onPrimaryContainer = Color(0xFF003A75),
    inversePrimary = V7BPalette.LightAccentAlt,
    secondary = V7BPalette.LightAccentAlt,
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE8F3FF),
    onSecondaryContainer = Color(0xFF00305F),
    tertiary = Color(0xFF34C759),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFE4F8E8),
    onTertiaryContainer = Color(0xFF0B3B16),
    background = V7BPalette.LightBackground,
    onBackground = V7BPalette.LightText,
    surface = V7BPalette.LightBackground,
    onSurface = V7BPalette.LightText,
    surfaceVariant = V7BPalette.LightCard,
    onSurfaceVariant = V7BPalette.LightSecondaryText,
    surfaceTint = V7BPalette.LightAccent,
    surfaceBright = V7BPalette.LightBackground,
    surfaceDim = V7BPalette.LightCard,
    surfaceContainerLowest = V7BPalette.LightBackground,
    surfaceContainerLow = V7BPalette.LightCard,
    surfaceContainer = V7BPalette.LightCard,
    surfaceContainerHigh = Color(0xFFEBEBF0),
    surfaceContainerHighest = Color(0xFFE5E5EA),
    inverseSurface = V7BPalette.LightText,
    inverseOnSurface = V7BPalette.LightBackground,
    outline = V7BPalette.LightSeparator,
    outlineVariant = V7BPalette.LightSeparator,
    error = V7BPalette.LightError,
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFE5E3),
    onErrorContainer = Color(0xFF5C0D0A),
    scrim = Color(0xFF000000),
)

/** v7b 深色配色：纯黑底 + 深灰卡片 + #0A84FF 强调。 */
val V7BDarkColorScheme: ColorScheme = darkColorScheme(
    primary = V7BPalette.DarkAccent,
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFF10395E),
    onPrimaryContainer = Color(0xFFD6EAFF),
    inversePrimary = V7BPalette.LightAccentAlt,
    secondary = Color(0xFF64D2FF),
    onSecondary = Color(0xFF00283A),
    secondaryContainer = Color(0xFF10324A),
    onSecondaryContainer = Color(0xFFCDE7FF),
    tertiary = Color(0xFF30D158),
    onTertiary = Color(0xFF00230B),
    tertiaryContainer = Color(0xFF0E3D1B),
    onTertiaryContainer = Color(0xFFB8F5C6),
    background = V7BPalette.DarkBackground,
    onBackground = V7BPalette.DarkText,
    surface = V7BPalette.DarkBackground,
    onSurface = V7BPalette.DarkText,
    surfaceVariant = V7BPalette.DarkCard,
    onSurfaceVariant = V7BPalette.DarkSecondaryText,
    surfaceTint = V7BPalette.DarkAccent,
    surfaceBright = Color(0xFF2C2C2E),
    surfaceDim = V7BPalette.DarkBackground,
    surfaceContainerLowest = V7BPalette.DarkBackground,
    surfaceContainerLow = V7BPalette.DarkCard,
    surfaceContainer = V7BPalette.DarkCard,
    surfaceContainerHigh = Color(0xFF2C2C2E),
    surfaceContainerHighest = Color(0xFF3A3A3C),
    inverseSurface = V7BPalette.DarkText,
    inverseOnSurface = V7BPalette.DarkBackground,
    outline = V7BPalette.DarkSeparator,
    outlineVariant = V7BPalette.DarkSeparator,
    error = V7BPalette.DarkError,
    onError = Color(0xFF2A0503),
    errorContainer = Color(0xFF4A1512),
    onErrorContainer = Color(0xFFFFDAD6),
    scrim = Color(0xFF000000),
)

/** 当前是否深色主题：组件读它决定 hairline / 滑块 / 毛玻璃描边的取值。 */
val LocalV7BDarkTheme = staticCompositionLocalOf { false }

/** v7b 字体：沿用平台默认 Typography，网页式字号在各组件里显式指定。 */
private val V7BTypography: Typography = Typography()

/**
 * v7b 主题入口（移动端网页风）。
 *
 * 用法（主代理在 MainActivity 按 `BuildConfig.UI_VARIANT == "7b"` 调用）：
 * ```
 * V7BTheme { V7BRoot(repo) }
 * ```
 */
@Composable
fun V7BTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(LocalV7BDarkTheme provides darkTheme) {
        MaterialTheme(
            colorScheme = if (darkTheme) V7BDarkColorScheme else V7BLightColorScheme,
            typography = V7BTypography,
            content = content,
        )
    }
}
