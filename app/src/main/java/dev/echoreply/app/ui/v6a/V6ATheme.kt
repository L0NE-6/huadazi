package dev.echoreply.app.ui.v6a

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
 * EchoReply · 回声 —— UI v6a「拟物质感（Tactile / Skeuomorphic）」材质令牌。
 *
 * 数值来自 vibedesign.tips/zh 的拟物按钮（001）、连续曲率圆角（004）、冲击波光环（013）、
 * 消息气泡材质（012）：光源固定在正上方，面 / 描边 / 顶高光 / 底暗线 / 双层投影五层结构，
 * 浅色与深色各一套。组件只引用 [V6ATokens] 的语义字段，不写死色值。
 */
@Immutable
data class V6ATokens(
    val dark: Boolean,
    // —— 页面与文字 ——
    val background: Color,
    val surface: Color,
    val surfaceRaised: Color,
    val well: Color,
    val text: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val divider: Color,
    // —— 强调与状态（克制使用，不参与主按钮）——
    val accent: Color,
    val accentSoft: Color,
    val onAccent: Color,
    val success: Color,
    val successSoft: Color,
    val warning: Color,
    val warningSoft: Color,
    // —— 浅色按键（Secondary / Tertiary 面）——
    val keyTop: Color,
    val keyBottom: Color,
    val keyHoverTop: Color,
    val keyHoverBottom: Color,
    val keyDownTop: Color,
    val keyDownBottom: Color,
    val keyRim: Color,
    val keyRimLow: Color,
    val keyHighlight: Color,
    val keyShade: Color,
    val keyPressedInset: Color,
    val keyRimLight: Color,
    val keyContactShadow: Color,
    val keyAmbientShadow: Color,
    // —— 墨键（Primary：浅色主题深灰、深色主题浅灰）——
    val inkTop: Color,
    val inkBottom: Color,
    val inkHoverTop: Color,
    val inkHoverBottom: Color,
    val inkDownTop: Color,
    val inkDownBottom: Color,
    val inkRim: Color,
    val inkRimLow: Color,
    val inkHighlight: Color,
    val inkShade: Color,
    val inkPressedInset: Color,
    val inkRimLight: Color,
    val inkContactShadow: Color,
    val inkAmbientShadow: Color,
    val inkText: Color,
    val inkLabelShadow: Color,
    // —— 卡片（1px rim + 柔阴影）——
    val cardTop: Color,
    val cardBottom: Color,
    val cardHighlight: Color,
    val cardShade: Color,
    val cardRim: Color,
    val cardRimLow: Color,
    val cardContactShadow: Color,
    val cardAmbientShadow: Color,
    // —— 凹槽（开关轨道 / 按下态）——
    val wellTop: Color,
    val wellBottom: Color,
    val wellInset: Color,
    val wellRim: Color,
    // —— 开关选中态与旋钮 ——
    val accentTop: Color,
    val accentBottom: Color,
    val knobTop: Color,
    val knobBottom: Color,
    val knobRim: Color,
    val knobShadow: Color,
)

/**
 * 浅色令牌：底 #E8E8EA、按键面中值≈#F2F2F4、文字 #19191B。
 * 主按钮（墨键）用中性近黑，强调色只留给状态与开关。
 */
val V6ALightTokens: V6ATokens = V6ATokens(
    dark = false,
    background = Color(0xFFE8E8EA),
    surface = Color(0xFFF2F2F4),
    surfaceRaised = Color(0xFFF8F8FA),
    well = Color(0xFFDEDEE2),
    text = Color(0xFF19191B),
    textSecondary = Color(0xFF5E5E65),
    textTertiary = Color(0xFF8A8A92),
    divider = Color(0xFFD5D5DA),
    accent = Color(0xFF3F5E7A),
    accentSoft = Color(0xFFD9E3EC),
    onAccent = Color(0xFFFFFFFF),
    success = Color(0xFF2E6B4F),
    successSoft = Color(0xFFD8E8DF),
    warning = Color(0xFF8A5A16),
    warningSoft = Color(0xFFF0E3CC),
    keyTop = Color(0xFFF9F9FA),
    keyBottom = Color(0xFFECECEF),
    keyHoverTop = Color(0xFFFFFFFF),
    keyHoverBottom = Color(0xFFF2F2F5),
    keyDownTop = Color(0xFFE8E8EB),
    keyDownBottom = Color(0xFFF0F0F3),
    keyRim = Color(0x24000000),
    keyRimLow = Color(0x38000000),
    keyHighlight = Color(0xD9FFFFFF),
    keyShade = Color(0x14000000),
    keyPressedInset = Color(0x29000000),
    keyRimLight = Color(0xE6FFFFFF),
    keyContactShadow = Color(0x17000000),
    keyAmbientShadow = Color(0x26000000),
    inkTop = Color(0xFF262629),
    inkBottom = Color(0xFF141416),
    inkHoverTop = Color(0xFF303034),
    inkHoverBottom = Color(0xFF1D1D20),
    inkDownTop = Color(0xFF0E0E10),
    inkDownBottom = Color(0xFF1A1A1D),
    inkRim = Color(0xFF08080A),
    inkRimLow = Color(0xFF000000),
    inkHighlight = Color(0x42FFFFFF),
    inkShade = Color(0x38000000),
    inkPressedInset = Color(0xA6000000),
    inkRimLight = Color(0x1FFFFFFF),
    inkContactShadow = Color(0x26000000),
    inkAmbientShadow = Color(0x47000000),
    inkText = Color(0xFFFFFFFF),
    inkLabelShadow = Color(0x4D000000),
    cardTop = Color(0xFFF6F6F8),
    cardBottom = Color(0xFFEDEDF0),
    cardHighlight = Color(0xE6FFFFFF),
    cardShade = Color(0x0D000000),
    cardRim = Color(0x1F000000),
    cardRimLow = Color(0x33000000),
    cardContactShadow = Color(0x12000000),
    cardAmbientShadow = Color(0x1F000000),
    wellTop = Color(0xFFD8D8DC),
    wellBottom = Color(0xFFE4E4E7),
    wellInset = Color(0x29000000),
    wellRim = Color(0x26000000),
    accentTop = Color(0xFF4A6C8B),
    accentBottom = Color(0xFF35516B),
    knobTop = Color(0xFFFFFFFF),
    knobBottom = Color(0xFFF0F0F3),
    knobRim = Color(0x26000000),
    knobShadow = Color(0x33000000),
)

/**
 * 深色令牌：底 #141416、按键面中值≈#262627、文字 #FFFFFF。
 * 墨键反相为浅灰面 + 深色文字（对应 tip 001 深色主题的 --ink-key-bg #dededf / #0b0b0b）。
 */
val V6ADarkTokens: V6ATokens = V6ATokens(
    dark = true,
    background = Color(0xFF141416),
    surface = Color(0xFF1E1E20),
    surfaceRaised = Color(0xFF262627),
    well = Color(0xFF0F0F11),
    text = Color(0xFFFFFFFF),
    textSecondary = Color(0xFFA8A8B0),
    textTertiary = Color(0xFF7C7C84),
    divider = Color(0xFF303036),
    accent = Color(0xFF9DBDD8),
    accentSoft = Color(0xFF26384A),
    onAccent = Color(0xFF0E1D2A),
    success = Color(0xFF7BC49B),
    successSoft = Color(0xFF1E3A2C),
    warning = Color(0xFFE0B25C),
    warningSoft = Color(0xFF3A2E17),
    keyTop = Color(0xFF2E2E30),
    keyBottom = Color(0xFF222224),
    keyHoverTop = Color(0xFF353538),
    keyHoverBottom = Color(0xFF2A2A2D),
    keyDownTop = Color(0xFF1B1B1D),
    keyDownBottom = Color(0xFF242427),
    keyRim = Color(0x99000000),
    keyRimLow = Color(0xD9000000),
    keyHighlight = Color(0x1AFFFFFF),
    keyShade = Color(0x33000000),
    keyPressedInset = Color(0x80000000),
    keyRimLight = Color(0x14FFFFFF),
    keyContactShadow = Color(0x73000000),
    keyAmbientShadow = Color(0x8C000000),
    inkTop = Color(0xFFF0F0F1),
    inkBottom = Color(0xFFD5D5D7),
    inkHoverTop = Color(0xFFF8F8F9),
    inkHoverBottom = Color(0xFFE1E1E3),
    inkDownTop = Color(0xFFCBCBCE),
    inkDownBottom = Color(0xFFD9D9DB),
    inkRim = Color(0xBF000000),
    inkRimLow = Color(0xE6000000),
    inkHighlight = Color(0xA6FFFFFF),
    inkShade = Color(0x14000000),
    inkPressedInset = Color(0x61000000),
    inkRimLight = Color(0x66FFFFFF),
    inkContactShadow = Color(0x66000000),
    inkAmbientShadow = Color(0x8C000000),
    inkText = Color(0xFF0B0B0B),
    inkLabelShadow = Color(0x73FFFFFF),
    cardTop = Color(0xFF232325),
    cardBottom = Color(0xFF1A1A1C),
    cardHighlight = Color(0x14FFFFFF),
    cardShade = Color(0x26000000),
    cardRim = Color(0x66000000),
    cardRimLow = Color(0x99000000),
    cardContactShadow = Color(0x4D000000),
    cardAmbientShadow = Color(0x73000000),
    wellTop = Color(0xFF0C0C0E),
    wellBottom = Color(0xFF161618),
    wellInset = Color(0x66000000),
    wellRim = Color(0x99000000),
    accentTop = Color(0xFFB0CEE6),
    accentBottom = Color(0xFF88A9C4),
    knobTop = Color(0xFF3C3C40),
    knobBottom = Color(0xFF2B2B2E),
    knobRim = Color(0x99000000),
    knobShadow = Color(0x80000000),
)

/** 当前主题的材质令牌；未包裹 [V6ATheme] 时回退到浅色。 */
val LocalV6ATokens = staticCompositionLocalOf { V6ALightTokens }

/** 浅色 M3 配色：中性灰体系，primary 用墨键色，强调色只做 tertiary。 */
private val V6ALightColorScheme: ColorScheme = lightColorScheme(
    primary = V6ALightTokens.inkBottom,
    onPrimary = V6ALightTokens.inkText,
    primaryContainer = Color(0xFFDCDCE0),
    onPrimaryContainer = V6ALightTokens.text,
    inversePrimary = Color(0xFFD6D6DB),
    secondary = Color(0xFF5E5E65),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE1E1E5),
    onSecondaryContainer = V6ALightTokens.text,
    tertiary = V6ALightTokens.accent,
    onTertiary = V6ALightTokens.onAccent,
    tertiaryContainer = V6ALightTokens.accentSoft,
    onTertiaryContainer = Color(0xFF16293A),
    background = V6ALightTokens.background,
    onBackground = V6ALightTokens.text,
    surface = V6ALightTokens.surface,
    onSurface = V6ALightTokens.text,
    surfaceVariant = Color(0xFFDEDEE2),
    onSurfaceVariant = V6ALightTokens.textSecondary,
    surfaceTint = V6ALightTokens.background,
    inverseSurface = Color(0xFF2A2A2D),
    inverseOnSurface = Color(0xFFF2F2F4),
    error = Color(0xFFB3261E),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFF9DEDC),
    onErrorContainer = Color(0xFF410E0B),
    outline = Color(0xFFB6B6BD),
    outlineVariant = V6ALightTokens.divider,
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFFFAFAFB),
    surfaceDim = Color(0xFFDADADE),
    surfaceContainerLowest = Color(0xFFFBFBFD),
    surfaceContainerLow = V6ALightTokens.surface,
    surfaceContainer = Color(0xFFEDEDEF),
    surfaceContainerHigh = Color(0xFFE5E5E8),
    surfaceContainerHighest = Color(0xFFDFDFE3),
)

/** 深色 M3 配色：近黑底，primary 用浅灰墨键色（深色主题下墨键反相）。 */
private val V6ADarkColorScheme: ColorScheme = darkColorScheme(
    primary = V6ADarkTokens.inkTop,
    onPrimary = V6ADarkTokens.inkText,
    primaryContainer = Color(0xFF2E2E32),
    onPrimaryContainer = Color(0xFFF0F0F2),
    inversePrimary = Color(0xFF262627),
    secondary = Color(0xFFB9B9C0),
    onSecondary = Color(0xFF1A1A1C),
    secondaryContainer = Color(0xFF2C2C30),
    onSecondaryContainer = Color(0xFFEDEDEF),
    tertiary = V6ADarkTokens.accent,
    onTertiary = V6ADarkTokens.onAccent,
    tertiaryContainer = V6ADarkTokens.accentSoft,
    onTertiaryContainer = Color(0xFFD6E7F5),
    background = V6ADarkTokens.background,
    onBackground = V6ADarkTokens.text,
    surface = V6ADarkTokens.surface,
    onSurface = V6ADarkTokens.text,
    surfaceVariant = Color(0xFF2F2F32),
    onSurfaceVariant = V6ADarkTokens.textSecondary,
    surfaceTint = V6ADarkTokens.background,
    inverseSurface = Color(0xFFECECEE),
    inverseOnSurface = Color(0xFF19191B),
    error = Color(0xFFF2B8B5),
    onError = Color(0xFF601410),
    errorContainer = Color(0xFF8C1D18),
    onErrorContainer = Color(0xFFF9DEDC),
    outline = Color(0xFF585860),
    outlineVariant = V6ADarkTokens.divider,
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFF323236),
    surfaceDim = Color(0xFF121214),
    surfaceContainerLowest = Color(0xFF0F0F11),
    surfaceContainerLow = Color(0xFF1A1A1C),
    surfaceContainer = V6ADarkTokens.surface,
    surfaceContainerHigh = V6ADarkTokens.surfaceRaised,
    surfaceContainerHighest = Color(0xFF313135),
)

/** v6a 字体：无衬线中性字体，标题加粗、正文 15sp、标签 11–12sp。 */
private val V6ATypography = Typography(
    displayLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 34.sp,
        lineHeight = 40.sp,
        letterSpacing = (-0.4).sp,
    ),
    displayMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.2).sp,
    ),
    displaySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
    ),
    headlineLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 21.sp,
        lineHeight = 27.sp,
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 24.sp,
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 17.sp,
        lineHeight = 22.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 20.sp,
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 18.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 18.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.4.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.4.sp,
    ),
)

/**
 * v6a 主题：把中性灰拟物体系注入 Material 3，同时通过 [LocalV6ATokens] 提供材质 token。
 * 复用的试答 / 模型 / 设置屏只读 `MaterialTheme.colorScheme.*`，会自动适配。
 */
@Composable
fun V6ATheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val tokens = if (darkTheme) V6ADarkTokens else V6ALightTokens
    val scheme = if (darkTheme) V6ADarkColorScheme else V6ALightColorScheme
    CompositionLocalProvider(LocalV6ATokens provides tokens) {
        MaterialTheme(
            colorScheme = scheme,
            typography = V6ATypography,
            content = content,
        )
    }
}
