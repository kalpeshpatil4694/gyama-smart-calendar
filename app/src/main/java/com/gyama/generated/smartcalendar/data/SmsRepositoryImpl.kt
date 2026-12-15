package com.gyama.generated.smartcalendar.data

import android.content.Context
import android.content.pm.PackageManager
import android.provider.Telephony
import androidx.core.content.ContextCompat
import com.gyama.generated.smartcalendar.model.Message
import com.gyama.generated.smartcalendar.model.SourceType

/**
 * Reads recent SMS from the system SMS provider.
 * Requires READ_SMS permission; returns empty list (never throws) when denied.
 * Message bodies are never logged.
 */
class SmsRepositoryImpl(private val context: Context) {

    fun hasPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, android.Manifest.permission.READ_SMS) ==
            PackageManager.PERMISSION_GRANTED

    fun fetchRecent(limit: Int = 50, sinceEpochMs: Long = 0L): List<Message> {
        if (!hasPermission()) return emptyList()
        val out = mutableListOf<Message>()
        try {
            val projection = arrayOf(
                Telephony.Sms._ID,
                Telephony.Sms.ADDRESS,
                Telephony.Sms.BODY,
                Telephony.Sms.DATE,
                Telephony.Sms.THREAD_ID
            )
            val selection = if (sinceEpochMs > 0L) "${Telephony.Sms.DATE} > ?" else null
            val args = if (sinceEpochMs > 0L) arrayOf(sinceEpochMs.toString()) else null
            val sort = "${Telephony.Sms.DATE} DESC"
            context.contentResolver.query(
                Telephony.Sms.CONTENT_URI, projection, selection, args, sort
            )?.use { cursor ->
                var count = 0
                while (cursor.moveToNext() && count < limit) {
                    val body = cursor.getString(2) ?: continue
                    if (body.isBlank()) continue
                    out.add(
                        Message(
                            id = "sms-${cursor.getLong(0)}",
                            source = SourceType.SMS,
                            sender = cursor.getString(1),
                            subject = null,
                            body = body.take(10000),
                            receivedAtEpochMs = cursor.getLong(3),
                            threadId = cursor.getLong(4).toString()
                        )
                    )
                    count++
                }
            }
        } catch (e: SecurityException) {
            return emptyList()
        } catch (e: Exception) {
            return out
        }
        return out
    }
}
