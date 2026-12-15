package com.gyama.generated.smartcalendar.model

/** Where a scanned message came from. */
enum class SourceType {
    EMAIL,
    SMS,
    WHATSAPP,
    OTHER_APP,
    MANUAL
}

/**
 * A single incoming communication that may contain an actionable item.
 * Body is never logged anywhere in the app.
 */
data class Message(
    val id: String,
    val source: SourceType,
    val sender: String? = null,
    val subject: String? = null,
    val body: String,
    val receivedAtEpochMs: Long,
    val threadId: String? = null
)
