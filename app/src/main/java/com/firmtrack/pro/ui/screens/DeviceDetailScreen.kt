package com.firmtrack.pro.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.firmtrack.pro.data.FirmwareRecord
import com.firmtrack.pro.data.TrackedDevice
import com.firmtrack.pro.data.UpdateKind
import com.firmtrack.pro.data.UpdateStatus
import com.firmtrack.pro.ui.graphics.DeviceHardwareIcon
import com.firmtrack.pro.ui.theme.AmberMajorBg
import com.firmtrack.pro.ui.theme.AmberMajorBorder
import com.firmtrack.pro.ui.theme.AmberMajorText
import com.firmtrack.pro.ui.theme.CscChipBg
import com.firmtrack.pro.ui.theme.CscChipText
import com.firmtrack.pro.ui.theme.EmeraldBorderGlow
import com.firmtrack.pro.ui.theme.EmeraldPrimary
import com.firmtrack.pro.ui.theme.EmeraldSoftBg
import com.firmtrack.pro.ui.theme.ErrorCoralText
import com.firmtrack.pro.ui.theme.ErrorSoftBg
import com.firmtrack.pro.ui.theme.ModelChipBg
import com.firmtrack.pro.ui.theme.ModelChipText
import com.firmtrack.pro.ui.theme.SecurityChipBg
import com.firmtrack.pro.ui.theme.SecurityChipText
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DeviceDetailScreen(
    device: TrackedDevice,
    isScanning: Boolean,
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onRefresh: () -> Unit,
    onCopiedBuild: (String) -> Unit,
    onMarkUpToDate: () -> Unit
) {
    val context = LocalContext.current
    var fullVersionExpanded by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    val dateFmt = remember { SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US) }

    val chevronRotation by animateFloatAsState(
        targetValue = if (fullVersionExpanded) 180f else 0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "chevron_rot"
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Top Action Bar (Screenshots 2 & 5)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ActionCircleButton(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    bg = MaterialTheme.colorScheme.surface,
                    tint = MaterialTheme.colorScheme.onSurface,
                    onClick = onBack
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = "Device Details",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.weight(1f)
                )
                ActionCircleButton(
                    icon = Icons.Rounded.Edit,
                    bg = MaterialTheme.colorScheme.surface,
                    tint = MaterialTheme.colorScheme.onSurface,
                    onClick = onEdit
                )
                Spacer(modifier = Modifier.width(8.dp))
                ActionCircleButton(
                    icon = Icons.Rounded.Delete,
                    bg = ErrorSoftBg,
                    tint = ErrorCoralText,
                    onClick = { showDeleteConfirm = true }
                )
                Spacer(modifier = Modifier.width(8.dp))
                ActionCircleButton(
                    icon = Icons.Rounded.Refresh,
                    bg = EmeraldSoftBg,
                    tint = EmeraldPrimary,
                    onClick = onRefresh
                )
            }
        }

        // Device Hero Card (Shared Element target from Home)
        item {
            with(sharedTransitionScope) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .sharedBounds(
                            sharedContentState = rememberSharedContentState(key = "device_card_${device.id}"),
                            animatedVisibilityScope = animatedVisibilityScope
                        ),
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    shadowElevation = 2.dp
                ) {
                    Row(
                        modifier = Modifier.padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        DeviceHardwareIcon(
                            category = device.category,
                            modelCode = device.modelCode,
                            iconStyle = device.iconStyle,
                            highlighted = device.status == UpdateStatus.NEW_UPDATE,
                            size = 66.dp
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        Column {
                            Text(
                                text = device.name,
                                style = MaterialTheme.typography.titleLarge.copy(fontSize = 22.sp),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                MiniSpecChip(device.modelCode, ModelChipBg, ModelChipText)
                                MiniSpecChip(device.csc, CscChipBg, CscChipText)
                            }
                        }
                    }
                }
            }
        }

        // Latest Firmware Showcase Card (Screenshots 2 & 5)
        item {
            val isNew = device.status == UpdateStatus.NEW_UPDATE
            val isMajor = device.updateKind == UpdateKind.MAJOR_ONE_UI

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    width = if (isNew) 1.5.dp else 1.dp,
                    color = if (isNew) EmeraldBorderGlow else MaterialTheme.colorScheme.outline
                ),
                shadowElevation = 2.dp
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Latest firmware",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        StatusBadgePill(status = device.status)
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Highlighted BUILD Box with Copy icon
                    val buildBoxBg = if (isNew) EmeraldSoftBg else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = buildBoxBg
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "BUILD",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = device.latestBuild.ifBlank { "Not verified yet" },
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 21.sp,
                                    color = if (isNew) EmeraldPrimary else MaterialTheme.colorScheme.onSurface
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        cm.setPrimaryClip(ClipData.newPlainText("Build", device.latestBuild))
                                        onCopiedBuild(device.latestBuild)
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = "Copy build",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Major One UI vs Security Badge + Android Version + Patch Date
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (isMajor) {
                            DetailMetadataPill(
                                icon = Icons.Rounded.Star,
                                text = "Major update · ${device.oneUiVersion}",
                                bg = AmberMajorBg,
                                border = AmberMajorBorder,
                                fg = AmberMajorText
                            )
                        } else {
                            DetailMetadataPill(
                                icon = Icons.Rounded.Security,
                                text = "Security update",
                                bg = SecurityChipBg,
                                border = EmeraldBorderGlow,
                                fg = SecurityChipText
                            )
                        }

                        if (device.androidVersion.isNotBlank()) {
                            DetailMetadataPill(
                                icon = Icons.Rounded.Android,
                                text = device.androidVersion,
                                bg = SecurityChipBg,
                                border = EmeraldBorderGlow,
                                fg = SecurityChipText
                            )
                        }

                        if (device.patchDate.isNotBlank()) {
                            DetailMetadataPill(
                                icon = Icons.Rounded.CalendarToday,
                                text = device.patchDate,
                                bg = MaterialTheme.colorScheme.surfaceVariant,
                                border = MaterialTheme.colorScheme.outline,
                                fg = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    // DETECTED & LAST CHECKED timestamps
                    Row(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "DETECTED",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = dateFmt.format(Date(device.detectedAtMillis)),
                                style = MaterialTheme.typography.bodyLarge.copy(fontSize = 13.sp, fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "LAST CHECKED",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (isScanning) "Scanning..." else dateFmt.format(Date(device.lastCheckedAtMillis)),
                                style = MaterialTheme.typography.bodyLarge.copy(fontSize = 13.sp, fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    if (isNew) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = onMarkUpToDate,
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Mark Build as Installed / Up to Date", fontWeight = FontWeight.Bold)
                        }
                    }

                    device.errorMessage?.takeIf { it.isNotBlank() }?.let { err ->
                        Spacer(modifier = Modifier.height(10.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = ErrorSoftBg,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = err,
                                color = ErrorCoralText,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    device.newBadgeClearsAtMillis?.takeIf { isNew }?.let { clearsAt ->
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Schedule,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "New badge clears after ${dateFmt.format(Date(clearsAt))}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))

                    // Expandable Full Version Accordion
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { fullVersionExpanded = !fullVersionExpanded }
                            .padding(top = 14.dp, bottom = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Full version",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = "Expand",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.graphicsLayer { rotationZ = chevronRotation }
                        )
                    }

                    AnimatedVisibility(
                        visible = fullVersionExpanded,
                        enter = expandVertically(),
                        exit = shrinkVertically()
                    ) {
                        val parts = device.fullVersion.split("/")
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 10.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            VersionPartRow("AP (PDA)", parts.getOrNull(0) ?: device.latestBuild)
                            VersionPartRow("CSC", parts.getOrNull(1) ?: "—")
                            VersionPartRow("CP (Modem)", parts.getOrNull(2) ?: "—")
                            VersionPartRow(
                                "FOTA URL",
                                "ospserver.net/firmware/${device.csc}/${device.modelCode}/version.xml"
                            )
                        }
                    }
                }
            }
        }

        // Firmware History Header
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Firmware history",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "${device.history.size} records · newest first",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Firmware History Items
        itemsIndexed(device.history, key = { _, rec -> rec.id }) { _, record ->
            FirmwareHistoryCard(record = record, dateFmt = dateFmt)
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete ${device.name}?") },
            text = { Text("This stops monitoring ${device.modelCode} (${device.csc}) and removes its local firmware log.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        onDelete()
                    }
                ) {
                    Text("Delete", color = ErrorCoralText, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun ActionCircleButton(
    icon: ImageVector,
    bg: Color,
    tint: Color,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .size(42.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        shape = CircleShape,
        color = bg,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun DetailMetadataPill(
    icon: ImageVector,
    text: String,
    bg: Color,
    border: Color,
    fg: Color
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = bg,
        border = BorderStroke(1.dp, border)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = text,
                color = fg,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun VersionPartRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = value,
            fontFamily = FontFamily.Monospace,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun FirmwareHistoryCard(
    record: FirmwareRecord,
    dateFmt: SimpleDateFormat
) {
    var expanded by remember { mutableStateOf(false) }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable { expanded = !expanded },
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = record.buildNumber,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = "Detected ${dateFmt.format(Date(record.detectedAtMillis))}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (record.isLatest) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = EmeraldSoftBg
                        ) {
                            Text(
                                text = "Latest",
                                color = EmeraldPrimary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(modifier = Modifier.padding(top = 10.dp)) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "${record.androidVersion}  •  ${record.oneUiVersion}  •  ${record.patchDate}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = record.fullVersion,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
