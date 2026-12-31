package dev.echoreply.core.llm

import dev.echoreply.core.config.ModelConfig
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

object LlmClientFactory {

    fun create(config: ModelConfig): LlmClient = create(config.kind, config.endpoint, config.key)

    fun create(kind: String, endpoint: String, key: String, http: OkHttpClient = defaultHttp()): LlmClient =
        when (kind) {
            "anthropic" -> AnthropicClient(endpoint.ifBlank { ProviderPresets.ANTHROPIC_ENDPOINT }, key, http)
            "gemini" -> GeminiClient(endpoint.ifBlank { ProviderPresets.GEMINI_ENDPOINT }, key, http)
            else -> OpenAiCompatClient(endpoint, key, http)
        }

    fun defaultHttp(): OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()
}
