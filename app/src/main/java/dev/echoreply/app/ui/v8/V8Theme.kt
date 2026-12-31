package dev.echoreply.app.ui.v8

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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * EchoReply · UI v8 主题（方案 A 简洁版 + 方向 A 拟物 + 方向 B 液态玻璃 + 方向 C 动效流式 + v7b 移动端网页）。
 *
 * 视觉基准（方案 A）：
 * - 浅色：#F5F5F7 底 / #FFFFFF 白卡 20dp / #111114 主文字 / #6B6B72 次文字 / #E4E4E9 描边；
 * - 深色：#0E0F11 底 / #1C1C1F 卡片 / #ECECEE 主文字 / #9A9AA0 次文字 / #33333A 描边；
 * - 强调色沿用 MD3 动态取色（API 31+ `dynamicLightColorScheme` / `dynamicDarkColorScheme` 的 primary，
 *   低版本回退 `lightColorScheme()` / `darkColorScheme()` 的 primary），不写死品牌色。
 *
 * 拟物按键面（方向 A）用 [V8Colors.keyFace] / [V8Colors.keyFacePressed] / [V8Colors.keyRim]；
 * 液态玻璃（方向 B）用 [V8Colors.glassTint] / [V8Colors.glassBorder]；hero 渐变用
 * [V8Colors.heroFrom] / [V8Colors.heroTo]。组件只引用 [LocalV8Colors] 的语义字段，不写死色值。
 */
@Immutable
data class V8Colors(
    val background: Color,
    val surface: Color,
    val surfaceRaised: Color,
    val surfaceSunken: Color,
    val text: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val border: Color,
    val borderStrong: Color,
    val accent: Color,
    val onAccent: Color,
    val accentSubtle: Color,
    val keyFace: Color,
    val keyFacePressed: Color,
    val keyRim: Color,
    val danger: Color,
    val success: Color,
    val warning: Color,
    val glassTint: Color,
    val glassBorder: Color,
    val heroFrom: Color,
    val heroTo: Color,
)

/**
 * 浅色令牌（方案 A 中性色 + M3 基线强调色）。
 * 运行时 [V8Theme] 会把 accent / onAccent / accentSubtle 换成动态取色的 primary / onPrimary / primaryContainer。
 */
val V8LightColors: V8Colors = V8Colors(
    background = Color(0xFFF5F5F7),
    surface = Color(0xFFFFFFFF),
    surfaceRaised = Color(0xFFFFFFFF),
    surfaceSunken = Color(0xFFECECF0),
    text = Color(0xFF111114),
    textSecondary = Color(0xFF6B6B72),
    textTertiary = Color(0xFF8A8A90),
    border = Color(0xFFE4E4E9),
    borderStrong = Color(0xFFC9C9CF),
    accent = Color(0xFF6750A4),
    onAccent = Color(0xFFFFFFFF),
    accentSubtle = Color(0xFFEADDFF),
    keyFace = Color(0xFFF7F7F9),
    keyFacePressed = Color(0xFFE9E9EC),
    keyRim = Color(0x1F000000),
    danger = Color(0xFFD93025),
    success = Color(0xFF1E8E3E),
    warning = Color(0xFFB26A00),
    glassTint = Color(0xB8FFFFFF),
    glassBorder = Color(0x1F000000),
    heroFrom = Color(0xFFFFFFFF),
    heroTo = Color(0xFFEDEDF2),
)

/** 深色令牌（方案 A 深色中性色 + M3 基线深色强调色）。 */
val V8DarkColors: V8Colors = V8Colors(
    background = Color(0xFF0E0F11),
    surface = Color(0xFF1C1C1F),
    surfaceRaised = Color(0xFF252528),
    surfaceSunken = Color(0xFF141416),
    text = Color(0xFFECECEE),
    textSecondary = Color(0xFF9A9AA0),
    textTertiary = Color(0xFF77777E),
    border = Color(0xFF33333A),
    borderStrong = Color(0xFF4A4A52),
    accent = Color(0xFFD0BCFF),
    onAccent = Color(0xFF381E72),
    accentSubtle = Color(0xFF4F378B),
    keyFace = Color(0xFF2A2A2E),
    keyFacePressed = Color(0xFF1F1F22),
    keyRim = Color(0x80000000),
    danger = Color(0xFFFF6B6B),
    success = Color(0xFF4ADE9C),
    warning = Color(0xFFFFC46B),
    glassTint = Color(0xB31B1B1F),
    glassBorder = Color(0x26FFFFFF),
    heroFrom = Color(0xFF26262A),
    heroTo = Color(0xFF151518),
)

/** 当前主题的 v8 语义色；默认浅色，[V8Theme] 会按深浅色注入。 */
val LocalV8Colors: ProvidableCompositionLocal<V8Colors> = staticCompositionLocalOf { V8LightColors }

/** v8 字体令牌（方案 A：30sp Bold 大标题 / 22sp SemiBold / 16sp SemiBold / 15sp / 13sp / 12sp Medium）。 */
object V8Type {
    /** 大标题：30sp Bold。 */
    val display: TextStyle = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 30.sp,
        lineHeight = 36.sp,
    )

    /** 页标题：22sp SemiBold。 */
    val headline: TextStyle = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
    )

    /** 列表行标题：16sp SemiBold。 */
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

    /** 小标签：12sp Medium。 */
    val label: TextStyle = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.4.sp,
    )
}

/** M3 Typography：以 [V8Type] 覆盖各档，颜色保持 Unspecified，避免盖掉 contentColor。 */
private val V8Typography = Typography(
    displayLarge = V8Type.display.copy(color = Color.Unspecified),
    displayMedium = V8Type.headline.copy(color = Color.Unspecified),
    displaySmall = V8Type.headline.copy(color = Color.Unspecified),
    headlineLarge = V8Type.display.copy(color = Color.Unspecified),
    headlineMedium = V8Type.headline.copy(color = Color.Unspecified),
    headlineSmall = V8Type.headline.copy(color = Color.Unspecified),
    titleLarge = V8Type.headline.copy(color = Color.Unspecified),
    titleMedium = V8Type.title.copy(color = Color.Unspecified),
    titleSmall = V8Type.title.copy(color = Color.Unspecified),
    bodyLarge = V8Type.body.copy(color = Color.Unspecified),
    bodyMedium = V8Type.body.copy(color = Color.Unspecified),
    bodySmall = V8Type.small.copy(color = Color.Unspecified),
    labelLarge = V8Type.body.copy(color = Color.Unspecified, fontWeight = FontWeight.Medium),
    labelMedium = V8Type.label.copy(color = Color.Unspecified),
    labelSmall = V8Type.small.copy(color = Color.Unspecified),
)

/**
 * 把中性色覆盖成方案 A 配色（保留 primary / secondary / tertiary / error 等动态色）。
 * 与 v4 `EchoTheme` 同一套数值：浅色浅灰底 + 白卡；深色近黑底 + 深灰卡。
 */
private fun ColorScheme.withV8Neutrals(dark: Boolean): ColorScheme = if (dark) {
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
 * v8 主题：动态取色（API 31+）+ 方案 A 中性色 + 方向 A / B 的材质令牌。
 *
 * - [LocalV8Colors] 注入 [V8LightColors] / [V8DarkColors]，并把 accent 换成动态 primary；
 * - [MaterialTheme] 的 colorScheme 同步覆盖中性色，让复用屏（模型 / 设置）自动吃到同一套配色；
 * - typography 用 [V8Type] 覆盖各档。
 */
@Composable
fun V8Theme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val base = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else {
        if (darkTheme) darkColorScheme() else lightColorScheme()
    }
    val scheme = base.withV8Neutrals(darkTheme)
    val baseColors = if (darkTheme) V8DarkColors else V8LightColors
    val colors = baseColors.copy(
        accent = scheme.primary,
        onAccent = scheme.onPrimary,
        accentSubtle = scheme.primaryContainer,
    )
    CompositionLocalProvider(LocalV8Colors provides colors) {
        MaterialTheme(
            colorScheme = scheme,
            typography = V8Typography,
            content = content,
        )
    }
}
