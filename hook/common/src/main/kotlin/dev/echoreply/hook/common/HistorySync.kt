package dev.echoreply.hook.common

import android.content.Context
import dev.echoreply.core.data.EchoStore
import dev.echoreply.hook.api.ConfigReader
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * 聊天记录云同步（宿主侧 → 用户自建 relay）。
 *
 * 配置来源：`ConfigReader.read(context).hooks.historySyncUrl`（默认空 = 不同步）。
 * 每次触发把最近 50 条回复记录 + 最近 50 条撤回留档序列化为 JSON，
 * `PUT ${historySyncUrl}/history/<会话 id>`（Content-Type: application/json，超时 8s）；
 * 同一进程 60 秒内最多一次（@Volatile lastAt 节流）；全部 runCatching + 后台线程。
 *
 * 说明：hook:common 模块未依赖 okhttp / kotlinx-serialization（build.gradle.kts 不在本次改动范围），
 * 因此这里用 Android 内置的 HttpURLConnection 与 org.json，行为与 relay 协议一致。
 */
object HistorySync {

    private const val MIN_INTERVAL_MS = 60_000L
    private const val TIMEOUT_MS = 8_000
    private const val MAX_RECORDS = 50
    private const val ID_MAX_LEN = 64
    private val ID_BAD_CHARS = Regex("[^A-Za-z0-9_-]")

    @Volatile
    private var lastAt: Long = 0L

    /** 节流 + 后台线程上传；地址为空、未到间隔或任何失败都静默返回。 */
    fun maybeUpload(context: Context) {
        runCatching {
            val appCtx = context.applicationContext ?: context
            val base = ConfigReader.read(appCtx).hooks.historySyncUrl.trim().trimEnd('/')
            if (base.isEmpty()) return
            val now = System.currentTimeMillis()
            if (now - lastAt < MIN_INTERVAL_MS) return
            lastAt = now
            val thread = Thread({ runCatching { upload(appCtx, base) } }, "echoreply-history-sync")
            thread.isDaemon = true
            thread.start()
        }
    }

    private fun upload(context: Context, base: String) {
        val store = EchoStore(context)
        val replies = runCatching { store.replyHistory().takeLast(MAX_RECORDS) }.getOrDefault(emptyList())
        val recalls = runCatching { store.recallRecords().takeLast(MAX_RECORDS) }.getOrDefault(emptyList())
        val payload = JSONObject().apply {
            put("schema", 1)
            put("talker", ChatPageState.talker)
            put("uploadedAt", System.currentTimeMillis())
            put("replyHistory", JSONArray().apply {
                for (r in replies) {
                    put(JSONObject().apply {
                        put("contactId", r.contactId)
                        put("incoming", r.incoming)
                        put("candidates", JSONArray(r.candidates))
                        put("at", r.at)
                    })
                }
            })
            put("recallRecords", JSONArray().apply {
                for (r in recalls) {
                    put(JSONObject().apply {
                        put("contactId", r.contactId)
                        put("sender", r.sender)
                        put("text", r.text)
                        put("at", r.at)
                    })
                }
            })
        }
        val id = safeId(ChatPageState.talker)
        val conn = URL("$base/history/$id").openConnection() as HttpURLConnection
        try {
            conn.setRequestMethod("PUT")
            conn.connectTimeout = TIMEOUT_MS
            conn.readTimeout = TIMEOUT_MS
            conn.doOutput = true
            conn.setRequestProperty("Content-Type", "application/json; charset=utf-8")
            conn.setRequestProperty("Accept", "application/json")
            val bytes = payload.toString().toByteArray(Charsets.UTF_8)
            conn.setFixedLengthStreamingMode(bytes.size)
            conn.outputStream.use { it.write(bytes) }
            conn.responseCode
            runCatching { conn.inputStream?.close() }
        } finally {
            runCatching { conn.disconnect() }
        }
    }

    /** relay 的 id 只接受 [A-Za-z0-9_-]{1,64}；会话名不合规时替换非法字符，空则 "default"。 */
    private fun safeId(talker: String): String {
        val cleaned = talker.trim().replace(ID_BAD_CHARS, "_").trim('_').take(ID_MAX_LEN)
        return if (cleaned.isEmpty()) "default" else cleaned
    }
}
