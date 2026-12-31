package dev.echoreply.hook.hosts

import dev.echoreply.hook.common.HostSpec
import dev.echoreply.hook.common.ViewHostAdapter

/**
 * 探探宿主规格：聊天页无固定 Activity 全名，按类名片段识别；附 talker 参数键。
 */
object TantanSpec {
    val spec = HostSpec(
        packageName = "com.p1.mobile.putong",
        displayName = "探探",
        chatActivities = emptySet(),
        chatActivityContains = listOf("ChatActivity", "ChatRoom", "MessageActivity"),
        talkerKeys = listOf("peerId", "userId", "uid", "talker"),
    )
}

/**
 * 探探适配器：把探探宿主接入共享的 [ViewHostAdapter] 流程。
 */
class TantanAdapter : ViewHostAdapter(TantanSpec.spec)
