package dev.echoreply.hook.extras

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.Window
import android.view.WindowManager
import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.XC_MethodHook.MethodHookParam
import de.robv.android.xposed.XposedBridge
import de.robv.android.xposed.XposedHelpers
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean

/**
 * 盐言故事（com.zhihu.vip.android）扩展：阅读页允许截图。
 *
 * hook 点（全部尽力而为，类 / 方法不存在时只记录日志并跳过）：
 * 1. android.view.Window.setFlags(int, int) 前置拦截：把 flags 里的 FLAG_SECURE 位清掉（兜底）；
 * 2. 四个阅读宿主 Activity 的 onCreate / onNewIntent 执行后：清掉窗口上的 FLAG_SECURE。
 */
class ZhihuExtraHook : ExtraHook {
    override val packageName: String = "com.zhihu.vip.android"
    override val displayName: String = "盐言故事"

    private val installed = AtomicBoolean(false)
    private val logged = ConcurrentHashMap.newKeySet<String>()

    override fun install(classLoader: ClassLoader) {
        if (!installed.compareAndSet(false, true)) return
        hookWindowFlags()
        hookReaderActivities(classLoader)
    }

    /** 兜底：任何 Window.setFlags 调用都不允许带上 FLAG_SECURE。 */
    private fun hookWindowFlags() {
        runCatching {
            XposedBridge.hookAllMethods(Window::class.java, "setFlags", object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    runCatching {
                        val args = param.args ?: return@runCatching
                        val flags = args.firstOrNull() as? Int ?: return@runCatching
                        if (flags and WindowManager.LayoutParams.FLAG_SECURE != 0) {
                            args[0] = flags and WindowManager.LayoutParams.FLAG_SECURE.inv()
                            logOnce("window-setFlags", "Window.setFlags 已移除 FLAG_SECURE")
                        }
                    }.onFailure {
                        XposedBridge.log("[EchoReply] 盐言故事 Window.setFlags 回调异常，跳过: ${it.message}")
                    }
                }
            })
            XposedBridge.log("[EchoReply] 盐言故事 Window.setFlags 兜底已挂载")
        }.onFailure {
            XposedBridge.log("[EchoReply] 盐言故事 Window.setFlags 兜底挂载失败，跳过: ${it.message}")
        }
    }

    /** 阅读宿主 Activity 创建 / 复用后，清掉窗口上已设置的 FLAG_SECURE。 */
    private fun hookReaderActivities(classLoader: ClassLoader) {
        for (className in READER_ACTIVITIES) {
            runCatching {
                val cls = XposedHelpers.findClass(className, classLoader)
                var hooked = 0
                runCatching {
                    XposedHelpers.findAndHookMethod(cls, "onCreate", Bundle::class.java, clearSecureHook(className, "onCreate"))
                    hooked++
                }.onFailure {
                    XposedBridge.log("[EchoReply] 盐言故事 $className.onCreate 挂载失败，跳过: ${it.message}")
                }
                runCatching {
                    XposedHelpers.findAndHookMethod(cls, "onNewIntent", Intent::class.java, clearSecureHook(className, "onNewIntent"))
                    hooked++
                }.onFailure {
                    XposedBridge.log("[EchoReply] 盐言故事 $className.onNewIntent 挂载失败，跳过: ${it.message}")
                }
                if (hooked > 0) {
                    XposedBridge.log("[EchoReply] 盐言故事 $className 已挂载 $hooked 处")
                } else {
                    XposedBridge.log("[EchoReply] 盐言故事 $className 未找到可挂方法，跳过")
                }
            }.onFailure {
                XposedBridge.log("[EchoReply] 盐言故事 $className 挂载失败，跳过: ${it.message}")
            }
        }
    }

    private fun clearSecureHook(className: String, where: String): XC_MethodHook = object : XC_MethodHook() {
        override fun afterHookedMethod(param: MethodHookParam) {
            runCatching {
                val activity = param.thisObject as? Activity ?: return@runCatching
                val window = activity.window ?: return@runCatching
                val flags = window.attributes?.flags ?: return@runCatching
                if (flags and WindowManager.LayoutParams.FLAG_SECURE != 0) {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                    logOnce("$className#$where", "$className.$where 已放行截图")
                }
            }.onFailure {
                XposedBridge.log("[EchoReply] 盐言故事 $className.$where 回调异常，跳过: ${it.message}")
            }
        }
    }

    private fun logOnce(key: String, message: String) {
        if (logged.add(key)) XposedBridge.log("[EchoReply] $message")
    }

    private companion object {
        val READER_ACTIVITIES = listOf(
            "com.zhihu.android.vip.manuscript.ManuscriptHostActivity",
            "com.zhihu.android.vip.manuscript.ManuscriptTransHostActivity",
            "com.zhihu.android.ui.shared.reader_common.ManuscriptHostActivity",
            "com.zhihu.android.vip.reader.common.BookHostActivity",
        )
    }
}
