package dev.echoreply.core.llm

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

/** Anthropic Messages API 视觉客户端（base64 image source）。 */
class AnthropicVisionClient(
    private val http: OkHttpClient = LlmClientFactory.defaultHttp(),
) : VisionClient {

    private val json = Json { ignoreUnknownKeys = true }
    private val mediaType = "application/json; charset=utf-8".toMediaType()

    override suspend fun describe(
        endpoint: String,
        apiKey: String,
        model: String,
        imageBase64: String,
        mime: String,
        prompt: String,
    ): String = withContext(Dispatchers.IO) {
        val url = endpoint.ifBlank { ProviderPresets.ANTHROPIC_ENDPOINT }
        val payload = buildJsonObject {
            put("model", model)
            put("max_tokens", 300)
            putJsonArray("messages") {
                addJsonObject {
                    put("role", "user")
                    putJsonArray("content") {
                        addJsonObject {
                            put("type", "image")
                            putJsonObject("source") {
                                put("type", "base64")
                                put("media_type", mime)
                                put("data", imageBase64)
                            }
                        }
                        addJsonObject {
                            put("type", "text")
                            put("text", prompt)
                        }
                    }
                }
            }
        }
        val request = Request.Builder()
            .url(url)
            .header("x-api-key", apiKey)
            .header("anthropic-version", "2023-06-01")
            .header("content-type", "application/json")
            .post(payload.toString().toRequestBody(mediaType))
            .build()
        http.newCall(request).execute().use { resp ->
            val text = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) throw LlmException("HTTP ${resp.code}: ${text.take(300)}", resp.code)
            val content = runCatching {
                json.parseToJsonElement(text).jsonObject["content"]?.jsonArray?.firstOrNull()
                    ?.jsonObject?.get("text")?.jsonPrimitive?.contentOrNull
            }.getOrNull().orEmpty()
            if (content.isBlank()) throw LlmException("空响应: ${text.take(300)}", resp.code)
            content
        }
    }
}
