package dev.echoreply.hook.hosts

import dev.echoreply.hook.common.HostSpec
import dev.echoreply.hook.common.ViewHostAdapter

/**
 * 陌陌宿主规格：聊天页 Activity 类名、聊天页类名片段与 talker 参数键。
 */
object MomoSpec {
    val spec = HostSpec(
        packageName = "com.immomo.momo",
        displayName = "陌陌",
        chatActivities = setOf("com.immomo.momo.message.activity.ChatActivity"),
        chatActivityContains = listOf("ChatActivity", "ChatRoomActivity"),
        talkerKeys = listOf("remoteUserID", "remoteUserId", "userid", "uid", "talker"),
        supportsAutoGreet = true,
    )
}

/**
 * 陌陌适配器：把陌陌宿主接入共享的 [ViewHostAdapter] 流程。
 */
class MomoAdapter : ViewHostAdapter(MomoSpec.spec)
