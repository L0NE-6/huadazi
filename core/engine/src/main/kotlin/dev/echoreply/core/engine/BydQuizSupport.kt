package dev.echoreply.core.engine

/** 打卡页选项：字母（A/B/C/D…）+ 选项文本。 */
data class QuizOption(val letter: String, val text: String)

/**
 * BYD 安全打卡页的作答策略（纯 Kotlin，不依赖 Android）。
 *
 * 打卡页每题是一个单选组，同一容器里的同名隐藏域存着正确答案（字母或答案全文）；
 * 隐藏域缺失时用 [RULES] 的关键词规则兜底；都不命中就返回 null（不瞎猜）。
 *
 * 规则表与 `hook:extras` 里注入 WebView 的 JS（BydQuizScript）是同一份，
 * 两边改一处要同步另一处（hook:extras 不依赖 core:engine，无法直接复用本对象）。
 */
object BydQuizSupport {

    /** 兜底关键词规则：题目关键词（任一命中）→ 选项关键词（任一命中）。 */
    val RULES: List<Pair<List<String>, List<String>>> = listOf(
        listOf("受限空间") to listOf("通风"),
        listOf("灭火器", "压力表") to listOf("偏低"),
        listOf("干粉") to listOf("化学抑制"),
        listOf("电气火灾") to listOf("断电"),
        listOf("安全帽") to listOf("下颌带"),
        listOf("高处作业") to listOf("安全带"),
        listOf("火警") to listOf("119"),
        listOf("急救") to listOf("120"),
        listOf("触电") to listOf("切断电源"),
        listOf("动火") to listOf("动火证"),
        listOf("逃生", "疏散") to listOf("弯腰"),
        listOf("安全出口") to listOf("不得锁闭"),
    )

    /**
     * 选答案：隐藏域优先，其次关键词规则；返回选项字母（大写），无法判断返回 null。
     *
     * @param question 题干文本（可带题号/标点，内部会归一化）
     * @param options 选项列表
     * @param hiddenAnswer 隐藏域里的正确答案（字母或答案全文；没有传 null）
     */
    fun pick(question: String, options: List<QuizOption>, hiddenAnswer: String? = null): String? {
        if (options.isEmpty()) return null
        pickByHidden(hiddenAnswer, options)?.let { return it }
        return pickByRules(question, options)
    }

    /** 隐藏域答案：先按字母匹配选项 value；再按选项文本包含匹配（隐藏域是答案全文时）。 */
    fun pickByHidden(hiddenAnswer: String?, options: List<QuizOption>): String? {
        val hidden = QuizMatcher.normalize(hiddenAnswer ?: "")
        if (hidden.isEmpty()) return null
        val first = hidden.substring(0, 1)
        options.firstOrNull { QuizMatcher.normalize(it.letter) == first }?.let {
            return it.letter.uppercase()
        }
        return options.firstOrNull { option ->
            val text = QuizMatcher.normalize(option.text)
            text.isNotEmpty() && (hidden.contains(text) || text.contains(hidden))
        }?.letter?.uppercase()
    }

    /** 关键词规则：题目命中某条规则的题目关键词后，选第一个命中该规则答案关键词的选项。 */
    fun pickByRules(question: String, options: List<QuizOption>): String? {
        val q = QuizMatcher.normalize(question)
        if (q.isEmpty()) return null
        for ((questionKeys, answerKeys) in RULES) {
            if (questionKeys.none { q.contains(QuizMatcher.normalize(it)) }) continue
            for (option in options) {
                val text = QuizMatcher.normalize(option.text)
                if (answerKeys.any { text.contains(QuizMatcher.normalize(it)) }) {
                    return option.letter.uppercase()
                }
            }
        }
        return null
    }

    /**
     * 控分：按目标正确率（限 50..100）算本轮应故意答错的题数。
     * 正确率 100（或更高）返回 0；其余四舍五入，且不超过题目总数。
     */
    fun wrongCount(total: Int, rateTarget: Int): Int {
        if (total <= 0) return 0
        val rate = rateTarget.coerceIn(50, 100)
        if (rate >= 100) return 0
        val wrong = Math.round(total * (100 - rate) / 100.0).toInt()
        return wrong.coerceIn(0, total)
    }
}
