package com.gyama.generated.smartcalendar.service

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.gyama.generated.smartcalendar.data.NotificationMessageStore
import com.gyama.generated.smartcalendar.model.Message
import com.gyama.generated.smartcalendar.model.SourceType

/**
 * Captures notification text from WhatsApp, Gmail and other messaging apps
 * (the supported, permission-based way to read those apps — no Accessibility
 * scraping). Messages are queued locally and scanned on the next in-app scan.
 * Bodies are never logged.
 */
class SmartNotificationListenerService : NotificationListenerService() {

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        try {
            val pkg = sbn.packageName ?: return
            if (pkg == packageName) return
            val extras = sbn.notification?.extras ?: return
            val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
            val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()
            val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()?.trim().orEmpty()
            val subText = extras.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString()?.trim().orEmpty()
            val body = listOf(bigText, text, subText).firstOrNull { it.isNotBlank() } ?: return
            if (body.length < 4) return

            val source = sourceForPackage(pkg)
            val id = "notif-$pkg-${sbn.id}-${sbn.postTime}-${body.hashCode()}"
            NotificationMessageStore.enqueue(
                applicationContext,
                Message(
                    id = id,
                    source = source,
                    sender = title.ifBlank { null },
                    subject = title.ifBlank { null },
                    body = body.take(10000),
                    receivedAtEpochMs = sbn.postTime,
                    threadId = pkg
                )
            )
        } catch (e: Exception) {
            // Never crash the listener service.
        }
    }

    private fun sourceForPackage(pkg: String): SourceType = when (pkg) {
        "com.whatsapp", "com.whatsapp.w4b" -> SourceType.WHATSAPP
        "com.google.android.gm", "com.microsoft.office.outlook",
        "com.android.email", "com.yahoo.mobile.client.android.mail" -> SourceType.EMAIL
        "com.google.android.apps.messaging", "com.android.mms" -> SourceType.SMS
        else -> SourceType.OTHER_APP
    }
}
