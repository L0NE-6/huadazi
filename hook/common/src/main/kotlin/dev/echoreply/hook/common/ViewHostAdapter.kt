package dev.echoreply.hook.common

import android.app.Activity
import de.robv.android.xposed.XposedBridge
import dev.echoreply.core.data.EchoStore
import dev.echoreply.hook.api.ChatContext
import dev.echoreply.hook.api.ChatMessage
import dev.echoreply.hook.api.HostAdapter

/**
 * 视图型宿主适配器基类：把宿主差异（[HostSpec]）与通用流程（聊天页生命周期 hook、
 * 视图查找、回复卡片、自动回复）组合起来；各宿主只需继承并传入自己的 [HostSpec]。
 */
abstract class ViewHostAdapter(protected val spec: HostSpec) : HostAdapter {

    override val packageName: String = spec.packageName
    override val displayName: String = spec.displayName

    private val controller = ChatReplyController()

    override fun install(classLoader: ClassLoader) {
        runCatching {
            ChatPageHooks.install(spec)
            XposedBridge.log("[EchoReply] ${spec.displayName} adapter installed")
        }.onFailure {
            XposedBridge.log("[EchoReply] ${spec.displayName} adapter install failed: ${it.message}")
        }
    }

    override fun chatContext(activity: Activity): ChatContext? {
        if (!ChatPageState.active || ChatPageState.activity !== activity) return null
        val text = runCatching { ChatViewFinder.lastIncoming(activity) }.getOrNull()
        val talker = ChatPageState.talker
        val isGroup = ChatPageState.isGroup
        val isOfficial = ChatPageState.isOfficial
        return ChatContext(
            conversationId = talker,
            isGroup = isGroup,
            isOfficial = isOfficial,
            displayName = "",
            lastIncoming = text?.let {
                ChatMessage(
                    conversationId = talker,
                    senderId = "",
                    text = it,
                    isGroup = isGroup,
                    isOfficial = isOfficial,
                    timestamp = System.currentTimeMillis(),
                )
            },
        )
    }

    override fun fillInput(activity: Activity, text: String): Boolean =
        runCatching { ChatViewFinder.fill(activity, text) }.getOrDefault(false)

    override fun sendMessage(activity: Activity, text: String): Boolean {
        val ok = runCatching { ChatViewFinder.send(activity, text) }.getOrDefault(false)
        if (ok) {
            runCatching { SentTracker.record(text) }
                .onFailure { XposedBridge.log("[EchoReply] sent tracker record failed: ${it.message}") }
            runCatching { EchoStore(activity.applicationContext).addStyleSample(text) }
                .onFailure { XposedBridge.log("[EchoReply] style sample record failed: ${it.message}") }
        }
        return ok
    }

    override fun showReplyUi(activity: Activity, msg: ChatMessage) {
        runCatching { controller.requestReply(activity, msg.text) }
            .onFailure { XposedBridge.log("[EchoReply] showReplyUi failed: ${it.message}") }
    }
}
