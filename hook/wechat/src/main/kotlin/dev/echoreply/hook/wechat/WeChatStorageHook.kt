package dev.echoreply.hook.wechat

import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.XC_MethodHook.MethodHookParam
import de.robv.android.xposed.XposedBridge
import de.robv.android.xposed.XposedHelpers
import dev.echoreply.hook.common.ChatPageState
import dev.echoreply.hook.common.ChatText
import java.io.File

/**
 * 路线 B：微信结构化消息读取（尽力而为，全部反射 + runCatching）。
 *
 * 通过 hook 消息存储类里带消息对象参数的方法（以及消息处理类的构造器 / 方法作为兜底），
 * 捕获消息对象后按字段名反射读取会话、内容、类型、收发方向与语音路径，
 * 记录「最近一条对方消息」与「最近一条对方语音的本地路径」，供视图链路在取不到时兜底。
 *
 * 所有 hook 回调内部异常都在此吞掉并记日志，绝不抛给宿主。
 */
object WeChatStorageHook {

    /** 消息对象类。 */
    private const val MSG_CLASS = "com.tencent.mm.storage.f9"

    /** 消息存储类（含消息对象参数的方法会被 hook）。 */
    private const val STORE_CLASS = "com.tencent.mm.storage.g9"

    /** 消息处理类（构造器 / 方法兜底捕获）。 */
    private const val MODEL_SIMPLE_CLASS = "com.tencent.mm.modelsimple.d1"

    /** 文本消息类型。 */
    private const val TYPE_TEXT = 1

    /** 图片消息类型。 */
    private const val TYPE_IMAGE = 3

    /** 语音消息类型。 */
    private const val TYPE_VOICE = 34

    private const val VOICE_PLACEHOLDER = "[语音]"
    private const val IMAGE_PLACEHOLDER = "[图片]"

    private val TALKER_FIELDS = listOf("field_talker", "talker")
    private val CONTENT_FIELDS = listOf("field_content", "content")
    private val TYPE_FIELDS = listOf("field_type", "type")
    private val IS_SEND_FIELDS = listOf("field_isSend", "isSend")
    private val IMG_PATH_FIELDS = listOf("field_imgPath", "imgPath")
    private val VOICE_PATH_FIELDS = listOf("field_voicePath", "voicePath")
    private val MSG_ID_FIELDS = listOf("field_msgId", "msgId")

    private val lock = Any()

    /** 是否已经安装过（幂等）。 */
    private var installed: Boolean = false

    /** 已解析到的消息对象类。 */
    private var messageClass: Class<*>? = null

    private var lastRow: ChatText.Row? = null
    private var lastRowTalker: String? = null
    private var lastVoice: String? = null
    private var lastVoiceTalker: String? = null

    /** 同一会话内用于防止旧消息（较小 msgId）覆盖新消息。 */
    private var lastMsgId: Long = 0L
    private var lastTalker: String? = null

    private val captureHook = object : XC_MethodHook() {
        override fun afterHookedMethod(param: MethodHookParam) {
            runCatching { captureArgs(param.args) }
                .onFailure { XposedBridge.log("[EchoReply] wechat message capture failed: ${it.message}") }
        }
    }

    /**
     * 安装结构化消息读取 hook（幂等）。所有步骤各自 runCatching，任何失败只记日志。
     */
    fun install(classLoader: ClassLoader) {
        synchronized(lock) { if (installed) return }
        val msgClass = findClass(MSG_CLASS, classLoader)
        if (msgClass == null) {
            XposedBridge.log("[EchoReply] wechat storage hook skipped: message class not found（下次安装重试）")
            return
        }
        synchronized(lock) {
            if (installed) return
            installed = true
            messageClass = msgClass
        }
        runCatching { hookStore(classLoader, msgClass) }
            .onFailure { XposedBridge.log("[EchoReply] wechat storage hook (store) failed: ${it.message}") }
        runCatching { hookModelSimple(classLoader, msgClass) }
            .onFailure { XposedBridge.log("[EchoReply] wechat storage hook (model) failed: ${it.message}") }
    }

    /**
     * 最近一条对方消息（文本或占位符）；没有 / 会话不匹配 / 异常 → null。
     */
    fun lastIncomingRow(): ChatText.Row? = runCatching {
        synchronized(lock) {
            val row = lastRow ?: return@synchronized null
            if (!talkerMatches(lastRowTalker)) return@synchronized null
            row
        }
    }.getOrNull()

    /**
     * 最近一条对方语音消息的本地文件路径；没有 / 会话不匹配 / 异常 → null。
     */
    fun lastVoicePath(): String? = runCatching {
        synchronized(lock) {
            val path = lastVoice ?: return@synchronized null
            if (!talkerMatches(lastVoiceTalker)) return@synchronized null
            path
        }
    }.getOrNull()

    /** 记录该消息的 talker 与当前会话是否匹配（任一方为空时不过滤）。 */
    private fun talkerMatches(storedTalker: String?): Boolean {
        val current = ChatPageState.talker.trim()
        if (storedTalker.isNullOrBlank() || current.isEmpty()) return true
        return storedTalker == current
    }

    private fun hookStore(classLoader: ClassLoader, msgClass: Class<*>) {
        val storeClass = findClass(STORE_CLASS, classLoader)
        if (storeClass == null) {
            XposedBridge.log("[EchoReply] wechat storage hook: store class not found")
            return
        }
        val names = methodNamesWithMessage(storeClass, msgClass)
        var hooked = 0
        for (name in names) {
            runCatching {
                XposedBridge.hookAllMethods(storeClass, name, captureHook)
                hooked++
            }.onFailure { XposedBridge.log("[EchoReply] wechat storage hook $name failed: ${it.message}") }
        }
        XposedBridge.log("[EchoReply] wechat storage hook installed on store: $hooked methods")
    }

    /** 兜底：hook 消息处理类的全部构造器，以及带消息对象参数的方法。 */
    private fun hookModelSimple(classLoader: ClassLoader, msgClass: Class<*>) {
        val modelClass = findClass(MODEL_SIMPLE_CLASS, classLoader) ?: return
        runCatching { XposedBridge.hookAllConstructors(modelClass, captureHook) }
            .onFailure { XposedBridge.log("[EchoReply] wechat model ctor hook failed: ${it.message}") }
        val names = methodNamesWithMessage(modelClass, msgClass)
        var hooked = 0
        for (name in names) {
            runCatching {
                XposedBridge.hookAllMethods(modelClass, name, captureHook)
                hooked++
            }.onFailure { XposedBridge.log("[EchoReply] wechat model method hook $name failed: ${it.message}") }
        }
        XposedBridge.log("[EchoReply] wechat model hook installed: $hooked methods")
    }

    /** 找出参数里含有消息对象类型的方法名（去重）。 */
    private fun methodNamesWithMessage(clazz: Class<*>, msgClass: Class<*>): List<String> =
        runCatching {
            clazz.declaredMethods
                .filter { method -> method.parameterTypes.any { acceptsMessage(it, msgClass) } }
                .map { it.name }
                .distinct()
        }.getOrDefault(emptyList())

    private fun acceptsMessage(paramType: Class<*>, msgClass: Class<*>): Boolean =
        paramType == msgClass ||
            paramType.isAssignableFrom(msgClass) ||
            msgClass.isAssignableFrom(paramType)

    private fun findClass(name: String, classLoader: ClassLoader): Class<*>? =
        runCatching { XposedHelpers.findClass(name, classLoader) }.getOrNull()
            ?: runCatching { Class.forName(name, false, classLoader) }.getOrNull()

    /** 遍历 hook 参数，把消息对象类型的实参交给 [captureMessage]。 */
    private fun captureArgs(args: Array<*>?) {
        if (args == null || args.isEmpty()) return
        val msgClass = synchronized(lock) { messageClass } ?: return
        for (arg in args) {
            if (arg != null && msgClass.isInstance(arg)) {
                runCatching { captureMessage(arg) }
                    .onFailure { XposedBridge.log("[EchoReply] wechat message parse failed: ${it.message}") }
            }
        }
    }

    /** 解析单个消息对象：只记录对方发来的消息，并更新最近消息 / 最近语音路径。 */
    private fun captureMessage(msg: Any) {
        val isSend = readBoolean(msg, IS_SEND_FIELDS) ?: return
        if (isSend) return

        val talker = readString(msg, TALKER_FIELDS)?.trim()?.takeIf { it.isNotEmpty() }
        val currentTalker = ChatPageState.talker.trim()
        if (talker != null && currentTalker.isNotEmpty() && talker != currentTalker) return

        val type = readInt(msg, TYPE_FIELDS)
        val isVoice = type == TYPE_VOICE
        val content = readString(msg, CONTENT_FIELDS)?.trim()
        val text = when {
            isVoice -> VOICE_PLACEHOLDER
            type == TYPE_IMAGE -> IMAGE_PLACEHOLDER
            else -> content
        }
        if (text.isNullOrEmpty()) return
        // 非文本类型的 content 常是 XML（分享卡片等），不要把整段 XML 当成聊天文本。
        if (!isVoice && type != null && type != TYPE_TEXT && type != TYPE_IMAGE &&
            text.startsWith("<")
        ) {
            return
        }

        val voicePath = if (isVoice) resolveVoicePath(msg) else null
        val msgId = readLong(msg, MSG_ID_FIELDS) ?: 0L
        val row = ChatText.Row(
            text = text,
            fromMe = false,
            system = false,
            voicePath = voicePath,
        )
        synchronized(lock) {
            if (talker != lastTalker) lastMsgId = 0L
            if (msgId > 0L && lastMsgId > 0L && msgId < lastMsgId) return
            lastRow = row
            lastRowTalker = talker
            lastTalker = talker
            if (msgId > 0L) lastMsgId = msgId
            if (isVoice) {
                lastVoice = voicePath
                lastVoiceTalker = talker
            }
        }
    }

    /** 语音消息路径：依次尝试 imgPath / voicePath，取第一个本地存在的文件。 */
    private fun resolveVoicePath(msg: Any): String? {
        for (fields in listOf(IMG_PATH_FIELDS, VOICE_PATH_FIELDS)) {
            val path = existingFile(readString(msg, fields))
            if (path != null) return path
        }
        return null
    }

    private fun existingFile(raw: String?): String? {
        val path = raw?.trim().orEmpty()
        if (path.isEmpty()) return null
        return runCatching { if (File(path).isFile) path else null }.getOrNull()
    }

    /** 按候选字段名依次反射读取字段值；字段不存在 / 读取失败则继续尝试下一个。 */
    private fun readField(obj: Any, names: List<String>): Any? {
        val clazz = obj.javaClass
        for (name in names) {
            var current: Class<*>? = clazz
            while (current != null && current != Any::class.java) {
                val field = runCatching { current.getDeclaredField(name) }.getOrNull()
                if (field != null) {
                    val value = runCatching {
                        field.isAccessible = true
                        field.get(obj)
                    }.getOrNull()
                    if (value != null) return value
                }
                current = current.superclass
            }
        }
        return null
    }

    private fun readString(obj: Any, names: List<String>): String? {
        val value = readField(obj, names) ?: return null
        return when (value) {
            is String -> value
            is CharSequence -> value.toString()
            else -> null
        }
    }

    private fun readInt(obj: Any, names: List<String>): Int? {
        val value = readField(obj, names) ?: return null
        return when (value) {
            is Number -> value.toInt()
            is String -> value.trim().toIntOrNull()
            else -> null
        }
    }

    private fun readLong(obj: Any, names: List<String>): Long? {
        val value = readField(obj, names) ?: return null
        return when (value) {
            is Number -> value.toLong()
            is String -> value.trim().toLongOrNull()
            else -> null
        }
    }

    private fun readBoolean(obj: Any, names: List<String>): Boolean? {
        val value = readField(obj, names) ?: return null
        return when (value) {
            is Boolean -> value
            is Number -> value.toInt() != 0
            else -> null
        }
    }
}
