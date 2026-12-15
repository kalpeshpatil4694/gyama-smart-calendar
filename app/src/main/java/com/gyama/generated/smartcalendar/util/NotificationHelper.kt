package com.gyama.generated.smartcalendar.util

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.gyama.generated.smartcalendar.MainActivity

/** Posts a local summary notification when new events are detected. Never includes message bodies. */
object NotificationHelper {
    private const val CHANNEL_ID = "smart_calendar_detections"
    private const val NOTIFICATION_ID = 1001

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Detected events",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Summaries of events detected from your messages"
        }
        manager.createNotificationChannel(channel)
    }

    fun notifyDetected(context: Context, count: Int, firstTitle: String?) {
        if (count <= 0) return
        if (!PermissionHelper.hasNotifications(context)) return
        ensureChannel(context)
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val title = if (count == 1) "1 new event detected" else "$count new events detected"
        val text = firstTitle?.takeIf { it.isNotBlank() } ?: "Open Smart Calendar to review them."
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
        } catch (e: SecurityException) {
            // Notification permission denied — in-app review still works.
        }
    }
}
