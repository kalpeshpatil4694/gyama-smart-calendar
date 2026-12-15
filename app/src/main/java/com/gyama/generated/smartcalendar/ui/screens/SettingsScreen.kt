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
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.gyama.generated.smartcalendar.model.SourceType
import com.gyama.generated.smartcalendar.model.UserPreferences
import com.gyama.generated.smartcalendar.ui.components.sourceLabel

@Composable
fun SettingsScreen(
    prefs: UserPreferences,
    permissionSummary: String,
    onSave: (UserPreferences) -> Unit,
    onBack: () -> Unit,
    onRequestPermissions: () -> Unit,
    onOpenNotificationAccess: () -> Unit
) {
    var enabled by remember(prefs) { mutableStateOf(prefs.enabledSources) }
    var threshold by remember(prefs) { mutableFloatStateOf(prefs.confidenceThreshold) }
    var autoCreate by remember(prefs) { mutableStateOf(prefs.autoCreateAboveThreshold) }
    var notify by remember(prefs) { mutableStateOf(prefs.notifyOnDetection) }

    fun toggle(source: SourceType, checked: Boolean) {
        enabled = if (checked) enabled + source else enabled - source
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Settings", style = MaterialTheme.typography.headlineMedium)
        Text(
            "Choose what to scan and how confident detection must be before an event is suggested.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Sources to monitor", style = MaterialTheme.typography.titleMedium)
                listOf(SourceType.EMAIL, SourceType.SMS, SourceType.WHATSAPP, SourceType.OTHER_APP).forEach { src ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(sourceLabel(src))
                        Switch(checked = enabled.contains(src), onCheckedChange = { toggle(src, it) })
                    }
                }
                Text(
                    "Email & WhatsApp are read from notifications when Notification access is on. SMS is read from the system SMS store when permission is granted.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Confidence threshold: ${(threshold * 100).toInt()}%", style = MaterialTheme.typography.titleMedium)
                Slider(
                    value = threshold,
                    onValueChange = { threshold = it },
                    valueRange = 0.35f..0.95f
                )
                Text(
                    "Lower = more events suggested (including uncertain ones). Higher = only clear meetings/deadlines.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Notify when events are detected")
                    Switch(checked = notify, onCheckedChange = { notify = it })
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Auto-add above threshold")
                    Switch(checked = autoCreate, onCheckedChange = { autoCreate = it })
                }
                Text(
                    "Recommended: leave auto-add off and review each event first. Scan interval is ${prefs.scanIntervalMinutes} minutes when you tap Scan now.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Permissions", style = MaterialTheme.typography.titleMedium)
                Text(permissionSummary, style = MaterialTheme.typography.bodyMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = onRequestPermissions, modifier = Modifier.weight(1f)) {
                        Text("Grant permissions")
                    }
                    OutlinedButton(onClick = onOpenNotificationAccess, modifier = Modifier.weight(1f)) {
                        Text("Notification access")
                    }
                }
            }
        }

        Button(
            onClick = {
                onSave(
                    prefs.copy(
                        enabledSources = enabled,
                        confidenceThreshold = threshold,
                        autoCreateAboveThreshold = autoCreate,
                        notifyOnDetection = notify
                    )
                )
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Save settings") }

        OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) { Text("Back") }

        Text(
            "Privacy: everything stays on this device. No message text is uploaded, logged, or shared.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 24.dp)
        )
    }
}
