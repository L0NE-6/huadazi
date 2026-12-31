package dev.echoreply.core.llm

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

/**
 * 拉取「可用模型」目录（用于自定义模型 API 的「获取可用模型」）。
 * - OpenAI 兼容：GET {base}/models，Authorization: Bearer <key>，解析 data[].id
 * - Anthropic   ：GET {base}/models，x-api-key + anthropic-version，解析 data[].id
 * - Gemini      ：GET {base}/v1beta/models，x-goog-api-key（或 ?key=），解析 models[].name
 */
object ModelCatalogFetcher {

    private val json = Json { ignoreUnknownKeys = true }

    private val http: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .build()
    }

    /**
     * 由接口地址推导「模型目录」地址：允许传入完整 chat/messages/generateContent 端点，也允许直接传 base。
     */
    fun modelsUrl(kind: String, endpoint: String): String {
        var base = endpoint.trim().trimEnd('/')
        val suffixes = listOf("/chat/completions", "/completions", "/messages", "/responses", ":generateContent")
        for (s in suffixes) {
            val i = base.indexOf(s)
            if (i > 0) {
                base = base.substring(0, i)
                break
            }
        }
        return when (kind) {
            "anthropic" -> if (base.endsWith("/models")) base else "$base/models"
            "gemini" -> {
                val b = if (base.endsWith("/v1beta") || base.endsWith("/v1") || base.endsWith("/v1beta/models")) {
                    base.removeSuffix("/models")
                } else {
                    "$base/v1beta"
                }
                "$b/models"
            }
            else -> if (base.endsWith("/models")) base else "$base/models"
        }
    }

    /** 拉取模型 ID 列表（已排序去重）；失败抛出 [IllegalStateException] 携带 HTTP 状态。 */
    suspend fun fetch(kind: String, endpoint: String, key: String): List<String> = withContext(Dispatchers.IO) {
        val url = modelsUrl(kind, endpoint)
        val builder = Request.Builder().url(url).get()
        when (kind) {
            "anthropic" -> builder.header("x-api-key", key.trim()).header("anthropic-version", "2023-06-01")
            "gemini" -> if (key.isNotBlank()) builder.header("x-goog-api-key", key.trim())
            else -> builder.header("Authorization", "Bearer " + key.trim())
        }
        http.newCall(builder.build()).execute().use { resp ->
            val text = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) throw IllegalStateException("HTTP " + resp.code + ": " + text.take(200))
            parse(kind, text)
        }
    }

    /** 解析模型列表响应（供 `fetch` 与单测使用）。 */
    fun parse(kind: String, text: String): List<String> {
        val root = runCatching { json.parseToJsonElement(text).jsonObject }.getOrNull() ?: return emptyList()
        val ids = when (kind) {
            "gemini" -> root["models"]?.jsonArray?.mapNotNull {
                it.jsonObject["name"]?.jsonPrimitive?.contentOrNull?.removePrefix("models/")
            }.orEmpty()
            else -> root["data"]?.jsonArray?.mapNotNull {
                it.jsonObject["id"]?.jsonPrimitive?.contentOrNull
            }.orEmpty()
        }
        return ids.filter { it.isNotBlank() }.distinct().sorted()
    }
}
