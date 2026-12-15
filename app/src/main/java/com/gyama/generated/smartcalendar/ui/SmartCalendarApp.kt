package com.gyama.generated.smartcalendar.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.gyama.generated.smartcalendar.AppContainer
import com.gyama.generated.smartcalendar.model.DetectedEvent
import com.gyama.generated.smartcalendar.model.PendingStatus
import com.gyama.generated.smartcalendar.model.SourceType
import com.gyama.generated.smartcalendar.model.UserPreferences
import com.gyama.generated.smartcalendar.ui.screens.EventDetailScreen
import com.gyama.generated.smartcalendar.ui.screens.HomeScreen
import com.gyama.generated.smartcalendar.ui.screens.SettingsScreen
import com.gyama.generated.smartcalendar.util.PermissionHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class Screen { HOME, SETTINGS, DETAIL }

@Composable
fun SmartCalendarApp(container: AppContainer) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = rememberCoroutineScope()

    var prefs by remember { mutableStateOf(container.loadPreferences()) }
    var events by remember { mutableStateOf(container.loadEvents()) }
    var screen by remember { mutableStateOf(Screen.HOME) }
    var selectedId by remember { mutableStateOf<String?>(null) }
    var isScanning by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var permissionTick by remember { mutableIntStateOf(0) }

    fun permissionSummary(): String {
        // permissionTick is read so recomposition refreshes after grants.
        val tick = permissionTick
        val calRead = PermissionHelper.hasCalendarRead(context)
        val calWrite = PermissionHelper.hasCalendarWrite(context)
        val sms = PermissionHelper.hasSms(context)
        val notif = PermissionHelper.hasNotifications(context)
        val listener = PermissionHelper.isNotificationListenerEnabled(context)
        val queued = container.queuedNotificationCount()
        fun mark(ok: Boolean) = if (ok) "✓" else "○"
        return "Calendar read ${mark(calRead)} · write ${mark(calWrite)} · SMS ${mark(sms)} · Notifications ${mark(notif)} · Notification access ${mark(listener)} · Queued messages: $queued (tick $tick)"
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        permissionTick++
        val granted = result.values.count { it }
        statusMessage = if (granted > 0) {
            "Permissions updated ($granted granted). Tap Scan now."
        } else {
            "No permissions granted. You can still paste text to test detection, or grant permissions in Settings."
        }
    }

    fun requestPermissions() {
        val perms = mutableListOf<String>()
        perms.addAll(PermissionHelper.calendarPermissions().toList())
        perms.addAll(PermissionHelper.smsPermissions().toList())
        perms.addAll(PermissionHelper.notificationPermissions().toList())
        permissionLauncher.launch(perms.toTypedArray())
    }

    fun persist(newEvents: List<DetectedEvent>) {
        events = newEvents
        container.saveEvents(newEvents)
    }

    fun runScan() {
        if (isScanning) return
        isScanning = true
        statusMessage = "Scanning SMS and queued WhatsApp / email notifications on-device…"
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                container.scan(prefs, events)
            }
            val merged = result.first
            val newCount = result.second
            persist(merged)
            permissionTick++
            isScanning = false
            statusMessage = when {
                newCount > 0 -> "Found $newCount new event(s). Review them below before adding to your calendar."
                merged.isEmpty() -> "Scan complete. No events found yet — grant SMS permission, enable Notification access for WhatsApp/email, or paste a message above."
                else -> "Scan complete. No new events — ${merged.size} event(s) already saved."
            }
        }
    }

    fun approveEvent(event: DetectedEvent) {
        scope.launch {
            val outcome = withContext(Dispatchers.IO) { container.approve(event) }
            val updated = outcome.first
            val error = outcome.second
            val newList = events.map { if (it.id == updated.id) updated else it }
            persist(newList)
            statusMessage = if (error == null) {
                "Added to your calendar: ${updated.title}"
            } else {
                "Could not add “${updated.title}”: $error Grant Calendar permission and try again."
            }
            permissionTick++
        }
    }

    fun dismissEvent(event: DetectedEvent) {
        val newList = events.filter { it.id != event.id }
        persist(newList)
        statusMessage = "Dismissed: ${event.title}"
    }

    fun handlePaste(text: String, source: SourceType) {
        scope.launch {
            val detected = withContext(Dispatchers.IO) {
                container.scanSingleText(text, source, prefs)
            }
            if (detected == null) {
                statusMessage = "No date or time found in that text. Try e.g. “Team meeting tomorrow at 3pm in Room 204”."
                return@launch
            }
            if (events.any { it.fingerprint == detected.fingerprint }) {
                statusMessage = "That event is already in your list."
                return@launch
            }
            val newList = (events + detected).sortedBy { it.startEpochMs }
            persist(newList)
            statusMessage = "Detected: ${detected.title} — review it below, then tap Approve to add it to your calendar."
        }
    }

    fun savePrefs(newPrefs: UserPreferences) {
        prefs = newPrefs
        container.savePreferences(newPrefs)
        statusMessage = "Settings saved."
        screen = Screen.HOME
    }

    MaterialTheme {
        Surface(modifier = Modifier.fillMaxSize()) {
            Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                val modifier = Modifier.padding(innerPadding)
                when (screen) {
                    Screen.HOME -> HomeScreen(
                        events = events,
                        isScanning = isScanning,
                        statusMessage = statusMessage,
                        permissionSummary = permissionSummary(),
                        onScanNow = { runScan() },
                        onApprove = { approveEvent(it) },
                        onDismiss = { dismissEvent(it) },
                        onEdit = { ev ->
                            selectedId = ev.id
                            screen = Screen.DETAIL
                        },
                        onOpenSettings = { screen = Screen.SETTINGS },
                        onRequestPermissions = { requestPermissions() },
                        onOpenNotificationAccess = {
                            PermissionHelper.openNotificationAccessSettings(context)
                        },
                        onPasteText = { text, src -> handlePaste(text, src) }
                    )
                    Screen.SETTINGS -> SettingsScreen(
                        prefs = prefs,
                        permissionSummary = permissionSummary(),
                        onSave = { savePrefs(it) },
                        onBack = { screen = Screen.HOME },
                        onRequestPermissions = { requestPermissions() },
                        onOpenNotificationAccess = {
                            PermissionHelper.openNotificationAccessSettings(context)
                        }
                    )
                    Screen.DETAIL -> {
                        val selected = events.firstOrNull { it.id == selectedId }
                        if (selected == null) {
                            screen = Screen.HOME
                        } else {
                            EventDetailScreen(
                                event = selected,
                                onSave = { updated ->
                                    val newList = events.map { if (it.id == updated.id) updated else it }
                                    persist(newList)
                                    statusMessage = "Changes saved."
                                    screen = Screen.HOME
                                },
                                onSaveAndApprove = { updated ->
                                    val newList = events.map { if (it.id == updated.id) updated else it }
                                    persist(newList)
                                    screen = Screen.HOME
                                    approveEvent(updated.copy(status = PendingStatus.PENDING_REVIEW))
                                },
                                onCancel = { screen = Screen.HOME }
                            )
                        }
                    }
                }
            }
        }
    }
}
