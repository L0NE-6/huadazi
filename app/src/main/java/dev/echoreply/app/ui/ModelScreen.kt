package dev.echoreply.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import dev.echoreply.app.EchoRepo
import dev.echoreply.core.config.EchoConfig
import dev.echoreply.core.llm.LlmClientFactory
import dev.echoreply.core.llm.LlmMessage
import dev.echoreply.core.llm.LlmRequest
import dev.echoreply.core.llm.ModelCatalogFetcher
import dev.echoreply.core.llm.ProviderPresets
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** 协议下拉的三个选项：值 → 显示名。 */
private val PROTOCOLS = listOf(
    "openai-compatible" to "OpenAI Chat Completions",
    "anthropic" to "Anthropic Messages",
    "gemini" to "Gemini generateContent",
)

private fun protocolLabel(kind: String): String =
    PROTOCOLS.firstOrNull { it.first == kind }?.second ?: PROTOCOLS.first().second

@Composable
fun ModelScreen(config: EchoConfig, repo: EchoRepo) {
    val scheme = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()

    // ---- 通用状态 ----
    var presetId by remember(config.model.presetId) { mutableStateOf(config.model.presetId) }
    var kind by remember(config.model.kind) { mutableStateOf(config.model.kind) }
    var endpoint by remember(config.model.endpoint) { mutableStateOf(config.model.endpoint) }
    var key by remember(config.model.key) { mutableStateOf(config.model.key) }
    var modelName by remember(config.model.name) { mutableStateOf(config.model.name) }
    var temperature by remember(config.model.temperature) { mutableFloatStateOf(config.model.temperature.toFloat()) }
    var testMsg by remember { mutableStateOf("") }
    var testing by remember { mutableStateOf(false) }

    // ---- 自定义模型 API 状态 ----
    var customMode by remember(config.model.customApi) { mutableStateOf(config.model.customApi) }
    var providerId by remember(config.model.providerId) { mutableStateOf(config.model.providerId) }
    var providerName by remember(config.model.providerName) { mutableStateOf(config.model.providerName) }
    var catalog by remember(config.model.catalog) { mutableStateOf(config.model.catalog) }
    var fetched by remember { mutableStateOf<List<String>>(emptyList()) }
    var newModel by remember { mutableStateOf("") }
    var fetching by remember { mutableStateOf(false) }
    var fetchMsg by remember { mutableStateOf("") }

    var visionEnabled by remember(config.vision.enabled) { mutableStateOf(config.vision.enabled) }
    var visionEndpoint by remember(config.vision.endpoint) { mutableStateOf(config.vision.endpoint) }
    var visionKey by remember(config.vision.key) { mutableStateOf(config.vision.key) }
    var visionName by remember(config.vision.name) { mutableStateOf(config.vision.name) }

    var asrEnabled by remember(config.asr.enabled) { mutableStateOf(config.asr.enabled) }
    var asrEndpoint by remember(config.asr.endpoint) { mutableStateOf(config.asr.endpoint) }
    var asrKey by remember(config.asr.key) { mutableStateOf(config.asr.key) }
    var asrName by remember(config.asr.name) { mutableStateOf(config.asr.name) }

    /** 当前表单对应的 ModelConfig（保存与测试连接共用）。 */
    fun currentModel(): dev.echoreply.core.config.ModelConfig = config.model.copy(
        presetId = if (customMode) "custom" else presetId,
        kind = kind,
        endpoint = endpoint.trim(),
        key = key.trim(),
        name = modelName.trim(),
        temperature = temperature.toDouble(),
        customApi = customMode,
        providerId = providerId.trim(),
        providerName = providerName.trim(),
        catalog = catalog,
    )

    val doSave: () -> Unit = {
        repo.update {
            it.copy(
                model = currentModel(),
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
    }

    val doTest: () -> Unit = {
        if (!testing) {
            testing = true
            testMsg = ""
            scope.launch {
                try {
                    val cfg = currentModel()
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
    }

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

        // ---- 模式切换：第三方服务商 / 自定义模型 API ----
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            EchoPill(
                text = "第三方模型提供商",
                selected = !customMode,
                onClick = { customMode = false },
            )
            EchoPill(
                text = "自定义模型 API",
                selected = customMode,
                onClick = { customMode = true },
            )
        }

        if (!customMode) {
            // ================= 第三方模型提供商（预设） =================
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
                TemperatureSlider(temperature) { temperature = it }
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    EchoSmallButton(text = "保存", onClick = doSave, modifier = Modifier.weight(1f), primary = true)
                    EchoSmallButton(
                        text = if (testing) "测试中…" else "测试连接",
                        onClick = doTest,
                        modifier = Modifier.weight(1f),
                    )
                }
                TestMessage(testMsg)
            }
        } else {
            // ================= 自定义模型 API =================
            Text(
                text = "连接中转站、自部署服务或其他兼容 OpenAI / Anthropic / Gemini 协议的接口，需填写 API 地址、协议和模型。",
                style = EchoType.small,
                color = scheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp, top = 10.dp, bottom = 2.dp),
            )

            ModelGroupLabel("提供商")
            EchoCard(modifier = Modifier.fillMaxWidth()) {
                EchoTextField(
                    value = providerId,
                    onValueChange = { providerId = it },
                    label = "Provider ID",
                    placeholder = "acme-gateway",
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    text = "以小写字母开头的标识，在请求中唯一标识该提供商，并用于派生凭据名。",
                    style = EchoType.small,
                    color = scheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 4.dp, top = 4.dp),
                )
                Spacer(Modifier.height(8.dp))
                EchoTextField(
                    value = providerName,
                    onValueChange = { providerName = it },
                    label = "显示名称",
                    placeholder = "显示名称",
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            ModelGroupLabel("接口")
            EchoCard(modifier = Modifier.fillMaxWidth()) {
                EchoTextField(
                    value = endpoint,
                    onValueChange = { endpoint = it },
                    label = "API 地址",
                    placeholder = "https://gateway.example/v1",
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                Text("API 协议", style = EchoType.small, color = scheme.onSurfaceVariant, modifier = Modifier.padding(start = 4.dp))
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for ((value, label) in PROTOCOLS) {
                        EchoPill(
                            text = label,
                            selected = kind == value,
                            onClick = { kind = value },
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "当前：${protocolLabel(kind)}",
                    style = EchoType.small,
                    color = scheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 4.dp),
                )
                Spacer(Modifier.height(8.dp))
                SecretField(
                    value = key,
                    onValueChange = { key = it },
                    label = "API 密钥",
                )
                Spacer(Modifier.height(8.dp))
                EchoTextField(
                    value = modelName,
                    onValueChange = { modelName = it },
                    label = "当前模型（目录外 ID 也可直接填写）",
                    placeholder = "例如 gpt-4o-mini",
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            ModelGroupLabel("模型目录")
            EchoCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (catalog.isEmpty()) "未选择模型" else "已选 ${catalog.size} 个模型",
                        style = EchoType.small,
                        color = scheme.onSurfaceVariant,
                    )
                    EchoSmallButton(
                        text = if (fetching) "获取中…" else "获取可用模型",
                        onClick = {
                            if (!fetching) {
                                val ep = endpoint.trim()
                                if (ep.isEmpty()) {
                                    fetchMsg = "请先填写 API 地址"
                                } else {
                                    fetching = true
                                    fetchMsg = ""
                                    val k = kind
                                    val kk = key
                                    scope.launch {
                                        try {
                                            val list = withContext(Dispatchers.IO) {
                                                ModelCatalogFetcher.fetch(k, ep, kk)
                                            }
                                            fetched = list
                                            fetchMsg = if (list.isEmpty()) "未获取到模型（接口返回为空）" else "获取到 ${list.size} 个模型"
                                        } catch (e: Exception) {
                                            fetchMsg = "获取失败：" + (e.message ?: e.javaClass.simpleName)
                                        } finally {
                                            fetching = false
                                        }
                                    }
                                }
                            }
                        },
                    )
                }

                val allModels = (fetched + catalog).distinct()
                if (allModels.isEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = scheme.surfaceContainer,
                        border = BorderStroke(1.dp, scheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "模型选择器中将不显示任何模型；目录外 ID 仍可直接发送。",
                            style = EchoType.small,
                            color = scheme.onSurfaceVariant,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                } else {
                    Spacer(Modifier.height(4.dp))
                    for (id in allModels) {
                        val checked = catalog.contains(id)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { modelName = id },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { on ->
                                    catalog = if (on) (catalog + id).distinct() else catalog - id
                                },
                                colors = CheckboxDefaults.colors(
                                    checkedColor = scheme.primary,
                                    checkmarkColor = scheme.onPrimary,
                                    uncheckedColor = scheme.outline,
                                ),
                            )
                            Text(
                                text = id,
                                style = EchoType.body,
                                color = if (modelName == id) scheme.primary else scheme.onSurface,
                                modifier = Modifier.weight(1f),
                            )
                            if (modelName == id) {
                                Text("当前", style = EchoType.small, color = scheme.primary)
                            }
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))
                EchoDivider()
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedTextField(
                        value = newModel,
                        onValueChange = { newModel = it },
                        label = { Text("添加模型 ID", style = EchoType.small) },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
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
                    EchoSmallButton(
                        text = "添加",
                        onClick = {
                            val id = newModel.trim()
                            if (id.isNotEmpty()) {
                                catalog = (catalog + id).distinct()
                                if (modelName.isBlank()) modelName = id
                                newModel = ""
                            }
                        },
                    )
                }
                if (fetchMsg.isNotBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = fetchMsg,
                        style = EchoType.small,
                        color = if (fetchMsg.startsWith("获取失败")) scheme.error else scheme.onSurfaceVariant,
                    )
                }
            }

            ModelGroupLabel("连接")
            EchoCard(modifier = Modifier.fillMaxWidth()) {
                TemperatureSlider(temperature) { temperature = it }
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    EchoSmallButton(text = "保存", onClick = doSave, modifier = Modifier.weight(1f), primary = true)
                    EchoSmallButton(
                        text = if (testing) "测试中…" else "测试连接",
                        onClick = doTest,
                        modifier = Modifier.weight(1f),
                    )
                }
                TestMessage(testMsg)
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

@Composable
private fun TemperatureSlider(value: Float, onChange: (Float) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Text(
        text = "温度 %.2f".format(value),
        style = EchoType.body,
        color = scheme.onSurface,
    )
    Slider(
        value = value,
        onValueChange = onChange,
        valueRange = 0f..1.5f,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun TestMessage(testMsg: String) {
    val scheme = MaterialTheme.colorScheme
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
