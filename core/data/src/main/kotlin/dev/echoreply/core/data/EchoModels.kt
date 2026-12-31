package dev.echoreply.core.data

import kotlinx.serialization.Serializable

@Serializable
data class MemoryFact(
    val contactId: String,
    val text: String,
    val updatedAt: Long = 0L,
)

@Serializable
data class StyleSample(
    val text: String,
    val at: Long = 0L,
)

@Serializable
data class RecallRecord(
    val contactId: String,
    val sender: String,
    val text: String,
    val at: Long = 0L,
)

@Serializable
data class ReplyRecord(
    val contactId: String,
    val incoming: String,
    val candidates: List<String>,
    val at: Long = 0L,
)
