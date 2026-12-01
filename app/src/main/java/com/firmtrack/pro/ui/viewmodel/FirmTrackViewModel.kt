package com.firmtrack.pro.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.firmtrack.pro.data.AppDestination
import com.firmtrack.pro.data.AppSettings
import com.firmtrack.pro.data.DeviceCategory
import com.firmtrack.pro.data.FirmwareRecord
import com.firmtrack.pro.data.FirmwareRepository
import com.firmtrack.pro.data.HistoryFilter
import com.firmtrack.pro.data.HomeFilter
import com.firmtrack.pro.data.SamsungFotaClient
import com.firmtrack.pro.data.ScanSession
import com.firmtrack.pro.data.ThemeMode
import com.firmtrack.pro.data.TrackedDevice
import com.firmtrack.pro.data.UpdateKind
import com.firmtrack.pro.data.UpdateStatus
import com.firmtrack.pro.worker.AutoScanWorker
import com.firmtrack.pro.worker.NotificationHelper
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

data class FirmTrackUiState(
    val currentDestination: AppDestination = AppDestination.HOME,
    val selectedDeviceId: String? = null,
    val devices: List<TrackedDevice> = emptyList(),
    val history: List<ScanSession> = emptyList(),
    val settings: AppSettings = AppSettings(),
    val homeFilter: HomeFilter = HomeFilter.ALL,
    val historyFilter: HistoryFilter = HistoryFilter.ALL,
    val isScanning: Boolean = false,
    val bannerMessage: String? = null,
    val celebrationTick: Int = 0
)

class FirmTrackViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = FirmwareRepository(application.applicationContext)

    private val _destination = MutableStateFlow(AppDestination.HOME)
    private val _selectedDeviceId = MutableStateFlow<String?>(null)
    private val _homeFilter = MutableStateFlow(HomeFilter.ALL)
    private val _historyFilter = MutableStateFlow(HistoryFilter.ALL)
    private val _isScanning = MutableStateFlow(false)
    private val _bannerMessage = MutableStateFlow<String?>(null)
    private val _celebrationTick = MutableStateFlow(0)

    val uiState: StateFlow<FirmTrackUiState> = combine(
        repository.devicesFlow,
        repository.historyFlow,
        repository.settingsFlow,
        _destination,
        _selectedDeviceId,
        _homeFilter,
        _historyFilter,
        _isScanning,
        _bannerMessage,
        _celebrationTick
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        FirmTrackUiState(
            devices = values[0] as List<TrackedDevice>,
            history = values[1] as List<ScanSession>,
            settings = values[2] as AppSettings,
            currentDestination = values[3] as AppDestination,
            selectedDeviceId = values[4] as String?,
            homeFilter = values[5] as HomeFilter,
            historyFilter = values[6] as HistoryFilter,
            isScanning = values[7] as Boolean,
            bannerMessage = values[8] as String?,
            celebrationTick = values[9] as Int
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = FirmTrackUiState()
    )

    fun selectDestination(dest: AppDestination) {
        _selectedDeviceId.value = null
        _destination.value = dest
    }

    fun openDeviceDetail(deviceId: String) {
        _selectedDeviceId.value = deviceId
    }

    fun closeDeviceDetail() {
        _selectedDeviceId.value = null
    }

    fun setHomeFilter(filter: HomeFilter) {
        _homeFilter.value = filter
    }

    fun setHistoryFilter(filter: HistoryFilter) {
        _historyFilter.value = filter
    }

    fun clearBanner() {
        _bannerMessage.value = null
    }

    private fun postBanner(msg: String) {
        viewModelScope.launch {
            _bannerMessage.value = msg
            delay(3200)
            if (_bannerMessage.value == msg) {
                _bannerMessage.value = null
            }
        }
    }

    fun scanAllEnabledDevices() {
        if (_isScanning.value) return
        viewModelScope.launch {
            _isScanning.value = true
            val currentDevices = repository.getDevicesSnapshot()
            val enabled = currentDevices.filter { it.isEnabled }
            if (enabled.isEmpty()) {
                _isScanning.value = false
                postBanner("No enabled devices to scan")
                return@launch
            }

            // Short visual polish so radar sweep is perceptible even on ultra-fast Wi-Fi
            delay(650)

            val now = System.currentTimeMillis()
            var completed = 0
            var newFound = 0
            var failed = 0
            val settings = repository.getSettingsSnapshot()

            val updated = currentDevices.map { device ->
                if (!device.isEnabled) {
                    device
                } else {
                    val result = SamsungFotaClient.fetchLatestFirmware(device)
                    if (!result.success) {
                        failed++
                        device.copy(
                            status = UpdateStatus.FAILED,
                            lastCheckedAtMillis = now,
                            errorMessage = result.errorMessage
                        )
                    } else {
                        completed++
                        if (result.isNewComparedToPrevious) {
                            newFound++
                            if (settings.notificationsEnabled) {
                                NotificationHelper.showOtaAlert(
                                    getApplication(),
                                    device.copy(updateKind = result.updateKind),
                                    result.latestBuild
                                )
                            }
                            val rec = FirmwareRecord(
                                id = UUID.randomUUID().toString(),
                                buildNumber = result.latestBuild,
                                fullVersion = result.fullVersion,
                                androidVersion = result.androidVersion,
                                oneUiVersion = result.oneUiVersion,
                                patchDate = result.patchDate,
                                updateKind = result.updateKind,
                                detectedAtMillis = now,
                                isLatest = true
                            )
                            device.copy(
                                status = UpdateStatus.NEW_UPDATE,
                                latestBuild = result.latestBuild,
                                fullVersion = result.fullVersion,
                                patchDate = result.patchDate,
                                updateKind = result.updateKind,
                                detectedAtMillis = now,
                                lastCheckedAtMillis = now,
                                newBadgeClearsAtMillis = now + 86_400_000L,
                                errorMessage = null,
                                history = listOf(rec) + device.history.map { it.copy(isLatest = false) }
                            )
                        } else {
                            device.copy(
                                lastCheckedAtMillis = now,
                                errorMessage = null
                            )
                        }
                    }
                }
            }

            repository.saveDevices(updated)

            val lead = enabled.first()
            val session = ScanSession(
                id = UUID.randomUUID().toString(),
                timestampMillis = now,
                totalScanned = enabled.size,
                completedCount = completed,
                newUpdatesCount = newFound,
                failedCount = failed,
                leadModel = lead.modelCode,
                leadCsc = lead.csc,
                extraDevicesCount = (enabled.size - 1).coerceAtLeast(0),
                summaryNote = if (newFound > 0) "$newFound new OTA captured" else "Manual scan completed"
            )
            repository.saveHistory(listOf(session) + repository.getHistorySnapshot())
            repository.saveSettings(
                settings.copy(
                    lastScanMillis = now,
                    nextScanMillis = now + settings.intervalMinutes * 60_000L
                )
            )

            _isScanning.value = false
            if (newFound > 0) {
                _celebrationTick.value += 1
                postBanner("New firmware captured for $newFound device(s)!")
            } else if (failed > 0) {
                postBanner("Scan finished: $completed OK, $failed failed")
            } else {
                postBanner("All ${enabled.size} devices checked & up to date")
            }
        }
    }

    fun scanSingleDevice(deviceId: String) {
        if (_isScanning.value) return
        viewModelScope.launch {
            _isScanning.value = true
            delay(500)
            val now = System.currentTimeMillis()
            val list = repository.getDevicesSnapshot()
            val target = list.find { it.id == deviceId }
            if (target == null) {
                _isScanning.value = false
                return@launch
            }
            val result = SamsungFotaClient.fetchLatestFirmware(target)
            val updatedList = list.map { d ->
                if (d.id != deviceId) d
                else if (!result.success) {
                    d.copy(status = UpdateStatus.FAILED, lastCheckedAtMillis = now, errorMessage = result.errorMessage)
                } else if (result.isNewComparedToPrevious) {
                    val rec = FirmwareRecord(
                        id = UUID.randomUUID().toString(),
                        buildNumber = result.latestBuild,
                        fullVersion = result.fullVersion,
                        androidVersion = result.androidVersion,
                        oneUiVersion = result.oneUiVersion,
                        patchDate = result.patchDate,
                        updateKind = result.updateKind,
                        detectedAtMillis = now,
                        isLatest = true
                    )
                    _celebrationTick.value += 1
                    NotificationHelper.showOtaAlert(getApplication(), d, result.latestBuild)
                    d.copy(
                        status = UpdateStatus.NEW_UPDATE,
                        latestBuild = result.latestBuild,
                        fullVersion = result.fullVersion,
                        patchDate = result.patchDate,
                        updateKind = result.updateKind,
                        detectedAtMillis = now,
                        lastCheckedAtMillis = now,
                        newBadgeClearsAtMillis = now + 86_400_000L,
                        errorMessage = null,
                        history = listOf(rec) + d.history.map { it.copy(isLatest = false) }
                    )
                } else {
                    d.copy(lastCheckedAtMillis = now, errorMessage = null)
                }
            }
            repository.saveDevices(updatedList)
            _isScanning.value = false
            postBanner(if (result.success) "${target.name} checked" else "Check failed: ${result.errorMessage}")
        }
    }

    /**
     * Lets the user immediately preview a live Major One UI / Security OTA detection,
     * particle celebration, emerald glowing card, and lock-screen notification.
     */
    fun simulateLiveOtaCapture(majorUpdate: Boolean = true) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val list = repository.getDevicesSnapshot()
            val target = list.firstOrNull { it.isEnabled } ?: list.firstOrNull() ?: return@launch

            val nextBuild = if (majorUpdate) {
                "${target.modelCode.removePrefix("SM-")}XXUAGZL1"
            } else {
                "${target.modelCode.removePrefix("SM-")}XXS7BZM2"
            }
            val fullVer = "$nextBuild/${target.modelCode.removePrefix("SM-")}OXM7BZM2/$nextBuild"
            val kind = if (majorUpdate) UpdateKind.MAJOR_ONE_UI else UpdateKind.SECURITY_PATCH
            val rec = FirmwareRecord(
                id = UUID.randomUUID().toString(),
                buildNumber = nextBuild,
                fullVersion = fullVer,
                androidVersion = "Android 17",
                oneUiVersion = "One UI 9.1",
                patchDate = "Patch Dec 5, 2026",
                updateKind = kind,
                detectedAtMillis = now,
                isLatest = true
            )

            val updatedTarget = target.copy(
                status = UpdateStatus.NEW_UPDATE,
                latestBuild = nextBuild,
                fullVersion = fullVer,
                androidVersion = "Android 17",
                oneUiVersion = "One UI 9.1",
                patchDate = "Patch Dec 5, 2026",
                updateKind = kind,
                detectedAtMillis = now,
                lastCheckedAtMillis = now,
                newBadgeClearsAtMillis = now + 86_400_000L,
                errorMessage = null,
                history = listOf(rec) + target.history.map { it.copy(isLatest = false) }
            )

            repository.saveDevices(list.map { if (it.id == target.id) updatedTarget else it })

            val session = ScanSession(
                id = UUID.randomUUID().toString(),
                timestampMillis = now,
                totalScanned = list.count { it.isEnabled }.coerceAtLeast(1),
                completedCount = list.count { it.isEnabled }.coerceAtLeast(1),
                newUpdatesCount = 1,
                failedCount = 0,
                leadModel = target.modelCode,
                leadCsc = target.csc,
                extraDevicesCount = (list.count { it.isEnabled } - 1).coerceAtLeast(0),
                summaryNote = "Captured $nextBuild"
            )
            repository.saveHistory(listOf(session) + repository.getHistorySnapshot())

            NotificationHelper.showOtaAlert(getApplication(), updatedTarget, nextBuild)
            _celebrationTick.value += 1
            postBanner("New OTA captured: $nextBuild")
        }
    }

    fun toggleDeviceEnabled(deviceId: String, enabled: Boolean) {
        viewModelScope.launch {
            val list = repository.getDevicesSnapshot()
            repository.saveDevices(list.map { if (it.id == deviceId) it.copy(isEnabled = enabled) else it })
        }
    }

    fun upsertDevice(
        existingId: String?,
        name: String,
        modelCode: String,
        csc: String,
        category: DeviceCategory
    ) {
        viewModelScope.launch {
            val cleanModel = modelCode.trim().uppercase()
            val cleanCsc = csc.trim().uppercase()
            val now = System.currentTimeMillis()
            val list = repository.getDevicesSnapshot()

            if (existingId != null) {
                repository.saveDevices(
                    list.map { d ->
                        if (d.id == existingId) {
                            d.copy(
                                name = name.trim(),
                                modelCode = cleanModel,
                                csc = cleanCsc,
                                category = category
                            )
                        } else d
                    }
                )
                postBanner("Device updated")
            } else {
                val basePrefix = cleanModel.removePrefix("SM-")
                val initialBuild = "${basePrefix}XXU1AZK1"
                val fullVer = "$initialBuild/${basePrefix}OXM1AZK1/$initialBuild"
                val created = TrackedDevice(
                    id = UUID.randomUUID().toString(),
                    name = name.trim(),
                    modelCode = cleanModel,
                    csc = cleanCsc,
                    category = category,
                    isEnabled = true,
                    status = UpdateStatus.UP_TO_DATE,
                    latestBuild = initialBuild,
                    fullVersion = fullVer,
                    androidVersion = "Android 17",
                    oneUiVersion = "One UI 9",
                    patchDate = "Patch Nov 5, 2026",
                    updateKind = UpdateKind.SECURITY_PATCH,
                    detectedAtMillis = now,
                    lastCheckedAtMillis = now,
                    history = listOf(
                        FirmwareRecord(
                            id = UUID.randomUUID().toString(),
                            buildNumber = initialBuild,
                            fullVersion = fullVer,
                            androidVersion = "Android 17",
                            oneUiVersion = "One UI 9",
                            patchDate = "Patch Nov 5, 2026",
                            updateKind = UpdateKind.SECURITY_PATCH,
                            detectedAtMillis = now,
                            isLatest = true
                        )
                    )
                )
                repository.saveDevices(listOf(created) + list)
                postBanner("$name added to tracker")
            }
        }
    }

    fun deleteDevice(deviceId: String) {
        viewModelScope.launch {
            val list = repository.getDevicesSnapshot()
            repository.saveDevices(list.filterNot { it.id == deviceId })
            if (_selectedDeviceId.value == deviceId) {
                _selectedDeviceId.value = null
            }
            postBanner("Device removed")
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            repository.saveHistory(emptyList())
            postBanner("Scan history cleared")
        }
    }

    fun updateAutoScan(enabled: Boolean, intervalMinutes: Int) {
        viewModelScope.launch {
            val current = repository.getSettingsSnapshot()
            val updated = current.copy(
                autoScanEnabled = enabled,
                intervalMinutes = intervalMinutes,
                nextScanMillis = System.currentTimeMillis() + intervalMinutes * 60_000L
            )
            repository.saveSettings(updated)
            AutoScanWorker.schedule(getApplication(), enabled, intervalMinutes)
            postBanner(
                if (enabled) "Auto-Scan set to every ${formatInterval(intervalMinutes)}"
                else "Background Auto-Scan paused"
            )
        }
    }

    fun updateNotifications(enabled: Boolean, majorOnly: Boolean) {
        viewModelScope.launch {
            val current = repository.getSettingsSnapshot()
            repository.saveSettings(
                current.copy(notificationsEnabled = enabled, notifyMajorOnly = majorOnly)
            )
        }
    }

    fun updateTheme(mode: ThemeMode) {
        viewModelScope.launch {
            val current = repository.getSettingsSnapshot()
            repository.saveSettings(current.copy(themeMode = mode))
        }
    }

    fun updateGraphicsOptions(shadersEnabled: Boolean, hapticsEnabled: Boolean) {
        viewModelScope.launch {
            val current = repository.getSettingsSnapshot()
            repository.saveSettings(
                current.copy(
                    gpuShadersEnabled = shadersEnabled,
                    hapticFeedbackEnabled = hapticsEnabled
                )
            )
        }
    }

    fun sendTestOtaNotification() {
        viewModelScope.launch {
            val device = repository.getDevicesSnapshot().firstOrNull() ?: return@launch
            NotificationHelper.showOtaAlert(getApplication(), device, device.latestBuild)
            postBanner("Test OTA notification sent")
        }
    }

    fun exportBackup(onReady: (String) -> Unit) {
        viewModelScope.launch {
            val json = repository.exportFullBackupJson()
            onReady(json)
            postBanner("Backup JSON copied to clipboard")
        }
    }

    fun importBackup(json: String) {
        viewModelScope.launch {
            val ok = repository.importFullBackupJson(json)
            postBanner(if (ok) "Backup restored successfully" else "Invalid backup JSON")
        }
    }

    companion object {
        fun formatInterval(minutes: Int): String = when {
            minutes < 60 -> "${minutes}m"
            minutes == 60 -> "1h"
            else -> "${minutes / 60}h"
        }
    }
}
