package dev.echoreply.app.ui.ds

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * v5 设计系统版 · 文本样式令牌（不含颜色，颜色由调用处从 [LocalDsColors] 取）。
 * 与 [DsTypography] 共用同一组字号，保证 Material 组件与自绘组件一致。
 */
object DsType {
    /** 页标题：28sp Bold。 */
    val pageTitle: TextStyle = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
    )

    /** 小标题 / 卡片标题 / 横幅标题：16sp SemiBold。 */
    val title: TextStyle = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
    )

    /** 正文：14sp。 */
    val body: TextStyle = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    )

    /** 按钮 / 标签：12sp Medium。 */
    val label: TextStyle = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
    )

    /** 辅助文字：13sp。 */
    val small: TextStyle = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp,
    )
}

/** Fluent 按钮层级：Primary 实心强调 / Secondary 中性描边 / Subtle 文本 / Danger 危险操作。 */
enum class DsButtonKind { Primary, Secondary, Subtle, Danger }

/** 语义色调：状态横幅的四种语气。 */
enum class DsTone { Accent, Success, Warning, Danger }

/**
 * 全站唯一按钮组件（Fluent 优先级）：
 * Primary 用 accent 实心高亮核心操作；Secondary 中性描边；Subtle 文本按钮；Danger 危险操作。
 */
@Composable
fun DsButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    kind: DsButtonKind = DsButtonKind.Primary,
    enabled: Boolean = true,
    icon: ImageVector? = null,
) {
    val c = LocalDsColors.current
    val shape = RoundedCornerShape(8.dp)
    val contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
    val content: @Composable () -> Unit = {
        if (icon != null) {
            Icon(icon, null, Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
        }
        Text(text, style = DsType.label)
    }
    when (kind) {
        DsButtonKind.Primary -> Button(
            onClick = onClick,
            modifier = modifier,
            enabled = enabled,
            shape = shape,
            colors = ButtonDefaults.buttonColors(
                containerColor = c.accent,
                contentColor = c.onAccent,
            ),
            contentPadding = contentPadding,
        ) { content() }

        DsButtonKind.Secondary -> OutlinedButton(
            onClick = onClick,
            modifier = modifier,
            enabled = enabled,
            shape = shape,
            border = BorderStroke(1.dp, c.borderStrong),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = c.text),
            contentPadding = contentPadding,
        ) { content() }

        DsButtonKind.Subtle -> TextButton(
            onClick = onClick,
            modifier = modifier,
            enabled = enabled,
            shape = shape,
            colors = ButtonDefaults.textButtonColors(contentColor = c.accent),
        ) { content() }

        DsButtonKind.Danger -> Button(
            onClick = onClick,
            modifier = modifier,
            enabled = enabled,
            shape = shape,
            colors = ButtonDefaults.buttonColors(
                containerColor = c.danger,
                contentColor = c.onDanger,
            ),
            contentPadding = contentPadding,
        ) { content() }
    }
}

/** Carbon / Atlassian 风卡片：8dp 圆角 + 1px 边框，无阴影。 */
@Composable
fun DsCard(
    modifier: Modifier = Modifier,
    padding: Dp = 16.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val c = LocalDsColors.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = c.surface,
        contentColor = c.text,
        border = BorderStroke(1.dp, c.border),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(padding),
            content = content,
        )
    }
}

/** 页标题：28sp Bold + 可选 13sp 副标题。 */
@Composable
fun DsPageTitle(title: String, subtitle: String? = null) {
    val c = LocalDsColors.current
    Column {
        Text(text = title, style = DsType.pageTitle, color = c.text)
        if (subtitle != null) {
            Spacer(Modifier.height(4.dp))
            Text(text = subtitle, style = DsType.small, color = c.textSecondary)
        }
    }
}

/** 分组小标题：13sp / textSecondary，上 18dp 下 8dp。 */
@Composable
fun DsSectionTitle(text: String) {
    val c = LocalDsColors.current
    Text(
        text = text,
        style = DsType.small,
        color = c.textSecondary,
        modifier = Modifier.padding(top = 18.dp, bottom = 8.dp),
    )
}

/**
 * 状态横幅：按 [tone] 取语义底色 / 描边 / 前景色，可选左侧 24dp 图标。
 * 深浅色下前景色与底色对比度均 ≥ 4.5:1。
 */
@Composable
fun DsStatusBanner(
    title: String,
    subtitle: String,
    tone: DsTone = DsTone.Accent,
    icon: ImageVector? = null,
    modifier: Modifier = Modifier,
) {
    val c = LocalDsColors.current
    val bg: Color
    val border: Color
    val fg: Color
    when (tone) {
        DsTone.Accent -> {
            bg = c.accentSubtle
            border = c.accent
            fg = c.accent
        }

        DsTone.Success -> {
            bg = c.successBg
            border = c.success
            fg = c.success
        }

        DsTone.Warning -> {
            bg = c.warningBg
            border = c.warning
            fg = c.warning
        }

        DsTone.Danger -> {
            bg = c.dangerBg
            border = c.dangerBorder
            fg = c.danger
        }
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = bg,
        contentColor = fg,
        border = BorderStroke(1.dp, border),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = fg,
                    modifier = Modifier.size(24.dp),
                )
                Spacer(Modifier.width(12.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(text = title, style = DsType.title, color = fg)
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = DsType.small,
                    color = fg.copy(alpha = 0.85f),
                )
            }
        }
    }
}

/**
 * 错误提示条：dangerBg 底 + dangerBorder 描边 + danger 文字，深浅色都清晰；
 * 传入 [onRetry] 时右侧出现「重试」文本按钮。
 */
@Composable
fun DsErrorBanner(
    text: String,
    modifier: Modifier = Modifier,
    onRetry: (() -> Unit)? = null,
) {
    val c = LocalDsColors.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = c.dangerBg,
        contentColor = c.danger,
        border = BorderStroke(1.dp, c.dangerBorder),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Default.Warning,
                contentDescription = null,
                tint = c.danger,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = text,
                style = DsType.body,
                color = c.danger,
                modifier = Modifier.weight(1f),
            )
            if (onRetry != null) {
                TextButton(
                    onClick = onRetry,
                    colors = ButtonDefaults.textButtonColors(contentColor = c.danger),
                ) {
                    Text(text = "重试", style = DsType.label)
                }
            }
        }
    }
}

/** 复选框：选中用 accent / onAccent，未选中描边用 borderStrong。 */
@Composable
fun DsCheckbox(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = LocalDsColors.current
    Checkbox(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = modifier,
        colors = CheckboxDefaults.colors(
            checkedColor = c.accent,
            checkmarkColor = c.onAccent,
            uncheckedColor = c.borderStrong,
        ),
    )
}

/**
 * Ant Design 24 栅格响应式容器：
 * lg(≥992dp) 用 spanLg（默认 6 → 4 列）、md(≥768dp) 用 spanMd（默认 12 → 2 列）、
 * sm(≥576dp) 用 spanSm、xs 用 spanXs（默认 24 → 单列）；每行 = 24 / span 列等宽。
 */
@Composable
fun <T> DsGrid(
    items: List<T>,
    modifier: Modifier = Modifier,
    spanLg: Int = 6,
    spanMd: Int = 12,
    spanSm: Int = 24,
    spanXs: Int = 24,
    gutter: Dp = 12.dp,
    content: @Composable (T) -> Unit,
) {
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val width = maxWidth
        val span = when {
            width >= 992.dp -> spanLg
            width >= 768.dp -> spanMd
            width >= 576.dp -> spanSm
            else -> spanXs
        }
        val cols = (24 / span.coerceIn(1, 24)).coerceAtLeast(1)
        Column(verticalArrangement = Arrangement.spacedBy(gutter)) {
            items.chunked(cols).forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(gutter),
                ) {
                    row.forEach { item ->
                        Box(Modifier.weight(1f)) {
                            content(item)
                        }
                    }
                    repeat(cols - row.size) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}
