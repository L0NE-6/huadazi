package dev.echoreply.core.config

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

object ConfigCodec {
    val json: Json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = true
    }

    fun encode(config: EchoConfig): String = json.encodeToString(config)

    fun decode(text: String?): EchoConfig {
        if (text.isNullOrBlank()) return EchoConfig()
        return runCatching { json.decodeFromString<EchoConfig>(text) }.getOrDefault(EchoConfig())
    }
}
