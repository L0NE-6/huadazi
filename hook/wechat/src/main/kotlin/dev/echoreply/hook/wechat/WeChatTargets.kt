package dev.echoreply.hook.wechat

/**
 * 微信宿主适配用到的类名 / 字段名 / 按钮文案常量，以及纯 Kotlin 的判定工具。
 *
 * 本文件不依赖任何 Android / Xposed API，可在 JVM 单元测试中直接运行；
 * 运行时 hook 代码只读取这些常量与判定函数，不写死版本相关逻辑。
 */
object WeChatTargets {

    /** 聊天页 Activity 类名（精确匹配）。 */
    val CHAT_ACTIVITIES: Set<String> = setOf(
        "com.tencent.mm.ui.chatting.ChattingUI",
        "com.tencent.mm.ui.chatting.variants.ChattingMainUI",
        "com.tencent.mm.ui.chatting.variants.ChattingMainUIV2",
        "com.tencent.mm.ui.chatting.ChatRoomUI",
    )

    /** 聊天页 Fragment 类名（精确匹配）。 */
    val CHAT_FRAGMENTS: Set<String> = setOf(
        "com.tencent.mm.ui.chatting.BaseChattingUIFragment",
        "com.tencent.mm.ui.chatting.ChattingUIFragment",
        "com.tencent.mm.ui.chatting.variants.ChattingMainUI",
    )

    /** 会话 id（talker）可能出现的字段名，按优先级排列。 */
    val TALKER_KEYS: List<String> = listOf(
        "Chat_User",
        "chat_user",
        "talkerUserName",
        "talker",
        "username",
        "user_name",
    )

    /** 发送按钮的文案 / contentDescription 候选。 */
    val SEND_LABELS: List<String> = listOf("发送", "Send", "send")

    /** 精确匹配聊天页 Activity 类名；null / 空串 / 非聊天类一律 false。 */
    fun isChatActivity(className: String?): Boolean =
        className != null && className in CHAT_ACTIVITIES

    /** 精确匹配聊天页 Fragment 类名；null / 空串 / 非聊天类一律 false。 */
    fun isChatFragment(className: String?): Boolean =
        className != null && className in CHAT_FRAGMENTS

    /**
     * 群聊 talker：trim 后以 "@chatroom" 结尾。
     *
     * 说明：按「trim 后 endsWith」的字面规则，裸的 "@chatroom"（没有群 id 前缀）也会返回 true；
     * 调用方如需排除空 id，可额外要求 talker 长度大于 "@chatroom".length。
     */
    fun isGroupTalker(talker: String): Boolean = talker.trim().endsWith("@chatroom")

    /** 公众号 talker：trim 后以 "gh_" 开头。 */
    fun isOfficialTalker(talker: String): Boolean = talker.trim().startsWith("gh_")

    /**
     * 判断 text 或 contentDescription 是否像「发送」按钮：
     * 去掉所有空白后等于 / 包含 SEND_LABELS 之一（大小写不敏感）；null 或空 → false。
     */
    fun looksLikeSendButton(text: CharSequence?, contentDescription: CharSequence?): Boolean =
        matchesSendLabel(text) || matchesSendLabel(contentDescription)

    private fun matchesSendLabel(value: CharSequence?): Boolean {
        if (value == null) return false
        val normalized = normalizeLabel(value.toString())
        if (normalized.isEmpty()) return false
        return SEND_LABELS.any { label -> normalized.contains(normalizeLabel(label)) }
    }

    private fun normalizeLabel(value: String): String =
        value.filterNot { it.isWhitespace() }.lowercase()
}
