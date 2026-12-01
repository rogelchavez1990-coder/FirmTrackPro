package com.firmtrack.pro.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.firmtrack.pro.data.DeviceInspector
import com.firmtrack.pro.data.LocalDeviceDiagnostics
import com.firmtrack.pro.ui.graphics.DeviceHardwareIcon
import com.firmtrack.pro.ui.graphics.gyro3DTilt
import com.firmtrack.pro.ui.theme.CscChipBg
import com.firmtrack.pro.ui.theme.CscChipText
import com.firmtrack.pro.ui.theme.EmeraldBorderGlow
import com.firmtrack.pro.ui.theme.EmeraldBright
import com.firmtrack.pro.ui.theme.EmeraldPrimary
import com.firmtrack.pro.ui.theme.EmeraldSoftBg
import com.firmtrack.pro.ui.theme.ModelChipBg
import com.firmtrack.pro.ui.theme.ModelChipText
import java.util.Locale

@Composable
fun DeviceDiagnosticsSheet(
    shadersEnabled: Boolean,
    onDismiss: () -> Unit,
    onTrackThisDevice: (LocalDeviceDiagnostics) -> Unit
) {
    val context = LocalContext.current
    val diag = remember { DeviceInspector.inspect(context) }
    var animateGauges by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { animateGauges = true }

    val batterySweep by animateFloatAsState(
        targetValue = if (animateGauges) (diag.batteryPercent / 100f).coerceIn(0f, 1f) else 0f,
        animationSpec = tween(durationMillis = 900),
        label = "bat_gauge"
    )
    val usedRamRatio = if (diag.totalRamGb > 0f) {
        ((diag.totalRamGb - diag.availRamGb) / diag.totalRamGb).coerceIn(0f, 1f)
    } else 0.5f
    val ramSweep by animateFloatAsState(
        targetValue = if (animateGauges) usedRamRatio else 0f,
        animationSpec = tween(durationMillis = 900),
        label = "ram_gauge"
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header with 3D Gyroscope Tilt Card
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .gyro3DTilt(enabled = shadersEnabled, intensity = 0.85f),
                shape = RoundedCornerShape(22.dp),
                color = EmeraldSoftBg.copy(alpha = 0.7f),
                border = BorderStroke(1.2.dp, EmeraldBorderGlow)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DeviceHardwareIcon(
                        category = diag.detectedCategory,
                        modelCode = diag.modelCode,
                        iconStyle = diag.iconStyle,
                        highlighted = true,
                        size = 58.dp
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "LIVE DEVICE PULSE",
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldPrimary
                        )
                        Text(
                            text = diag.marketingName,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            MiniSpecChip(diag.modelCode, ModelChipBg, ModelChipText)
                            MiniSpecChip(diag.cscCode, CscChipBg, CscChipText)
                            MiniSpecChip(diag.primaryAbi, ModelChipBg, ModelChipText)
                        }
                    }
                }
            }

            // Dual Radial Arc Gauges: Battery Telemetry + Live RAM
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                RadialTelemetryCard(
                    title = "Battery",
                    valueText = "${diag.batteryPercent}%",
                    subtitle = String.format(
                        Locale.US,
                        "%.1f°C • %dmV • %s",
                        diag.batteryTempC,
                        diag.batteryVoltageMv,
                        diag.batteryHealthLabel
                    ),
                    progress = batterySweep,
                    accent = EmeraldBright,
                    modifier = Modifier.weight(1f)
                )
                RadialTelemetryCard(
                    title = "RAM Load",
                    valueText = String.format(Locale.US, "%.1f GB", diag.totalRamGb - diag.availRamGb),
                    subtitle = String.format(
                        Locale.US,
                        "%.1f GB free / %.1f GB",
                        diag.availRamGb,
                        diag.totalRamGb
                    ),
                    progress = ramSweep,
                    accent = Color(0xFF38BDF8),
                    modifier = Modifier.weight(1f)
                )
            }

            // Live Firmware Fingerprint Box
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TelemetryKeyValue("PDA Build", diag.pdaBuild)
                    TelemetryKeyValue("CSC / Source", "${diag.cscCode} (${diag.cscSource})")
                    TelemetryKeyValue("OS / Interface", "${diag.androidVersion} (API ${diag.apiLevel}) • ${diag.oneUiVersion}")
                    TelemetryKeyValue("Security Patch", diag.securityPatch)
                    TelemetryKeyValue("SoC / CPU", "${diag.socName} • ${diag.cpuCores} cores (${diag.primaryAbi})")
                    TelemetryKeyValue("Display", "${diag.displayResolution} @ ${diag.displayRefreshHz} Hz")
                    TelemetryKeyValue("Storage", String.format(Locale.US, "%.1f GB free / %.1f GB", diag.freeStorageGb, diag.totalStorageGb))
                    TelemetryKeyValue("Bootloader / Kernel", "${diag.bootloaderVersion} • ${diag.kernelVersion}")
                }
            }

            Button(
                onClick = {
                    onTrackThisDevice(diag)
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Icon(Icons.Rounded.AddCircle, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Track This Device (${diag.modelCode})",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
            }
        }
    }
}

@Composable
private fun RadialTelemetryCard(
    title: String,
    valueText: String,
    subtitle: String,
    progress: Float,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(10.dp))
            Box(
                modifier = Modifier.size(74.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(74.dp)) {
                    val stroke = Stroke(width = 14f, cap = StrokeCap.Round)
                    drawArc(
                        color = accent.copy(alpha = 0.18f),
                        startAngle = 140f,
                        sweepAngle = 260f,
                        useCenter = false,
                        style = stroke
                    )
                    drawArc(
                        brush = Brush.sweepGradient(listOf(accent.copy(alpha = 0.65f), accent)),
                        startAngle = 140f,
                        sweepAngle = 260f * progress,
                        useCenter = false,
                        style = stroke
                    )
                }
                Text(
                    text = valueText,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 15.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = subtitle,
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun TelemetryKeyValue(label: String, value: String) {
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
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
