package com.gyama.generated.smartcalendar.data

import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.CalendarContract
import androidx.core.content.ContextCompat
import com.gyama.generated.smartcalendar.model.AppError
import com.gyama.generated.smartcalendar.model.AppResult
import com.gyama.generated.smartcalendar.model.DetectedEvent

/**
 * Writes approved events into the device calendar via CalendarContract.
 * Never throws for permission problems — returns a safe [AppResult.Failure].
 */
class CalendarRepository(private val context: Context) {

    fun hasCalendarPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, android.Manifest.permission.WRITE_CALENDAR) ==
            PackageManager.PERMISSION_GRANTED

    fun hasReadPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, android.Manifest.permission.READ_CALENDAR) ==
            PackageManager.PERMISSION_GRANTED

    /** Returns the id of the first visible (primary) calendar, or null. */
    fun primaryCalendarId(): Long? {
        if (!hasReadPermission() && !hasCalendarPermission()) return null
        return try {
            val projection = arrayOf(CalendarContract.Calendars._ID)
            val uri = CalendarContract.Calendars.CONTENT_URI.buildUpon()
                .appendQueryParameter(CalendarContract.CALLER_IS_SYNCADAPTER, "true")
                .build()
            context.contentResolver.query(uri, projection, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getLong(0) else null
            }
        } catch (e: SecurityException) {
            null
        } catch (e: Exception) {
            null
        }
    }

    fun insertEvent(event: DetectedEvent): AppResult<Long> {
        if (!hasCalendarPermission()) {
            return AppResult.Failure(AppError.PermissionDenied("WRITE_CALENDAR"))
        }
        val calendarId = primaryCalendarId()
            ?: return AppResult.Failure(AppError.NoCalendarFound())
        return try {
            val values = ContentValues().apply {
                put(CalendarContract.Events.CALENDAR_ID, calendarId)
                put(CalendarContract.Events.TITLE, event.title)
                put(CalendarContract.Events.DTSTART, event.startEpochMs)
                put(CalendarContract.Events.DTEND, event.endEpochMs)
                put(CalendarContract.Events.EVENT_TIMEZONE, java.util.TimeZone.getDefault().id)
                put(CalendarContract.Events.DESCRIPTION, event.notes ?: "")
                put(CalendarContract.Events.EVENT_LOCATION, event.location ?: "")
                put(CalendarContract.Events.HAS_ALARM, 1)
            }
            val uri: Uri? = context.contentResolver.insert(CalendarContract.Events.CONTENT_URI, values)
            val id = uri?.lastPathSegment?.toLongOrNull()
            if (id != null) {
                AppResult.Success(id)
            } else {
                AppResult.Failure(AppError.NoCalendarFound("Calendar rejected the event"))
            }
        } catch (e: SecurityException) {
            AppResult.Failure(AppError.PermissionDenied("WRITE_CALENDAR"))
        } catch (e: Exception) {
            AppResult.Failure(AppError.Unknown("Could not create the calendar event"))
        }
    }
}
