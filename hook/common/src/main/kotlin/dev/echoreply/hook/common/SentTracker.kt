package dev.echoreply.hook.common

/**
 * 已发送文本追踪（纯 Kotlin，不依赖 Android API）。
 *
 * 记录「我们自己发出去的文本」（自动回复 / 手动发送成功），供 [ChatAutoReplyWatcher]
 * 采集手动打字样本时排除机器人自己发出的消息。比较前统一去首尾空白，只保留最近 [MAX_ENTRIES] 条。
 */
object SentTracker {

    private const val MAX_ENTRIES = 50

    private val sent = ArrayDeque<String>()

    /** 记录一条我们发出去的文本（去首尾空白；空白文本忽略），超出上限时丢弃最早的一条。 */
    @Synchronized
    fun record(text: String) {
        val normalized = text.trim()
        if (normalized.isEmpty()) return
        sent.addLast(normalized)
        while (sent.size > MAX_ENTRIES) {
            sent.removeFirst()
        }
    }

    /** 该文本（去首尾空白后）是否在最近发送记录中。 */
    @Synchronized
    fun wasSent(text: String): Boolean {
        val normalized = text.trim()
        return normalized.isNotEmpty() && sent.contains(normalized)
    }

    /** 清空全部发送记录。 */
    @Synchronized
    fun clear() {
        sent.clear()
    }
}
