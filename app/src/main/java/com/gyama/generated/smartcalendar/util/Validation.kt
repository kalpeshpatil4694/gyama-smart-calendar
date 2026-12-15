package com.gyama.generated.smartcalendar.util

import com.gyama.generated.smartcalendar.model.DetectedEvent
import java.time.Instant
import java.time.ZoneId

/** Hard limits from the security policy contract. */
object SecurityLimits {
    const val MAX_MESSAGE_CHARS = 10000
    const val MAX_TITLE_CHARS = 200
    const val MAX_LOCATION_CHARS = 200
    const val MAX_NOTES_CHARS = 2000
    const val MIN_YEAR = 2000
    const val MAX_YEAR = 2100
    const val MAX_DURATION_DAYS = 31L
}

/** Deliberately has NO sms/contacts/accessibility fields. */
data class PermissionStatus(
    val calendarRead: Boolean,
    val calendarWrite: Boolean,
    val notifications: Boolean,
    val notificationListenerEnabled: Boolean
)

object InputValidator {

    fun sanitizeTitle(raw: String?): String {
        val cleaned = raw?.replace(Regex("\\s+"), " ")?.trim().orEmpty()
        if (cleaned.isBlank()) return "Untitled event"
        return cleaned.take(SecurityLimits.MAX_TITLE_CHARS)
    }

    fun sanitizeFreeText(raw: String?, max: Int): String {
        val cleaned = raw?.trim().orEmpty()
        return cleaned.take(max)
    }

    fun validateEvent(e: DetectedEvent): Result<DetectedEvent> {
        val title = sanitizeTitle(e.title)
        val location = sanitizeFreeText(e.location, SecurityLimits.MAX_LOCATION_CHARS).ifBlank { null }
        val notes = sanitizeFreeText(e.notes, SecurityLimits.MAX_NOTES_CHARS).ifBlank { null }

        if (e.endEpochMs <= e.startEpochMs) {
            return Result.failure(IllegalArgumentException("Event end must be after start"))
        }
        val zone = ZoneId.systemDefault()
        val startYear = Instant.ofEpochMilli(e.startEpochMs).atZone(zone).year
        val endYear = Instant.ofEpochMilli(e.endEpochMs).atZone(zone).year
        if (startYear !in SecurityLimits.MIN_YEAR..SecurityLimits.MAX_YEAR ||
            endYear !in SecurityLimits.MIN_YEAR..SecurityLimits.MAX_YEAR
        ) {
            return Result.failure(IllegalArgumentException("Event date is out of the supported range"))
        }
        val durationDays = (e.endEpochMs - e.startEpochMs) / 86_400_000L
        if (durationDays > SecurityLimits.MAX_DURATION_DAYS) {
            return Result.failure(IllegalArgumentException("Event duration is too long"))
        }
        val sanitized = e.copy(title = title, location = location, notes = notes)
        return Result.success(sanitized)
    }
}
