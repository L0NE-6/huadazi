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

/** Google Gemini generateContent 视觉客户端（inline_data + key 查询参数）。 */
class GeminiVisionClient(
    private val http: OkHttpClient = LlmClientFactory.defaultHttp(),
) : VisionClient {

    private val json = Json { ignoreUnknownKeys = true }
    private val mediaType = "application/json; charset=utf-8".toMediaType()

    private fun urlFor(endpoint: String, apiKey: String, model: String): String {
        val base = endpoint.ifBlank { ProviderPresets.GEMINI_ENDPOINT }
        val withModel = base.replace("{model}", model)
        if (withModel.contains("key=")) return withModel
        val sep = if (withModel.contains("?")) "&" else "?"
        return "$withModel${sep}key=$apiKey"
    }

    override suspend fun describe(
        endpoint: String,
        apiKey: String,
        model: String,
        imageBase64: String,
        mime: String,
        prompt: String,
    ): String = withContext(Dispatchers.IO) {
        val payload = buildJsonObject {
            putJsonArray("contents") {
                addJsonObject {
                    put("role", "user")
                    putJsonArray("parts") {
                        addJsonObject {
                            putJsonObject("inline_data") {
                                put("mime_type", mime)
                                put("data", imageBase64)
                            }
                        }
                        addJsonObject { put("text", prompt) }
                    }
                }
            }
        }
        val request = Request.Builder()
            .url(urlFor(endpoint, apiKey, model))
            .post(payload.toString().toRequestBody(mediaType))
            .build()
        http.newCall(request).execute().use { resp ->
            val text = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) throw LlmException("HTTP ${resp.code}: ${text.take(300)}", resp.code)
            val content = runCatching {
                json.parseToJsonElement(text).jsonObject["candidates"]?.jsonArray?.firstOrNull()
                    ?.jsonObject?.get("content")?.jsonObject?.get("parts")?.jsonArray?.firstOrNull()
                    ?.jsonObject?.get("text")?.jsonPrimitive?.contentOrNull
            }.getOrNull().orEmpty()
            if (content.isBlank()) throw LlmException("空响应: ${text.take(300)}", resp.code)
            content
        }
    }
}
