package dev.echoreply.hook.extras

import de.robv.android.xposed.XposedBridge
import java.util.concurrent.atomic.AtomicBoolean

/**
 * 红果免费短剧（com.phoenix.read）扩展：金币任务自动领。
 *
 * 机制与降级见 [CoinTaskSupport]：
 * 1. 首次前台后延迟触发，调宿主自己的任务服务 getReward(key, body, callback)
 *    （首选 LuckyServiceSDK.getCatService()，备选 NsUgApi.getTaskService()），
 *    逐条发 task/done/<key> 对应的领奖请求，默认只发「默认勾选」的安全任务；
 * 2. 同时 hook okhttp3 / retrofit2 / ok3 的请求头入口抓 token 与签名头（仅日志诊断）；
 * 3. 宿主类 / 方法不存在时只记日志并跳过（最佳努力降级），不抛异常。
 */
class HongguoTaskExtraHook : ExtraHook {
    override val packageName: String = "com.phoenix.read"
    override val displayName: String = "红果免费短剧"

    private val installed = AtomicBoolean(false)

    override fun install(classLoader: ClassLoader) {
        if (!installed.compareAndSet(false, true)) return
        runCatching { CoinTaskSupport.install(classLoader, TAG) }
            .onFailure { XposedBridge.log("[EchoReply] 红果金币任务安装失败，跳过: ${it.message}") }
        XposedBridge.log("[EchoReply] 红果免费短剧金币任务扩展已安装")
    }

    private companion object {
        const val TAG = "[EchoReply] 红果金币"
    }
}
