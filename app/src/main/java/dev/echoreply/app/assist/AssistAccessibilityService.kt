package dev.echoreply.app.assist

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.Context
import android.graphics.Path
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import dev.echoreply.app.EchoLog
import dev.echoreply.core.config.ConfigKeys
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

/**
 * 远程协助无障碍服务：
 *  - 记录无障碍事件类型；
 *  - 当 prefs 里 `assist_url` 非空时，每 [POLL_INTERVAL_MS] 毫秒
 *    GET `${assist_url}/assist/cmd?since=<lastIndex>`，按返回的 items 依次执行：
 *      back → 全局返回；home → 全局主页；
 *      tap  → 在 (x * 屏宽, y * 屏高) 派发点击手势；
 *      text → 对当前焦点输入框执行 ACTION_SET_TEXT；
 *  - 网络请求在后台线程，动作执行回主线程；所有系统调用 runCatching 兜底。
 * 用户可随时在系统设置里关闭本服务。
 */
class AssistAccessibilityService : AccessibilityService() {

    private val main = Handler(Looper.getMainLooper())
    private val inFlight = AtomicBoolean(false)

    @Volatile
    private var polling: Boolean = false

    @Volatile
    private var lastIndex: Int = 0

    private val pollTask = object : Runnable {
        override fun run() {
            if (!polling) return
            runCatching { pollOnce() }
            if (polling) main.postDelayed(this, POLL_INTERVAL_MS)
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        polling = true
        lastIndex = 0
        main.removeCallbacks(pollTask)
        main.postDelayed(pollTask, POLL_INTERVAL_MS)
        EchoLog.log(this, "assist a11y connected")
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        EchoLog.log(this, "assist event: ${event.eventType}")
    }

    override fun onInterrupt() {}

    override fun onDestroy() {
        polling = false
        runCatching { main.removeCallbacks(pollTask) }
        runCatching { main.removeCallbacksAndMessages(null) }
        EchoLog.log(this, "assist a11y destroyed")
        super.onDestroy()
    }

    private fun pollOnce() {
        val url = getSharedPreferences(ConfigKeys.PREFS, Context.MODE_PRIVATE)
            .getString(ScreenShareService.KEY_ASSIST_URL, "")
            .orEmpty()
            .trim()
            .trimEnd('/')
        if (url.isEmpty()) return
        if (!inFlight.compareAndSet(false, true)) return
        val since = lastIndex
        Thread({
            try {
                runCatching { fetchAndApply(url, since) }
                    .onFailure {
                        EchoLog.log(this, "assist poll failed: ${it.javaClass.simpleName}")
                    }
            } finally {
                inFlight.set(false)
            }
        }, "echoreply-assist-poll").start()
    }

    private fun fetchAndApply(base: String, since: Int) {
        val request = Request.Builder()
            .url("$base/assist/cmd?since=$since")
            .get()
            .build()
        client.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) return
            val body = resp.body?.string().orEmpty()
            if (body.isBlank()) return
            val obj = runCatching { JSONObject(body) }.getOrNull() ?: return
            val items = obj.optJSONArray("items")
            val next = obj.optInt("next", since)
            val commands = mutableListOf<JSONObject>()
            if (items != null) {
                for (i in 0 until items.length()) {
                    items.optJSONObject(i)?.let { commands.add(it) }
                }
            }
            lastIndex = next.coerceAtLeast(0)
            if (commands.isEmpty()) return
            main.post {
                for (cmd in commands) {
                    runCatching { execute(cmd) }
                        .onFailure { EchoLog.log(this, "assist cmd failed: ${it.javaClass.simpleName}") }
                }
            }
        }
    }

    private fun execute(item: JSONObject) {
        when (val cmd = item.optString("cmd").trim()) {
            "back" -> performGlobalAction(GLOBAL_ACTION_BACK)
            "home" -> performGlobalAction(GLOBAL_ACTION_HOME)
            "tap" -> tap(item.optDouble("x", Double.NaN), item.optDouble("y", Double.NaN))
            "text" -> setFocusedText(item.optString("text"))
            else -> EchoLog.log(this, "assist unknown cmd: $cmd")
        }
    }

    private fun tap(x: Double, y: Double) {
        if (x.isNaN() || y.isNaN()) return
        val metrics = resources.displayMetrics
        val width = metrics.widthPixels
        val height = metrics.heightPixels
        if (width <= 0 || height <= 0) return
        val px = (x.coerceIn(0.0, 1.0) * width).toFloat()
        val py = (y.coerceIn(0.0, 1.0) * height).toFloat()
        val path = Path().apply {
            moveTo(px, py)
            lineTo(px, py + 1f)
        }
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0L, 60L))
            .build()
        dispatchGesture(gesture, null, null)
    }

    private fun setFocusedText(text: String) {
        val node = findFocus(AccessibilityNodeInfo.FOCUS_INPUT)
            ?: rootInActiveWindow?.findFocus(AccessibilityNodeInfo.FOCUS_INPUT)
            ?: return
        val args = Bundle().apply {
            putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, text)
        }
        node.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)
    }

    companion object {
        private const val POLL_INTERVAL_MS = 2000L
        private val client: OkHttpClient by lazy {
            OkHttpClient.Builder()
                .connectTimeout(3, TimeUnit.SECONDS)
                .readTimeout(5, TimeUnit.SECONDS)
                .writeTimeout(5, TimeUnit.SECONDS)
                .callTimeout(8, TimeUnit.SECONDS)
                .build()
        }
    }
}
