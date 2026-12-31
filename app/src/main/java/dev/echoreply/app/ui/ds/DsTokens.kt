package dev.echoreply.app.ui.ds

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * EchoReply · 回声 —— UI v5「设计系统版」颜色令牌（Atlassian 语义色）。
 *
 * 组件只引用 [DsColors] 的语义字段（background / surface / border / text / accent /
 * danger / success / warning …），不写死色值；深浅两套主题各有一份实例。
 * [DsTheme] 会同时把令牌注入 [LocalDsColors] 与 [MaterialTheme] 的 colorScheme，
 * 让复用的 v4 屏（试答 / 模型 / 设置）也能自动吃到同一套配色。
 */
@Immutable
data class DsColors(
    val background: Color,
    val surface: Color,
    val surfaceRaised: Color,
    val surfaceSunken: Color,
    val border: Color,
    val borderStrong: Color,
    val text: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val textInverse: Color,
    val accent: Color,
    val accentSubtle: Color,
    val onAccent: Color,
    val danger: Color,
    val dangerBg: Color,
    val dangerBorder: Color,
    val onDanger: Color,
    val success: Color,
    val successBg: Color,
    val warning: Color,
    val warningBg: Color,
    val focus: Color,
)

/** 浅色令牌：白底 + 深蓝灰文字 + Atlassian 蓝强调色。 */
val DsLightColors: DsColors = DsColors(
    background = Color(0xFFFFFFFF),
    surface = Color(0xFFFFFFFF),
    surfaceRaised = Color(0xFFFFFFFF),
    surfaceSunken = Color(0xFFF7F8F9),
    border = Color(0xFFDCDFE4),
    borderStrong = Color(0xFFC1C7D0),
    text = Color(0xFF172B4D),
    textSecondary = Color(0xFF44546F),
    textTertiary = Color(0xFF6B778C),
    textInverse = Color(0xFFFFFFFF),
    accent = Color(0xFF0C66E4),
    accentSubtle = Color(0xFFE9F2FF),
    onAccent = Color(0xFFFFFFFF),
    danger = Color(0xFFC9372C),
    dangerBg = Color(0xFFFFECEB),
    dangerBorder = Color(0xFFFFD5D2),
    onDanger = Color(0xFFFFFFFF),
    success = Color(0xFF22A06B),
    successBg = Color(0xFFDCFFF1),
    warning = Color(0xFFA54800),
    warningBg = Color(0xFFFFF7D6),
    focus = Color(0xFF0C66E4),
)

/** 深色令牌：近黑底 + 亮灰蓝文字 + 提亮后的强调色，保证对比度。 */
val DsDarkColors: DsColors = DsColors(
    background = Color(0xFF101214),
    surface = Color(0xFF161A1D),
    surfaceRaised = Color(0xFF1D2125),
    surfaceSunken = Color(0xFF0C0E10),
    border = Color(0xFF2C333A),
    borderStrong = Color(0xFF44546F),
    text = Color(0xFFDEE4EA),
    textSecondary = Color(0xFF9FADBC),
    textTertiary = Color(0xFF738496),
    textInverse = Color(0xFF101214),
    accent = Color(0xFF579DFF),
    accentSubtle = Color(0xFF1C2B41),
    onAccent = Color(0xFF0B1220),
    danger = Color(0xFFFD9891),
    dangerBg = Color(0xFF42221F),
    dangerBorder = Color(0xFF6E2B28),
    onDanger = Color(0xFF2B0A08),
    success = Color(0xFF7EE2B8),
    successBg = Color(0xFF1C3329),
    warning = Color(0xFFF5CD47),
    warningBg = Color(0xFF332E1B),
    focus = Color(0xFF579DFF),
)

/** 当前主题的令牌；未包裹 [DsTheme] 时回退到浅色。 */
val LocalDsColors = staticCompositionLocalOf { DsLightColors }

/** 把语义令牌映射进 Material 3 的 [ColorScheme]，让复用屏（v4 三屏）同样吃令牌配色。 */
private fun dsMaterialScheme(colors: DsColors, darkTheme: Boolean): ColorScheme {
    return if (darkTheme) {
        darkColorScheme(
            primary = colors.accent,
            onPrimary = colors.onAccent,
            primaryContainer = colors.accentSubtle,
            onPrimaryContainer = colors.accent,
            secondary = colors.textSecondary,
            background = colors.background,
            onBackground = colors.text,
            surface = colors.surface,
            onSurface = colors.text,
            surfaceVariant = colors.surfaceSunken,
            onSurfaceVariant = colors.textSecondary,
            outline = colors.borderStrong,
            outlineVariant = colors.border,
            error = colors.danger,
            onError = colors.onDanger,
            errorContainer = colors.dangerBg,
            onErrorContainer = colors.danger,
            surfaceContainer = colors.surface,
            surfaceContainerLow = colors.surface,
            surfaceContainerHigh = colors.surfaceRaised,
            surfaceContainerHighest = colors.surfaceSunken,
        )
    } else {
        lightColorScheme(
            primary = colors.accent,
            onPrimary = colors.onAccent,
            primaryContainer = colors.accentSubtle,
            onPrimaryContainer = colors.accent,
            secondary = colors.textSecondary,
            background = colors.background,
            onBackground = colors.text,
            surface = colors.surface,
            onSurface = colors.text,
            surfaceVariant = colors.surfaceSunken,
            onSurfaceVariant = colors.textSecondary,
            outline = colors.borderStrong,
            outlineVariant = colors.border,
            error = colors.danger,
            onError = colors.onDanger,
            errorContainer = colors.dangerBg,
            onErrorContainer = colors.danger,
            surfaceContainer = colors.surface,
            surfaceContainerLow = colors.surface,
            surfaceContainerHigh = colors.surfaceRaised,
            surfaceContainerHighest = colors.surfaceSunken,
        )
    }
}

/**
 * M3 Typography：以 [DsType] 的 28sp Bold 页标题 / 16sp SemiBold 小标题 / 14sp 正文 /
 * 12sp 标签 / 13sp 辅助文字覆盖各档；颜色统一 [Color.Unspecified]，交给调用处决定。
 */
val DsTypography: Typography = Typography(
    displayLarge = DsType.pageTitle.copy(color = Color.Unspecified),
    displayMedium = DsType.pageTitle.copy(color = Color.Unspecified),
    displaySmall = DsType.title.copy(color = Color.Unspecified),
    headlineLarge = DsType.pageTitle.copy(color = Color.Unspecified),
    headlineMedium = DsType.pageTitle.copy(color = Color.Unspecified),
    headlineSmall = DsType.title.copy(color = Color.Unspecified),
    titleLarge = DsType.title.copy(color = Color.Unspecified),
    titleMedium = DsType.title.copy(color = Color.Unspecified),
    titleSmall = DsType.title.copy(color = Color.Unspecified),
    bodyLarge = DsType.body.copy(color = Color.Unspecified),
    bodyMedium = DsType.body.copy(color = Color.Unspecified),
    bodySmall = DsType.small.copy(color = Color.Unspecified),
    labelLarge = DsType.label.copy(color = Color.Unspecified),
    labelMedium = DsType.label.copy(color = Color.Unspecified),
    labelSmall = DsType.label.copy(color = Color.Unspecified),
)

/**
 * v5 设计系统主题：注入 [LocalDsColors] 令牌 + 映射后的 [MaterialTheme]（colorScheme / typography）。
 * 由 MainActivity 以 `DsTheme { DsRoot(repo) }` 调用。
 */
@Composable
fun DsTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colors = if (darkTheme) DsDarkColors else DsLightColors
    CompositionLocalProvider(LocalDsColors provides colors) {
        MaterialTheme(
            colorScheme = dsMaterialScheme(colors, darkTheme),
            typography = DsTypography,
            content = content,
        )
    }
}
