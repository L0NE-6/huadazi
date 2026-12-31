package dev.echoreply.app.ui.v7a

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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * EchoReply · UI v7a「iOS 风格 + 界面连续性」配色。
 *
 * 参考 vibedesign.tips/zh/015-ui-continuity 的 iOS「Essays」列表 demo：
 * 分组列表底 #F2F2F7、白卡 #FFFFFF、分隔线 #C6C6C8、强调蓝 #007AFF、次要文字 #8E8E93；
 * 深色把底压成纯黑 #000000、卡片 #1C1C1E、强调蓝提亮成 #0A84FF。
 *
 * 组件只读 [V7AColors]（经 [LocalV7AColors]）与 `MaterialTheme.colorScheme`，不写死色值；
 * 复用的 [dev.echoreply.app.ui.PlaygroundScreen] / ModelScreen / SettingsScreen 只读
 * `MaterialTheme.colorScheme`，在 [V7ATheme] 下自动吃到同一套 iOS 配色。
 */
object V7APalette {
    // —— 浅色 ——
    val LightBackground: Color = Color(0xFFF2F2F7)
    val LightSurface: Color = Color(0xFFFFFFFF)
    val LightOnSurface: Color = Color(0xFF000000)
    val LightOnSurfaceVariant: Color = Color(0xFF8E8E93)
    val LightPrimary: Color = Color(0xFF007AFF)
    val LightOutlineVariant: Color = Color(0xFFC6C6C8)
    val LightSurfaceContainer: Color = Color(0xFFFFFFFF)
    val LightFill: Color = Color(0xFFE4E4E9)
    val LightChrome: Color = Color(0xFFF9F9F9)
    val LightSegmentedPill: Color = Color(0xFFFFFFFF)

    // —— 深色 ——
    val DarkBackground: Color = Color(0xFF000000)
    val DarkSurface: Color = Color(0xFF1C1C1E)
    val DarkOnSurface: Color = Color(0xFFFFFFFF)
    val DarkOnSurfaceVariant: Color = Color(0xFF8E8E93)
    val DarkPrimary: Color = Color(0xFF0A84FF)
    val DarkOutlineVariant: Color = Color(0xFF38383A)
    val DarkSurfaceContainer: Color = Color(0xFF1C1C1E)
    val DarkFill: Color = Color(0xFF2C2C2E)
    val DarkChrome: Color = Color(0xFF1C1C1E)
    val DarkSegmentedPill: Color = Color(0xFF636366)

    // —— iOS 系统色（图标底色 / 场景色标）——
    val Blue: Color = Color(0xFF007AFF)
    val Green: Color = Color(0xFF34C759)
    val Orange: Color = Color(0xFFFF9500)
    val Indigo: Color = Color(0xFF5856D6)
    val Purple: Color = Color(0xFFAF52DE)
    val Teal: Color = Color(0xFF30B0C7)
    val Pink: Color = Color(0xFFFF2D55)
    val Red: Color = Color(0xFFFF3B30)
}

/** v7a 语义色令牌（在 MaterialTheme.colorScheme 之外补齐 iOS 分组列表 / 分段控件 / 标签栏的专用色）。 */
@Immutable
data class V7AColors(
    val dark: Boolean,
    val background: Color,
    val surface: Color,
    val onSurface: Color,
    val onSurfaceVariant: Color,
    val primary: Color,
    val separator: Color,
    val fill: Color,
    val chrome: Color,
    val segmentedPill: Color,
)

val V7ALightColors: V7AColors = V7AColors(
    dark = false,
    background = V7APalette.LightBackground,
    surface = V7APalette.LightSurface,
    onSurface = V7APalette.LightOnSurface,
    onSurfaceVariant = V7APalette.LightOnSurfaceVariant,
    primary = V7APalette.LightPrimary,
    separator = V7APalette.LightOutlineVariant,
    fill = V7APalette.LightFill,
    chrome = V7APalette.LightChrome,
    segmentedPill = V7APalette.LightSegmentedPill,
)

val V7ADarkColors: V7AColors = V7AColors(
    dark = true,
    background = V7APalette.DarkBackground,
    surface = V7APalette.DarkSurface,
    onSurface = V7APalette.DarkOnSurface,
    onSurfaceVariant = V7APalette.DarkOnSurfaceVariant,
    primary = V7APalette.DarkPrimary,
    separator = V7APalette.DarkOutlineVariant,
    fill = V7APalette.DarkFill,
    chrome = V7APalette.DarkChrome,
    segmentedPill = V7APalette.DarkSegmentedPill,
)

/** 当前主题下的 v7a 色令牌；未包在 [V7ATheme] 内时兜底浅色。 */
val LocalV7AColors = staticCompositionLocalOf { V7ALightColors }

/**
 * iOS 字体层级（系统 SansSerif）：
 * 大标题 34sp Bold、标题 22sp Bold、正文 17sp、次要 15sp、小字 13sp、注脚 11sp。
 */
object V7ATextStyles {
    val LargeTitle: TextStyle = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 34.sp,
        lineHeight = 41.sp,
        letterSpacing = 0.4.sp,
    )

    val Title: TextStyle = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = 0.2.sp,
    )

    val Headline: TextStyle = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 17.sp,
        lineHeight = 22.sp,
        letterSpacing = -0.3.sp,
    )

    val Body: TextStyle = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 17.sp,
        lineHeight = 25.sp,
        letterSpacing = -0.3.sp,
    )

    val Subhead: TextStyle = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 20.sp,
        letterSpacing = -0.2.sp,
    )

    val Footnote: TextStyle = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        letterSpacing = -0.1.sp,
    )

    val Caption: TextStyle = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 13.sp,
        letterSpacing = 0.07.sp,
    )

    val Button: TextStyle = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 17.sp,
        lineHeight = 22.sp,
        letterSpacing = -0.2.sp,
    )
}

/** 浅色 ColorScheme：iOS 分组列表浅色。 */
val V7ALightColorScheme: ColorScheme = lightColorScheme(
    primary = V7APalette.LightPrimary,
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE5F1FF),
    onPrimaryContainer = Color(0xFF003A75),
    inversePrimary = V7APalette.DarkPrimary,
    secondary = V7APalette.Indigo,
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFEBEAFF),
    onSecondaryContainer = Color(0xFF1B1A5E),
    tertiary = V7APalette.Teal,
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFD6F3F8),
    onTertiaryContainer = Color(0xFF06343C),
    background = V7APalette.LightBackground,
    onBackground = V7APalette.LightOnSurface,
    surface = V7APalette.LightSurface,
    onSurface = V7APalette.LightOnSurface,
    surfaceVariant = V7APalette.LightBackground,
    onSurfaceVariant = V7APalette.LightOnSurfaceVariant,
    surfaceTint = V7APalette.LightPrimary,
    surfaceBright = V7APalette.LightSurface,
    surfaceDim = V7APalette.LightBackground,
    surfaceContainerLowest = V7APalette.LightSurface,
    surfaceContainerLow = Color(0xFFF9F9FB),
    surfaceContainer = V7APalette.LightSurfaceContainer,
    surfaceContainerHigh = V7APalette.LightBackground,
    surfaceContainerHighest = Color(0xFFE5E5EA),
    inverseSurface = Color(0xFF1C1C1E),
    inverseOnSurface = Color(0xFFFFFFFF),
    outline = V7APalette.LightOutlineVariant,
    outlineVariant = V7APalette.LightOutlineVariant,
    error = V7APalette.Red,
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFE5E3),
    onErrorContainer = Color(0xFF7A0B06),
    scrim = Color(0xFF000000),
)

/** 深色 ColorScheme：纯黑底 + #1C1C1E 卡片 + #0A84FF 强调蓝。 */
val V7ADarkColorScheme: ColorScheme = darkColorScheme(
    primary = V7APalette.DarkPrimary,
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFF0A2E52),
    onPrimaryContainer = Color(0xFFCFE6FF),
    inversePrimary = V7APalette.LightPrimary,
    secondary = Color(0xFF5E5CE6),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFF23224F),
    onSecondaryContainer = Color(0xFFD8D7FF),
    tertiary = Color(0xFF40C8E0),
    onTertiary = Color(0xFF042A33),
    tertiaryContainer = Color(0xFF123A43),
    onTertiaryContainer = Color(0xFFC8F1F9),
    background = V7APalette.DarkBackground,
    onBackground = V7APalette.DarkOnSurface,
    surface = V7APalette.DarkSurface,
    onSurface = V7APalette.DarkOnSurface,
    surfaceVariant = V7APalette.DarkFill,
    onSurfaceVariant = V7APalette.DarkOnSurfaceVariant,
    surfaceTint = V7APalette.DarkPrimary,
    surfaceBright = Color(0xFF3A3A3C),
    surfaceDim = V7APalette.DarkBackground,
    surfaceContainerLowest = V7APalette.DarkBackground,
    surfaceContainerLow = Color(0xFF141416),
    surfaceContainer = V7APalette.DarkSurfaceContainer,
    surfaceContainerHigh = V7APalette.DarkFill,
    surfaceContainerHighest = Color(0xFF3A3A3C),
    inverseSurface = V7APalette.DarkOnSurface,
    inverseOnSurface = Color(0xFF1C1C1E),
    outline = Color(0xFF545458),
    outlineVariant = V7APalette.DarkOutlineVariant,
    error = Color(0xFFFF453A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFF4A0F0B),
    onErrorContainer = Color(0xFFFFDAD6),
    scrim = Color(0xFF000000),
)

/** 字体沿用平台默认 Typography（字号由各组件显式指定，避免覆盖复用屏的排版）。 */
private val V7ATypography: Typography = Typography()

/**
 * v7a 主题入口。主代理在 MainActivity 里按 `BuildConfig.UI_VARIANT == "7a"` 调用：
 * ```
 * V7ATheme { V7ARoot(repo) }
 * ```
 */
@Composable
fun V7ATheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colors = if (darkTheme) V7ADarkColors else V7ALightColors
    val scheme = if (darkTheme) V7ADarkColorScheme else V7ALightColorScheme
    CompositionLocalProvider(LocalV7AColors provides colors) {
        MaterialTheme(
            colorScheme = scheme,
            typography = V7ATypography,
            content = content,
        )
    }
}
