package com.gyama.generated.smartcalendar.data

import android.content.Context
import com.gyama.generated.smartcalendar.model.Message
import com.gyama.generated.smartcalendar.model.SourceType
import org.json.JSONArray
import org.json.JSONObject

/**
 * Local queue for messages captured by the notification listener
 * (WhatsApp, Gmail and other apps). Drained on the next in-app scan.
 * Bodies are stored only on-device and never logged.
 */
object NotificationMessageStore {
    private const val PREFS = "smart_calendar_notif_queue"
    private const val KEY = "queued_messages_v1"
    private const val MAX_QUEUED = 100

    @Synchronized
    fun enqueue(context: Context, message: Message) {
        if (message.body.isBlank()) return
        val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val list = load(prefs)
        if (list.any { it.id == message.id }) return
        list.add(message)
        val trimmed = if (list.size > MAX_QUEUED) list.takeLast(MAX_QUEUED) else list
        save(prefs, trimmed)
    }

    @Synchronized
    fun drain(context: Context): List<Message> {
        val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val list = load(prefs)
        save(prefs, emptyList())
        return list
    }

    @Synchronized
    fun peek(context: Context): List<Message> {
        val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return load(prefs)
    }

    private fun load(prefs: android.content.SharedPreferences): MutableList<Message> {
        val raw = prefs.getString(KEY, null) ?: return mutableListOf()
        return try {
            val arr = JSONArray(raw)
            val out = mutableListOf<Message>()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                out.add(
                    Message(
                        id = o.getString("id"),
                        source = runCatching { SourceType.valueOf(o.getString("source")) }.getOrDefault(SourceType.OTHER_APP),
                        sender = o.optString("sender").ifBlank { null },
                        subject = o.optString("subject").ifBlank { null },
                        body = o.getString("body"),
                        receivedAtEpochMs = o.optLong("receivedAt", 0L),
                        threadId = o.optString("threadId").ifBlank { null }
                    )
                )
            }
            out
        } catch (e: Exception) {
            mutableListOf()
        }
    }

    private fun save(prefs: android.content.SharedPreferences, messages: List<Message>) {
        val arr = JSONArray()
        for (m in messages) {
            val o = JSONObject()
            o.put("id", m.id)
            o.put("source", m.source.name)
            o.put("sender", m.sender ?: "")
            o.put("subject", m.subject ?: "")
            o.put("body", m.body.take(10000))
            o.put("receivedAt", m.receivedAtEpochMs)
            o.put("threadId", m.threadId ?: "")
            arr.put(o)
        }
        prefs.edit().putString(KEY, arr.toString()).apply()
    }
}
