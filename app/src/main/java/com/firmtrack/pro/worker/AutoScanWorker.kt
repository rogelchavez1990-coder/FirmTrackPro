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
import com.firmtrack.pro.data.FotaCheckResult
import com.firmtrack.pro.data.SamsungFotaClient
import com.firmtrack.pro.data.ScanSession
import com.firmtrack.pro.data.TrackedDevice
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
                val res = SamsungFotaClient.fetchLatestFirmware(device.modelCode, device.csc)
                if (!res.success) {
                    failed++
                    device.copy(
                        status = UpdateStatus.FAILED,
                        lastCheckedAtMillis = now,
                        errorMessage = res.errorMessage
                    )
                } else {
                    completed++
                    val (updatedDev, isTrulyNew) = applyFotaResult(device, res, now)
                    if (isTrulyNew) {
                        newUpdates++
                        if (settings.notificationsEnabled &&
                            (!settings.notifyMajorOnly || updatedDev.updateKind == UpdateKind.MAJOR_ONE_UI)
                        ) {
                            NotificationHelper.showOtaAlert(applicationContext, updatedDev, res.latestBuild)
                        }
                    }
                    updatedDev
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
        repo.saveHistory(listOf(session) + repo.getHistorySnapshot())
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

        /**
         * Core baseline-safe firmware evaluation:
         * - Never flags a remote device as NEW_UPDATE before its first FOTA baseline is verified.
         * - For local devices with an actual `installedBuild`, flags NEW_UPDATE only if FOTA is strictly newer.
         * - Populates real historical builds from Samsung's `<value>` tags when history is empty.
         */
        fun applyFotaResult(
            device: TrackedDevice,
            res: FotaCheckResult,
            now: Long
        ): Pair<TrackedDevice, Boolean> {
            val isFirstVerification = !device.hasVerifiedBaseline

            val isTrulyNew = if (isFirstVerification) {
                if (device.isLocalDevice && device.installedBuild.isNotBlank()) {
                    SamsungFotaClient.isNewerOrUpdatedBuild(device.installedBuild, res.latestBuild)
                } else {
                    false // First check establishes baseline -> Up to date!
                }
            } else {
                device.latestBuild.isNotBlank() &&
                    SamsungFotaClient.isNewerOrUpdatedBuild(device.latestBuild, res.latestBuild)
            }

            val updateKind = if (isTrulyNew) {
                SamsungFotaClient.classifyUpdateKind(
                    previousBuild = if (device.isLocalDevice && device.installedBuild.isNotBlank()) {
                        device.installedBuild
                    } else {
                        device.latestBuild
                    },
                    newBuild = res.latestBuild
                )
            } else {
                res.updateKind
            }

            val existingBuilds = device.history.map { it.buildNumber }.toSet()
            val mergedHistory = buildList {
                if (res.latestBuild !in existingBuilds) {
                    add(
                        FirmwareRecord(
                            id = UUID.randomUUID().toString(),
                            buildNumber = res.latestBuild,
                            fullVersion = res.fullVersion,
                            androidVersion = res.androidVersion,
                            oneUiVersion = res.oneUiVersion,
                            patchDate = res.patchDate,
                            updateKind = updateKind,
                            detectedAtMillis = now,
                            isLatest = true
                        )
                    )
                }
                addAll(device.history.map {
                    it.copy(isLatest = it.buildNumber.equals(res.latestBuild, ignoreCase = true))
                })
                if (isFirstVerification && res.historicalBuilds.isNotEmpty()) {
                    res.historicalBuilds.forEach { fullHist ->
                        val apHist = fullHist.split("/").firstOrNull()?.trim().orEmpty()
                        if (apHist.isNotBlank() && apHist != res.latestBuild && apHist !in existingBuilds) {
                            add(
                                FirmwareRecord(
                                    id = UUID.randomUUID().toString(),
                                    buildNumber = apHist,
                                    fullVersion = fullHist,
                                    androidVersion = res.androidVersion,
                                    oneUiVersion = res.oneUiVersion,
                                    patchDate = SamsungFotaClient.inferPatchDateFromBuild(apHist),
                                    updateKind = UpdateKind.SECURITY_PATCH,
                                    detectedAtMillis = now,
                                    isLatest = false
                                )
                            )
                        }
                    }
                }
            }.distinctBy { it.buildNumber }

            val keepExistingNewBadge = !isTrulyNew &&
                device.status == UpdateStatus.NEW_UPDATE &&
                (device.newBadgeClearsAtMillis ?: 0L) > now &&
                device.latestBuild.equals(res.latestBuild, ignoreCase = true)

            val nextStatus = when {
                isTrulyNew || keepExistingNewBadge -> UpdateStatus.NEW_UPDATE
                else -> UpdateStatus.UP_TO_DATE
            }

            val updated = device.copy(
                hasVerifiedBaseline = true,
                status = nextStatus,
                latestBuild = res.latestBuild,
                fullVersion = res.fullVersion,
                androidVersion = res.androidVersion,
                oneUiVersion = res.oneUiVersion,
                patchDate = res.patchDate,
                updateKind = updateKind,
                detectedAtMillis = if (isTrulyNew || isFirstVerification) now else device.detectedAtMillis,
                lastCheckedAtMillis = now,
                newBadgeClearsAtMillis = when {
                    isTrulyNew -> now + 86_400_000L
                    keepExistingNewBadge -> device.newBadgeClearsAtMillis
                    else -> null
                },
                errorMessage = null,
                history = mergedHistory
            )
            return updated to isTrulyNew
        }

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
