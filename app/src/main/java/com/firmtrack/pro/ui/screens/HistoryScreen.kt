package com.firmtrack.pro.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Error
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.firmtrack.pro.data.HistoryFilter
import com.firmtrack.pro.data.ScanSession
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Matches Screenshot 7 ("Full scan history").
 */
@Composable
fun HistoryScreen(
    sessions: List<ScanSession>,
    activeFilter: HistoryFilter,
    onFilterSelected: (HistoryFilter) -> Unit,
    onClearHistory: () -> Unit
) {
    var showClearDialog by remember { mutableStateOf(false) }
    val fmt = remember { SimpleDateFormat("dd MMM hh:mm a", Locale.US) }

    val newCount = sessions.count { it.newUpdatesCount > 0 }
    val failedCount = sessions.count { it.failedCount > 0 }
    val filtered = when (activeFilter) {
        HistoryFilter.ALL -> sessions
        HistoryFilter.NEW -> sessions.filter { it.newUpdatesCount > 0 }
        HistoryFilter.FAILED -> sessions.filter { it.failedCount > 0 }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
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
                        text = "History",
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Scan sessions and firmware events",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(enabled = sessions.isNotEmpty()) { showClearDialog = true },
                    shape = RoundedCornerShape(14.dp),
                    color = ErrorSoftBg
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Delete,
                            contentDescription = "Clear history",
                            tint = ErrorCoralText,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "Clear",
                            color = ErrorCoralText,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }

        // Filter row: All X | New X | Failed X
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HistoryFilterTab(
                    label = "All ${sessions.size}",
                    selected = activeFilter == HistoryFilter.ALL,
                    bgUnselected = MaterialTheme.colorScheme.surface,
                    fgUnselected = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                    onClick = { onFilterSelected(HistoryFilter.ALL) }
                )
                HistoryFilterTab(
                    label = "New $newCount",
                    selected = activeFilter == HistoryFilter.NEW,
                    bgUnselected = EmeraldSoftBg,
                    fgUnselected = EmeraldPrimary,
                    modifier = Modifier.weight(1f),
                    onClick = { onFilterSelected(HistoryFilter.NEW) }
                )
                HistoryFilterTab(
                    label = "Failed $failedCount",
                    selected = activeFilter == HistoryFilter.FAILED,
                    bgUnselected = ErrorSoftBg,
                    fgUnselected = ErrorCoralText,
                    modifier = Modifier.weight(1f),
                    onClick = { onFilterSelected(HistoryFilter.FAILED) }
                )
            }
        }

        if (filtered.isEmpty()) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier.padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "No scan sessions recorded",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Tap the center radar button to run a live firmware scan.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            itemsIndexed(filtered, key = { _, s -> s.id }) { index, session ->
                StaggeredSlideIn(index = index) {
                    ScanSessionCard(session = session, fmt = fmt)
                }
            }
        }
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text("Clear scan history?") },
            text = { Text("All recorded scan sessions will be permanently deleted from local storage.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearDialog = false
                        onClearHistory()
                    }
                ) {
                    Text("Clear All", color = ErrorCoralText, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun HistoryFilterTab(
    label: String,
    selected: Boolean,
    bgUnselected: Color,
    fgUnselected: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = if (selected) EmeraldPrimary else bgUnselected,
        border = if (selected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
    ) {
        Box(
            modifier = Modifier.padding(vertical = 11.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                color = if (selected) Color.White else fgUnselected,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp
            )
        }
    }
}

@Composable
private fun ScanSessionCard(
    session: ScanSession,
    fmt: SimpleDateFormat
) {
    val hasNew = session.newUpdatesCount > 0
    val hasFailed = session.failedCount > 0 && !hasNew

    val iconBg = when {
        hasFailed -> ErrorSoftBg
        else -> EmeraldSoftBg
    }
    val iconTint = when {
        hasFailed -> ErrorCoralText
        else -> EmeraldPrimary
    }
    val statusIcon = when {
        hasNew -> Icons.Rounded.NewReleases
        hasFailed -> Icons.Rounded.Error
        else -> Icons.Rounded.CheckCircle
    }
    val statusText = when {
        hasNew -> "New Update"
        hasFailed -> "Failed"
        else -> "Completed"
    }

    SpringBouncyCard(
        onClick = {},
        shape = RoundedCornerShape(22.dp),
        border = if (hasNew) BorderStroke(1.3.dp, EmeraldBorderGlow) else BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
        elevation = if (hasNew) 3.dp else 1.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                modifier = Modifier.size(48.dp),
                shape = RoundedCornerShape(16.dp),
                color = iconBg
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = statusIcon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${session.totalScanned} devices scanned",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = iconBg,
                        border = if (hasNew) BorderStroke(1.dp, EmeraldBorderGlow) else null
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = statusIcon,
                                contentDescription = null,
                                tint = iconTint,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = statusText,
                                color = iconTint,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(3.dp))

                val subtitle = buildString {
                    if (session.newUpdatesCount > 0) append("${session.newUpdatesCount} new update • ")
                    append("${session.completedCount} completed")
                    if (session.failedCount > 0) append(" • ${session.failedCount} failed")
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (hasNew) EmeraldPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = if (hasNew) FontWeight.SemiBold else FontWeight.Normal
                )

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        MiniSpecChip(session.leadModel, ModelChipBg, ModelChipText)
                        MiniSpecChip(session.leadCsc, CscChipBg, CscChipText)
                        if (session.extraDevicesCount > 0) {
                            MiniSpecChip("+${session.extraDevicesCount}", ModelChipBg, ModelChipText)
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Schedule,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = fmt.format(Date(session.timestampMillis)).lowercase(),
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
