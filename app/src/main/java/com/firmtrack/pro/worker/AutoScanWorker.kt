package com.firmtrack.pro.worker

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.firmtrack.pro.data.FirmwareRecord
import com.firmtrack.pro.data.FirmwareRepository
import com.firmtrack.pro.data.SamsungFotaClient
import com.firmtrack.pro.data.ScanSession
import com.firmtrack.pro.data.UpdateKind
import com.firmtrack.pro.data.UpdateStatus
import java.util.UUID
import java.util.concurrent.TimeUnit

class AutoScanWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val repo = FirmwareRepository(applicationContext)
        val settings = repo.getSettingsSnapshot()
        val devices = repo.getDevicesSnapshot()
        val enabledDevices = devices.filter { it.isEnabled }
        if (enabledDevices.isEmpty()) return Result.success()

        val now = System.currentTimeMillis()
        var completed = 0
        var newUpdates = 0
        var failed = 0

        val updatedDevices = devices.map { device ->
            if (!device.isEnabled) {
                device
            } else {
                val res = SamsungFotaClient.fetchLatestFirmware(device)
                if (!res.success) {
                    failed++
                    device.copy(
                        status = UpdateStatus.FAILED,
                        lastCheckedAtMillis = now,
                        errorMessage = res.errorMessage
                    )
                } else {
                    completed++
                    if (res.isNewComparedToPrevious) {
                        newUpdates++
                        if (settings.notificationsEnabled &&
                            (!settings.notifyMajorOnly || res.updateKind == UpdateKind.MAJOR_ONE_UI)
                        ) {
                            NotificationHelper.showOtaAlert(applicationContext, device, res.latestBuild)
                        }
                        val newRecord = FirmwareRecord(
                            id = UUID.randomUUID().toString(),
                            buildNumber = res.latestBuild,
                            fullVersion = res.fullVersion,
                            androidVersion = res.androidVersion,
                            oneUiVersion = res.oneUiVersion,
                            patchDate = res.patchDate,
                            updateKind = res.updateKind,
                            detectedAtMillis = now,
                            isLatest = true
                        )
                        device.copy(
                            status = UpdateStatus.NEW_UPDATE,
                            latestBuild = res.latestBuild,
                            fullVersion = res.fullVersion,
                            patchDate = res.patchDate,
                            updateKind = res.updateKind,
                            detectedAtMillis = now,
                            lastCheckedAtMillis = now,
                            newBadgeClearsAtMillis = now + 86_400_000L,
                            errorMessage = null,
                            history = listOf(newRecord) + device.history.map { it.copy(isLatest = false) }
                        )
                    } else {
                        val clearedStatus = if (
                            device.status == UpdateStatus.NEW_UPDATE &&
                            (device.newBadgeClearsAtMillis ?: Long.MAX_VALUE) > now
                        ) {
                            UpdateStatus.NEW_UPDATE
                        } else {
                            UpdateStatus.UP_TO_DATE
                        }
                        device.copy(
                            status = clearedStatus,
                            lastCheckedAtMillis = now,
                            errorMessage = null
                        )
                    }
                }
            }
        }

        repo.saveDevices(updatedDevices)

        val lead = enabledDevices.first()
        val session = ScanSession(
            id = UUID.randomUUID().toString(),
            timestampMillis = now,
            totalScanned = enabledDevices.size,
            completedCount = completed,
            newUpdatesCount = newUpdates,
            failedCount = failed,
            leadModel = lead.modelCode,
            leadCsc = lead.csc,
            extraDevicesCount = (enabledDevices.size - 1).coerceAtLeast(0),
            summaryNote = if (newUpdates > 0) "$newUpdates new OTA detected" else "Background auto-scan"
        )
        val history = listOf(session) + repo.getHistorySnapshot()
        repo.saveHistory(history)
        repo.saveSettings(
            settings.copy(
                lastScanMillis = now,
                nextScanMillis = now + settings.intervalMinutes * 60_000L
            )
        )

        return Result.success()
    }

    companion object {
        private const val UNIQUE_WORK_NAME = "firmtrack_auto_scan_periodic"

        fun schedule(context: Context, enabled: Boolean, intervalMinutes: Int) {
            val wm = WorkManager.getInstance(context)
            if (!enabled) {
                wm.cancelUniqueWork(UNIQUE_WORK_NAME)
                return
            }
            val safeInterval = intervalMinutes.coerceAtLeast(15).toLong()
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

            val request = PeriodicWorkRequestBuilder<AutoScanWorker>(safeInterval, TimeUnit.MINUTES)
                .setConstraints(constraints)
                .build()

            wm.enqueueUniquePeriodicWork(
                UNIQUE_WORK_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                request
            )
        }
    }
}
