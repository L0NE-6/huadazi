package dev.echoreply.hook.common

import android.app.Activity
import android.os.Handler
import android.os.Looper
import de.robv.android.xposed.XposedBridge
import dev.echoreply.core.config.EchoConfig
import dev.echoreply.core.data.EchoStore
import dev.echoreply.core.data.RecallRecord
import dev.echoreply.hook.api.ConfigReader

/**
 * 自动回复 / 防撤回留档轮询器（通用视图型宿主框架）。
 *
 * 聊天页 onResume 时启动、onPause 时停止；每 [INTERVAL_MS] 毫秒在主线程轮询一次：
 *  - 防撤回留档：出现撤回提示且上一轮 incoming 中有消息消失时，把消失的文本写入 EchoStore；
 *  - 自动回复：reply.autoSend 开启且 AutoReplyGate 放行时，后台生成并自动发送首条候选。
 */
object ChatAutoReplyWatcher {

    private const val INTERVAL_MS = 2500L

    private val main = Handler(Looper.getMainLooper())
    private val gate = AutoReplyGate()
    private val controller = ChatReplyController()

    @Volatile
    private var running: Boolean = false

    private var activityRef: Activity? = null
    private var lastTalker: String = ""
    private var prevIncoming: List<String> = emptyList()
    private var prevFromMe: List<String> = emptyList()

    /** 首次进入会话时只记录当前 fromMe 快照作为基线，不把屏幕上已有的历史消息当新样本入库。 */
    private var fromMeSeeded: Boolean = false

    private val tick = object : Runnable {
        override fun run() {
            if (!running) return
            val act = activityRef ?: return
            runCatching { onTick(act) }
                .onFailure { XposedBridge.log("[EchoReply] auto tick failed: ${it.message}") }
            // onTick 内可能调用了 stop()（或切换了 Activity），此时不再续期，避免残留循环。
            if (running && activityRef === act) {
                main.postDelayed(this, INTERVAL_MS)
            }
        }
    }

    /**
     * 启动轮询；同一 Activity 已在运行时不重复调度。
     *
     * [spec] 为当前宿主规格（由 [ChatPageHooks] 传入），轮询逻辑本身已由 [ChatPageState] /
     * [ChatViewFinder] 泛化，无需再读取宿主类名。
     */
    @Suppress("UNUSED_PARAMETER")
    fun start(activity: Activity, spec: HostSpec) {
        if (running && activityRef === activity) return
        stop()
        activityRef = activity
        running = true
        lastTalker = ChatPageState.talker
        prevIncoming = emptyList()
        prevFromMe = emptyList()
        fromMeSeeded = false
        gate.reset()
        main.postDelayed(tick, INTERVAL_MS)
    }

    /** 停止轮询并清空状态。 */
    fun stop() {
        running = false
        main.removeCallbacks(tick)
        activityRef = null
        gate.reset()
        prevIncoming = emptyList()
        prevFromMe = emptyList()
        fromMeSeeded = false
    }

    private fun onTick(act: Activity) {
        if (ChatPageState.activity !== act) {
            stop()
            return
        }
        val cfg = ConfigReader.read(act.applicationContext)
        val talker = ChatPageState.talker
        if (talker != lastTalker) {
            lastTalker = talker
            prevIncoming = emptyList()
            prevFromMe = emptyList()
        fromMeSeeded = false
            gate.reset()
        }
        val rows = ChatViewFinder.collectRows(act)

        // 学我说话：采集用户手动新发出的文本（排除 SentTracker 记录过的自动 / 手动发送文本）。
        val currentFromMe = rows
            .filter { it.fromMe && !it.system && it.text.isNotBlank() }
            .map { ChatText.cleanText(it.text) }
            .filter { it.isNotEmpty() }
        val seedOnly = !fromMeSeeded
        fromMeSeeded = true
        if (!seedOnly) {
            for (text in currentFromMe) {
                if (text in prevFromMe) continue
                if (SentTracker.wasSent(text)) continue
                runCatching { EchoStore(act.applicationContext).addStyleSample(text) }
                    .onFailure { XposedBridge.log("[EchoReply] style sample collect failed: ${it.message}") }
            }
        }
        prevFromMe = currentFromMe

        if (cfg.hooks.antiRecall || cfg.hooks.recallArchive) {
            val currentIncoming = rows
                .filter { !it.fromMe && !it.system && it.text.isNotBlank() }
                .map { ChatText.cleanText(it.text) }
                .filter { it.isNotEmpty() }
            val recalled = RecallDiff.recalled(prevIncoming, rows)
            if (recalled.isNotEmpty()) {
                runCatching {
                    EchoStore(act.applicationContext).addRecall(
                        RecallRecord(
                            contactId = talker,
                            sender = "other",
                            text = recalled.joinToString("\n"),
                            at = System.currentTimeMillis(),
                        ),
                    )
                }.onFailure { XposedBridge.log("[EchoReply] recall archive failed: ${it.message}") }
                ChatOverlay.showToast(act, "对方撤回了一条消息：${recalled.first().take(40)}（已留档）")
            }
            prevIncoming = currentIncoming
        }

        runCatching { HistorySync.maybeUpload(act.applicationContext) }

        if (!cfg.reply.autoSend) return
        if (!isScopeAllowed(cfg)) return
        val lastRow = ChatViewFinder.lastIncomingRow(act)
        val incoming = when {
            lastRow != null &&
                (ChatText.isImagePlaceholder(lastRow.text) || ChatText.isVoicePlaceholder(lastRow.text)) -> lastRow.text
            else -> ChatText.pickLastIncoming(rows)
                ?: lastRow?.text?.takeIf { it.isNotBlank() && !ChatText.isNoise(it) }
                    ?.let { ChatText.cleanText(it) }
        }
        if (incoming.isNullOrBlank()) return
        val now = System.currentTimeMillis()
        if (!gate.shouldReply(incoming, now)) return
        gate.markHandled(incoming, now)
        controller.requestReply(
            activity = act,
            incoming = incoming,
            auto = true,
            onAutoSent = { text -> gate.markSent(text, System.currentTimeMillis()) },
        )
    }

    /** 自动回复前按当前会话类型核对一次 scope（防止会话内切换 talker 或配置变更后越界调用模型）。 */
    private fun isScopeAllowed(cfg: EchoConfig): Boolean = when {
        ChatPageState.isOfficial -> cfg.reply.scope.official
        ChatPageState.isGroup -> cfg.reply.scope.groupChat
        else -> cfg.reply.scope.privateChat
    }
}
