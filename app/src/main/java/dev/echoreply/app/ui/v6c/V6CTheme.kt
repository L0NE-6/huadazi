package dev.echoreply.app.ui.v6c

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/**
 * EchoReply · UI v6c「动效与流式」配色。
 *
 * 气质：AI 工具（终端感）——深色底 #0F1115 + 青绿主强调 #35D0BA + 紫次强调 #9B8CFF；
 * 浅色版把底换成近白冷灰，强调色压暗保证对比度。
 *
 * 只提供颜色与极简 Typography，不覆盖字体族；ModelScreen / SettingsScreen 等复用屏
 * 直接读 MaterialTheme.colorScheme，因此在 V6CTheme 下自动吃到同一套配色。
 */
object V6CPalette {
    // 深色
    val DarkBackground = Color(0xFF0F1115)
    val DarkSurface = Color(0xFF151921)
    val DarkSurfaceLow = Color(0xFF12161D)
    val DarkSurfaceHigh = Color(0xFF1F2531)
    val DarkSurfaceHighest = Color(0xFF232A37)
    val DarkSurfaceVariant = Color(0xFF1C222D)
    val DarkOnSurface = Color(0xFFE6EDF3)
    val DarkOnSurfaceVariant = Color(0xFF94A3B8)
    val DarkOutline = Color(0xFF2E3644)
    val DarkOutlineVariant = Color(0xFF232A36)

    val AccentTealDark = Color(0xFF35D0BA)
    val AccentTealOnDark = Color(0xFF05201C)
    val AccentTealContainerDark = Color(0xFF123B38)
    val AccentTealOnContainerDark = Color(0xFFA8F3E7)
    val AccentVioletDark = Color(0xFF9B8CFF)
    val AccentVioletOnDark = Color(0xFF14102E)
    val AccentVioletContainerDark = Color(0xFF2A2450)
    val AccentVioletOnContainerDark = Color(0xFFD6CFFF)
    val AccentBlueDark = Color(0xFF7CC4FF)
    val AccentBlueOnDark = Color(0xFF04223A)
    val ErrorDark = Color(0xFFFF6B7A)
    val ErrorContainerDark = Color(0xFF43151B)
    val OnErrorContainerDark = Color(0xFFFFD9DC)

    // 浅色
    val LightBackground = Color(0xFFF6F8FA)
    val LightSurface = Color(0xFFFFFFFF)
    val LightSurfaceLow = Color(0xFFF5F7FA)
    val LightSurfaceHigh = Color(0xFFE8ECF2)
    val LightSurfaceHighest = Color(0xFFDFE5EC)
    val LightSurfaceVariant = Color(0xFFEEF2F6)
    val LightOnSurface = Color(0xFF10151C)
    val LightOnSurfaceVariant = Color(0xFF4B5866)
    val LightOutline = Color(0xFFC3CBD6)
    val LightOutlineVariant = Color(0xFFE1E6ED)

    val AccentTealLight = Color(0xFF0E9F8A)
    val AccentTealContainerLight = Color(0xFFCFF5EE)
    val AccentTealOnContainerLight = Color(0xFF053A32)
    val AccentVioletLight = Color(0xFF6A5AE0)
    val AccentVioletContainerLight = Color(0xFFE7E3FF)
    val AccentVioletOnContainerLight = Color(0xFF201A5C)
    val AccentBlueLight = Color(0xFF1B7FD4)
    val ErrorLight = Color(0xFFD93A4A)
    val ErrorContainerLight = Color(0xFFFFE1E4)
    val OnErrorContainerLight = Color(0xFF5C0D16)
}

/** v6c 深色配色：近黑底 + 青绿主色 + 紫次色，容器色略亮于底色保持层次。 */
val V6CDarkColorScheme: ColorScheme = darkColorScheme(
    primary = V6CPalette.AccentTealDark,
    onPrimary = V6CPalette.AccentTealOnDark,
    primaryContainer = V6CPalette.AccentTealContainerDark,
    onPrimaryContainer = V6CPalette.AccentTealOnContainerDark,
    inversePrimary = V6CPalette.AccentTealLight,
    secondary = V6CPalette.AccentVioletDark,
    onSecondary = V6CPalette.AccentVioletOnDark,
    secondaryContainer = V6CPalette.AccentVioletContainerDark,
    onSecondaryContainer = V6CPalette.AccentVioletOnContainerDark,
    tertiary = V6CPalette.AccentBlueDark,
    onTertiary = V6CPalette.AccentBlueOnDark,
    tertiaryContainer = Color(0xFF10324A),
    onTertiaryContainer = Color(0xFFCDE7FF),
    background = V6CPalette.DarkBackground,
    onBackground = V6CPalette.DarkOnSurface,
    surface = V6CPalette.DarkSurface,
    onSurface = V6CPalette.DarkOnSurface,
    surfaceVariant = V6CPalette.DarkSurfaceVariant,
    onSurfaceVariant = V6CPalette.DarkOnSurfaceVariant,
    surfaceTint = V6CPalette.AccentTealDark,
    surfaceBright = V6CPalette.DarkSurfaceHighest,
    surfaceDim = V6CPalette.DarkBackground,
    surfaceContainerLowest = V6CPalette.DarkBackground,
    surfaceContainerLow = V6CPalette.DarkSurfaceLow,
    surfaceContainer = V6CPalette.DarkSurface,
    surfaceContainerHigh = V6CPalette.DarkSurfaceHigh,
    surfaceContainerHighest = V6CPalette.DarkSurfaceHighest,
    inverseSurface = V6CPalette.DarkOnSurface,
    inverseOnSurface = V6CPalette.DarkBackground,
    outline = V6CPalette.DarkOutline,
    outlineVariant = V6CPalette.DarkOutlineVariant,
    error = V6CPalette.ErrorDark,
    onError = Color(0xFF2A0509),
    errorContainer = V6CPalette.ErrorContainerDark,
    onErrorContainer = V6CPalette.OnErrorContainerDark,
    scrim = Color(0xFF000000),
)

/** v6c 浅色配色：冷白底 + 压暗的青绿/紫强调色，保证白底上的文字对比度。 */
val V6CLightColorScheme: ColorScheme = lightColorScheme(
    primary = V6CPalette.AccentTealLight,
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = V6CPalette.AccentTealContainerLight,
    onPrimaryContainer = V6CPalette.AccentTealOnContainerLight,
    inversePrimary = V6CPalette.AccentTealDark,
    secondary = V6CPalette.AccentVioletLight,
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = V6CPalette.AccentVioletContainerLight,
    onSecondaryContainer = V6CPalette.AccentVioletOnContainerLight,
    tertiary = V6CPalette.AccentBlueLight,
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFD6E9FF),
    onTertiaryContainer = Color(0xFF06304F),
    background = V6CPalette.LightBackground,
    onBackground = V6CPalette.LightOnSurface,
    surface = V6CPalette.LightSurface,
    onSurface = V6CPalette.LightOnSurface,
    surfaceVariant = V6CPalette.LightSurfaceVariant,
    onSurfaceVariant = V6CPalette.LightOnSurfaceVariant,
    surfaceTint = V6CPalette.AccentTealLight,
    surfaceBright = V6CPalette.LightSurface,
    surfaceDim = V6CPalette.LightSurfaceHighest,
    surfaceContainerLowest = V6CPalette.LightSurface,
    surfaceContainerLow = V6CPalette.LightSurfaceLow,
    surfaceContainer = V6CPalette.LightSurfaceVariant,
    surfaceContainerHigh = V6CPalette.LightSurfaceHigh,
    surfaceContainerHighest = V6CPalette.LightSurfaceHighest,
    inverseSurface = V6CPalette.LightOnSurface,
    inverseOnSurface = V6CPalette.LightBackground,
    outline = V6CPalette.LightOutline,
    outlineVariant = V6CPalette.LightOutlineVariant,
    error = V6CPalette.ErrorLight,
    onError = Color(0xFFFFFFFF),
    errorContainer = V6CPalette.ErrorContainerLight,
    onErrorContainer = V6CPalette.OnErrorContainerLight,
    scrim = Color(0xFF000000),
)

/** v6c 字体：沿用平台默认 Typography（字号由各组件显式指定，避免覆盖复用屏）。 */
private val V6CTypography: Typography = Typography()

/**
 * v6c 主题入口。
 *
 * 用法（主代理在 MainActivity 按 `BuildConfig.UI_VARIANT == "c"` 调用）：
 * ```
 * V6CTheme { V6CRoot(repo) }
 * ```
 */
@Composable
fun V6CTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) V6CDarkColorScheme else V6CLightColorScheme,
        typography = V6CTypography,
        content = content,
    )
}
