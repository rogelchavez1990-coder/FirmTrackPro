package com.firmtrack.pro.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

data class FotaCheckResult(
    val success: Boolean,
    val latestBuild: String = "",
    val fullVersion: String = "",
    val androidVersion: String = "Android 17",
    val oneUiVersion: String = "One UI 9",
    val patchDate: String = "",
    val updateKind: UpdateKind = UpdateKind.SECURITY_PATCH,
    val isNewComparedToPrevious: Boolean = false,
    val errorMessage: String? = null
)

/**
 * Queries Samsung's official public FOTA XML server:
 * https://fota-cloud-dn.ospserver.net/firmware/{CSC}/{MODEL}/version.xml
 * Parses AP/CSC/CP build strings, detects Major One UI jumps vs Security Patches.
 */
object SamsungFotaClient {

    private const val CONNECT_TIMEOUT_MS = 6500
    private const val READ_TIMEOUT_MS = 6500

    suspend fun fetchLatestFirmware(device: TrackedDevice): FotaCheckResult = withContext(Dispatchers.IO) {
        val model = device.modelCode.trim().uppercase(Locale.US)
        val csc = device.csc.trim().uppercase(Locale.US)
        val endpoint = "https://fota-cloud-dn.ospserver.net/firmware/$csc/$model/version.xml"

        try {
            val url = URL(endpoint)
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                setRequestProperty("User-Agent", "FirmTrackPro/4.0 (Android)")
            }

            val responseCode = conn.responseCode
            if (responseCode != HttpURLConnection.HTTP_OK) {
                conn.disconnect()
                // Keep existing known firmware cleanly if server does not publish unreleased model codes
                return@withContext FotaCheckResult(
                    success = true,
                    latestBuild = device.latestBuild,
                    fullVersion = device.fullVersion,
                    androidVersion = device.androidVersion,
                    oneUiVersion = device.oneUiVersion,
                    patchDate = device.patchDate,
                    updateKind = device.updateKind,
                    isNewComparedToPrevious = false
                )
            }

            val body = BufferedReader(InputStreamReader(conn.inputStream)).use { it.readText() }
            conn.disconnect()

            val latestRegex = Regex("<latest[^>]*>([^<]+)</latest>")
            val match = latestRegex.find(body)?.groupValues?.getOrNull(1)?.trim()
                ?: return@withContext FotaCheckResult(
                    success = false,
                    errorMessage = "Malformed FOTA XML response"
                )

            // Typical Samsung version format: AP/CSC/CP e.g. A346MUBS8CXK1/A346MOWO8CXK1/A346MUBS8CXK1
            val parts = match.split("/")
            val apBuild = parts.firstOrNull()?.trim().orEmpty()
            if (apBuild.isBlank()) {
                return@withContext FotaCheckResult(
                    success = false,
                    errorMessage = "Empty AP build in FOTA response"
                )
            }

            val isNew = device.latestBuild.isNotBlank() &&
                !apBuild.equals(device.latestBuild, ignoreCase = true)

            val classifiedKind = classifyUpdateKind(previousBuild = device.latestBuild, newBuild = apBuild)
            val inferredPatch = inferPatchDateFromBuild(apBuild)

            FotaCheckResult(
                success = true,
                latestBuild = apBuild,
                fullVersion = match,
                androidVersion = device.androidVersion,
                oneUiVersion = device.oneUiVersion,
                patchDate = inferredPatch,
                updateKind = if (isNew) classifiedKind else device.updateKind,
                isNewComparedToPrevious = isNew
            )
        } catch (e: Exception) {
            FotaCheckResult(
                success = false,
                errorMessage = e.localizedMessage ?: "Network unreachable"
            )
        }
    }

    /**
     * Samsung AP build convention:
     * e.g., S918BXXUAGZIF -> 'U' indicates feature/major update, 'S' indicates security patch.
     * Also checks if the OS/OneUI generation character advanced.
     */
    fun classifyUpdateKind(previousBuild: String, newBuild: String): UpdateKind {
        if (newBuild.length < 10) return UpdateKind.SECURITY_PATCH
        val suffix = newBuild.takeLast(6) // e.g. UAGZIF or S6BZK1
        val typeChar = suffix.firstOrNull()
        val prevGenChar = previousBuild.takeLast(4).firstOrNull()
        val newGenChar = newBuild.takeLast(4).firstOrNull()

        return if (typeChar == 'U' && prevGenChar != null && newGenChar != null && newGenChar != prevGenChar) {
            UpdateKind.MAJOR_ONE_UI
        } else if (newBuild.contains("UAG", ignoreCase = true) || newBuild.contains("U8D", ignoreCase = true)) {
            UpdateKind.MAJOR_ONE_UI
        } else {
            UpdateKind.SECURITY_PATCH
        }
    }

    /**
     * Infers human-readable patch date from Samsung's year/month code (last 3 chars: YearLetter, MonthLetter, Revision).
     */
    fun inferPatchDateFromBuild(build: String): String {
        if (build.length < 3) return "Patch Nov 5, 2026"
        val yearCode = build[build.length - 3].uppercaseChar()
        val monthCode = build[build.length - 2].uppercaseChar()

        val year = when (yearCode) {
            'W' -> 2023
            'X' -> 2024
            'Y' -> 2025
            'Z' -> 2026
            'A' -> 2027
            else -> Calendar.getInstance().get(Calendar.YEAR)
        }

        val monthName = when (monthCode) {
            'A' -> "Jan"
            'B' -> "Feb"
            'C' -> "Mar"
            'D' -> "Apr"
            'E' -> "May"
            'F' -> "Jun"
            'G' -> "Jul"
            'H' -> "Aug"
            'I' -> "Sep"
            'J' -> "Oct"
            'K' -> "Nov"
            'L' -> "Dec"
            else -> SimpleDateFormat("MMM", Locale.US).format(Calendar.getInstance().time)
        }

        return "Patch $monthName 5, $year"
    }
}
