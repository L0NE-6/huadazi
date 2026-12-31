package dev.echoreply.hook.common

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import de.robv.android.xposed.XposedBridge
import dev.echoreply.core.prompt.ReplyCandidate

/**
 * 聊天页悬浮 UI：悬浮球 + 回复建议卡片。
 * 公开方法内部统一 post 到主线程，可在任意线程调用；只用 android.widget.*，不依赖 Compose。
 */
object ChatOverlay {

    private const val TAG_BALL = "echoreply_ball"
    private const val TAG_CARD = "echoreply_card"
    private const val TAG_BAR = "echoreply_bar"

    private val COLOR_PRIMARY = 0xFF2F6B5A.toInt()
    private val COLOR_BAR = 0xCC2F6B5A.toInt()
    private val COLOR_WHITE = 0xFFFFFFFF.toInt()
    private val COLOR_TEXT = 0xFF222222.toInt()
    private val COLOR_SUBTEXT = 0xFF888888.toInt()
    private val COLOR_BUTTON_BG = 0xFFEFF4F2.toInt()

    private val main = Handler(Looper.getMainLooper())

    @Volatile
    private var cardView: View? = null

    /**
     * 在 decorView 右侧中部挂一个 40dp 圆形悬浮球（文字 "AI"）。先移除旧球。
     */
    fun showBall(activity: Activity, onClick: () -> Unit) {
        main.post {
            runCatching {
                val decor = decorOf(activity) ?: return@runCatching
                removeTagged(decor, TAG_BALL)
                val size = dp(activity, 40)
                val ball = TextView(activity).apply {
                    text = "AI"
                    textSize = 14f
                    setTextColor(COLOR_WHITE)
                    gravity = Gravity.CENTER
                    includeFontPadding = false
                    background = GradientDrawable().apply {
                        shape = GradientDrawable.OVAL
                        setColor(COLOR_PRIMARY)
                    }
                    isClickable = true
                    isFocusable = false
                    elevation = dp(activity, 4).toFloat()
                    tag = TAG_BALL
                    setOnClickListener {
                        runCatching { onClick() }
                            .onFailure { XposedBridge.log("[EchoReply] ball click failed: ${it.message}") }
                    }
                }
                val params = FrameLayout.LayoutParams(size, size).apply {
                    gravity = Gravity.END or Gravity.CENTER_VERTICAL
                    marginEnd = dp(activity, 8)
                }
                decor.addView(ball, params)
            }.onFailure { XposedBridge.log("[EchoReply] showBall failed: ${it.message}") }
        }
    }

    /**
     * 在 decorView 顶部居中挂一个细条（高约 30dp、圆角、半透明主题色、白字「✦ AI 回复」）。
     * 先移除旧条；点击回调 [onClick]。
     */
    fun showBar(activity: Activity, onClick: () -> Unit) {
        main.post {
            runCatching {
                val decor = decorOf(activity) ?: return@runCatching
                removeTagged(decor, TAG_BAR)
                val bar = TextView(activity).apply {
                    text = "✦ AI 回复"
                    textSize = 12f
                    setTextColor(COLOR_WHITE)
                    gravity = Gravity.CENTER
                    includeFontPadding = false
                    setPadding(dp(activity, 14), 0, dp(activity, 14), 0)
                    background = GradientDrawable().apply {
                        shape = GradientDrawable.RECTANGLE
                        setColor(COLOR_BAR)
                        cornerRadius = dp(activity, 15).toFloat()
                    }
                    isClickable = true
                    isFocusable = false
                    elevation = dp(activity, 4).toFloat()
                    tag = TAG_BAR
                    setOnClickListener {
                        runCatching { onClick() }
                            .onFailure { XposedBridge.log("[EchoReply] bar click failed: ${it.message}") }
                    }
                }
                val params = FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.WRAP_CONTENT,
                    dp(activity, 30),
                ).apply {
                    gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
                    topMargin = dp(activity, 6)
                }
                decor.addView(bar, params)
            }.onFailure { XposedBridge.log("[EchoReply] showBar failed: ${it.message}") }
        }
    }

    /**
     * 在 decorView 底部挂回复建议卡片。先移除旧卡片。
     * [onRegenerate] 非空时标题行提供「换一版」按钮。
     */
    fun showCard(
        activity: Activity,
        incoming: String,
        candidates: List<ReplyCandidate>,
        onFill: (String) -> Unit,
        onSend: (String) -> Unit,
        onRemember: (() -> Unit)? = null,
        onRegenerate: (() -> Unit)? = null,
    ) {
        main.post {
            runCatching {
                val decor = decorOf(activity) ?: return@runCatching
                removeTagged(decor, TAG_CARD)
                cardView?.let { old -> (old.parent as? ViewGroup)?.removeView(old) }
                cardView = null

                val card = LinearLayout(activity).apply {
                    orientation = LinearLayout.VERTICAL
                    setPadding(dp(activity, 14), dp(activity, 12), dp(activity, 14), dp(activity, 12))
                    background = GradientDrawable().apply {
                        shape = GradientDrawable.RECTANGLE
                        setColor(COLOR_WHITE)
                        cornerRadius = dp(activity, 14).toFloat()
                        setStroke(dp(activity, 1), 0x22000000)
                    }
                    elevation = dp(activity, 6).toFloat()
                    isClickable = true
                    tag = TAG_CARD
                }

                card.addView(
                    buildHeader(activity, onRegenerate),
                    LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                    ),
                )

                val preview = TextView(activity).apply {
                    text = incoming
                    textSize = 12f
                    setTextColor(COLOR_SUBTEXT)
                    maxLines = 2
                    ellipsize = TextUtils.TruncateAt.END
                }
                card.addView(
                    preview,
                    LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                    ).apply { topMargin = dp(activity, 4) },
                )

                card.addView(
                    buildRememberButton(activity, onRemember),
                    LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                    ).apply { topMargin = dp(activity, 4) },
                )

                for (candidate in candidates) {
                    card.addView(
                        buildCandidateBlock(activity, candidate, onFill, onSend),
                        LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT,
                            LinearLayout.LayoutParams.WRAP_CONTENT,
                        ).apply { topMargin = dp(activity, 10) },
                    )
                }

                val params = FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.WRAP_CONTENT,
                ).apply {
                    gravity = Gravity.BOTTOM
                    marginStart = dp(activity, 8)
                    marginEnd = dp(activity, 8)
                    bottomMargin = dp(activity, 10)
                }
                decor.addView(card, params)
                cardView = card
            }.onFailure { XposedBridge.log("[EchoReply] showCard failed: ${it.message}") }
        }
    }

    fun hideCard() {
        main.post {
            runCatching {
                val card = cardView ?: return@runCatching
                cardView = null
                (card.parent as? ViewGroup)?.removeView(card)
            }.onFailure { XposedBridge.log("[EchoReply] hideCard failed: ${it.message}") }
        }
    }

    /**
     * 移除指定 activity 上的悬浮球、细条和卡片。
     */
    fun hideAll(activity: Activity) {
        main.post {
            runCatching {
                val decor = decorOf(activity) ?: return@runCatching
                val card = cardView
                removeTagged(decor, TAG_BALL)
                removeTagged(decor, TAG_BAR)
                removeTagged(decor, TAG_CARD)
                if (card == null || card.parent === decor) cardView = null
            }.onFailure { XposedBridge.log("[EchoReply] hideAll failed: ${it.message}") }
        }
    }

    fun showToast(activity: Activity, text: String) {
        main.post {
            runCatching {
                Toast.makeText(activity.applicationContext, text, Toast.LENGTH_SHORT).show()
            }.onFailure { XposedBridge.log("[EchoReply] toast failed: ${it.message}") }
        }
    }

    private fun buildHeader(activity: Activity, onRegenerate: (() -> Unit)?): View {
        val header = LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val title = TextView(activity).apply {
            text = "回复建议"
            textSize = 14f
            setTextColor(COLOR_TEXT)
            setTypeface(typeface, Typeface.BOLD)
        }
        header.addView(
            title,
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f),
        )
        val regenerate = TextView(activity).apply {
            text = "换一版"
            textSize = 12f
            setTextColor(COLOR_PRIMARY)
            gravity = Gravity.CENTER
            isClickable = true
            setPadding(dp(activity, 8), dp(activity, 3), dp(activity, 8), dp(activity, 3))
            setOnClickListener {
                runCatching { onRegenerate?.invoke() }
                    .onFailure { XposedBridge.log("[EchoReply] regenerate action failed: ${it.message}") }
            }
        }
        header.addView(
            regenerate,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT,
            ).apply { marginEnd = dp(activity, 4) },
        )
        val close = TextView(activity).apply {
            text = "×"
            textSize = 20f
            setTextColor(COLOR_SUBTEXT)
            gravity = Gravity.CENTER
            isClickable = true
            setPadding(dp(activity, 8), dp(activity, 2), dp(activity, 2), dp(activity, 2))
            setOnClickListener { hideCard() }
        }
        header.addView(
            close,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT,
            ),
        )
        return header
    }

    /** 「记入记忆」小按钮：点击回调 [onRemember] 并提示已记入记忆。 */
    private fun buildRememberButton(activity: Activity, onRemember: (() -> Unit)?): TextView =
        TextView(activity).apply {
            text = "记入记忆"
            textSize = 12f
            setTextColor(COLOR_PRIMARY)
            gravity = Gravity.CENTER
            isClickable = true
            setPadding(dp(activity, 8), dp(activity, 3), dp(activity, 8), dp(activity, 3))
            setOnClickListener {
                runCatching { onRemember?.invoke() }
                    .onFailure { XposedBridge.log("[EchoReply] remember action failed: ${it.message}") }
                runCatching { Toast.makeText(activity, "已记入记忆", Toast.LENGTH_SHORT).show() }
                    .onFailure { XposedBridge.log("[EchoReply] remember toast failed: ${it.message}") }
            }
        }

    private fun buildCandidateBlock(
        activity: Activity,
        candidate: ReplyCandidate,
        onFill: (String) -> Unit,
        onSend: (String) -> Unit,
    ): View {
        val block = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
        }

        val label = TextView(activity).apply {
            text = candidate.strategy.label
            textSize = 12f
            setTextColor(COLOR_PRIMARY)
            setTypeface(typeface, Typeface.BOLD)
        }
        block.addView(
            label,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT,
            ),
        )

        val content = TextView(activity).apply {
            text = candidate.text
            textSize = 15f
            setTextColor(COLOR_TEXT)
        }
        block.addView(
            content,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT,
            ).apply { topMargin = dp(activity, 2) },
        )

        val actions = LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.END
        }
        actions.addView(
            actionButton(activity, "复制") {
                copyToClipboard(activity, candidate.text)
                showToast(activity, "已复制")
            },
        )
        actions.addView(
            actionButton(activity, "填入") {
                runCatching { onFill(candidate.text) }
                    .onFailure { XposedBridge.log("[EchoReply] fill action failed: ${it.message}") }
                hideCard()
            },
        )
        actions.addView(
            actionButton(activity, "发送") {
                runCatching { onSend(candidate.text) }
                    .onFailure { XposedBridge.log("[EchoReply] send action failed: ${it.message}") }
                hideCard()
            },
        )
        block.addView(
            actions,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT,
            ).apply { topMargin = dp(activity, 4) },
        )
        return block
    }

    private fun actionButton(activity: Activity, label: String, onClick: () -> Unit): TextView =
        TextView(activity).apply {
            text = label
            textSize = 13f
            setTextColor(COLOR_PRIMARY)
            gravity = Gravity.CENTER
            isClickable = true
            setPadding(dp(activity, 10), dp(activity, 4), dp(activity, 10), dp(activity, 4))
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                setColor(COLOR_BUTTON_BG)
                cornerRadius = dp(activity, 6).toFloat()
            }
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT,
            ).apply { marginStart = dp(activity, 6) }
            setOnClickListener {
                runCatching { onClick() }
                    .onFailure { XposedBridge.log("[EchoReply] card action failed: ${it.message}") }
            }
        }

    private fun copyToClipboard(activity: Activity, text: String) {
        runCatching {
            val manager = activity.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
            manager.setPrimaryClip(ClipData.newPlainText("EchoReply", text))
        }.onFailure { XposedBridge.log("[EchoReply] clipboard failed: ${it.message}") }
    }

    private fun decorOf(activity: Activity): ViewGroup? =
        runCatching { (activity.window?.decorView) as? ViewGroup }.getOrNull()

    private fun dp(activity: Activity, value: Int): Int =
        (value * activity.resources.displayMetrics.density + 0.5f).toInt()

    private fun removeTagged(parent: ViewGroup, tag: String) {
        for (i in parent.childCount - 1 downTo 0) {
            val child = parent.getChildAt(i) ?: continue
            if (child.tag == tag) parent.removeViewAt(i)
        }
    }
}
