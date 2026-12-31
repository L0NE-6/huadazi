package dev.echoreply.core.data

import android.content.Context
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * 本地数据存储（M1：JSON 文件；后续可平滑替换为 Room）。
 * 全部数据只存在私有目录，不上传。
 * 主构造传目录（便于单元测试），Android 侧用 Context 构造。
 */
class EchoStore(private val dir: File) {

    constructor(context: Context) : this(File(context.filesDir, "echoreply"))

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    private val memoryFile = File(dir, "memory.json")
    private val styleFile = File(dir, "style.json")
    private val recallFile = File(dir, "recall.json")
    private val historyFile = File(dir, "history.json")
    private val usageFile = File(dir, "usage.json")

    init {
        runCatching { dir.mkdirs() }
    }

    @Synchronized
    fun memories(contactId: String): List<MemoryFact> =
        readList<MemoryFact>(memoryFile).filter { it.contactId == contactId }

    @Synchronized
    fun addMemory(contactId: String, text: String) {
        if (text.isBlank()) return
        val list = readList<MemoryFact>(memoryFile).toMutableList()
        list.add(MemoryFact(contactId, text.trim(), System.currentTimeMillis()))
        writeList(memoryFile, list.takeLast(500))
    }

    @Synchronized
    fun styleSamples(): List<StyleSample> = readList<StyleSample>(styleFile)

    @Synchronized
    fun addStyleSample(text: String) {
        if (text.isBlank()) return
        val list = readList<StyleSample>(styleFile).toMutableList()
        list.add(StyleSample(text.trim().take(200), System.currentTimeMillis()))
        writeList(styleFile, list.takeLast(300))
    }

    @Synchronized
    fun recallRecords(): List<RecallRecord> = readList<RecallRecord>(recallFile)

    @Synchronized
    fun addRecall(record: RecallRecord) {
        val list = readList<RecallRecord>(recallFile).toMutableList()
        list.add(record)
        writeList(recallFile, list.takeLast(500))
    }

    @Synchronized
    fun replyHistory(): List<ReplyRecord> = readList<ReplyRecord>(historyFile)

    @Synchronized
    fun addReplyRecord(record: ReplyRecord) {
        val list = readList<ReplyRecord>(historyFile).toMutableList()
        list.add(record)
        writeList(historyFile, list.takeLast(200))
    }

    /** 用量统计：当天生成次数 +1；只保留最近 [USAGE_KEEP_DAYS] 天（含当天）。 */
    @Synchronized
    fun addUsage(now: Long = System.currentTimeMillis()) {
        val today = dateOf(now)
        val key = today.toString()
        val map = readUsage().toMutableMap()
        map[key] = (map[key] ?: 0) + 1
        val cutoff = today.minusDays(USAGE_KEEP_DAYS - 1L)
        map.keys.removeAll { k ->
            val d = runCatching { LocalDate.parse(k) }.getOrNull()
            d == null || d.isBefore(cutoff)
        }
        writeUsage(map)
    }

    /** 当天（[now] 所在本地日期）的生成次数；没有记录返回 0。 */
    @Synchronized
    fun usageToday(now: Long = System.currentTimeMillis()): Int =
        readUsage()[dateOf(now).toString()] ?: 0

    /** 清空全部本地数据文件（记忆 / 风格 / 撤回 / 历史 / 用量）。 */
    @Synchronized
    fun clearAll() {
        runCatching {
            listOf(memoryFile, styleFile, recallFile, historyFile, usageFile).forEach { it.delete() }
        }
    }

    private fun dateOf(now: Long): LocalDate =
        Instant.ofEpochMilli(now).atZone(ZoneId.systemDefault()).toLocalDate()

    private fun readUsage(): Map<String, Int> {
        if (!usageFile.isFile) return emptyMap()
        return runCatching {
            json.decodeFromString<Map<String, Int>>(usageFile.readText())
        }.getOrDefault(emptyMap())
    }

    private fun writeUsage(map: Map<String, Int>) {
        runCatching {
            dir.mkdirs()
            usageFile.writeText(json.encodeToString(map))
        }
    }

    private inline fun <reified T> readList(file: File): List<T> {
        if (!file.isFile) return emptyList()
        return runCatching { json.decodeFromString<List<T>>(file.readText()) }.getOrDefault(emptyList())
    }

    private inline fun <reified T> writeList(file: File, list: List<T>) {
        runCatching {
            dir.mkdirs()
            file.writeText(json.encodeToString(list))
        }
    }

    companion object {
        /** 用量统计保留天数（含当天）。 */
        private const val USAGE_KEEP_DAYS = 30L
    }
}
