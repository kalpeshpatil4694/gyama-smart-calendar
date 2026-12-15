package com.gyama.generated.smartcalendar.model

/** Lifecycle of a detected event awaiting / having received user review. */
enum class PendingStatus {
    PENDING_REVIEW,
    APPROVED,
    CREATING,
    CREATED,
    DISMISSED,
    FAILED
}

/**
 * An event detected from a scanned message.
 * Times are epoch milliseconds (UTC instant) so the model stays
 * Android-free and unit-testable on the JVM.
 */
data class DetectedEvent(
    val id: String,
    val title: String,
    val startEpochMs: Long,
    val endEpochMs: Long,
    val location: String? = null,
    val notes: String? = null,
    val confidence: Float,
    val source: SourceType,
    val sourceMessageId: String? = null,
    val fingerprint: String,
    val status: PendingStatus = PendingStatus.PENDING_REVIEW,
    val createdCalendarEventId: Long? = null,
    val detectedAtEpochMs: Long
) {
    init {
        require(title.isNotBlank()) { "title must not be blank" }
        require(endEpochMs > startEpochMs) { "end must be after start" }
        require(confidence in 0f..1f) { "confidence must be in 0..1" }
    }

    fun withStatus(newStatus: PendingStatus, calendarId: Long? = createdCalendarEventId): DetectedEvent =
        copy(status = newStatus, createdCalendarEventId = calendarId)
}
