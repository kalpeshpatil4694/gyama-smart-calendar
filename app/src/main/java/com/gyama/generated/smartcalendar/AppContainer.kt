package com.gyama.generated.smartcalendar

import android.content.Context
import com.gyama.generated.smartcalendar.data.CalendarRepository
import com.gyama.generated.smartcalendar.data.EventStore
import com.gyama.generated.smartcalendar.data.NotificationMessageStore
import com.gyama.generated.smartcalendar.data.PreferencesStore
import com.gyama.generated.smartcalendar.data.SmsRepositoryImpl
import com.gyama.generated.smartcalendar.domain.CreateEventUseCase
import com.gyama.generated.smartcalendar.domain.ScanMessagesUseCase
import com.gyama.generated.smartcalendar.engine.NlpProcessor
import com.gyama.generated.smartcalendar.model.DetectedEvent
import com.gyama.generated.smartcalendar.model.Message
import com.gyama.generated.smartcalendar.model.PendingStatus
import com.gyama.generated.smartcalendar.model.SourceType
import com.gyama.generated.smartcalendar.model.UserPreferences
import com.gyama.generated.smartcalendar.util.NotificationHelper

/**
 * Manual dependency container (no Hilt). Created once in MainActivity.
 * UI talks only to this container / controller, never constructs repositories.
 */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val nlpProcessor = NlpProcessor()
    val smsRepository = SmsRepositoryImpl(appContext)
    val calendarRepository = CalendarRepository(appContext)
    val eventStore = EventStore(appContext)
    val preferencesStore = PreferencesStore(appContext)

    val scanMessagesUseCase = ScanMessagesUseCase(appContext, smsRepository, nlpProcessor)
    val createEventUseCase = CreateEventUseCase(calendarRepository)

    fun loadPreferences(): UserPreferences = preferencesStore.load()
    fun savePreferences(prefs: UserPreferences) = preferencesStore.save(prefs)

    fun loadEvents(): List<DetectedEvent> = eventStore.loadAll()
    fun saveEvents(events: List<DetectedEvent>) = eventStore.saveAll(events)

    fun queuedNotificationCount(): Int = NotificationMessageStore.peek(appContext).size

    /**
     * Runs a full scan (SMS + queued WhatsApp/email/other-app notifications).
     * Returns the merged, de-duplicated event list and how many are new.
     */
    fun scan(prefs: UserPreferences, existing: List<DetectedEvent>): Pair<List<DetectedEvent>, Int> {
        val before = existing.map { it.fingerprint }.toSet()
        val merged = scanMessagesUseCase.scan(prefs, existing)
        val newCount = merged.count { it.fingerprint !in before }
        saveEvents(merged)
        if (newCount > 0 && prefs.notifyOnDetection) {
            val firstTitle = merged.firstOrNull { it.fingerprint !in before }?.title
            NotificationHelper.notifyDetected(appContext, newCount, firstTitle)
        }
        return merged to newCount
    }

    fun scanSingleText(text: String, source: SourceType, prefs: UserPreferences): DetectedEvent? {
        val message = Message(
            id = "manual-${System.currentTimeMillis()}",
            source = source,
            sender = null,
            subject = null,
            body = text,
            receivedAtEpochMs = System.currentTimeMillis()
        )
        val event = nlpProcessor.process(message) ?: return null
        if (!prefs.isEnabled(source) && source != SourceType.MANUAL) return event
        return event
    }

    fun approve(event: DetectedEvent): Pair<DetectedEvent, String?> {
        return when (val result = createEventUseCase.create(event)) {
            is com.gyama.generated.smartcalendar.model.AppResult.Success -> {
                val created = result.data
                created to null
            }
            is com.gyama.generated.smartcalendar.model.AppResult.Failure -> {
                event.copy(status = PendingStatus.FAILED) to result.error.safeMessage
            }
        }
    }
}
