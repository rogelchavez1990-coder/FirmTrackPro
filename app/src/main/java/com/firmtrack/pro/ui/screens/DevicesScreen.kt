package com.firmtrack.pro.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.firmtrack.pro.data.DeviceCategory
import com.firmtrack.pro.data.TrackedDevice
import com.firmtrack.pro.ui.graphics.DeviceHardwareIcon
import com.firmtrack.pro.ui.graphics.SpringBouncyCard
import com.firmtrack.pro.ui.graphics.StaggeredSlideIn
import com.firmtrack.pro.ui.theme.CscChipBg
import com.firmtrack.pro.ui.theme.CscChipText
import com.firmtrack.pro.ui.theme.EmeraldPrimary
import com.firmtrack.pro.ui.theme.EmeraldSoftBg
import com.firmtrack.pro.ui.theme.ModelChipBg
import com.firmtrack.pro.ui.theme.ModelChipText

/**
 * Matches Screenshot 6 ("All your devices in one place").
 */
@Composable
fun DevicesScreen(
    devices: List<TrackedDevice>,
    onToggleDevice: (String, Boolean) -> Unit,
    onDeviceClick: (String) -> Unit,
    onUpsertDevice: (existingId: String?, name: String, model: String, csc: String, category: DeviceCategory) -> Unit
) {
    var editingDevice by remember { mutableStateOf<TrackedDevice?>(null) }
    var showAddEditSheet by remember { mutableStateOf(false) }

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
                    Column {
                        Text(
                            text = "Devices",
                            style = MaterialTheme.typography.displaySmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "${devices.size} saved • Enabled devices are included in scans",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Surface(
                        modifier = Modifier
                            .size(46.dp)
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
                                .padding(horizontal = 14.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            DeviceHardwareIcon(
                                category = device.category,
                                highlighted = device.isEnabled,
                                size = 50.dp
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = device.name,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = if (device.isEnabled) device.latestBuild else "Monitoring paused",
                                    fontFamily = if (device.isEnabled) FontFamily.Monospace else FontFamily.SansSerif,
                                    fontWeight = if (device.isEnabled) FontWeight.Bold else FontWeight.Normal,
                                    fontSize = 13.sp,
                                    color = if (device.isEnabled) EmeraldPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    MiniSpecChip(device.modelCode, ModelChipBg, ModelChipText)
                                    MiniSpecChip(device.csc, CscChipBg, CscChipText)
                                }
                            }

                            Surface(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        editingDevice = device
                                        showAddEditSheet = true
                                    },
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Edit,
                                        contentDescription = "Edit device",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(10.dp))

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

    if (showAddEditSheet) {
        DeviceEditorBottomSheet(
            initial = editingDevice,
            onDismiss = { showAddEditSheet = false },
            onSave = { name, model, csc, cat ->
                onUpsertDevice(editingDevice?.id, name, model, csc, cat)
                showAddEditSheet = false
            }
        )
    }
}

@Composable
fun DeviceEditorBottomSheet(
    initial: TrackedDevice?,
    onDismiss: () -> Unit,
    onSave: (name: String, model: String, csc: String, category: DeviceCategory) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember(initial) { mutableStateOf(initial?.name ?: "") }
    var model by remember(initial) { mutableStateOf(initial?.modelCode ?: "SM-") }
    var csc by remember(initial) { mutableStateOf(initial?.csc ?: "INS") }
    var category by remember(initial) { mutableStateOf(initial?.category ?: DeviceCategory.PHONE) }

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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = if (initial == null) "Track New Samsung Device" else "Edit Device",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Device nickname (e.g. Galaxy A34 5G)") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = model,
                    onValueChange = { model = it.uppercase() },
                    label = { Text("Model (SM-S948B)") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1.4f)
                )
                OutlinedTextField(
                    value = csc,
                    onValueChange = { if (it.length <= 4) csc = it.uppercase() },
                    label = { Text("CSC (INS/EUX)") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1f)
                )
            }

            Text(
                text = "Device category",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                DeviceCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = category == cat,
                        onClick = { category = cat },
                        label = { Text(cat.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = EmeraldSoftBg,
                            selectedLabelColor = EmeraldPrimary
                        )
                    )
                }
            }

            Button(
                onClick = {
                    if (name.isNotBlank() && model.isNotBlank() && csc.isNotBlank()) {
                        onSave(name, model, csc, category)
                    }
                },
                enabled = name.isNotBlank() && model.length >= 4 && csc.length >= 3,
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Text(
                    text = if (initial == null) "Start Monitoring" else "Save Changes",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
            }
        }
    }
}
