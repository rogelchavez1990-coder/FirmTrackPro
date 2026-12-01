package com.firmtrack.pro.ui.screens

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.firmtrack.pro.data.AppSettings
import com.firmtrack.pro.data.ThemeMode
import com.firmtrack.pro.ui.graphics.SpringBouncyCard
import com.firmtrack.pro.ui.theme.EmeraldBorderGlow
import com.firmtrack.pro.ui.theme.EmeraldPrimary
import com.firmtrack.pro.ui.theme.EmeraldSoftBg
import com.firmtrack.pro.ui.viewmodel.FirmTrackViewModel

/**
 * Matches Screenshot 8 ("Auto-scan in the background" / Settings).
 */
@Composable
fun SettingsScreen(
    settings: AppSettings,
    onUpdateAutoScan: (Boolean, Int) -> Unit,
    onUpdateNotifications: (Boolean, Boolean) -> Unit,
    onUpdateTheme: (ThemeMode) -> Unit,
    onUpdateGraphics: (Boolean, Boolean) -> Unit,
    onSendTestAlert: () -> Unit,
    onSimulateOtaCapture: (Boolean) -> Unit,
    onExportBackup: ((String) -> Unit) -> Unit,
    onImportBackup: (String) -> Unit
) {
    val context = LocalContext.current

    var showAutoScanSheet by remember { mutableStateOf(false) }
    var showNotificationsSheet by remember { mutableStateOf(false) }
    var showAppearanceSheet by remember { mutableStateOf(false) }
    var showDataSheet by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }
    var showFeedbackDialog by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { granted ->
            if (granted) onSendTestAlert()
        }
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 118.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Settings",
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Configure background scans, alerts & backups",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // 1. Automatic Scanning (Highlighted card just like Screenshot 8)
        item {
            val statusSub = if (settings.autoScanEnabled) {
                "Active • About every ${FirmTrackViewModel.formatInterval(settings.intervalMinutes)}"
            } else {
                "Paused • Manual scan only"
            }
            SettingsRowCard(
                icon = Icons.Rounded.Radar,
                title = "Automatic Scanning",
                subtitle = statusSub,
                highlighted = settings.autoScanEnabled,
                onClick = { showAutoScanSheet = true }
            )
        }

        // 2. Notification Settings
        item {
            SettingsRowCard(
                icon = Icons.Rounded.NotificationsActive,
                title = "Notification settings",
                subtitle = if (settings.notificationsEnabled) "Firmware alerts and permissions" else "Alerts muted",
                onClick = { showNotificationsSheet = true }
            )
        }

        // 3. Appearance & GPU Graphics Engine
        item {
            SettingsRowCard(
                icon = Icons.Rounded.Palette,
                title = "Appearance & Graphics",
                subtitle = "${settings.themeMode.label} • AGSL ${if (settings.gpuShadersEnabled) "ON" else "OFF"}",
                onClick = { showAppearanceSheet = true }
            )
        }

        // 4. App & Data + Live OTA Simulator
        item {
            SettingsRowCard(
                icon = Icons.Rounded.Storage,
                title = "App & Data",
                subtitle = "Backup, restore and local storage",
                onClick = { showDataSheet = true }
            )
        }

        // ABOUT Section header
        item {
            Text(
                text = "ABOUT",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp, start = 4.dp)
            )
        }

        item {
            SettingsRowCard(
                icon = Icons.Rounded.Info,
                title = "About & Privacy",
                subtitle = "v4.0.115 • Privacy policy",
                onClick = { showAboutDialog = true }
            )
        }

        item {
            SettingsRowCard(
                icon = Icons.Rounded.Email,
                title = "Send Feedback",
                subtitle = "Report a bug or suggestion",
                onClick = { showFeedbackDialog = true }
            )
        }
    }

    // --- AUTO-SCAN INTERVAL SHEET (10m to 3h) ---
    if (showAutoScanSheet) {
        val intervals = listOf(10, 15, 30, 60, 120, 180)
        var enabled by remember { mutableStateOf(settings.autoScanEnabled) }
        var selectedMin by remember { mutableStateOf(settings.intervalMinutes) }

        ModalBottomSheet(
            onDismissRequest = { showAutoScanSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp)
                    .padding(bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Automatic Scanning", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "Run WorkManager FOTA checks in background",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = enabled,
                        onCheckedChange = { enabled = it },
                        colors = SwitchDefaults.colors(checkedTrackColor = EmeraldPrimary)
                    )
                }

                Text("Check frequency", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    intervals.forEach { mins ->
                        FilterChip(
                            selected = selectedMin == mins,
                            onClick = { selectedMin = mins },
                            label = { Text(FirmTrackViewModel.formatInterval(mins)) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = EmeraldSoftBg,
                                selectedLabelColor = EmeraldPrimary
                            )
                        )
                    }
                }

                Button(
                    onClick = {
                        onUpdateAutoScan(enabled, selectedMin)
                        showAutoScanSheet = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Text("Save Schedule", fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    // --- NOTIFICATIONS SHEET ---
    if (showNotificationsSheet) {
        var alertsOn by remember { mutableStateOf(settings.notificationsEnabled) }
        var majorOnly by remember { mutableStateOf(settings.notifyMajorOnly) }

        ModalBottomSheet(
            onDismissRequest = { showNotificationsSheet = false },
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp)
                    .padding(bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text("Notification settings", style = MaterialTheme.typography.titleLarge)
                SettingToggleRow("Instant OTA alerts", "Notify immediately when a new build appears", alertsOn) {
                    alertsOn = it
                    onUpdateNotifications(alertsOn, majorOnly)
                }
                SettingToggleRow("Major One UI updates only", "Ignore monthly security patches", majorOnly) {
                    majorOnly = it
                    onUpdateNotifications(alertsOn, majorOnly)
                }
                Button(
                    onClick = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            onSendTestAlert()
                        }
                        showNotificationsSheet = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Send Test Lock-Screen Alert", fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    // --- APPEARANCE & GRAPHICS ENGINE SHEET ---
    if (showAppearanceSheet) {
        ModalBottomSheet(
            onDismissRequest = { showAppearanceSheet = false },
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp)
                    .padding(bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text("Appearance & Graphics Engine", style = MaterialTheme.typography.titleLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ThemeMode.entries.forEach { mode ->
                        FilterChip(
                            selected = settings.themeMode == mode,
                            onClick = { onUpdateTheme(mode) },
                            label = { Text(mode.name.lowercase().replaceFirstChar { it.uppercase() }) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = EmeraldSoftBg,
                                selectedLabelColor = EmeraldPrimary
                            )
                        )
                    }
                }
                SettingToggleRow(
                    "AGSL GPU Shaders (Vulkan/Skia)",
                    "Liquid emerald aurora mesh & holographic update shimmer",
                    settings.gpuShadersEnabled
                ) { onUpdateGraphics(it, settings.hapticFeedbackEnabled) }

                SettingToggleRow(
                    "Spring Haptic Feedback",
                    "Tactile micro-pulses on dock tabs and radar triggers",
                    settings.hapticFeedbackEnabled
                ) { onUpdateGraphics(settings.gpuShadersEnabled, it) }
            }
        }
    }

    // --- APP & DATA + DEMO SIMULATOR SHEET ---
    if (showDataSheet) {
        var importText by remember { mutableStateOf("") }

        ModalBottomSheet(
            onDismissRequest = { showDataSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp)
                    .padding(bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("App & Data Studio", style = MaterialTheme.typography.titleLarge)

                Button(
                    onClick = {
                        onSimulateOtaCapture(true)
                        showDataSheet = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Simulate Major One UI OTA Capture", fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = {
                        onExportBackup { json ->
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cm.setPrimaryClip(ClipData.newPlainText("FirmTrackBackup", json))
                        }
                    },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Copy Full JSON Backup to Clipboard")
                }

                OutlinedTextField(
                    value = importText,
                    onValueChange = { importText = it },
                    label = { Text("Paste Backup JSON to restore") },
                    maxLines = 3,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Button(
                    onClick = {
                        onImportBackup(importText)
                        showDataSheet = false
                    },
                    enabled = importText.trim().startsWith("{"),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Restore Backup")
                }
            }
        }
    }


    if (showFeedbackDialog) {
        var feedbackNote by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showFeedbackDialog = false },
            title = { Text("Send Feedback") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Report a firmware parsing issue, request a Samsung device silhouette, or suggest an animation.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    OutlinedTextField(
                        value = feedbackNote,
                        onValueChange = { feedbackNote = it },
                        label = { Text("Your note") },
                        maxLines = 4,
                        shape = RoundedCornerShape(14.dp)
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { showFeedbackDialog = false },
                    enabled = feedbackNote.isNotBlank()
                ) {
                    Text("Submit", color = EmeraldPrimary, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showFeedbackDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            title = { Text("FirmTrack Pro v4.0.115") },
            text = {
                Text(
                    "Built with Jetpack Compose Material 3, Shared Element Transitions, " +
                        "AGSL GPU RuntimeShaders, procedural 2.5D Canvas hardware rendering, " +
                        "and direct Samsung FOTA XML polling. 100% local privacy — zero tracking."
                )
            },
            confirmButton = {
                TextButton(onClick = { showAboutDialog = false }) {
                    Text("Close", color = EmeraldPrimary, fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

@Composable
private fun SettingsRowCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    highlighted: Boolean = false,
    onClick: () -> Unit
) {
    SpringBouncyCard(
        onClick = onClick,
        shape = RoundedCornerShape(22.dp),
        containerColor = if (highlighted) EmeraldSoftBg.copy(alpha = 0.55f) else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (highlighted) 1.3.dp else 1.dp,
            color = if (highlighted) EmeraldBorderGlow else MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)
        ),
        elevation = if (highlighted) 2.dp else 1.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 15.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                modifier = Modifier.size(44.dp),
                shape = RoundedCornerShape(14.dp),
                color = EmeraldSoftBg
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = EmeraldPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (highlighted) EmeraldPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SettingToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedTrackColor = EmeraldPrimary)
        )
    }
}
