package dev.echoreply.app

import android.content.Context
import dev.echoreply.core.config.ConfigKeys
import android.os.Handler
import android.os.Looper
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/**
 * 更新检查：后台线程请求 GitHub Releases API，结果回调到主线程。
 * 只做只读 GET，不上传任何本地数据。
 */
object UpdateChecker {

    // 占位：发布时改成真实 GitHub 仓库
    const val REPO = "echoreply/echoreply"

    private const val TIMEOUT_SECONDS = 10L

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .readTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .writeTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .callTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .build()
    }

    /**
     * 检查更新，[onResult] 在主线程回调：
     * 有新版本 → "发现新版本 <tag>：<url>"；已是最新 → "已是最新版本（<当前版本>）"；
     * 失败 → "检查更新失败：<msg>"。
     */
    fun check(context: Context, onResult: (String) -> Unit) {
        val appCtx = context.applicationContext ?: context
        val main = Handler(Looper.getMainLooper())
        Thread {
            val msg = runCatching { fetchLatest(appCtx) }
                .getOrElse { "检查更新失败：" + (it.message ?: it.javaClass.simpleName) }
            main.post { runCatching { onResult(msg) } }
        }.start()
    }

    private fun fetchLatest(context: Context): String {
        val repo = context.getSharedPreferences(ConfigKeys.PREFS, Context.MODE_PRIVATE)
            .getString("update_repo", "").orEmpty().trim().ifEmpty { REPO }
        val current = runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "?"
        }.getOrDefault("?")
        val request = Request.Builder()
            .url("https://api.github.com/repos/$repo/releases/latest")
            .header("Accept", "application/vnd.github+json")
            .header("User-Agent", "EchoReply/$current")
            .build()
        client.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) error("HTTP " + resp.code)
            val body = resp.body?.string().orEmpty()
            val obj = JSONObject(body)
            val rawTag = obj.optString("tag_name").trim()
            val url = obj.optString("html_url").trim()
            if (rawTag.isEmpty()) error("响应缺少 tag_name")
            return if (compareVersions(rawTag.removePrefix("v"), current.removePrefix("v")) > 0) {
                "发现新版本 $rawTag：$url"
            } else {
                "已是最新版本（$current）"
            }
        }
    }

    /** 简单的点分版本号比较：忽略 "v" 前缀与非数字后缀，a > b 返回正数。 */
    private fun compareVersions(a: String, b: String): Int {
        val pa = a.split('.')
        val pb = b.split('.')
        val n = maxOf(pa.size, pb.size)
        for (i in 0 until n) {
            val x = numericPart(pa.getOrNull(i))
            val y = numericPart(pb.getOrNull(i))
            if (x != y) return x.compareTo(y)
        }
        return 0
    }

    private fun numericPart(segment: String?): Int {
        val s = segment ?: return 0
        if (s.isEmpty()) return 0
        val digits = s.takeWhile { it.isDigit() }
        return digits.toIntOrNull() ?: 0
    }
}
