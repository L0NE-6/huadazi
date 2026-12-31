package dev.echoreply.app.ui.ds

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.echoreply.app.EchoRepo
import dev.echoreply.core.config.EchoConfig
import dev.echoreply.core.data.EchoStore
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** 记录表格的一行：回复记录与撤回留档合并后的统一模型。 */
private data class HistRow(
    val id: String,
    val kind: String,
    val title: String,
    val body: String,
    val time: Long,
)

/** 合并回复记录与撤回留档，按时间倒序取前 100 条。 */
private fun buildRows(store: EchoStore): List<HistRow> {
    val replies = store.replyHistory().map {
        HistRow("r-${it.at}-${it.contactId}", "回复", it.contactId, it.incoming, it.at)
    }
    val recalls = store.recallRecords().map {
        HistRow("c-${it.at}-${it.contactId}", "撤回", it.contactId, "${it.sender}: ${it.text}", it.at)
    }
    return (replies + recalls).sortedByDescending { it.time }.take(100)
}

private fun formatTime(time: Long): String =
    SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()).format(Date(time))

/**
 * v5 设计系统版 · 记录（Carbon 风格表格 + 批量操作）。
 *
 * 表头全选 + 每行 Checkbox + 三列（类型 / 内容 / 时间）；选中 ≥1 行时顶部
 * 滑出上下文操作栏（已选 N 项 + 复制 + 导出 + 取消），导出为 JSON 写入剪贴板。
 * 所有颜色取自 [LocalDsColors]。
 */
@Suppress("UNUSED_PARAMETER")
@Composable
fun DsHistory(config: EchoConfig, repo: EchoRepo) {
    val ctx = LocalContext.current
    val c = LocalDsColors.current
    val store = remember { EchoStore(ctx) }
    var records by remember { mutableStateOf<List<HistRow>>(emptyList()) }
    var selected by remember { mutableStateOf(setOf<String>()) }

    LaunchedEffect(Unit) {
        records = buildRows(store)
    }

    val allSelected = records.isNotEmpty() && records.all { it.id in selected }

    val toggle: (String) -> Unit = { id ->
        selected = if (id in selected) selected - id else selected + id
    }

    val copyText: (String, String) -> Unit = { label, text ->
        val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        if (cm != null) {
            cm.setPrimaryClip(ClipData.newPlainText(label, text))
        }
    }

    val copySelected: () -> Unit = {
        val rows = records.filter { it.id in selected }
        if (rows.isNotEmpty()) {
            val text = rows.joinToString("\n\n") { "${it.kind} · ${it.title}\n${it.body}" }
            copyText("echoreply-history", text)
            Toast.makeText(ctx, "已复制 ${rows.size} 项", Toast.LENGTH_SHORT).show()
        }
    }

    val exportSelected: () -> Unit = {
        val rows = records.filter { it.id in selected }
        if (rows.isNotEmpty()) {
            val arr = JSONArray()
            rows.forEach { row ->
                arr.put(
                    JSONObject().apply {
                        put("id", row.id)
                        put("kind", row.kind)
                        put("title", row.title)
                        put("body", row.body)
                        put("time", row.time)
                    },
                )
            }
            copyText("echoreply-history-json", arr.toString(2))
            Toast.makeText(ctx, "已导出 ${rows.size} 项到剪贴板", Toast.LENGTH_SHORT).show()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        DsPageTitle("记录", "回复与撤回留档（本地）")
        Spacer(Modifier.height(8.dp))

        // 上下文操作栏：选中 ≥1 行时滑入（Carbon 批量操作）
        AnimatedVisibility(visible = selected.isNotEmpty()) {
            Surface(
                color = c.accentSubtle,
                border = BorderStroke(1.dp, c.accent),
                shape = RoundedCornerShape(8.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "已选 ${selected.size} 项",
                        modifier = Modifier.weight(1f),
                        color = c.text,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    DsButton("复制", { copySelected() }, kind = DsButtonKind.Primary)
                    Spacer(Modifier.width(6.dp))
                    DsButton("导出", { exportSelected() }, kind = DsButtonKind.Secondary)
                    Spacer(Modifier.width(6.dp))
                    DsButton("取消", { selected = emptySet() }, kind = DsButtonKind.Subtle)
                }
            }
        }
        Spacer(Modifier.height(8.dp))

        if (records.isEmpty()) {
            DsCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "暂无记录。开启自动回复或撤回留档后，这里会出现记录。",
                    color = c.textSecondary,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        } else {
            // 表格：DsCard 内 0 内边距，表头 + 行之间用 border 分隔线
            DsCard(modifier = Modifier.fillMaxWidth(), padding = 0.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    DsCheckbox(
                        checked = allSelected,
                        onCheckedChange = { checked ->
                            selected = if (checked) {
                                records.map { it.id }.toSet()
                            } else {
                                emptySet()
                            }
                        },
                    )
                    Text(
                        text = "类型",
                        modifier = Modifier.width(56.dp),
                        color = c.textSecondary,
                        fontSize = 12.sp,
                    )
                    Text(
                        text = "内容",
                        modifier = Modifier.weight(1f),
                        color = c.textSecondary,
                        fontSize = 12.sp,
                    )
                    Text(
                        text = "时间",
                        modifier = Modifier.width(84.dp),
                        color = c.textSecondary,
                        fontSize = 12.sp,
                    )
                }
                HorizontalDivider(color = c.border)

                records.forEachIndexed { index, row ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { toggle(row.id) }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        DsCheckbox(
                            checked = row.id in selected,
                            onCheckedChange = { toggle(row.id) },
                        )
                        Text(
                            text = row.kind,
                            modifier = Modifier.width(56.dp),
                            color = if (row.kind == "撤回") c.warning else c.accent,
                            fontSize = 13.sp,
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = row.body.take(60),
                                color = c.text,
                                fontSize = 14.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = row.title,
                                color = c.textTertiary,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Text(
                            text = formatTime(row.time),
                            modifier = Modifier.width(84.dp),
                            color = c.textSecondary,
                            fontSize = 12.sp,
                        )
                    }
                    if (index < records.lastIndex) {
                        HorizontalDivider(color = c.border)
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))
    }
}
