package dev.echoreply.hook.api

import android.content.Context
import android.net.Uri
import dev.echoreply.core.config.ConfigCodec
import dev.echoreply.core.config.ConfigKeys
import dev.echoreply.core.config.EchoConfig
import java.io.File

/**
 * 宿主进程读取配置：
 * 1) 先问 App 的 ContentProvider（content://dev.echoreply.config/active）
 * 2) 失败则读宿主自己 external files 目录下的缓存文件（App 若有 root 推送）
 * 3) 都失败用上次缓存 / 默认配置
 * 结果缓存 20 秒，避免频繁跨进程调用。
 */
object ConfigReader {

    private const val TTL_MS = 20_000L

    @Volatile
    private var cached: EchoConfig? = null

    @Volatile
    private var cachedAt: Long = 0L

    fun read(context: Context, force: Boolean = false): EchoConfig {
        val now = System.currentTimeMillis()
        val old = cached
        if (!force && old != null && now - cachedAt < TTL_MS) return old
        val fresh = readProvider(context) ?: readFile(context) ?: old ?: EchoConfig()
        cached = fresh
        cachedAt = now
        return fresh
    }

    fun invalidate() {
        cachedAt = 0L
    }

    /** 后台线程预热缓存：避免主线程同步跨进程 query 卡顿（结果写回同一份缓存）。 */
    fun warmUp(context: Context) {
        val now = System.currentTimeMillis()
        val old = cached
        if (old != null && now - cachedAt < TTL_MS) return
        Thread { runCatching { read(context, force = true) } }.apply {
            isDaemon = true
            name = "echoreply-cfg-warmup"
        }.start()
    }

    private fun readProvider(context: Context): EchoConfig? = runCatching {
        val uri = Uri.parse("content://${ConfigKeys.AUTHORITY}/${ConfigKeys.CONFIG_QUERY}")
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) ConfigCodec.decode(cursor.getString(0)) else null
        }
    }.getOrNull()

    private fun readFile(context: Context): EchoConfig? = runCatching {
        val dir = context.getExternalFilesDir(null) ?: return@runCatching null
        val file = File(dir, ConfigKeys.CACHE_FILE)
        if (!file.isFile) null else ConfigCodec.decode(file.readText())
    }.getOrNull()
}
