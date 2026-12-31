package dev.echoreply.app.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.echoreply.app.EchoLog
import dev.echoreply.app.EchoRepo
import dev.echoreply.core.config.EchoConfig
import dev.echoreply.core.data.EchoStore
import dev.echoreply.core.engine.ReplyEngine
import dev.echoreply.core.prompt.ReplyCandidate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun PlaygroundScreen(config: EchoConfig, repo: EchoRepo) {
    val scheme = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    val ctx = LocalContext.current
    val engine = remember { ReplyEngine() }
    var incoming by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    var candidates by remember { mutableStateOf<List<ReplyCandidate>>(emptyList()) }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 24.dp),
    ) {
        EchoPageHeader(
            eyebrow = "TRY IT",
            title = "试一句",
            subtitle = "用你配置的模型，先试一句。",
        )
        Text(
            text = "输入",
            style = EchoType.small,
            color = scheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 4.dp, top = 18.dp, bottom = 6.dp),
        )

        EchoCard(modifier = Modifier.fillMaxWidth()) {
            EchoTextField(
                value = incoming,
                onValueChange = { incoming = it },
                label = "对方说",
                placeholder = "例如：在干嘛呢？",
                singleLine = false,
                minLines = 2,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Spacer(Modifier.height(12.dp))

        Button(
            onClick = {
                if (incoming.isBlank()) {
                    error = "先输入一句话"
                    return@Button
                }
                if (config.model.key.isBlank() || config.model.endpoint.isBlank()) {
                    error = "先去「模型」页填好接口和 Key"
                    return@Button
                }
                loading = true
                error = ""
                candidates = emptyList()
                scope.launch {
                    try {
                        val appCtx = ctx.applicationContext ?: ctx
                        val result = withContext(Dispatchers.IO) {
                            val r = engine.generate(config, incoming, scene = "private")
                            if (r.candidates.isNotEmpty()) {
                                runCatching { EchoStore(appCtx).addUsage() }
                                EchoLog.log(appCtx, "generate ok: candidates=${r.candidates.size}")
                            }
                            r
                        }
                        candidates = result.candidates
                        if (result.candidates.isEmpty()) error = "模型返回为空：" + result.raw.take(120)
                    } catch (e: Exception) {
                        error = e.message ?: e.javaClass.simpleName
                    } finally {
                        loading = false
                    }
                }
            },
            enabled = !loading,
            colors = ButtonDefaults.buttonColors(
                containerColor = scheme.primary,
                contentColor = scheme.onPrimary,
            ),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth().height(52.dp),
        ) {
            Text(
                text = if (loading) "生成中…" else "生成 ${config.reply.candidates} 条回复  →",
                style = EchoType.body,
                color = scheme.onPrimary,
            )
        }

        if (error.isNotBlank()) {
            Spacer(Modifier.height(10.dp))
            Text(error, style = EchoType.small, color = scheme.error)
        }

        if (candidates.isEmpty() && error.isBlank()) {
            Spacer(Modifier.height(18.dp))
            PlaygroundEmptyState()
        } else {
            if (candidates.isNotEmpty()) {
                Text(
                    text = "候选回复",
                    style = EchoType.small,
                    color = scheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 4.dp, top = 18.dp, bottom = 6.dp),
                )
            }
            candidates.forEachIndexed { index, candidate ->
                EchoCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Text(
                            text = "%02d".format(index + 1),
                            style = EchoType.headline,
                            color = scheme.primary,
                            modifier = Modifier.width(44.dp),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            EchoPill(
                                text = candidate.strategy.label,
                                selected = true,
                                onClick = {},
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = candidate.text,
                                style = EchoType.body,
                                fontSize = 15.sp,
                                color = scheme.onSurface,
                            )
                            Spacer(Modifier.height(4.dp))
                            EchoDivider()
                            TextButton(
                                onClick = {
                                    val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    cm.setPrimaryClip(ClipData.newPlainText("reply", candidate.text))
                                },
                            ) {
                                Text(
                                    text = "复制",
                                    style = EchoType.small,
                                    color = scheme.primary,
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        EchoDivider()
        Spacer(Modifier.height(12.dp))
        Text(
            text = "只在本机调用你配置的模型接口 · 不经过任何第三方服务器",
            style = EchoType.small,
            color = scheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun PlaygroundEmptyState() {
    val scheme = MaterialTheme.colorScheme
    EchoCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
        ) {
            Text(
                text = "“",
                style = EchoType.display,
                color = scheme.onSurfaceVariant,
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = "还没有回复。先在「设置」里把语气调好，再来试试。",
                style = EchoType.body,
                color = scheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
        }
    }
}
