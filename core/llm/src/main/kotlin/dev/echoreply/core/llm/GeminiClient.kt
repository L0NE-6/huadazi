package dev.echoreply.core.llm

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.addJsonObject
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
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody

/** Google Gemini generateContent 客户端（流式用一次性返回模拟）。 */
class GeminiClient(
    private val endpoint: String,
    private val apiKey: String,
    private val http: OkHttpClient,
) : LlmClient {

    private val json = Json { ignoreUnknownKeys = true }
    private val mediaType = "application/json; charset=utf-8".toMediaType()

    private fun urlFor(model: String): String {
        val base = endpoint.ifBlank { ProviderPresets.GEMINI_ENDPOINT }
        val withModel = base.replace("{model}", model)
        if (withModel.contains("key=")) return withModel
        val sep = if (withModel.contains("?")) "&" else "?"
        return "$withModel${sep}key=$apiKey"
    }

    override suspend fun chat(req: LlmRequest): LlmResponse = withContext(Dispatchers.IO) {
        val request = Request.Builder().url(urlFor(req.model)).post(buildBody(req)).build()
        http.newCall(request).execute().use { resp ->
            val text = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) throw LlmException("HTTP ${resp.code}: ${text.take(300)}", resp.code)
            val content = runCatching {
                json.parseToJsonElement(text).jsonObject["candidates"]?.jsonArray?.firstOrNull()
                    ?.jsonObject?.get("content")?.jsonObject?.get("parts")?.jsonArray?.firstOrNull()
                    ?.jsonObject?.get("text")?.jsonPrimitive?.contentOrNull
            }.getOrNull().orEmpty()
            if (content.isBlank()) throw LlmException("空响应: ${text.take(300)}", resp.code)
            LlmResponse(content, text)
        }
    }

    override suspend fun chatStream(req: LlmRequest, onDelta: (String) -> Unit): LlmResponse {
        val resp = chat(req)
        onDelta(resp.text)
        return resp
    }

    private fun buildBody(req: LlmRequest): RequestBody {
        val system = req.messages.filter { it.role == "system" }.joinToString("\n\n") { it.content }
        val dialog = req.messages.filter { it.role != "system" }
        val payload = buildJsonObject {
            if (system.isNotBlank()) {
                putJsonObject("systemInstruction") {
                    putJsonArray("parts") { addJsonObject { put("text", system) } }
                }
            }
            putJsonArray("contents") {
                for (m in dialog) addJsonObject {
                    put("role", if (m.role == "assistant") "model" else "user")
                    putJsonArray("parts") { addJsonObject { put("text", m.content) } }
                }
            }
            putJsonObject("generationConfig") {
                put("temperature", req.temperature)
                put("maxOutputTokens", req.maxTokens)
            }
        }
        return payload.toString().toRequestBody(mediaType)
    }
}
