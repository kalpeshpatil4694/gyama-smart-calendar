package com.gyama.generated.smartcalendar.util

import android.Manifest
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.core.content.ContextCompat
import com.gyama.generated.smartcalendar.service.SmartNotificationListenerService

/** Runtime-permission and special-access helpers. All checks are safe to call anytime. */
object PermissionHelper {

    fun hasCalendarRead(context: Context): Boolean = isGranted(context, Manifest.permission.READ_CALENDAR)
    fun hasCalendarWrite(context: Context): Boolean = isGranted(context, Manifest.permission.WRITE_CALENDAR)
    fun hasSms(context: Context): Boolean = isGranted(context, Manifest.permission.READ_SMS)

    fun hasNotifications(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return isGranted(context, Manifest.permission.POST_NOTIFICATIONS)
    }

    fun isNotificationListenerEnabled(context: Context): Boolean {
        val enabled = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ENABLED_NOTIFICATION_LISTENERS
        ) ?: return false
        val component = ComponentName(context, SmartNotificationListenerService::class.java)
        return enabled.split(":").any { it == component.flattenToString() }
    }

    fun openNotificationAccessSettings(context: Context) {
        val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun calendarPermissions(): Array<String> =
        arrayOf(Manifest.permission.READ_CALENDAR, Manifest.permission.WRITE_CALENDAR)

    fun smsPermissions(): Array<String> = arrayOf(Manifest.permission.READ_SMS)

    fun notificationPermissions(): Array<String> =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            arrayOf(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            emptyArray()
        }

    private fun isGranted(context: Context, permission: String): Boolean =
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
}
