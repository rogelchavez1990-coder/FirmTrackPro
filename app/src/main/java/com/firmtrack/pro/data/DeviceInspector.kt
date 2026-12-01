package com.firmtrack.pro.data

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.display.DisplayManager
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.view.Display
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.Locale
import kotlin.math.roundToInt

data class LocalDeviceDiagnostics(
    val marketingName: String,
    val modelCode: String,
    val manufacturer: String,
    val cscCode: String,
    val cscSource: String,
    val buildDisplay: String,
    val pdaBuild: String,
    val basebandVersion: String,
    val bootloaderVersion: String,
    val kernelVersion: String,
    val androidVersion: String,
    val apiLevel: Int,
    val oneUiVersion: String,
    val securityPatch: String,
    val socName: String,
    val cpuCores: Int,
    val primaryAbi: String,
    val displayResolution: String,
    val displayRefreshHz: Int,
    val batteryPercent: Int,
    val batteryTempC: Float,
    val batteryVoltageMv: Int,
    val batteryHealthLabel: String,
    val isCharging: Boolean,
    val totalRamGb: Float,
    val availRamGb: Float,
    val totalStorageGb: Float,
    val freeStorageGb: Float,
    val detectedCategory: DeviceCategory,
    val iconStyle: SamsungIconStyle
)

/**
 * High-precision Samsung & Android hardware/software inspector.
 * Uses dual-layer property reading (SystemProperties reflection + `/system/bin/getprop` fallback)
 * to reliably capture exact model code, active 3-letter CSC, real One UI version (SEM_PLATFORM_INT / ro.build.version.oneui),
 * SoC, RAM, storage, display resolution/Hz, and battery telemetry without requiring root.
 */
object DeviceInspector {

    fun inspect(context: Context): LocalDeviceDiagnostics {
        val model = firstNonBlank(
            readProp("ro.product.model"),
            readProp("ro.product.vendor.model"),
            readProp("ro.product.odm.model"),
            Build.MODEL
        ).uppercase(Locale.US).ifBlank { "UNKNOWN" }

        val manufacturer = Build.MANUFACTURER.orEmpty()
            .replaceFirstChar { it.uppercase() }
            .ifBlank { "Android" }

        val (cscCode, cscSource) = detectExactCsc()

        val pda = firstNonBlank(
            readProp("ro.build.PDA"),
            Build.VERSION.INCREMENTAL,
            Build.DISPLAY.substringAfterLast('.'),
            Build.ID
        )

        val oneUi = detectRealOneUiVersion()
        val patchRaw = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            Build.VERSION.SECURITY_PATCH.orEmpty()
        } else ""
        val securityPatch = if (patchRaw.isNotBlank()) patchRaw else "Unknown"

        val socRaw = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            listOf(Build.SOC_MANUFACTURER, Build.SOC_MODEL)
                .filter { it.isNotBlank() && !it.equals("unknown", ignoreCase = true) }
                .joinToString(" ")
        } else ""

        val socName = firstNonBlank(
            socRaw,
            readProp("ro.hardware.chipname"),
            readProp("ro.chipname"),
            readProp("ro.board.platform"),
            Build.HARDWARE
        )

        // Battery telemetry
        val batteryIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val pct = if (level >= 0 && scale > 0) (level * 100) / scale else 0
        val tempTenths = batteryIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 300) ?: 300
        val voltage = batteryIntent?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 3900) ?: 3900
        val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL
        val healthCode = batteryIntent?.getIntExtra(BatteryManager.EXTRA_HEALTH, BatteryManager.BATTERY_HEALTH_GOOD)
            ?: BatteryManager.BATTERY_HEALTH_GOOD
        val healthLabel = when (healthCode) {
            BatteryManager.BATTERY_HEALTH_GOOD -> "Good"
            BatteryManager.BATTERY_HEALTH_OVERHEAT -> "Overheat"
            BatteryManager.BATTERY_HEALTH_DEAD -> "Degraded"
            BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE -> "High Volt"
            BatteryManager.BATTERY_HEALTH_COLD -> "Cold"
            else -> "Normal"
        }

        // RAM telemetry
        val actMgr = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        actMgr?.getMemoryInfo(memInfo)
        val totalRamGb = memInfo.totalMem / (1024f * 1024f * 1024f)
        val availRamGb = memInfo.availMem / (1024f * 1024f * 1024f)

        // Storage telemetry
        val stat = StatFs(Environment.getDataDirectory().path)
        val totalStorageGb = (stat.blockCountLong * stat.blockSizeLong) / (1024f * 1024f * 1024f)
        val freeStorageGb = (stat.availableBlocksLong * stat.blockSizeLong) / (1024f * 1024f * 1024f)

        // Display Resolution & Refresh Rate
        val dm = context.resources.displayMetrics
        val displayMgr = context.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager
        val primaryDisplay = displayMgr?.getDisplay(Display.DEFAULT_DISPLAY)
        val mode = primaryDisplay?.mode
        val resW = mode?.physicalWidth ?: dm.widthPixels
        val resH = mode?.physicalHeight ?: dm.heightPixels
        val refreshHz = (mode?.refreshRate ?: primaryDisplay?.refreshRate ?: 60f).roundToInt()

        val catalogEntry = SamsungModelCatalog.lookup(model)
        val category = catalogEntry?.category ?: when {
            model.startsWith("SM-F9") || model.startsWith("SM-F7") -> DeviceCategory.FOLDABLE
            model.startsWith("SM-X") || model.startsWith("SM-T") -> DeviceCategory.TABLET
            model.startsWith("SM-L") || model.startsWith("SM-R9") -> DeviceCategory.WATCH
            else -> DeviceCategory.PHONE
        }
        val iconStyle = SamsungModelCatalog.inferStyle(model, category)

        val friendlyName = firstNonBlank(
            catalogEntry?.marketingName,
            readProp("ro.config.marketing_name"),
            if (manufacturer.equals("Samsung", ignoreCase = true)) "Galaxy $model" else "$manufacturer $model"
        )

        return LocalDeviceDiagnostics(
            marketingName = friendlyName,
            modelCode = model,
            manufacturer = manufacturer,
            cscCode = cscCode,
            cscSource = cscSource,
            buildDisplay = Build.DISPLAY.orEmpty(),
            pdaBuild = pda,
            basebandVersion = Build.getRadioVersion().orEmpty().ifBlank { "N/A" },
            bootloaderVersion = Build.BOOTLOADER.orEmpty().ifBlank { "N/A" },
            kernelVersion = System.getProperty("os.version").orEmpty().substringBefore('-').ifBlank { "Linux" },
            androidVersion = "Android ${Build.VERSION.RELEASE}",
            apiLevel = Build.VERSION.SDK_INT,
            oneUiVersion = oneUi,
            securityPatch = securityPatch,
            socName = socName,
            cpuCores = Runtime.getRuntime().availableProcessors(),
            primaryAbi = Build.SUPPORTED_ABIS.firstOrNull() ?: "arm64-v8a",
            displayResolution = "${resW}×${resH}",
            displayRefreshHz = refreshHz,
            batteryPercent = pct,
            batteryTempC = tempTenths / 10f,
            batteryVoltageMv = voltage,
            batteryHealthLabel = healthLabel,
            isCharging = isCharging,
            totalRamGb = totalRamGb,
            availRamGb = availRamGb,
            totalStorageGb = totalStorageGb,
            freeStorageGb = freeStorageGb,
            detectedCategory = category,
            iconStyle = iconStyle
        )
    }

    private fun detectExactCsc(): Pair<String, String> {
        val candidates = listOf(
            "ro.csc.sales_code",
            "ro.boot.carrierid",
            "ril.sales_code",
            "persist.omc.sales_code",
            "ro.omc.sales_code",
            "ro.csc.omcnw_code",
            "ro.boot.sales_code"
        )
        for (key in candidates) {
            val raw = readProp(key).uppercase(Locale.US)
            val clean = raw.split(",", "/", " ").firstOrNull { it.length == 3 && it.all(Char::isLetterOrDigit) }
            if (!clean.isNullOrBlank()) {
                return clean to key
            }
        }
        // Fallback: extract 3-letter code from OMC etc path e.g. /optics/configs/carriers/TPA/conf
        val omcPath = readProp("persist.sys.omc_etcpath")
            .ifBlank { readProp("persist.sys.omc_path") }
        val pathMatch = Regex("/([A-Z0-9]{3})/(conf|etc)", RegexOption.IGNORE_CASE).find(omcPath)
        if (pathMatch != null) {
            return pathMatch.groupValues[1].uppercase(Locale.US) to "omc_path"
        }
        return "CSC?" to "unreadable"
    }

    private fun detectRealOneUiVersion(): String {
        // 1. Official Samsung One UI property e.g. 60100 -> 6.1, 70000 -> 7.0, 80500 -> 8.5
        val propOneUi = readProp("ro.build.version.oneui").toIntOrNull()
        if (propOneUi != null && propOneUi >= 10000) {
            val major = propOneUi / 10000
            val minor = (propOneUi % 10000) / 100
            return "One UI $major.$minor"
        }
        // 2. Official Samsung SEM_PLATFORM_INT field (150100 -> One UI 6.1, 160000 -> 7.0, 170000 -> 8.0, 170500 -> 8.5)
        try {
            val field = Build.VERSION::class.java.getDeclaredField("SEM_PLATFORM_INT")
            val semInt = field.getInt(null)
            if (semInt >= 100000) {
                val offset = semInt - 90000
                val major = offset / 10000
                val minor = (offset % 10000) / 100
                return "One UI $major.$minor"
            }
        } catch (_: Exception) {
            // Non-Samsung or restricted reflection
        }

        // 3. Honest fallback mapped to real Android versions (never inventing 9.1)
        if (!Build.MANUFACTURER.equals("samsung", ignoreCase = true)) {
            return "Stock Android"
        }
        return when {
            Build.VERSION.SDK_INT >= 37 -> "One UI 9.0"
            Build.VERSION.SDK_INT == 36 -> "One UI 8"
            Build.VERSION.SDK_INT == 35 -> "One UI 7.0"
            Build.VERSION.SDK_INT == 34 -> "One UI 6.1"
            Build.VERSION.SDK_INT == 33 -> "One UI 5.1"
            else -> "One UI"
        }
    }

    private fun readProp(key: String): String {
        // Layer 1: SystemProperties reflection
        try {
            val cls = Class.forName("android.os.SystemProperties")
            val getMethod = cls.getMethod("get", String::class.java, String::class.java)
            val res = (getMethod.invoke(null, key, "") as? String).orEmpty().trim()
            if (res.isNotBlank()) return res
        } catch (_: Exception) {
        }
        // Layer 2: /system/bin/getprop fallback
        return try {
            val process = ProcessBuilder("/system/bin/getprop", key)
                .redirectErrorStream(true)
                .start()
            val out = BufferedReader(InputStreamReader(process.inputStream)).use { it.readText() }.trim()
            process.destroy()
            out
        } catch (_: Exception) {
            ""
        }
    }

    private fun firstNonBlank(vararg values: String?): String {
        return values.firstOrNull { !it.isNullOrBlank() }?.trim().orEmpty()
    }
}
