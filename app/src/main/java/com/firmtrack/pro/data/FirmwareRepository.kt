package com.firmtrack.pro.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.firmTrackStore by preferencesDataStore(name = "firmtrack_pro_store")

class FirmwareRepository(private val context: Context) {

    private val KEY_DEVICES = stringPreferencesKey("devices_json_v1")
    private val KEY_HISTORY = stringPreferencesKey("history_json_v1")
    private val KEY_SETTINGS = stringPreferencesKey("settings_json_v1")

    val devicesFlow: Flow<List<TrackedDevice>> = context.firmTrackStore.data.map { prefs ->
        val raw = prefs[KEY_DEVICES]
        if (raw.isNullOrBlank()) defaultSeedDevices() else parseDevices(raw)
    }

    val historyFlow: Flow<List<ScanSession>> = context.firmTrackStore.data.map { prefs ->
        val raw = prefs[KEY_HISTORY]
        if (raw.isNullOrBlank()) defaultSeedHistory() else parseHistory(raw)
    }

    val settingsFlow: Flow<AppSettings> = context.firmTrackStore.data.map { prefs ->
        val raw = prefs[KEY_SETTINGS]
        if (raw.isNullOrBlank()) AppSettings() else parseSettings(raw)
    }

    suspend fun getDevicesSnapshot(): List<TrackedDevice> = devicesFlow.first()
    suspend fun getHistorySnapshot(): List<ScanSession> = historyFlow.first()
    suspend fun getSettingsSnapshot(): AppSettings = settingsFlow.first()

    suspend fun saveDevices(devices: List<TrackedDevice>) {
        context.firmTrackStore.edit { prefs ->
            prefs[KEY_DEVICES] = serializeDevices(devices)
        }
    }

    suspend fun saveHistory(sessions: List<ScanSession>) {
        context.firmTrackStore.edit { prefs ->
            prefs[KEY_HISTORY] = serializeHistory(sessions.take(200))
        }
    }

    suspend fun saveSettings(settings: AppSettings) {
        context.firmTrackStore.edit { prefs ->
            prefs[KEY_SETTINGS] = serializeSettings(settings)
        }
    }

    suspend fun exportFullBackupJson(): String {
        val root = JSONObject()
        root.put("app", "FirmTrackPro")
        root.put("version", "4.0.115")
        root.put("exportedAt", System.currentTimeMillis())
        root.put("devices", JSONArray(serializeDevices(getDevicesSnapshot())))
        root.put("history", JSONArray(serializeHistory(getHistorySnapshot())))
        root.put("settings", JSONObject(serializeSettings(getSettingsSnapshot())))
        return root.toString(2)
    }

    suspend fun importFullBackupJson(rawJson: String): Boolean {
        return try {
            val root = JSONObject(rawJson)
            if (root.has("devices")) {
                val parsed = parseDevices(root.getJSONArray("devices").toString())
                if (parsed.isNotEmpty()) saveDevices(parsed)
            }
            if (root.has("history")) {
                val parsed = parseHistory(root.getJSONArray("history").toString())
                saveHistory(parsed)
            }
            if (root.has("settings")) {
                val parsed = parseSettings(root.getJSONObject("settings").toString())
                saveSettings(parsed)
            }
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun serializeDevices(devices: List<TrackedDevice>): String {
        val arr = JSONArray()
        devices.forEach { d ->
            val o = JSONObject().apply {
                put("id", d.id)
                put("name", d.name)
                put("modelCode", d.modelCode)
                put("csc", d.csc)
                put("category", d.category.name)
                put("isEnabled", d.isEnabled)
                put("status", d.status.name)
                put("latestBuild", d.latestBuild)
                put("fullVersion", d.fullVersion)
                put("androidVersion", d.androidVersion)
                put("oneUiVersion", d.oneUiVersion)
                put("patchDate", d.patchDate)
                put("updateKind", d.updateKind.name)
                put("detectedAtMillis", d.detectedAtMillis)
                put("lastCheckedAtMillis", d.lastCheckedAtMillis)
                put("newBadgeClearsAtMillis", d.newBadgeClearsAtMillis ?: -1L)
                put("errorMessage", d.errorMessage ?: "")
                val hArr = JSONArray()
                d.history.forEach { h ->
                    hArr.put(JSONObject().apply {
                        put("id", h.id)
                        put("buildNumber", h.buildNumber)
                        put("fullVersion", h.fullVersion)
                        put("androidVersion", h.androidVersion)
                        put("oneUiVersion", h.oneUiVersion)
                        put("patchDate", h.patchDate)
                        put("updateKind", h.updateKind.name)
                        put("detectedAtMillis", h.detectedAtMillis)
                        put("isLatest", h.isLatest)
                    })
                }
                put("history", hArr)
            }
            arr.put(o)
        }
        return arr.toString()
    }

    private fun parseDevices(raw: String): List<TrackedDevice> {
        return try {
            val arr = JSONArray(raw)
            val list = mutableListOf<TrackedDevice>()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val hList = mutableListOf<FirmwareRecord>()
                val hArr = o.optJSONArray("history")
                if (hArr != null) {
                    for (j in 0 until hArr.length()) {
                        val h = hArr.getJSONObject(j)
                        hList.add(
                            FirmwareRecord(
                                id = h.optString("id", "rec_$j"),
                                buildNumber = h.optString("buildNumber"),
                                fullVersion = h.optString("fullVersion"),
                                androidVersion = h.optString("androidVersion", "Android 17"),
                                oneUiVersion = h.optString("oneUiVersion", "One UI 9"),
                                patchDate = h.optString("patchDate", "Patch Nov 5, 2026"),
                                updateKind = runCatching {
                                    UpdateKind.valueOf(h.optString("updateKind", "SECURITY_PATCH"))
                                }.getOrDefault(UpdateKind.SECURITY_PATCH),
                                detectedAtMillis = h.optLong("detectedAtMillis", System.currentTimeMillis()),
                                isLatest = h.optBoolean("isLatest", j == 0)
                            )
                        )
                    }
                }
                val clearMs = o.optLong("newBadgeClearsAtMillis", -1L)
                list.add(
                    TrackedDevice(
                        id = o.optString("id"),
                        name = o.optString("name"),
                        modelCode = o.optString("modelCode"),
                        csc = o.optString("csc"),
                        category = runCatching { DeviceCategory.valueOf(o.optString("category")) }
                            .getOrDefault(DeviceCategory.PHONE),
                        isEnabled = o.optBoolean("isEnabled", true),
                        status = runCatching { UpdateStatus.valueOf(o.optString("status")) }
                            .getOrDefault(UpdateStatus.UP_TO_DATE),
                        latestBuild = o.optString("latestBuild"),
                        fullVersion = o.optString("fullVersion"),
                        androidVersion = o.optString("androidVersion", "Android 17"),
                        oneUiVersion = o.optString("oneUiVersion", "One UI 9"),
                        patchDate = o.optString("patchDate", "Patch Nov 5, 2026"),
                        updateKind = runCatching { UpdateKind.valueOf(o.optString("updateKind")) }
                            .getOrDefault(UpdateKind.SECURITY_PATCH),
                        detectedAtMillis = o.optLong("detectedAtMillis", System.currentTimeMillis()),
                        lastCheckedAtMillis = o.optLong("lastCheckedAtMillis", System.currentTimeMillis()),
                        newBadgeClearsAtMillis = if (clearMs > 0) clearMs else null,
                        errorMessage = o.optString("errorMessage").ifBlank { null },
                        history = hList
                    )
                )
            }
            list
        } catch (_: Exception) {
            defaultSeedDevices()
        }
    }

    private fun serializeHistory(sessions: List<ScanSession>): String {
        val arr = JSONArray()
        sessions.forEach { s ->
            arr.put(JSONObject().apply {
                put("id", s.id)
                put("timestampMillis", s.timestampMillis)
                put("totalScanned", s.totalScanned)
                put("completedCount", s.completedCount)
                put("newUpdatesCount", s.newUpdatesCount)
                put("failedCount", s.failedCount)
                put("leadModel", s.leadModel)
                put("leadCsc", s.leadCsc)
                put("extraDevicesCount", s.extraDevicesCount)
                put("summaryNote", s.summaryNote)
            })
        }
        return arr.toString()
    }

    private fun parseHistory(raw: String): List<ScanSession> {
        return try {
            val arr = JSONArray(raw)
            val list = mutableListOf<ScanSession>()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                list.add(
                    ScanSession(
                        id = o.optString("id"),
                        timestampMillis = o.optLong("timestampMillis"),
                        totalScanned = o.optInt("totalScanned"),
                        completedCount = o.optInt("completedCount"),
                        newUpdatesCount = o.optInt("newUpdatesCount"),
                        failedCount = o.optInt("failedCount"),
                        leadModel = o.optString("leadModel"),
                        leadCsc = o.optString("leadCsc"),
                        extraDevicesCount = o.optInt("extraDevicesCount"),
                        summaryNote = o.optString("summaryNote")
                    )
                )
            }
            list
        } catch (_: Exception) {
            defaultSeedHistory()
        }
    }

    private fun serializeSettings(s: AppSettings): String {
        return JSONObject().apply {
            put("autoScanEnabled", s.autoScanEnabled)
            put("intervalMinutes", s.intervalMinutes)
            put("nextScanMillis", s.nextScanMillis)
            put("lastScanMillis", s.lastScanMillis ?: -1L)
            put("notificationsEnabled", s.notificationsEnabled)
            put("notifyMajorOnly", s.notifyMajorOnly)
            put("themeMode", s.themeMode.name)
            put("gpuShadersEnabled", s.gpuShadersEnabled)
            put("hapticFeedbackEnabled", s.hapticFeedbackEnabled)
        }.toString()
    }

    private fun parseSettings(raw: String): AppSettings {
        return try {
            val o = JSONObject(raw)
            val last = o.optLong("lastScanMillis", -1L)
            AppSettings(
                autoScanEnabled = o.optBoolean("autoScanEnabled", true),
                intervalMinutes = o.optInt("intervalMinutes", 30),
                nextScanMillis = o.optLong("nextScanMillis", System.currentTimeMillis() + 30 * 60_000L),
                lastScanMillis = if (last > 0) last else null,
                notificationsEnabled = o.optBoolean("notificationsEnabled", true),
                notifyMajorOnly = o.optBoolean("notifyMajorOnly", false),
                themeMode = runCatching { ThemeMode.valueOf(o.optString("themeMode")) }
                    .getOrDefault(ThemeMode.LIGHT),
                gpuShadersEnabled = o.optBoolean("gpuShadersEnabled", true),
                hapticFeedbackEnabled = o.optBoolean("hapticFeedbackEnabled", true)
            )
        } catch (_: Exception) {
            AppSettings()
        }
    }

    companion object {
        fun defaultSeedDevices(): List<TrackedDevice> {
            val now = System.currentTimeMillis()
            val hour = 3_600_000L
            val day = 86_400_000L

            return listOf(
                TrackedDevice(
                    id = "dev_s26_ultra",
                    name = "My Galaxy S26 Ultra",
                    modelCode = "SM-S948B",
                    csc = "INS",
                    category = DeviceCategory.PHONE,
                    isEnabled = true,
                    status = UpdateStatus.NEW_UPDATE,
                    latestBuild = "S948BXXS6BZK1",
                    fullVersion = "S948BXXS6BZK1/S948BOXM6BZK1/S948BXXS6BZK1",
                    androidVersion = "Android 17",
                    oneUiVersion = "One UI 9",
                    patchDate = "Patch Nov 5, 2026",
                    updateKind = UpdateKind.SECURITY_PATCH,
                    detectedAtMillis = now - 2 * hour,
                    lastCheckedAtMillis = now - 12 * 60_000L,
                    newBadgeClearsAtMillis = now + 22 * hour,
                    history = listOf(
                        FirmwareRecord(
                            id = "rec_s26_2",
                            buildNumber = "S948BXXS6BZK1",
                            fullVersion = "S948BXXS6BZK1/S948BOXM6BZK1/S948BXXS6BZK1",
                            androidVersion = "Android 17",
                            oneUiVersion = "One UI 9",
                            patchDate = "Patch Nov 5, 2026",
                            updateKind = UpdateKind.SECURITY_PATCH,
                            detectedAtMillis = now - 2 * hour,
                            isLatest = true
                        ),
                        FirmwareRecord(
                            id = "rec_s26_1",
                            buildNumber = "S948BXXU5BZJA",
                            fullVersion = "S948BXXU5BZJA/S948BOXM5BZJA/S948BXXU5BZJA",
                            androidVersion = "Android 17",
                            oneUiVersion = "One UI 9",
                            patchDate = "Patch Oct 5, 2026",
                            updateKind = UpdateKind.MAJOR_ONE_UI,
                            detectedAtMillis = now - 24 * day,
                            isLatest = false
                        )
                    )
                ),
                TrackedDevice(
                    id = "dev_fold8",
                    name = "Galaxy Z Fold8 Ultra",
                    modelCode = "SM-F976B",
                    csc = "EUX",
                    category = DeviceCategory.FOLDABLE,
                    isEnabled = true,
                    status = UpdateStatus.UP_TO_DATE,
                    latestBuild = "F976BXXU3AZJ8",
                    fullVersion = "F976BXXU3AZJ8/F976BOXM3AZJ8/F976BXXU3AZJ8",
                    androidVersion = "Android 17",
                    oneUiVersion = "One UI 9",
                    patchDate = "Patch Oct 5, 2026",
                    updateKind = UpdateKind.MAJOR_ONE_UI,
                    detectedAtMillis = now - 5 * day,
                    lastCheckedAtMillis = now - 12 * 60_000L,
                    history = listOf(
                        FirmwareRecord(
                            id = "rec_f8_1",
                            buildNumber = "F976BXXU3AZJ8",
                            fullVersion = "F976BXXU3AZJ8/F976BOXM3AZJ8/F976BXXU3AZJ8",
                            androidVersion = "Android 17",
                            oneUiVersion = "One UI 9",
                            patchDate = "Patch Oct 5, 2026",
                            updateKind = UpdateKind.MAJOR_ONE_UI,
                            detectedAtMillis = now - 5 * day,
                            isLatest = true
                        )
                    )
                ),
                TrackedDevice(
                    id = "dev_buds4",
                    name = "My Buds 4 Pro",
                    modelCode = "SM-R640",
                    csc = "INU",
                    category = DeviceCategory.BUDS,
                    isEnabled = true,
                    status = UpdateStatus.UP_TO_DATE,
                    latestBuild = "R640XXU0AZD2",
                    fullVersion = "R640XXU0AZD2/R640OXM0AZD2/R640XXU0AZD2",
                    androidVersion = "Wearable RTOS",
                    oneUiVersion = "Buds Core 4",
                    patchDate = "Patch Oct 12, 2026",
                    updateKind = UpdateKind.SECURITY_PATCH,
                    detectedAtMillis = now - 10 * day,
                    lastCheckedAtMillis = now - 12 * 60_000L,
                    history = listOf(
                        FirmwareRecord(
                            id = "rec_b4_1",
                            buildNumber = "R640XXU0AZD2",
                            fullVersion = "R640XXU0AZD2/R640OXM0AZD2/R640XXU0AZD2",
                            androidVersion = "Wearable RTOS",
                            oneUiVersion = "Buds Core 4",
                            patchDate = "Patch Oct 12, 2026",
                            updateKind = UpdateKind.SECURITY_PATCH,
                            detectedAtMillis = now - 10 * day,
                            isLatest = true
                        )
                    )
                ),
                TrackedDevice(
                    id = "dev_watch",
                    name = "My Watch",
                    modelCode = "SM-L715F",
                    csc = "INS",
                    category = DeviceCategory.WATCH,
                    isEnabled = true,
                    status = UpdateStatus.UP_TO_DATE,
                    latestBuild = "L715FXXS1AZH4",
                    fullVersion = "L715FXXS1AZH4/L715FOXM1AZH4/L715FXXS1AZH4",
                    androidVersion = "Wear OS 6",
                    oneUiVersion = "One UI 8 Watch",
                    patchDate = "Patch Nov 1, 2026",
                    updateKind = UpdateKind.SECURITY_PATCH,
                    detectedAtMillis = now - 7 * day,
                    lastCheckedAtMillis = now - 12 * 60_000L,
                    history = listOf(
                        FirmwareRecord(
                            id = "rec_w_1",
                            buildNumber = "L715FXXS1AZH4",
                            fullVersion = "L715FXXS1AZH4/L715FOXM1AZH4/L715FXXS1AZH4",
                            androidVersion = "Wear OS 6",
                            oneUiVersion = "One UI 8 Watch",
                            patchDate = "Patch Nov 1, 2026",
                            updateKind = UpdateKind.SECURITY_PATCH,
                            detectedAtMillis = now - 7 * day,
                            isLatest = true
                        )
                    )
                ),
                TrackedDevice(
                    id = "dev_s23_ultra",
                    name = "Galaxy S23 Ultra",
                    modelCode = "SM-S918B",
                    csc = "INS",
                    category = DeviceCategory.PHONE,
                    isEnabled = true,
                    status = UpdateStatus.UP_TO_DATE,
                    latestBuild = "S918BXXUAGZIF",
                    fullVersion = "S918BXXUAGZIF/S918BOXMAGZIF/S918BXXUAGZIF",
                    androidVersion = "Android 17",
                    oneUiVersion = "One UI 9",
                    patchDate = "Patch Oct 5, 2026",
                    updateKind = UpdateKind.MAJOR_ONE_UI,
                    detectedAtMillis = now - 3 * day,
                    lastCheckedAtMillis = now - 12 * 60_000L,
                    history = listOf(
                        FirmwareRecord(
                            id = "rec_s23_1",
                            buildNumber = "S918BXXUAGZIF",
                            fullVersion = "S918BXXUAGZIF/S918BOXMAGZIF/S918BXXUAGZIF",
                            androidVersion = "Android 17",
                            oneUiVersion = "One UI 9",
                            patchDate = "Patch Oct 5, 2026",
                            updateKind = UpdateKind.MAJOR_ONE_UI,
                            detectedAtMillis = now - 3 * day,
                            isLatest = true
                        )
                    )
                ),
                TrackedDevice(
                    id = "dev_a34",
                    name = "Galaxy A34 5G",
                    modelCode = "SM-A346M",
                    csc = "TPA",
                    category = DeviceCategory.PHONE,
                    isEnabled = false,
                    status = UpdateStatus.UP_TO_DATE,
                    latestBuild = "A346MUBS9DZK2",
                    fullVersion = "A346MUBS9DZK2/A346MOWO9DZK2/A346MUBS9DZK2",
                    androidVersion = "Android 16",
                    oneUiVersion = "One UI 8.5",
                    patchDate = "Patch Nov 1, 2026",
                    updateKind = UpdateKind.SECURITY_PATCH,
                    detectedAtMillis = now - 8 * day,
                    lastCheckedAtMillis = now - 2 * day,
                    history = listOf(
                        FirmwareRecord(
                            id = "rec_a34_1",
                            buildNumber = "A346MUBS9DZK2",
                            fullVersion = "A346MUBS9DZK2/A346MOWO9DZK2/A346MUBS9DZK2",
                            androidVersion = "Android 16",
                            oneUiVersion = "One UI 8.5",
                            patchDate = "Patch Nov 1, 2026",
                            updateKind = UpdateKind.SECURITY_PATCH,
                            detectedAtMillis = now - 8 * day,
                            isLatest = true
                        )
                    )
                )
            )
        }

        fun defaultSeedHistory(): List<ScanSession> {
            val now = System.currentTimeMillis()
            val min = 60_000L
            val hour = 3_600_000L
            return listOf(
                ScanSession(
                    id = "scan_1",
                    timestampMillis = now - 12 * min,
                    totalScanned = 5,
                    completedCount = 5,
                    newUpdatesCount = 0,
                    failedCount = 0,
                    leadModel = "SM-L715F",
                    leadCsc = "INS",
                    extraDevicesCount = 4
                ),
                ScanSession(
                    id = "scan_2",
                    timestampMillis = now - 2 * hour,
                    totalScanned = 5,
                    completedCount = 4,
                    newUpdatesCount = 1,
                    failedCount = 0,
                    leadModel = "SM-S948B",
                    leadCsc = "INS",
                    extraDevicesCount = 4,
                    summaryNote = "S948BXXS6BZK1 detected"
                ),
                ScanSession(
                    id = "scan_3",
                    timestampMillis = now - 8 * hour,
                    totalScanned = 5,
                    completedCount = 5,
                    newUpdatesCount = 1,
                    failedCount = 0,
                    leadModel = "SM-S918B",
                    leadCsc = "INS",
                    extraDevicesCount = 4,
                    summaryNote = "Major update One UI 9 flagged"
                ),
                ScanSession(
                    id = "scan_4",
                    timestampMillis = now - 24 * hour,
                    totalScanned = 6,
                    completedCount = 6,
                    newUpdatesCount = 0,
                    failedCount = 0,
                    leadModel = "SM-F976B",
                    leadCsc = "EUX",
                    extraDevicesCount = 5
                ),
                ScanSession(
                    id = "scan_5",
                    timestampMillis = now - 36 * hour,
                    totalScanned = 5,
                    completedCount = 4,
                    newUpdatesCount = 0,
                    failedCount = 1,
                    leadModel = "SM-R640",
                    leadCsc = "INU",
                    extraDevicesCount = 4,
                    summaryNote = "Timeout reaching FOTA mirror"
                )
            )
        }
    }
}
