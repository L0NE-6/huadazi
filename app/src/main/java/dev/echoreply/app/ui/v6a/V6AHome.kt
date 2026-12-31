package dev.echoreply.app.ui.v6a

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.echoreply.app.EchoRepo
import dev.echoreply.core.config.EchoConfig
import dev.echoreply.core.data.EchoStore
import dev.echoreply.core.prompt.StylePresets

/**
 * v6a 拟物质感版 · 总览。
 *
 * 结构：大标题 → 今日回复数字卡 → 拟物按钮演示区（主/次/禁用）→ 状态卡（已就绪 / 未配置模型）
 * → 快捷入口 → 开关材质演示 → 版本 1.6.0。整页包在 [V6ATapHaloBox] 里，点击空白处
 * 触发冲击波光晕（签名效果）。安全区由 [V6ARoot] 统一处理。
 */
@Suppress("UNUSED_PARAMETER")
@Composable
fun V6AHome(config: EchoConfig, repo: EchoRepo, onNavigate: (Int) -> Unit) {
    val ctx = LocalContext.current
    val t = LocalV6ATokens.current
    val usage = remember(config.updatedAt) { EchoStore(ctx).usageToday() }

    val keyReady = config.model.key.isNotBlank()
    val modelReady = keyReady &&
        config.model.name.isNotBlank() &&
        config.model.endpoint.isNotBlank()
    val styleLabel = StylePresets.byId(config.reply.style).label
    val scopeText = buildList {
        if (config.reply.scope.privateChat) add("私聊")
        if (config.reply.scope.groupChat) add("群聊")
        if (config.reply.scope.official) add("公众号")
    }.joinToString(" · ").ifBlank { "未设置" }
    var demoChecked by remember { mutableStateOf(true) }

    V6ATapHaloBox(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 28.dp),
        ) {
            // —— 大标题 ——
            Text(
                text = "话搭子",
                color = t.textTertiary,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.4.sp,
                lineHeight = 14.sp,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "话搭子",
                color = t.text,
                fontSize = 34.sp,
                fontWeight = FontWeight.Bold,
                lineHeight = 40.sp,
                letterSpacing = (-0.4).sp,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "本地优先 · BYOK · 开源 · 拟物质感 v6a",
                color = t.textSecondary,
                fontSize = 13.sp,
                lineHeight = 18.sp,
            )
            Spacer(Modifier.height(20.dp))

            // —— 今日回复数字卡 ——
            V6ACard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "今日回复",
                            color = t.textSecondary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            lineHeight = 18.sp,
                        )
                        Spacer(Modifier.height(2.dp))
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                text = usage.toString(),
                                color = t.text,
                                fontSize = 46.sp,
                                fontWeight = FontWeight.Bold,
                                lineHeight = 50.sp,
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "次",
                                color = t.textSecondary,
                                fontSize = 14.sp,
                                modifier = Modifier.padding(bottom = 9.dp),
                            )
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "本机统计 · 只保留最近 7 天",
                            color = t.textTertiary,
                            fontSize = 12.sp,
                            lineHeight = 16.sp,
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    V6APill(text = if (modelReady) "已就绪" else "未配置模型", selected = modelReady)
                }
            }
            Spacer(Modifier.height(16.dp))

            // —— 拟物按钮演示区 ——
            V6ASectionLabel("按键手感")
            V6ACard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "光源固定在正上方：顶部高光、底部暗线、按下 1.5dp 位移与内阴影同步变化。",
                    color = t.textSecondary,
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                )
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    V6AButton(
                        text = "去试答",
                        onClick = { onNavigate(1) },
                        modifier = Modifier.weight(1f),
                        primary = true,
                    )
                    V6AButton(
                        text = "配置模型",
                        onClick = { onNavigate(2) },
                        modifier = Modifier.weight(1f),
                        primary = false,
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    V6AButton(
                        text = "禁用状态",
                        onClick = {},
                        modifier = Modifier.weight(1f),
                        primary = false,
                        enabled = false,
                    )
                    Spacer(Modifier.width(10.dp))
                    V6APill(text = "1.6.0", selected = false)
                }
            }
            Spacer(Modifier.height(16.dp))

            // —— 状态卡 ——
            V6ASectionLabel("运行状态")
            V6ACard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    V6AStatusTile(ready = modelReady)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (modelReady) "已就绪" else "未配置模型",
                            color = t.text,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            lineHeight = 22.sp,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = if (modelReady) {
                                "模型 ${config.model.name} · 语气 $styleLabel"
                            } else {
                                "到「模型」页填写接口与 Key"
                            },
                            color = t.textSecondary,
                            fontSize = 12.sp,
                            lineHeight = 17.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    V6APill(text = if (modelReady) "在线" else "待配置", selected = modelReady)
                }
                Spacer(Modifier.height(10.dp))
                HorizontalDivider(color = t.divider, thickness = 1.dp)
                Spacer(Modifier.height(6.dp))
                V6AInfoRow(label = "模型", value = config.model.name.ifBlank { "未设置" })
                V6AInfoRow(label = "语气", value = styleLabel)
                V6AInfoRow(label = "生效范围", value = scopeText)
                V6AInfoRow(label = "自动发送", value = if (config.reply.autoSend) "开" else "关")
                V6AInfoRow(label = "今日回复", value = "$usage 次")
            }
            Spacer(Modifier.height(16.dp))

            // —— 快捷入口 ——
            V6ASectionLabel("快捷入口")
            V6ACard(modifier = Modifier.fillMaxWidth()) {
                V6AEntryRow(
                    icon = Icons.Default.Edit,
                    title = "去试答",
                    subtitle = "用当前配置生成候选回复",
                    onClick = { onNavigate(1) },
                )
                V6ADivider()
                V6AEntryRow(
                    icon = Icons.Default.Star,
                    title = "配置模型",
                    subtitle = "接口、Key 与采样参数",
                    onClick = { onNavigate(2) },
                )
                V6ADivider()
                V6AEntryRow(
                    icon = Icons.Default.Settings,
                    title = "打开设置",
                    subtitle = "人设、语气与生效范围",
                    onClick = { onNavigate(3) },
                )
            }
            Spacer(Modifier.height(16.dp))

            // —— 开关材质演示 ——
            V6ASectionLabel("交互预览")
            V6ACard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "拟物开关（演示）",
                            color = t.text,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            lineHeight = 20.sp,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "凹槽轨道 + 凸起旋钮，仅作材质演示",
                            color = t.textSecondary,
                            fontSize = 12.sp,
                            lineHeight = 16.sp,
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    V6AToggle(
                        checked = demoChecked,
                        onCheckedChange = { demoChecked = it },
                    )
                }
            }

            // —— 版本 ——
            Spacer(Modifier.height(18.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                V6APill(text = "版本 1.6.0", selected = false)
                Spacer(Modifier.width(8.dp))
                V6APill(text = "拟物质感 · v6a", selected = false)
            }
        }
    }
}

/** 小节标题：12sp 大写感标签，左侧留 4dp 与卡片内文字对齐。 */
@Composable
private fun V6ASectionLabel(text: String) {
    val t = LocalV6ATokens.current
    Text(
        text = text,
        color = t.textTertiary,
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 1.sp,
        lineHeight = 16.sp,
        modifier = Modifier.padding(start = 4.dp, bottom = 8.dp),
    )
}

/** 状态图标块：成功 / 警示两套柔和底色，带顶部高光与 1px rim。 */
@Composable
private fun V6AStatusTile(ready: Boolean) {
    val t = LocalV6ATokens.current
    val shape = RoundedCornerShape(12.dp)
    val base = if (ready) t.successSoft else t.warningSoft
    val tint = if (ready) t.success else t.warning
    val sheen = if (t.dark) 0.10f else 0.35f
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(shape)
            .background(Brush.verticalGradient(listOf(base, lerp(base, Color.Black, 0.06f))))
            .drawBehind {
                val inset = 0.5.dp.toPx()
                drawRect(
                    brush = Brush.verticalGradient(
                        0f to Color.White.copy(alpha = sheen),
                        0.5f to Color.Transparent,
                    ),
                    size = size,
                )
                drawRoundRect(
                    color = t.cardRim,
                    topLeft = Offset(inset, inset),
                    size = Size(size.width - inset * 2f, size.height - inset * 2f),
                    cornerRadius = CornerRadius(12.dp.toPx() - inset, 12.dp.toPx() - inset),
                    style = Stroke(width = 1.dp.toPx()),
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = if (ready) Icons.Default.Check else Icons.Default.Warning,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(22.dp),
        )
    }
}

/** 信息行：左标签（次文字）右值（主文字），行高 26dp 左右。 */
@Composable
private fun V6AInfoRow(label: String, value: String) {
    val t = LocalV6ATokens.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            color = t.textSecondary,
            fontSize = 13.sp,
            lineHeight = 18.sp,
        )
        Spacer(Modifier.weight(1f))
        Text(
            text = value,
            color = t.text,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            lineHeight = 18.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** 快捷入口行：左侧小按键图标块 + 标题/副标题 + 右侧箭头；按下浮出凹槽底色（Ghost 的按下态）。 */
@Composable
private fun V6AEntryRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    val t = LocalV6ATokens.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val shape = RoundedCornerShape(12.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (pressed) t.well else Color.Transparent)
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick,
            )
            .padding(horizontal = 8.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        V6AIconKey(icon = icon, tint = t.textSecondary)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = t.text,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                lineHeight = 20.sp,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                color = t.textSecondary,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(8.dp))
        Text(
            text = "›",
            color = t.textTertiary,
            fontSize = 20.sp,
            fontWeight = FontWeight.Medium,
            lineHeight = 22.sp,
        )
    }
}

/** 36dp 小按键图标块：与拟物按键同一套五层材质，仅缩小尺寸。 */
@Composable
private fun V6AIconKey(icon: ImageVector, tint: Color) {
    val t = LocalV6ATokens.current
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier = Modifier
            .size(36.dp)
            .shadow(
                elevation = 1.5.dp,
                shape = shape,
                clip = false,
                ambientColor = t.keyAmbientShadow,
                spotColor = t.keyAmbientShadow,
            )
            .clip(shape)
            .background(Brush.verticalGradient(listOf(t.keyTop, t.keyBottom)))
            .drawBehind {
                val inset = 0.5.dp.toPx()
                drawRect(
                    brush = Brush.verticalGradient(
                        0f to t.keyHighlight.copy(alpha = t.keyHighlight.alpha * 0.6f),
                        0.5f to Color.Transparent,
                    ),
                    size = size,
                )
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(t.keyRim, t.keyRimLow)),
                    topLeft = Offset(inset, inset),
                    size = Size(size.width - inset * 2f, size.height - inset * 2f),
                    cornerRadius = CornerRadius(12.dp.toPx() - inset, 12.dp.toPx() - inset),
                    style = Stroke(width = 1.dp.toPx()),
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(18.dp),
        )
    }
}

/** 卡片内分隔线。 */
@Composable
private fun V6ADivider() {
    val t = LocalV6ATokens.current
    HorizontalDivider(
        modifier = Modifier.padding(vertical = 2.dp),
        thickness = 1.dp,
        color = t.divider,
    )
}
