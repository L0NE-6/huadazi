package dev.echoreply.hook.extras

import android.app.Activity
import android.os.Handler
import android.os.Looper
import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.XC_MethodHook.MethodHookParam
import de.robv.android.xposed.XposedBridge
import de.robv.android.xposed.XposedHelpers
import org.json.JSONObject
import java.lang.reflect.InvocationHandler
import java.lang.reflect.Method
import java.lang.reflect.Proxy
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean

/** 一条金币任务：任务 key + 提交体（JSON 字符串，可为 null）+ 展示名。 */
internal data class CoinTask(val key: String, val extra: String?, val label: String)

/**
 * 红果 / 番茄「金币任务自动领」的共用实现（两个宿主包各自一个 ExtraHook 调这里）。
 *
 * 行为规格（从参考资料提炼，代码全部重写）：
 * 1. 任务接口是 `task/done/<key>`（POST），任务 key 与附加参数来自任务清单；默认只跑
 *    「默认勾选」的那批安全任务（如 redpacket_rain / meal / treasure_task /
 *    daily_short_video_collect / mini_game_sign_in / daily_read_challenge_sub1 /
 *    open_10_red_pack / lucky_gold_earn / mini_game_duration / alarm_clock）。
 * 2. 请求由宿主自己的任务服务发出（不自己拼签名头）：
 *    - 首选 com.bytedance.ug.sdk.luckyhost.api.LuckyServiceSDK.getCatService() 拿到的服务对象，
 *      调它的 getReward(key, body, callback)（3 参，第 3 参是回调接口，用动态代理接住）；
 *    - 备选 com.dragon.read.component.biz.api.NsUgApi.IMPL / getIMPL() → getTaskService() →
 *      同一个 getReward(key, body, callback) 形态。
 * 3. 同时 hook 宿主网络层（okhttp3.Request$Builder.addHeader / build、retrofit2 的
 *    Request$Builder.headers、ok3 的 requestHeadersEnd）把 host 的 token / 签名头抓进内存，
 *    仅用于日志诊断（不做裸发 HTTP：缺 x-argus / x-gorgon 签名，裸发也过不了）。
 * 4. 触发：hook 一次 Activity.onResume，首次前台后延迟 [TRIGGER_DELAY_MS] 开始；
 *    服务对象暂时拿不到时每 [RETRY_DELAY_MS] 重试，最多 [MAX_ATTEMPTS] 次；每条任务之间
 *    间隔 [TASK_INTERVAL_MS]（原版提示太短会被判「活动繁忙」）。
 *
 * 所有步骤 runCatching 包裹；类 / 方法不存在时只记日志并跳过，绝不向宿主抛异常。
 */
internal object CoinTaskSupport {

    /** 默认开启的任务（对齐原版任务清单里默认勾选的那批；其余需真实看广告/真实行为，默认不发）。 */
    val DEFAULT_TASKS: List<CoinTask> = listOf(
        CoinTask("redpacket_rain", null, "金币红包雨"),
        CoinTask("meal", null, "吃饭补贴"),
        CoinTask("treasure_task", null, "领宝箱奖励"),
        CoinTask("daily_short_video_collect", null, "看短剧红包"),
        CoinTask("mini_game_sign_in", null, "小游戏签到"),
        CoinTask(
            "daily_read_challenge",
            """{"done_event":"default","sub_task_key":"daily_read_challenge_sub1"}""",
            "追剧挑战赛·看剧1分钟",
        ),
        CoinTask("open_10_red_pack", """{"select_index":[0],"watch_ad":false}""", "开10个红包"),
        CoinTask("lucky_gold_earn", null, "生财金·天天生金币"),
        CoinTask("mini_game_duration", null, "玩小游戏赚金币"),
        CoinTask("alarm_clock", null, "每天定时领奖"),
        CoinTask("split_coin_activity", null, "平分金币"),
    )

    private val main = Handler(Looper.getMainLooper())
    private val triggered = AtomicBoolean(false)

    /** 抓到的宿主请求头（token / 签名头等），只用于日志诊断。 */
    private val capturedHeaders = ConcurrentHashMap<String, String>()

    @Volatile
    private var lastTaskUrl: String = ""

    /** 在宿主进程里安装：抓头 + 观测 + 首次前台触发自动领。 */
    fun install(classLoader: ClassLoader, tag: String, tasks: List<CoinTask> = DEFAULT_TASKS) {
        runCatching { hookOkHttp(classLoader, tag) }
            .onFailure { XposedBridge.log("[$tag] okhttp 抓头安装失败，跳过: ${it.message}") }
        runCatching { hookRetrofitHeaders(classLoader, tag) }
            .onFailure { XposedBridge.log("[$tag] retrofit 抓头安装失败，跳过: ${it.message}") }
        runCatching { hookTaskServiceObserver(classLoader, tag) }
            .onFailure { XposedBridge.log("[$tag] TaskServiceImpl 观测安装失败，跳过: ${it.message}") }
        runCatching { hookTrigger(classLoader, tag, tasks) }
            .onFailure { XposedBridge.log("[$tag] 自动领金币触发安装失败，跳过: ${it.message}") }
    }

    // ---------- 触发 ----------

    private fun hookTrigger(classLoader: ClassLoader, tag: String, tasks: List<CoinTask>) {
        XposedBridge.hookAllMethods(Activity::class.java, "onResume", object : XC_MethodHook() {
            override fun afterHookedMethod(param: MethodHookParam) {
                runCatching {
                    if (!triggered.compareAndSet(false, true)) return@runCatching
                    val activity = param.thisObject as? Activity ?: return@runCatching
                    XposedBridge.log(
                        "[$tag] 前台 Activity=${activity.javaClass.name}，" +
                            "${TRIGGER_DELAY_MS / 1000} 秒后开始自动领金币",
                    )
                    main.postDelayed(
                        { runCatching { startClaim(classLoader, tag, tasks, 0) } },
                        TRIGGER_DELAY_MS,
                    )
                }.onFailure { XposedBridge.log("[$tag] 触发回调异常，跳过: ${it.message}") }
            }
        })
        XposedBridge.log("[$tag] 自动领金币触发已挂载（首次 onResume 后 ${TRIGGER_DELAY_MS / 1000} 秒）")
    }

    private fun startClaim(classLoader: ClassLoader, tag: String, tasks: List<CoinTask>, attempt: Int) {
        main.post {
            runCatching {
                val service = resolveService(classLoader, tag)
                val method = if (service != null) resolveRewardMethod(service, tag) else null
                if (service == null || method == null) {
                    if (attempt < MAX_ATTEMPTS) {
                        XposedBridge.log("[$tag] 宿主任务服务暂不可用（第 ${attempt + 1} 次），${RETRY_DELAY_MS / 1000} 秒后重试")
                        main.postDelayed(
                            { runCatching { startClaim(classLoader, tag, tasks, attempt + 1) } },
                            RETRY_DELAY_MS,
                        )
                    } else {
                        XposedBridge.log("[$tag] 未找到宿主任务服务（LuckyServiceSDK / NsUgApi），跳过自动领金币")
                    }
                    return@post
                }
                XposedBridge.log("[$tag] 任务服务=${service.javaClass.name} 方法=${method.name}，开始领取 ${tasks.size} 项")
                claimNext(tag, tasks, 0, service, method)
            }.onFailure { XposedBridge.log("[$tag] 自动领金币启动失败: ${it.message}") }
        }
    }

    private fun claimNext(tag: String, tasks: List<CoinTask>, index: Int, service: Any, method: Method) {
        if (index >= tasks.size) {
            XposedBridge.log(
                "[$tag] 自动领金币一轮结束（共 ${tasks.size} 项，捕获任务请求=${if (lastTaskUrl.isEmpty()) "无" else lastTaskUrl.take(120)}）",
            )
            return
        }
        val task = tasks[index]
        runCatching {
            val callbackType = method.parameterTypes[2]
            val cbClassLoader = callbackType.classLoader ?: service.javaClass.classLoader ?: javaClass.classLoader
            val callback = newCallbackProxy(cbClassLoader, callbackType, tag, task.key)
            val body = buildBodyArg(method.parameterTypes[1], task.extra)
            method.isAccessible = true
            method.invoke(service, task.key, body, callback)
            XposedBridge.log("[$tag] 已发起领取 ${task.key}（${task.label}）")
        }.onFailure { XposedBridge.log("[$tag] 领取 ${task.key} 失败，跳过: ${it.message}") }
        main.postDelayed(
            { runCatching { claimNext(tag, tasks, index + 1, service, method) } },
            TASK_INTERVAL_MS,
        )
    }

    // ---------- 宿主任务服务 ----------

    /** 取宿主任务服务：LuckyServiceSDK.getCatService() → NsUgApi.IMPL.getTaskService()。 */
    private fun resolveService(classLoader: ClassLoader, tag: String): Any? {
        runCatching {
            val sdk = findClassOrNull(classLoader, "com.bytedance.ug.sdk.luckyhost.api.LuckyServiceSDK")
            if (sdk != null) {
                val service = XposedHelpers.callStaticMethod(sdk, "getCatService")
                if (service != null) {
                    XposedBridge.log("[$tag] 命中 LuckyServiceSDK.getCatService()")
                    return service
                }
            }
        }.onFailure { XposedBridge.log("[$tag] LuckyServiceSDK 取服务失败，跳过: ${it.message}") }

        runCatching {
            val api = findClassOrNull(classLoader, "com.dragon.read.component.biz.api.NsUgApi")
            if (api != null) {
                val impl = runCatching { XposedHelpers.getStaticObjectField(api, "IMPL") }.getOrNull()
                    ?: runCatching { XposedHelpers.callStaticMethod(api, "getIMPL") }.getOrNull()
                if (impl != null) {
                    val service = runCatching { XposedHelpers.callMethod(impl, "getTaskService") }.getOrNull()
                    if (service != null) {
                        XposedBridge.log("[$tag] 命中 NsUgApi.getTaskService()")
                        return service
                    }
                }
            }
        }.onFailure { XposedBridge.log("[$tag] NsUgApi 取服务失败，跳过: ${it.message}") }

        return null
    }

    /** 在服务对象上找 getReward(key, body, callback) 形态的方法（第 3 参是回调接口）。 */
    private fun resolveRewardMethod(service: Any, tag: String): Method? {
        val methods = runCatching { service.javaClass.methods.toList() }.getOrDefault(emptyList())
        val exact = methods.firstOrNull { m ->
            m.parameterTypes.size == 3 &&
                m.parameterTypes[0] == String::class.java &&
                m.parameterTypes[2].isInterface &&
                (m.name == "getReward" || m.name == "getRewardWithoutAudioTip")
        }
        if (exact != null) return exact
        val fallback = methods.firstOrNull { m ->
            m.name.startsWith("getReward") &&
                m.parameterTypes.size == 3 &&
                m.parameterTypes[0] == String::class.java &&
                m.parameterTypes[2].isInterface
        }
        if (fallback != null) {
            XposedBridge.log("[$tag] 用退化匹配选中方法 ${fallback.name}")
        }
        return fallback
    }

    /** 按宿主方法签名构造请求体参数（JSONObject / String / Map 都能喂）。 */
    private fun buildBodyArg(paramType: Class<*>, extra: String?): Any {
        val raw = extra?.takeIf { it.isNotBlank() } ?: "{}"
        return when {
            paramType == String::class.java -> raw
            Map::class.java.isAssignableFrom(paramType) -> {
                val out = HashMap<String, Any?>()
                val json = runCatching { JSONObject(raw) }.getOrNull()
                if (json != null) {
                    val keys = json.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        out[k] = json.opt(k)
                    }
                }
                out
            }
            else -> JSONObject(raw)
        }
    }

    /** 动态代理宿主回调接口：接住 onSuccess / onFailed 等回调并记日志，其余方法返回默认值。 */
    private fun newCallbackProxy(classLoader: ClassLoader, iface: Class<*>, tag: String, key: String): Any {
        val handler = InvocationHandler { _, method, args ->
            val name = method?.name ?: ""
            if (name == "toString") {
                "EchoCoinCallback($key)"
            } else if (name == "hashCode") {
                key.hashCode()
            } else if (name == "equals") {
                false
            } else {
                runCatching { XposedBridge.log("[$tag] 领取 $key 回调 $name: ${summarize(args)}") }
                defaultValue(method?.returnType)
            }
        }
        return Proxy.newProxyInstance(classLoader, arrayOf<Class<*>>(iface), handler)
    }

    private fun defaultValue(type: Class<*>?): Any? = when (type?.name) {
        "boolean" -> false
        "int" -> 0
        "long" -> 0L
        "double" -> 0.0
        "float" -> 0f
        "short" -> 0.toShort()
        "byte" -> 0.toByte()
        "char" -> ' '
        else -> null
    }

    private fun summarize(args: Array<Any?>?): String {
        if (args == null || args.isEmpty()) return "()"
        val sb = StringBuilder()
        for (arg in args.take(4)) {
            if (sb.isNotEmpty()) sb.append(", ")
            val text = runCatching { arg?.toString() ?: "null" }.getOrDefault("null")
            sb.append(if (text.length > 300) text.take(300) + "…" else text)
        }
        return sb.toString()
    }

    // ---------- 宿主网络层抓头（诊断用） ----------

    private fun hookOkHttp(classLoader: ClassLoader, tag: String) {
        val builder = findClassOrNull(classLoader, "okhttp3.Request\$Builder")
        if (builder == null) {
            XposedBridge.log("[$tag] 未找到 okhttp3.Request\$Builder，跳过 okhttp 抓头")
            return
        }
        runCatching {
            XposedBridge.hookAllMethods(builder, "addHeader", object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    runCatching {
                        val name = param.args?.getOrNull(0) as? String ?: return@runCatching
                        val value = param.args?.getOrNull(1) as? String ?: return@runCatching
                        if (name.isNotBlank() && value.isNotBlank()) capturedHeaders[name] = value
                    }.onFailure { XposedBridge.log("[$tag] addHeader 回调异常，跳过: ${it.message}") }
                }
            })
        }.onFailure { XposedBridge.log("[$tag] okhttp3.Request\$Builder.addHeader 挂载失败，跳过: ${it.message}") }
        runCatching {
            XposedBridge.hookAllMethods(builder, "build", object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    runCatching { captureRequest(param.result, "Request.Builder.build", tag) }
                }
            })
        }.onFailure { XposedBridge.log("[$tag] okhttp3.Request\$Builder.build 挂载失败，跳过: ${it.message}") }
        XposedBridge.log("[$tag] okhttp3.Request\$Builder 请求头抓取已挂载")
    }

    private fun hookRetrofitHeaders(classLoader: ClassLoader, tag: String) {
        runCatching {
            val builder = findClassOrNull(classLoader, "com.bytedance.retrofit2.client.Request\$Builder") ?: return@runCatching
            XposedBridge.hookAllMethods(builder, "headers", object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    runCatching {
                        val arg = param.args?.firstOrNull() as? Map<*, *> ?: return@runCatching
                        for ((k, v) in arg) {
                            if (k is String && v is String && k.isNotBlank() && v.isNotBlank()) {
                                capturedHeaders[k] = v
                            }
                        }
                    }.onFailure { XposedBridge.log("[$tag] retrofit headers 回调异常，跳过: ${it.message}") }
                }
            })
            XposedBridge.log("[$tag] retrofit Request\$Builder.headers 抓取已挂载")
        }.onFailure { XposedBridge.log("[$tag] retrofit 抓头挂载失败，跳过: ${it.message}") }

        runCatching {
            val listener = findClassOrNull(classLoader, "com.bytedance.frameworks.baselib.network.http.ok3.impl.g")
                ?: return@runCatching
            XposedBridge.hookAllMethods(listener, "requestHeadersEnd", object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    runCatching {
                        val args = param.args ?: return@runCatching
                        for (arg in args) {
                            if (arg == null) continue
                            val hasUrl = runCatching { arg.javaClass.getMethod("url") }.isSuccess
                            if (hasUrl) captureRequest(arg, "ok3.requestHeadersEnd", tag)
                        }
                    }.onFailure { XposedBridge.log("[$tag] requestHeadersEnd 回调异常，跳过: ${it.message}") }
                }
            })
            XposedBridge.log("[$tag] ok3 requestHeadersEnd 抓取已挂载")
        }.onFailure { XposedBridge.log("[$tag] ok3 抓头挂载失败，跳过: ${it.message}") }
    }

    /** 抓一条请求的 URL 与 headers；只在任务相关 URL 上打日志。 */
    private fun captureRequest(request: Any?, source: String, tag: String) {
        if (request == null) return
        runCatching {
            val url = runCatching { XposedHelpers.callMethod(request, "url") }.getOrNull()?.toString()
                ?: return@runCatching
            val headers = readHeaders(request)
            if (headers.isNotEmpty()) capturedHeaders.putAll(headers)
            if (isTaskUrl(url)) {
                lastTaskUrl = url
                XposedBridge.log(
                    "[$tag] 捕获任务请求($source): ${url.take(160)} | 头=${headers.keys.joinToString(",")}",
                )
            }
        }.onFailure { XposedBridge.log("[$tag] 抓取请求失败，跳过: ${it.message}") }
    }

    private fun readHeaders(request: Any): Map<String, String> {
        val out = LinkedHashMap<String, String>()
        val headers = runCatching { XposedHelpers.callMethod(request, "headers") }.getOrNull() ?: return out
        val size = runCatching { XposedHelpers.callMethod(headers, "size") as? Int }.getOrNull() ?: return out
        for (i in 0 until size.coerceAtMost(64)) {
            val name = runCatching { XposedHelpers.callMethod(headers, "name", i) as? String }.getOrNull() ?: continue
            val value = runCatching { XposedHelpers.callMethod(headers, "value", i) as? String }.getOrNull() ?: continue
            out[name] = value
        }
        return out
    }

    private fun isTaskUrl(url: String): Boolean {
        val lower = url.lowercase()
        return lower.contains("task/done") ||
            lower.contains("task/single") ||
            lower.contains("luckycat") ||
            lower.contains("api.fqnovel.com")
    }

    /** 观测宿主自己的任务服务调用（只记日志，不改行为）。 */
    private fun hookTaskServiceObserver(classLoader: ClassLoader, tag: String) {
        val cls = findClassOrNull(classLoader, "com.dragon.read.component.biz.impl.service.TaskServiceImpl")
        if (cls == null) {
            XposedBridge.log("[$tag] 未找到 TaskServiceImpl（仅观测，跳过）")
            return
        }
        var hooked = 0
        for (name in listOf("getReward", "getRewardWithoutAudioTip")) {
            runCatching {
                XposedBridge.hookAllMethods(cls, name, object : XC_MethodHook() {
                    override fun afterHookedMethod(param: MethodHookParam) {
                        runCatching {
                            val key = param.args?.firstOrNull()?.toString() ?: ""
                            XposedBridge.log("[$tag] TaskServiceImpl.$name 已调用 key=$key")
                        }
                    }
                })
                hooked++
            }.onFailure { XposedBridge.log("[$tag] TaskServiceImpl.$name 观测挂载失败，跳过: ${it.message}") }
        }
        XposedBridge.log("[$tag] TaskServiceImpl 观测已挂载 $hooked 处")
    }

    /** 已抓到的请求头快照（调试/诊断用）。 */
    fun headerSnapshot(): Map<String, String> = HashMap(capturedHeaders)

    private fun findClassOrNull(classLoader: ClassLoader, name: String): Class<*>? =
        runCatching { XposedHelpers.findClass(name, classLoader) }.getOrNull()

    private const val TRIGGER_DELAY_MS = 10_000L
    private const val RETRY_DELAY_MS = 8_000L
    private const val TASK_INTERVAL_MS = 1_500L
    private const val MAX_ATTEMPTS = 3
}
