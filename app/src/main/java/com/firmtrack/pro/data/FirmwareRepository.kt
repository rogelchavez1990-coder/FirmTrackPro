package com.firmtrack.pro.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.firmTrackStore by preferencesDataStore(name = "firmtrack_pro_store_v3")

class FirmwareRepository(private val context: Context) {

    private val KEY_DEVICES = stringPreferencesKey("devices_json_v3")
    private val KEY_INITIALIZED = booleanPreferencesKey("devices_initialized_v3")
    private val KEY_HISTORY = stringPreferencesKey("history_json_v3")
    private val KEY_SETTINGS = stringPreferencesKey("settings_json_v3")

    val devicesFlow: Flow<List<TrackedDevice>> = context.firmTrackStore.data.map { prefs ->
        val initialized = prefs[KEY_INITIALIZED] ?: false
        val raw = prefs[KEY_DEVICES]
        if (!initialized && raw.isNullOrBlank()) {
            // First launch ever: start cleanly with THIS device only (no forced example bloat!)
            listOf(buildLocalDeviceStarter(context))
        } else if (raw.isNullOrBlank()) {
            emptyList()
        } else {
            parseDevices(raw)
        }
    }

    val historyFlow: Flow<List<ScanSession>> = context.firmTrackStore.data.map { prefs ->
        val raw = prefs[KEY_HISTORY]
        if (raw.isNullOrBlank()) emptyList() else parseHistory(raw)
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
            prefs[KEY_INITIALIZED] = true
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
        root.put("version", "4.1.0")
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
                saveDevices(parsed)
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
                put("iconStyle", d.iconStyle.name)
                put("isLocalDevice", d.isLocalDevice)
                put("isEnabled", d.isEnabled)
                put("hasVerifiedBaseline", d.hasVerifiedBaseline)
                put("installedBuild", d.installedBuild)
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
                                androidVersion = h.optString("androidVersion"),
                                oneUiVersion = h.optString("oneUiVersion"),
                                patchDate = h.optString("patchDate"),
                                updateKind = runCatching {
                                    UpdateKind.valueOf(h.optString("updateKind", "SECURITY_PATCH"))
                                }.getOrDefault(UpdateKind.SECURITY_PATCH),
                                detectedAtMillis = h.optLong("detectedAtMillis", System.currentTimeMillis()),
                                isLatest = h.optBoolean("isLatest", j == 0)
                            )
                        )
                    }
                }
                val model = o.optString("modelCode")
                val cat = runCatching { DeviceCategory.valueOf(o.optString("category")) }
                    .getOrDefault(DeviceCategory.PHONE)
                val style = runCatching { SamsungIconStyle.valueOf(o.optString("iconStyle")) }
                    .getOrDefault(SamsungModelCatalog.inferStyle(model, cat))
                val clearMs = o.optLong("newBadgeClearsAtMillis", -1L)
                list.add(
                    TrackedDevice(
                        id = o.optString("id"),
                        name = o.optString("name"),
                        modelCode = model,
                        csc = o.optString("csc"),
                        category = cat,
                        iconStyle = style,
                        isLocalDevice = o.optBoolean("isLocalDevice", false),
                        isEnabled = o.optBoolean("isEnabled", true),
                        hasVerifiedBaseline = o.optBoolean("hasVerifiedBaseline", false),
                        installedBuild = o.optString("installedBuild"),
                        status = runCatching { UpdateStatus.valueOf(o.optString("status")) }
                            .getOrDefault(UpdateStatus.PENDING),
                        latestBuild = o.optString("latestBuild"),
                        fullVersion = o.optString("fullVersion"),
                        androidVersion = o.optString("androidVersion"),
                        oneUiVersion = o.optString("oneUiVersion"),
                        patchDate = o.optString("patchDate"),
                        updateKind = runCatching { UpdateKind.valueOf(o.optString("updateKind")) }
                            .getOrDefault(UpdateKind.SECURITY_PATCH),
                        detectedAtMillis = o.optLong("detectedAtMillis", System.currentTimeMillis()),
                        lastCheckedAtMillis = o.optLong("lastCheckedAtMillis", 0L),
                        newBadgeClearsAtMillis = if (clearMs > 0) clearMs else null,
                        errorMessage = o.optString("errorMessage").ifBlank { null },
                        history = hList
                    )
                )
            }
            list
        } catch (_: Exception) {
            emptyList()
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
            emptyList()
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
        fun buildLocalDeviceStarter(context: Context): TrackedDevice {
            val diag = DeviceInspector.inspect(context)
            val now = System.currentTimeMillis()
            val safeCsc = if (diag.cscCode.length == 3 && !diag.cscCode.contains("?")) diag.cscCode else "TPA"
            return TrackedDevice(
                id = "dev_this_phone",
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
                updateKind = UpdateKind.SECURITY_PATCH,
                detectedAtMillis = now,
                lastCheckedAtMillis = 0L,
                history = emptyList()
            )
        }
    }
}
