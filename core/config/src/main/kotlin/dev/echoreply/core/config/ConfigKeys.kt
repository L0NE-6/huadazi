package dev.echoreply.core.config

/** 全局常量：命名全部为 EchoReply 自有，不复用任何第三方标识。 */
object ConfigKeys {
    const val APP_ID = "echoreply"
    const val PREFS = "echoreply_prefs"
    const val PREFS_CONFIG = "config_json"

    /** ContentProvider authority（宿主读配置用）。 */
    const val AUTHORITY = "dev.echoreply.config"
    const val CONFIG_QUERY = "active"
    const val STATE_CALL = "state"

    /** 配置变更广播。 */
    const val ACTION_CONFIG_CHANGED = "dev.echoreply.action.CONFIG_CHANGED"

    /** 宿主侧兜底缓存文件名（放在宿主自己的 files 目录）。 */
    const val CACHE_FILE = "echoreply-config.json"

    /** 支持的宿主包名。 */
    val HOST_PACKAGES = listOf(
        "com.tencent.mm",
        "com.tencent.mobileqq",
        "com.tencent.wework",
        "com.immomo.momo",
        "com.ss.android.ugc.aweme",
        "cn.soulapp.android",
        "com.xingin.xhs",
        "com.p1.mobile.putong",
    )
}
