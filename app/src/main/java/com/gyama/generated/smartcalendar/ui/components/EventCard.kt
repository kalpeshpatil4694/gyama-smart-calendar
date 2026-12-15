package com.gyama.generated.smartcalendar.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.gyama.generated.smartcalendar.model.DetectedEvent
import com.gyama.generated.smartcalendar.model.PendingStatus
import com.gyama.generated.smartcalendar.model.SourceType
import com.gyama.generated.smartcalendar.util.DateTimeUtils

fun sourceLabel(source: SourceType): String = when (source) {
    SourceType.EMAIL -> "Email"
    SourceType.SMS -> "SMS"
    SourceType.WHATSAPP -> "WhatsApp"
    SourceType.OTHER_APP -> "Other app"
    SourceType.MANUAL -> "Manual entry"
}

@Composable
fun EventCard(
    event: DetectedEvent,
    onApprove: (DetectedEvent) -> Unit,
    onDismiss: (DetectedEvent) -> Unit,
    onEdit: (DetectedEvent) -> Unit
) {
    val dateText = DateTimeUtils.formatRange(event.startEpochMs, event.endEpochMs)
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .semantics { contentDescription = "Event: ${event.title}, $dateText, source ${sourceLabel(event.source)}" },
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = event.title,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f)
                )
                AssistChip(
                    onClick = { onEdit(event) },
                    label = { Text("${DateTimeUtils.confidencePercent(event.confidence)}%") }
                )
            }
            Text(dateText, style = MaterialTheme.typography.bodyMedium)
            Text(
                "Source: ${sourceLabel(event.source)} · Confidence ${DateTimeUtils.confidencePercent(event.confidence)}%",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (!event.location.isNullOrBlank()) {
                Text("Location: ${event.location}", style = MaterialTheme.typography.bodySmall)
            }
            if (!event.notes.isNullOrBlank()) {
                Text(
                    event.notes.take(220),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            when (event.status) {
                PendingStatus.CREATED -> {
                    Text(
                        "Added to your calendar",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                PendingStatus.FAILED -> {
                    Text(
                        "Could not add to calendar — check calendar permission, then try again.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                else -> {}
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (event.status != PendingStatus.CREATED) {
                    Button(
                        onClick = { onApprove(event) },
                        modifier = Modifier.weight(1f)
                    ) { Text("Approve") }
                }
                OutlinedButton(
                    onClick = { onEdit(event) },
                    modifier = Modifier.weight(1f)
                ) { Text("Edit") }
                if (event.status != PendingStatus.CREATED) {
                    OutlinedButton(
                        onClick = { onDismiss(event) },
                        modifier = Modifier.weight(1f)
                    ) { Text("Dismiss") }
                }
            }
        }
    }
}
