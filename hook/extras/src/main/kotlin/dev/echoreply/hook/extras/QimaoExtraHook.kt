package dev.echoreply.hook.extras

import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.XC_MethodHook.MethodHookParam
import de.robv.android.xposed.XposedBridge
import de.robv.android.xposed.XposedHelpers
import java.util.concurrent.atomic.AtomicBoolean

/**
 * 七猫免费小说（com.kmxs.reader）扩展。
 *
 * hook 点（全部尽力而为，类 / 方法不存在时只记录日志并跳过）：
 * 1. 本地会员：拦截 MMKV 字符串读取，把会员 / 年费会员 / 新客标记强制返回 "1"；
 * 2. 首启引导：拦截 MMKV 布尔读取，把首启引导标记强制返回 true；
 * 3. 会员卡片：把 MineHeaderEntity.getVipInfo 的返回值替换为本地会员卡对象；
 * 4. 阅读页红包挂件：UserReaderPresenter.getBackUserRedPocketView 直接返回 null；
 * 5. 开屏广告：AdEntity.getConfig 返回空的 AdConfig 实例。
 */
class QimaoExtraHook : ExtraHook {
    override val packageName: String = "com.kmxs.reader"
    override val displayName: String = "七猫免费小说"

    private val installed = AtomicBoolean(false)

    override fun install(classLoader: ClassLoader) {
        if (!installed.compareAndSet(false, true)) return
        hookLocalVip(classLoader)
        hookFirstGuide(classLoader)
        hookVipCard(classLoader)
        hookRedPocket(classLoader)
        hookAdConfig(classLoader)
    }

    /** 本地会员：MMKV 里几个会员相关键一律读成 "1"。 */
    private fun hookLocalVip(classLoader: ClassLoader) {
        runCatching {
            val mmkv = XposedHelpers.findClass("com.tencent.mmkv.MMKV", classLoader)
            if (!hasMethod(mmkv, "decodeString")) {
                XposedBridge.log("[EchoReply] 七猫 MMKV.decodeString 未找到，跳过")
                return@runCatching
            }
            XposedBridge.hookAllMethods(mmkv, "decodeString", object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    runCatching {
                        val key = param.args?.firstOrNull() as? String
                        if (key != null && key in VIP_STRING_KEYS) {
                            param.result = "1"
                        }
                    }.onFailure {
                        XposedBridge.log("[EchoReply] 七猫 MMKV.decodeString 回调异常，跳过: ${it.message}")
                    }
                }
            })
            XposedBridge.log("[EchoReply] 七猫本地会员 MMKV.decodeString 已挂载")
        }.onFailure {
            XposedBridge.log("[EchoReply] 七猫本地会员 MMKV.decodeString 挂载失败，跳过: ${it.message}")
        }
    }

    /** 首启引导：MMKV 布尔读取 is_first_guide_km 一律返回 true。 */
    private fun hookFirstGuide(classLoader: ClassLoader) {
        runCatching {
            val mmkv = XposedHelpers.findClass("com.tencent.mmkv.MMKV", classLoader)
            if (!hasMethod(mmkv, "decodeBool")) {
                XposedBridge.log("[EchoReply] 七猫 MMKV.decodeBool 未找到，跳过")
                return@runCatching
            }
            XposedBridge.hookAllMethods(mmkv, "decodeBool", object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    runCatching {
                        val key = param.args?.firstOrNull() as? String
                        if (key == FIRST_GUIDE_KEY) {
                            param.result = true
                        }
                    }.onFailure {
                        XposedBridge.log("[EchoReply] 七猫 MMKV.decodeBool 回调异常，跳过: ${it.message}")
                    }
                }
            })
            XposedBridge.log("[EchoReply] 七猫首启引导 MMKV.decodeBool 已挂载")
        }.onFailure {
            XposedBridge.log("[EchoReply] 七猫首启引导 MMKV.decodeBool 挂载失败，跳过: ${it.message}")
        }
    }

    /** 本地会员卡片：getVipInfo 返回一个填好展示信息的 VipInfo。 */
    private fun hookVipCard(classLoader: ClassLoader) {
        runCatching {
            val headerClass = XposedHelpers.findClass("com.qimao.qmuser.model.entity.MineHeaderEntity", classLoader)
            val vipInfoClass = XposedHelpers.findClass("com.qimao.qmuser.model.entity.mine_v2.VipInfo", classLoader)
            val openInfoClass = findClassOrNull(classLoader, "com.qimao.qmuser.model.entity.mine_v2.VipInfo\$VipOpenInfo")
            val bgInfoClass = findClassOrNull(classLoader, "com.qimao.qmuser.model.entity.mine_v2.VipInfo\$VipBgInfo")
            if (openInfoClass == null) {
                XposedBridge.log("[EchoReply] 七猫 VipOpenInfo 未找到，跳过会员卡片")
                return@runCatching
            }
            val logged = AtomicBoolean(false)
            XposedHelpers.findAndHookMethod(headerClass, "getVipInfo", object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    runCatching {
                        val vipInfo = newInstance(vipInfoClass)
                        val openInfo = newInstance(openInfoClass)
                        if (vipInfo == null || openInfo == null) {
                            XposedBridge.log("[EchoReply] 七猫 VipInfo 无法实例化，跳过")
                            return@runCatching
                        }
                        XposedHelpers.setObjectField(openInfo, "text", "VIP 会员")
                        XposedHelpers.setObjectField(openInfo, "subTitle", "本地会员标识")
                        XposedHelpers.setObjectField(openInfo, "show_type", "2")
                        XposedHelpers.setObjectField(openInfo, "btnText", "会员中心")
                        XposedHelpers.setObjectField(vipInfo, "vip_open_info", openInfo)
                        if (bgInfoClass != null) {
                            runCatching {
                                val bgInfo = newInstance(bgInfoClass)
                                if (bgInfo != null) {
                                    XposedHelpers.setObjectField(bgInfo, "textColor", "#FFD54F")
                                    XposedHelpers.setObjectField(bgInfo, "btnColor", "#FFFFFF")
                                    XposedHelpers.setObjectField(vipInfo, "vipBgInfo", bgInfo)
                                }
                            }.onFailure {
                                XposedBridge.log("[EchoReply] 七猫 VipBgInfo 填充失败，跳过: ${it.message}")
                            }
                        }
                        runCatching { XposedHelpers.setObjectField(vipInfo, "vip_link_url", "") }
                            .onFailure {
                                XposedBridge.log("[EchoReply] 七猫 vip_link_url 设置失败，跳过: ${it.message}")
                            }
                        param.result = vipInfo
                        if (logged.compareAndSet(false, true)) {
                            XposedBridge.log("[EchoReply] 七猫会员卡片已注入本地会员")
                        }
                    }.onFailure {
                        XposedBridge.log("[EchoReply] 七猫会员卡片回调异常，跳过: ${it.message}")
                    }
                }
            })
            XposedBridge.log("[EchoReply] 七猫 MineHeaderEntity.getVipInfo 已挂载")
        }.onFailure {
            XposedBridge.log("[EchoReply] 七猫会员卡片挂载失败，跳过: ${it.message}")
        }
    }

    /** 阅读页红包挂件：直接返回 null 隐藏。 */
    private fun hookRedPocket(classLoader: ClassLoader) {
        runCatching {
            val presenter = XposedHelpers.findClass("com.qimao.qmuser.user_reader.UserReaderPresenter", classLoader)
            XposedHelpers.findAndHookMethod(
                presenter,
                "getBackUserRedPocketView",
                Int::class.javaPrimitiveType!!,
                object : XC_MethodHook() {
                    override fun afterHookedMethod(param: MethodHookParam) {
                        runCatching { param.result = null }
                            .onFailure { XposedBridge.log("[EchoReply] 七猫红包挂件回调异常，跳过: ${it.message}") }
                    }
                },
            )
            XposedBridge.log("[EchoReply] 七猫阅读页红包挂件已挂载")
        }.onFailure {
            XposedBridge.log("[EchoReply] 七猫阅读页红包挂件挂载失败，跳过: ${it.message}")
        }
    }

    /** 开屏广告：AdEntity.getConfig 返回空 AdConfig，使开屏广告没有可展示内容。 */
    private fun hookAdConfig(classLoader: ClassLoader) {
        runCatching {
            val adEntity = XposedHelpers.findClass("com.qimao.qmad.qmsdk.model.AdEntity", classLoader)
            val adConfigClass = XposedHelpers.findClass("com.qimao.qmad.qmsdk.model.AdConfig", classLoader)
            XposedHelpers.findAndHookMethod(adEntity, "getConfig", object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    runCatching {
                        val emptyConfig = newInstance(adConfigClass)
                        if (emptyConfig != null) {
                            param.result = emptyConfig
                        }
                    }.onFailure {
                        XposedBridge.log("[EchoReply] 七猫空 AdConfig 构造失败，跳过: ${it.message}")
                    }
                }
            })
            XposedBridge.log("[EchoReply] 七猫开屏广告 AdEntity.getConfig 已挂载")
        }.onFailure {
            XposedBridge.log("[EchoReply] 七猫开屏广告 AdEntity.getConfig 挂载失败，跳过: ${it.message}")
        }
    }

    private fun hasMethod(clazz: Class<*>, name: String): Boolean =
        runCatching { clazz.declaredMethods.any { it.name == name } }.getOrDefault(false)

    private fun findClassOrNull(classLoader: ClassLoader, name: String): Class<*>? =
        runCatching { XposedHelpers.findClass(name, classLoader) }.getOrNull()

    private fun newInstance(clazz: Class<*>): Any? = runCatching {
        clazz.getDeclaredConstructor().apply { isAccessible = true }.newInstance()
    }.getOrNull()

    private companion object {
        /** 本地会员相关 MMKV 键：读出来一律当 "1"（true）。 */
        val VIP_STRING_KEYS = setOf("USER_IS_VIP", "KEY_USER_YEAR_VIP_SHOW", "KEY_IS_NEW_USER")
        const val FIRST_GUIDE_KEY = "is_first_guide_km"
    }
}
