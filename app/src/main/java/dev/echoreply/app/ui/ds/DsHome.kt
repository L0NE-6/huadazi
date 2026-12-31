package dev.echoreply.app.ui.ds

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.echoreply.app.EchoRepo
import dev.echoreply.core.config.EchoConfig
import dev.echoreply.core.data.EchoStore
import dev.echoreply.core.prompt.StylePresets
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** 总览页统计卡的数据（交给 24 栅格 DsGrid 排版）。 */
private data class Stat(val value: String, val label: String)

/**
 * v5 设计系统版 · 总览。
 *
 * 结构：状态横幅（语义色）→ 24 栅格统计卡（lg 4 列 / md 2 列 / xs 单列）→
 * 快捷操作（Fluent 按钮层级：Primary / Secondary / Subtle）→ 最近 3 条回复记录。
 * 所有颜色取自 [LocalDsColors]；安全区与导航留白由 DsShell 统一处理。
 */
@OptIn(ExperimentalLayoutApi::class)
@Suppress("UNUSED_PARAMETER")
@Composable
fun DsHome(config: EchoConfig, repo: EchoRepo, onNavigate: (Int) -> Unit) {
    val ctx = LocalContext.current
    val c = LocalDsColors.current
    val usage = remember { EchoStore(ctx).usageToday() }

    val modelReady = config.model.name.isNotBlank() &&
        config.model.endpoint.isNotBlank() &&
        config.model.key.isNotBlank()
    val styleLabel = StylePresets.byId(config.reply.style).label
    val stats = listOf(
        Stat(usage.toString(), "今日回复"),
        Stat(config.model.name.ifBlank { "—" }, "模型"),
        Stat(styleLabel, "语气"),
        Stat(config.reply.candidates.toString(), "候选"),
    )
    val recent = remember { EchoStore(ctx).replyHistory().takeLast(3).reversed() }
    val timeFormat = remember { SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        DsPageTitle("总览", "话搭子 · 设计系统版")
        Spacer(Modifier.height(12.dp))

        DsStatusBanner(
            title = if (modelReady) "已就绪" else "未配置模型",
            subtitle = "今日回复 $usage 次 · 支持宿主 15 个",
            tone = if (modelReady) DsTone.Success else DsTone.Warning,
            icon = if (modelReady) Icons.Default.CheckCircle else Icons.Default.Warning,
        )

        DsSectionTitle("概览")
        Spacer(Modifier.height(4.dp))
        DsGrid(
            items = stats,
            spanLg = 6,
            spanMd = 12,
            spanSm = 12,
            spanXs = 24,
        ) { stat ->
            DsCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = stat.value,
                    color = c.text,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stat.label,
                    color = c.textSecondary,
                    fontSize = 12.sp,
                )
            }
        }

        DsSectionTitle("快捷操作")
        Spacer(Modifier.height(4.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            DsButton("去试答", onClick = { onNavigate(1) }, kind = DsButtonKind.Primary)
            DsButton("配置模型", onClick = { onNavigate(3) }, kind = DsButtonKind.Secondary)
            DsButton("记录", onClick = { onNavigate(2) }, kind = DsButtonKind.Subtle)
            DsButton("设置", onClick = { onNavigate(4) }, kind = DsButtonKind.Subtle)
        }

        DsSectionTitle("最近记录")
        Spacer(Modifier.height(4.dp))
        DsCard(modifier = Modifier.fillMaxWidth()) {
            if (recent.isEmpty()) {
                Text(
                    text = "暂无记录",
                    color = c.textSecondary,
                    fontSize = 14.sp,
                )
            } else {
                recent.forEachIndexed { index, record ->
                    if (index > 0) {
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 10.dp),
                            color = c.border,
                        )
                    }
                    Text(
                        text = record.incoming.take(40),
                        color = c.text,
                        fontSize = 14.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = record.contactId + " · " + timeFormat.format(Date(record.at)),
                        color = c.textSecondary,
                        fontSize = 12.sp,
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))
    }
}
