package dev.echoreply.hook.common

import android.app.Activity
import android.content.Context
import android.os.Handler
import android.os.Looper
import de.robv.android.xposed.XposedBridge
import dev.echoreply.core.config.EchoConfig
import dev.echoreply.core.data.EchoStore
import dev.echoreply.core.data.ReplyRecord
import dev.echoreply.core.engine.AsrService
import dev.echoreply.core.engine.ReplyEngine
import dev.echoreply.core.engine.VisionService
import dev.echoreply.hook.api.ConfigReader
import kotlinx.coroutines.runBlocking
import java.io.File
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/**
 * 生成回复的控制器：后台线程读配置 / 记忆 / 风格样本并调用 ReplyEngine，
 * 结果回主线程：半自动弹回复卡片，自动模式直接发送首条候选。
 * 图片 / 语音占位符消息在配置了视觉 / 语音模型时会先取图识别 / 转写，失败则静默降级为原占位符文本。
 */
class ChatReplyController(private val engine: ReplyEngine = ReplyEngine()) {

    private val main = Handler(Looper.getMainLooper())

    /**
     * 生成回复。
     *
     * @param auto true 时生成后回主线程直接发送首条候选并回调 [onAutoSent]；
     *             false 时弹回复卡片（填入 / 发送 / 记入记忆 / 换一版）。
     * @param regenerate true 时在 memory 末尾追加换说法提示，避免与上一版重复。
     */
    fun requestReply(
        activity: Activity,
        incoming: String,
        auto: Boolean = false,
        onAutoSent: ((String) -> Unit)? = null,
        regenerate: Boolean = false,
    ) {
        val appContext: Context = activity.applicationContext ?: activity
        val thread = Thread {
            runReply(activity, appContext, incoming, auto, onAutoSent, regenerate)
        }
        thread.isDaemon = true
        thread.name = "echoreply-reply"
        thread.start()
    }

    private fun runReply(
        activity: Activity,
        appContext: Context,
        incoming: String,
        auto: Boolean,
        onAutoSent: ((String) -> Unit)?,
        regenerate: Boolean,
    ) {
        try {
            val cfg = ConfigReader.read(appContext, force = true)
            if (cfg.model.key.isBlank() || cfg.model.endpoint.isBlank()) {
                ChatOverlay.showToast(activity, "先去 EchoReply 配好模型和 Key")
                return
            }
            val store = EchoStore(appContext)
            val talker = ChatPageState.talker
            val scene = when {
                ChatPageState.isOfficial -> "official"
                ChatPageState.isGroup -> "group"
                else -> "private"
            }
            // 语音 / 图片占位符消息：配置了对应模型时先转写 / 识图，得到描述后替换 incoming；任何失败静默降级。
            val effectiveIncoming = when {
                ChatText.isVoicePlaceholder(incoming) -> transcribeVoiceIfNeeded(activity, cfg, incoming)
                else -> describeImageIfNeeded(activity, cfg, incoming)
            }
            val baseMemory = runCatching { store.memories(talker).map { it.text } }
                .getOrDefault(emptyList())
            val memory = buildList {
                addAll(baseMemory)
                if (effectiveIncoming != incoming) add(effectiveIncoming)
                if (ChatPageState.isGroup && cfg.hooks.groupQa) add(GROUP_QA_HINT)
                if (regenerate) add(REGENERATE_HINT)
            }
            val samples = runCatching { store.styleSamples().map { it.text } }
                .getOrDefault(emptyList())
            val result = runBlocking {
                engine.generate(
                    config = cfg,
                    incoming = effectiveIncoming,
                    scene = scene,
                    memory = memory,
                    styleSamples = samples,
                )
            }
            val candidates = result.candidates
            if (candidates.isEmpty()) {
                ChatOverlay.showToast(activity, "模型没给出可用回复")
                return
            }
            runCatching {
                store.addReplyRecord(
                    ReplyRecord(
                        contactId = talker,
                        incoming = effectiveIncoming,
                        candidates = candidates.map { it.text },
                        at = System.currentTimeMillis(),
                    ),
                )
            }.onFailure { XposedBridge.log("[EchoReply] reply record failed: ${it.message}") }

            if (auto) {
                sendAuto(activity, candidates.first().text, onAutoSent)
            } else {
                ChatOverlay.showCard(
                    activity = activity,
                    incoming = effectiveIncoming,
                    candidates = candidates,
                    onFill = { text -> ChatViewFinder.fill(activity, text) },
                    onSend = { text ->
                        val ok = runCatching { ChatViewFinder.send(activity, text) }
                            .getOrDefault(false)
                        if (ok) {
                            runCatching { SentTracker.record(text) }
                                .onFailure {
                                    XposedBridge.log("[EchoReply] sent tracker record failed: ${it.message}")
                                }
                            runCatching { store.addStyleSample(text) }
                                .onFailure {
                                    XposedBridge.log("[EchoReply] style sample failed: ${it.message}")
                                }
                        }
                    },
                    onRemember = { runCatching { store.addMemory(talker, effectiveIncoming) } },
                    onRegenerate = { requestReply(activity, incoming, regenerate = true) },
                )
            }
        } catch (t: Throwable) {
            ChatOverlay.showToast(activity, "生成失败：${t.message ?: t.javaClass.simpleName}")
        }
    }

    /**
     * 图片占位符 → 视觉描述。仅当 incoming 是图片占位符且 vision 配置完整时触发：
     * 主线程取最后一条对方消息里的图片（Base64）→ VisionService.describe → "对方发来一张图片：<描述>"。
     * 未配置 / 取图失败 / 识别失败 / 描述为空 一律返回原 incoming（静默降级，不 toast）。
     */
    private fun describeImageIfNeeded(activity: Activity, cfg: EchoConfig, incoming: String): String {
        val trimmed = incoming.trim()
        val isPlaceholder = IMAGE_PLACEHOLDERS.any { trimmed.equals(it, ignoreCase = true) }
        if (!isPlaceholder) return incoming
        if (!cfg.vision.enabled || cfg.vision.endpoint.isBlank() || cfg.vision.key.isBlank()) {
            return incoming
        }
        val base64 = captureImageBase64(activity)
        if (base64.isNullOrBlank()) {
            XposedBridge.log("[EchoReply] vision skipped: no image captured")
            return incoming
        }
        val desc = runCatching {
            runBlocking { VisionService().describe(cfg, base64) }
        }.onFailure {
            XposedBridge.log("[EchoReply] vision describe failed: ${it.message}")
        }.getOrNull()?.trim()
        if (desc.isNullOrBlank()) {
            XposedBridge.log("[EchoReply] vision skipped: empty description")
            return incoming
        }
        XposedBridge.log("[EchoReply] vision described image: ${desc.take(80)}")
        return "对方发来一张图片：$desc"
    }

    /**
     * 语音占位符 → 语音转写。仅当 incoming 是语音占位符且 asr 配置完整时触发：
     * 主线程取最近一条对方语音的本地路径 → 读字节（>5MB 跳过）→ AsrService.transcribe →
     * "对方发来一段语音：<转写>"。未配置 / 取不到路径 / 文件异常 / 转写失败 / 结果为空
     * 一律返回原 incoming（静默降级，不 toast）。
     */
    private fun transcribeVoiceIfNeeded(activity: Activity, cfg: EchoConfig, incoming: String): String {
        if (!ChatText.isVoicePlaceholder(incoming)) return incoming
        if (!cfg.asr.enabled || cfg.asr.endpoint.isBlank() || cfg.asr.key.isBlank()) {
            return incoming
        }
        val path = captureVoicePath(activity)
        if (path.isNullOrBlank()) {
            XposedBridge.log("[EchoReply] asr skipped: no voice path")
            return incoming
        }
        val file = runCatching { File(path) }.getOrNull()
        if (file == null || !runCatching { file.isFile }.getOrDefault(false)) {
            XposedBridge.log("[EchoReply] asr skipped: voice file missing")
            return incoming
        }
        val size = runCatching { file.length() }.getOrDefault(0L)
        if (size > MAX_VOICE_BYTES) {
            XposedBridge.log("[EchoReply] asr skipped: voice file too large ($size)")
            return incoming
        }
        val bytes = runCatching { file.readBytes() }
            .onFailure { XposedBridge.log("[EchoReply] asr read failed: ${it.message}") }
            .getOrNull()
        if (bytes == null || bytes.isEmpty()) {
            XposedBridge.log("[EchoReply] asr skipped: empty audio")
            return incoming
        }
        if (bytes.size >= 10 && String(bytes, 0, 10, Charsets.US_ASCII).contains("SILK")) {
            XposedBridge.log("[EchoReply] asr: SILK voice detected（OpenAI 兼容接口多不支持，仍尝试转写）")
        }
        val desc = runCatching {
            runBlocking { AsrService().transcribe(cfg, bytes, filename = file.name) }
        }.onFailure {
            XposedBridge.log("[EchoReply] asr transcribe failed: ${it.message}")
        }.getOrNull()?.trim()
        if (desc.isNullOrBlank()) {
            XposedBridge.log("[EchoReply] asr skipped: empty transcript")
            return incoming
        }
        XposedBridge.log("[EchoReply] asr transcribed voice: ${desc.take(80)}")
        return "对方发来一段语音：$desc"
    }

    /**
     * 后台线程取语音路径：post 到主线程执行 [ChatViewFinder.lastVoicePath]，最多等待 2500ms。
     * 超时 / 异常 / post 失败 → null。若已在主线程则直接调用（避免 CountDownLatch 自锁）。
     */
    private fun captureVoicePath(activity: Activity): String? {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            return runCatching { ChatViewFinder.lastVoicePath(activity) }.getOrNull()
        }
        val latch = CountDownLatch(1)
        val holder = arrayOfNulls<String>(1)
        val posted = main.post {
            try {
                holder[0] = runCatching { ChatViewFinder.lastVoicePath(activity) }.getOrNull()
            } finally {
                latch.countDown()
            }
        }
        if (!posted) return null
        val finished = runCatching { latch.await(2500L, TimeUnit.MILLISECONDS) }
            .getOrDefault(false)
        if (!finished) {
            XposedBridge.log("[EchoReply] asr voice path lookup timed out")
            return null
        }
        return holder[0]
    }

    /**
     * 后台线程取图：post 到主线程执行 [ChatViewFinder.lastImageBase64]，最多等待 2500ms。
     * 超时 / 异常 / post 失败 → null。若已在主线程则直接调用（避免 CountDownLatch 自锁）。
     */
    private fun captureImageBase64(activity: Activity): String? {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            return runCatching { ChatViewFinder.lastImageBase64(activity) }.getOrNull()
        }
        val latch = CountDownLatch(1)
        val holder = arrayOfNulls<String>(1)
        val posted = main.post {
            try {
                holder[0] = runCatching { ChatViewFinder.lastImageBase64(activity) }.getOrNull()
            } finally {
                latch.countDown()
            }
        }
        if (!posted) return null
        val finished = runCatching { latch.await(2500L, TimeUnit.MILLISECONDS) }
            .getOrDefault(false)
        if (!finished) {
            XposedBridge.log("[EchoReply] vision image capture timed out")
            return null
        }
        return holder[0]
    }

    /** 自动发送：切回主线程调用 ChatViewFinder.send，成功回调 [onAutoSent]，失败 toast。 */
    private fun sendAuto(activity: Activity, text: String, onAutoSent: ((String) -> Unit)?) {
        main.post {
            runCatching {
                val ok = ChatViewFinder.send(activity, text)
                if (ok) {
                    runCatching { SentTracker.record(text) }
                        .onFailure { XposedBridge.log("[EchoReply] sent tracker record failed: ${it.message}") }
                    runCatching { onAutoSent?.invoke(text) }
                        .onFailure { XposedBridge.log("[EchoReply] onAutoSent failed: ${it.message}") }
                } else {
                    ChatOverlay.showToast(activity, "自动回复：没找到发送按钮")
                }
            }.onFailure {
                XposedBridge.log("[EchoReply] auto send failed: ${it.message}")
                ChatOverlay.showToast(activity, "生成失败：${it.message ?: it.javaClass.simpleName}")
            }
        }
    }

    private companion object {
        /** 宿主把图片消息渲染成的占位符文本（与 incoming 比较时忽略大小写）。 */
        val IMAGE_PLACEHOLDERS = setOf("[图片]", "[照片]", "[Image]", "[image]")

        /** 群聊答疑开启时追加到 memory 末尾的提示语。 */
        const val GROUP_QA_HINT = "这是群聊场景：如果对方在提问，请直接给出简短准确的回答。"

        /** 换一版时追加到 memory 末尾的提示语。 */
        const val REGENERATE_HINT = "换个说法：别和常见写法重复。"

        /** 语音文件大小上限（超过则跳过转写）。 */
        const val MAX_VOICE_BYTES = 5L * 1024L * 1024L
    }
}
