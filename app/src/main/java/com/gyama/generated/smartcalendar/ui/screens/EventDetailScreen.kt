package com.gyama.generated.smartcalendar.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.gyama.generated.smartcalendar.model.DetectedEvent
import com.gyama.generated.smartcalendar.ui.components.sourceLabel
import com.gyama.generated.smartcalendar.util.DateTimeUtils

@Composable
fun EventDetailScreen(
    event: DetectedEvent,
    onSave: (DetectedEvent) -> Unit,
    onSaveAndApprove: (DetectedEvent) -> Unit,
    onCancel: () -> Unit
) {
    var title by remember(event.id) { mutableStateOf(event.title) }
    var startText by remember(event.id) { mutableStateOf(DateTimeUtils.toEditText(event.startEpochMs)) }
    var endText by remember(event.id) { mutableStateOf(DateTimeUtils.toEditText(event.endEpochMs)) }
    var location by remember(event.id) { mutableStateOf(event.location ?: "") }
    var notes by remember(event.id) { mutableStateOf(event.notes ?: "") }
    var error by remember { mutableStateOf<String?>(null) }

    fun buildEvent(): DetectedEvent? {
        val startMs = DateTimeUtils.parseEditText(startText)
        val endMs = DateTimeUtils.parseEditText(endText)
        if (startMs == null || endMs == null) {
            error = "Use date format yyyy-MM-dd HH:mm, e.g. 2026-01-12 15:00"
            return null
        }
        if (endMs <= startMs) {
            error = "End time must be after start time."
            return null
        }
        if (title.isBlank()) {
            error = "Title cannot be blank."
            return null
        }
        error = null
        return event.copy(
            title = title.trim().take(200),
            startEpochMs = startMs,
            endEpochMs = endMs,
            location = location.trim().take(200).ifBlank { null },
            notes = notes.trim().take(2000).ifBlank { null }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Review event", style = MaterialTheme.typography.headlineMedium)
        Text(
            "Source: ${sourceLabel(event.source)} · Confidence ${DateTimeUtils.confidencePercent(event.confidence)}%",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                OutlinedTextField(
                    value = startText,
                    onValueChange = { startText = it },
                    label = { Text("Start (yyyy-MM-dd HH:mm)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                OutlinedTextField(
                    value = endText,
                    onValueChange = { endText = it },
                    label = { Text("End (yyyy-MM-dd HH:mm)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                OutlinedTextField(
                    value = location,
                    onValueChange = { location = it },
                    label = { Text("Location (optional)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3,
                    maxLines = 6
                )
                if (error != null) {
                    Text(error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                }
                Text(
                    "Detected: ${DateTimeUtils.formatDateTime(event.detectedAtEpochMs)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Button(
            onClick = { buildEvent()?.let { onSaveAndApprove(it) } },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Save & add to calendar") }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
                onClick = { buildEvent()?.let { onSave(it) } },
                modifier = Modifier.weight(1f)
            ) { Text("Save changes") }
            OutlinedButton(onClick = onCancel, modifier = Modifier.weight(1f)) { Text("Cancel") }
        }

        Text(
            "Tip: you can edit the title, time and place before adding. Nothing is added to your calendar until you tap “Save & add to calendar”.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
