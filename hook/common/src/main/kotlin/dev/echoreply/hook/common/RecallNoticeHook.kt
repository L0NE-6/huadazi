package dev.echoreply.hook.common

import android.widget.TextView
import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.XC_MethodHook.MethodHookParam
import de.robv.android.xposed.XposedBridge
import dev.echoreply.core.data.EchoStore

/**
 * 防撤回拦截（视图级提示改写）。
 *
 * 宿主把「撤回了一条消息」写入 TextView 时，若当前聊天页有 10 分钟内同一 talker 的撤回留档，
 * 就把提示文案改写为「撤回了一条消息（原内容：…）」，让撤回内容直接显示在聊天页里。
 *
 * [installOnce] 幂等；所有异常都在 hook 内吞掉并记日志，绝不抛给宿主。
 */
object RecallNoticeHook {

    private const val RECALL_NOTICE = "撤回了一条消息"
    private const val RECALL_NOTICE_SHORT = "撤回了一条"
    private const val RECALL_WINDOW_MS = 10 * 60 * 1000L
    private const val PREVIEW_MAX_CHARS = 60

    @Volatile
    private var installed: Boolean = false

    /** 安装 TextView.setText 的 before hook（幂等）。 */
    fun installOnce() {
        synchronized(this) {
            if (installed) return
            runCatching {
                XposedBridge.hookAllMethods(
                    TextView::class.java,
                    "setText",
                    object : XC_MethodHook() {
                        override fun beforeHookedMethod(param: MethodHookParam) {
                            runCatching { rewriteRecallNotice(param) }
                                .onFailure {
                                    XposedBridge.log("[EchoReply] recall notice hook failed: ${it.message}")
                                }
                        }
                    },
                )
            }.onSuccess {
                installed = true
            }.onFailure {
                XposedBridge.log("[EchoReply] recall notice hook install failed: ${it.message}")
            }
        }
    }

    private fun rewriteRecallNotice(param: MethodHookParam) {
        val args = param.args ?: return
        if (args.isEmpty()) return
        val original = args[0] as? CharSequence ?: return
        val text = original.toString()
        if (!text.contains(RECALL_NOTICE) && !text.contains(RECALL_NOTICE_SHORT)) return
        if (!ChatPageState.active) return
        val activity = ChatPageState.activity ?: return
        val appContext = runCatching { activity.applicationContext }.getOrNull() ?: return
        val record = runCatching { EchoStore(appContext).recallRecords().lastOrNull() }.getOrNull() ?: return
        if (record.contactId != ChatPageState.talker) return
        if (record.text.isBlank()) return
        val age = System.currentTimeMillis() - record.at
        if (age < 0L || age > RECALL_WINDOW_MS) return
        args[0] = "撤回了一条消息（原内容：${record.text.take(PREVIEW_MAX_CHARS)}）"
    }
}
