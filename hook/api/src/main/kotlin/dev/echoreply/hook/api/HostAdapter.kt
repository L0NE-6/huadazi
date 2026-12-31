package dev.echoreply.hook.api

import android.app.Activity

data class ChatMessage(
    val conversationId: String,
    val senderId: String,
    val text: String,
    val isGroup: Boolean = false,
    val isOfficial: Boolean = false,
    val timestamp: Long = 0L,
)

data class ChatContext(
    val conversationId: String,
    val isGroup: Boolean = false,
    val isOfficial: Boolean = false,
    val displayName: String = "",
    val lastIncoming: ChatMessage? = null,
)

/**
 * 宿主适配器接口：每个聊天 App 一个实现（模块）。
 * 适配器只负责：识别会话 / 取最后一条消息 / 填入输入框 / 发送 / 弹出回复卡片。
 */
interface HostAdapter {
    val packageName: String
    val displayName: String

    fun install(classLoader: ClassLoader)

    fun chatContext(activity: Activity): ChatContext?

    fun fillInput(activity: Activity, text: String): Boolean

    fun sendMessage(activity: Activity, text: String): Boolean

    fun showReplyUi(activity: Activity, msg: ChatMessage)
}
