package dev.echoreply.app

import android.content.Context
import dev.echoreply.core.config.ConfigKeys
import android.os.Handler
import android.os.Looper
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

/**
 * 本地运行日志：只写 App 私有目录 filesDir/echoreply-log.txt。
 * 默认不上传；仅当用户主动点击「上传日志」且 [UPLOAD_URL] 已配置时，
 * 才把日志发送到用户自己的 relay（`POST /log`）。
 * 调用方不得把聊天原文、API Key 等敏感内容写进日志。
 * 文件超过 [MAX_BYTES] 时保留末尾约 [KEEP_BYTES]（按行对齐）。
 */
object EchoLog {

    /** 占位：部署自己的 relay 后填 https://<host>/log */
    const val UPLOAD_URL = ""

    private const val FILE_NAME = "echoreply-log.txt"
    private const val MAX_BYTES = 200 * 1024
    private const val KEEP_BYTES = 100 * 1024
    private const val TIMEOUT_SECONDS = 10L

    private val textMediaType = "text/plain; charset=utf-8".toMediaType()

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .readTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .writeTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .callTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .build()
    }

    private fun logFile(context: Context): File {
        val ctx = context.applicationContext ?: context
        return File(ctx.filesDir, FILE_NAME)
    }

    /** 追加一条带时间戳的日志。 */
    @Synchronized
    fun log(context: Context, message: String) {
        runCatching {
            val file = logFile(context)
            file.parentFile?.mkdirs()
            val ts = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
            file.appendText("[$ts] $message\n")
            if (file.length() > MAX_BYTES) trim(file)
        }
    }

    /** 读取全部日志；文件不存在返回空串。 */
    @Synchronized
    fun read(context: Context): String = runCatching {
        val file = logFile(context)
        if (file.isFile) file.readText() else ""
    }.getOrDefault("")

    /** 清空日志。 */
    @Synchronized
    fun clear(context: Context) {
        runCatching { logFile(context).delete() }
    }

    /**
     * 用户主动上传日志到 [UPLOAD_URL]，[onResult] 在主线程回调：
     * 未配置地址 → "未配置日志上传地址（EchoLog.UPLOAD_URL）"；
     * 2xx → "日志已上传"；否则 → "上传失败：HTTP <code>"。
     */
    fun upload(context: Context, onResult: (String) -> Unit) {
        val prefs = context.getSharedPreferences(ConfigKeys.PREFS, Context.MODE_PRIVATE)
        val url = prefs.getString("log_upload_url", "").orEmpty().trim().ifEmpty { UPLOAD_URL.trim() }
        if (url.isEmpty()) {
            onResult("未配置日志上传地址（设置 → 日志上传地址）")
            return
        }
        val appCtx = context.applicationContext ?: context
        val main = Handler(Looper.getMainLooper())
        Thread {
            val msg = runCatching {
                val body = read(appCtx).toRequestBody(textMediaType)
                val request = Request.Builder()
                    .url(url)
                    .post(body)
                    .build()
                client.newCall(request).execute().use { resp ->
                    if (resp.isSuccessful) "日志已上传" else "上传失败：HTTP " + resp.code
                }
            }.getOrElse { "上传失败：" + (it.message ?: it.javaClass.simpleName) }
            main.post { runCatching { onResult(msg) } }
        }.start()
    }

    /** 文件过大时只保留末尾约 100KB，并从行首开始，避免半行 / 半个 UTF-8 字符。 */
    private fun trim(file: File) {
        val bytes = file.readBytes()
        if (bytes.size <= MAX_BYTES) return
        var start = (bytes.size - KEEP_BYTES).coerceAtLeast(0)
        val newline = '\n'.code.toByte()
        while (start < bytes.size && bytes[start] != newline) start++
        if (start < bytes.size) start++
        file.writeBytes(bytes.copyOfRange(start, bytes.size))
    }
}
