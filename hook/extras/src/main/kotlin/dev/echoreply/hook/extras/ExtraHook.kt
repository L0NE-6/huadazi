package dev.echoreply.hook.extras

import de.robv.android.xposed.XposedBridge

/**
 * 「其他 App 扩展」钩子接口：每个目标 App 一个实现。
 *
 * 宿主入口在目标 App 进程加载时调用 [install]；实现内部必须自行兜底（runCatching），
 * 类 / 方法不存在时只记录日志并跳过，不得向宿主抛异常。
 */
interface ExtraHook {
    /** 目标 App 包名。 */
    val packageName: String

    /** 目标 App 展示名（用于日志与界面展示）。 */
    val displayName: String

    /** 在目标 App 进程里安装全部 hook。 */
    fun install(classLoader: ClassLoader)
}

/** 扩展包注册表：列出全部扩展，并按包名匹配。 */
object ExtraHooks {
    /** 当前支持的全部扩展。 */
    val all: List<ExtraHook> = listOf(
        QimaoExtraHook(),
        TomatoExtraHook(),
        TomatoAudioExtraHook(),
        ZhihuExtraHook(),
        DuolingoExtraHook(),
        BydQuizExtraHook(),
        HongguoTaskExtraHook(),
        TomatoTaskExtraHook(),
    )

    /**
     * 按目标 App 包名取扩展；没有匹配返回 null。
     *
     * 同一个包名挂了多个扩展（如番茄：本地会员 + 金币任务）时，返回一个组合包装，
     * 依次安装全部扩展，单个扩展失败不影响其它扩展。
     */
    fun forPackage(pkg: String): ExtraHook? {
        val matched = all.filter { it.packageName == pkg }
        return when (matched.size) {
            0 -> null
            1 -> matched[0]
            else -> CompositeExtraHook(pkg, matched[0].displayName, matched)
        }
    }
}

/** 同一宿主包挂多个扩展时的组合包装：逐个调用 [ExtraHook.install]，异常各自吞掉。 */
private class CompositeExtraHook(
    override val packageName: String,
    override val displayName: String,
    private val hooks: List<ExtraHook>,
) : ExtraHook {
    override fun install(classLoader: ClassLoader) {
        for (hook in hooks) {
            runCatching { hook.install(classLoader) }
                .onFailure {
                    XposedBridge.log("[EchoReply] $displayName 扩展「${hook.displayName}」安装失败，跳过: ${it.message}")
                }
        }
    }
}
