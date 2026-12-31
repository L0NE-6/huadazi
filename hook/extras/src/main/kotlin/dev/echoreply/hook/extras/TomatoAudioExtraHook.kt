package dev.echoreply.hook.extras

import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.XC_MethodHook.MethodHookParam
import de.robv.android.xposed.XposedBridge
import de.robv.android.xposed.XposedHelpers
import java.util.concurrent.atomic.AtomicBoolean

/**
 * 番茄畅听（com.xs.fm）扩展：本地会员状态。
 *
 * hook 点（全部尽力而为，类 / 方法不存在时只记录日志并跳过）：
 * 1. com.dragon.read.admodule.adfm.pay.kmp.v2.PrivilegeManager.o → true；
 * 2. com.xs.fm.ad.impl.AdImpl.isVip / isVipOrInAbtest → true；
 * 3. com.xs.fm.ad.impl.kmp.v2.AdImpl.isVip / isVipOrInAbtest → true；
 * 4. com.dragon.read.admodule.adfm.pay.PrivilegeManager.isVip / isVipOrInAbtest → true。
 */
class TomatoAudioExtraHook : ExtraHook {
    override val packageName: String = "com.xs.fm"
    override val displayName: String = "番茄畅听"

    private val installed = AtomicBoolean(false)

    override fun install(classLoader: ClassLoader) {
        if (!installed.compareAndSet(false, true)) return
        for ((className, methods) in TARGETS) {
            hookClass(classLoader, className, methods)
        }
    }

    private fun hookClass(classLoader: ClassLoader, className: String, methods: List<String>) {
        runCatching {
            val cls = XposedHelpers.findClass(className, classLoader)
            var hooked = 0
            for (methodName in methods) {
                if (!hasMethod(cls, methodName)) {
                    XposedBridge.log("[EchoReply] 番茄畅听 $className.$methodName 未找到，跳过")
                    continue
                }
                runCatching {
                    XposedBridge.hookAllMethods(cls, methodName, trueHook())
                    hooked++
                }.onFailure {
                    XposedBridge.log("[EchoReply] 番茄畅听 $className.$methodName 挂载失败，跳过: ${it.message}")
                }
            }
            XposedBridge.log("[EchoReply] 番茄畅听 $className 已挂载 $hooked/${methods.size} 处")
        }.onFailure {
            XposedBridge.log("[EchoReply] 番茄畅听 $className 挂载失败，跳过: ${it.message}")
        }
    }

    private fun trueHook(): XC_MethodHook = object : XC_MethodHook() {
        override fun afterHookedMethod(param: MethodHookParam) {
            runCatching { param.result = true }
                .onFailure { XposedBridge.log("[EchoReply] 番茄畅听会员回调异常，跳过: ${it.message}") }
        }
    }

    private fun hasMethod(clazz: Class<*>, name: String): Boolean =
        runCatching { clazz.declaredMethods.any { it.name == name } }.getOrDefault(false)

    private companion object {
        val TARGETS: List<Pair<String, List<String>>> = listOf(
            "com.dragon.read.admodule.adfm.pay.kmp.v2.PrivilegeManager" to listOf("o"),
            "com.xs.fm.ad.impl.AdImpl" to listOf("isVip", "isVipOrInAbtest"),
            "com.xs.fm.ad.impl.kmp.v2.AdImpl" to listOf("isVip", "isVipOrInAbtest"),
            "com.dragon.read.admodule.adfm.pay.PrivilegeManager" to listOf("isVip", "isVipOrInAbtest"),
        )
    }
}
