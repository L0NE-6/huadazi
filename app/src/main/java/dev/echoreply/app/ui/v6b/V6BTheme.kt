package dev.echoreply.app.ui.v6b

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
 * EchoReply · 回声 —— UI v6b「液态玻璃与景深」颜色令牌。
 *
 * 设计来源：vibedesign.tips/zh 010（液态玻璃 6 层）/ 021（环卡景深与流体渐变）/
 * 034（分层波形光）/ 004（递进圆角）/ 036（侧边栏 3 样式）。
 * 深色为默认视觉：深蓝黑底 + 玻璃青 / 紫强调；浅色：柔和浅灰蓝底 + 白玻璃。
 *
 * 组件只引用 [V6BColors] 的语义字段；[V6BTheme] 同时把它注入 [LocalV6BColors] 与
 * [MaterialTheme] 的 colorScheme，让复用的 v4 屏（试答 / 模型 / 设置）也吃到同一套配色。
 */
@Immutable
data class V6BColors(
    val isDark: Boolean,
    // 背景场景（V6BBackdrop）：底色 + 色团 + 波形光 + 点阵
    val baseTop: Color,
    val baseBottom: Color,
    val blobCyan: Color,
    val blobViolet: Color,
    val blobPink: Color,
    val blobWarm: Color,
    val waveA: Color,
    val waveB: Color,
    val dot: Color,
    // 玻璃材质（010）：着色、边缘光、发丝线、阴影
    val glassTint: Color,
    val glassTintAlpha: Float,
    val highlight: Color,
    val rimLight: Color,
    val rimShade: Color,
    val hairline: Color,
    val shadow: Color,
    // 文字（010 Ink 分级）
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    // 强调色（玻璃青 / 紫 / 粉）
    val accent: Color,
    val accentViolet: Color,
    val accentPink: Color,
    val onAccent: Color,
    val buttonStart: Color,
    val buttonEnd: Color,
    val onButton: Color,
    // 状态
    val success: Color,
    val warning: Color,
    val danger: Color,
    // 不透明表面（映射到 MaterialTheme.surface，给复用屏的 EchoCard 用）
    val surfaceOpaque: Color,
)

/** 深色令牌：深蓝黑底 + 玻璃青 #5CE1FF / 玻璃紫 #A78BFF。 */
val V6BDarkColors: V6BColors = V6BColors(
    isDark = true,
    baseTop = Color(0xFF05070F),
    baseBottom = Color(0xFF0A1024),
    blobCyan = Color(0xFF28C8FF),
    blobViolet = Color(0xFF8C64FF),
    blobPink = Color(0xFFFF6EB4),
    blobWarm = Color(0xFFFFDCB4),
    waveA = Color(0xFF5CE1FF),
    waveB = Color(0xFFA78BFF),
    dot = Color(0xFFFFFFFF),
    glassTint = Color(0xFF141826),
    glassTintAlpha = 0.30f,
    highlight = Color(0xFFFFFFFF),
    rimLight = Color(0xFFFFFFFF),
    rimShade = Color(0xFFC9D6F2),
    hairline = Color(0x1AFFFFFF),
    shadow = Color(0xFF000000),
    textPrimary = Color(0xFFEEF3FC),
    textSecondary = Color(0xFFA9B8D6),
    textTertiary = Color(0xFF7C8BAE),
    accent = Color(0xFF5CE1FF),
    accentViolet = Color(0xFFA78BFF),
    accentPink = Color(0xFFFF8FC7),
    onAccent = Color(0xFF041018),
    buttonStart = Color(0xFF5CE1FF),
    buttonEnd = Color(0xFF8F7CFF),
    onButton = Color(0xFF06101E),
    success = Color(0xFF4ADE9C),
    warning = Color(0xFFFFC46B),
    danger = Color(0xFFFF8A8A),
    surfaceOpaque = Color(0xFF0C1220),
)

/** 浅色令牌：柔和浅灰蓝底 + 白玻璃 + 深青蓝强调。 */
val V6BLightColors: V6BColors = V6BColors(
    isDark = false,
    baseTop = Color(0xFFF2F6FC),
    baseBottom = Color(0xFFE3EBF7),
    blobCyan = Color(0xFF6FD0FF),
    blobViolet = Color(0xFFB7A4FF),
    blobPink = Color(0xFFFFA9CF),
    blobWarm = Color(0xFFFFD8BE),
    waveA = Color(0xFFFFFFFF),
    waveB = Color(0xFFB9C8FF),
    dot = Color(0xFFFFFFFF),
    glassTint = Color(0xFFFFFFFF),
    glassTintAlpha = 0.22f,
    highlight = Color(0xFFFFFFFF),
    rimLight = Color(0xFFFFFFFF),
    rimShade = Color(0xFF5A6E93),
    hairline = Color(0x1A1A2A4A),
    shadow = Color(0xFF22345A),
    textPrimary = Color(0xFF0F1A30),
    textSecondary = Color(0xFF44557A),
    textTertiary = Color(0xFF5A6B8E),
    accent = Color(0xFF0B72A8),
    accentViolet = Color(0xFF6A4DF0),
    accentPink = Color(0xFFC2458F),
    onAccent = Color(0xFFFFFFFF),
    buttonStart = Color(0xFF38BDF2),
    buttonEnd = Color(0xFF7C6BFF),
    onButton = Color(0xFF04121F),
    success = Color(0xFF14875A),
    warning = Color(0xFFA85B00),
    danger = Color(0xFFC0392B),
    surfaceOpaque = Color(0xFFF4F8FD),
)

/** 当前主题的令牌；未包裹 [V6BTheme] 时回退到深色（v6b 的默认视觉）。 */
val LocalV6BColors = staticCompositionLocalOf { V6BDarkColors }

/** v6b 字体令牌（sp）。颜色不写死，交给调用处或 MaterialTheme 决定。 */
object V6BType {
    /** 页大标题：32sp / Bold。 */
    val display: TextStyle = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 32.sp,
        lineHeight = 38.sp,
        letterSpacing = (-0.4).sp,
    )

    /** 页标题 / 状态大字：22sp / SemiBold。 */
    val headline: TextStyle = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
    )

    /** 环卡大数字：40sp / Bold。 */
    val stat: TextStyle = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 40.sp,
        lineHeight = 44.sp,
        letterSpacing = (-0.8).sp,
    )

    /** 卡片标题：16sp / SemiBold。 */
    val title: TextStyle = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
    )

    /** 数值 / 按钮：15sp / SemiBold。 */
    val value: TextStyle = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 20.sp,
    )

    /** 正文：15sp / Normal。 */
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
    val label: TextStyle = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
    )

    /** 眉题：11sp / Medium / 字距 1.6。 */
    val eyebrow: TextStyle = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 1.6.sp,
    )

    /** 注释 / 页脚：11sp。 */
    val caption: TextStyle = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 11.sp,
        lineHeight = 15.sp,
    )
}

/** 以 [V6BType] 覆盖 M3 Typography 各档（颜色保持 Unspecified，避免覆盖 contentColor）。 */
private val V6BTypography: Typography = Typography(
    displayLarge = V6BType.display.copy(color = Color.Unspecified),
    displayMedium = V6BType.display.copy(color = Color.Unspecified),
    displaySmall = V6BType.headline.copy(color = Color.Unspecified),
    headlineLarge = V6BType.display.copy(color = Color.Unspecified),
    headlineMedium = V6BType.headline.copy(color = Color.Unspecified),
    headlineSmall = V6BType.title.copy(color = Color.Unspecified),
    titleLarge = V6BType.headline.copy(color = Color.Unspecified),
    titleMedium = V6BType.title.copy(color = Color.Unspecified),
    titleSmall = V6BType.value.copy(color = Color.Unspecified),
    bodyLarge = V6BType.body.copy(color = Color.Unspecified),
    bodyMedium = V6BType.body.copy(color = Color.Unspecified),
    bodySmall = V6BType.small.copy(color = Color.Unspecified),
    labelLarge = V6BType.value.copy(color = Color.Unspecified),
    labelMedium = V6BType.label.copy(color = Color.Unspecified),
    labelSmall = V6BType.caption.copy(color = Color.Unspecified),
)

/** 把 v6b 令牌映射进 Material 3 的 [ColorScheme]，让复用屏（试答 / 模型 / 设置）同样吃令牌配色。 */
private fun v6bMaterialScheme(colors: V6BColors, darkTheme: Boolean): ColorScheme {
    return if (darkTheme) {
        darkColorScheme(
            primary = colors.accent,
            onPrimary = colors.onAccent,
            primaryContainer = Color(0xFF12324A),
            onPrimaryContainer = Color(0xFFB9EEFF),
            secondary = colors.accentViolet,
            onSecondary = Color(0xFF0E0A2A),
            secondaryContainer = Color(0xFF232048),
            onSecondaryContainer = Color(0xFFD8CCFF),
            tertiary = colors.accentPink,
            onTertiary = Color(0xFF2A0A1C),
            background = colors.baseTop,
            onBackground = colors.textPrimary,
            surface = colors.surfaceOpaque,
            onSurface = colors.textPrimary,
            surfaceVariant = Color(0xFF16203A),
            onSurfaceVariant = colors.textSecondary,
            surfaceContainerLowest = Color(0xFF080D18),
            surfaceContainerLow = Color(0xFF0C1322),
            surfaceContainer = Color(0xFF0F1829),
            surfaceContainerHigh = Color(0xFF15203A),
            surfaceContainerHighest = Color(0xFF1B2946),
            outline = Color(0xFF33456B),
            outlineVariant = Color(0xFF22304F),
            error = colors.danger,
            onError = Color(0xFF2A0606),
            errorContainer = Color(0xFF4A1A1F),
            onErrorContainer = Color(0xFFFFD3D3),
            scrim = Color(0xFF000000),
        )
    } else {
        lightColorScheme(
            primary = colors.accent,
            onPrimary = colors.onAccent,
            primaryContainer = Color(0xFFD5EEFA),
            onPrimaryContainer = Color(0xFF064B66),
            secondary = colors.accentViolet,
            onSecondary = Color(0xFFFFFFFF),
            secondaryContainer = Color(0xFFE9E3FF),
            onSecondaryContainer = Color(0xFF2A1B6B),
            tertiary = colors.accentPink,
            onTertiary = Color(0xFFFFFFFF),
            background = colors.baseTop,
            onBackground = colors.textPrimary,
            surface = colors.surfaceOpaque,
            onSurface = colors.textPrimary,
            surfaceVariant = Color(0xFFDDE6F3),
            onSurfaceVariant = colors.textSecondary,
            surfaceContainerLowest = Color(0xFFFFFFFF),
            surfaceContainerLow = Color(0xFFF5F8FD),
            surfaceContainer = Color(0xFFEEF3FA),
            surfaceContainerHigh = Color(0xFFE6EDF8),
            surfaceContainerHighest = Color(0xFFDCE5F2),
            outline = Color(0xFFA9B8CE),
            outlineVariant = Color(0xFFC9D5E6),
            error = colors.danger,
            onError = Color(0xFFFFFFFF),
            errorContainer = Color(0xFFFBE1DD),
            onErrorContainer = Color(0xFF7A1F14),
            scrim = Color(0xFF000000),
        )
    }
}

/**
 * v6b 液态玻璃主题。
 *
 * 用法：`V6BTheme { V6BRoot(repo) }`（由 MainActivity 在 `BuildConfig.UI_VARIANT == "b"` 时调用）。
 * 默认跟随系统深浅；深色为设计主视觉（深蓝黑底 + 玻璃青 / 紫），浅色为柔和浅灰蓝底 + 白玻璃。
 */
@Composable
fun V6BTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colors = if (darkTheme) V6BDarkColors else V6BLightColors
    CompositionLocalProvider(LocalV6BColors provides colors) {
        MaterialTheme(
            colorScheme = v6bMaterialScheme(colors, darkTheme),
            typography = V6BTypography,
            content = content,
        )
    }
}
