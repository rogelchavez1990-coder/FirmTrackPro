package com.firmtrack.pro.data

enum class DeviceCategory(val label: String) {
    PHONE("Phone"),
    FOLDABLE("Foldable"),
    WATCH("Watch"),
    BUDS("Buds"),
    TABLET("Tablet")
}

enum class UpdateStatus {
    UP_TO_DATE,
    NEW_UPDATE,
    FAILED
}

enum class UpdateKind {
    SECURITY_PATCH,
    MAJOR_ONE_UI
}

enum class ThemeMode(val label: String) {
    LIGHT("Light theme active"),
    DARK("Dark emerald theme"),
    OLED("Pure OLED dark"),
    SYSTEM("Follow system / Dynamic")
}

data class FirmwareRecord(
    val id: String,
    val buildNumber: String,
    val fullVersion: String,
    val androidVersion: String,
    val oneUiVersion: String,
    val patchDate: String,
    val updateKind: UpdateKind,
    val detectedAtMillis: Long,
    val isLatest: Boolean = false
)

data class TrackedDevice(
    val id: String,
    val name: String,
    val modelCode: String,
    val csc: String,
    val category: DeviceCategory,
    val isEnabled: Boolean = true,
    val status: UpdateStatus = UpdateStatus.UP_TO_DATE,
    val latestBuild: String,
    val fullVersion: String,
    val androidVersion: String,
    val oneUiVersion: String,
    val patchDate: String,
    val updateKind: UpdateKind = UpdateKind.SECURITY_PATCH,
    val detectedAtMillis: Long,
    val lastCheckedAtMillis: Long,
    val newBadgeClearsAtMillis: Long? = null,
    val errorMessage: String? = null,
    val history: List<FirmwareRecord> = emptyList()
)

data class ScanSession(
    val id: String,
    val timestampMillis: Long,
    val totalScanned: Int,
    val completedCount: Int,
    val newUpdatesCount: Int,
    val failedCount: Int,
    val leadModel: String,
    val leadCsc: String,
    val extraDevicesCount: Int,
    val summaryNote: String = ""
)

data class AppSettings(
    val autoScanEnabled: Boolean = true,
    val intervalMinutes: Int = 30,
    val nextScanMillis: Long = System.currentTimeMillis() + 30 * 60_000L,
    val lastScanMillis: Long? = null,
    val notificationsEnabled: Boolean = true,
    val notifyMajorOnly: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.LIGHT,
    val gpuShadersEnabled: Boolean = true,
    val hapticFeedbackEnabled: Boolean = true
)

enum class HomeFilter(val label: String) {
    ALL("All"),
    NEW("New"),
    UP_TO_DATE("Up to date"),
    FAILED("Failed")
}

enum class HistoryFilter(val label: String) {
    ALL("All"),
    NEW("New"),
    FAILED("Failed")
}

enum class AppDestination(val label: String) {
    HOME("FirmTrack"),
    DEVICES("Devices"),
    HISTORY("History"),
    SETTINGS("Settings")
}
