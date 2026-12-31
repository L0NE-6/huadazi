package dev.echoreply.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * EchoReply UI v4 组件库：干净留白 + 纯白圆角卡片 + 大标题（参照 LSPosed / KernelSU 浅色界面）。
 * 所有颜色取 MaterialTheme.colorScheme.*（除透明底），不写死色值。
 */

/** 页面页眉：小灰 eyebrow + 30sp Bold 大标题 + 可选副标题，直接印在页面底色上。 */
@Composable
fun EchoPageHeader(eyebrow: String, title: String, subtitle: String? = null) {
    val scheme = MaterialTheme.colorScheme
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(text = eyebrow, style = EchoType.eyebrow, color = scheme.onSurfaceVariant)
        Spacer(Modifier.height(4.dp))
        Text(text = title, style = EchoType.display, color = scheme.onSurface)
        if (!subtitle.isNullOrBlank()) {
            Spacer(Modifier.height(4.dp))
            Text(text = subtitle, style = EchoType.small, color = scheme.onSurfaceVariant)
        }
    }
}

/**
 * 分组标签：卡片上方的小灰字（13sp / onSurfaceVariant）。
 * 自带 18dp 上间距 + 8dp 下间距，直接放在卡片前即可。
 */
@Composable
fun EchoSectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        modifier = modifier.padding(top = 18.dp, bottom = 8.dp),
        style = EchoType.sectionLabel,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/**
 * 卡片：纯白圆角 20dp、无描边、极轻阴影（0.5dp）。
 * `glass` 参数仅为兼容旧调用保留，v4 已忽略（不再使用玻璃卡片）。
 * onClick 非空时整张卡可点（点击区域覆盖 16dp 内边距）。
 */
@Suppress("UNUSED_PARAMETER")
@Composable
fun EchoCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    glass: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(20.dp)
    val columnModifier = Modifier
        .fillMaxWidth()
        .then(if (onClick != null) Modifier.clip(shape).clickable(onClick = onClick) else Modifier)
        .padding(16.dp)
    Surface(
        modifier = modifier,
        shape = shape,
        color = scheme.surface,
        tonalElevation = 0.dp,
        shadowElevation = 0.5.dp,
    ) {
        Column(modifier = columnModifier, content = content)
    }
}

/**
 * 列表行骨架：图标（22dp）→ 标题(16sp) + 副标题(13sp 灰) → 尾部内容。
 * 高度至少 [minHeight]（默认 52dp），上下内边距 10dp；onClick 非空时整行可点。
 */
@Composable
private fun EchoRowShell(
    icon: ImageVector?,
    title: String,
    subtitle: String?,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    minHeight: Dp = 52.dp,
    trailing: @Composable () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) {
                    Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onClick)
                } else {
                    Modifier
                }
            )
            .heightIn(min = minHeight)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = scheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp),
            )
            Spacer(Modifier.width(14.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = EchoType.title.copy(fontWeight = FontWeight.Normal),
                color = scheme.onSurface,
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = EchoType.small,
                    color = scheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        trailing()
    }
}

/**
 * 列表行：图标（可选）+ 标题 + 副标题 + 尾部（值 / 箭头 `›`）。
 * 同一张卡片里的多行之间可用 [EchoDivider] 分隔。
 */
@Composable
fun EchoRow(
    icon: ImageVector? = null,
    title: String,
    subtitle: String? = null,
    value: String? = null,
    showChevron: Boolean = false,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    EchoRowShell(
        icon = icon,
        title = title,
        subtitle = subtitle,
        onClick = onClick,
        modifier = modifier,
    ) {
        if (!value.isNullOrBlank()) {
            Text(
                text = value,
                style = EchoType.small,
                color = scheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (showChevron) {
            if (!value.isNullOrBlank()) {
                Spacer(Modifier.width(6.dp))
            }
            Text(
                text = "›",
                style = EchoType.headline,
                color = scheme.onSurfaceVariant,
            )
        }
    }
}

/** 胶囊选项：选中 primary 底 + onPrimary 字；未选透明底 + outlineVariant 描边 + onSurfaceVariant 字。 */
@Composable
fun EchoPill(text: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(999.dp)
    Surface(
        modifier = modifier
            .clip(shape)
            .clickable(onClick = onClick),
        shape = shape,
        color = if (selected) scheme.primary else Color.Transparent,
        contentColor = if (selected) scheme.onPrimary else scheme.onSurfaceVariant,
        border = if (selected) null else BorderStroke(1.dp, scheme.outlineVariant),
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            style = EchoType.small,
            maxLines = 1,
        )
    }
}

/** 可折叠卡片：标题行（16sp 标题 + 13sp caption + 右侧 －/＋）可点，展开后展示 content。 */
@Composable
fun EchoSection(
    title: String,
    caption: String = "",
    defaultExpanded: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    var expanded by remember { mutableStateOf(defaultExpanded) }
    EchoCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .clickable { expanded = !expanded }
                .padding(vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, style = EchoType.title, color = scheme.onSurface)
                if (caption.isNotBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(text = caption, style = EchoType.small, color = scheme.onSurfaceVariant)
                }
            }
            Spacer(Modifier.width(12.dp))
            Text(
                text = if (expanded) "－" else "＋",
                style = EchoType.title,
                color = scheme.onSurfaceVariant,
            )
        }
        if (expanded) {
            Spacer(Modifier.height(8.dp))
            content()
        }
    }
}

/** 大数字统计：数值（30sp Bold / compact 用 22sp）在上，13sp 说明文字在下。 */
@Composable
fun EchoStat(value: String, label: String, modifier: Modifier = Modifier, compact: Boolean = false) {
    val scheme = MaterialTheme.colorScheme
    Column(modifier = modifier) {
        Text(
            text = value,
            style = if (compact) EchoType.headline else EchoType.display,
            color = scheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(2.dp))
        Text(text = label, style = EchoType.small, color = scheme.onSurfaceVariant)
    }
}

/** 开关行：与 [EchoRow] 同结构（无图标），右侧 M3 Switch，行高 56dp。 */
@Composable
fun EchoSwitchRow(title: String, subtitle: String? = null, checked: Boolean, onChange: (Boolean) -> Unit) {
    EchoRowShell(
        icon = null,
        title = title,
        subtitle = subtitle,
        onClick = null,
        minHeight = 56.dp,
    ) {
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

/** 小按钮：primary=true 为 primary 实心按钮，否则为描边按钮。 */
@Composable
fun EchoSmallButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, primary: Boolean = false) {
    val scheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(14.dp)
    val contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
    if (primary) {
        Button(
            onClick = onClick,
            modifier = modifier,
            shape = shape,
            colors = ButtonDefaults.buttonColors(
                containerColor = scheme.primary,
                contentColor = scheme.onPrimary,
            ),
            contentPadding = contentPadding,
        ) {
            Text(text = text, style = EchoType.small, maxLines = 1)
        }
    } else {
        OutlinedButton(
            onClick = onClick,
            modifier = modifier,
            shape = shape,
            border = BorderStroke(1.dp, scheme.outlineVariant),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = scheme.onSurface),
            contentPadding = contentPadding,
        ) {
            Text(text = text, style = EchoType.small, maxLines = 1)
        }
    }
}

/** 1px 分隔线：同卡内行与行之间使用（outlineVariant）。 */
@Composable
fun EchoDivider() {
    HorizontalDivider(
        modifier = Modifier.fillMaxWidth(),
        thickness = 1.dp,
        color = MaterialTheme.colorScheme.outlineVariant,
    )
}

/** 统一输入框：14dp 圆角，聚焦 primary 描边，未聚焦 outline 描边。 */
@Composable
fun EchoTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true,
    placeholder: String? = null,
    minLines: Int = 1,
    supportingText: String? = null,
) {
    val scheme = MaterialTheme.colorScheme
    val hint = placeholder
    val support = supportingText
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        label = { Text(text = label) },
        placeholder = if (hint != null) {
            { Text(text = hint) }
        } else {
            null
        },
        supportingText = if (support != null) {
            { Text(text = support) }
        } else {
            null
        },
        singleLine = singleLine,
        minLines = minLines,
        textStyle = EchoType.body,
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = scheme.primary,
            unfocusedBorderColor = scheme.outline,
            focusedLabelColor = scheme.primary,
            unfocusedLabelColor = scheme.onSurfaceVariant,
            cursorColor = scheme.primary,
        ),
    )
}
