package dev.echoreply.hook.wechat

import android.app.Activity
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.ListView
import android.widget.TextView
import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.XC_MethodHook.MethodHookParam
import de.robv.android.xposed.XposedBridge
import de.robv.android.xposed.XposedHelpers
import dev.echoreply.core.config.EchoConfig
import dev.echoreply.hook.api.ConfigReader
import dev.echoreply.hook.common.ChatViewFinder
import java.lang.ref.WeakReference
import java.lang.reflect.Method
import java.util.ArrayDeque
import java.util.Collections

/**
 * 微信「朋友圈」类名级 / 生命周期级 hook（与 hook:common 的 MomentsTools 互补）。
 *
 * 覆盖能力（全部由 `cfg.hooks.moments.*` 开关控制，默认关闭；不受 reply scope 限制）：
 *  1. autoEnter：LauncherUI 回到前台后，自动点「发现」→「朋友圈」；
 *  2. autoRefresh：朋友圈页 onResume 后延迟 2s，把 RecyclerView 滚回顶部并尝试触发下拉刷新；
 *  3. hideVisitor：朋友圈页 onResume 后延迟 1.5s，把含「谁看过我 / 访客 / 看过我」的 View 置 GONE；
 *  4. disableVideoAutoplay：拦截朋友圈内联视频起播（参考实现 hook 的是 dm4.q0.k，
 *     另以 OnlineVideoView 的播放方法兜底）；
 *  5. autoComment：朋友圈 feed 加载后，对命中 keywordFilter / monitorContacts 的动态
 *     点评论入口 → 找评论输入框填字 → 点发送；每个 feed 只尝试一次（按行文本 hash 去重）。
 *
 * 入口与参考实现同款：参考实现 hook `android.app.Activity.onResume` 后按 `javaClass.name` 分发
 * （LauncherUI / ImproveSnsTimelineUI）。本实现优先直接 hook 具体类的 onResume；类没有声明
 * onResume 时回退到全局 Activity.onResume 分发，两者通过 [directlyHookedActivities] 去重。
 *
 * 约定：所有 hook 点与回调体都包 runCatching，异常只 XposedBridge.log，绝不抛给宿主；
 * 所有 UI 操作都 post 到主线程。
 */
object WeChatMomentsHook {

    // ---- 类名常量（取自参考逆向资料） ----
    private const val LAUNCHER_UI = "com.tencent.mm.ui.LauncherUI"
    private const val IMPROVE_SNS_TIMELINE_UI = "com.tencent.mm.plugin.sns.ui.improve.ImproveSnsTimelineUI"
    private const val SNS_TIMELINE_UI = "com.tencent.mm.plugin.sns.ui.SnsTimeLineUI"
    private const val SNS_ONLINE_VIDEO_ACTIVITY = "com.tencent.mm.plugin.sns.ui.SnsOnlineVideoActivity"
    private const val ONLINE_VIDEO_VIEW = "com.tencent.mm.plugin.sns.ui.OnlineVideoView"
    private const val VIDEO_BIND_CLASS = "dm4.q0"
    private const val VIDEO_BIND_METHOD = "k"

    private val MOMENTS_ACTIVITY_NAMES = setOf(IMPROVE_SNS_TIMELINE_UI, SNS_TIMELINE_UI)

    // ---- 文案 / 常量 ----
    private const val TAB_DISCOVER = "发现"
    private const val ENTRY_MOMENTS = "朋友圈"
    private const val DEFAULT_COMMENT_TEXT = "赞一个"
    private const val SEND_LABEL = "发送"
    private val VISITOR_HINTS = listOf("谁看过我", "访客", "看过我")
    private val COMMENT_LABELS = listOf("评论")
    private val MORE_LABELS = listOf("更多", "⋯", "···", "··", "...")

    // ---- 延迟 / 次数参数 ----
    private const val AUTO_ENTER_STEP_DELAY_MS = 800L
    private const val AUTO_ENTER_COOLDOWN_MS = 10_000L
    private const val AUTO_REFRESH_DELAY_MS = 2_000L
    private const val HIDE_VISITOR_DELAY_MS = 1_500L
    private const val AUTO_COMMENT_DELAY_MS = 2_500L
    private const val AUTO_COMMENT_RETRY_MS = 1_000L
    private const val AUTO_COMMENT_LOAD_RETRIES = 3
    private const val COMMENT_MENU_POLL_MS = 250L
    private const val COMMENT_MENU_MAX_ATTEMPTS = 6
    private const val AUTO_COMMENT_INPUT_DELAY_MS = 700L
    private const val AUTO_COMMENT_NEXT_DELAY_MS = 800L
    private const val FILL_POLL_INTERVAL_MS = 200L
    private const val FILL_MAX_ATTEMPTS = 20
    private const val SEND_DELAY_MS = 200L
    private const val MAX_COMMENTS_PER_PAGE = 2
    private const val LOG_THROTTLE_MS = 3_000L
    private const val MAX_CLICK_ANCESTOR_DEPTH = 4

    private val lock = Any()
    private val main = Handler(Looper.getMainLooper())

    @Volatile
    private var installed: Boolean = false

    /** 已直接 hook 了 onResume 的类名；全局 Activity.onResume 分发时对这些类跳过，避免重复触发。 */
    private val directlyHookedActivities = HashSet<String>()

    /** 当前前台 Activity（视频禁播时用来判断是否处于全屏视频页）。 */
    @Volatile
    private var currentActivity: WeakReference<Activity>? = null

    /** 最近一次 onResume 拿到的 Application Context（视频 hook 里没有 Activity 时读配置用）。 */
    @Volatile
    private var appContext: Context? = null

    /** 自动进入的冷却时间，避免从朋友圈返回 LauncherUI 后立刻又被拉进去。 */
    private var lastAutoEnterAt: Long = 0L

    /** 已尝试过自动评论的 feed 行文本 hash，保证每个 feed 只评一次。 */
    private val commentedFeedHashes: MutableSet<Int> = Collections.synchronizedSet(HashSet<Int>())

    /** 节流日志时间戳（按 tag）。 */
    private val logTimes = HashMap<String, Long>()

    /**
     * 安装朋友圈 hook（幂等）。类 / 方法不存在只记日志跳过，不抛异常。
     */
    fun install(classLoader: ClassLoader) {
        synchronized(lock) {
            if (installed) return
            installed = true
        }
        runCatching { hookActivityOnResume() }
            .onFailure { XposedBridge.log("[EchoReply] moments hook Activity.onResume failed: ${it.message}") }
        runCatching { hookClassOnResume(classLoader, LAUNCHER_UI) }
            .onFailure { XposedBridge.log("[EchoReply] moments hook $LAUNCHER_UI.onResume failed: ${it.message}") }
        for (name in MOMENTS_ACTIVITY_NAMES) {
            runCatching { hookClassOnResume(classLoader, name) }
                .onFailure { XposedBridge.log("[EchoReply] moments hook $name.onResume failed: ${it.message}") }
        }
        runCatching { installVideoAutoplayHooks(classLoader) }
            .onFailure { XposedBridge.log("[EchoReply] moments video hook install failed: ${it.message}") }
        XposedBridge.log("[EchoReply] wechat moments hook installed")
    }

    // ---------------------------------------------------------------- 生命周期入口

    /** 全局 Activity.onResume：追踪前台 Activity，并按类名兜底分发（原版同款入口）。 */
    private fun hookActivityOnResume() {
        XposedBridge.hookAllMethods(
            Activity::class.java,
            "onResume",
            object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    runCatching {
                        val act = param.thisObject as? Activity ?: return@runCatching
                        onAnyActivityResumed(act, fromDirect = false)
                    }.onFailure {
                        XposedBridge.log("[EchoReply] moments Activity.onResume callback failed: ${it.message}")
                    }
                }
            },
        )
    }

    /** 直接 hook 具体类的 onResume；类不存在或没有声明 onResume 时只记日志，由全局分发兜底。 */
    private fun hookClassOnResume(classLoader: ClassLoader, className: String) {
        val clazz = findClass(className, classLoader)
        if (clazz == null) {
            XposedBridge.log("[EchoReply] moments hook skip: class not found: $className")
            return
        }
        val declared = runCatching {
            clazz.declaredMethods.filter { it.name == "onResume" && it.parameterTypes.isEmpty() }
        }.getOrDefault(emptyList())
        if (declared.isEmpty()) {
            XposedBridge.log(
                "[EchoReply] moments hook: $className has no declared onResume, fallback to Activity.onResume dispatch",
            )
            return
        }
        XposedBridge.hookAllMethods(
            clazz,
            "onResume",
            object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    runCatching {
                        val act = param.thisObject as? Activity ?: return@runCatching
                        onAnyActivityResumed(act, fromDirect = true)
                    }.onFailure {
                        XposedBridge.log("[EchoReply] moments $className.onResume callback failed: ${it.message}")
                    }
                }
            },
        )
        synchronized(lock) { directlyHookedActivities.add(className) }
        XposedBridge.log("[EchoReply] moments hook: hooked $className.onResume")
    }

    private fun onAnyActivityResumed(act: Activity, fromDirect: Boolean) {
        val className = runCatching { act.javaClass.name }.getOrNull() ?: return
        synchronized(lock) {
            currentActivity = WeakReference(act)
            runCatching { appContext = act.applicationContext }
        }
        val directHooked = synchronized(lock) { className in directlyHookedActivities }
        if (!fromDirect && directHooked) return
        when {
            className == LAUNCHER_UI -> handleLauncherResume(act)
            isMomentsActivity(className) -> handleMomentsResume(act)
        }
    }

    private fun isMomentsActivity(className: String): Boolean =
        className in MOMENTS_ACTIVITY_NAMES ||
            className.contains("SnsTimeLine") ||
            className.contains("SnsTimeline") ||
            className.contains("ImproveSnsTimeline")

    // ---------------------------------------------------------------- 1. 自动进入朋友圈

    private fun handleLauncherResume(act: Activity) {
        val cfg = readConfig(act) ?: return
        if (!cfg.hooks.moments.autoEnter) return
        val now = System.currentTimeMillis()
        val allowed = synchronized(lock) {
            if (now - lastAutoEnterAt < AUTO_ENTER_COOLDOWN_MS) {
                false
            } else {
                lastAutoEnterAt = now
                true
            }
        }
        if (!allowed) return
        main.postDelayed({
            runCatching { enterMoments(act) }
                .onFailure { XposedBridge.log("[EchoReply] moments auto enter failed: ${it.message}") }
        }, AUTO_ENTER_STEP_DELAY_MS)
    }

    private fun enterMoments(act: Activity) {
        if (isActivityDead(act)) return
        val decor = decorOf(act) ?: return
        val discover = findViewByLabel(decor, listOf(TAB_DISCOVER))
        if (discover == null) {
            logThrottled("autoEnter", "未找到「发现」tab，放弃")
            return
        }
        if (!clickView(discover)) {
            logThrottled("autoEnter", "「发现」tab 点击失败，放弃")
            return
        }
        main.postDelayed({
            runCatching {
                if (isActivityDead(act)) return@runCatching
                val root = decorOf(act) ?: return@runCatching
                val entry = findViewByLabel(root, listOf(ENTRY_MOMENTS))
                if (entry == null) {
                    logThrottled("autoEnter", "未找到「朋友圈」入口，放弃")
                    return@runCatching
                }
                if (clickView(entry)) {
                    logThrottled("autoEnter", "已点「发现」→「朋友圈」")
                } else {
                    logThrottled("autoEnter", "「朋友圈」入口点击失败")
                }
            }.onFailure { XposedBridge.log("[EchoReply] moments auto enter step2 failed: ${it.message}") }
        }, AUTO_ENTER_STEP_DELAY_MS)
    }

    // ---------------------------------------------------------------- 2/3/5. 朋友圈页 onResume

    private fun handleMomentsResume(act: Activity) {
        val cfg = readConfig(act) ?: return
        val moments = cfg.hooks.moments
        if (moments.autoRefresh) {
            main.postDelayed({
                runCatching { autoRefresh(act) }
                    .onFailure { XposedBridge.log("[EchoReply] moments auto refresh failed: ${it.message}") }
            }, AUTO_REFRESH_DELAY_MS)
        }
        if (moments.hideVisitor) {
            main.postDelayed({
                runCatching { hideVisitor(act) }
                    .onFailure { XposedBridge.log("[EchoReply] moments hide visitor failed: ${it.message}") }
            }, HIDE_VISITOR_DELAY_MS)
        }
        if (moments.autoComment) {
            main.postDelayed({
                runCatching { autoComment(act, cfg, 0) }
                    .onFailure { XposedBridge.log("[EchoReply] moments auto comment failed: ${it.message}") }
            }, AUTO_COMMENT_DELAY_MS)
        }
    }

    // ---------------------------------------------------------------- 2. 自动刷新

    private fun autoRefresh(act: Activity) {
        if (isActivityDead(act)) return
        val decor = decorOf(act) ?: return
        var recycler: View? = null
        var listView: ListView? = null
        var refreshContainer: View? = null
        forEachView(decor) { v ->
            val name = runCatching { v.javaClass.name }.getOrNull() ?: return@forEachView
            if (recycler == null && name.contains("RecyclerView")) recycler = v
            if (listView == null && v is ListView) listView = v
            if (refreshContainer == null &&
                (name.contains("SwipeRefreshLayout") || name.contains("PullDown"))
            ) {
                refreshContainer = v
            }
        }
        var scrolled = false
        val rv = recycler
        if (rv != null) {
            scrolled = invokeIntMethod(rv, "scrollToPosition", 0) ||
                invokeIntMethod(rv, "smoothScrollToPosition", 0)
        }
        if (!scrolled) {
            val lv = listView
            if (lv != null) {
                scrolled = runCatching { lv.setSelection(0); true }.getOrDefault(false)
            }
        }
        val container = refreshContainer
        if (container != null) {
            val refreshed = invokeBooleanMethod(container, "setRefreshing", true)
            if (refreshed) {
                logThrottled("autoRefresh", "已滚顶并触发刷新（${container.javaClass.name}）")
            } else {
                logThrottled("autoRefresh", "找到刷新容器 ${container.javaClass.name} 但无法调用 setRefreshing，仅滚顶")
            }
        } else if (scrolled) {
            logThrottled("autoRefresh", "已滚回顶部（未找到刷新容器）")
        } else {
            logThrottled("autoRefresh", "未找到可滚动的列表 / 刷新容器")
        }
    }

    // ---------------------------------------------------------------- 3. 隐藏访客

    private fun hideVisitor(act: Activity) {
        if (isActivityDead(act)) return
        val decor = decorOf(act) ?: return
        val screenWidth = runCatching { act.resources.displayMetrics.widthPixels }.getOrDefault(0)
        var hidden = 0
        forEachView(decor) { v ->
            if (v.visibility == View.GONE) return@forEachView
            val texts = viewTexts(v)
            if (texts.isEmpty()) return@forEachView
            val matched = texts.any { text -> VISITOR_HINTS.any { text.contains(it) } }
            if (!matched) return@forEachView
            runCatching {
                v.visibility = View.GONE
                hideClickableRowParent(v, screenWidth)
                hidden++
            }
        }
        if (hidden > 0) logThrottled("hideVisitor", "已隐藏 $hidden 个访客相关 View")
    }

    /** 命中访客文案后，把宽度接近屏幕的 clickable 行容器一起隐藏（避免留下空白引导条）。 */
    private fun hideClickableRowParent(view: View, screenWidth: Int) {
        var current: View? = view
        for (i in 0 until 2) {
            val parent = current?.parent as? View ?: break
            val isRow = parent is ViewGroup && parent.isClickable && screenWidth > 0 &&
                parent.width >= screenWidth * 0.8f
            if (isRow) {
                parent.visibility = View.GONE
                return
            }
            current = parent
        }
    }

    // ---------------------------------------------------------------- 4. 禁止视频自动播放

    private fun installVideoAutoplayHooks(classLoader: ClassLoader) {
        var hooked = 0
        // 主路径（参考实现）：dm4.q0.k(...) 是朋友圈视频绑定 / 起播入口。
        val bindClass = findClass(VIDEO_BIND_CLASS, classLoader)
        if (bindClass == null) {
            XposedBridge.log("[EchoReply] moments video hook: class $VIDEO_BIND_CLASS not found")
        } else {
            val methods = runCatching {
                bindClass.declaredMethods.filter { it.name == VIDEO_BIND_METHOD }
            }.getOrDefault(emptyList())
            if (methods.isEmpty()) {
                XposedBridge.log("[EchoReply] moments video hook: $VIDEO_BIND_CLASS.$VIDEO_BIND_METHOD not found")
            }
            for (method in methods) {
                runCatching {
                    XposedBridge.hookMethod(
                        method,
                        object : XC_MethodHook() {
                            override fun beforeHookedMethod(param: MethodHookParam) {
                                runCatching { blockAutoplay(param, gateOnVideoActivity = true) }
                                    .onFailure {
                                        XposedBridge.log("[EchoReply] moments video hook callback failed: ${it.message}")
                                    }
                            }
                        },
                    )
                    hooked++
                }.onFailure {
                    XposedBridge.log("[EchoReply] moments video hook $method failed: ${it.message}")
                }
            }
        }
        // 兜底路径：OnlineVideoView 的播放方法（签名不确定，按候选方法名用 hookAllMethods 匹配）。
        val videoViewClass = findClass(ONLINE_VIDEO_VIEW, classLoader)
        if (videoViewClass == null) {
            XposedBridge.log("[EchoReply] moments video hook: class $ONLINE_VIDEO_VIEW not found")
        } else {
            val candidateNames = setOf("play", "start", "startPlay", "autoPlay", "startPlayVideo", "doPlay")
            val names = runCatching {
                videoViewClass.declaredMethods.filter { it.name in candidateNames }.map { it.name }.distinct()
            }.getOrDefault(emptyList())
            if (names.isEmpty()) {
                XposedBridge.log("[EchoReply] moments video hook: no play method found on $ONLINE_VIDEO_VIEW")
            }
            for (name in names) {
                runCatching {
                    XposedBridge.hookAllMethods(
                        videoViewClass,
                        name,
                        object : XC_MethodHook() {
                            override fun beforeHookedMethod(param: MethodHookParam) {
                                runCatching { blockAutoplay(param, gateOnVideoActivity = false) }
                                    .onFailure {
                                        XposedBridge.log("[EchoReply] moments video hook callback failed: ${it.message}")
                                    }
                            }
                        },
                    )
                    hooked++
                }.onFailure {
                    XposedBridge.log("[EchoReply] moments video hook $ONLINE_VIDEO_VIEW.$name failed: ${it.message}")
                }
            }
        }
        if (hooked == 0) {
            XposedBridge.log("[EchoReply] moments video hook skipped: no play entry hooked")
        } else {
            XposedBridge.log("[EchoReply] moments video hook installed on $hooked entries")
        }
    }

    /**
     * 禁止自动播放：
     *  - [gateOnVideoActivity] = true（dm4.q0.k）：用户主动点开全屏视频页（SnsOnlineVideoActivity）时放行，
     *    其余页面（朋友圈时间线内联起播）拦截；前台 Activity 未知时按参考实现放行并记日志；
     *  - [gateOnVideoActivity] = false（OnlineVideoView 播放方法）：直接拦截。
     */
    private fun blockAutoplay(param: MethodHookParam, gateOnVideoActivity: Boolean) {
        val act = currentActivity?.get()
        val cfg = readConfigByContext(act?.applicationContext ?: appContext) ?: return
        if (!cfg.hooks.moments.disableVideoAutoplay) return
        if (gateOnVideoActivity) {
            val name = runCatching { act?.javaClass?.name }.getOrNull()
            if (name == SNS_ONLINE_VIDEO_ACTIVITY) return
            if (name.isNullOrEmpty()) {
                logThrottled("autoplay", "放行：前台 Activity 未知")
                return
            }
            param.result = null
            logThrottled("autoplay", "拦截朋友圈内联视频起播（activity=$name）")
        } else {
            param.result = null
            logThrottled("autoplay", "拦截 OnlineVideoView 播放")
        }
    }

    // ---------------------------------------------------------------- 5. 自动评论

    private fun autoComment(act: Activity, cfg: EchoConfig, attempt: Int) {
        if (isActivityDead(act)) return
        val moments = cfg.hooks.moments
        val keywords = moments.keywordFilter.filter { it.isNotBlank() }
        val contacts = moments.monitorContacts.filter { it.isNotBlank() }
        if (keywords.isEmpty() && contacts.isEmpty()) {
            logThrottled("autoComment", "keywordFilter 与 monitorContacts 均为空，跳过")
            return
        }
        val decor = decorOf(act) ?: return
        val rows = findFeedRows(decor)
        if (rows.isEmpty()) {
            if (attempt < AUTO_COMMENT_LOAD_RETRIES) {
                main.postDelayed({
                    runCatching { autoComment(act, cfg, attempt + 1) }
                        .onFailure { XposedBridge.log("[EchoReply] moments auto comment retry failed: ${it.message}") }
                }, AUTO_COMMENT_RETRY_MS)
            } else {
                logThrottled("autoComment", "未找到 feed 列表，放弃")
            }
            return
        }
        val targets = ArrayList<View>()
        for (row in rows) {
            if (targets.size >= MAX_COMMENTS_PER_PAGE) break
            val text = rowText(row)
            if (text.isEmpty()) continue
            val hit = keywords.firstOrNull { text.contains(it) }
                ?: contacts.firstOrNull { text.contains(it) }
                ?: continue
            val hash = text.hashCode()
            if (!commentedFeedHashes.add(hash)) continue
            targets.add(row)
            XposedBridge.log("[EchoReply] moments autoComment matched feed (${hit.take(20)})")
        }
        if (targets.isEmpty()) return
        commentSequentially(act, targets, commentTextOf(cfg), 0)
    }

    /** 评论文本：优先 hooks.greetText，空时用常量「赞一个」。 */
    private fun commentTextOf(cfg: EchoConfig): String =
        cfg.hooks.greetText.trim().ifEmpty { DEFAULT_COMMENT_TEXT }

    private fun commentSequentially(act: Activity, targets: List<View>, commentText: String, index: Int) {
        if (index >= targets.size || isActivityDead(act)) return
        val row = targets[index]
        startCommentOnRow(act, row, commentText) { ok ->
            XposedBridge.log("[EchoReply] moments autoComment row#$index -> ${if (ok) "sent" else "not sent"}")
            if (index + 1 < targets.size) {
                main.postDelayed({
                    runCatching { commentSequentially(act, targets, commentText, index + 1) }
                        .onFailure { XposedBridge.log("[EchoReply] moments auto comment next failed: ${it.message}") }
                }, AUTO_COMMENT_NEXT_DELAY_MS)
            }
        }
    }

    /**
     * 视图级评论入口（降级实现）：参考实现依赖其自建的弹窗 / 菜单扫描来定位「评论」，
     * 这里只做视图级还原：
     *  1) 先在 feed 行内找「评论」按钮（文本 / contentDescription 精确匹配）并点击；
     *  2) 找不到则点「更多 / ⋯」，再轮询 decorView 找「评论」菜单项点击（与参考实现一致）；
     *  3) 点击后等待评论输入框出现（[fillCommentAndSend]）。
     */
    private fun startCommentOnRow(act: Activity, row: View, commentText: String, onDone: (Boolean) -> Unit) {
        val direct = findClickableByLabels(row, COMMENT_LABELS, maxTextLength = 4)
        if (direct != null) {
            val clicked = runCatching { direct.performClick() }.getOrDefault(false)
            XposedBridge.log("[EchoReply] moments autoComment click comment button: $clicked")
            if (clicked) {
                main.postDelayed({
                    runCatching { fillCommentAndSend(act, commentText, 0, onDone) }
                        .onFailure { onDone(false) }
                }, AUTO_COMMENT_INPUT_DELAY_MS)
                return
            }
        }
        val more = findClickableByLabels(row, MORE_LABELS, maxTextLength = 4)
        if (more == null) {
            logThrottled("autoComment", "未找到评论按钮 / 更多按钮，跳过该条")
            onDone(false)
            return
        }
        val moreClicked = runCatching { more.performClick() }.getOrDefault(false)
        if (!moreClicked) {
            onDone(false)
            return
        }
        main.postDelayed({
            runCatching { clickCommentMenuItem(act, commentText, 0, onDone) }
                .onFailure { onDone(false) }
        }, COMMENT_MENU_POLL_MS)
    }

    private fun clickCommentMenuItem(act: Activity, commentText: String, attempt: Int, onDone: (Boolean) -> Unit) {
        if (isActivityDead(act)) {
            onDone(false)
            return
        }
        val root = decorOf(act)
        val menu = if (root != null) findClickableByLabels(root, COMMENT_LABELS, maxTextLength = 4) else null
        if (menu == null) {
            if (attempt < COMMENT_MENU_MAX_ATTEMPTS) {
                main.postDelayed({
                    runCatching { clickCommentMenuItem(act, commentText, attempt + 1, onDone) }
                        .onFailure { onDone(false) }
                }, COMMENT_MENU_POLL_MS)
            } else {
                logThrottled("autoComment", "等不到「评论」菜单项，放弃该条")
                onDone(false)
            }
            return
        }
        val clicked = runCatching { menu.performClick() }.getOrDefault(false)
        if (!clicked) {
            onDone(false)
            return
        }
        main.postDelayed({
            runCatching { fillCommentAndSend(act, commentText, 0, onDone) }
                .onFailure { onDone(false) }
        }, AUTO_COMMENT_INPUT_DELAY_MS)
    }

    /** 等评论输入框出现 → 填字 → 点「发送」。找不到输入框时轮询 [FILL_MAX_ATTEMPTS] 次。 */
    private fun fillCommentAndSend(act: Activity, commentText: String, attempt: Int, onDone: (Boolean) -> Unit) {
        if (isActivityDead(act)) {
            onDone(false)
            return
        }
        val decor = decorOf(act)
        val input = if (decor != null) findCommentInput(decor) else null
        if (input == null) {
            if (attempt < FILL_MAX_ATTEMPTS) {
                main.postDelayed({
                    runCatching { fillCommentAndSend(act, commentText, attempt + 1, onDone) }
                        .onFailure { onDone(false) }
                }, FILL_POLL_INTERVAL_MS)
            } else {
                logThrottled("autoComment", "等待评论输入框超时，放弃")
                onDone(false)
            }
            return
        }
        val filled = runCatching {
            input.requestFocus()
            input.setText(commentText)
            input.setSelection(commentText.length)
            true
        }.getOrDefault(false)
        if (!filled) {
            logThrottled("autoComment", "评论输入框填字失败")
            onDone(false)
            return
        }
        XposedBridge.log("[EchoReply] moments autoComment filled text (${commentText.take(20)})")
        main.postDelayed({
            runCatching {
                val send = ChatViewFinder.findSendButton(act, input, listOf(SEND_LABEL))
                    ?: (decorOf(act) ?: decor)?.let {
                        findClickableByLabels(it, listOf(SEND_LABEL), maxTextLength = 4)
                    }
                if (send == null) {
                    logThrottled("autoComment", "未找到「发送」按钮")
                    onDone(false)
                } else {
                    send.performClick()
                    XposedBridge.log("[EchoReply] moments autoComment clicked send")
                    onDone(true)
                }
            }.onFailure { onDone(false) }
        }, SEND_DELAY_MS)
    }

    // ---------------------------------------------------------------- 视图工具（主线程调用）

    private fun findFeedRows(root: View): List<View> {
        var improveContainer: ViewGroup? = null
        var listContainer: ViewGroup? = null
        forEachView(root) { v ->
            if (v !is ViewGroup) return@forEachView
            val name = runCatching { v.javaClass.name }.getOrNull() ?: return@forEachView
            if (name.contains("PullDown")) return@forEachView
            if (!name.contains("RecyclerView") && !name.contains("ListView")) return@forEachView
            if (v.visibility != View.VISIBLE) return@forEachView
            val improve = improveContainer
            val best = listContainer
            if (name.contains("ImproveRecyclerView")) {
                if (improve == null || v.childCount > improve.childCount) improveContainer = v
            } else if (best == null || v.childCount > best.childCount) {
                listContainer = v
            }
        }
        val container = improveContainer ?: listContainer ?: return emptyList()
        val rows = ArrayList<View>()
        for (i in 0 until container.childCount) {
            val child = container.getChildAt(i) ?: continue
            if (child.visibility == View.VISIBLE) rows.add(child)
        }
        return rows
    }

    private fun rowText(row: View): String {
        val parts = ArrayList<String>()
        forEachView(row) { v ->
            if (v is TextView && v !is EditText) {
                val text = runCatching { v.text?.toString() }.getOrNull()
                if (!text.isNullOrBlank()) parts.add(text.trim())
            }
        }
        return parts.joinToString("\n")
    }

    private fun findCommentInput(root: View): EditText? {
        var best: EditText? = null
        var bestBottom = Int.MIN_VALUE
        forEachView(root) { v ->
            if (v !is EditText) return@forEachView
            if (v.visibility != View.VISIBLE || !v.isShown || !v.isEnabled) return@forEachView
            val loc = IntArray(2)
            runCatching { v.getLocationOnScreen(loc) }
            val bottom = loc[1] + v.height
            if (bottom > bestBottom) {
                bestBottom = bottom
                best = v
            }
        }
        return best
    }

    /** 精确匹配文本 / contentDescription 的可见 View（用于「发现」「朋友圈」入口）。 */
    private fun findViewByLabel(root: View, labels: List<String>): View? {
        var found: View? = null
        forEachView(root) { v ->
            if (found != null) return@forEachView
            if (v.visibility != View.VISIBLE || !v.isShown) return@forEachView
            val text = (v as? TextView)?.text?.toString()?.trim().orEmpty()
            val desc = runCatching { v.contentDescription?.toString()?.trim() }.getOrNull().orEmpty()
            val hit = (text.isNotEmpty() && labels.any { text == it }) ||
                (desc.isNotEmpty() && labels.any { desc == it })
            if (hit) found = v
        }
        return found
    }

    /**
     * 在子树里找标签命中且自身或祖先可点击的 View：
     *  - TextView 文本按 [maxTextLength] 限制后精确匹配（避免命中长评论正文）；
     *  - contentDescription 允许包含匹配（兼容「评论按钮」这类描述）。
     */
    private fun findClickableByLabels(root: View, labels: List<String>, maxTextLength: Int): View? {
        var found: View? = null
        forEachView(root) { v ->
            if (found != null) return@forEachView
            if (v.visibility != View.VISIBLE || !v.isShown) return@forEachView
            val text = (v as? TextView)?.text?.toString()?.trim().orEmpty()
            val desc = runCatching { v.contentDescription?.toString()?.trim() }.getOrNull().orEmpty()
            val hit = when {
                text.isNotEmpty() && text.length <= maxTextLength &&
                    labels.any { text.equals(it, ignoreCase = true) } -> true
                desc.isNotEmpty() && desc.length <= maxTextLength * 2 &&
                    labels.any { desc.contains(it, ignoreCase = true) } -> true
                else -> false
            }
            if (!hit) return@forEachView
            val clickable = clickableSelfOrAncestor(v)
            if (clickable != null) found = clickable
        }
        return found
    }

    private fun clickableSelfOrAncestor(view: View): View? {
        var current: View? = view
        var depth = 0
        while (current != null && depth <= MAX_CLICK_ANCESTOR_DEPTH) {
            val node = current
            if (node.isClickable) return node
            current = node.parent as? View
            depth++
        }
        return null
    }

    private fun clickView(view: View): Boolean {
        val target = clickableSelfOrAncestor(view) ?: view
        return runCatching { target.performClick() }.getOrDefault(false)
    }

    private fun viewTexts(view: View): List<String> {
        val out = ArrayList<String>()
        val text = runCatching { (view as? TextView)?.text?.toString() }.getOrNull()
        if (!text.isNullOrBlank()) out.add(text)
        val desc = runCatching { view.contentDescription?.toString() }.getOrNull()
        if (!desc.isNullOrBlank()) out.add(desc)
        return out
    }

    private fun invokeIntMethod(target: View, methodName: String, value: Int): Boolean = runCatching {
        val paramType = Int::class.javaPrimitiveType ?: return@runCatching false
        val method = findMethod(target.javaClass, methodName, paramType) ?: return@runCatching false
        method.isAccessible = true
        method.invoke(target, value)
        true
    }.getOrDefault(false)

    private fun invokeBooleanMethod(target: View, methodName: String, value: Boolean): Boolean = runCatching {
        val paramType = Boolean::class.javaPrimitiveType ?: return@runCatching false
        val method = findMethod(target.javaClass, methodName, paramType) ?: return@runCatching false
        method.isAccessible = true
        method.invoke(target, value)
        true
    }.getOrDefault(false)

    private fun findMethod(clazz: Class<*>, name: String, paramType: Class<*>): Method? {
        var current: Class<*>? = clazz
        while (current != null) {
            val cls = current
            val method = runCatching { cls.getDeclaredMethod(name, paramType) }.getOrNull()
            if (method != null) return method
            if (cls == Any::class.java) break
            current = cls.superclass
        }
        return null
    }

    // ---------------------------------------------------------------- 基础设施

    private fun readConfig(act: Activity): EchoConfig? = runCatching {
        ConfigReader.read(act.applicationContext)
    }.getOrNull()

    private fun readConfigByContext(context: Context?): EchoConfig? = runCatching {
        val ctx = context ?: return@runCatching null
        ConfigReader.read(ctx)
    }.getOrNull()

    private fun isActivityDead(act: Activity): Boolean = runCatching {
        act.isFinishing || act.isDestroyed
    }.getOrDefault(true)

    private fun decorOf(act: Activity): View? = runCatching { act.window?.decorView }.getOrNull()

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

    private fun findClass(name: String, classLoader: ClassLoader): Class<*>? =
        runCatching { XposedHelpers.findClass(name, classLoader) }.getOrNull()
            ?: runCatching { Class.forName(name, false, classLoader) }.getOrNull()

    private fun logThrottled(tag: String, message: String) {
        val now = System.currentTimeMillis()
        val shouldLog = synchronized(lock) {
            val prev = logTimes[tag] ?: 0L
            if (now - prev >= LOG_THROTTLE_MS) {
                logTimes[tag] = now
                true
            } else {
                false
            }
        }
        if (shouldLog) XposedBridge.log("[EchoReply] moments $tag: $message")
    }
}
