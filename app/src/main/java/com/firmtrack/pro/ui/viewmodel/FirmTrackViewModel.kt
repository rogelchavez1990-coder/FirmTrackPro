package com.firmtrack.pro.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.firmtrack.pro.data.AppDestination
import com.firmtrack.pro.data.AppSettings
import com.firmtrack.pro.data.DeviceCategory
import com.firmtrack.pro.data.DeviceInspector
import com.firmtrack.pro.data.FirmwareRecord
import com.firmtrack.pro.data.FirmwareRepository
import com.firmtrack.pro.data.HistoryFilter
import com.firmtrack.pro.data.HomeFilter
import com.firmtrack.pro.data.LocalDeviceDiagnostics
import com.firmtrack.pro.data.SamsungFotaClient
import com.firmtrack.pro.data.SamsungIconStyle
import com.firmtrack.pro.data.SamsungModelCatalog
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
    val celebrationTick: Int = 0,
    val scanWaveTick: Int = 0
)

private data class NavSlice(
    val destination: AppDestination,
    val selectedDeviceId: String?,
    val homeFilter: HomeFilter,
    val historyFilter: HistoryFilter
)

private data class FxSlice(
    val isScanning: Boolean,
    val bannerMessage: String?,
    val celebrationTick: Int,
    val scanWaveTick: Int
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
    private val _scanWaveTick = MutableStateFlow(0)

    private val navSlice = combine(
        _destination,
        _selectedDeviceId,
        _homeFilter,
        _historyFilter
    ) { dest, devId, hFilter, histFilter ->
        NavSlice(dest, devId, hFilter, histFilter)
    }

    private val fxSlice = combine(
        _isScanning,
        _bannerMessage,
        _celebrationTick,
        _scanWaveTick
    ) { scanning, banner, celeb, wave ->
        FxSlice(scanning, banner, celeb, wave)
    }

    val uiState: StateFlow<FirmTrackUiState> = combine(
        repository.devicesFlow,
        repository.historyFlow,
        repository.settingsFlow,
        navSlice,
        fxSlice
    ) { devices, history, settings, nav, fx ->
        FirmTrackUiState(
            currentDestination = nav.destination,
            selectedDeviceId = nav.selectedDeviceId,
            devices = devices,
            history = history,
            settings = settings,
            homeFilter = nav.homeFilter,
            historyFilter = nav.historyFilter,
            isScanning = fx.isScanning,
            bannerMessage = fx.bannerMessage,
            celebrationTick = fx.celebrationTick,
            scanWaveTick = fx.scanWaveTick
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

    private fun postBanner(msg: String) {
        viewModelScope.launch {
            _bannerMessage.value = msg
            delay(3200)
            if (_bannerMessage.value == msg) {
                _bannerMessage.value = null
            }
        }
    }

    fun detectAndTrackCurrentPhone(customDiag: LocalDeviceDiagnostics? = null) {
        viewModelScope.launch {
            val diag = customDiag ?: DeviceInspector.inspect(getApplication())
            val safeCsc = if (diag.cscCode.length == 3 && !diag.cscCode.contains("?")) diag.cscCode else "TPA"
            val list = repository.getDevicesSnapshot()
            val now = System.currentTimeMillis()
            val existing = list.find {
                it.isLocalDevice || (it.modelCode.equals(diag.modelCode, ignoreCase = true) &&
                    it.csc.equals(safeCsc, ignoreCase = true))
            }

            if (existing != null) {
                val updated = list.map { d ->
                    if (d.id == existing.id) {
                        d.copy(
                            name = diag.marketingName,
                            modelCode = diag.modelCode,
                            csc = safeCsc,
                            category = diag.detectedCategory,
                            iconStyle = diag.iconStyle,
                            isLocalDevice = true,
                            isEnabled = true,
                            installedBuild = diag.pdaBuild,
                            androidVersion = diag.androidVersion,
                            oneUiVersion = diag.oneUiVersion
                        )
                    } else d
                }
                repository.saveDevices(updated)
                postBanner("Synced ${diag.modelCode} ($safeCsc)")
                scanSingleDevice(existing.id)
            } else {
                val newId = "dev_this_phone_${UUID.randomUUID().toString().take(6)}"
                val created = TrackedDevice(
                    id = newId,
                    name = diag.marketingName,
                    modelCode = diag.modelCode,
                    csc = safeCsc,
                    category = diag.detectedCategory,
                    iconStyle = diag.iconStyle,
                    isLocalDevice = true,
                    isEnabled = true,
                    hasVerifiedBaseline = false,
                    installedBuild = diag.pdaBuild,
                    status = UpdateStatus.PENDING,
                    latestBuild = diag.pdaBuild,
                    fullVersion = diag.pdaBuild,
                    androidVersion = diag.androidVersion,
                    oneUiVersion = diag.oneUiVersion,
                    patchDate = "Patch ${diag.securityPatch}",
                    detectedAtMillis = now,
                    lastCheckedAtMillis = 0L,
                    history = emptyList()
                )
                repository.saveDevices(listOf(created) + list)
                _destination.value = AppDestination.HOME
                postBanner("Added ${diag.marketingName} (${diag.modelCode} • $safeCsc)")
                scanSingleDevice(newId)
            }
        }
    }

    fun scanAllEnabledDevices() {
        if (_isScanning.value) return
        viewModelScope.launch {
            _scanWaveTick.value += 1
            _isScanning.value = true
            val currentDevices = repository.getDevicesSnapshot()
            val enabled = currentDevices.filter { it.isEnabled }
            if (enabled.isEmpty()) {
                _isScanning.value = false
                postBanner("No enabled devices to scan")
                return@launch
            }

            val now = System.currentTimeMillis()
            var completed = 0
            var newFound = 0
            var baselinesSet = 0
            var failed = 0
            val settings = repository.getSettingsSnapshot()

            val updated = currentDevices.map { device ->
                if (!device.isEnabled) {
                    device
                } else {
                    val wasUnverified = !device.hasVerifiedBaseline
                    val result = SamsungFotaClient.fetchLatestFirmware(device.modelCode, device.csc)
                    if (!result.success) {
                        failed++
                        device.copy(
                            status = UpdateStatus.FAILED,
                            lastCheckedAtMillis = now,
                            errorMessage = result.errorMessage
                        )
                    } else {
                        completed++
                        val (nextDev, isTrulyNew) = AutoScanWorker.applyFotaResult(device, result, now)
                        if (isTrulyNew) {
                            newFound++
                            if (settings.notificationsEnabled) {
                                NotificationHelper.showOtaAlert(getApplication(), nextDev, result.latestBuild)
                            }
                        } else if (wasUnverified) {
                            baselinesSet++
                        }
                        nextDev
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
                summaryNote = when {
                    newFound > 0 -> "$newFound new OTA captured"
                    baselinesSet > 0 -> "Baseline verified for $baselinesSet device(s)"
                    failed > 0 -> "$failed failed FOTA query"
                    else -> "Manual scan completed"
                }
            )
            repository.saveHistory(listOf(session) + repository.getHistorySnapshot())
            repository.saveSettings(
                settings.copy(
                    lastScanMillis = now,
                    nextScanMillis = now + settings.intervalMinutes * 60_000L
                )
            )

            _isScanning.value = false
            when {
                newFound > 0 -> {
                    _celebrationTick.value += 1
                    postBanner("New OTA available for $newFound device(s)!")
                }
                baselinesSet > 0 && failed == 0 -> {
                    postBanner("Initial baseline verified ($completed up to date)")
                }
                failed > 0 -> {
                    postBanner("Scan done: $completed OK, $failed failed (check model/CSC)")
                }
                else -> {
                    postBanner("All $completed device(s) up to date")
                }
            }
        }
    }

    fun scanSingleDevice(deviceId: String) {
        if (_isScanning.value) return
        viewModelScope.launch {
            _scanWaveTick.value += 1
            _isScanning.value = true
            val now = System.currentTimeMillis()
            val list = repository.getDevicesSnapshot()
            val target = list.find { it.id == deviceId }
            if (target == null) {
                _isScanning.value = false
                return@launch
            }
            val wasUnverified = !target.hasVerifiedBaseline
            val result = SamsungFotaClient.fetchLatestFirmware(target.modelCode, target.csc)
            var foundNew = false
            val updatedList = list.map { d ->
                if (d.id != deviceId) d
                else if (!result.success) {
                    d.copy(status = UpdateStatus.FAILED, lastCheckedAtMillis = now, errorMessage = result.errorMessage)
                } else {
                    val (nextDev, isNew) = AutoScanWorker.applyFotaResult(d, result, now)
                    foundNew = isNew
                    if (isNew) {
                        _celebrationTick.value += 1
                        NotificationHelper.showOtaAlert(getApplication(), nextDev, result.latestBuild)
                    }
                    nextDev
                }
            }
            repository.saveDevices(updatedList)
            _isScanning.value = false
            postBanner(
                when {
                    !result.success -> result.errorMessage ?: "FOTA check failed"
                    foundNew -> "New OTA found: ${result.latestBuild}"
                    wasUnverified -> "Baseline verified: ${result.latestBuild}"
                    else -> "${target.name} is up to date"
                }
            )
        }
    }

    fun markDeviceUpToDate(deviceId: String) {
        viewModelScope.launch {
            val list = repository.getDevicesSnapshot()
            repository.saveDevices(
                list.map { d ->
                    if (d.id == deviceId) {
                        d.copy(
                            status = UpdateStatus.UP_TO_DATE,
                            installedBuild = d.latestBuild,
                            newBadgeClearsAtMillis = null
                        )
                    } else d
                }
            )
            postBanner("Marked as installed / up to date")
        }
    }

    fun simulateLiveOtaCapture(majorUpdate: Boolean = true) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val list = repository.getDevicesSnapshot()
            val target = list.firstOrNull { it.isEnabled } ?: list.firstOrNull() ?: return@launch

            val prefix = target.modelCode.removePrefix("SM-")
            val nextBuild = if (majorUpdate) "${prefix}XXU8EZL1" else "${prefix}XXS8EZL2"
            val fullVer = "$nextBuild/${prefix}OXM8EZL1/$nextBuild"
            val kind = if (majorUpdate) UpdateKind.MAJOR_ONE_UI else UpdateKind.SECURITY_PATCH
            val rec = FirmwareRecord(
                id = UUID.randomUUID().toString(),
                buildNumber = nextBuild,
                fullVersion = fullVer,
                androidVersion = "Android 16",
                oneUiVersion = "One UI 8.5",
                patchDate = "Patch Dec 2026",
                updateKind = kind,
                detectedAtMillis = now,
                isLatest = true
            )

            val updatedTarget = target.copy(
                hasVerifiedBaseline = true,
                status = UpdateStatus.NEW_UPDATE,
                latestBuild = nextBuild,
                fullVersion = fullVer,
                androidVersion = "Android 16",
                oneUiVersion = "One UI 8.5",
                patchDate = "Patch Dec 2026",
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
                summaryNote = "Simulated One UI 8.5 ($nextBuild)"
            )
            repository.saveHistory(listOf(session) + repository.getHistorySnapshot())

            NotificationHelper.showOtaAlert(getApplication(), updatedTarget, nextBuild)
            _celebrationTick.value += 1
            postBanner("Simulated OTA: $nextBuild (One UI 8.5)")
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
        category: DeviceCategory,
        iconStyle: SamsungIconStyle
    ) {
        viewModelScope.launch {
            val cleanModel = modelCode.trim().uppercase()
            val cleanCsc = csc.trim().uppercase()
            val now = System.currentTimeMillis()
            val list = repository.getDevicesSnapshot()

            if (existingId != null) {
                var modelOrCscChanged = false
                repository.saveDevices(
                    list.map { d ->
                        if (d.id == existingId) {
                            modelOrCscChanged = !d.modelCode.equals(cleanModel, ignoreCase = true) ||
                                !d.csc.equals(cleanCsc, ignoreCase = true)
                            if (modelOrCscChanged) {
                                // Reset stale firmware completely so old build never leaks to new model!
                                d.copy(
                                    name = name.trim(),
                                    modelCode = cleanModel,
                                    csc = cleanCsc,
                                    category = category,
                                    iconStyle = iconStyle,
                                    isLocalDevice = false,
                                    hasVerifiedBaseline = false,
                                    installedBuild = "",
                                    status = UpdateStatus.PENDING,
                                    latestBuild = "",
                                    fullVersion = "",
                                    androidVersion = "",
                                    oneUiVersion = "",
                                    patchDate = "",
                                    errorMessage = null,
                                    newBadgeClearsAtMillis = null,
                                    history = emptyList()
                                )
                            } else {
                                d.copy(
                                    name = name.trim(),
                                    category = category,
                                    iconStyle = iconStyle
                                )
                            }
                        } else d
                    }
                )
                postBanner(if (modelOrCscChanged) "Updated & verifying FOTA baseline..." else "Device updated")
                if (modelOrCscChanged) {
                    scanSingleDevice(existingId)
                }
            } else {
                val newId = UUID.randomUUID().toString()
                val created = TrackedDevice(
                    id = newId,
                    name = name.trim(),
                    modelCode = cleanModel,
                    csc = cleanCsc,
                    category = category,
                    iconStyle = iconStyle,
                    isLocalDevice = false,
                    isEnabled = true,
                    hasVerifiedBaseline = false,
                    installedBuild = "",
                    status = UpdateStatus.PENDING,
                    latestBuild = "",
                    fullVersion = "",
                    androidVersion = "",
                    oneUiVersion = "",
                    patchDate = "",
                    detectedAtMillis = now,
                    lastCheckedAtMillis = 0L,
                    history = emptyList()
                )
                repository.saveDevices(listOf(created) + list)
                postBanner("$name added — checking Samsung FOTA...")
                scanSingleDevice(newId)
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
            postBanner("Device deleted")
        }
    }

    fun deleteAllDevices() {
        viewModelScope.launch {
            repository.saveDevices(emptyList())
            _selectedDeviceId.value = null
            postBanner("All devices removed")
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
            NotificationHelper.showOtaAlert(
                getApplication(),
                device,
                device.latestBuild.ifBlank { "${device.modelCode.removePrefix("SM-")}XXU8EZK1" }
            )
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

    fun notifyBuildCopied(build: String) {
        postBanner("Copied $build")
    }

    companion object {
        fun formatInterval(minutes: Int): String = when {
            minutes < 60 -> "${minutes}m"
            minutes == 60 -> "1h"
            else -> "${minutes / 60}h"
        }
    }
}
