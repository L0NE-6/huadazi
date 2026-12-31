package dev.echoreply.core.prompt

data class PromptPair(val system: String, val user: String)

/** 把对话上下文组装成 system + user 提示词。所有文案均为项目自有。 */
object PromptBuilder {

    private val strategyText: Map<Strategy, String> = mapOf(
        Strategy.SAFE to "顺着对方最后一句接住，不冒进、不承诺、不出错。",
        Strategy.FOLLOW to "回应对方的情绪或信息，让对话自然延续。",
        Strategy.PUSH to "往前带一小步：抛一个具体问题或提议，并给对方留退路。",
        Strategy.STOP to "主动收尾，把空间还给对方，不追问、不加戏。",
    )

    fun build(input: ReplyInput): PromptPair {
        val style = StylePresets.byId(input.style)
        val sceneLabel = when (input.scene) {
            "group" -> "群聊"
            "official" -> "公众号/服务通知"
            else -> "私聊"
        }
        val want = input.candidateCount.coerceIn(1, 4)
        val strategies = input.strategies.distinct().toMutableList()
        for (s in Strategy.entries) {
            if (strategies.size >= want) break
            if (s !in strategies) strategies.add(s)
        }
        val picked = strategies.take(want)

        val sys = buildString {
            appendLine("你是一个帮用户写聊天回复的助手。你只负责根据对方发来的话，写出可以直接发出去的回复。")
            appendLine()
            appendLine("【语气】${style.label}：${style.instruction}")
            appendLine("【人设】${input.persona.ifBlank { "未设置" }}")
            appendLine("【场景】$sceneLabel")
            appendLine()
            appendLine("【可选策略】")
            for (s in Strategy.entries) {
                appendLine("- ${s.id}（${s.label}）：${strategyText.getValue(s)}")
            }
            appendLine()
            appendLine("【要求】")
            appendLine("1. 每条回复都要像真人随手打的：不解释、不加引号、不堆 emoji。")
            appendLine("2. 对方在生气、难过或明确划界时，优先用 safe 或 stop。")
            appendLine("3. 只输出 JSON，格式：{\"candidates\":[{\"strategy\":\"safe\",\"text\":\"...\"}]}")
            appendLine("   共 ${picked.size} 条，策略不重复，每条不超过 60 字。")
        }

        val user = buildString {
            appendLine("【对方刚刚说】")
            appendLine(input.incoming)
            if (input.history.isNotEmpty()) {
                appendLine()
                appendLine("【最近对话】")
                for ((role, text) in input.history.takeLast(10)) {
                    appendLine("$role: $text")
                }
            }
            if (input.memory.isNotEmpty()) {
                appendLine()
                appendLine("【关于对方的记忆】")
                for (m in input.memory.take(20)) appendLine("- $m")
            }
            if (input.styleSamples.isNotEmpty()) {
                appendLine()
                appendLine("【用户平时说话的样子（示例）】")
                for (s in input.styleSamples.take(10)) appendLine("- $s")
            }
            appendLine()
            append("请给出 ${picked.size} 条回复，策略依次为：${picked.joinToString("、") { it.id }}。")
        }
        return PromptPair(sys, user)
    }
}
