package com.gyama.generated.smartcalendar.data

import android.content.Context
import com.gyama.generated.smartcalendar.model.SourceType
import com.gyama.generated.smartcalendar.model.UserPreferences

/** Persists [UserPreferences] in SharedPreferences (local only, no network). */
class PreferencesStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("smart_calendar_prefs", Context.MODE_PRIVATE)

    fun load(): UserPreferences {
        val sourcesRaw = prefs.getString(KEY_SOURCES, null)
        val sources: Set<SourceType> = if (sourcesRaw == null) {
            setOf(SourceType.EMAIL, SourceType.SMS, SourceType.WHATSAPP, SourceType.OTHER_APP)
        } else {
            sourcesRaw.split(",").mapNotNull { runCatching { SourceType.valueOf(it.trim()) }.getOrNull() }.toSet()
        }
        val threshold = prefs.getFloat(KEY_THRESHOLD, 0.65f).coerceIn(0f, 1f)
        val interval = prefs.getInt(KEY_INTERVAL, 15).coerceAtLeast(15)
        return UserPreferences(
            enabledSources = sources,
            confidenceThreshold = threshold,
            autoCreateAboveThreshold = prefs.getBoolean(KEY_AUTO, false),
            scanIntervalMinutes = interval,
            notifyOnDetection = prefs.getBoolean(KEY_NOTIFY, true)
        )
    }

    fun save(p: UserPreferences) {
        prefs.edit()
            .putString(KEY_SOURCES, p.enabledSources.joinToString(",") { it.name })
            .putFloat(KEY_THRESHOLD, p.confidenceThreshold)
            .putBoolean(KEY_AUTO, p.autoCreateAboveThreshold)
            .putInt(KEY_INTERVAL, p.scanIntervalMinutes)
            .putBoolean(KEY_NOTIFY, p.notifyOnDetection)
            .apply()
    }

    private companion object {
        const val KEY_SOURCES = "enabled_sources"
        const val KEY_THRESHOLD = "confidence_threshold"
        const val KEY_AUTO = "auto_create"
        const val KEY_INTERVAL = "scan_interval"
        const val KEY_NOTIFY = "notify_on_detection"
    }
}
