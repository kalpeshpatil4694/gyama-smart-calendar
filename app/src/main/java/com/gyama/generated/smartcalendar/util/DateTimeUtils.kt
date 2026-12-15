package com.gyama.generated.smartcalendar.util

import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object DateTimeUtils {
    private val zone: ZoneId get() = ZoneId.systemDefault()
    private val dateFmt = DateTimeFormatter.ofPattern("EEE, d MMM yyyy", Locale.ENGLISH)
    private val timeFmt = DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH)
    private val dateTimeFmt = DateTimeFormatter.ofPattern("EEE, d MMM yyyy · h:mm a", Locale.ENGLISH)
    private val editFmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm", Locale.ENGLISH)

    fun formatDate(epochMs: Long): String =
        Instant.ofEpochMilli(epochMs).atZone(zone).format(dateFmt)

    fun formatTime(epochMs: Long): String =
        Instant.ofEpochMilli(epochMs).atZone(zone).format(timeFmt)

    fun formatDateTime(epochMs: Long): String =
        Instant.ofEpochMilli(epochMs).atZone(zone).format(dateTimeFmt)

    fun formatRange(startMs: Long, endMs: Long): String {
        val s = Instant.ofEpochMilli(startMs).atZone(zone)
        val e = Instant.ofEpochMilli(endMs).atZone(zone)
        return if (s.toLocalDate() == e.toLocalDate()) {
            "${s.format(dateFmt)} · ${s.format(timeFmt)} – ${e.format(timeFmt)}"
        } else {
            "${s.format(dateTimeFmt)} – ${e.format(dateTimeFmt)}"
        }
    }

    fun toEditText(epochMs: Long): String =
        Instant.ofEpochMilli(epochMs).atZone(zone).format(editFmt)

    fun parseEditText(text: String): Long? {
        return try {
            val dt = LocalDateTime.parse(text.trim(), editFmt)
            dt.atZone(zone).toInstant().toEpochMilli()
        } catch (e: Exception) {
            null
        }
    }

    fun confidencePercent(confidence: Float): Int = (confidence * 100).toInt().coerceIn(0, 100)
}
