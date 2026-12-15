package com.gyama.generated.smartcalendar.model

/** User-controlled scanning preferences. Persisted locally only. */
data class UserPreferences(
    val enabledSources: Set<SourceType> = setOf(SourceType.EMAIL, SourceType.SMS, SourceType.WHATSAPP, SourceType.OTHER_APP),
    val confidenceThreshold: Float = 0.65f,
    val autoCreateAboveThreshold: Boolean = false,
    val scanIntervalMinutes: Int = 15,
    val notifyOnDetection: Boolean = true
) {
    init {
        require(confidenceThreshold in 0f..1f) { "confidenceThreshold must be 0..1" }
        require(scanIntervalMinutes >= 15) { "scanIntervalMinutes must be >= 15" }
    }
    fun isEnabled(source: SourceType): Boolean = enabledSources.contains(source)
}
