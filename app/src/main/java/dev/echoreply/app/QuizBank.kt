package dev.echoreply.app

import android.content.Context
import dev.echoreply.core.engine.QuizItem
import dev.echoreply.core.engine.QuizMatcher
import org.json.JSONArray

/** 本地答题库：从 assets/quiz_bank.json 读取题目，用 QuizMatcher 匹配答案。 */
object QuizBank {

    private const val ASSET_NAME = "quiz_bank.json"

    /** 读取题库；assets 缺失或 JSON 无效时返回空列表。 */
    fun load(context: Context): List<QuizItem> = runCatching {
        val appCtx = context.applicationContext ?: context
        val text = appCtx.assets.open(ASSET_NAME).bufferedReader(Charsets.UTF_8).use { it.readText() }
        val array = JSONArray(text)
        val items = mutableListOf<QuizItem>()
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val question = obj.optString("question").trim()
            val answer = obj.optString("answer").trim()
            if (question.isEmpty() || answer.isEmpty()) continue
            val keywords = mutableListOf<String>()
            val kw = obj.optJSONArray("keywords")
            if (kw != null) {
                for (j in 0 until kw.length()) {
                    val k = kw.optString(j).trim()
                    if (k.isNotEmpty()) keywords.add(k)
                }
            }
            items.add(QuizItem(question, answer, keywords))
        }
        items
    }.getOrDefault(emptyList())

    /** 匹配题目并返回答案；未命中返回 null。 */
    fun answer(context: Context, question: String): String? = runCatching {
        QuizMatcher.match(question, load(context))?.answer
    }.getOrNull()
}
