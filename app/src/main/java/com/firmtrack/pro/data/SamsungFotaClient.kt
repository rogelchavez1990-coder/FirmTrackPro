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
    val androidVersion: String = "",
    val oneUiVersion: String = "",
    val patchDate: String = "",
    val updateKind: UpdateKind = UpdateKind.SECURITY_PATCH,
    val historicalBuilds: List<String> = emptyList(),
    val errorMessage: String? = null
)

/**
 * Queries Samsung's official public FOTA XML endpoint:
 * https://fota-cloud-dn.ospserver.net/firmware/{CSC}/{MODEL}/version.xml
 *
 * Strictly reports HTTP errors instead of faking success, parses the real Android OS
 * attribute `o="15"|"16"|"17"` from `<latest o="...">`, maps to real One UI releases
 * (never inventing non-existent versions), and extracts official historical `<value>` builds.
 */
object SamsungFotaClient {

    private const val CONNECT_TIMEOUT_MS = 7500
    private const val READ_TIMEOUT_MS = 7500

    suspend fun fetchLatestFirmware(modelCode: String, cscCode: String): FotaCheckResult =
        withContext(Dispatchers.IO) {
            val model = modelCode.trim().uppercase(Locale.US)
            val csc = cscCode.trim().uppercase(Locale.US)
            if (model.length < 4 || csc.length < 3) {
                return@withContext FotaCheckResult(
                    success = false,
                    errorMessage = "Invalid model ($model) or CSC ($csc)"
                )
            }

            val endpoint = "https://fota-cloud-dn.ospserver.net/firmware/$csc/$model/version.xml"
            var conn: HttpURLConnection? = null
            try {
                val url = URL(endpoint)
                conn = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = CONNECT_TIMEOUT_MS
                    readTimeout = READ_TIMEOUT_MS
                    setRequestProperty("User-Agent", "FirmTrackPro/4.1 (Android)")
                }

                val responseCode = conn.responseCode
                if (responseCode != HttpURLConnection.HTTP_OK) {
                    return@withContext FotaCheckResult(
                        success = false,
                        errorMessage = "HTTP $responseCode: $model ($csc) not published on FOTA"
                    )
                }

                val body = BufferedReader(InputStreamReader(conn.inputStream)).use { it.readText() }

                val latestRegex = Regex("<latest([^>]*)>([^<]+)</latest>", RegexOption.IGNORE_CASE)
                val latestMatch = latestRegex.find(body)
                    ?: return@withContext FotaCheckResult(
                        success = false,
                        errorMessage = "No <latest> tag in Samsung FOTA XML"
                    )

                val attrs = latestMatch.groupValues[1]
                val fullVer = latestMatch.groupValues[2].trim()
                val apBuild = fullVer.split("/").firstOrNull()?.trim().orEmpty()
                if (apBuild.isBlank()) {
                    return@withContext FotaCheckResult(
                        success = false,
                        errorMessage = "Empty AP build in FOTA XML"
                    )
                }

                // Real Android OS version from Samsung's `<latest o="16">` attribute
                val osNum = Regex("o\\s*=\\s*\"([^\"]+)\"").find(attrs)?.groupValues?.getOrNull(1)?.trim()
                val (androidLabel, oneUiLabel) = mapRealOsAndOneUi(osNum, model, apBuild)

                // Real historical upgradable firmware strings from `<value>...</value>`
                val histBuilds = Regex("<value[^>]*>([^<]+)</value>", RegexOption.IGNORE_CASE)
                    .findAll(body)
                    .map { it.groupValues[1].trim() }
                    .filter { it.isNotBlank() && !it.equals(fullVer, ignoreCase = true) }
                    .distinct()
                    .take(8)
                    .toList()

                val patch = inferPatchDateFromBuild(apBuild)
                val kind = classifyUpdateKind(previousBuild = "", newBuild = apBuild)

                FotaCheckResult(
                    success = true,
                    latestBuild = apBuild,
                    fullVersion = fullVer,
                    androidVersion = androidLabel,
                    oneUiVersion = oneUiLabel,
                    patchDate = patch,
                    updateKind = kind,
                    historicalBuilds = histBuilds
                )
            } catch (e: Exception) {
                FotaCheckResult(
                    success = false,
                    errorMessage = e.localizedMessage ?: "Network error contacting Samsung FOTA"
                )
            } finally {
                conn?.disconnect()
            }
        }

    /**
     * Maps Samsung's real `<latest o="...">` Android OS number to real existing One UI versions.
     * Note: Samsung uses One UI 6.1 (Android 14), One UI 7.0 (Android 15),
     * One UI 8.0 / 8.5 (Android 16), One UI 9.0 (Android 17). One UI 9.1 does NOT exist.
     */
    fun mapRealOsAndOneUi(osAttr: String?, model: String, apBuild: String): Pair<String, String> {
        if (model.startsWith("SM-R5") || model.startsWith("SM-R6") || model.startsWith("SM-R4")) {
            return "Buds Firmware" to "Galaxy Buds"
        }
        if (model.startsWith("SM-L") || model.startsWith("SM-R8") || model.startsWith("SM-R9")) {
            return when (osAttr) {
                "16" -> "Wear OS 6" to "One UI 8 Watch"
                "15" -> "Wear OS 5.1" to "One UI 7 Watch"
                "14" -> "Wear OS 5" to "One UI 6 Watch"
                else -> "Wear OS" to "One UI Watch"
            }
        }

        val osInt = osAttr?.toIntOrNull()
        val yearChar = apBuild.takeLast(3).firstOrNull()?.uppercaseChar()
        val monthChar = apBuild.takeLast(2).firstOrNull()?.uppercaseChar()
        val isMid2026OrLater = (yearChar == 'Z' && monthChar != null && monthChar >= 'E') || yearChar == 'A'

        return when (osInt) {
            17 -> "Android 17" to "One UI 9.0"
            16 -> "Android 16" to if (isMid2026OrLater) "One UI 8.5" else "One UI 8.0"
            15 -> "Android 15" to "One UI 7.0"
            14 -> "Android 14" to "One UI 6.1"
            13 -> "Android 13" to "One UI 5.1"
            12 -> "Android 12" to "One UI 4.1"
            else -> {
                if (!osAttr.isNullOrBlank()) "Android $osAttr" to "One UI"
                else "Samsung OS" to "One UI"
            }
        }
    }

    /**
     * Checks whether `candidateBuild` is genuinely newer or updated relative to `referenceBuild`.
     * Prevents downgrades or identical strings from firing false "New Update" alerts.
     */
    fun isNewerOrUpdatedBuild(referenceBuild: String, candidateBuild: String): Boolean {
        val ref = referenceBuild.trim().uppercase(Locale.US)
        val cand = candidateBuild.trim().uppercase(Locale.US)
        if (cand.isBlank() || ref.isBlank()) return false
        if (ref == cand) return false

        // Compare last 4 chars of Samsung AP string: [OSGen][Year][Month][Revision]
        // Example: A346MUBUHGZJ8 -> G (OS), Z (2026), J (Oct), 8 (rev)
        if (ref.length >= 4 && cand.length >= 4) {
            val refSuffix = ref.takeLast(4)
            val candSuffix = cand.takeLast(4)
            val yearOrder = "STUVWXYZABCDEF" // W=2023, X=2024, Y=2025, Z=2026, A=2027
            val refYearIdx = yearOrder.indexOf(refSuffix[1])
            val candYearIdx = yearOrder.indexOf(candSuffix[1])
            if (refYearIdx >= 0 && candYearIdx >= 0 && candYearIdx != refYearIdx) {
                return candYearIdx > refYearIdx
            }
            if (candSuffix[2] != refSuffix[2]) {
                return candSuffix[2] > refSuffix[2]
            }
            return candSuffix[3] != refSuffix[3] && candSuffix[3] >= refSuffix[3]
        }
        return true
    }

    fun classifyUpdateKind(previousBuild: String, newBuild: String): UpdateKind {
        if (newBuild.length < 10) return UpdateKind.SECURITY_PATCH
        val suffix6 = newBuild.takeLast(6) // e.g. UHGZJ8 or S6BZK1
        val typeChar = suffix6.firstOrNull()?.uppercaseChar()
        if (previousBuild.length >= 4) {
            val prevOsChar = previousBuild.takeLast(4).firstOrNull()?.uppercaseChar()
            val newOsChar = newBuild.takeLast(4).firstOrNull()?.uppercaseChar()
            if (typeChar == 'U' && prevOsChar != null && newOsChar != null && newOsChar > prevOsChar) {
                return UpdateKind.MAJOR_ONE_UI
            }
        }
        return if (typeChar == 'S') UpdateKind.SECURITY_PATCH else UpdateKind.SECURITY_PATCH
    }

    fun inferPatchDateFromBuild(build: String): String {
        if (build.length < 3) return "Unknown patch"
        val yearCode = build[build.length - 3].uppercaseChar()
        val monthCode = build[build.length - 2].uppercaseChar()

        val year = when (yearCode) {
            'V' -> 2022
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

        return "Patch $monthName $year"
    }
}
