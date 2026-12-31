package dev.echoreply.hook.wechat

import de.robv.android.xposed.XposedBridge
import dev.echoreply.hook.common.ChatViewFinder
import dev.echoreply.hook.common.HostSpec
import dev.echoreply.hook.common.ViewHostAdapter

/**
 * 微信宿主的 HostSpec 与适配器（通用视图型框架在 hook:common）。
 *
 * M3/M4 的聊天页生命周期 hook、视图查找、消息提取、回复卡片、自动回复与防撤回逻辑
 * 均已下沉到 hook:common 的 ChatPageState / ChatPageHooks / ChatViewFinder / ChatOverlay /
 * ChatReplyController / ChatAutoReplyWatcher / AutoReplyGate / RecallDiff / ChatText，
 * 本模块只保留微信宿主的类名 / 字段名常量与 HostSpec 配置。
 *
 * M8：安装路线 B 结构化消息读取 hook（[WeChatStorageHook]），并注册为
 * [ChatViewFinder] 的结构化消息 / 语音路径提供者。
 */
object WeChatSpec {
    val spec: HostSpec = HostSpec(
        packageName = "com.tencent.mm",
        displayName = "微信",
        chatActivities = WeChatTargets.CHAT_ACTIVITIES,
        chatFragments = WeChatTargets.CHAT_FRAGMENTS,
        talkerKeys = WeChatTargets.TALKER_KEYS,
        sendLabels = WeChatTargets.SEND_LABELS,
    )
}

class WeChatAdapter : ViewHostAdapter(WeChatSpec.spec) {

    override fun install(classLoader: ClassLoader) {
        super.install(classLoader)
        runCatching { WeChatStorageHook.install(classLoader) }
            .onFailure { XposedBridge.log("[EchoReply] wechat storage hook install failed: ${it.message}") }
        runCatching { WeChatMomentsHook.install(classLoader) }
            .onFailure { XposedBridge.log("[EchoReply] wechat moments hook install failed: ${it.message}") }
        runCatching {
            ChatViewFinder.structuredProvider = { WeChatStorageHook.lastIncomingRow() }
            ChatViewFinder.structuredVoicePath = { WeChatStorageHook.lastVoicePath() }
        }.onFailure {
            XposedBridge.log("[EchoReply] wechat structured provider register failed: ${it.message}")
        }
    }
}
