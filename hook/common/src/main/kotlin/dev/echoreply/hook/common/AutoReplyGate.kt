package dev.echoreply.hook.common

/**
 * 自动回复闸门（纯 Kotlin，不依赖 Android API）。
 *
 * 负责挡住三类重复回复：
 * 1. 同一条 incoming 已经被处理过（[markHandled]）；
 * 2. incoming 恰好等于自己刚发出去的文本（[markSent]，避免自己发的消息又触发回复）；
 * 3. 两次发送间隔小于 [cooldownMs]（冷却期）。
 *
 * 所有文本比较都按 `trim()` 后的结果进行；[lastSentAt] 为 0 表示从未发送过。
 */
class AutoReplyGate(private val cooldownMs: Long = 3000L) {

    private var lastHandled: String = ""
    private var lastSent: String = ""
    private var lastSentAt: Long = 0L

    /**
     * 当前是否应该对 [incoming] 生成回复。
     *
     * 空白文本、已处理过的同一条消息、自己刚发过的文本、以及冷却期内的消息都返回 false。
     */
    fun shouldReply(incoming: String, now: Long): Boolean {
        val text = incoming.trim()
        if (text.isEmpty()) return false
        if (text == lastHandled) return false
        if (text == lastSent) return false
        if (lastSentAt != 0L && now - lastSentAt < cooldownMs) return false
        return true
    }

    /** 记录已经处理过的 incoming，后续同样的文本不再回复。 */
    @Suppress("UNUSED_PARAMETER")
    fun markHandled(incoming: String, now: Long) {
        lastHandled = incoming.trim()
    }

    /** 记录刚发送出去的文本与发送时间，用于去重与冷却计时。 */
    fun markSent(text: String, now: Long) {
        lastSent = text.trim()
        lastSentAt = now
    }

    /** 清空全部状态（已处理文本、已发送文本、发送时间）。 */
    fun reset() {
        lastHandled = ""
        lastSent = ""
        lastSentAt = 0L
    }
}
