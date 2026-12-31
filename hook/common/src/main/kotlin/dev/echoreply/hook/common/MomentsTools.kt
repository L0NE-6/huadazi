package dev.echoreply.hook.common

import android.app.Activity
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.widget.ListView
import android.widget.TextView
import de.robv.android.xposed.XposedBridge
import dev.echoreply.core.config.EchoConfig
import java.util.ArrayDeque

/**
 * 朋友圈工具（视图级，尽力而为）。
 *
 * 仅在类名包含 [MOMENTS_CLASS_HINTS] 之一的 Activity 上生效：
 *  - keywordFilter：文本包含任一关键词的 feed 行隐藏（GONE）；
 *  - hideAds：文本包含「广告」/「推广」的 feed 行隐藏（GONE）；
 *  - monitorContacts：文本包含任一联系人名的行 toast 提醒（每行只提示一次，按行文本 hash 去重）；
 *  - autoRefresh：把找到的第一个 RecyclerView / ListView 滚回顶部。
 *
 * 与宿主模块的类名级 hook（WeChatMomentsHook）互补：自动进入朋友圈、自动刷新触发、
 * 隐藏访客、禁止视频自动播放、自动评论由 WeChatMomentsHook 负责；本对象继续负责
 * 视图级过滤 / 去广告 / 监控 / 滚顶，两者互不依赖、可同时开启。
 * 所有操作均 runCatching 并在主线程执行，失败只记日志，绝不抛给宿主。
 */
object MomentsTools {

    /** 朋友圈页面类名片段（忽略大小写匹配）。 */
    private val MOMENTS_CLASS_HINTS = listOf(
        "SnsTimeLine",
        "SnsTimeline",
        "Moments",
        "TimeLine",
        "FriendCircle",
        "Feed",
    )

    /** 广告行关键词。 */
    private val AD_KEYWORDS = listOf("广告", "推广")

    /** feed 行宽度判定阈值：达到屏幕宽度的 80% 即视为整行容器。 */
    private const val ROW_WIDTH_RATIO = 0.8f

    /** 从命中文本向上最多查找的父层级数。 */
    private const val MAX_ROW_UP_LEVELS = 6

    private val main = Handler(Looper.getMainLooper())

    /** 已提示过的 feed 行文本 hash，避免同一行在多次 onResume 中重复 toast。 */
    private val notifiedRowHashes = HashSet<Int>()

    /** Activity onResume 时调用；内部按类名判断是否朋友圈页，不是则直接返回。 */
    fun onActivityResumed(activity: Activity, cfg: EchoConfig) {
        runOnMain {
            val className = activity.javaClass.name
            if (MOMENTS_CLASS_HINTS.none { className.contains(it, ignoreCase = true) }) return@runOnMain
            applyTools(activity, cfg)
        }
    }

    /** Activity onPause 时调用；目前不持有 Activity 引用，保留钩子便于后续扩展。 */
    fun onActivityPaused(activity: Activity) {
        runOnMain {
            // 视图级工具不缓存视图 / Activity，离开页面无需清理；此处仅保留生命周期入口。
            activity.javaClass.name
        }
    }

    private fun applyTools(activity: Activity, cfg: EchoConfig) {
        val moments = cfg.hooks.moments
        val keywords = moments.keywordFilter.filter { it.isNotBlank() }
        val contacts = moments.monitorContacts.filter { it.isNotBlank() }
        if (keywords.isEmpty() && !moments.hideAds && contacts.isEmpty() && !moments.autoRefresh) return
        val decor = runCatching { activity.window?.decorView }.getOrNull() ?: return
        val screenWidth = runCatching { activity.resources.displayMetrics.widthPixels }.getOrDefault(0)

        if (keywords.isNotEmpty() || moments.hideAds || contacts.isNotEmpty()) {
            val textViews = collectTextViews(decor)
            if (keywords.isNotEmpty()) {
                for ((view, text) in textViews) {
                    if (keywords.any { text.contains(it) }) hideFeedRow(view, screenWidth)
                }
            }
            if (moments.hideAds) {
                for ((view, text) in textViews) {
                    if (AD_KEYWORDS.any { text.contains(it) }) hideFeedRow(view, screenWidth)
                }
            }
            if (contacts.isNotEmpty()) {
                for ((view, text) in textViews) {
                    val name = contacts.firstOrNull { text.contains(it) } ?: continue
                    val row = findFeedRow(view, screenWidth)
                    val rowText = collectRowText(row).ifBlank { text }
                    if (notifiedRowHashes.add(rowText.hashCode())) {
                        runCatching { ChatOverlay.showToast(activity, "监控到 $name 发动态") }
                            .onFailure { XposedBridge.log("[EchoReply] moments toast failed: ${it.message}") }
                    }
                }
            }
        }

        if (moments.autoRefresh) {
            scrollFirstListToTop(decor)
        }
    }

    /** 遍历 decorView 收集所有非空文本的 TextView 及其文本。 */
    private fun collectTextViews(root: View): List<Pair<View, String>> {
        val result = ArrayList<Pair<View, String>>()
        forEachView(root) { v ->
            if (v !is TextView) return@forEachView
            val text = runCatching { v.text?.toString() }.getOrNull() ?: return@forEachView
            if (text.isNotBlank()) result.add(v to text)
        }
        return result
    }

    /** 把命中文本所在的 feed 行设为 GONE。 */
    private fun hideFeedRow(textView: View, screenWidth: Int) {
        val row = findFeedRow(textView, screenWidth)
        runCatching {
            if (row.visibility != View.GONE) row.visibility = View.GONE
        }.onFailure { XposedBridge.log("[EchoReply] moments hide row failed: ${it.message}") }
    }

    /**
     * 从命中 TextView 向上最多 [MAX_ROW_UP_LEVELS] 层，找到宽度接近屏幕宽度的容器作为 feed 行；
     * 找不到时退回最高层祖先（至少隐藏文本所在行）。
     */
    private fun findFeedRow(view: View, screenWidth: Int): View {
        var current: View? = view
        var fallback: View = view
        for (i in 0 until MAX_ROW_UP_LEVELS) {
            val parent = current?.parent as? View ?: break
            fallback = parent
            if (screenWidth > 0 && parent.width > 0 && parent.width >= screenWidth * ROW_WIDTH_RATIO) {
                return parent
            }
            current = parent
        }
        return fallback
    }

    /** 收集某个 View 子树内全部 TextView 文本，用于监控行的文本 hash 去重。 */
    private fun collectRowText(root: View): String {
        val parts = ArrayList<String>()
        forEachView(root) { v ->
            if (v !is TextView) return@forEachView
            val text = runCatching { v.text?.toString() }.getOrNull()
            if (!text.isNullOrBlank()) parts.add(text.trim())
        }
        return parts.joinToString("\n")
    }

    /** 找到 decorView 下第一个 RecyclerView / ListView，尽力滚回顶部。 */
    private fun scrollFirstListToTop(root: View) {
        var target: View? = null
        forEachView(root) { v ->
            if (target != null) return@forEachView
            val name = runCatching { v.javaClass.name }.getOrNull() ?: return@forEachView
            if (v is ListView || name.contains("RecyclerView") || name.contains("ListView")) {
                target = v
            }
        }
        val list = target ?: return
        runCatching {
            when {
                list is ListView -> list.setSelection(0)
                else -> list.javaClass
                    .getMethod("scrollToPosition", java.lang.Integer.TYPE)
                    .invoke(list, 0)
            }
        }.onFailure { XposedBridge.log("[EchoReply] moments auto refresh failed: ${it.message}") }
    }

    /** 主线程执行 [block]；不在主线程时 post 到主线程。 */
    private fun runOnMain(block: () -> Unit) {
        val safe = Runnable {
            runCatching(block)
                .onFailure { XposedBridge.log("[EchoReply] moments tools failed: ${it.message}") }
        }
        if (Looper.myLooper() == Looper.getMainLooper()) {
            safe.run()
        } else {
            main.post(safe)
        }
    }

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
