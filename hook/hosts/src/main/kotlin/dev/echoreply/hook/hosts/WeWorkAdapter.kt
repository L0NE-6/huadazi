package dev.echoreply.hook.hosts

import dev.echoreply.hook.common.HostSpec
import dev.echoreply.hook.common.ViewHostAdapter

/**
 * 企业微信宿主规格：聊天页 Activity 类名、聊天页类名片段与 talker 参数键。
 */
object WeWorkSpec {
    val spec = HostSpec(
        packageName = "com.tencent.wework",
        displayName = "企业微信",
        chatActivities = setOf("com.tencent.wework.chat.ChatActivity"),
        chatActivityContains = listOf("ChatActivity", "ChattingActivity", "ChatRoomActivity"),
        talkerKeys = listOf("user_id", "userName", "conversationId", "roomId", "talker", "vid"),
    )
}

/**
 * 企业微信适配器：把企业微信宿主接入共享的 [ViewHostAdapter] 流程。
 */
class WeWorkAdapter : ViewHostAdapter(WeWorkSpec.spec)
