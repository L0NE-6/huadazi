package dev.echoreply.core.config

import kotlinx.serialization.Serializable

/** 模型接口配置（BYOK：用户自己的 Key，本地保存）。 */
@Serializable
data class ModelConfig(
    val presetId: String = "deepseek",
    val kind: String = "openai-compatible",
    val endpoint: String = "https://api.deepseek.com/v1/chat/completions",
    val key: String = "",
    val name: String = "deepseek-chat",
    val temperature: Double = 0.7,
    val maxTokens: Int = 700,
    val stream: Boolean = true,
)

@Serializable
data class VisionConfig(
    val enabled: Boolean = false,
    val endpoint: String = "",
    val key: String = "",
    val name: String = "",
)

@Serializable
data class AsrConfig(
    val enabled: Boolean = false,
    val endpoint: String = "",
    val key: String = "",
    val name: String = "",
)

@Serializable
data class ScopeConfig(
    val privateChat: Boolean = true,
    val groupChat: Boolean = false,
    val official: Boolean = false,
)

@Serializable
data class ReplyConfig(
    val style: String = "concise",
    val persona: String = "",
    val strategies: List<String> = listOf("safe", "follow", "push"),
    val candidates: Int = 3,
    val autoSend: Boolean = false,
    val scope: ScopeConfig = ScopeConfig(),
)

@Serializable
data class MomentsConfig(
    val autoRefresh: Boolean = false,
    val keywordFilter: List<String> = emptyList(),
    val hideAds: Boolean = false,
    val hideVisitor: Boolean = false,
    val autoComment: Boolean = false,
    val monitorContacts: List<String> = emptyList(),
    val autoEnter: Boolean = false,
    val disableVideoAutoplay: Boolean = false,
)

@Serializable
data class HooksConfig(
    val antiRecall: Boolean = true,
    val recallArchive: Boolean = true,
    val moments: MomentsConfig = MomentsConfig(),
    val autoGreet: Boolean = false,
    val autoComment: Boolean = false,
    val greetText: String = "",
    val groupQa: Boolean = false,
    val autoAnswerCall: Boolean = false,
    val autoHangupCall: Boolean = false,
    val historySyncUrl: String = "",
    val quizEnabled: Boolean = false,
)

@Serializable
data class PrivacyConfig(
    val localOnly: Boolean = true,
    val logUpload: Boolean = false,
)

/** 顶层配置（schema=1）。宿主通过 ContentProvider 读取本 JSON。 */
@Serializable
data class EchoConfig(
    val schema: Int = 1,
    val updatedAt: Long = 0L,
    val model: ModelConfig = ModelConfig(),
    val vision: VisionConfig = VisionConfig(),
    val asr: AsrConfig = AsrConfig(),
    val reply: ReplyConfig = ReplyConfig(),
    val hooks: HooksConfig = HooksConfig(),
    val privacy: PrivacyConfig = PrivacyConfig(),
)
