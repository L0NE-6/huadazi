package dev.echoreply.core.prompt

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** 解析模型返回：优先 JSON，失败则按行回退。 */
object ResponseParser {

    @Serializable
    private data class RawCandidate(val strategy: String = "safe", val text: String = "")

    @Serializable
    private data class RawEnvelope(val candidates: List<RawCandidate> = emptyList())

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    /** 行首可选：bullet（- * •）+ 数字序号（1. / 2、/ 3) / 4））。 */
    private val prefixRegex = Regex("^[-*•]?\\s*(?:\\d+[.、)）])?\\s*")

    private val bracketTagRegex = Regex("^\\[(稳妥|接住|推进|收手|safe|follow|push|stop)]\\s*(.+)$")

    private val plainTagRegex = Regex("^(稳妥|接住|推进|收手|safe|follow|push|stop)\\s*[:：\\s]\\s*(.+)$")

    fun parse(raw: String, fallback: List<Strategy>, max: Int): List<ReplyCandidate> {
        val limit = max.coerceIn(1, 8)
        val strategies = fallback.ifEmpty { listOf(Strategy.SAFE, Strategy.FOLLOW, Strategy.PUSH) }

        extractJson(raw)?.let { jsonText ->
            val env = runCatching { json.decodeFromString<RawEnvelope>(jsonText) }.getOrNull()
            if (env != null) {
                // JSON 解析成功就采信（哪怕是空 candidates），不再走行解析，避免把 JSON 片段当候选文本。
                return env.candidates
                    .filter { it.text.isNotBlank() }
                    .map { ReplyCandidate(Strategy.from(it.strategy), it.text.trim()) }
                    .take(limit)
            }
        }

        val result = ArrayList<ReplyCandidate>()
        for (line in raw.lines()) {
            val cleaned = prefixRegex.replace(line.trim(), "").trim()
            if (cleaned.isEmpty() || cleaned.startsWith("{") || cleaned.startsWith("}") || cleaned.startsWith("\"")) continue
            val m = bracketTagRegex.find(cleaned) ?: plainTagRegex.find(cleaned)
            if (m != null) {
                result.add(ReplyCandidate(Strategy.from(m.groupValues[1]), m.groupValues[2].trim()))
            } else {
                result.add(ReplyCandidate(strategies[result.size % strategies.size], cleaned))
            }
            if (result.size >= limit) break
        }
        return result
    }

    private fun extractJson(raw: String): String? {
        val start = raw.indexOf('{')
        val end = raw.lastIndexOf('}')
        return if (start >= 0 && end > start) raw.substring(start, end + 1) else null
    }
}
