package dev.echoreply.app.ui.v6b

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.echoreply.app.EchoRepo
import dev.echoreply.core.config.EchoConfig
import dev.echoreply.core.data.EchoStore
import dev.echoreply.core.prompt.StylePresets

/**
 * v6b 总览页：液态玻璃层次 + 景深 + 光。
 *
 * 结构（自上而下）：
 * 1. 页眉：大标题「EchoReply」+ 状态玻璃胶囊（已就绪 / 未配置模型）；
 * 2. 环卡玻璃卡：[V6BRingCard] 大数字（今日回复 = `EchoStore(ctx).usageToday()`）+ 状态说明；
 * 3. 三格玻璃卡：模型 / 语气 / 候选；
 * 4. 当前方案玻璃卡：人设 / 自动发送 / 生效范围；
 * 5. 玻璃按钮：去试答（主）/ 配置模型 / 打开设置；
 * 6. 页脚：版本 1.6.0。
 */
@Composable
fun V6BHome(config: EchoConfig, repo: EchoRepo, onNavigate: (Int) -> Unit) {
    val ctx = LocalContext.current
    val colors = LocalV6BColors.current
    val usage = remember { EchoStore(ctx).usageToday() }

    val ready = config.model.name.isNotBlank() && config.model.key.isNotBlank()
    val styleLabel = StylePresets.byId(config.reply.style).label
    val modelLabel = config.model.name.ifBlank { "未配置" }
    val scopeText = buildList {
        if (config.reply.scope.privateChat) add("私聊")
        if (config.reply.scope.groupChat) add("群聊")
        if (config.reply.scope.official) add("公众号")
    }.joinToString(" · ").ifBlank { "未设置" }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 28.dp),
    ) {
        // 1) 页眉：大标题 + 状态玻璃胶囊
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "话搭子",
                    style = V6BType.eyebrow,
                    color = colors.accent,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "话搭子",
                    style = V6BType.display,
                    color = colors.textPrimary,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "本地优先 · BYOK · 开源",
                    style = V6BType.small,
                    color = colors.textSecondary,
                )
            }
            Box(modifier = Modifier.padding(top = 4.dp)) {
                V6BStatusPill(ready = ready)
            }
        }

        Spacer(Modifier.height(18.dp))

        // 2) 环卡大数字（今日回复）+ 状态说明
        V6BGlassCard(
            modifier = Modifier.fillMaxWidth(),
            glow = colors.accent,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                V6BRingCard(
                    value = usage.toString(),
                    label = "今日回复",
                    size = 136.dp,
                )
                Spacer(Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "当前状态",
                        style = V6BType.label,
                        color = colors.textSecondary,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (ready) "已就绪" else "未配置模型",
                        style = V6BType.headline,
                        color = if (ready) colors.textPrimary else colors.warning,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = if (ready) "模型与 Key 已配置，可去试答。" else "去「模型」页填入接口与 Key。",
                        style = V6BType.small,
                        color = colors.textSecondary,
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        V6BDot(color = if (ready) colors.success else colors.warning, size = 6.dp)
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "支持宿主 15 个",
                            style = V6BType.caption,
                            color = colors.textTertiary,
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        // 3) 三格玻璃卡：模型 / 语气 / 候选
        V6BGlassCard(
            modifier = Modifier.fillMaxWidth(),
            glow = colors.accentViolet,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                V6BMetricCell(
                    label = "模型",
                    value = modelLabel,
                    accent = colors.accent,
                    modifier = Modifier.weight(1f),
                )
                V6BGlassDivider(
                    modifier = Modifier
                        .width(1.dp)
                        .height(38.dp),
                )
                V6BMetricCell(
                    label = "语气",
                    value = styleLabel,
                    accent = colors.accentViolet,
                    modifier = Modifier.weight(1f),
                )
                V6BGlassDivider(
                    modifier = Modifier
                        .width(1.dp)
                        .height(38.dp),
                )
                V6BMetricCell(
                    label = "候选",
                    value = "${config.reply.candidates} 条",
                    accent = colors.accentPink,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        // 4) 当前方案：人设 / 自动发送 / 生效范围
        V6BGlassCard(modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                V6BDot(color = colors.accent, size = 7.dp)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "当前方案",
                    style = V6BType.title,
                    color = colors.textPrimary,
                )
                Spacer(Modifier.weight(1f))
                Text(
                    text = if (config.reply.autoSend) "自动发送" else "手动确认",
                    style = V6BType.label,
                    color = colors.textSecondary,
                )
            }
            Spacer(Modifier.height(14.dp))
            V6BPlanRow(title = "人设", value = config.reply.persona.ifBlank { "未设置" })
            Spacer(Modifier.height(10.dp))
            V6BGlassDivider(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp),
            )
            Spacer(Modifier.height(10.dp))
            V6BPlanRow(title = "自动发送", value = if (config.reply.autoSend) "开" else "关")
            Spacer(Modifier.height(10.dp))
            V6BGlassDivider(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp),
            )
            Spacer(Modifier.height(10.dp))
            V6BPlanRow(title = "生效范围", value = scopeText)
        }

        Spacer(Modifier.height(16.dp))

        // 5) 玻璃按钮：主按钮 + 两枚玻璃胶囊
        V6BButton(
            text = "去试答",
            onClick = { onNavigate(1) },
            primary = true,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            V6BButton(
                text = "配置模型",
                onClick = { onNavigate(2) },
                primary = false,
                modifier = Modifier.weight(1f),
            )
            V6BButton(
                text = "打开设置",
                onClick = { onNavigate(3) },
                primary = false,
                modifier = Modifier.weight(1f),
            )
        }

        Spacer(Modifier.height(18.dp))

        // 6) 版本
        Text(
            text = "版本 1.6.0 · 本地优先 · BYOK",
            style = V6BType.caption,
            color = colors.textTertiary,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** 状态玻璃胶囊：发光圆点 + 「已就绪 / 未配置模型」。 */
@Composable
private fun V6BStatusPill(
    ready: Boolean,
) {
    val colors = LocalV6BColors.current
    val pill = RoundedCornerShape(999.dp)
    V6BGlassSurface(
        modifier = Modifier,
        shape = pill,
        params = V6BGlassDefaults.chip,
        elevation = 4.dp,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            V6BDot(color = if (ready) colors.success else colors.warning, size = 6.dp)
            Spacer(Modifier.width(6.dp))
            Text(
                text = if (ready) "已就绪" else "未配置模型",
                style = V6BType.label,
                color = colors.textPrimary,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

/** 三格玻璃卡的单元格：色标 + 标签 + 值。 */
@Composable
private fun V6BMetricCell(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    val colors = LocalV6BColors.current
    Column(
        modifier = modifier.padding(horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            V6BDot(color = accent, size = 5.dp)
            Spacer(Modifier.width(5.dp))
            Text(
                text = label,
                style = V6BType.label,
                color = colors.textSecondary,
                maxLines = 1,
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = value,
            style = V6BType.value,
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}

/** 当前方案的一行：左标签、右值（右对齐，长文本省略）。 */
@Composable
private fun V6BPlanRow(
    title: String,
    value: String,
) {
    val colors = LocalV6BColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = V6BType.body,
            color = colors.textSecondary,
        )
        Spacer(Modifier.width(14.dp))
        Text(
            text = value,
            style = V6BType.value,
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f),
        )
    }
}
