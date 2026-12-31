package dev.echoreply.hook.hosts

import dev.echoreply.hook.common.HostSpec
import dev.echoreply.hook.common.ViewHostAdapter

/**
 * Soul 宿主规格：聊天页无固定 Activity 全名，按类名片段识别；附 talker 参数键。
 */
object SoulSpec {
    val spec = HostSpec(
        packageName = "cn.soulapp.android",
        displayName = "Soul",
        chatActivities = emptySet(),
        chatActivityContains = listOf("ChatActivity", "ChatRoom"),
        talkerKeys = listOf("chatId", "chat_id", "targetUserId", "userId", "uid", "talker"),
    )
}

/**
 * Soul 适配器：把 Soul 宿主接入共享的 [ViewHostAdapter] 流程。
 */
class SoulAdapter : ViewHostAdapter(SoulSpec.spec)
