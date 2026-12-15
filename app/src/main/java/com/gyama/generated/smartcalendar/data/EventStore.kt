package com.gyama.generated.smartcalendar.data

import android.content.Context
import com.gyama.generated.smartcalendar.model.DetectedEvent
import com.gyama.generated.smartcalendar.model.PendingStatus
import com.gyama.generated.smartcalendar.model.SourceType
import org.json.JSONArray
import org.json.JSONObject

/**
 * Local-only persistence for pending events (SharedPreferences + JSON).
 * No cloud, no logging of message bodies beyond the stored notes the user approved to keep.
 */
class EventStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("smart_calendar_events", Context.MODE_PRIVATE)

    fun loadAll(): List<DetectedEvent> {
        val raw = prefs.getString(KEY, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            val out = mutableListOf<DetectedEvent>()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                out.add(
                    DetectedEvent(
                        id = o.getString("id"),
                        title = o.getString("title"),
                        startEpochMs = o.getLong("start"),
                        endEpochMs = o.getLong("end"),
                        location = o.optString("location").ifBlank { null },
                        notes = o.optString("notes").ifBlank { null },
                        confidence = o.getDouble("confidence").toFloat(),
                        source = runCatching { SourceType.valueOf(o.getString("source")) }.getOrDefault(SourceType.OTHER_APP),
                        sourceMessageId = o.optString("sourceMessageId").ifBlank { null },
                        fingerprint = o.optString("fingerprint"),
                        status = runCatching { PendingStatus.valueOf(o.optString("status", "PENDING_REVIEW")) }.getOrDefault(PendingStatus.PENDING_REVIEW),
                        createdCalendarEventId = if (o.has("calendarId") && !o.isNull("calendarId")) o.getLong("calendarId") else null,
                        detectedAtEpochMs = o.optLong("detectedAt", o.getLong("start"))
                    )
                )
            }
            out
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun saveAll(events: List<DetectedEvent>) {
        val arr = JSONArray()
        for (e in events) {
            val o = JSONObject()
            o.put("id", e.id)
            o.put("title", e.title)
            o.put("start", e.startEpochMs)
            o.put("end", e.endEpochMs)
            o.put("location", e.location ?: "")
            o.put("notes", e.notes ?: "")
            o.put("confidence", e.confidence.toDouble())
            o.put("source", e.source.name)
            o.put("sourceMessageId", e.sourceMessageId ?: "")
            o.put("fingerprint", e.fingerprint)
            o.put("status", e.status.name)
            if (e.createdCalendarEventId != null) o.put("calendarId", e.createdCalendarEventId)
            o.put("detectedAt", e.detectedAtEpochMs)
            arr.put(o)
        }
        prefs.edit().putString(KEY, arr.toString()).apply()
    }

    companion object { private const val KEY = "events_json_v1" }
}
