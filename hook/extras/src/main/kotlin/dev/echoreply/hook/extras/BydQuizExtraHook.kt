package dev.echoreply.hook.extras

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.view.View
import android.webkit.WebView
import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.XC_MethodHook.MethodHookParam
import de.robv.android.xposed.XposedBridge
import de.robv.android.xposed.XposedHelpers
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong

/**
 * BYD 安全打卡扩展（宿主：企业微信 com.tencent.wework）。
 *
 * 行为规格（从参考资料提炼，代码全部重写）：
 * - 打卡页是 weixin.byd.com 的企业微信 WebView 页面（URL 含 weixin.byd.com / /clock / clocking）；
 * - 每题是一个单选组（input[type=radio]，按 name 分组），同组还有一个同名隐藏域
 *   input[type=hidden] 存放正确答案字母；题干在 .qtext1 里，整页可能把同一题渲染两遍；
 * - 手抄题：#handQuestion 是原文，#answerHandQuestion 是抄写框；
 * - 按钮按文字找：「提交」「重答 / 重新答题」「继续打卡」；
 * - 页面会随机弹整屏提示层，需要点掉「关闭 / × / 我知道了」之类的小控件。
 *
 * 本实现不另开 WebView，直接在企业微信自己的 WebView 上注入自研 JS（[BydQuizScript]）：
 * hook WebView.loadUrl(String) 与 WebViewClient.onPageFinished，命中打卡页 URL 后调用
 * evaluateJavascript 注入；同样兼容 XWeb（com.tencent.xweb）与 X5（com.tencent.smtt.sdk）
 * 两套内核（类不存在时自动跳过）。
 *
 * 配置读宿主 SharedPreferences `autoquiz_settings`（读不到用默认值）：
 * auto_daily / auto_start（默认 true）、max_rounds（1..200，默认 1）、
 * rate_target（50..100，默认 100，小于 100 时按比例故意答错控分）、
 * clock_hour / clock_minute（只记日志，定时由使用者在宿主侧触发打卡页）。
 *
 * 注意：EchoEntry 会优先分发 ExtraHooks 并在安装后直接 return，所以这里在 install 中
 * 通过反射联动安装既有的企业微信聊天适配器（dev.echoreply.hook.hosts.WeWorkAdapter），
 * 避免 BYD 打卡 hook 顶掉原有企业微信能力；联动失败只记日志，不影响打卡。
 */
class BydQuizExtraHook : ExtraHook {
    override val packageName: String = "com.tencent.wework"
    override val displayName: String = "BYD 安全打卡"

    private val installed = AtomicBoolean(false)
    private val main = Handler(Looper.getMainLooper())
    private val lastInjectAt = AtomicLong(0L)

    @Volatile
    private var lastInjectKey: String = ""

    override fun install(classLoader: ClassLoader) {
        if (!installed.compareAndSet(false, true)) return
        installWeWorkChatAdapter(classLoader)
        hookWebView(classLoader)
        hookXWeb(classLoader)
        hookX5(classLoader)
    }

    /** 联动安装企业微信聊天适配器（EchoEntry 命中 ExtraHooks 后不会再走适配器分发）。 */
    private fun installWeWorkChatAdapter(classLoader: ClassLoader) {
        runCatching {
            val cls = Class.forName("dev.echoreply.hook.hosts.WeWorkAdapter", true, javaClass.classLoader)
            val adapter = cls.getDeclaredConstructor().newInstance()
            cls.getMethod("install", ClassLoader::class.java).invoke(adapter, classLoader)
            XposedBridge.log("[EchoReply] BYD 安全打卡：已联动安装企业微信聊天适配器")
        }.onFailure {
            XposedBridge.log("[EchoReply] BYD 安全打卡：企业微信聊天适配器联动失败（不影响打卡）: ${it.message}")
        }
    }

    /** 系统 WebView：loadUrl 入口 + onPageFinished 页面加载完成。 */
    private fun hookWebView(classLoader: ClassLoader) {
        runCatching {
            val webViewClass = XposedHelpers.findClass("android.webkit.WebView", classLoader)
            XposedBridge.hookAllMethods(webViewClass, "loadUrl", object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    runCatching {
                        val url = param.args?.firstOrNull() as? String ?: return@runCatching
                        if (isQuizUrl(url)) {
                            scheduleInject(param.thisObject, url, "WebView.loadUrl", LOAD_URL_DELAY_MS)
                        }
                    }.onFailure {
                        XposedBridge.log("[EchoReply] BYD 安全打卡：WebView.loadUrl 回调异常，跳过: ${it.message}")
                    }
                }
            })
            XposedBridge.log("[EchoReply] BYD 安全打卡：android.webkit.WebView.loadUrl 已挂载")
        }.onFailure {
            XposedBridge.log("[EchoReply] BYD 安全打卡：android.webkit.WebView.loadUrl 挂载失败，跳过: ${it.message}")
        }
        runCatching {
            val clientClass = XposedHelpers.findClass("android.webkit.WebViewClient", classLoader)
            XposedBridge.hookAllMethods(clientClass, "onPageFinished", object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    runCatching {
                        val url = param.args?.getOrNull(1) as? String ?: return@runCatching
                        if (isQuizUrl(url)) {
                            scheduleInject(param.args?.getOrNull(0), url, "WebViewClient.onPageFinished", PAGE_DONE_DELAY_MS)
                        }
                    }.onFailure {
                        XposedBridge.log("[EchoReply] BYD 安全打卡：onPageFinished 回调异常，跳过: ${it.message}")
                    }
                }
            })
            XposedBridge.log("[EchoReply] BYD 安全打卡：android.webkit.WebViewClient.onPageFinished 已挂载")
        }.onFailure {
            XposedBridge.log("[EchoReply] BYD 安全打卡：android.webkit.WebViewClient.onPageFinished 挂载失败，跳过: ${it.message}")
        }
    }

    /** 微信系 XWeb 内核（com.tencent.xweb），企业微信里实际加载打卡页的往往是它。 */
    private fun hookXWeb(classLoader: ClassLoader) {
        val webViewClass = findClassOrNull(classLoader, "com.tencent.xweb.WebView")
        if (webViewClass == null) {
            XposedBridge.log("[EchoReply] BYD 安全打卡：未找到 com.tencent.xweb.WebView，跳过 XWeb")
            return
        }
        runCatching {
            XposedBridge.hookAllMethods(webViewClass, "loadUrl", object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    runCatching {
                        val url = param.args?.firstOrNull() as? String ?: return@runCatching
                        if (isQuizUrl(url)) {
                            scheduleInject(param.thisObject, url, "XWeb.loadUrl", LOAD_URL_DELAY_MS)
                        }
                    }.onFailure {
                        XposedBridge.log("[EchoReply] BYD 安全打卡：XWeb.loadUrl 回调异常，跳过: ${it.message}")
                    }
                }
            })
            XposedBridge.log("[EchoReply] BYD 安全打卡：XWeb.loadUrl 已挂载")
        }.onFailure {
            XposedBridge.log("[EchoReply] BYD 安全打卡：XWeb.loadUrl 挂载失败，跳过: ${it.message}")
        }
        runCatching {
            val clientClass = findClassOrNull(classLoader, "com.tencent.xweb.WebViewClient") ?: return@runCatching
            XposedBridge.hookAllMethods(clientClass, "onPageFinished", object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    runCatching {
                        val url = param.args?.getOrNull(1) as? String ?: return@runCatching
                        if (isQuizUrl(url)) {
                            scheduleInject(param.args?.getOrNull(0), url, "XWeb.WebViewClient.onPageFinished", PAGE_DONE_DELAY_MS)
                        }
                    }.onFailure {
                        XposedBridge.log("[EchoReply] BYD 安全打卡：XWeb.onPageFinished 回调异常，跳过: ${it.message}")
                    }
                }
            })
            XposedBridge.log("[EchoReply] BYD 安全打卡：XWeb.WebViewClient.onPageFinished 已挂载")
        }.onFailure {
            XposedBridge.log("[EchoReply] BYD 安全打卡：XWeb.onPageFinished 挂载失败，跳过: ${it.message}")
        }
    }

    /** 腾讯 X5 内核（com.tencent.smtt.sdk），部分版本的企业微信仍走它。 */
    private fun hookX5(classLoader: ClassLoader) {
        val webViewClass = findClassOrNull(classLoader, "com.tencent.smtt.sdk.WebView")
        if (webViewClass == null) {
            XposedBridge.log("[EchoReply] BYD 安全打卡：未找到 com.tencent.smtt.sdk.WebView，跳过 X5")
            return
        }
        runCatching {
            XposedBridge.hookAllMethods(webViewClass, "loadUrl", object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    runCatching {
                        val url = param.args?.firstOrNull() as? String ?: return@runCatching
                        if (isQuizUrl(url)) {
                            scheduleInject(param.thisObject, url, "X5.loadUrl", LOAD_URL_DELAY_MS)
                        }
                    }.onFailure {
                        XposedBridge.log("[EchoReply] BYD 安全打卡：X5.loadUrl 回调异常，跳过: ${it.message}")
                    }
                }
            })
            XposedBridge.log("[EchoReply] BYD 安全打卡：X5.loadUrl 已挂载")
        }.onFailure {
            XposedBridge.log("[EchoReply] BYD 安全打卡：X5.loadUrl 挂载失败，跳过: ${it.message}")
        }
        runCatching {
            val clientClass = findClassOrNull(classLoader, "com.tencent.smtt.sdk.WebViewClient") ?: return@runCatching
            XposedBridge.hookAllMethods(clientClass, "onPageFinished", object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    runCatching {
                        val url = param.args?.getOrNull(1) as? String ?: return@runCatching
                        if (isQuizUrl(url)) {
                            scheduleInject(param.args?.getOrNull(0), url, "X5.WebViewClient.onPageFinished", PAGE_DONE_DELAY_MS)
                        }
                    }.onFailure {
                        XposedBridge.log("[EchoReply] BYD 安全打卡：X5.onPageFinished 回调异常，跳过: ${it.message}")
                    }
                }
            })
            XposedBridge.log("[EchoReply] BYD 安全打卡：X5.WebViewClient.onPageFinished 已挂载")
        }.onFailure {
            XposedBridge.log("[EchoReply] BYD 安全打卡：X5.onPageFinished 挂载失败，跳过: ${it.message}")
        }
    }

    /** 打卡页 URL 判定：weixin.byd.com / /clock / clocking；排除 about: 与 data: 伪地址。 */
    private fun isQuizUrl(url: String): Boolean {
        if (url.isEmpty()) return false
        val lower = url.lowercase()
        if (lower.startsWith("about:") || lower.startsWith("data:")) return false
        return lower.contains("weixin.byd.com") || lower.contains("/clock") || lower.contains("clocking")
    }

    /** 命中打卡页后延迟注入（同 URL 4 秒内去重，避免 loadUrl + onPageFinished 双注入）。 */
    private fun scheduleInject(webView: Any?, url: String, reason: String, delayMs: Long) {
        if (webView == null) return
        val now = System.currentTimeMillis()
        val key = url.substringBefore('?')
        synchronized(this) {
            if (key == lastInjectKey && now - lastInjectAt.get() < INJECT_DEDUP_MS) return
            lastInjectKey = key
            lastInjectAt.set(now)
        }
        XposedBridge.log("[EchoReply] BYD 安全打卡：命中打卡页（$reason），${delayMs}ms 后注入: ${url.take(120)}")
        main.postDelayed({
            runCatching {
                val cfg = readConfig(contextOf(webView))
                if (!cfg.autoStart) {
                    XposedBridge.log("[EchoReply] BYD 安全打卡：auto_daily/auto_start 为关，跳过注入")
                    return@postDelayed
                }
                val js = BydQuizScript.bootstrap(cfg.maxRounds, cfg.rateTarget, autoStart = true)
                val ok = evalJs(webView, js)
                XposedBridge.log(
                    "[EchoReply] BYD 安全打卡：注入${if (ok) "成功" else "失败"}" +
                        "（max_rounds=${cfg.maxRounds}, rate_target=${cfg.rateTarget}, " +
                        "clock=${cfg.clockHour}:${cfg.clockMinute}）",
                )
            }.onFailure {
                XposedBridge.log("[EchoReply] BYD 安全打卡：注入异常，跳过: ${it.message}")
            }
        }, delayMs)
    }

    /** 通过反射调用 evaluateJavascript（兼容 android.webkit / xweb / X5 三套 ValueCallback 类型）。 */
    private fun evalJs(webView: Any, js: String): Boolean {
        val byReflect = runCatching {
            val method = webView.javaClass.methods.firstOrNull { m ->
                m.name == "evaluateJavascript" &&
                    m.parameterTypes.size == 2 &&
                    m.parameterTypes[0] == String::class.java
            } ?: return@runCatching false
            method.isAccessible = true
            method.invoke(webView, js, null)
            true
        }.getOrDefault(false)
        if (byReflect) return true
        return runCatching {
            val wv = webView as? WebView ?: return@runCatching false
            wv.evaluateJavascript(js, null)
            true
        }.getOrDefault(false)
    }

    /** 取 WebView 的 Context（xweb 的 WebView 不一定继承 android.view.View，所以先反射 getContext）。 */
    private fun contextOf(webView: Any): Context? {
        val viaReflect = runCatching { XposedHelpers.callMethod(webView, "getContext") as? Context }.getOrNull()
        if (viaReflect != null) return viaReflect.applicationContext ?: viaReflect
        return runCatching { (webView as? View)?.context }.getOrNull()?.applicationContext
    }

    /** 读宿主里的 autoquiz_settings（读不到就用默认值，全部兜底）。 */
    private fun readConfig(context: Context?): QuizConfig {
        var autoDaily = true
        var autoStart = true
        var maxRounds = 1
        var rateTarget = 100
        var clockHour = 0
        var clockMinute = 1
        if (context != null) {
            // 以 EchoReply App 里「BYD 安全打卡」开关为准：默认关（ConfigSchema quizEnabled=false）。
            runCatching {
                val appCfg = dev.echoreply.hook.api.ConfigReader.read(context)
                if (!appCfg.hooks.quizEnabled) autoDaily = false
            }.onFailure {
                XposedBridge.log("[EchoReply] BYD 安全打卡：读 EchoReply 配置失败，默认保持关闭: ${it.message}")
                autoDaily = false
            }
            runCatching {
                val sp = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                autoDaily = sp.getBoolean("auto_daily", true)
                autoStart = sp.getBoolean("auto_start", true)
                maxRounds = sp.getInt("max_rounds", 1).coerceIn(1, 200)
                rateTarget = sp.getInt("rate_target", 100).coerceIn(50, 100)
                clockHour = sp.getInt("clock_hour", 0).coerceIn(0, 23)
                clockMinute = sp.getInt("clock_minute", 1).coerceIn(0, 59)
            }.onFailure {
                XposedBridge.log("[EchoReply] BYD 安全打卡：读取 $PREFS_NAME 失败，用默认值: ${it.message}")
            }
        }
        return QuizConfig(
            autoStart = autoDaily && autoStart,
            maxRounds = maxRounds,
            rateTarget = rateTarget,
            clockHour = clockHour,
            clockMinute = clockMinute,
        )
    }

    private fun findClassOrNull(classLoader: ClassLoader, name: String): Class<*>? =
        runCatching { XposedHelpers.findClass(name, classLoader) }.getOrNull()

    private data class QuizConfig(
        val autoStart: Boolean,
        val maxRounds: Int,
        val rateTarget: Int,
        val clockHour: Int,
        val clockMinute: Int,
    )

    private companion object {
        const val PREFS_NAME = "autoquiz_settings"
        const val LOAD_URL_DELAY_MS = 2500L
        const val PAGE_DONE_DELAY_MS = 900L
        const val INJECT_DEDUP_MS = 4000L
    }
}
