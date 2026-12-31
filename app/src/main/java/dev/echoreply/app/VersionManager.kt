package dev.echoreply.app

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageInstaller
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference

/** 一个版本下载页条目：按钮文案 + 链接。 */
data class VersionLink(val label: String, val url: String)

/** 微信历史版本页与一键安装：不内置安装包，下载与安装均需用户主动触发。 */
object VersionManager {

    val wechatVersions: List<VersionLink> = listOf(
        VersionLink("微信 8.0.4x 历史版本页", "https://m.wandoujia.com/apps/596157/history_v3140"),
        VersionLink("微信 8.0.5x 历史版本页", "https://m.wandoujia.com/apps/596157/history_v3160"),
        VersionLink("微信 8.0.6x 历史版本页", "https://m.wandoujia.com/apps/596157/history_v3180"),
        VersionLink("微信全部版本（豌豆荚）", "https://m.wandoujia.com/apps/596157"),
    )

    /** 用系统浏览器打开链接；失败静默（runCatching）。 */
    fun openUrl(context: Context, url: String) {
        runCatching {
            val appCtx = context.applicationContext ?: context
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            appCtx.startActivity(intent)
        }
    }

    /**
     * 下载并尝试安装 APK：
     *  - 后台线程 OkHttp 下载 [url] 到 `cacheDir/update.apk`（连接 30s / 读取 60s，上限 300MB）；
     *  - 先走 PackageInstaller 会话安装（MODE_FULL_INSTALL，带 PendingIntent 回调，需 REQUEST_INSTALL_PACKAGES）；
     *  - 会话失败且设备有 root 时回退 `su -c pm install -r -d <path>`；
     *  - [onResult] 在主线程回调：「已开始安装」/「安装失败：<msg>」。
     */
    fun install(context: Context, url: String, onResult: (String) -> Unit) {
        val appCtx = context.applicationContext ?: context
        val main = Handler(Looper.getMainLooper())
        val target = url.trim()
        if (target.isEmpty()) {
            main.post { runCatching { onResult("安装失败：下载地址为空") } }
            return
        }
        if (!target.contains(".apk", ignoreCase = true)) {
            // 豌豆荚历史版本页是 HTML 网页，不是 APK 直链，下载下来装不上：改用浏览器打开。
            openUrl(context, target)
            main.post { runCatching { onResult("该链接是网页不是 APK 直链，已用浏览器打开；请在下方填 APK 直链") } }
            return
        }
        Thread {
            val msg = runCatching {
                val apk = download(appCtx, target)
                installApk(appCtx, apk)
            }.getOrElse { "安装失败：" + (it.message ?: it.javaClass.simpleName) }
            main.post { runCatching { onResult(msg) } }
        }.start()
    }

    /** 下载到 `cacheDir/update.apk`；非 2xx、超过 300MB 或空内容均抛错。 */
    private fun download(context: Context, url: String): File {
        val file = File(context.cacheDir, APK_NAME)
        runCatching { if (file.exists()) file.delete() }
        try {
            val request = Request.Builder().url(url).get().build()
            client.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) error("HTTP " + resp.code)
                val body = resp.body ?: error("响应为空")
                val total = body.contentLength()
                if (total > MAX_APK_BYTES) error("安装包超过 300MB")
                file.parentFile?.mkdirs()
                var written = 0L
                body.byteStream().use { input ->
                    file.outputStream().use { output ->
                        val buf = ByteArray(64 * 1024)
                        while (true) {
                            val n = input.read(buf)
                            if (n < 0) break
                            written += n
                            if (written > MAX_APK_BYTES) error("安装包超过 300MB")
                            output.write(buf, 0, n)
                        }
                        output.flush()
                    }
                }
                if (written <= 0L) error("下载内容为空")
            }
        } catch (t: Throwable) {
            runCatching { file.delete() }
            throw t
        }
        return file
    }

    /** 先 PackageInstaller 会话安装，失败且可用 root 时回退 `pm install -r -d`。 */
    private fun installApk(context: Context, apk: File): String {
        val sessionError = runCatching { installViaSession(context, apk) }
            .getOrElse { it.message ?: it.javaClass.simpleName }
        if (sessionError == null) return "已开始安装"
        EchoLog.log(context, "session install failed: $sessionError")
        if (hasRoot()) {
            val rootError = runCatching { installViaRoot(apk) }
                .getOrElse { it.message ?: it.javaClass.simpleName }
            if (rootError == null) return "已开始安装"
            return "安装失败：$rootError"
        }
        return "安装失败：$sessionError"
    }

    /** 返回 null 表示已提交安装（或已拉起系统确认界面）；否则返回失败原因。 */
    private fun installViaSession(context: Context, apk: File): String? {
        val installer = context.packageManager.packageInstaller
        val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL)
        params.setSize(apk.length())
        val sessionId = installer.createSession(params)
        val session = installer.openSession(sessionId)
        try {
            session.openWrite("base.apk", 0L, apk.length()).use { out ->
                apk.inputStream().use { input -> input.copyTo(out) }
                session.fsync(out)
            }
            val result = AtomicReference<Pair<Int, String?>>(
                PackageInstaller.STATUS_FAILURE to "安装会话无响应",
            )
            val latch = CountDownLatch(1)
            val receiver = object : BroadcastReceiver() {
                override fun onReceive(c: Context?, intent: Intent?) {
                    val status = intent?.getIntExtra(
                        PackageInstaller.EXTRA_STATUS,
                        PackageInstaller.STATUS_FAILURE,
                    ) ?: PackageInstaller.STATUS_FAILURE
                    val message = intent?.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE)
                    if (status == PackageInstaller.STATUS_PENDING_USER_ACTION) {
                        runCatching {
                            val confirm = readInstallIntent(intent)
                            if (confirm != null) {
                                confirm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                context.startActivity(confirm)
                            }
                        }
                    }
                    result.set(status to message)
                    latch.countDown()
                }
            }
            val filter = IntentFilter(ACTION_INSTALL_RESULT)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
            } else {
                context.registerReceiver(receiver, filter)
            }
            try {
                val pending = PendingIntent.getBroadcast(
                    context,
                    sessionId,
                    Intent(ACTION_INSTALL_RESULT).setPackage(context.packageName),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE,
                )
                session.commit(pending.intentSender)
                if (!latch.await(SESSION_TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
                    return "等待系统安装确认超时"
                }
                val (status, message) = result.get()
                return when (status) {
                    PackageInstaller.STATUS_SUCCESS, PackageInstaller.STATUS_PENDING_USER_ACTION -> null
                    else -> message?.takeIf { it.isNotBlank() } ?: "系统安装会话失败（status=$status）"
                }
            } finally {
                runCatching { context.unregisterReceiver(receiver) }
            }
        } finally {
            runCatching { session.close() }
        }
    }

    private fun hasRoot(): Boolean = runCatching {
        val proc = ProcessBuilder("su", "-c", "id").redirectErrorStream(true).start()
        val finished = proc.waitFor(ROOT_CHECK_TIMEOUT_SECONDS, TimeUnit.SECONDS)
        if (!finished) {
            runCatching { proc.destroy() }
            return@runCatching false
        }
        proc.exitValue() == 0
    }.getOrDefault(false)

    /** 返回 null 表示 root 安装成功；否则返回失败原因。 */
    private fun installViaRoot(apk: File): String? {
        val proc = ProcessBuilder("su", "-c", "pm install -r -d " + apk.absolutePath)
            .redirectErrorStream(true)
            .start()
        val finished = proc.waitFor(ROOT_INSTALL_TIMEOUT_SECONDS, TimeUnit.SECONDS)
        if (!finished) {
            runCatching { proc.destroy() }
            return "root 安装超时"
        }
        val output = runCatching {
            proc.inputStream.bufferedReader().use { it.readText() }.trim()
        }.getOrDefault("")
        if (proc.exitValue() == 0 && (output.contains("Success", ignoreCase = true) || output.isBlank())) {
            return null
        }
        return output.ifBlank { "root 安装失败（exit=${proc.exitValue()}）" }.take(200)
    }

    @Suppress("DEPRECATION")
    private fun readInstallIntent(intent: Intent?): Intent? {
        if (intent == null) return null
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)
        } else {
            intent.getParcelableExtra(Intent.EXTRA_INTENT)
        }
    }

    private const val APK_NAME = "update.apk"
    private const val MAX_APK_BYTES = 300L * 1024 * 1024
    private const val ACTION_INSTALL_RESULT = "dev.echoreply.app.INSTALL_RESULT"
    private const val SESSION_TIMEOUT_SECONDS = 30L
    private const val ROOT_CHECK_TIMEOUT_SECONDS = 5L
    private const val ROOT_INSTALL_TIMEOUT_SECONDS = 90L

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(60, TimeUnit.SECONDS)
            .build()
    }
}
