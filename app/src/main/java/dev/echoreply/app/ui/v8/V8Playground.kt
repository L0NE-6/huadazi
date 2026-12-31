package dev.echoreply.app.ui.v8

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import dev.echoreply.app.EchoLog
import dev.echoreply.app.EchoRepo
import dev.echoreply.core.config.EchoConfig
import dev.echoreply.core.data.EchoStore
import dev.echoreply.core.engine.ReplyEngine
import dev.echoreply.core.prompt.ReplyCandidate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * v8 试答页：输入对方一句话 → [ReplyEngine.generate] 的真实流式回调（`onDelta`）驱动
 * [V8StreamingText]，同时 [V8AgentLoader] 展示 Agent 状态（Working / Ready / Error）。
 *
 * - 生成中：`AgentLoader(Working)` + 流式 append（onDelta 在 IO 线程回调，经主线程 Handler 切回）；
 * - 模型不返回 delta（未开流式）时，生成结束把第一条候选交给 [V8StreamingText] 逐字演示；
 * - 成功：`EchoStore.addUsage()` + `EchoLog.log(...)`，候选列表落进 [candidates]；
 * - 失败：原位 `Text(color = danger)` + `AgentLoader(Error)`。
 *
 * @param listState 壳层传入的列表状态（与 `rememberV8CollapseState` 共用同一个实例）
 */
@Suppress("UNUSED_PARAMETER")
@Composable
fun V8Playground(
    config: EchoConfig,
    repo: EchoRepo,
    listState: LazyListState = rememberLazyListState(),
) {
    val ctx = LocalContext.current
    val c = LocalV8Colors.current
    val scope = rememberCoroutineScope()
    val engine = remember { ReplyEngine() }
    val mainHandler = remember { Handler(Looper.getMainLooper()) }

    var incoming by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var streamed by remember { mutableStateOf("") }
    var candidates by remember { mutableStateOf<List<ReplyCandidate>>(emptyList()) }
    var error by remember { mutableStateOf("") }
    var runId by remember { mutableIntStateOf(0) }

    val agentState = when {
        loading -> V8AgentState.Working
        error.isNotBlank() -> V8AgentState.Error
        else -> V8AgentState.Ready
    }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // 1. 页标题
        item(key = "title") {
            V8ElasticIn(delayMillis = 0) {
                V8PageTitle(
                    title = "试一句",
                    subtitle = "用你配置的模型，先试一句。",
                )
            }
        }

        // 2. 输入卡 + 主按钮 + 错误
        item(key = "input") {
            V8ElasticIn(delayMillis = 40) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    V8Card(modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = incoming,
                            onValueChange = { incoming = it },
                            label = { Text("对方说") },
                            placeholder = { Text("例如：在干嘛呢？") },
                            minLines = 2,
                            enabled = !loading,
                            shape = RoundedCornerShape(14.dp),
                            textStyle = V8Type.body,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = c.text,
                                unfocusedTextColor = c.text,
                                disabledTextColor = c.textTertiary,
                                focusedContainerColor = Color.Transparent,
                                unfocusedContainerColor = Color.Transparent,
                                disabledContainerColor = Color.Transparent,
                                cursorColor = c.accent,
                                focusedBorderColor = c.accent,
                                unfocusedBorderColor = c.border,
                                disabledBorderColor = c.border,
                                focusedLabelColor = c.accent,
                                unfocusedLabelColor = c.textSecondary,
                                disabledLabelColor = c.textTertiary,
                                focusedPlaceholderColor = c.textTertiary,
                                unfocusedPlaceholderColor = c.textTertiary,
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    V8Button(
                        text = if (loading) "生成中…" else "生成 ${config.reply.candidates} 条",
                        onClick = generate@{
                            if (incoming.isBlank()) {
                                error = "先输入一句对方说的话"
                                return@generate
                            }
                            if (config.model.key.isBlank() || config.model.endpoint.isBlank()) {
                                error = "先去「模型」页填好接口和 Key"
                                return@generate
                            }
                            loading = true
                            error = ""
                            candidates = emptyList()
                            streamed = ""
                            runId += 1
                            scope.launch {
                                val buffer = StringBuilder()
                                try {
                                    val appCtx = ctx.applicationContext ?: ctx
                                    val result = withContext(Dispatchers.IO) {
                                        val r = engine.generate(
                                            config = config,
                                            incoming = incoming,
                                            scene = "private",
                                            onDelta = { delta ->
                                                buffer.append(delta)
                                                val snapshot = buffer.toString()
                                                mainHandler.post { streamed = snapshot }
                                            },
                                        )
                                        if (r.candidates.isNotEmpty()) {
                                            runCatching { EchoStore(appCtx).addUsage() }
                                            EchoLog.log(appCtx, "v8 generate ok: candidates=${r.candidates.size}")
                                        }
                                        r
                                    }
                                    candidates = result.candidates
                                    if (streamed.isBlank()) {
                                        streamed = result.candidates.firstOrNull()?.text ?: result.raw
                                    }
                                    if (result.candidates.isEmpty()) {
                                        error = "模型没有返回候选回复，稍后再试一次"
                                    }
                                } catch (e: Exception) {
                                    error = e.message ?: e.javaClass.simpleName
                                } finally {
                                    loading = false
                                }
                            }
                        },
                        enabled = !loading,
                        icon = if (loading) null else Icons.AutoMirrored.Filled.Send,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (error.isNotBlank()) {
                        Text(
                            text = error,
                            style = V8Type.small,
                            color = c.danger,
                        )
                    }
                }
            }
        }

        // 3. 流式区：Agent 状态 + 流式文字
        item(key = "stream") {
            V8ElasticIn(delayMillis = 80) {
                V8GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            V8AgentLoader(state = agentState, size = 20.dp)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = when {
                                    loading -> "生成中…"
                                    error.isNotBlank() -> "出错了"
                                    streamed.isNotBlank() -> "完成"
                                    else -> "等待输入"
                                },
                                style = V8Type.small,
                                color = c.textSecondary,
                            )
                        }
                        if (streamed.isNotBlank()) {
                            Spacer(Modifier.height(10.dp))
                            V8StreamingText(
                                text = streamed,
                                animateKey = runId,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        } else if (loading) {
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = "正在等第一块内容…",
                                style = V8Type.body,
                                color = c.textSecondary,
                            )
                        } else if (error.isBlank()) {
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = "还没有生成内容，填好上方的「对方说」后点生成。",
                                style = V8Type.small,
                                color = c.textTertiary,
                            )
                        }
                    }
                }
            }
        }

        // 4. 候选回复
        if (candidates.isNotEmpty()) {
            item(key = "candidates-label") {
                V8ElasticIn(delayMillis = 100) {
                    V8SectionLabel("候选回复")
                }
            }
            itemsIndexed(
                items = candidates,
                key = { index, _ -> "candidate-$index" },
            ) { index, candidate ->
                V8ElasticIn(delayMillis = 60 + index * 40) {
                    V8Card(modifier = Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.Top) {
                            Text(
                                text = "%02d".format(index + 1),
                                style = V8Type.headline,
                                color = c.accent,
                                modifier = Modifier.width(40.dp),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(c.accentSubtle)
                                        .padding(horizontal = 10.dp, vertical = 4.dp),
                                ) {
                                    Text(
                                        text = candidate.strategy.label,
                                        style = V8Type.label,
                                        color = c.accent,
                                    )
                                }
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = candidate.text,
                                    style = V8Type.body,
                                    color = c.text,
                                )
                                Spacer(Modifier.height(8.dp))
                                V8Button(
                                    text = "复制",
                                    onClick = { v8CopyReply(ctx, candidate.text) },
                                    kind = V8ButtonKind.Subtle,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/** 把一条候选回复复制到剪贴板，并给出轻量提示。 */
private fun v8CopyReply(ctx: Context, text: String) {
    runCatching {
        val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText("reply", text))
        Toast.makeText(ctx, "已复制", Toast.LENGTH_SHORT).show()
    }
}
