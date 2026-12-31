package dev.echoreply.hook.common

import android.app.Activity

/**
 * 当前聊天页状态单例。
 * 由 [ChatPageHooks] 在聊天 Activity 的 onResume / onPause 中维护。
 */
object ChatPageState {

    @Volatile
    var activity: Activity? = null
        private set

    @Volatile
    var talker: String = ""
        private set

    @Volatile
    var isGroup: Boolean = false
        private set

    @Volatile
    var isOfficial: Boolean = false
        private set

    val active: Boolean
        get() = activity != null && talker.isNotEmpty()

    fun enter(activity: Activity, talker: String, spec: HostSpec) {
        val trimmed = talker.trim()
        isGroup = trimmed.endsWith(spec.groupSuffix)
        isOfficial = trimmed.startsWith(spec.officialPrefix)
        this.talker = talker
        this.activity = activity
    }

    fun leave(activity: Activity) {
        if (this.activity === activity) {
            this.activity = null
            this.talker = ""
            this.isGroup = false
            this.isOfficial = false
        }
    }
}
