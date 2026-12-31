package dev.echoreply.hook.common

import android.app.Activity
import android.os.Handler
import android.os.Looper
import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.XC_MethodHook.MethodHookParam
import de.robv.android.xposed.XposedBridge
import dev.echoreply.hook.api.ConfigReader

/**
 * 聊天页生命周期 hook（通用视图型宿主框架）：
 *  - onResume：按 [HostSpec] 识别聊天 Activity，解析当前 talker，按 scope 决定是否挂悬浮球 / 启动轮询；
 *  - onPause：清理页面状态与悬浮 UI。
 * 所有 hook 内部异常都在此吞掉并记日志，绝不抛给宿主。
 */
object ChatPageHooks {

    /** 已安装过的宿主包名，保证同一宿主重复 [install] 幂等。 */
    private val installed = HashSet<String>()

    /** 本进程内已经打过招呼的 talker，避免重复发送招呼语。 */
    private val greeted: MutableSet<String> = HashSet()

    private val main = Handler(Looper.getMainLooper())

    /**
     * 安装聊天页生命周期 hook（幂等）。
     * 每个 [HostSpec.packageName] 只安装一次；onResume 只对符合该 spec 的聊天页生效。
     */
    fun install(spec: HostSpec) {
        synchronized(this) {
            if (!installed.add(spec.packageName)) return
            ChatViewFinder.activeSendLabels = spec.sendLabels
            runCatching { RecallNoticeHook.installOnce() }
                .onFailure { XposedBridge.log("[EchoReply] recall notice hook install failed: ${it.message}") }
            installHooks(spec)
        }
    }

    private fun installHooks(spec: HostSpec) {
        runCatching {
            XposedBridge.hookAllMethods(
                Activity::class.java,
                "onResume",
                object : XC_MethodHook() {
                    override fun afterHookedMethod(param: MethodHookParam) {
                        runCatching { handleResume(param.thisObject as? Activity, spec) }
                            .onFailure { XposedBridge.log("[EchoReply] onResume hook failed: ${it.message}") }
                    }
                },
            )
        }.onFailure { XposedBridge.log("[EchoReply] hook onResume failed: ${it.message}") }

        runCatching {
            XposedBridge.hookAllMethods(
                Activity::class.java,
                "onPause",
                object : XC_MethodHook() {
                    override fun beforeHookedMethod(param: MethodHookParam) {
                        runCatching { handlePause(param.thisObject as? Activity) }
                            .onFailure { XposedBridge.log("[EchoReply] onPause hook failed: ${it.message}") }
                    }
                },
            )
        }.onFailure { XposedBridge.log("[EchoReply] hook onPause failed: ${it.message}") }
    }

    private fun handleResume(act: Activity?, spec: HostSpec) {
        if (act == null) return
        val className = runCatching { act.javaClass.name }.getOrNull() ?: return
        if (!isChatActivity(className, spec)) {
            // 非聊天页（如朋友圈页）：仍交给 MomentsTools 按类名判断处理，与 reply scope 无关。
            postMomentsTools(act)
            return
        }
        val talker = resolveTalker(act, spec)
        if (talker.isEmpty()) {
            postMomentsTools(act)
            return
        }

        ChatPageState.enter(act, talker, spec)
        val isGroup = ChatPageState.isGroup
        val isOfficial = ChatPageState.isOfficial
        runCatching { ConfigReader.warmUp(act.applicationContext) }

        main.post {
            runCatching {
                if (ChatPageState.activity !== act) return@runCatching
                val cfg = ConfigReader.read(act.applicationContext)
                if (spec.supportsAutoGreet && cfg.hooks.autoGreet && cfg.hooks.greetText.isNotBlank() &&
                    greeted.add(talker)
                ) {
                    runCatching { ChatViewFinder.send(act, cfg.hooks.greetText.trim()) }
                        .onFailure { XposedBridge.log("[EchoReply] auto greet failed: ${it.message}") }
                }
                val allowed = when {
                    isOfficial -> cfg.reply.scope.official
                    isGroup -> cfg.reply.scope.groupChat
                    else -> cfg.reply.scope.privateChat
                }
                runCatching { MomentsTools.onActivityResumed(act, cfg) }
                    .onFailure { XposedBridge.log("[EchoReply] moments tools failed: ${it.message}") }
                // 自动回复或防撤回留档任一开启就启动轮询（没配模型也要跑，用于防撤回留档）。
                if (allowed && (cfg.reply.autoSend || cfg.hooks.antiRecall || cfg.hooks.recallArchive)) {
                    runCatching { ChatAutoReplyWatcher.start(act, spec) }
                        .onFailure { XposedBridge.log("[EchoReply] auto watcher start failed: ${it.message}") }
                }
                if (!allowed) return@runCatching
                if (cfg.model.key.isBlank() || cfg.model.endpoint.isBlank()) return@runCatching
                ChatOverlay.showBall(act) { handleBallClick(act) }
                ChatOverlay.showBar(act) { handleBallClick(act) }
            }.onFailure { XposedBridge.log("[EchoReply] resume handling failed: ${it.message}") }
        }
    }

    /** 非聊天页 / 拿不到 talker 的页面：主线程调用朋友圈工具（内部按类名过滤）。 */
    private fun postMomentsTools(act: Activity) {
        main.post {
            runCatching {
                val cfg = ConfigReader.read(act.applicationContext)
                MomentsTools.onActivityResumed(act, cfg)
            }.onFailure { XposedBridge.log("[EchoReply] moments resume failed: ${it.message}") }
        }
    }

    /** 聊天页判定：类名精确命中 chatActivities，或包含 chatActivityContains 中任一子串。 */
    private fun isChatActivity(className: String, spec: HostSpec): Boolean =
        className in spec.chatActivities ||
            spec.chatActivityContains.any { className.contains(it) }

    private fun resolveTalker(act: Activity, spec: HostSpec): String {
        val intent = runCatching { act.intent }.getOrNull() ?: return ""
        for (key in spec.talkerKeys) {
            val value = runCatching { intent.getStringExtra(key) }.getOrNull()
            if (value != null && value.isNotBlank()) return value.trim()
        }
        return ""
    }

    private fun handleBallClick(act: Activity) {
        main.post {
            runCatching {
                val incoming = pickIncoming(act)
                if (incoming.isNullOrBlank()) {
                    ChatOverlay.showToast(act, "没找到对方发来的消息")
                } else {
                    ChatReplyController().requestReply(act, incoming)
                }
            }.onFailure { XposedBridge.log("[EchoReply] ball click failed: ${it.message}") }
        }
    }

    /**
     * 取本次要回复的 incoming：最后一条对方消息若是图片 / 语音占位符（路线 B 结构化行或视图行）
     * 则直接交给识图 / 语音转写分支；否则沿用视图行的噪声过滤结果。
     */
    private fun pickIncoming(act: Activity): String? {
        val row = ChatViewFinder.lastIncomingRow(act)
        if (row != null && (ChatText.isImagePlaceholder(row.text) || ChatText.isVoicePlaceholder(row.text))) {
            return row.text
        }
        return ChatViewFinder.lastIncoming(act)
            ?: row?.text?.takeIf { it.isNotBlank() && !ChatText.isNoise(it) }?.let { ChatText.cleanText(it) }
    }

    private fun handlePause(act: Activity?) {
        if (act == null) return
        ChatPageState.leave(act)
        main.post {
            runCatching { MomentsTools.onActivityPaused(act) }
                .onFailure { XposedBridge.log("[EchoReply] moments pause failed: ${it.message}") }
            runCatching {
                // 聊天页离开后停止轮询；其它 Activity 的 onPause 不影响仍在前台的聊天页。
                if (ChatPageState.activity == null) {
                    runCatching { ChatAutoReplyWatcher.stop() }
                        .onFailure { XposedBridge.log("[EchoReply] auto watcher stop failed: ${it.message}") }
                }
                ChatOverlay.hideAll(act)
            }.onFailure { XposedBridge.log("[EchoReply] pause handling failed: ${it.message}") }
        }
    }
}
