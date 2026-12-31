package dev.echoreply.core.prompt

enum class Strategy(val id: String, val label: String) {
    SAFE("safe", "稳妥"),
    FOLLOW("follow", "接住"),
    PUSH("push", "推进"),
    STOP("stop", "收手");

    companion object {
        fun from(token: String): Strategy = entries.firstOrNull { it.id == token || it.label == token } ?: SAFE
    }
}

data class ReplyInput(
    val incoming: String,
    val scene: String = "private",
    val persona: String = "",
    val style: String = "concise",
    val strategies: List<Strategy> = listOf(Strategy.SAFE, Strategy.FOLLOW, Strategy.PUSH),
    val memory: List<String> = emptyList(),
    val styleSamples: List<String> = emptyList(),
    val history: List<Pair<String, String>> = emptyList(),
    val candidateCount: Int = 3,
)

data class ReplyCandidate(val strategy: Strategy, val text: String)
