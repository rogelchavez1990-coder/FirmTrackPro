package com.firmtrack.pro.ui.screens

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeveloperBoard
import androidx.compose.material.icons.rounded.Error
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.firmtrack.pro.data.AppSettings
import com.firmtrack.pro.data.DeviceInspector
import com.firmtrack.pro.data.HomeFilter
import com.firmtrack.pro.data.LocalDeviceDiagnostics
import com.firmtrack.pro.data.TrackedDevice
import com.firmtrack.pro.data.UpdateStatus
import com.firmtrack.pro.ui.graphics.AnimatedRadarBadge
import com.firmtrack.pro.ui.graphics.DeviceHardwareIcon
import com.firmtrack.pro.ui.graphics.NewUpdateShimmerOverlay
import com.firmtrack.pro.ui.graphics.SpringBouncyCard
import com.firmtrack.pro.ui.graphics.StaggeredSlideIn
import com.firmtrack.pro.ui.graphics.gyro3DTilt
import com.firmtrack.pro.ui.theme.AmberMajorBg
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
import com.firmtrack.pro.ui.viewmodel.FirmTrackViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HomeScreen(
    devices: List<TrackedDevice>,
    settings: AppSettings,
    activeFilter: HomeFilter,
    isScanning: Boolean,
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope,
    onFilterSelected: (HomeFilter) -> Unit,
    onRefresh: () -> Unit,
    onOpenAutoScanSettings: () -> Unit,
    onDeviceClick: (String) -> Unit,
    onOpenDiagnostics: () -> Unit
) {
    val context = LocalContext.current
    val localDiag = remember { DeviceInspector.inspect(context) }

    val activeDevices = devices.filter { it.isEnabled }
    val newCount = activeDevices.count { it.status == UpdateStatus.NEW_UPDATE }
    val upToDateCount = activeDevices.count { it.status == UpdateStatus.UP_TO_DATE }
    val failedCount = activeDevices.count { it.status == UpdateStatus.FAILED }

    val filteredDevices = when (activeFilter) {
        HomeFilter.ALL -> activeDevices.sortedByDescending { it.status == UpdateStatus.NEW_UPDATE }
        HomeFilter.NEW -> activeDevices.filter { it.status == UpdateStatus.NEW_UPDATE }
        HomeFilter.UP_TO_DATE -> activeDevices.filter { it.status == UpdateStatus.UP_TO_DATE }
        HomeFilter.FAILED -> activeDevices.filter { it.status == UpdateStatus.FAILED }
    }

    val spinTransition = rememberInfiniteTransition(label = "refresh_spin")
    val spinAngle by spinTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "refresh_angle"
    )

    PullToRefreshBox(
        isRefreshing = isScanning,
        onRefresh = onRefresh,
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 118.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "FirmTrack",
                            style = MaterialTheme.typography.displaySmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Capture your next available updates.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .clickable(onClick = onOpenDiagnostics),
                            shape = CircleShape,
                            color = EmeraldSoftBg,
                            border = BorderStroke(1.dp, EmeraldBorderGlow),
                            shadowElevation = 2.dp
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Memory,
                                    contentDescription = "Live Device Pulse",
                                    tint = EmeraldPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        Surface(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .clickable(onClick = onRefresh),
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
                            shadowElevation = 3.dp
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = "Check updates",
                                    tint = EmeraldPrimary,
                                    modifier = Modifier
                                        .size(21.dp)
                                        .graphicsLayer {
                                            rotationZ = if (isScanning) spinAngle else 0f
                                        }
                                )
                            }
                        }
                    }
                }
            }

            // Pull-down hint row
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(top = 1.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = null,
                        tint = EmeraldPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isScanning) "Checking Samsung FOTA servers..." else "Tip: pull down to check for updates",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // LIVE SOFTWARE & HARDWARE SUMMARY CARD ON MAIN PAGE
            item {
                ThisDeviceSummaryCard(
                    diag = localDiag,
                    shadersEnabled = settings.gpuShadersEnabled,
                    onOpenFullDiagnostics = onOpenDiagnostics
                )
            }

            // Auto-Scan Hero Card
            item {
                AutoScanHeroCard(
                    settings = settings,
                    isScanning = isScanning,
                    onClick = onOpenAutoScanSettings
                )
            }

            // Filter Pills Row
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterStatusPill(
                        text = "All ${activeDevices.size}",
                        selected = activeFilter == HomeFilter.ALL,
                        accentColor = EmeraldPrimary,
                        onClick = { onFilterSelected(HomeFilter.ALL) }
                    )
                    FilterStatusPill(
                        text = "New $newCount",
                        selected = activeFilter == HomeFilter.NEW,
                        accentColor = EmeraldPrimary,
                        onClick = { onFilterSelected(HomeFilter.NEW) }
                    )
                    FilterStatusPill(
                        text = "Up to date $upToDateCount",
                        selected = activeFilter == HomeFilter.UP_TO_DATE,
                        accentColor = MaterialTheme.colorScheme.onSurface,
                        onClick = { onFilterSelected(HomeFilter.UP_TO_DATE) }
                    )
                    FilterStatusPill(
                        text = "Failed $failedCount",
                        selected = activeFilter == HomeFilter.FAILED,
                        accentColor = ErrorCoralText,
                        onClick = { onFilterSelected(HomeFilter.FAILED) }
                    )
                }
            }

            if (filteredDevices.isEmpty()) {
                item {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "No tracked devices here",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Add devices in the Devices tab or pull down to scan.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                itemsIndexed(filteredDevices, key = { _, d -> d.id }) { index, device ->
                    StaggeredSlideIn(index = index) {
                        with(sharedTransitionScope) {
                            DeviceDashboardCard(
                                device = device,
                                shadersEnabled = settings.gpuShadersEnabled,
                                modifier = Modifier.sharedBounds(
                                    sharedContentState = rememberSharedContentState(key = "device_card_${device.id}"),
                                    animatedVisibilityScope = animatedVisibilityScope
                                ),
                                onClick = { onDeviceClick(device.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ThisDeviceSummaryCard(
    diag: LocalDeviceDiagnostics,
    shadersEnabled: Boolean,
    onOpenFullDiagnostics: () -> Unit
) {
    SpringBouncyCard(
        onClick = onOpenFullDiagnostics,
        modifier = Modifier
            .fillMaxWidth()
            .gyro3DTilt(enabled = shadersEnabled, intensity = 0.65f),
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.2.dp, EmeraldBorderGlow.copy(alpha = 0.85f)),
        elevation = 3.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                DeviceHardwareIcon(
                    category = diag.detectedCategory,
                    modelCode = diag.modelCode,
                    iconStyle = diag.iconStyle,
                    highlighted = true,
                    size = 50.dp
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "THIS DEVICE",
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldPrimary
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        MiniSpecChip(diag.modelCode, ModelChipBg, ModelChipText)
                        Spacer(modifier = Modifier.width(5.dp))
                        MiniSpecChip(diag.cscCode, CscChipBg, CscChipText)
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = diag.marketingName,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${diag.oneUiVersion} • ${diag.androidVersion} • Patch ${diag.securityPatch}",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = "Details",
                    tint = EmeraldPrimary
                )
            }

            // Build pill
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = EmeraldSoftBg.copy(alpha = 0.65f)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "INSTALLED BUILD",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = EmeraldPrimary
                    )
                    Text(
                        text = diag.pdaBuild,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // 2x2 Compact Hardware Properties Grid
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HardwareSpecTile(
                    icon = Icons.Rounded.DeveloperBoard,
                    label = "Chipset",
                    value = "${diag.socName} (${diag.cpuCores}c)",
                    modifier = Modifier.weight(1f)
                )
                HardwareSpecTile(
                    icon = Icons.Rounded.Memory,
                    label = "RAM",
                    value = String.format(Locale.US, "%.1f / %.1f GB", diag.totalRamGb - diag.availRamGb, diag.totalRamGb),
                    modifier = Modifier.weight(1f)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HardwareSpecTile(
                    icon = Icons.Rounded.Smartphone,
                    label = "Display",
                    value = "${diag.displayResolution} • ${diag.displayRefreshHz}Hz",
                    modifier = Modifier.weight(1f)
                )
                HardwareSpecTile(
                    icon = Icons.Rounded.BatteryChargingFull,
                    label = "Battery / Storage",
                    value = String.format(Locale.US, "%d%% %.1f°C • %.0fGB free", diag.batteryPercent, diag.batteryTempC, diag.freeStorageGb),
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun HardwareSpecTile(
    icon: ImageVector,
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = EmeraldPrimary,
                modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
                Text(
                    text = value,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun AutoScanHeroCard(
    settings: AppSettings,
    isScanning: Boolean,
    onClick: () -> Unit
) {
    val timeFmt = SimpleDateFormat("HH:mm", Locale.US)
    val nextLabel = if (settings.autoScanEnabled) timeFmt.format(Date(settings.nextScanMillis)) else "Paused"
    val lastLabel = settings.lastScanMillis?.let { timeFmt.format(Date(it)) } ?: "Never"

    SpringBouncyCard(
        onClick = onClick,
        modifier = Modifier.gyro3DTilt(enabled = settings.gpuShadersEnabled, intensity = 0.55f),
        shape = RoundedCornerShape(22.dp),
        elevation = 2.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AnimatedRadarBadge(
                isScanning = isScanning,
                isActive = settings.autoScanEnabled,
                modifier = Modifier.size(48.dp)
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Auto-Scan",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (settings.autoScanEnabled) EmeraldSoftBg else MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Text(
                            text = if (settings.autoScanEnabled) {
                                "Every ${FirmTrackViewModel.formatInterval(settings.intervalMinutes)}"
                            } else {
                                "Off"
                            },
                            color = if (settings.autoScanEnabled) EmeraldPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = "Next: $nextLabel  •  Last: $lastLabel",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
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
fun FilterStatusPill(
    text: String,
    selected: Boolean,
    accentColor: Color,
    onClick: () -> Unit
) {
    val bg by animateColorAsState(
        targetValue = if (selected) EmeraldPrimary else MaterialTheme.colorScheme.surface,
        animationSpec = tween(220),
        label = "pill_bg"
    )
    val fg by animateColorAsState(
        targetValue = if (selected) Color.White else accentColor,
        animationSpec = tween(220),
        label = "pill_fg"
    )
    val border = if (selected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline)

    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = bg,
        border = border,
        shadowElevation = if (selected) 4.dp else 0.dp
    ) {
        Text(
            text = text,
            color = fg,
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(horizontal = 15.dp, vertical = 9.dp)
        )
    }
}

@Composable
private fun DeviceDashboardCard(
    device: TrackedDevice,
    shadersEnabled: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val isNew = device.status == UpdateStatus.NEW_UPDATE
    val isFailed = device.status == UpdateStatus.FAILED
    val borderStroke = when {
        isNew -> BorderStroke(1.5.dp, EmeraldBorderGlow)
        isFailed -> BorderStroke(1.2.dp, ErrorCoralText.copy(alpha = 0.55f))
        else -> BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.75f))
    }

    SpringBouncyCard(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .gyro3DTilt(enabled = shadersEnabled && isNew, intensity = 0.8f),
        shape = RoundedCornerShape(22.dp),
        border = borderStroke,
        elevation = if (isNew) 5.dp else 1.5.dp
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            if (isNew) {
                NewUpdateShimmerOverlay(
                    shadersEnabled = shadersEnabled,
                    modifier = Modifier.matchParentSize()
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                DeviceHardwareIcon(
                    category = device.category,
                    modelCode = device.modelCode,
                    iconStyle = device.iconStyle,
                    highlighted = isNew,
                    size = 54.dp
                )

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = device.name,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        StatusBadgePill(status = device.status)
                    }

                    Spacer(modifier = Modifier.height(3.dp))

                    val buildDisplayText = when {
                        device.status == UpdateStatus.PENDING && device.latestBuild.isBlank() -> "Tap scan to verify FOTA baseline"
                        device.status == UpdateStatus.FAILED && device.latestBuild.isBlank() -> device.errorMessage ?: "FOTA check failed"
                        else -> device.latestBuild
                    }

                    Text(
                        text = buildDisplayText,
                        fontFamily = if (device.latestBuild.isNotBlank()) FontFamily.Monospace else FontFamily.SansSerif,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = when {
                            isNew -> EmeraldPrimary
                            isFailed && device.latestBuild.isBlank() -> ErrorCoralText
                            else -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f)
                        }
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            MiniSpecChip(device.modelCode, ModelChipBg, ModelChipText)
                            MiniSpecChip(device.csc, CscChipBg, CscChipText)
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Schedule,
                                contentDescription = null,
                                tint = if (isNew) EmeraldPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            val timeLabel = if (device.lastCheckedAtMillis <= 0L) {
                                "Not scanned"
                            } else {
                                val fmt = SimpleDateFormat("dd MMM HH:mm", Locale.US)
                                val prefix = if (isNew) "New " else ""
                                val ts = if (isNew) device.detectedAtMillis else device.lastCheckedAtMillis
                                prefix + fmt.format(Date(ts))
                            }
                            Text(
                                text = timeLabel,
                                fontSize = 11.sp,
                                maxLines = 1,
                                softWrap = false,
                                color = if (isNew) EmeraldPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StatusBadgePill(status: UpdateStatus) {
    val (bg, fg, label, icon) = when (status) {
        UpdateStatus.PENDING -> Quad(
            AmberMajorBg,
            AmberMajorText,
            "Pending",
            Icons.Rounded.HourglassTop
        )
        UpdateStatus.NEW_UPDATE -> Quad(
            EmeraldSoftBg,
            EmeraldPrimary,
            "New Update",
            Icons.Rounded.CheckCircle
        )
        UpdateStatus.UP_TO_DATE -> Quad(
            MaterialTheme.colorScheme.surfaceVariant,
            MaterialTheme.colorScheme.onSurfaceVariant,
            "Up to date",
            Icons.Rounded.CheckCircle
        )
        UpdateStatus.FAILED -> Quad(
            ErrorSoftBg,
            ErrorCoralText,
            "Failed",
            Icons.Rounded.Error
        )
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = bg,
        border = if (status == UpdateStatus.NEW_UPDATE) BorderStroke(1.dp, EmeraldBorderGlow) else null
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(12.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = label,
                color = fg,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}

@Composable
fun MiniSpecChip(
    text: String,
    bg: Color,
    fg: Color
) {
    Surface(
        shape = RoundedCornerShape(7.dp),
        color = bg
    ) {
        Text(
            text = text,
            color = fg,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
        )
    }
}

private data class Quad<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)
