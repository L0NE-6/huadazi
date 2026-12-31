package dev.echoreply.app.ui.v7a

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** 标签栏条目：图标 + 文案（只用 core 图标）。 */
data class V7ATabItem(val label: String, val icon: ImageVector)

/**
 * iOS 大标题：34sp Bold + 可选副标题（15sp，次要色）。
 * [titleModifier] 留给共享元素（行标题 ↔ 详情大标题）使用。
 */
@Composable
fun V7ALargeTitle(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
    titleModifier: Modifier = Modifier,
) {
    val colors = LocalV7AColors.current
    Column(modifier = modifier) {
        Text(
            text = title,
            style = V7ATextStyles.LargeTitle,
            color = colors.onSurface,
            modifier = titleModifier,
        )
        if (!subtitle.isNullOrBlank()) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = V7ATextStyles.Subhead,
                color = colors.onSurfaceVariant,
            )
        }
    }
}

/** iOS 分组列表的白色内嵌卡片：圆角 12dp，行与行之间用 0.5dp 分隔线。 */
@Composable
fun V7AInsetCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = LocalV7AColors.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(colors.surface),
        content = content,
    )
}

/** iOS 列表分隔线：从文字起始位置缩进，0.5dp 细线。 */
@Composable
fun V7ADivider(
    modifier: Modifier = Modifier,
    inset: Dp = 58.dp,
) {
    val colors = LocalV7AColors.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = inset)
            .height(0.5.dp)
            .background(colors.separator),
    )
}

/** 分组标题：13sp 次要色，卡片上方的小标题。 */
@Composable
fun V7ASectionHeader(
    text: String,
    modifier: Modifier = Modifier,
) {
    val colors = LocalV7AColors.current
    Text(
        text = text,
        style = V7ATextStyles.Footnote,
        color = colors.onSurfaceVariant,
        modifier = modifier.padding(start = 16.dp, end = 16.dp, top = 18.dp, bottom = 8.dp),
    )
}

/** iOS 设置风格的图标方块：圆角 ≈ 28% 边长，底色是图标色的 14% 淡染。 */
@Composable
fun V7AIconTile(
    icon: ImageVector,
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 30.dp,
    iconSize: Dp = 18.dp,
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(size * 0.28f))
            .background(tint.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(iconSize),
        )
    }
}

/**
 * iOS 列表行：图标方块 + 标题（17sp）+ 副标题（15sp 次要色）+ 尾部箭头 / 自定义尾部。
 *
 * - [modifier] 作用在行本体（不含分隔线），可直接挂 `v7aSharedBounds`（Card 连续性）；
 * - [titleModifier] 作用在标题文字上，挂 `v7aSharedElement`（Navigation 连续性）；
 * - [iconModifier] 作用在图标方块上，挂 `v7aSharedElement`（图标原地放大）。
 */
@Composable
fun V7AListRow(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    tint: Color? = null,
    trailing: (@Composable () -> Unit)? = null,
    showChevron: Boolean = true,
    showDivider: Boolean = true,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    titleModifier: Modifier = Modifier,
    iconModifier: Modifier = Modifier,
    titleStyle: TextStyle = V7ATextStyles.Headline,
    titleMaxLines: Int = 1,
) {
    val colors = LocalV7AColors.current
    val iconTint = tint ?: colors.primary
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = modifier
                .fillMaxWidth()
                .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
                .padding(horizontal = 16.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            V7AIconTile(
                icon = icon,
                tint = iconTint,
                modifier = iconModifier,
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = titleStyle,
                    color = colors.onSurface,
                    maxLines = titleMaxLines,
                    overflow = TextOverflow.Ellipsis,
                    modifier = titleModifier,
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = V7ATextStyles.Subhead,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            when {
                trailing != null -> trailing()
                showChevron -> Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = colors.onSurfaceVariant.copy(alpha = 0.45f),
                    modifier = Modifier.size(20.dp),
                )
            }
        }
        if (showDivider) V7ADivider()
    }
}

/**
 * iOS 分段控件：选中胶囊先伸展、再落位（[V7AStretchCapsule]）。
 * 胶囊底色浅色白 / 深色 #636366，文字颜色走 `animateColorAsState`。
 */
@Composable
fun V7ASegmented(
    options: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalV7AColors.current
    Box(
        modifier = modifier
            .height(36.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(colors.fill)
            .padding(2.dp),
    ) {
        V7AStretchCapsule(
            selectedIndex = selected,
            itemCount = options.size,
            modifier = Modifier.matchParentSize(),
            color = colors.segmentedPill,
            shape = RoundedCornerShape(8.dp),
        )
        Row(
            modifier = Modifier
                .fillMaxSize()
                .selectableGroup(),
        ) {
            options.forEachIndexed { index, label ->
                val isSelected = index == selected
                val textColor by animateColorAsState(
                    targetValue = if (isSelected) colors.onSurface else colors.onSurfaceVariant,
                    animationSpec = tween(durationMillis = 200, easing = V7AMotion.EaseQuick),
                    label = "v7a-seg-text",
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(8.dp))
                        .selectable(
                            selected = isSelected,
                            onClick = { onSelect(index) },
                            role = Role.Tab,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label,
                        fontSize = 13.sp,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                        color = textColor,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

/**
 * iOS 底部标签栏：4 个等宽标签，选中胶囊先伸展再落位（[V7AStretchCapsule]）。
 * 顶部 0.5dp 细线，背景延伸到系统导航栏区域。
 */
@Composable
fun V7ATabBar(
    items: List<V7ATabItem>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalV7AColors.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.chrome)
            .navigationBarsPadding(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(0.5.dp)
                .background(colors.separator),
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .padding(horizontal = 6.dp, vertical = 5.dp),
        ) {
            V7AStretchCapsule(
                selectedIndex = selected,
                itemCount = items.size,
                modifier = Modifier.matchParentSize(),
                color = colors.primary.copy(alpha = 0.12f),
                shape = RoundedCornerShape(18.dp),
            )
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .selectableGroup(),
            ) {
                items.forEachIndexed { index, item ->
                    val isSelected = index == selected
                    val tint by animateColorAsState(
                        targetValue = if (isSelected) colors.primary else colors.onSurfaceVariant,
                        animationSpec = tween(durationMillis = 220, easing = V7AMotion.EaseQuick),
                        label = "v7a-tab-tint",
                    )
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(18.dp))
                            .selectable(
                                selected = isSelected,
                                onClick = { onSelect(index) },
                                role = Role.Tab,
                            ),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = item.label,
                            tint = tint,
                            modifier = Modifier.size(23.dp),
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = item.label,
                            fontSize = 10.sp,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            color = tint,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

/** iOS 按钮：primary = 填充蓝底白字；否则 12% 蓝淡染底 + 蓝字。圆角 14dp、高 50dp。 */
@Composable
fun V7AButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    primary: Boolean = true,
) {
    val colors = LocalV7AColors.current
    val background = if (primary) colors.primary else colors.primary.copy(alpha = 0.12f)
    val foreground = if (primary) Color(0xFFFFFFFF) else colors.primary
    Box(
        modifier = modifier
            .height(50.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(background)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = V7ATextStyles.Button,
            color = foreground,
        )
    }
}

/**
 * iOS 返回按钮：`‹ 总览`。箭头 + 文案，文案上可挂共享元素（列表页顶栏标题 → 返回按钮文字）。
 */
@Composable
fun V7ABackButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    labelModifier: Modifier = Modifier,
) {
    val colors = LocalV7AColors.current
    Row(
        modifier = modifier
            .height(44.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(start = 4.dp, end = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
            contentDescription = null,
            tint = colors.primary,
            modifier = Modifier.size(26.dp),
        )
        Text(
            text = label,
            style = V7ATextStyles.Headline,
            color = colors.primary,
            maxLines = 1,
            modifier = labelModifier,
        )
    }
}

/**
 * iOS 搜索框：未激活时是可点击的占位胶囊，激活后是真实输入框。
 * 两个位置（内容区 / 顶栏）用同一个 sharedBounds key 衔接（Search 连续性）。
 */
@Composable
fun V7ASearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "搜索连续性场景",
    active: Boolean = false,
    onActivate: () -> Unit = {},
    focusRequester: FocusRequester? = null,
) {
    val colors = LocalV7AColors.current
    Row(
        modifier = modifier
            .height(36.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(colors.fill)
            .then(if (!active) Modifier.clickable(onClick = onActivate) else Modifier)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Default.Search,
            contentDescription = null,
            tint = colors.onSurfaceVariant,
            modifier = Modifier.size(17.dp),
        )
        Spacer(Modifier.width(6.dp))
        Box(
            modifier = Modifier.weight(1f),
            contentAlignment = Alignment.CenterStart,
        ) {
            if (active) {
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = V7ATextStyles.Body.copy(fontSize = 16.sp, color = colors.onSurface),
                    cursorBrush = SolidColor(colors.primary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(
                            if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier,
                        ),
                    decorationBox = { innerTextField ->
                        Box(contentAlignment = Alignment.CenterStart) {
                            if (query.isEmpty()) {
                                Text(
                                    text = placeholder,
                                    style = V7ATextStyles.Body.copy(fontSize = 16.sp),
                                    color = colors.onSurfaceVariant,
                                    maxLines = 1,
                                )
                            }
                            innerTextField()
                        }
                    },
                )
            } else {
                Text(
                    text = placeholder,
                    style = V7ATextStyles.Body.copy(fontSize = 16.sp),
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (active && query.isNotEmpty()) {
            Spacer(Modifier.width(4.dp))
            Box(
                modifier = Modifier
                    .size(18.dp)
                    .clip(CircleShape)
                    .clickable { onQueryChange("") },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "清空",
                    tint = colors.onSurfaceVariant,
                    modifier = Modifier.size(14.dp),
                )
            }
        }
    }
}
