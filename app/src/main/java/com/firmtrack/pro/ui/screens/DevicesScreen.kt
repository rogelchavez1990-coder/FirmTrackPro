package com.firmtrack.pro.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.firmtrack.pro.data.DeviceCategory
import com.firmtrack.pro.data.SamsungIconStyle
import com.firmtrack.pro.data.SamsungModelCatalog
import com.firmtrack.pro.data.TrackedDevice
import com.firmtrack.pro.ui.graphics.DeviceHardwareIcon
import com.firmtrack.pro.ui.graphics.SpringBouncyCard
import com.firmtrack.pro.ui.graphics.StaggeredSlideIn
import com.firmtrack.pro.ui.theme.CscChipBg
import com.firmtrack.pro.ui.theme.CscChipText
import com.firmtrack.pro.ui.theme.EmeraldBorderGlow
import com.firmtrack.pro.ui.theme.EmeraldPrimary
import com.firmtrack.pro.ui.theme.EmeraldSoftBg
import com.firmtrack.pro.ui.theme.ErrorCoralText
import com.firmtrack.pro.ui.theme.ErrorSoftBg
import com.firmtrack.pro.ui.theme.ModelChipBg
import com.firmtrack.pro.ui.theme.ModelChipText

@Composable
fun DevicesScreen(
    devices: List<TrackedDevice>,
    onToggleDevice: (String, Boolean) -> Unit,
    onDeviceClick: (String) -> Unit,
    onDeleteDevice: (String) -> Unit,
    onDeleteAllDevices: () -> Unit,
    onUpsertDevice: (
        existingId: String?,
        name: String,
        model: String,
        csc: String,
        category: DeviceCategory,
        iconStyle: SamsungIconStyle
    ) -> Unit
) {
    var editingDevice by remember { mutableStateOf<TrackedDevice?>(null) }
    var showAddEditSheet by remember { mutableStateOf(false) }
    var deviceToDelete by remember { mutableStateOf<TrackedDevice?>(null) }
    var showClearAllDialog by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 118.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Devices",
                            style = MaterialTheme.typography.displaySmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "${devices.size} saved • Enabled devices are scanned",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (devices.isNotEmpty()) {
                            Surface(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .clickable { showClearAllDialog = true },
                                shape = CircleShape,
                                color = ErrorSoftBg
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteSweep,
                                        contentDescription = "Delete all devices",
                                        tint = ErrorCoralText,
                                        modifier = Modifier.size(21.dp)
                                    )
                                }
                            }
                        }

                        Surface(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .clickable {
                                    editingDevice = null
                                    showAddEditSheet = true
                                },
                            shape = CircleShape,
                            color = EmeraldPrimary,
                            shadowElevation = 5.dp
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = "Add device",
                                    tint = Color.White,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (devices.isEmpty()) {
                item {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp),
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(
                            modifier = Modifier.padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "No devices saved",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Tap + to add any Samsung Galaxy model and CSC from the official catalog.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                itemsIndexed(devices, key = { _, d -> d.id }) { index, device ->
                    StaggeredSlideIn(index = index) {
                        SpringBouncyCard(
                            onClick = { onDeviceClick(device.id) },
                            shape = RoundedCornerShape(22.dp),
                            elevation = 1.5.dp
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 13.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                DeviceHardwareIcon(
                                    category = device.category,
                                    modelCode = device.modelCode,
                                    iconStyle = device.iconStyle,
                                    highlighted = device.isEnabled,
                                    size = 50.dp
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = device.name,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    val sub = when {
                                        !device.isEnabled -> "Monitoring paused"
                                        device.latestBuild.isBlank() -> "Pending initial scan"
                                        else -> device.latestBuild
                                    }
                                    Text(
                                        text = sub,
                                        fontFamily = if (device.isEnabled && device.latestBuild.isNotBlank()) FontFamily.Monospace else FontFamily.SansSerif,
                                        fontWeight = if (device.isEnabled) FontWeight.Bold else FontWeight.Normal,
                                        fontSize = 12.5.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        color = if (device.isEnabled) EmeraldPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                        MiniSpecChip(device.modelCode, ModelChipBg, ModelChipText)
                                        MiniSpecChip(device.csc, CscChipBg, CscChipText)
                                    }
                                }

                                // Direct Edit Button
                                Surface(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .clickable {
                                            editingDevice = device
                                            showAddEditSheet = true
                                        },
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.75f)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.Edit,
                                            contentDescription = "Edit device",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.width(6.dp))

                                // Direct Delete Button (so users can delete any device or example in 1 tap!)
                                Surface(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .clickable { deviceToDelete = device },
                                    shape = CircleShape,
                                    color = ErrorSoftBg
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.Delete,
                                            contentDescription = "Delete device",
                                            tint = ErrorCoralText,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.width(6.dp))

                                Switch(
                                    checked = device.isEnabled,
                                    onCheckedChange = { onToggleDevice(device.id, it) },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = Color.White,
                                        checkedTrackColor = EmeraldPrimary,
                                        uncheckedThumbColor = Color.White,
                                        uncheckedTrackColor = MaterialTheme.colorScheme.outline
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddEditSheet) {
        DeviceEditorBottomSheet(
            initial = editingDevice,
            onDismiss = { showAddEditSheet = false },
            onDelete = editingDevice?.let { dev ->
                {
                    onDeleteDevice(dev.id)
                    showAddEditSheet = false
                }
            },
            onSave = { name, model, csc, cat, style ->
                onUpsertDevice(editingDevice?.id, name, model, csc, cat, style)
                showAddEditSheet = false
            }
        )
    }

    deviceToDelete?.let { dev ->
        AlertDialog(
            onDismissRequest = { deviceToDelete = null },
            title = { Text("Delete ${dev.name}?") },
            text = { Text("Removes ${dev.modelCode} (${dev.csc}) permanently from FirmTrack.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteDevice(dev.id)
                        deviceToDelete = null
                    }
                ) {
                    Text("Delete", color = ErrorCoralText, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { deviceToDelete = null }) { Text("Cancel") }
            }
        )
    }

    if (showClearAllDialog) {
        AlertDialog(
            onDismissRequest = { showClearAllDialog = false },
            title = { Text("Remove all saved devices?") },
            text = { Text("Deletes all ${devices.size} devices so you can start with a clean tracker.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteAllDevices()
                        showClearAllDialog = false
                    }
                ) {
                    Text("Delete All", color = ErrorCoralText, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearAllDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
fun DeviceEditorBottomSheet(
    initial: TrackedDevice?,
    onDismiss: () -> Unit,
    onDelete: (() -> Unit)? = null,
    onSave: (name: String, model: String, csc: String, category: DeviceCategory, iconStyle: SamsungIconStyle) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember(initial) { mutableStateOf(initial?.name ?: "") }
    var model by remember(initial) { mutableStateOf(initial?.modelCode ?: "SM-") }
    var csc by remember(initial) { mutableStateOf(initial?.csc ?: "TPA") }
    var iconStyle by remember(initial) {
        mutableStateOf(
            initial?.iconStyle ?: SamsungModelCatalog.inferStyle(
                initial?.modelCode.orEmpty(),
                initial?.category ?: DeviceCategory.PHONE
            )
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(13.dp)
        ) {
            Text(
                text = if (initial == null) "Track Samsung Device" else "Edit Device",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = model,
                    onValueChange = { raw ->
                        val up = raw.uppercase()
                        model = up
                        // Auto-match official Samsung catalog name & official icon style!
                        val match = SamsungModelCatalog.lookup(up)
                        if (match != null) {
                            if (name.isBlank() || initial == null) {
                                name = match.marketingName
                            }
                            iconStyle = match.iconStyle
                        } else {
                            iconStyle = SamsungModelCatalog.inferStyle(up, iconStyle.category)
                        }
                    },
                    label = { Text("Model (SM-A346M)") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1.45f)
                )
                OutlinedTextField(
                    value = csc,
                    onValueChange = { if (it.length <= 4) csc = it.uppercase() },
                    label = { Text("CSC (TPA/INS)") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1f)
                )
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Device name (auto-filled from catalog)") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Text(
                text = "Official Samsung Icon Pack (${iconStyle.displayName})",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Visual Horizontal Official Icon Pack Picker
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SamsungIconStyle.entries.forEach { style ->
                    val selected = iconStyle == style
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(18.dp))
                            .clickable { iconStyle = style },
                        shape = RoundedCornerShape(18.dp),
                        color = if (selected) EmeraldSoftBg else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        border = BorderStroke(
                            width = if (selected) 1.8.dp else 1.dp,
                            color = if (selected) EmeraldPrimary else MaterialTheme.colorScheme.outline
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .width(88.dp)
                                .padding(horizontal = 6.dp, vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            DeviceHardwareIcon(
                                category = style.category,
                                modelCode = model,
                                iconStyle = style,
                                highlighted = selected,
                                size = 46.dp
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = style.displayName.substringBefore(" (").removePrefix("Galaxy "),
                                fontSize = 10.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) EmeraldPrimary else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (onDelete != null) {
                    OutlinedButton(
                        onClick = onDelete,
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.2.dp, ErrorCoralText),
                        modifier = Modifier
                            .weight(0.9f)
                            .height(50.dp)
                    ) {
                        Icon(Icons.Rounded.Delete, contentDescription = null, tint = ErrorCoralText, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Delete", color = ErrorCoralText, fontWeight = FontWeight.Bold)
                    }
                }

                Button(
                    onClick = {
                        if (name.isNotBlank() && model.length >= 4 && csc.length >= 3) {
                            onSave(name, model, csc, iconStyle.category, iconStyle)
                        }
                    },
                    enabled = name.isNotBlank() && model.length >= 4 && csc.length >= 3,
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .weight(1.4f)
                        .height(50.dp)
                ) {
                    Text(
                        text = if (initial == null) "Verify & Track" else "Save Changes",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }
            }
        }
    }
}
