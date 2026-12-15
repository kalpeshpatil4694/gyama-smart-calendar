package com.gyama.generated.smartcalendar

import com.gyama.generated.smartcalendar.engine.NlpProcessor
import com.gyama.generated.smartcalendar.model.SourceType
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneId

class NlpProcessorTest {
    private val zone = ZoneId.of("UTC")
    private val clock = Clock.fixed(Instant.parse("2026-01-10T09:00:00Z"), zone)
    private val nlp = NlpProcessor(zone, clock)

    @Test
    fun detectsMeetingTomorrowAt3pm() {
        val e = nlp.processText("Team meeting tomorrow at 3pm in Room 204", SourceType.WHATSAPP)
        assertNotNull(e)
        assertTrue(e!!.confidence >= 0.65f)
        assertTrue(e.endEpochMs > e.startEpochMs)
    }

    @Test
    fun detectsDeadlineWithDate() {
        val e = nlp.processText("Assignment deadline on 12 January 2026 at 11:59pm", SourceType.EMAIL)
        assertNotNull(e)
    }

    @Test
    fun ignoresPlainChatWithoutDateOrTime() {
        val e = nlp.processText("Hello, how are you doing today?", SourceType.SMS)
        assertNull(e)
    }

    @Test
    fun detectsCallToday() {
        val e = nlp.processText("Please call me today at 5pm", SourceType.SMS)
        assertNotNull(e)
    }
}
