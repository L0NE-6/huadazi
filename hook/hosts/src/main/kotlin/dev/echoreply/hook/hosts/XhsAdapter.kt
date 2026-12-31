package dev.echoreply.hook.hosts

import dev.echoreply.hook.common.HostSpec
import dev.echoreply.hook.common.ViewHostAdapter

/**
 * 小红书宿主规格：聊天页无固定 Activity 全名，按类名片段识别；附 talker 参数键。
 */
object XhsSpec {
    val spec = HostSpec(
        packageName = "com.xingin.xhs",
        displayName = "小红书",
        chatActivities = emptySet(),
        chatActivityContains = listOf("ChatActivity", "ChatRoom", "MessageActivity"),
        talkerKeys = listOf("user_id", "userId", "chat_id", "session_id", "talker"),
    )
}

/**
 * 小红书适配器：把小红书宿主接入共享的 [ViewHostAdapter] 流程。
 */
class XhsAdapter : ViewHostAdapter(XhsSpec.spec)
