package com.firmtrack.pro

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.firmtrack.pro.data.AppDestination
import com.firmtrack.pro.data.ThemeMode
import com.firmtrack.pro.data.UpdateStatus
import com.firmtrack.pro.ui.graphics.AuroraGpuBackground
import com.firmtrack.pro.ui.graphics.FloatingGlassNavigationDock
import com.firmtrack.pro.ui.graphics.OtaCelebrationParticles
import com.firmtrack.pro.ui.graphics.RadarShockwaveOverlay
import com.firmtrack.pro.ui.graphics.RadialQuickActionMenu
import com.firmtrack.pro.ui.screens.DeviceDetailScreen
import com.firmtrack.pro.ui.screens.DeviceDiagnosticsSheet
import com.firmtrack.pro.ui.screens.DeviceEditorBottomSheet
import com.firmtrack.pro.ui.screens.DevicesScreen
import com.firmtrack.pro.ui.screens.HistoryScreen
import com.firmtrack.pro.ui.screens.HomeScreen
import com.firmtrack.pro.ui.screens.SettingsScreen
import com.firmtrack.pro.ui.theme.EmeraldDeep
import com.firmtrack.pro.ui.theme.FirmTrackTheme
import com.firmtrack.pro.ui.viewmodel.FirmTrackViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: FirmTrackViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        intent?.getStringExtra("device_id")?.let { devId ->
            viewModel.openDeviceDetail(devId)
        }

        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()

            FirmTrackTheme(themeMode = state.settings.themeMode) {
                FirmTrackRoot(viewModel = viewModel)
            }
        }
    }
}

@Composable
private fun FirmTrackRoot(viewModel: FirmTrackViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val systemDark = isSystemInDarkTheme()
    val isDark = when (state.settings.themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK, ThemeMode.OLED -> true
        ThemeMode.SYSTEM -> systemDark
    }

    var editingFromDetail by remember { mutableStateOf(false) }
    var showRadialMenu by remember { mutableStateOf(false) }
    var showDiagnosticsSheet by remember { mutableStateOf(false) }

    val selectedDevice = state.devices.find { it.id == state.selectedDeviceId }

    BackHandler(enabled = showRadialMenu || selectedDevice != null) {
        if (showRadialMenu) {
            showRadialMenu = false
        } else {
            viewModel.closeDeviceDetail()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Real-time GPU AGSL Aurora Background
        AuroraGpuBackground(
            isDark = isDark,
            shadersEnabled = state.settings.gpuShadersEnabled,
            modifier = Modifier.fillMaxSize()
        )

        // Shared Element Morphing Navigation Container
        SharedTransitionLayout(modifier = Modifier.fillMaxSize()) {
            AnimatedContent(
                targetState = Pair(state.currentDestination, selectedDevice?.id),
                transitionSpec = {
                    (fadeIn(tween(260)) + scaleIn(
                        initialScale = 0.96f,
                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
                    )).togetherWith(fadeOut(tween(180)))
                },
                label = "main_nav_transition"
            ) { (dest, detailId) ->
                val detailDevice = state.devices.find { it.id == detailId }
                if (detailDevice != null) {
                    DeviceDetailScreen(
                        device = detailDevice,
                        isScanning = state.isScanning,
                        sharedTransitionScope = this@SharedTransitionLayout,
                        animatedVisibilityScope = this,
                        onBack = { viewModel.closeDeviceDetail() },
                        onEdit = { editingFromDetail = true },
                        onDelete = { viewModel.deleteDevice(detailDevice.id) },
                        onRefresh = { viewModel.scanSingleDevice(detailDevice.id) },
                        onCopiedBuild = viewModel::notifyBuildCopied,
                        onMarkUpToDate = { viewModel.markDeviceUpToDate(detailDevice.id) }
                    )
                } else {
                    when (dest) {
                        AppDestination.HOME -> HomeScreen(
                            devices = state.devices,
                            settings = state.settings,
                            activeFilter = state.homeFilter,
                            isScanning = state.isScanning,
                            sharedTransitionScope = this@SharedTransitionLayout,
                            animatedVisibilityScope = this,
                            onFilterSelected = viewModel::setHomeFilter,
                            onRefresh = viewModel::scanAllEnabledDevices,
                            onOpenAutoScanSettings = { viewModel.selectDestination(AppDestination.SETTINGS) },
                            onDeviceClick = viewModel::openDeviceDetail,
                            onOpenDiagnostics = { showDiagnosticsSheet = true }
                        )

                        AppDestination.DEVICES -> DevicesScreen(
                            devices = state.devices,
                            onToggleDevice = viewModel::toggleDeviceEnabled,
                            onDeviceClick = viewModel::openDeviceDetail,
                            onDeleteDevice = viewModel::deleteDevice,
                            onDeleteAllDevices = viewModel::deleteAllDevices,
                            onUpsertDevice = viewModel::upsertDevice
                        )

                        AppDestination.HISTORY -> HistoryScreen(
                            sessions = state.history,
                            activeFilter = state.historyFilter,
                            onFilterSelected = viewModel::setHistoryFilter,
                            onClearHistory = viewModel::clearHistory
                        )

                        AppDestination.SETTINGS -> SettingsScreen(
                            settings = state.settings,
                            onUpdateAutoScan = viewModel::updateAutoScan,
                            onUpdateNotifications = viewModel::updateNotifications,
                            onUpdateTheme = viewModel::updateTheme,
                            onUpdateGraphics = viewModel::updateGraphicsOptions,
                            onSendTestAlert = viewModel::sendTestOtaNotification,
                            onSimulateOtaCapture = viewModel::simulateLiveOtaCapture,
                            onExportBackup = viewModel::exportBackup,
                            onImportBackup = viewModel::importBackup
                        )
                    }
                }
            }
        }

        // Radar shockwave + active laser sweep during FOTA scans
        RadarShockwaveOverlay(
            scanTriggerKey = state.scanWaveTick,
            isScanning = state.isScanning,
            modifier = Modifier.fillMaxSize()
        )

        // Particle burst celebration when new OTA is captured
        OtaCelebrationParticles(
            triggerKey = state.celebrationTick,
            modifier = Modifier.fillMaxSize()
        )

        // Floating Glassmorphic Bottom Navigation Dock
        AnimatedVisibility(
            visible = selectedDevice == null && !showRadialMenu,
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            FloatingGlassNavigationDock(
                currentDestination = state.currentDestination,
                newUpdatesCount = state.devices.count { it.isEnabled && it.status == UpdateStatus.NEW_UPDATE },
                isScanning = state.isScanning,
                hapticsEnabled = state.settings.hapticFeedbackEnabled,
                onSelect = viewModel::selectDestination,
                onQuickScan = viewModel::scanAllEnabledDevices,
                onOpenRadialMenu = { showRadialMenu = true }
            )
        }

        // Magnetic Radial Quick-Command Menu (Long-Press Radar Orb)
        RadialQuickActionMenu(
            visible = showRadialMenu,
            onDismiss = { showRadialMenu = false },
            onTurboScan = viewModel::scanAllEnabledDevices,
            onDetectThisPhone = { viewModel.detectAndTrackCurrentPhone() },
            onOpenDiagnostics = { showDiagnosticsSheet = true },
            onSimulateMajorOta = { viewModel.simulateLiveOtaCapture(true) }
        )

        // Floating Top Status Pill Banner
        AnimatedVisibility(
            visible = state.bannerMessage != null,
            enter = slideInVertically { -it } + fadeIn(),
            exit = slideOutVertically { -it } + fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = EmeraldDeep,
                shadowElevation = 10.dp
            ) {
                Text(
                    text = state.bannerMessage.orEmpty(),
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                )
            }
        }
    }

    if (editingFromDetail && selectedDevice != null) {
        DeviceEditorBottomSheet(
            initial = selectedDevice,
            onDismiss = { editingFromDetail = false },
            onDelete = {
                viewModel.deleteDevice(selectedDevice.id)
                editingFromDetail = false
            },
            onSave = { name, model, csc, cat, style ->
                viewModel.upsertDevice(selectedDevice.id, name, model, csc, cat, style)
                editingFromDetail = false
            }
        )
    }

    if (showDiagnosticsSheet) {
        DeviceDiagnosticsSheet(
            shadersEnabled = state.settings.gpuShadersEnabled,
            onDismiss = { showDiagnosticsSheet = false },
            onTrackThisDevice = { diag -> viewModel.detectAndTrackCurrentPhone(diag) }
        )
    }
}
