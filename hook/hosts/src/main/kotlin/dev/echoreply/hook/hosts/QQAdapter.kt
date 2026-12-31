package dev.echoreply.hook.hosts

import dev.echoreply.hook.common.HostSpec
import dev.echoreply.hook.common.ViewHostAdapter

/**
 * QQ 宿主规格：聊天页 Activity 类名、聊天页类名片段与 talker 参数键。
 */
object QQSpec {
    val spec = HostSpec(
        packageName = "com.tencent.mobileqq",
        displayName = "QQ",
        chatActivities = setOf(
            "com.tencent.mobileqq.activity.ChatActivity",
            "com.tencent.mobileqq.activity.SplashActivity",
        ),
        chatActivityContains = listOf("ChatActivity", "ChatPieActivity", "AIOActivity"),
        talkerKeys = listOf(
            "uin",
            "troop_uin",
            "frienduin",
            "peerUin",
            "peer_uin",
            "chat_uin",
            "contactId",
        ),
    )
}

/**
 * QQ 适配器：把 QQ 宿主接入共享的 [ViewHostAdapter] 流程。
 */
class QQAdapter : ViewHostAdapter(QQSpec.spec)
