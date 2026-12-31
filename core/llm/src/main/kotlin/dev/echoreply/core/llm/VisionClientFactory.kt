package dev.echoreply.core.llm

/** 根据用户填写的 endpoint 选择视觉协议：Anthropic / Gemini / OpenAI 兼容。 */
object VisionClientFactory {

    fun create(endpoint: String): VisionClient {
        val lower = endpoint.lowercase()
        return when {
            lower.contains("anthropic") -> AnthropicVisionClient()
            lower.contains("generativelanguage") || lower.contains("gemini") -> GeminiVisionClient()
            else -> OpenAiVisionClient()
        }
    }
}
