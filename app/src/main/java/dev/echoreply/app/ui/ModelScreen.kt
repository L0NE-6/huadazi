package dev.echoreply.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import dev.echoreply.app.EchoRepo
import dev.echoreply.core.config.EchoConfig
import dev.echoreply.core.llm.LlmClientFactory
import dev.echoreply.core.llm.LlmMessage
import dev.echoreply.core.llm.LlmRequest
import dev.echoreply.core.llm.ProviderPresets
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun ModelScreen(config: EchoConfig, repo: EchoRepo) {
    val scheme = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    var presetId by remember(config.model.presetId) { mutableStateOf(config.model.presetId) }
    var kind by remember(config.model.kind) { mutableStateOf(config.model.kind) }
    var endpoint by remember(config.model.endpoint) { mutableStateOf(config.model.endpoint) }
    var key by remember(config.model.key) { mutableStateOf(config.model.key) }
    var modelName by remember(config.model.name) { mutableStateOf(config.model.name) }
    var temperature by remember(config.model.temperature) { mutableFloatStateOf(config.model.temperature.toFloat()) }
    var testMsg by remember { mutableStateOf("") }
    var testing by remember { mutableStateOf(false) }

    var visionEnabled by remember(config.vision.enabled) { mutableStateOf(config.vision.enabled) }
    var visionEndpoint by remember(config.vision.endpoint) { mutableStateOf(config.vision.endpoint) }
    var visionKey by remember(config.vision.key) { mutableStateOf(config.vision.key) }
    var visionName by remember(config.vision.name) { mutableStateOf(config.vision.name) }

    var asrEnabled by remember(config.asr.enabled) { mutableStateOf(config.asr.enabled) }
    var asrEndpoint by remember(config.asr.endpoint) { mutableStateOf(config.asr.endpoint) }
    var asrKey by remember(config.asr.key) { mutableStateOf(config.asr.key) }
    var asrName by remember(config.asr.name) { mutableStateOf(config.asr.name) }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 24.dp),
    ) {
        EchoPageHeader(
            eyebrow = "MODEL",
            title = "模型与接口",
            subtitle = "BYOK：Key 只存本机，不上传。",
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 4.dp, top = 16.dp, bottom = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text("服务商", style = EchoType.small, color = scheme.onSurfaceVariant)
            Text(
                text = ProviderPresets.byId(presetId).label,
                style = EchoType.small,
                color = scheme.onSurfaceVariant,
            )
        }
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(ProviderPresets.all, key = { it.id }) { preset ->
                EchoPill(
                    text = preset.label,
                    selected = preset.id == presetId,
                    onClick = {
                        presetId = preset.id
                        kind = preset.kind
                        endpoint = preset.endpoint
                        modelName = preset.defaultModel
                    },
                )
            }
        }

        ModelGroupLabel("连接")
        EchoCard(modifier = Modifier.fillMaxWidth()) {
            EchoTextField(
                value = endpoint,
                onValueChange = { endpoint = it },
                label = "接口地址",
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(8.dp))
            SecretField(
                value = key,
                onValueChange = { key = it },
                label = "API Key",
            )
            Spacer(Modifier.height(8.dp))
            EchoTextField(
                value = modelName,
                onValueChange = { modelName = it },
                label = "模型名 / 接入点",
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "温度 %.2f".format(temperature),
                style = EchoType.body,
                color = scheme.onSurface,
            )
            Slider(
                value = temperature,
                onValueChange = { temperature = it },
                valueRange = 0f..1.5f,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                EchoSmallButton(
                    text = "保存",
                    onClick = {
                        repo.update {
                            it.copy(
                                model = it.model.copy(
                                    presetId = presetId,
                                    kind = kind,
                                    endpoint = endpoint.trim(),
                                    key = key.trim(),
                                    name = modelName.trim(),
                                    temperature = temperature.toDouble(),
                                ),
                                vision = it.vision.copy(
                                    enabled = visionEnabled,
                                    endpoint = visionEndpoint.trim(),
                                    key = visionKey.trim(),
                                    name = visionName.trim(),
                                ),
                                asr = it.asr.copy(
                                    enabled = asrEnabled,
                                    endpoint = asrEndpoint.trim(),
                                    key = asrKey.trim(),
                                    name = asrName.trim(),
                                ),
                            )
                        }
                        testMsg = "已保存"
                    },
                    modifier = Modifier.weight(1f),
                    primary = true,
                )
                EchoSmallButton(
                    text = if (testing) "测试中…" else "测试连接",
                    onClick = {
                        if (!testing) {
                            testing = true
                            testMsg = ""
                            scope.launch {
                                try {
                                    val cfg = config.model.copy(
                                        presetId = presetId,
                                        kind = kind,
                                        endpoint = endpoint.trim(),
                                        key = key.trim(),
                                        name = modelName.trim(),
                                        temperature = temperature.toDouble(),
                                    )
                                    val client = LlmClientFactory.create(cfg)
                                    val resp = withContext(Dispatchers.IO) {
                                        client.chat(
                                            LlmRequest(
                                                model = cfg.name,
                                                messages = listOf(LlmMessage("user", "只回复两个字：可用")),
                                                temperature = 0.0,
                                                maxTokens = 16,
                                                stream = false,
                                            ),
                                        )
                                    }
                                    testMsg = "连接成功：" + resp.text.take(60)
                                } catch (e: Exception) {
                                    testMsg = "连接失败：" + (e.message ?: e.javaClass.simpleName)
                                } finally {
                                    testing = false
                                }
                            }
                        }
                    },
                    modifier = Modifier.weight(1f),
                )
            }
            if (testMsg.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = testMsg,
                    style = EchoType.small,
                    color = when {
                        testMsg.startsWith("连接失败") -> scheme.error
                        testMsg == "已保存" -> scheme.secondary
                        else -> scheme.onSurfaceVariant
                    },
                )
            }
        }

        ModelGroupLabel("视觉识别（识图）")
        EchoCard(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "接口填 OpenAI 兼容的 /chat/completions 地址（Anthropic / Gemini 地址会自动识别）。",
                style = EchoType.small,
                color = scheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(4.dp))
            EchoSwitchRow(
                title = "启用识图",
                checked = visionEnabled,
                onChange = { visionEnabled = it },
            )
            EchoDivider()
            Spacer(Modifier.height(8.dp))
            EchoTextField(
                value = visionEndpoint,
                onValueChange = { visionEndpoint = it },
                label = "视觉接口地址",
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(8.dp))
            SecretField(
                value = visionKey,
                onValueChange = { visionKey = it },
                label = "视觉 API Key",
            )
            Spacer(Modifier.height(8.dp))
            EchoTextField(
                value = visionName,
                onValueChange = { visionName = it },
                label = "视觉模型名",
                modifier = Modifier.fillMaxWidth(),
            )
        }

        ModelGroupLabel("语音识别（ASR）")
        EchoCard(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "接口填 OpenAI 兼容的 /audio/transcriptions 地址。",
                style = EchoType.small,
                color = scheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(4.dp))
            EchoSwitchRow(
                title = "启用语音识别",
                checked = asrEnabled,
                onChange = { asrEnabled = it },
            )
            EchoDivider()
            Spacer(Modifier.height(8.dp))
            EchoTextField(
                value = asrEndpoint,
                onValueChange = { asrEndpoint = it },
                label = "ASR 接口地址",
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(8.dp))
            SecretField(
                value = asrKey,
                onValueChange = { asrKey = it },
                label = "ASR API Key",
            )
            Spacer(Modifier.height(8.dp))
            EchoTextField(
                value = asrName,
                onValueChange = { asrName = it },
                label = "ASR 模型名",
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Spacer(Modifier.height(8.dp))
    }
}

/** 分组标签：小号灰字，贴在白色卡片上方。 */
@Composable
private fun ModelGroupLabel(text: String) {
    val scheme = MaterialTheme.colorScheme
    Text(
        text = text,
        style = EchoType.small,
        color = scheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 4.dp, top = 18.dp, bottom = 6.dp),
    )
}

/** 敏感字段：掩码显示（EchoTextField 不暴露 visualTransformation，这里用同款输入框）。 */
@Composable
private fun SecretField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
) {
    val scheme = MaterialTheme.colorScheme
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(text = label, style = EchoType.small) },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        visualTransformation = PasswordVisualTransformation(),
        shape = RoundedCornerShape(14.dp),
        textStyle = EchoType.body,
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = scheme.onSurface,
            unfocusedTextColor = scheme.onSurface,
            focusedContainerColor = scheme.surface,
            unfocusedContainerColor = scheme.surface,
            cursorColor = scheme.primary,
            focusedBorderColor = scheme.primary,
            unfocusedBorderColor = scheme.outline,
            focusedLabelColor = scheme.primary,
            unfocusedLabelColor = scheme.onSurfaceVariant,
        ),
    )
}
