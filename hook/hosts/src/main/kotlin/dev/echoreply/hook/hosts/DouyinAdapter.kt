package dev.echoreply.hook.hosts

import dev.echoreply.hook.common.HostSpec
import dev.echoreply.hook.common.ViewHostAdapter

/**
 * 抖音宿主规格：聊天页无固定 Activity 全名，按类名片段识别；附 talker 参数键。
 */
object DouyinSpec {
    val spec = HostSpec(
        packageName = "com.ss.android.ugc.aweme",
        displayName = "抖音",
        chatActivities = emptySet(),
        chatActivityContains = listOf("ChatActivity", "ChatRoomActivity", "ImChatActivity", "SessionActivity"),
        talkerKeys = listOf("conversation_id", "conversationId", "session_id", "uid", "sec_uid", "talker"),
    )
}

/**
 * 抖音适配器：把抖音宿主接入共享的 [ViewHostAdapter] 流程。
 */
class DouyinAdapter : ViewHostAdapter(DouyinSpec.spec)
