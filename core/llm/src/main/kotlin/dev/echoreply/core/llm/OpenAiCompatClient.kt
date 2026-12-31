package dev.echoreply.core.llm

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody

/** OpenAI 兼容 /chat/completions 客户端（支持流式 SSE）。 */
class OpenAiCompatClient(
    private val endpoint: String,
    private val apiKey: String,
    private val http: OkHttpClient,
) : LlmClient {

    private val json = Json { ignoreUnknownKeys = true }
    private val mediaType = "application/json; charset=utf-8".toMediaType()

    override suspend fun chat(req: LlmRequest): LlmResponse = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url(endpoint)
            .header("Authorization", "Bearer $apiKey")
            .post(buildBody(req, stream = false))
            .build()
        http.newCall(request).execute().use { resp ->
            val text = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) throw LlmException("HTTP ${resp.code}: ${text.take(300)}", resp.code)
            val content = runCatching {
                json.parseToJsonElement(text).jsonObject["choices"]?.jsonArray?.firstOrNull()
                    ?.jsonObject?.get("message")?.jsonObject?.get("content")?.jsonPrimitive?.contentOrNull
            }.getOrNull().orEmpty()
            if (content.isBlank()) throw LlmException("空响应: ${text.take(300)}", resp.code)
            LlmResponse(content, text)
        }
    }

    override suspend fun chatStream(req: LlmRequest, onDelta: (String) -> Unit): LlmResponse = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url(endpoint)
            .header("Authorization", "Bearer $apiKey")
            .header("Accept", "text/event-stream")
            .post(buildBody(req, stream = true))
            .build()
        http.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) {
                val err = resp.body?.string().orEmpty()
                throw LlmException("HTTP ${resp.code}: ${err.take(300)}", resp.code)
            }
            val source = resp.body?.source() ?: throw LlmException("空响应体")
            val sb = StringBuilder()
            while (true) {
                val line = source.readUtf8Line() ?: break
                val trimmed = line.trim()
                if (!trimmed.startsWith("data:")) continue
                val payload = trimmed.removePrefix("data:").trim()
                if (payload == "[DONE]") break
                val delta = runCatching {
                    json.parseToJsonElement(payload).jsonObject["choices"]?.jsonArray?.firstOrNull()
                        ?.jsonObject?.get("delta")?.jsonObject?.get("content")?.jsonPrimitive?.contentOrNull
                }.getOrNull()
                if (!delta.isNullOrEmpty()) {
                    sb.append(delta)
                    onDelta(delta)
                }
            }
            LlmResponse(sb.toString())
        }
    }

    private fun buildBody(req: LlmRequest, stream: Boolean): RequestBody {
        val payload = buildJsonObject {
            put("model", req.model)
            put("temperature", req.temperature)
            put("max_tokens", req.maxTokens)
            put("stream", stream)
            putJsonArray("messages") {
                for (m in req.messages) addJsonObject {
                    put("role", m.role)
                    put("content", m.content)
                }
            }
        }
        return payload.toString().toRequestBody(mediaType)
    }
}
