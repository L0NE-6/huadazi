package dev.echoreply.app

import de.robv.android.xposed.IXposedHookLoadPackage
import de.robv.android.xposed.XposedBridge
import de.robv.android.xposed.callbacks.XC_LoadPackage
import dev.echoreply.hook.extras.ExtraHooks
import dev.echoreply.hook.hosts.DouyinAdapter
import dev.echoreply.hook.hosts.DouyinLiteAdapter
import dev.echoreply.hook.hosts.MomoAdapter
import dev.echoreply.hook.hosts.QQAdapter
import dev.echoreply.hook.hosts.SoulAdapter
import dev.echoreply.hook.hosts.TantanAdapter
import dev.echoreply.hook.hosts.WeWorkAdapter
import dev.echoreply.hook.hosts.XhsAdapter
import dev.echoreply.hook.wechat.WeChatAdapter

/** Xposed / LSPosed 入口：按宿主包名分发到对应适配器。 */
class EchoEntry : IXposedHookLoadPackage {

    override fun handleLoadPackage(lpparam: XC_LoadPackage.LoadPackageParam) {
        // 扩展 hook 与宿主适配器可能同包共存（如企业微信 + BYD 安全打卡），两者都要装，不能 return。
        ExtraHooks.forPackage(lpparam.packageName)?.let { hook ->
            runCatching { hook.install(lpparam.classLoader) }
                .onFailure { XposedBridge.log("[EchoReply] extra hook failed: ${it.message}") }
        }

        val adapter = when (lpparam.packageName) {
            "com.tencent.mm" -> WeChatAdapter()
            "com.tencent.mobileqq" -> QQAdapter()
            "com.tencent.wework" -> WeWorkAdapter()
            "com.immomo.momo" -> MomoAdapter()
            "com.ss.android.ugc.aweme" -> DouyinAdapter()
            "com.ss.android.ugc.aweme.lite" -> DouyinLiteAdapter()
            "cn.soulapp.android" -> SoulAdapter()
            "com.xingin.xhs" -> XhsAdapter()
            "com.p1.mobile.putong" -> TantanAdapter()
            else -> null
        } ?: return

        runCatching { adapter.install(lpparam.classLoader) }
            .onFailure { XposedBridge.log("[EchoReply] adapter install failed: ${it.message}") }
    }
}
