package dev.echoreply.hook.extras

import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.XC_MethodHook.MethodHookParam
import de.robv.android.xposed.XposedBridge
import de.robv.android.xposed.XposedHelpers
import java.util.concurrent.atomic.AtomicBoolean

/**
 * 番茄免费小说（com.dragon.read）扩展。
 *
 * hook 点（全部尽力而为，类 / 方法不存在时只记录日志并跳过）：
 * 1. 会员判定：com.dragon.read.component.biz.impl.privilege.PrivilegeManager.isVip 一律返回 true；
 * 2. 听书自然时长：音频权限入口（AudioInspireUnlockHelper.f / AudioPrivilegeInterceptor.c /
 *    KmpAudioPrivilegeInterceptor.b）在入参为 TtsTimeType.NATURAL 且返回时长不足 1 天时，
 *    把返回值补到 86400 秒。
 */
class TomatoExtraHook : ExtraHook {
    override val packageName: String = "com.dragon.read"
    override val displayName: String = "番茄免费小说"

    private val installed = AtomicBoolean(false)

    override fun install(classLoader: ClassLoader) {
        if (!installed.compareAndSet(false, true)) return
        hookVip(classLoader)
        hookAudioDuration(classLoader)
    }

    /** 会员判定：PrivilegeManager.isVip 返回 true。 */
    private fun hookVip(classLoader: ClassLoader) {
        runCatching {
            val cls = XposedHelpers.findClass("com.dragon.read.component.biz.impl.privilege.PrivilegeManager", classLoader)
            if (!hasMethod(cls, "isVip")) {
                XposedBridge.log("[EchoReply] 番茄 PrivilegeManager.isVip 未找到，跳过")
                return@runCatching
            }
            XposedBridge.hookAllMethods(cls, "isVip", object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    runCatching { param.result = true }
                        .onFailure { XposedBridge.log("[EchoReply] 番茄 isVip 回调异常，跳过: ${it.message}") }
                }
            })
            XposedBridge.log("[EchoReply] 番茄 PrivilegeManager.isVip 已挂载")
        }.onFailure {
            XposedBridge.log("[EchoReply] 番茄 PrivilegeManager.isVip 挂载失败，跳过: ${it.message}")
        }
    }

    /** 听书自然时长：NATURAL 类型返回的秒数小于 1 天时补到 1 天。 */
    private fun hookAudioDuration(classLoader: ClassLoader) {
        runCatching {
            val timeTypeClass = findClassOrNull(classLoader, "com.dragon.read.component.audio.impl.ui.privilege.common.TtsTimeType")
            val kmpTimeTypeClass = findClassOrNull(
                classLoader,
                "com.dragon.read.component.audio.inspire.impl.intercept.KmpAudioPrivilegeInterceptor\$TtsTimeType",
            )
            val callback = object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    runCatching {
                        val type = param.args?.firstOrNull() as? Enum<*> ?: return@runCatching
                        if (type.name != NATURAL) return@runCatching
                        val result = param.result as? Long ?: return@runCatching
                        if (result < ONE_DAY_SECONDS) {
                            param.result = ONE_DAY_SECONDS
                        }
                    }.onFailure {
                        XposedBridge.log("[EchoReply] 番茄听书时长回调异常，跳过: ${it.message}")
                    }
                }
            }
            var hooked = 0
            if (timeTypeClass != null) {
                hooked += hookWithParam(
                    classLoader,
                    "com.dragon.read.component.audio.impl.ui.privilege.AudioInspireUnlockHelper",
                    "f",
                    timeTypeClass,
                    callback,
                )
                hooked += hookWithParam(
                    classLoader,
                    "com.dragon.read.component.audio.impl.ui.privilege.common.AudioPrivilegeInterceptor",
                    "c",
                    timeTypeClass,
                    callback,
                )
            }
            if (kmpTimeTypeClass != null) {
                hooked += hookWithParam(
                    classLoader,
                    "com.dragon.read.component.audio.inspire.impl.intercept.KmpAudioPrivilegeInterceptor",
                    "b",
                    kmpTimeTypeClass,
                    callback,
                )
            }
            XposedBridge.log("[EchoReply] 番茄听书自然时长已挂载 $hooked 处")
        }.onFailure {
            XposedBridge.log("[EchoReply] 番茄听书自然时长挂载失败，跳过: ${it.message}")
        }
    }

    private fun hookWithParam(
        classLoader: ClassLoader,
        className: String,
        methodName: String,
        paramType: Class<*>,
        callback: XC_MethodHook,
    ): Int = runCatching {
        val owner = XposedHelpers.findClass(className, classLoader)
        if (!hasMethod(owner, methodName)) {
            XposedBridge.log("[EchoReply] 番茄 $className.$methodName 未找到，跳过")
            0
        } else {
            XposedHelpers.findAndHookMethod(owner, methodName, paramType, callback)
            XposedBridge.log("[EchoReply] 番茄 $className.$methodName 已挂载")
            1
        }
    }.getOrElse {
        XposedBridge.log("[EchoReply] 番茄 $className.$methodName 挂载失败，跳过: ${it.message}")
        0
    }

    private fun hasMethod(clazz: Class<*>, name: String): Boolean =
        runCatching { clazz.declaredMethods.any { it.name == name } }.getOrDefault(false)

    private fun findClassOrNull(classLoader: ClassLoader, name: String): Class<*>? =
        runCatching { XposedHelpers.findClass(name, classLoader) }.getOrNull()

    private companion object {
        const val NATURAL = "NATURAL"
        const val ONE_DAY_SECONDS = 86_400L
    }
}
