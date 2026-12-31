package dev.echoreply.hook.common

import android.app.Activity
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import android.util.Base64
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import java.io.ByteArrayOutputStream
import java.util.ArrayDeque
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * 聊天页视图定位：输入框、发送按钮、聊天列表消息行（通用视图型实现）。
 * 所有方法假定在主线程调用（调用方负责 post 到主线程）。
 */
object ChatViewFinder {

    /** [send] 未显式传入文案候选时使用的默认发送按钮文案（与 [HostSpec.sendLabels] 默认值一致）。 */
    private val DEFAULT_SEND_LABELS = listOf("发送", "Send", "send")

    /** 当前宿主的发送按钮文案（ChatPageHooks.install 按 HostSpec.sendLabels 设置）。 */
    @Volatile
    var activeSendLabels: List<String> = DEFAULT_SEND_LABELS

    /** 图片消息占位符（忽略大小写比较）。 */
    private val IMAGE_PLACEHOLDERS = setOf("[图片]", "[照片]", "[Image]")

    /**
     * 路线 B（结构化消息读取）提供者：由宿主适配器安装后注册，返回最近一条对方消息行。
     * 主线程调用；返回 null 或未注册时回退到视图遍历。
     */
    @Volatile
    var structuredProvider: ((Activity) -> ChatText.Row?)? = null

    /** 路线 B 提供的最近一条对方语音消息本地路径；未注册或取不到返回 null。 */
    @Volatile
    var structuredVoicePath: (() -> String?)? = null

    /**
     * 遍历 decorView，找可见、enabled、height>0、位于屏幕下半部的 EditText，取最靠下的一个。
     */
    fun findInput(activity: Activity): EditText? {
        val root = decorOf(activity) ?: return null
        val rootLoc = IntArray(2)
        runCatching { root.getLocationOnScreen(rootLoc) }
        val rootHeight = if (root.height > 0) root.height else activity.resources.displayMetrics.heightPixels
        if (rootHeight <= 0) return null
        val lowerHalfStart = rootLoc[1] + rootHeight / 2

        var best: EditText? = null
        var bestBottom = Int.MIN_VALUE
        forEachView(root) { v ->
            if (v !is EditText) return@forEachView
            if (!isVisible(v) || !v.isEnabled || v.height <= 0) return@forEachView
            val loc = IntArray(2)
            runCatching { v.getLocationOnScreen(loc) }
            val centerY = loc[1] + v.height / 2
            if (centerY < lowerHalfStart) return@forEachView
            val bottom = loc[1] + v.height
            if (bottom > bestBottom) {
                bestBottom = bottom
                best = v
            }
        }
        return best
    }

    /**
     * 先按文本 / contentDescription 找 clickable 的发送按钮（文案匹配用传入的 [sendLabels]）；
     * 找不到则退回到 input 的父容器里找位于 input 右侧的 clickable 子 View。
     */
    fun findSendButton(activity: Activity, input: EditText?, sendLabels: List<String>): View? {
        val root = decorOf(activity) ?: return null
        val matches = ArrayList<View>()
        forEachView(root) { v ->
            if (v is EditText) return@forEachView
            if (!isVisible(v)) return@forEachView
            val text = (v as? TextView)?.text
            val desc = v.contentDescription
            if (text.isNullOrEmpty() && desc.isNullOrEmpty()) return@forEachView
            if (!looksLikeSendButton(text, desc, sendLabels)) return@forEachView
            val target = clickableSelfOrAncestor(v) ?: return@forEachView
            if (matches.none { it === target }) matches.add(target)
        }
        if (matches.isNotEmpty()) {
            val enabled = matches.filter { it.isEnabled }
            val pool = if (enabled.isNotEmpty()) enabled else matches
            return pickClosestToInput(pool, input)
        }

        val inputView = input ?: return null
        val parent = inputView.parent as? ViewGroup ?: return null
        val rightSide = ArrayList<View>()
        for (i in 0 until parent.childCount) {
            val child = parent.getChildAt(i) ?: continue
            if (child === inputView) continue
            if (!isVisible(child)) continue
            if (child.left < inputView.right) continue
            val target = findClickableSelfOrDescendant(child) ?: continue
            if (rightSide.none { it === target }) rightSide.add(target)
        }
        if (rightSide.isEmpty()) return null
        val enabled = rightSide.filter { it.isEnabled }
        val pool = if (enabled.isNotEmpty()) enabled else rightSide
        return pool.minByOrNull { it.left } ?: pool.first()
    }

    /**
     * 找到聊天列表容器，按 child 顺序把每个 child 下所有 TextView 文本合成一行消息。
     */
    fun collectRows(activity: Activity): List<ChatText.Row> {
        val container = findChatContainer(activity) ?: return emptyList()
        val parentWidth = container.width
        val pw = parentWidth.toFloat()
        val rows = ArrayList<ChatText.Row>()
        for (i in 0 until container.childCount) {
            val child = container.getChildAt(i) ?: continue
            val text = collectText(child).trim()
            if (text.isEmpty()) continue
            val fromMe = isFromMeRow(child, pw, parentWidth)
            val system = isSystemRow(child, pw, parentWidth)
            rows.add(ChatText.Row(text = text, fromMe = fromMe, system = system))
        }
        return rows
    }

    fun lastIncoming(activity: Activity): String? =
        runCatching { ChatText.pickLastIncoming(collectRows(activity)) }.getOrNull()

    /**
     * 取最后一条「对方发来的」消息行（含 [图片] 等占位符文本），没有则 null。
     * 先尝试路线 B 的结构化提供者（[structuredProvider]），取不到再走视图遍历：
     * 与 [collectRows] 使用同一套 fromMe / system 启发式，从后往前遍历聊天列表 child。
     */
    fun lastIncomingRow(activity: Activity): ChatText.Row? {
        val structured = runCatching { structuredProvider?.invoke(activity) }.getOrNull()
        if (structured != null) return structured
        return runCatching {
            val container = findChatContainer(activity) ?: return@runCatching null
            val parentWidth = container.width
            val pw = parentWidth.toFloat()
            for (i in container.childCount - 1 downTo 0) {
                val child = container.getChildAt(i) ?: continue
                if (isFromMeRow(child, pw, parentWidth)) continue
                if (isSystemRow(child, pw, parentWidth)) continue
                val text = collectText(child).trim()
                if (text.isEmpty()) continue
                return@runCatching ChatText.Row(text = text, fromMe = false, system = false)
            }
            null
        }.getOrNull()
    }

    /**
     * 最近一条对方语音消息的本地文件路径（路线 B 结构化提供者）；未注册 / 取不到 / 异常 → null。
     * 假定在主线程调用。
     */
    @Suppress("UNUSED_PARAMETER")
    fun lastVoicePath(activity: Activity): String? =
        runCatching { structuredVoicePath?.invoke() }.getOrNull()

    /**
     * 取聊天列表里最后一条对方消息中的图片（BitmapDrawable），最长边缩放到 <= [maxSide]，
     * JPEG(80) 压缩后 Base64（NO_WRAP）。找不到图片 / 异常 → null。
     *
     * 只检查最后一条对方消息行：若该行是普通文本（不含图片占位符）则直接返回 null，
     * 避免把头像等小图标误当成消息图片；同一行内存在多张 BitmapDrawable 时取像素面积最大者。
     */
    fun lastImageBase64(activity: Activity, maxSide: Int = 768): String? = runCatching {
        val container = findChatContainer(activity) ?: return@runCatching null
        val parentWidth = container.width
        val pw = parentWidth.toFloat()
        for (i in container.childCount - 1 downTo 0) {
            val child = container.getChildAt(i) ?: continue
            if (isFromMeRow(child, pw, parentWidth)) continue
            if (isSystemRow(child, pw, parentWidth)) continue
            val text = collectText(child).trim()
            if (text.isNotEmpty() && !isImagePlaceholder(text)) return@runCatching null
            val bitmap = findLargestBitmap(child, parentWidth)
            if (bitmap == null) {
                if (text.isNotEmpty()) return@runCatching null
                continue
            }
            return@runCatching encodeImageBase64(bitmap, maxSide)
        }
        null
    }.getOrNull()

    fun fill(activity: Activity, text: String): Boolean = runCatching {
        val input = findInput(activity) ?: return@runCatching false
        input.setText(text)
        input.setSelection(input.text?.length ?: 0)
        true
    }.getOrDefault(false)

    fun send(activity: Activity, text: String): Boolean = runCatching {
        val input = findInput(activity) ?: return@runCatching false
        input.setText(text)
        input.setSelection(input.text?.length ?: 0)
        val button = findSendButton(activity, input, activeSendLabels) ?: return@runCatching false
        button.performClick()
        true
    }.getOrDefault(false)

    /**
     * 判断 text 或 contentDescription 是否像发送按钮：
     * 去掉所有空白后等于 / 包含 [sendLabels] 之一（大小写不敏感）；null 或空 → false。
     */
    private fun looksLikeSendButton(
        text: CharSequence?,
        contentDescription: CharSequence?,
        sendLabels: List<String>,
    ): Boolean = matchesSendLabel(text, sendLabels) || matchesSendLabel(contentDescription, sendLabels)

    private fun matchesSendLabel(value: CharSequence?, sendLabels: List<String>): Boolean {
        if (value == null) return false
        val normalized = normalizeLabel(value.toString())
        if (normalized.isEmpty()) return false
        return sendLabels.any { label ->
            val target = normalizeLabel(label)
            target.isNotEmpty() && (normalized == target || normalized.contains(target))
        }
    }

    private fun normalizeLabel(value: String): String =
        value.filterNot { it.isWhitespace() }.lowercase()

    private fun collectText(root: View): String {
        val parts = ArrayList<String>()
        forEachView(root) { v ->
            if (v !is TextView || v is EditText) return@forEachView
            if (!isVisible(v)) return@forEachView
            val text = runCatching { v.text?.toString() }.getOrNull()
            if (text != null && text.isNotBlank()) parts.add(text.trim())
        }
        return parts.joinToString("\n")
    }

    /**
     * 找聊天列表容器：可见的 RecyclerView/ListView 优先，其次类名含 Chatting 的容器，
     * 同类里取 childCount 最大者（与 [collectRows] 原有启发式一致）。
     */
    private fun findChatContainer(activity: Activity): ViewGroup? {
        val root = decorOf(activity) ?: return null
        val listViews = ArrayList<ViewGroup>()
        val chattingViews = ArrayList<ViewGroup>()
        forEachView(root) { v ->
            if (v !is ViewGroup) return@forEachView
            if (v.childCount <= 0) return@forEachView
            val name = runCatching { v.javaClass.name }.getOrNull() ?: return@forEachView
            if (name.contains("RecyclerView") || name.contains("ListView")) {
                listViews.add(v)
            } else if (name.contains("Chatting")) {
                chattingViews.add(v)
            }
        }

        val visibleLists = listViews.filter { isVisible(it) }
        val visibleChatting = chattingViews.filter { isVisible(it) }
        val pool = when {
            visibleLists.isNotEmpty() -> visibleLists
            visibleChatting.isNotEmpty() -> visibleChatting
            listViews.isNotEmpty() -> listViews
            else -> chattingViews
        }
        return pool.maxByOrNull { it.childCount }
    }

    /** 靠右的消息行视为自己发的。 */
    private fun isFromMeRow(child: View, pw: Float, parentWidth: Int): Boolean =
        parentWidth > 0 &&
            child.left > pw * 0.35f &&
            child.right >= pw * 0.85f

    /** 宽度小于容器 60% 且水平居中的消息行视为系统提示。 */
    private fun isSystemRow(child: View, pw: Float, parentWidth: Int): Boolean {
        if (parentWidth <= 0) return false
        val centerX = (child.left + child.right) / 2f
        return child.width < pw * 0.6f && abs(centerX - pw / 2f) < pw * 0.12f
    }

    /** 消息文本是否含图片占位符（[图片] / [照片] / [Image]，忽略大小写）。 */
    private fun isImagePlaceholder(text: String): Boolean =
        IMAGE_PLACEHOLDERS.any { text.contains(it, ignoreCase = true) }

    /**
     * 在消息行子树里找像素面积最大的 BitmapDrawable 对应的 bitmap。
     * 跳过已回收 / 尺寸非法的 bitmap，以及已布局且明显偏小（头像 / 小图标）的 ImageView。
     */
    private fun findLargestBitmap(root: View, containerWidth: Int): Bitmap? {
        var best: Bitmap? = null
        var bestScore = Long.MIN_VALUE
        forEachView(root) { v ->
            if (v !is ImageView) return@forEachView
            val drawable = v.drawable as? BitmapDrawable ?: return@forEachView
            val bitmap = drawable.bitmap ?: return@forEachView
            if (bitmap.isRecycled || bitmap.width <= 0 || bitmap.height <= 0) return@forEachView
            if (containerWidth > 0 && v.width > 0 && v.height > 0 &&
                v.width < containerWidth * 0.15f && v.height < containerWidth * 0.15f
            ) {
                return@forEachView
            }
            val score = bitmap.width.toLong() * bitmap.height.toLong()
            if (score > bestScore) {
                bestScore = score
                best = bitmap
            }
        }
        return best
    }

    /**
     * bitmap → 最长边 <= [maxSide] 的等比缩放副本 → JPEG(80) → Base64(NO_WRAP)。
     * 只回收缩放生成的新 bitmap，不回收原 drawable 持有的 bitmap。
     */
    private fun encodeImageBase64(source: Bitmap, maxSide: Int): String? {
        val w = source.width
        val h = source.height
        if (w <= 0 || h <= 0) return null
        val limit = maxSide.coerceAtLeast(1)
        val longest = maxOf(w, h)
        val scaled: Bitmap = if (longest > limit) {
            val ratio = limit.toFloat() / longest.toFloat()
            val newW = (w * ratio).roundToInt().coerceAtLeast(1)
            val newH = (h * ratio).roundToInt().coerceAtLeast(1)
            runCatching { Bitmap.createScaledBitmap(source, newW, newH, true) }.getOrNull()
                ?: return null
        } else {
            source
        }
        val baos = ByteArrayOutputStream()
        return try {
            if (!scaled.compress(Bitmap.CompressFormat.JPEG, 80, baos)) return null
            val bytes = baos.toByteArray()
            if (bytes.isEmpty()) return null
            Base64.encodeToString(bytes, Base64.NO_WRAP)
        } finally {
            if (scaled !== source) runCatching { scaled.recycle() }
            runCatching { baos.close() }
        }
    }

    private fun clickableSelfOrAncestor(view: View): View? {
        var current: View? = view
        for (i in 0 until 4) {
            val v = current ?: return null
            if (v.isClickable) return v
            current = v.parent as? View
        }
        return null
    }

    private fun findClickableSelfOrDescendant(view: View, depth: Int = 0): View? {
        if (view.isClickable) return view
        if (depth >= 3) return null
        if (view is ViewGroup) {
            for (i in 0 until view.childCount) {
                val child = view.getChildAt(i) ?: continue
                if (!isVisible(child)) continue
                val found = findClickableSelfOrDescendant(child, depth + 1)
                if (found != null) return found
            }
        }
        return null
    }

    private fun pickClosestToInput(views: List<View>, input: EditText?): View? {
        if (views.isEmpty()) return null
        if (input == null) {
            return views.maxByOrNull { v ->
                val loc = IntArray(2)
                runCatching { v.getLocationOnScreen(loc) }
                loc[1] + v.height
            }
        }
        val inputLoc = IntArray(2)
        runCatching { input.getLocationOnScreen(inputLoc) }
        val inputCenter = inputLoc[1] + input.height / 2
        return views.minByOrNull { v ->
            val loc = IntArray(2)
            runCatching { v.getLocationOnScreen(loc) }
            abs(loc[1] + v.height / 2 - inputCenter)
        }
    }

    private fun isVisible(view: View): Boolean =
        view.visibility == View.VISIBLE && view.isShown

    private fun decorOf(activity: Activity): View? =
        runCatching { activity.window?.decorView }.getOrNull()

    private fun forEachView(root: View, action: (View) -> Unit) {
        val queue = ArrayDeque<View>()
        queue.addLast(root)
        while (queue.isNotEmpty()) {
            val current = queue.pollFirst() ?: continue
            runCatching { action(current) }
            if (current is ViewGroup) {
                runCatching {
                    for (i in 0 until current.childCount) {
                        val child = current.getChildAt(i)
                        if (child != null) queue.addLast(child)
                    }
                }
            }
        }
    }
}
