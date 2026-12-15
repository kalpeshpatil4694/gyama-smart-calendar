package com.gyama.generated.smartcalendar.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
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
import com.gyama.generated.smartcalendar.model.PendingStatus
import com.gyama.generated.smartcalendar.model.SourceType
import com.gyama.generated.smartcalendar.ui.components.EventCard
import com.gyama.generated.smartcalendar.ui.components.sourceLabel

@Composable
fun HomeScreen(
    events: List<DetectedEvent>,
    isScanning: Boolean,
    statusMessage: String?,
    permissionSummary: String,
    onScanNow: () -> Unit,
    onApprove: (DetectedEvent) -> Unit,
    onDismiss: (DetectedEvent) -> Unit,
    onEdit: (DetectedEvent) -> Unit,
    onOpenSettings: () -> Unit,
    onRequestPermissions: () -> Unit,
    onOpenNotificationAccess: () -> Unit,
    onPasteText: (String, SourceType) -> Unit
) {
    var pasteText by remember { mutableStateOf("") }
    var pasteSource by remember { mutableStateOf(SourceType.WHATSAPP) }
    var showCreated by remember { mutableStateOf(false) }

    val pending = events.filter { it.status == PendingStatus.PENDING_REVIEW || it.status == PendingStatus.FAILED }
    val created = events.filter { it.status == PendingStatus.CREATED }
    val visible = if (showCreated) events else pending

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Smart Calendar", style = MaterialTheme.typography.headlineMedium)
                Text(
                    "Scans email, SMS, WhatsApp and other apps on-device and turns messages into calendar events.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "${pending.size} waiting for review · ${created.size} added to calendar",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(permissionSummary, style = MaterialTheme.typography.bodySmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = onScanNow, enabled = !isScanning, modifier = Modifier.weight(1f)) {
                            if (isScanning) {
                                CircularProgressIndicator(modifier = Modifier.padding(end = 8.dp))
                                Text("Scanning…")
                            } else {
                                Text("Scan now")
                            }
                        }
                        OutlinedButton(onClick = onOpenSettings, modifier = Modifier.weight(1f)) {
                            Text("Settings")
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = onRequestPermissions, modifier = Modifier.weight(1f)) {
                            Text("Grant permissions")
                        }
                        OutlinedButton(onClick = onOpenNotificationAccess, modifier = Modifier.weight(1f)) {
                            Text("Notification access")
                        }
                    }
                    if (!statusMessage.isNullOrBlank()) {
                        Text(statusMessage, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }

        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Try it: paste any message", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Example: “Team meeting tomorrow at 3pm in Room 204” or “Assignment deadline Friday 11:59pm”",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = pasteText,
                        onValueChange = { pasteText = it },
                        label = { Text("Message text") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2,
                        maxLines = 4
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(SourceType.WHATSAPP, SourceType.EMAIL, SourceType.SMS, SourceType.OTHER_APP).forEach { src ->
                            FilterChip(
                                selected = pasteSource == src,
                                onClick = { pasteSource = src },
                                label = { Text(sourceLabel(src)) }
                            )
                        }
                    }
                    Button(
                        onClick = {
                            if (pasteText.isNotBlank()) {
                                onPasteText(pasteText.trim(), pasteSource)
                                pasteText = ""
                            }
                        },
                        enabled = pasteText.isNotBlank(),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Detect event from this text") }
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                FilterChip(selected = !showCreated, onClick = { showCreated = false }, label = { Text("To review (${pending.size})") })
                FilterChip(selected = showCreated, onClick = { showCreated = true }, label = { Text("All (${events.size})") })
                AssistChip(onClick = onOpenSettings, label = { Text("How scanning works") })
            }
        }

        if (visible.isEmpty()) {
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("No events waiting", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "1) Grant SMS + Calendar permissions and enable Notification access in Settings.\n" +
                                "2) Tap “Scan now” — recent SMS and queued WhatsApp / email notifications are checked on-device.\n" +
                                "3) Or paste a message above to test detection instantly.\n" +
                                "Nothing leaves your phone.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        } else {
            items(visible, key = { it.id }) { event ->
                EventCard(event = event, onApprove = onApprove, onDismiss = onDismiss, onEdit = onEdit)
            }
        }

        item {
            Text(
                "Privacy: all processing is local. Message bodies are never logged or sent to a server. WhatsApp/email are read only via notifications you explicitly allow.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 24.dp)
            )
        }
    }
}
