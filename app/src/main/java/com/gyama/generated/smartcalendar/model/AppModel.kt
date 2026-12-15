package com.gyama.generated.smartcalendar.model

data class AppFeature(
    val id: String,
    val title: String,
    val detail: String
)

data class AppModel(
    val title: String = "Smart calendar",
    val description: String = "scaning of email text massage whatsapp massage every application and create reminders events every thing",
    val activeFeatureId: String = "home",
    val features: List<AppFeature> = defaultFeatures()
) {
    fun feature(featureId: String): AppFeature? = features.firstOrNull { it.id == featureId }

    companion object {
        fun defaultFeatures(): List<AppFeature> = listOf(
            AppFeature(id = "home", title = "Home", detail = "Overview of Smart calendar"),
            AppFeature(id = "start", title = "Start", detail = "Start the main activity"),
            AppFeature(id = "history", title = "History", detail = "Recent activity and results")
        )
    }
}