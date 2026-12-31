package dev.echoreply.core.llm

data class LlmMessage(val role: String, val content: String)

data class LlmRequest(
    val model: String,
    val messages: List<LlmMessage>,
    val temperature: Double = 0.7,
    val maxTokens: Int = 700,
    val stream: Boolean = false,
)

data class LlmResponse(val text: String, val raw: String = "")

class LlmException(message: String, val statusCode: Int = -1) : Exception(message)
