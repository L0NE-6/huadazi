package dev.echoreply.hook.extras

import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.XC_MethodHook.MethodHookParam
import de.robv.android.xposed.XposedBridge
import de.robv.android.xposed.XposedHelpers
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean

/**
 * 多邻国（com.duolingo）扩展：本地 Max 会员。
 *
 * 做法（全部尽力而为，类 / 方法不存在时只记录日志并跳过）：
 * 1. 从 com.duolingo.data.user.SubscriberLevel 取一个目标订阅等级（优先 PREMIUM，其次 GOLD / LITE）；
 * 2. hook 用户模型 com.duolingo.data.user.User 的全部构造器，以及所有返回 User 的方法；
 * 3. 命中 User 实例后，把订阅等级字段 D0 写成目标等级，把会员布尔字段 T0 写成 true。
 */
class DuolingoExtraHook : ExtraHook {
    override val packageName: String = "com.duolingo"
    override val displayName: String = "多邻国"

    private val installed = AtomicBoolean(false)
    private val logged = ConcurrentHashMap.newKeySet<String>()

    override fun install(classLoader: ClassLoader) {
        if (!installed.compareAndSet(false, true)) return
        runCatching {
            val levelClass = XposedHelpers.findClass("com.duolingo.data.user.SubscriberLevel", classLoader)
            val level = LEVEL_FIELDS.firstNotNullOfOrNull { fieldName ->
                runCatching { XposedHelpers.getStaticObjectField(levelClass, fieldName) }.getOrNull()
            }
            if (level == null) {
                XposedBridge.log("[EchoReply] 多邻国 SubscriberLevel 未找到可用等级，Max 会员跳过")
            } else {
                installMaxVip(classLoader, level)
            }
        }.onFailure {
            XposedBridge.log("[EchoReply] 多邻国 Max 会员挂载失败，跳过: ${it.message}")
        }
    }

    private fun installMaxVip(classLoader: ClassLoader, level: Any) {
        runCatching {
            val userClass = XposedHelpers.findClass("com.duolingo.data.user.User", classLoader)
            val callback = object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    runCatching {
                        rewriteUser(userClass, level, param.thisObject)
                        rewriteUser(userClass, level, param.result)
                    }.onFailure {
                        logOnce("callback", "多邻国 User 回调异常，跳过: ${it.message}")
                    }
                }
            }
            XposedBridge.hookAllConstructors(userClass, callback)
            var methodCount = 0
            for (method in userClass.declaredMethods) {
                if (method.returnType != userClass) continue
                runCatching {
                    XposedBridge.hookMethod(method, callback)
                    methodCount++
                }.onFailure {
                    XposedBridge.log("[EchoReply] 多邻国 User.${method.name} 挂载失败，跳过: ${it.message}")
                }
            }
            XposedBridge.log(
                "[EchoReply] 多邻国 Max 会员已挂载：构造器 + $methodCount 个返回 User 的方法（等级=$level）",
            )
        }.onFailure {
            XposedBridge.log("[EchoReply] 多邻国 User 挂载失败，跳过: ${it.message}")
        }
    }

    private fun rewriteUser(userClass: Class<*>, level: Any, target: Any?) {
        if (target == null || !userClass.isInstance(target)) return
        runCatching { XposedHelpers.setObjectField(target, LEVEL_FIELD, level) }
            .onFailure { logOnce("field-$LEVEL_FIELD", "多邻国 User.$LEVEL_FIELD 改写失败，跳过: ${it.message}") }
        runCatching { XposedHelpers.setObjectField(target, VIP_FIELD, true) }
            .onFailure { logOnce("field-$VIP_FIELD", "多邻国 User.$VIP_FIELD 改写失败，跳过: ${it.message}") }
    }

    private fun logOnce(key: String, message: String) {
        if (logged.add(key)) XposedBridge.log("[EchoReply] $message")
    }

    private companion object {
        val LEVEL_FIELDS = listOf("PREMIUM", "GOLD", "LITE")
        const val LEVEL_FIELD = "D0"
        const val VIP_FIELD = "T0"
    }
}
