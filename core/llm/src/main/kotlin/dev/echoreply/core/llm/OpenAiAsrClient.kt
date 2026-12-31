package dev.echoreply.core.llm

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

/** OpenAI 兼容 /audio/transcriptions 语音转写客户端（multipart 上传）。 */
class OpenAiAsrClient(
    private val http: OkHttpClient = LlmClientFactory.defaultHttp(),
) : AsrClient {

    private val json = Json { ignoreUnknownKeys = true }

    override suspend fun transcribe(
        endpoint: String,
        apiKey: String,
        model: String,
        audio: ByteArray,
        filename: String,
        mime: String,
    ): String = withContext(Dispatchers.IO) {
        val body = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart("file", filename, audio.toRequestBody(mime.toMediaType()))
            .addFormDataPart("model", model)
            .addFormDataPart("response_format", "json")
            .build()
        val request = Request.Builder()
            .url(endpoint)
            .header("Authorization", "Bearer $apiKey")
            .post(body)
            .build()
        http.newCall(request).execute().use { resp ->
            val text = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) throw LlmException("HTTP ${resp.code}: ${text.take(300)}", resp.code)
            val content = runCatching {
                json.parseToJsonElement(text).jsonObject["text"]?.jsonPrimitive?.contentOrNull
            }.getOrNull().orEmpty()
            if (content.isBlank()) throw LlmException("空响应: ${text.take(300)}", resp.code)
            content
        }
    }
}
