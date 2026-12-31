package dev.echoreply.app.ui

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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.echoreply.app.EchoRepo
import dev.echoreply.core.config.EchoConfig
import dev.echoreply.core.data.EchoStore
import dev.echoreply.core.prompt.StylePresets

@Composable
fun HomeScreen(config: EchoConfig, repo: EchoRepo, onNavigate: (Int) -> Unit) {
    val ctx = LocalContext.current
    val usage = remember { EchoStore(ctx).usageToday() }
    val scheme = MaterialTheme.colorScheme

    val scopeText = buildList {
        if (config.reply.scope.privateChat) add("私聊")
        if (config.reply.scope.groupChat) add("群聊")
        if (config.reply.scope.official) add("公众号")
    }.joinToString(" · ").ifBlank { "未设置" }

    val keyReady = config.model.key.isNotBlank()
    val modelConfigured = config.model.name.isNotBlank()
    val styleLabel = StylePresets.byId(config.reply.style).label

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 24.dp),
    ) {
        EchoPageHeader(
            eyebrow = "CHAT · 回声",
            title = "话搭子",
            subtitle = "本地优先 · BYOK · 开源",
        )

        Spacer(Modifier.height(18.dp))

        // 状态卡：primaryContainer 底（类似 KernelSU 首页的「工作中」卡）
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = scheme.primaryContainer,
            tonalElevation = 0.dp,
            shadowElevation = 0.5.dp,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (modelConfigured) "已就绪" else "未配置模型",
                        style = EchoType.headline.copy(fontSize = 20.sp, fontWeight = FontWeight.Bold),
                        color = scheme.onPrimaryContainer,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "今日回复 $usage 次",
                        style = EchoType.small,
                        color = scheme.onPrimaryContainer,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "支持宿主 15 个",
                        style = EchoType.small,
                        color = scheme.onPrimaryContainer,
                    )
                }
                Spacer(Modifier.width(12.dp))
                Icon(
                    imageVector = if (modelConfigured) Icons.Default.Check else Icons.Default.Warning,
                    contentDescription = null,
                    tint = scheme.onPrimaryContainer,
                    modifier = Modifier.size(56.dp),
                )
            }
        }

        // 快捷入口
        EchoSectionLabel("快捷入口")
        EchoCard {
            EchoRow(
                icon = Icons.Default.Edit,
                title = "去试答",
                showChevron = true,
                onClick = { onNavigate(1) },
            )
            EchoDivider()
            EchoRow(
                icon = Icons.Default.Star,
                title = "配置模型",
                showChevron = true,
                onClick = { onNavigate(2) },
            )
            EchoDivider()
            EchoRow(
                icon = Icons.Default.Settings,
                title = "打开设置",
                showChevron = true,
                onClick = { onNavigate(3) },
            )
        }

        // 当前方案
        EchoSectionLabel("当前方案")
        EchoCard {
            EchoRow(
                title = "人设",
                subtitle = "语气 · $styleLabel",
                value = config.reply.persona.ifBlank { "未设置" },
            )
            EchoDivider()
            EchoRow(
                title = "自动发送",
                value = if (config.reply.autoSend) "开" else "关",
            )
            EchoDivider()
            EchoRow(
                title = "生效范围",
                value = scopeText,
            )
        }

        // 检查
        EchoSectionLabel("检查")
        EchoCard {
            EchoRow(
                title = "模型 Key 已配置",
                value = if (keyReady) "✓" else "—",
            )
            EchoDivider()
            EchoRow(
                title = "支持宿主",
                value = "15 个",
            )
            EchoDivider()
            EchoRow(
                title = "版本",
                value = "1.5.0",
            )
        }
    }
}
