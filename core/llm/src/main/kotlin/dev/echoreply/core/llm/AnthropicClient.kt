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
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody

/** Anthropic Messages API 客户端（支持 SSE 流式）。 */
class AnthropicClient(
    private val endpoint: String,
    private val apiKey: String,
    private val http: OkHttpClient,
) : LlmClient {

    private val json = Json { ignoreUnknownKeys = true }
    private val mediaType = "application/json; charset=utf-8".toMediaType()

    override suspend fun chat(req: LlmRequest): LlmResponse = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url(endpoint)
            .header("x-api-key", apiKey)
            .header("anthropic-version", "2023-06-01")
            .header("content-type", "application/json")
            .post(buildBody(req, stream = false))
            .build()
        http.newCall(request).execute().use { resp ->
            val text = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) throw LlmException("HTTP ${resp.code}: ${text.take(300)}", resp.code)
            val content = runCatching {
                json.parseToJsonElement(text).jsonObject["content"]?.jsonArray?.firstOrNull()
                    ?.jsonObject?.get("text")?.jsonPrimitive?.contentOrNull
            }.getOrNull().orEmpty()
            if (content.isBlank()) throw LlmException("空响应: ${text.take(300)}", resp.code)
            LlmResponse(content, text)
        }
    }

    override suspend fun chatStream(req: LlmRequest, onDelta: (String) -> Unit): LlmResponse = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url(endpoint)
            .header("x-api-key", apiKey)
            .header("anthropic-version", "2023-06-01")
            .header("content-type", "application/json")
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
                val delta = runCatching {
                    json.parseToJsonElement(payload).jsonObject["delta"]?.jsonObject?.get("text")?.jsonPrimitive?.contentOrNull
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
        val system = req.messages.filter { it.role == "system" }.joinToString("\n\n") { it.content }
        val dialog = req.messages.filter { it.role != "system" }
        val payload = buildJsonObject {
            put("model", req.model)
            put("max_tokens", req.maxTokens)
            put("temperature", req.temperature)
            put("stream", stream)
            if (system.isNotBlank()) put("system", system)
            putJsonArray("messages") {
                for (m in dialog) addJsonObject {
                    put("role", if (m.role == "assistant") "assistant" else "user")
                    put("content", m.content)
                }
            }
        }
        return payload.toString().toRequestBody(mediaType)
    }
}
