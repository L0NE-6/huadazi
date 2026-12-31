package dev.echoreply.app

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import dev.echoreply.core.config.ConfigCodec
import dev.echoreply.core.config.ConfigKeys
import dev.echoreply.core.config.EchoConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.io.File

/** 配置仓库：SharedPreferences 持久化 + 兜底缓存文件（供宿主读取）。 */
class EchoRepo(context: Context) {

    private val app: Context = context.applicationContext
    private val prefs: SharedPreferences = app.getSharedPreferences(ConfigKeys.PREFS, Context.MODE_PRIVATE)
    private val _config = MutableStateFlow(load())
    val config: StateFlow<EchoConfig> = _config

    fun load(): EchoConfig = ConfigCodec.decode(prefs.getString(ConfigKeys.PREFS_CONFIG, null))

    fun update(transform: (EchoConfig) -> EchoConfig) {
        val next = transform(_config.value).copy(updatedAt = System.currentTimeMillis())
        _config.value = next
        prefs.edit().putString(ConfigKeys.PREFS_CONFIG, ConfigCodec.encode(next)).apply()
        writeCache(next)
        notifyChanged()
    }

    /** 导出当前配置 JSON（含 Key，仅在用户主动复制时离开本机）。 */
    fun exportJson(): String = ConfigCodec.encode(load())

    /**
     * 导入配置 JSON：先校验能解析为 [EchoConfig]，失败返回 false 且不改动原配置；
     * 成功则写入 prefs + 更新 StateFlow + 写缓存并广播。
     */
    fun importJson(text: String): Boolean {
        if (text.isBlank()) return false
        val parsed = runCatching {
            ConfigCodec.json.decodeFromString(EchoConfig.serializer(), text)
        }.getOrNull() ?: return false
        val next = parsed.copy(updatedAt = System.currentTimeMillis())
        _config.value = next
        prefs.edit().putString(ConfigKeys.PREFS_CONFIG, ConfigCodec.encode(next)).apply()
        writeCache(next)
        notifyChanged()
        return true
    }

    private fun notifyChanged() {
        runCatching { app.sendBroadcast(Intent(ConfigKeys.ACTION_CONFIG_CHANGED)) }
    }

    private fun writeCache(cfg: EchoConfig) {
        runCatching {
            val dir = app.getExternalFilesDir(null) ?: app.filesDir
            File(dir, ConfigKeys.CACHE_FILE).writeText(ConfigCodec.encode(cfg))
        }
    }

    companion object {
        @Volatile
        private var instance: EchoRepo? = null

        fun get(context: Context): EchoRepo = instance ?: synchronized(this) {
            instance ?: EchoRepo(context).also { instance = it }
        }
    }
}
