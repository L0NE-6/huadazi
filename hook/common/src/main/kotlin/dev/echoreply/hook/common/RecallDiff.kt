package dev.echoreply.hook.common

/**
 * 撤回消息检测（纯 Kotlin，不依赖 Android API）。
 *
 * 思路：聊天列表里出现「撤回」提示行时，对比上一轮和这一轮的 incoming 文本，
 * 消失的那些 incoming 就是被撤回的消息。没有撤回提示时不做任何推断
 * （可能只是列表滚动出屏）。
 */
object RecallDiff {

    private const val RECALL_KEYWORD = "撤回"

    /** 任意一行文本包含「撤回」（如「对方撤回了一条消息」「你撤回了一条消息」）即视为有撤回提示。 */
    fun hasRecallNotice(rows: List<ChatText.Row>): Boolean =
        rows.any { it.text.contains(RECALL_KEYWORD) }

    /**
     * 返回被撤回的 incoming 文本列表（按 [previousIncoming] 的原顺序，去重）。
     *
     * 没有撤回提示、上一轮为空、或这一轮根本没取到 incoming 时返回空列表，避免误报。
     */
    fun recalled(
        previousIncoming: List<String>,
        currentRows: List<ChatText.Row>,
    ): List<String> {
        if (previousIncoming.isEmpty()) return emptyList()
        if (!hasRecallNotice(currentRows)) return emptyList()

        val currentIncoming = currentRows
            .filter { !it.fromMe && !it.system && it.text.isNotBlank() }
            .map { ChatText.cleanText(it.text) }
            .filter { it.isNotEmpty() }
        if (currentIncoming.isEmpty()) return emptyList()

        return previousIncoming
            .map { ChatText.cleanText(it) }
            .filter { it.isNotEmpty() && it !in currentIncoming }
            .distinct()
    }
}
