package com.gyama.generated.smartcalendar.domain

import com.gyama.generated.smartcalendar.data.NotificationMessageStore
import com.gyama.generated.smartcalendar.data.SmsRepositoryImpl
import com.gyama.generated.smartcalendar.engine.NlpProcessor
import com.gyama.generated.smartcalendar.model.DetectedEvent
import com.gyama.generated.smartcalendar.model.Message
import com.gyama.generated.smartcalendar.model.SourceType
import com.gyama.generated.smartcalendar.model.UserPreferences
import android.content.Context

/**
 * Orchestrates scanning: SMS provider + queued notification messages
 * (WhatsApp / Gmail / other apps) -> NLP -> de-duplicated pending events.
 */
class ScanMessagesUseCase(
    private val context: Context,
    private val smsRepository: SmsRepositoryImpl,
    private val nlpProcessor: NlpProcessor
) {
    fun scan(prefs: UserPreferences, existing: List<DetectedEvent>): List<DetectedEvent> {
        val messages = mutableListOf<Message>()
        if (prefs.isEnabled(SourceType.SMS)) {
            messages.addAll(smsRepository.fetchRecent(limit = 50))
        }
        // Always drain the notification queue so nothing is lost; filtering by
        // enabled source happens inside NlpProcessor.processAll.
        messages.addAll(NotificationMessageStore.drain(context))

        val detected = nlpProcessor.processAll(messages, prefs)
        val existingFingerprints = existing.map { it.fingerprint }.toSet()
        val fresh = detected.filter { it.fingerprint !in existingFingerprints }
        return (existing + fresh).sortedBy { it.startEpochMs }
    }

    fun scanText(text: String, source: SourceType, prefs: UserPreferences): DetectedEvent? {
        val event = nlpProcessor.processText(text, source) ?: return null
        if (event.confidence < prefs.confidenceThreshold) return event // still return for manual review
        return event
    }
}
