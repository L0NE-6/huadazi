package dev.echoreply.core.engine

import kotlin.text.CharCategory

/** 题库中的一道题：题目、答案与可选关键词（题干很长或表述不同时用关键词兜底）。 */
data class QuizItem(val question: String, val answer: String, val keywords: List<String> = emptyList())

/**
 * 答题匹配引擎：纯 Kotlin，不依赖 Android。
 *
 * 打分规则（两侧都先 [normalize]）：
 * - 题目与输入完全一致：100 分；
 * - 一方包含另一方，且被包含的一方长度 ≥ 4：60 分；
 * - 每个被输入包含的非空关键词：+10 分，最多 +40 分。
 *
 * 取最高分（> 0）的条目；同分取题库中靠前的；没有任何命中返回 null。
 */
object QuizMatcher {

    private const val SCORE_EXACT = 100
    private const val SCORE_CONTAINS = 60
    private const val SCORE_KEYWORD = 10
    private const val MAX_KEYWORD_SCORE = 40
    private const val MIN_CONTAINS_LENGTH = 4

    /** 全角 ASCII 区间（！-～），减去偏移即半角。 */
    private const val FULL_WIDTH_START = 0xFF01
    private const val FULL_WIDTH_END = 0xFF5E
    private const val FULL_WIDTH_OFFSET = 0xFEE0

    /** 从题库中匹配最可能的一道题；找不到返回 null。 */
    fun match(question: String, bank: List<QuizItem>): QuizItem? {
        val q = normalize(question)
        if (q.isEmpty()) return null

        var best: QuizItem? = null
        var bestScore = 0
        for (item in bank) {
            val score = scoreOf(q, item)
            // 严格大于：同分时保留题库里靠前的条目
            if (score > bestScore) {
                bestScore = score
                best = item
            }
        }
        return best
    }

    /** 归一化：去空白/标点、全角转半角、转小写。 */
    fun normalize(text: String): String {
        val out = StringBuilder(text.length)
        for (raw in text) {
            var c = raw
            if (c.code in FULL_WIDTH_START..FULL_WIDTH_END) {
                // 全角 ASCII（字母、数字、常见全角标点）转半角
                c = (c.code - FULL_WIDTH_OFFSET).toChar()
            } else if (c == '\u3000') {
                // 全角空格
                c = ' '
            }
            if (c.isWhitespace() || isPunctuation(c)) continue
            out.append(c.lowercaseChar())
        }
        return out.toString()
    }

    private fun scoreOf(q: String, item: QuizItem): Int {
        val nq = normalize(item.question)
        var score = 0
        if (nq.isNotEmpty()) {
            if (nq == q) {
                score = SCORE_EXACT
            } else if (containsMatch(q, nq)) {
                score = SCORE_CONTAINS
            }
        }
        return score + keywordScore(q, item.keywords)
    }

    /** 双向包含匹配：被包含的一方长度必须 ≥ [MIN_CONTAINS_LENGTH]，避免短串误命中。 */
    private fun containsMatch(q: String, nq: String): Boolean =
        (nq.length >= MIN_CONTAINS_LENGTH && q.contains(nq)) ||
            (q.length >= MIN_CONTAINS_LENGTH && nq.contains(q))

    private fun keywordScore(q: String, keywords: List<String>): Int {
        var score = 0
        for (keyword in keywords) {
            val nk = normalize(keyword)
            if (nk.isEmpty()) continue
            if (q.contains(nk)) {
                score += SCORE_KEYWORD
                if (score >= MAX_KEYWORD_SCORE) return MAX_KEYWORD_SCORE
            }
        }
        return score
    }

    private fun isPunctuation(c: Char): Boolean = when (c.category) {
        CharCategory.CONNECTOR_PUNCTUATION,
        CharCategory.DASH_PUNCTUATION,
        CharCategory.START_PUNCTUATION,
        CharCategory.END_PUNCTUATION,
        CharCategory.INITIAL_QUOTE_PUNCTUATION,
        CharCategory.FINAL_QUOTE_PUNCTUATION,
        CharCategory.OTHER_PUNCTUATION,
        -> true
        else -> false
    }
}
