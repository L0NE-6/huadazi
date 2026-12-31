package dev.echoreply.app.ui.v6c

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.echoreply.app.EchoRepo
import dev.echoreply.core.config.EchoConfig
import dev.echoreply.core.data.EchoStore
import dev.echoreply.core.prompt.StylePresets

/** 首页示例回复（演示流式文字：Blur in + 逐字）。 */
private const val V6C_SAMPLE_REPLY: String =
    "先别急着解释，我把话说到你最舒服的分寸上——要试哪一句？"

/** 首页流式演示速度：36 字/秒（比正式 110 字/秒慢，方便肉眼看清逐字节奏）。 */
private const val V6C_DEMO_SPEED_CPS: Float = 36f

/** 版本号（与 app/build.gradle.kts 的 versionName 1.6.0 对齐）。 */
private const val V6C_VERSION: String = "1.6.0"

/** 快捷入口数据：图标 + 标题 + 说明 + 目标 tab 下标。 */
private data class V6CQuickEntry(
    val icon: ImageVector,
    val title: String,
    val desc: String,
    val tab: Int,
)

/**
 * v6c 总览页。
 *
 * 动效即主题：
 * 1. 进入时 6 个区块按 40ms 级错开，走 [ElasticIn]（spring 阻尼比 0.68，透明度先于缩放完成）；
 * 2. 今日回复用 [AnimatedNumber]（首次从 0 数到目标，之后变化时 1.21× 弹动 + 420ms 回落）；
 * 3. 模型状态用 [AgentLoader]（已就绪 = Done 写对勾 / 待配置 = Waiting 慢速玫瑰线）；
 * 4. 示例回复用 [StreamingText]（Blur in 逐字，末尾光标闪烁，可点「回放」重播）；
 * 5. 版本 1.6.0 收尾。
 */
@Suppress("UNUSED_PARAMETER")
@Composable
fun V6CHome(config: EchoConfig, repo: EchoRepo, onNavigate: (Int) -> Unit) {
    val ctx = LocalContext.current
    val scheme = MaterialTheme.colorScheme

    val usage = remember(config.updatedAt) { EchoStore(ctx).usageToday() }
    val modelReady = config.model.key.isNotBlank() &&
        config.model.endpoint.isNotBlank() &&
        config.model.name.isNotBlank()
    val modelName = config.model.name.ifBlank { "未配置" }
    val styleLabel = remember(config.reply.style) { StylePresets.byId(config.reply.style).label }

    // 进入动画：首帧后把 entered 置 true，各区块按 delayMillis 依次弹性入场
    var entered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { entered = true }

    // 示例回复的流式状态：replay 变化即整段重播
    var replay by remember { mutableIntStateOf(0) }
    var demoDone by remember { mutableStateOf(false) }
    LaunchedEffect(replay) { demoDone = false }

    val quickEntries = listOf(
        V6CQuickEntry(Icons.Default.Edit, "去试答", "输入一句话，看它逐字浮现", 1),
        V6CQuickEntry(Icons.Default.Star, "配置模型", "接口、Key 与模型名（当前 $modelName）", 2),
        V6CQuickEntry(Icons.Default.Settings, "打开设置", "回复语气、范围与钩子", 3),
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 28.dp),
    ) {
        // 1. 大标题 + 版本胶囊
        ElasticIn(visible = entered, delayMillis = 0, fromOffsetY = 8.dp) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "ECHOREPLY · 动效与流式",
                        style = MaterialTheme.typography.labelMedium,
                        color = scheme.primary,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "话搭子",
                        style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
                        color = scheme.onBackground,
                    )
                }
                V6CPill(text = "v$V6C_VERSION", selected = true)
            }
        }

        Spacer(Modifier.height(16.dp))

        // 2. 今日回复（AnimatedNumber）+ 模型状态（AgentLoader）
        ElasticIn(visible = entered, delayMillis = 40, fromOffsetY = 10.dp) {
            V6CCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "今日回复",
                            style = MaterialTheme.typography.labelMedium,
                            color = scheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(2.dp))
                        Row(verticalAlignment = Alignment.Bottom) {
                            AnimatedNumber(
                                value = usage,
                                style = MaterialTheme.typography.headlineLarge.copy(
                                    fontSize = 44.sp,
                                    lineHeight = 48.sp,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = scheme.onSurface,
                                pop = true,
                                countFromZero = true,
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "次",
                                style = MaterialTheme.typography.bodyMedium,
                                color = scheme.onSurfaceVariant,
                                modifier = Modifier.padding(bottom = 8.dp),
                            )
                        }
                    }
                    AgentLoader(
                        state = if (modelReady) AgentState.Done else AgentState.Waiting,
                        size = 34.dp,
                        ink = scheme.onSurface,
                        showLabel = true,
                        label = if (modelReady) "已就绪" else "待配置",
                        labelStyle = MaterialTheme.typography.labelMedium,
                    )
                }
                Spacer(Modifier.height(12.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    V6CPill(text = "模型 · $modelName", selected = false)
                    V6CPill(text = "语气 · $styleLabel", selected = false)
                }
                if (usage == 0) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "今天还没有回复记录，去「试答」生成第一条。",
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant,
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        // 3. 流式文字演示（Blur in 逐字 + 光标 + 回放）
        ElasticIn(visible = entered, delayMillis = 90, fromOffsetY = 10.dp) {
            V6CCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AgentLoader(
                        state = if (demoDone) AgentState.Done else AgentState.Working,
                        size = 22.dp,
                        ink = scheme.onSurface,
                        showLabel = true,
                        label = if (demoDone) "已就绪" else "生成中",
                        labelStyle = MaterialTheme.typography.labelMedium,
                    )
                    Spacer(Modifier.weight(1f))
                    V6CPill(
                        text = "回放",
                        selected = false,
                        leading = Icons.Default.Refresh,
                        onClick = { replay += 1 },
                    )
                }
                Spacer(Modifier.height(10.dp))
                StreamingText(
                    text = V6C_SAMPLE_REPLY,
                    style = MaterialTheme.typography.bodyLarge,
                    color = scheme.onSurface,
                    effect = StreamEffect.BlurIn,
                    unit = StreamUnit.Character,
                    speedCps = V6C_DEMO_SPEED_CPS,
                    showCaret = !demoDone,
                    replayKey = replay,
                    onFinished = { demoDone = true },
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "Blur in · 逐字 · ${V6C_DEMO_SPEED_CPS.toInt()} 字/秒 · 模糊先于淡入清零",
                    style = MaterialTheme.typography.labelSmall,
                    color = scheme.onSurfaceVariant,
                )
            }
        }

        Spacer(Modifier.height(18.dp))

        // 4. 快捷入口（ElasticIn 依次入场）
        Text(
            text = "快捷入口",
            style = MaterialTheme.typography.labelMedium,
            color = scheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 4.dp, bottom = 8.dp),
        )
        quickEntries.forEachIndexed { index, entry ->
            ElasticIn(
                visible = entered,
                delayMillis = 140 + index * V6CMotion.StaggerMs,
                fromOffsetY = 10.dp,
            ) {
                V6CCard(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { onNavigate(entry.tab) },
                    contentPadding = PaddingValues(14.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = scheme.surfaceContainerHigh,
                            contentColor = scheme.primary,
                            modifier = Modifier.size(36.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = entry.icon,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = entry.title,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = scheme.onSurface,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = entry.desc,
                                style = MaterialTheme.typography.bodySmall,
                                color = scheme.onSurfaceVariant,
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = scheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }

        Spacer(Modifier.height(10.dp))

        // 5. 版本收尾
        ElasticIn(visible = entered, delayMillis = 140 + quickEntries.size * V6CMotion.StaggerMs, fromOffsetY = 6.dp) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = "话搭子 $V6C_VERSION",
                    style = MaterialTheme.typography.labelMedium,
                    color = scheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "v6c · 动效与流式（Motion / Streaming AI）",
                    style = MaterialTheme.typography.labelSmall,
                    color = scheme.onSurfaceVariant.copy(alpha = 0.7f),
                )
            }
        }
    }
}
