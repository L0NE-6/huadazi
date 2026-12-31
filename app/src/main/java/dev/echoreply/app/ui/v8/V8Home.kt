package dev.echoreply.app.ui.v8

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.echoreply.app.EchoRepo
import dev.echoreply.core.config.EchoConfig
import dev.echoreply.core.data.EchoStore
import dev.echoreply.core.prompt.StylePresets
import kotlinx.coroutines.delay

/** 版本号（与 app/build.gradle.kts 的 versionName 1.6.0 对齐）。 */
private const val V8_HOME_VERSION: String = "1.6.0"

/** 示例回复文案（流式演示用）。 */
private const val V8_HOME_SAMPLE_REPLY: String = "辛苦了，今天先好好休息吧。明天再慢慢来。"

/**
 * v8 总览页（简洁版 + 拟物 + 液态玻璃 + 动效流式 + v7b 移动端网页）。
 *
 * - 用 [LazyColumn]（壳层持有 [LazyListState] 做滚动折叠底栏），每块内容包一层 [V8ElasticIn]
 *   做弹性入场（错峰 delayMillis）。
 * - 数据只读：配置来自 [EchoConfig]，今日用量来自本地 [EchoStore]。
 * - 「示例回复 · 流式」卡展示液态玻璃（[V8GlassCard]）+ Agent 加载（[V8AgentLoader]）+
 *   流式文字（[V8StreamingText]），点「重播」通过 `replayKey` 重新播放。
 *
 * @param listState 壳层传入的列表状态（与 `rememberV8CollapseState` 共用同一个实例）
 */
@OptIn(ExperimentalLayoutApi::class)
@Suppress("UNUSED_PARAMETER")
@Composable
fun V8Home(
    config: EchoConfig,
    repo: EchoRepo,
    onNavigate: (Int) -> Unit,
    listState: LazyListState = rememberLazyListState(),
) {
    val c = LocalV8Colors.current
    val ctx = LocalContext.current
    val usage = remember { EchoStore(ctx).usageToday() }

    val modelReady = config.model.name.isNotBlank() && config.model.key.isNotBlank()
    val keyReady = config.model.key.isNotBlank()
    val styleLabel = remember(config.reply.style) { StylePresets.byId(config.reply.style).label }
    val scopeText = remember(config.reply.scope) {
        buildList {
            if (config.reply.scope.privateChat) add("私聊")
            if (config.reply.scope.groupChat) add("群聊")
            if (config.reply.scope.official) add("公众号")
        }.joinToString(" · ").ifBlank { "未设置" }
    }

    // 示例回复的流式演示：进入页面 / 点「重播」时 Agent 进入 Working，约 1.6s 后回到 Ready
    var replayKey by remember { mutableIntStateOf(0) }
    var streaming by remember { mutableStateOf(false) }
    LaunchedEffect(replayKey) {
        streaming = true
        delay(1600)
        streaming = false
    }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // 1. 页标题
        item(key = "title") {
            V8ElasticIn(delayMillis = 0) {
                V8PageTitle(
                    title = "话搭子",
                    subtitle = "本地优先 · BYOK · 开源",
                )
            }
        }

        // 2. 状态卡 + 今日回复数字
        item(key = "status") {
            V8ElasticIn(delayMillis = 40) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    V8StatusCard(
                        title = if (modelReady) "已就绪" else "未配置模型",
                        subtitle = "今日回复 $usage 次 · 支持宿主 15 个",
                        ok = modelReady,
                    )
                    V8Card(modifier = Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.Bottom) {
                            V8AnimatedNumber(value = usage)
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "今日回复 / 次",
                                style = V8Type.small,
                                color = c.textSecondary,
                                modifier = Modifier.padding(bottom = 6.dp),
                            )
                        }
                    }
                }
            }
        }

        // 3. 概览三格：模型 / 语气 / 候选
        item(key = "overview") {
            V8ElasticIn(delayMillis = 80) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    V8SectionLabel("概览")
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        V8HomeOverviewCell(
                            title = "模型",
                            value = config.model.name.ifBlank { "—" },
                            modifier = Modifier.weight(1f),
                        )
                        V8HomeOverviewCell(
                            title = "语气",
                            value = styleLabel,
                            modifier = Modifier.weight(1f),
                        )
                        V8HomeOverviewCell(
                            title = "候选",
                            value = "${config.reply.candidates} 条",
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }

        // 4. 快捷操作
        item(key = "actions") {
            V8ElasticIn(delayMillis = 120) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    V8SectionLabel("快捷操作")
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        V8Button(
                            text = "去试答",
                            onClick = { onNavigate(1) },
                            kind = V8ButtonKind.Primary,
                        )
                        V8Button(
                            text = "配置模型",
                            onClick = { onNavigate(2) },
                            kind = V8ButtonKind.Secondary,
                        )
                        V8Button(
                            text = "设置",
                            onClick = { onNavigate(3) },
                            kind = V8ButtonKind.Subtle,
                        )
                    }
                }
            }
        }

        // 5. 示例回复 · 流式（液态玻璃卡 + 流式文字 + Agent 加载）
        item(key = "stream") {
            V8ElasticIn(delayMillis = 160) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    V8SectionLabel("示例回复 · 流式")
                    V8GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                V8AgentLoader(
                                    state = if (streaming) V8AgentState.Working else V8AgentState.Ready,
                                    size = 20.dp,
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = if (streaming) "正在流式输出…" else "示例回复",
                                    style = V8Type.small,
                                    color = c.textSecondary,
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                            V8StreamingText(
                                text = V8_HOME_SAMPLE_REPLY,
                                animateKey = replayKey,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Spacer(Modifier.height(10.dp))
                            V8Button(
                                text = "重播",
                                onClick = { replayKey += 1 },
                                kind = V8ButtonKind.Subtle,
                            )
                        }
                    }
                }
            }
        }

        // 6. 当前方案
        item(key = "plan") {
            V8ElasticIn(delayMillis = 200) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    V8SectionLabel("当前方案")
                    V8Card(modifier = Modifier.fillMaxWidth()) {
                        V8Row(
                            title = "人设",
                            value = config.reply.persona.ifBlank { "未设置" },
                        )
                        V8Divider()
                        V8Row(
                            title = "自动发送",
                            value = if (config.reply.autoSend) "开启" else "关闭",
                        )
                        V8Divider()
                        V8Row(
                            title = "生效范围",
                            value = scopeText,
                        )
                    }
                }
            }
        }

        // 7. 检查
        item(key = "check") {
            V8ElasticIn(delayMillis = 240) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    V8SectionLabel("检查")
                    V8Card(modifier = Modifier.fillMaxWidth()) {
                        V8Row(
                            title = "模型 Key 已配置",
                            value = if (keyReady) "✓" else "—",
                        )
                        V8Divider()
                        V8Row(
                            title = "支持宿主",
                            value = "15 个",
                        )
                        V8Divider()
                        V8Row(
                            title = "版本",
                            value = V8_HOME_VERSION,
                        )
                    }
                }
            }
        }

        // 8. 页脚
        item(key = "footer") {
            V8ElasticIn(delayMillis = 280) {
                Text(
                    text = "v7b 特性：无点击高亮 · 滚动折叠底栏 · 状态栏取色 · PWA 规格",
                    style = V8Type.small,
                    color = c.textTertiary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp, bottom = 8.dp),
                )
            }
        }
    }
}

/** 概览三格的一格：小标签 + 值（单行省略）。 */
@Composable
private fun V8HomeOverviewCell(
    title: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    val c = LocalV8Colors.current
    V8Card(modifier = modifier) {
        Text(
            text = title,
            style = V8Type.label,
            color = c.textTertiary,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = value,
            style = V8Type.title,
            color = c.text,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
