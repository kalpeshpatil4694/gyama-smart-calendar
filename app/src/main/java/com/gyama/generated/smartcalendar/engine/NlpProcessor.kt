package com.gyama.generated.smartcalendar.engine

import com.gyama.generated.smartcalendar.model.DetectedEvent
import com.gyama.generated.smartcalendar.model.Message
import com.gyama.generated.smartcalendar.model.SourceType
import com.gyama.generated.smartcalendar.model.UserPreferences
import java.time.Clock
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import java.util.Locale
import java.util.UUID

/**
 * On-device, rule-based natural-language extractor.
 *
 * This is the lightweight local replacement for a cloud/TFLite model:
 * it runs entirely on the device (privacy requirement), is deterministic,
 * and is unit-testable on the JVM. It detects:
 *  - dates: ISO, dd/MM/yyyy, "12 Jan 2026", "January 12", tomorrow/today,
 *    weekday names ("next Monday", "on Friday"), "in 3 days"
 *  - times: "3pm", "3:30 pm", "15:00", noon/midnight, ranges "3 to 4pm"
 *  - action verbs: meeting, call, deadline, appointment, interview, exam...
 *  - locations: "at Room 204", "in Office", Zoom / Google Meet / Teams
 *
 * Message bodies are never logged.
 */
class NlpProcessor(
    private val zoneId: ZoneId = ZoneId.systemDefault(),
    private val clock: Clock = Clock.system(zoneId)
) {

    private val actionVerbs = listOf(
        "meeting", "meet", "call", "deadline", "appointment", "interview",
        "exam", "test", "class", "lecture", "flight", "submit", "submission",
        "pay", "payment", "visit", "doctor", "dentist", "reminder", "task",
        "assignment", "project", "presentation", "conference", "workshop",
        "training", "review", "deadline", "due", "book", "reserve", "pickup",
        "delivery", "event", "party", "wedding", "birthday", "trip", "travel"
    )

    private val monthNames = mapOf(
        "jan" to 1, "january" to 1, "feb" to 2, "february" to 2,
        "mar" to 3, "march" to 3, "apr" to 4, "april" to 4,
        "may" to 5, "jun" to 6, "june" to 6, "jul" to 7, "july" to 7,
        "aug" to 8, "august" to 8, "sep" to 9, "sept" to 9, "september" to 9,
        "oct" to 10, "october" to 10, "nov" to 11, "november" to 11,
        "dec" to 12, "december" to 12
    )

    private val weekdayNames = mapOf(
        "monday" to DayOfWeek.MONDAY, "tuesday" to DayOfWeek.TUESDAY,
        "wednesday" to DayOfWeek.WEDNESDAY, "thursday" to DayOfWeek.THURSDAY,
        "friday" to DayOfWeek.FRIDAY, "saturday" to DayOfWeek.SATURDAY,
        "sunday" to DayOfWeek.SUNDAY
    )

    fun process(message: Message): DetectedEvent? {
        val text = message.body.trim()
        if (text.isBlank()) return null
        val subject = message.subject?.trim().orEmpty()
        val combined = if (subject.isNotBlank()) "$subject. $text" else text
        return extract(combined, message.source, message.id, message.receivedAtEpochMs)
    }

    fun processText(
        text: String,
        source: SourceType,
        sourceMessageId: String? = null,
        receivedAtEpochMs: Long = clock.millis()
    ): DetectedEvent? {
        if (text.isBlank()) return null
        val id = sourceMessageId ?: "manual-${receivedAtEpochMs}-${text.hashCode()}"
        return extract(text.trim(), source, id, receivedAtEpochMs)
    }

    fun processAll(messages: List<Message>, prefs: UserPreferences): List<DetectedEvent> {
        val out = mutableListOf<DetectedEvent>()
        val seen = mutableSetOf<String>()
        for (m in messages) {
            if (!prefs.isEnabled(m.source)) continue
            val e = process(m) ?: continue
            if (e.confidence < prefs.confidenceThreshold) continue
            if (!seen.add(e.fingerprint)) continue
            out.add(e)
        }
        return out
    }

    private fun extract(
        rawText: String,
        source: SourceType,
        sourceMessageId: String,
        receivedAtEpochMs: Long
    ): DetectedEvent? {
        val now = LocalDateTime.now(clock)
        val lower = rawText.lowercase(Locale.ROOT)

        val foundVerb = actionVerbs.firstOrNull { v ->
            Regex("\\b${Regex.escape(v)}\\b").containsMatchIn(lower)
        }
        val date = findDate(lower, now.toLocalDate())
        val times = findTimes(lower)
        val startTimeOfDay = times.firstOrNull()
        val endTimeOfDay = times.getOrNull(1)

        if (date == null && startTimeOfDay == null) return null
        if (foundVerb == null && date == null) return null

        var resolvedDate = date ?: now.toLocalDate()
        val resolvedTime = startTimeOfDay ?: LocalTime.of(9, 0)
        var start = LocalDateTime.of(resolvedDate, resolvedTime)
        // Time-only messages referring to a time already past today mean tomorrow.
        if (date == null && !start.isAfter(now)) {
            resolvedDate = resolvedDate.plusDays(1)
            start = LocalDateTime.of(resolvedDate, resolvedTime)
        }

        var end = when {
            endTimeOfDay != null && LocalDateTime.of(resolvedDate, endTimeOfDay).isAfter(start) ->
                LocalDateTime.of(resolvedDate, endTimeOfDay)
            foundVerb == "call" -> start.plusMinutes(30)
            else -> start.plusHours(1)
        }
        if (!end.isAfter(start)) end = start.plusHours(1)

        val location = findLocation(rawText)
        val title = buildTitle(rawText, foundVerb, date, times)

        var confidence = 0.30f
        if (foundVerb != null) confidence += 0.25f
        if (date != null) confidence += 0.25f
        if (startTimeOfDay != null) confidence += 0.15f
        if (location != null) confidence += 0.05f
        if (confidence > 0.98f) confidence = 0.98f
        if (confidence < 0.35f) return null

        val startMs = start.atZone(zoneId).toInstant().toEpochMilli()
        val endMs = end.atZone(zoneId).toInstant().toEpochMilli()
        val fingerprint = fingerprint(title, startMs, sourceMessageId)

        val notes = buildString {
            append("Detected from ${sourceLabel(source)}")
            if (sourceMessageId.isNotBlank()) append(" (ref: $sourceMessageId)")
            append("\n\n")
            append(rawText.take(2000))
        }

        return DetectedEvent(
            id = UUID.randomUUID().toString(),
            title = title,
            startEpochMs = startMs,
            endEpochMs = endMs,
            location = location,
            notes = notes,
            confidence = confidence,
            source = source,
            sourceMessageId = sourceMessageId,
            fingerprint = fingerprint,
            detectedAtEpochMs = receivedAtEpochMs
        )
    }

    private fun fingerprint(title: String, startMs: Long, sourceMessageId: String): String {
        val raw = "${title.lowercase(Locale.ROOT).trim()}|$startMs|$sourceMessageId"
        return raw.hashCode().toString(16) + "-" + raw.length.toString(16)
    }

    fun sourceLabel(source: SourceType): String = when (source) {
        SourceType.EMAIL -> "Email"
        SourceType.SMS -> "SMS"
        SourceType.WHATSAPP -> "WhatsApp"
        SourceType.OTHER_APP -> "Other app"
        SourceType.MANUAL -> "Manual entry"
    }

    private fun findDate(lower: String, today: LocalDate): LocalDate? {
        // ISO yyyy-MM-dd
        Regex("""\b(\d{4})-(\d{1,2})-(\d{1,2})\b""").find(lower)?.let { m ->
            val y = m.groupValues[1].toInt(); val mo = m.groupValues[2].toInt(); val d = m.groupValues[3].toInt()
            safeDate(y, mo, d)?.let { return it }
        }
        // dd/MM/yyyy or dd-MM-yyyy (day first; swap if first > 12 handled naturally)
        Regex("""\b(\d{1,2})[/.\-](\d{1,2})[/.\-](\d{4})\b""").find(lower)?.let { m ->
            var a = m.groupValues[1].toInt(); var b = m.groupValues[2].toInt()
            val y = m.groupValues[3].toInt()
            if (a > 12 && b <= 12) { /* day first, keep */ }
            else if (b > 12 && a <= 12) { val t = a; a = b; b = t }
            safeDate(y, b, a)?.let { return it }
        }
        // "12 January 2026" / "12 Jan"
        Regex("""\b(\d{1,2})\s+([a-z]{3,9})\.?(?:\s+(\d{4}))?\b""").find(lower)?.let { m ->
            val mon = monthNames[m.groupValues[2]]
            if (mon != null) {
                val d = m.groupValues[1].toInt()
                val y = m.groupValues[3].toIntOrNull() ?: today.year
                safeDate(y, mon, d)?.let { return it }
            }
        }
        // "January 12, 2026" / "Jan 12"
        Regex("""\b([a-z]{3,9})\.?\s+(\d{1,2})(?:st|nd|rd|th)?(?:,?\s+(\d{4}))?\b""").find(lower)?.let { m ->
            val mon = monthNames[m.groupValues[1]]
            if (mon != null) {
                val d = m.groupValues[2].toInt()
                val y = m.groupValues[3].toIntOrNull() ?: today.year
                safeDate(y, mon, d)?.let { return it }
            }
        }
        // relative words
        when {
            Regex("""\btomorrow\b""").containsMatchIn(lower) -> return today.plusDays(1)
            Regex("""\btonight\b""").containsMatchIn(lower) -> return today
            Regex("""\btoday\b""").containsMatchIn(lower) -> return today
        }
        // "in 3 days"
        Regex("""\bin\s+(\d{1,2})\s+days?\b""").find(lower)?.let { m ->
            val n = m.groupValues[1].toIntOrNull()
            if (n != null && n in 0..60) return today.plusDays(n.toLong())
        }
        // weekday names
        for ((name, dow) in weekdayNames) {
            if (Regex("""\b$name\b""").containsMatchIn(lower)) {
                val isNext = Regex("""\bnext\s+$name\b""").containsMatchIn(lower)
                var d = today.with(TemporalAdjusters.nextOrSame(dow))
                if (isNext && d == today) d = d.plusWeeks(1)
                if (isNext && d.isBefore(today.plusDays(1))) d = d.plusWeeks(1)
                return d
            }
        }
        return null
    }

    private fun safeDate(y: Int, m: Int, d: Int): LocalDate? {
        if (y !in 2000..2100 || m !in 1..12 || d !in 1..31) return null
        return try { LocalDate.of(y, m, d) } catch (e: Exception) { null }
    }

    private fun findTimes(lower: String): List<LocalTime> {
        val results = mutableListOf<LocalTime>()
        // 3pm / 3:30 pm
        for (m in Regex("""\b(\d{1,2})(?::(\d{2}))?\s*(am|pm)\b""").findAll(lower)) {
            var h = m.groupValues[1].toInt()
            val min = m.groupValues[2].toIntOrNull() ?: 0
            val ap = m.groupValues[3]
            if (h !in 1..12 || min !in 0..59) continue
            if (ap == "pm" && h != 12) h += 12
            if (ap == "am" && h == 12) h = 0
            results.add(LocalTime.of(h, min))
        }
        if (results.isNotEmpty()) return results.distinct()
        // 15:00 / 9:30 (24h) — require colon to avoid matching dates
        for (m in Regex("""\b(\d{1,2}):(\d{2})\b""").findAll(lower)) {
            val h = m.groupValues[1].toInt(); val min = m.groupValues[2].toInt()
            if (h in 0..23 && min in 0..59) results.add(LocalTime.of(h, min))
        }
        if (results.isNotEmpty()) return results.distinct()
        if (Regex("""\bnoon\b""").containsMatchIn(lower)) results.add(LocalTime.of(12, 0))
        if (Regex("""\bmidnight\b""").containsMatchIn(lower)) results.add(LocalTime.of(0, 0))
        return results.distinct()
    }

    private fun findLocation(raw: String): String? {
        val known = listOf("Zoom", "Google Meet", "Microsoft Teams", "Google Classroom")
        for (k in known) if (raw.contains(k, ignoreCase = true)) return k
        Regex("""\bRoom\s+[A-Za-z0-9\-]{1,10}\b""").find(raw)?.let { return it.value }
        // "at <Capitalised place>" / "in <Capitalised place>"
        Regex("""\b(?:at|in|on)\s+([A-Z][A-Za-z0-9&'\- ]{2,40})""").find(raw)?.let { m ->
            var loc = m.groupValues[1].trim()
            // Cut at sentence punctuation / time words
            loc = loc.split(Regex("""[.,;!?\n]|\s+on\s+|\s+at\s+\d|\s+tomorrow|\s+today""")).first().trim()
            val stopWords = listOf("the", "a ", "an ")
            if (loc.length >= 3 && loc.lowercase(Locale.ROOT) !in stopWords) {
                // Avoid capturing weekday/month names as places
                val firstWord = loc.split(" ").first().lowercase(Locale.ROOT)
                if (firstWord !in weekdayNames.keys && firstWord !in monthNames.keys) {
                    return loc.take(80)
                }
            }
        }
        return null
    }

    private fun buildTitle(raw: String, verb: String?, date: LocalDate?, times: List<LocalTime>): String {
        // Prefer the sentence containing the action verb.
        val sentences = raw.split(Regex("""(?<=[.!?])\s+|\n+""")).map { it.trim() }.filter { it.isNotBlank() }
        var candidate = sentences.firstOrNull { s ->
            verb != null && s.lowercase(Locale.ROOT).contains(verb)
        } ?: sentences.firstOrNull() ?: raw.trim()

        // Strip common filler + date/time fragments for a cleaner title.
        var t = candidate
        t = t.replace(Regex("""\b(please|kindly|remember to|don't forget to|dont forget to)\b""", RegexOption.IGNORE_CASE), "")
        t = t.replace(Regex("""\b(\d{4}-\d{1,2}-\d{1,2}|\d{1,2}[/.\-]\d{1,2}[/.\-]\d{4})\b"""), "")
        t = t.replace(Regex("""\b(\d{1,2})(?::(\d{2}))?\s*(am|pm)\b""", RegexOption.IGNORE_CASE), "")
        t = t.replace(Regex("""\b(\d{1,2}):(\d{2})\b"""), "")
        t = t.replace(Regex("""\b(tomorrow|today|tonight|next|on|at)\b""", RegexOption.IGNORE_CASE), " ")
        t = t.replace(Regex("""\s+"""), " ").trim().trim('.', ',', '-', ':', ' ')
        if (t.length < 4) {
            t = verb?.replaceFirstChar { it.uppercase(Locale.ROOT) } ?: "Reminder"
            if (date != null) {
                val fmt = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH)
                t = "$t on ${date.format(fmt)}"
            }
            return t.take(80)
        }
        if (t.length > 80) t = t.take(80).trim()
        return t.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.ROOT) else it.toString() }
    }
}
