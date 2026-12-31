package dev.echoreply.app.ui.v6c

import android.os.Handler
import android.os.Looper
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.echoreply.app.EchoLog
import dev.echoreply.app.EchoRepo
import dev.echoreply.app.ui.ModelScreen
import dev.echoreply.app.ui.SettingsScreen
import dev.echoreply.core.config.EchoConfig
import dev.echoreply.core.data.EchoStore
import dev.echoreply.core.engine.ReplyEngine
import dev.echoreply.core.prompt.ReplyCandidate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** v6c 导航目的地（顺序即 tab 下标）：总览 / 试答 / 模型 / 设置。 */
private data class V6CDestination(val label: String, val icon: ImageVector)

private val V6CDestinations: List<V6CDestination> = listOf(
    V6CDestination("总览", Icons.Default.Home),
    V6CDestination("试答", Icons.Default.Edit),
    V6CDestination("模型", Icons.Default.Star),
    V6CDestination("设置", Icons.Default.Settings),
)

/**
 * v6c「动效与流式」根壳。必须在 [V6CTheme] 内使用：
 *
 * ```
 * V6CTheme { V6CRoot(repo) }
 * ```
 *
 * - 窄屏（< 600dp）：[Scaffold] + 底部 [NavigationBar]，`contentWindowInsets = safeDrawing`；
 * - 宽屏（≥ 600dp）：左侧 [NavigationRail]，内容区 `windowInsetsPadding(safeDrawing)`，
 *   最宽 960dp 居中（避免超宽屏一行过长）。
 * - 4 个 tab：总览 [V6CHome] / 试答 [V6CPlayground] / 模型 [ModelScreen]（复用）/ 设置 [SettingsScreen]（复用）。
 */
@Composable
fun V6CRoot(repo: EchoRepo) {
    val config by repo.config.collectAsState()
    var tab by remember { mutableIntStateOf(0) }
    val scheme = MaterialTheme.colorScheme

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(scheme.background),
    ) {
        val wide = maxWidth >= 600.dp

        val content: @Composable () -> Unit = {
            when (tab) {
                0 -> V6CHome(config, repo) { tab = it }
                1 -> V6CPlayground(config, repo)
                2 -> ModelScreen(config, repo)
                else -> SettingsScreen(config, repo)
            }
        }

        if (!wide) {
            Scaffold(
                containerColor = scheme.background,
                contentWindowInsets = WindowInsets.safeDrawing,
                bottomBar = {
                    NavigationBar(
                        containerColor = scheme.surface,
                        tonalElevation = 0.dp,
                    ) {
                        V6CDestinations.forEachIndexed { index, dest ->
                            NavigationBarItem(
                                selected = tab == index,
                                onClick = { tab = index },
                                icon = { Icon(dest.icon, dest.label) },
                                label = { Text(dest.label) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = scheme.primary,
                                    selectedTextColor = scheme.primary,
                                    indicatorColor = scheme.primaryContainer,
                                    unselectedIconColor = scheme.onSurfaceVariant,
                                    unselectedTextColor = scheme.onSurfaceVariant,
                                ),
                            )
                        }
                    }
                },
            ) { padding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                ) {
                    content()
                }
            }
        } else {
            Row(modifier = Modifier.fillMaxSize()) {
                NavigationRail(
                    containerColor = scheme.surface,
                    header = { Spacer(Modifier.height(8.dp)) },
                ) {
                    V6CDestinations.forEachIndexed { index, dest ->
                        NavigationRailItem(
                            selected = tab == index,
                            onClick = { tab = index },
                            icon = { Icon(dest.icon, dest.label) },
                            label = { Text(dest.label) },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = scheme.primary,
                                selectedTextColor = scheme.primary,
                                indicatorColor = scheme.primaryContainer,
                                unselectedIconColor = scheme.onSurfaceVariant,
                                unselectedTextColor = scheme.onSurfaceVariant,
                            ),
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .windowInsetsPadding(WindowInsets.safeDrawing),
                ) {
                    Box(
                        modifier = Modifier
                            .widthIn(max = 960.dp)
                            .fillMaxWidth()
                            .align(Alignment.TopCenter),
                    ) {
                        content()
                    }
                }
            }
        }
    }
}

/**
 * v6c 试答页：用 [ReplyEngine.generate] 的真实流式回调（`onDelta`）驱动 [StreamingText]。
 *
 * - 生成中：`AgentLoader(Working)` + 流式 append（已有字符的出生时间不变，不重播）；
 * - 模型不返回 delta（未开流式）时，生成结束把第一条候选交给 [StreamingText] 做逐字演示；
 * - 可切换出现效果（Blur in / Rise）与粒度（逐字 / 逐词 / 逐句），切换即重播（`replayKey`）。
 * - 失败：`AgentLoader(Error)` + 原位错误文案（不甩原始堆栈）。
 */
@OptIn(ExperimentalLayoutApi::class)
@Suppress("UNUSED_PARAMETER")
@Composable
fun V6CPlayground(config: EchoConfig, repo: EchoRepo) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val engine = remember { ReplyEngine() }
    val mainHandler = remember { Handler(Looper.getMainLooper()) }
    val scheme = MaterialTheme.colorScheme

    var incoming by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var streamed by remember { mutableStateOf("") }
    var candidates by remember { mutableStateOf<List<ReplyCandidate>>(emptyList()) }
    var error by remember { mutableStateOf("") }
    var replay by remember { mutableIntStateOf(0) }
    var effect by remember { mutableStateOf(StreamEffect.BlurIn) }
    var unit by remember { mutableStateOf(StreamUnit.Character) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 28.dp),
    ) {
        Text(
            text = "TRY IT · 流式试答",
            style = MaterialTheme.typography.labelMedium,
            color = scheme.primary,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = "试答",
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
            color = scheme.onBackground,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = "输入对方的一句话，看它逐字浮现：先缓冲再显示，已出现的字不回跳。",
            style = MaterialTheme.typography.bodyMedium,
            color = scheme.onSurfaceVariant,
        )

        Spacer(Modifier.height(14.dp))
        ElasticIn(visible = true, delayMillis = 0, fromOffsetY = 6.dp) {
            V6CCard(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = incoming,
                    onValueChange = { incoming = it },
                    label = { Text("对方说") },
                    placeholder = { Text("例如：在干嘛呢？") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    enabled = !loading,
                )
                Spacer(Modifier.height(12.dp))
                V6CButton(
                    text = if (loading) "生成中…" else "生成 ${config.reply.candidates} 条回复",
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
                        replay += 1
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
                                        EchoLog.log(appCtx, "v6c generate ok: candidates=${r.candidates.size}")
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
                    primary = true,
                    enabled = !loading && incoming.isNotBlank(),
                    icon = if (loading) null else Icons.AutoMirrored.Filled.Send,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (error.isNotBlank()) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = error,
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.error,
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        // 动效参数：出现效果 + 入场粒度（切换即重播）
        ElasticIn(visible = true, delayMillis = 40, fromOffsetY = 6.dp) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                V6CPill(
                    text = "Blur in",
                    selected = effect == StreamEffect.BlurIn,
                    onClick = {
                        effect = StreamEffect.BlurIn
                        if (streamed.isNotBlank()) replay += 1
                    },
                )
                V6CPill(
                    text = "Rise",
                    selected = effect == StreamEffect.Rise,
                    onClick = {
                        effect = StreamEffect.Rise
                        if (streamed.isNotBlank()) replay += 1
                    },
                )
                V6CPill(
                    text = "逐字",
                    selected = unit == StreamUnit.Character,
                    onClick = {
                        unit = StreamUnit.Character
                        if (streamed.isNotBlank()) replay += 1
                    },
                )
                V6CPill(
                    text = "逐句",
                    selected = unit == StreamUnit.Phrase,
                    onClick = {
                        unit = StreamUnit.Phrase
                        if (streamed.isNotBlank()) replay += 1
                    },
                )
                V6CPill(
                    text = "回放",
                    selected = false,
                    leading = Icons.Default.Star,
                    onClick = { if (streamed.isNotBlank()) replay += 1 },
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        if (streamed.isBlank() && !loading && error.isBlank()) {
            // 迷你空状态（022）：小图标 + 标题 + 一句说明，不撑开页面
            V6CCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    V6CPill(text = "等待输入", selected = true, leading = Icons.Default.Edit)
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "还没有生成内容",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = scheme.onSurface,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "填好上方的「对方说」，点生成即可看到流式文字与 Agent 状态动画。",
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                )
            }
        } else {
            ElasticIn(visible = true, delayMillis = 60, fromOffsetY = 8.dp) {
                V6CCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AgentLoader(
                            state = when {
                                loading -> AgentState.Working
                                error.isNotBlank() -> AgentState.Error
                                else -> AgentState.Done
                            },
                            size = 24.dp,
                            label = when {
                                loading -> "生成中"
                                error.isNotBlank() -> "出错"
                                else -> "完成"
                            },
                            labelStyle = MaterialTheme.typography.labelMedium,
                        )
                        Spacer(Modifier.weight(1f))
                        V6CPill(text = if (effect == StreamEffect.BlurIn) "Blur in" else "Rise", selected = true)
                    }
                    Spacer(Modifier.height(10.dp))
                    if (streamed.isNotBlank()) {
                        StreamingText(
                            text = streamed,
                            style = MaterialTheme.typography.bodyLarge,
                            color = scheme.onSurface,
                            effect = effect,
                            unit = unit,
                            speedCps = V6CMotion.StreamSpeedCps,
                            showCaret = loading,
                            replayKey = replay,
                        )
                    } else if (loading) {
                        Text(
                            text = "正在等第一块内容…",
                            style = MaterialTheme.typography.bodyMedium,
                            color = scheme.onSurfaceVariant,
                        )
                    }
                }
            }

            if (candidates.size > 1) {
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "其余候选",
                    style = MaterialTheme.typography.labelMedium,
                    color = scheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(6.dp))
                candidates.drop(1).forEachIndexed { index, candidate ->
                    ElasticIn(visible = true, delayMillis = 80 + index * V6CMotion.StaggerMs, fromOffsetY = 8.dp) {
                        V6CCard(modifier = Modifier.fillMaxWidth()) {
                            V6CPill(text = candidate.strategy.label, selected = false)
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = candidate.text,
                                style = MaterialTheme.typography.bodyMedium,
                                color = scheme.onSurface,
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }
            }
        }
    }
}
