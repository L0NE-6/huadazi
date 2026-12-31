package dev.echoreply.app

import android.content.Context
import android.os.Handler
import android.os.Looper
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

/**
 * 可选云端备份：把配置 JSON 上传到用户自建的 relay（`PUT /backup/echoreply`），
 * 或从同一地址取回并导入（`GET /backup/echoreply`）。
 * 只有用户主动点击按钮才发起请求，结果回调在主线程。
 */
object CloudSync {

    private const val TIMEOUT_SECONDS = 10L
    private const val BACKUP_PATH = "/backup/echoreply"
    private const val EMPTY_URL_HINT = "先填备份服务器地址"

    private val jsonMediaType = "application/json".toMediaType()

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .readTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .writeTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .callTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .build()
    }

    /** 备份当前配置；[onResult] 在主线程回调（"已备份" / "备份失败：..."）。 */
    fun backup(context: Context, url: String, onResult: (String) -> Unit) {
        val base = url.trim().trimEnd('/')
        if (base.isEmpty()) {
            onResult(EMPTY_URL_HINT)
            return
        }
        val appCtx = context.applicationContext ?: context
        val main = Handler(Looper.getMainLooper())
        Thread {
            val msg = runCatching {
                val body = EchoRepo.get(appCtx).exportJson().toRequestBody(jsonMediaType)
                val request = Request.Builder()
                    .url(base + BACKUP_PATH)
                    .put(body)
                    .build()
                client.newCall(request).execute().use { resp ->
                    if (resp.isSuccessful) "已备份" else "备份失败：HTTP " + resp.code
                }
            }.getOrElse { "备份失败：" + (it.message ?: it.javaClass.simpleName) }
            main.post { runCatching { onResult(msg) } }
        }.start()
    }

    /** 从云端取回配置并导入；[onResult] 在主线程回调（"已恢复" / "恢复失败：..."）。 */
    fun restore(context: Context, url: String, onResult: (String) -> Unit) {
        val base = url.trim().trimEnd('/')
        if (base.isEmpty()) {
            onResult(EMPTY_URL_HINT)
            return
        }
        val appCtx = context.applicationContext ?: context
        val main = Handler(Looper.getMainLooper())
        Thread {
            val msg = runCatching {
                val request = Request.Builder()
                    .url(base + BACKUP_PATH)
                    .get()
                    .build()
                client.newCall(request).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        "恢复失败：HTTP " + resp.code
                    } else {
                        val body = resp.body?.string().orEmpty()
                        when {
                            body.isBlank() -> "恢复失败：备份内容为空"
                            EchoRepo.get(appCtx).importJson(body) -> "已恢复"
                            else -> "恢复失败：配置 JSON 无效"
                        }
                    }
                }
            }.getOrElse { "恢复失败：" + (it.message ?: it.javaClass.simpleName) }
            main.post { runCatching { onResult(msg) } }
        }.start()
    }
}
