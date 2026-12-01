package com.firmtrack.pro.data

import androidx.compose.ui.graphics.Color
import java.util.Locale

data class SamsungCatalogEntry(
    val modelPrefix: String,
    val marketingName: String,
    val category: DeviceCategory,
    val iconStyle: SamsungIconStyle,
    val chassisTop: Color,
    val chassisBottom: Color,
    val frameColor: Color,
    val accentColor: Color
)

/**
 * Official Samsung Galaxy Model & Visual Finish Catalog.
 * Automatically resolves exact model codes (e.g. SM-A346M, SM-A366U, SM-F075M, SM-S938B)
 * to official names, device categories, real camera layouts, and authentic commercial color finishes.
 */
object SamsungModelCatalog {

    val entries: List<SamsungCatalogEntry> = listOf(
        // Galaxy S Ultra Flagships (Titanium squared chassis + 5-ring layout)
        SamsungCatalogEntry("SM-S948", "Galaxy S26 Ultra", DeviceCategory.PHONE, SamsungIconStyle.S_ULTRA_TITANIUM, Color(0xFFD9DEE6), Color(0xFFAAB4C2), Color(0xFF6B7787), Color(0xFF0B8F74)),
        SamsungCatalogEntry("SM-S938", "Galaxy S25 Ultra", DeviceCategory.PHONE, SamsungIconStyle.S_ULTRA_TITANIUM, Color(0xFFD2DCE8), Color(0xFF9EB0C6), Color(0xFF5F7085), Color(0xFF38BDF8)),
        SamsungCatalogEntry("SM-S928", "Galaxy S24 Ultra", DeviceCategory.PHONE, SamsungIconStyle.S_ULTRA_TITANIUM, Color(0xFFDAD5CC), Color(0xFFB3ABA0), Color(0xFF777066), Color(0xFFF5B841)),
        SamsungCatalogEntry("SM-S918", "Galaxy S23 Ultra", DeviceCategory.PHONE, SamsungIconStyle.S_ULTRA_TITANIUM, Color(0xFFC9D5CD), Color(0xFF95A89D), Color(0xFF596E62), Color(0xFF0B8F74)),
        SamsungCatalogEntry("SM-S908", "Galaxy S22 Ultra", DeviceCategory.PHONE, SamsungIconStyle.S_ULTRA_TITANIUM, Color(0xFFD7C8CE), Color(0xFFA9929B), Color(0xFF6E5861), Color(0xFFBE185D)),

        // Galaxy S / S+ / FE Flagships (Rounded floating rings)
        SamsungCatalogEntry("SM-S946", "Galaxy S26+", DeviceCategory.PHONE, SamsungIconStyle.S_FLAGSHIP_FLOATING, Color(0xFFD5E4F7), Color(0xFFA7C4E8), Color(0xFF6A8BB5), Color(0xFF2563EB)),
        SamsungCatalogEntry("SM-S941", "Galaxy S26", DeviceCategory.PHONE, SamsungIconStyle.S_FLAGSHIP_FLOATING, Color(0xFFE2E8F0), Color(0xFFBAC7D6), Color(0xFF7B8C9E), Color(0xFF0B8F74)),
        SamsungCatalogEntry("SM-S936", "Galaxy S25+", DeviceCategory.PHONE, SamsungIconStyle.S_FLAGSHIP_FLOATING, Color(0xFFCFE0F5), Color(0xFF96B8E3), Color(0xFF5D81AD), Color(0xFF1D4ED8)),
        SamsungCatalogEntry("SM-S931", "Galaxy S25", DeviceCategory.PHONE, SamsungIconStyle.S_FLAGSHIP_FLOATING, Color(0xFFD4ECE5), Color(0xFFA3D2C5), Color(0xFF629A8B), Color(0xFF059669)),
        SamsungCatalogEntry("SM-S926", "Galaxy S24+", DeviceCategory.PHONE, SamsungIconStyle.S_FLAGSHIP_FLOATING, Color(0xFFDAD6EE), Color(0xFFB1A8D9), Color(0xFF7268A3), Color(0xFF7C3AED)),
        SamsungCatalogEntry("SM-S921", "Galaxy S24", DeviceCategory.PHONE, SamsungIconStyle.S_FLAGSHIP_FLOATING, Color(0xFFF3EBD3), Color(0xFFD9CCA3), Color(0xFF998C62), Color(0xFFD97706)),
        SamsungCatalogEntry("SM-S916", "Galaxy S23+", DeviceCategory.PHONE, SamsungIconStyle.S_FLAGSHIP_FLOATING, Color(0xFFE7E2DC), Color(0xFFC4BDB4), Color(0xFF827B72), Color(0xFF475569)),
        SamsungCatalogEntry("SM-S911", "Galaxy S23", DeviceCategory.PHONE, SamsungIconStyle.S_FLAGSHIP_FLOATING, Color(0xFFDCE5DF), Color(0xFFB3C4BA), Color(0xFF6F8277), Color(0xFF0B8F74)),
        SamsungCatalogEntry("SM-S721", "Galaxy S24 FE", DeviceCategory.PHONE, SamsungIconStyle.S_FLAGSHIP_FLOATING, Color(0xFFCFE6F7), Color(0xFF98C5E8), Color(0xFF598BB3), Color(0xFF0284C7)),
        SamsungCatalogEntry("SM-S711", "Galaxy S23 FE", DeviceCategory.PHONE, SamsungIconStyle.S_FLAGSHIP_FLOATING, Color(0xFFD3EFE2), Color(0xFF9DD4BC), Color(0xFF5B997E), Color(0xFF10B981)),

        // Galaxy A-Series 2025/2026 (Official Raised Vertical Pill Camera Island + Key Island)
        SamsungCatalogEntry("SM-A566", "Galaxy A56 5G", DeviceCategory.PHONE, SamsungIconStyle.A_SERIES_PILL_ISLAND, Color(0xFFE7DCEB), Color(0xFFC6B1CE), Color(0xFF866D91), Color(0xFF9333EA)),
        SamsungCatalogEntry("SM-A366", "Galaxy A36 5G", DeviceCategory.PHONE, SamsungIconStyle.A_SERIES_PILL_ISLAND, Color(0xFFDCEAF2), Color(0xFFADC9DB), Color(0xFF6A8CA3), Color(0xFF0EA5E9)),
        SamsungCatalogEntry("SM-A266", "Galaxy A26 5G", DeviceCategory.PHONE, SamsungIconStyle.A_SERIES_PILL_ISLAND, Color(0xFFD7EFE5), Color(0xFFA3D4C0), Color(0xFF5E9982), Color(0xFF10B981)),
        SamsungCatalogEntry("SM-A166", "Galaxy A16 5G", DeviceCategory.PHONE, SamsungIconStyle.A_SERIES_PILL_ISLAND, Color(0xFFD4DFEC), Color(0xFFA5B8CE), Color(0xFF657B94), Color(0xFF3B82F6)),
        SamsungCatalogEntry("SM-A165", "Galaxy A16", DeviceCategory.PHONE, SamsungIconStyle.A_SERIES_PILL_ISLAND, Color(0xFFDAE4DF), Color(0xFFB0C2B9), Color(0xFF6E8278), Color(0xFF0B8F74)),

        // Galaxy A-Series 2023/2024 (Official Triple Floating Chrome Rings)
        SamsungCatalogEntry("SM-A556", "Galaxy A55 5G", DeviceCategory.PHONE, SamsungIconStyle.A_SERIES_TRIPLE_RINGS, Color(0xFFD6E8F8), Color(0xFFA2C6E8), Color(0xFF5D89B3), Color(0xFF0284C7)),
        SamsungCatalogEntry("SM-A356", "Galaxy A35 5G", DeviceCategory.PHONE, SamsungIconStyle.A_SERIES_TRIPLE_RINGS, Color(0xFFE0DCF5), Color(0xFFB5ADE3), Color(0xFF7268A8), Color(0xFF6366F1)),
        SamsungCatalogEntry("SM-A546", "Galaxy A54 5G", DeviceCategory.PHONE, SamsungIconStyle.A_SERIES_TRIPLE_RINGS, Color(0xFFDEF0C9), Color(0xFFB5D68F), Color(0xFF75964F), Color(0xFF65A30D)),
        SamsungCatalogEntry("SM-A346", "Galaxy A34 5G", DeviceCategory.PHONE, SamsungIconStyle.A_SERIES_TRIPLE_RINGS, Color(0xFFD7F0D3), Color(0xFFA1D4A0), Color(0xFF5E9660), Color(0xFF16A34A)),
        SamsungCatalogEntry("SM-A256", "Galaxy A25 5G", DeviceCategory.PHONE, SamsungIconStyle.A_SERIES_TRIPLE_RINGS, Color(0xFFDEEAF5), Color(0xFFAFC9E0), Color(0xFF6989A6), Color(0xFF2563EB)),
        SamsungCatalogEntry("SM-A155", "Galaxy A15", DeviceCategory.PHONE, SamsungIconStyle.A_SERIES_TRIPLE_RINGS, Color(0xFFE3ECF5), Color(0xFFB9CCE0), Color(0xFF738BA3), Color(0xFF3B82F6)),
        SamsungCatalogEntry("SM-A156", "Galaxy A15 5G", DeviceCategory.PHONE, SamsungIconStyle.A_SERIES_TRIPLE_RINGS, Color(0xFFD5E2EE), Color(0xFFA4BACF), Color(0xFF627D96), Color(0xFF1D4ED8)),

        // Galaxy F / M Series (Dual / Glossy Back Pattern)
        SamsungCatalogEntry("SM-F075", "Galaxy F07", DeviceCategory.PHONE, SamsungIconStyle.F_M_SERIES_DUAL_CAM, Color(0xFFD2EFE9), Color(0xFF9AD4C8), Color(0xFF52998B), Color(0xFF0D9488)),
        SamsungCatalogEntry("SM-E075", "Galaxy F07", DeviceCategory.PHONE, SamsungIconStyle.F_M_SERIES_DUAL_CAM, Color(0xFFD2EFE9), Color(0xFF9AD4C8), Color(0xFF52998B), Color(0xFF0D9488)),
        SamsungCatalogEntry("SM-E066", "Galaxy F06 5G", DeviceCategory.PHONE, SamsungIconStyle.F_M_SERIES_DUAL_CAM, Color(0xFFDCE4F5), Color(0xFFADBDE0), Color(0xFF697DA8), Color(0xFF4F46E5)),
        SamsungCatalogEntry("SM-E055", "Galaxy F05", DeviceCategory.PHONE, SamsungIconStyle.F_M_SERIES_DUAL_CAM, Color(0xFFCFDCEF), Color(0xFF9BB4D6), Color(0xFF58769E), Color(0xFF2563EB)),
        SamsungCatalogEntry("SM-E156", "Galaxy F15 5G", DeviceCategory.PHONE, SamsungIconStyle.F_M_SERIES_DUAL_CAM, Color(0xFFE5DBF2), Color(0xFFBFAEE0), Color(0xFF7B67A3), Color(0xFF7C3AED)),
        SamsungCatalogEntry("SM-E556", "Galaxy F55 5G", DeviceCategory.PHONE, SamsungIconStyle.F_M_SERIES_DUAL_CAM, Color(0xFFF2DFD3), Color(0xFFD9B29A), Color(0xFF9C7056), Color(0xFFEA580C)),
        SamsungCatalogEntry("SM-M356", "Galaxy M35 5G", DeviceCategory.PHONE, SamsungIconStyle.F_M_SERIES_DUAL_CAM, Color(0xFFD3E4F2), Color(0xFF9CBBD6), Color(0xFF597D9C), Color(0xFF0284C7)),
        SamsungCatalogEntry("SM-M556", "Galaxy M55 5G", DeviceCategory.PHONE, SamsungIconStyle.F_M_SERIES_DUAL_CAM, Color(0xFFD2ECE3), Color(0xFF99CFC0), Color(0xFF529180), Color(0xFF059669)),

        // Galaxy Z Fold Series
        SamsungCatalogEntry("SM-F976", "Galaxy Z Fold8", DeviceCategory.FOLDABLE, SamsungIconStyle.Z_FOLD_UNFOLDED, Color(0xFFD4DEE8), Color(0xFF9EB0C4), Color(0xFF5D7187), Color(0xFF0B8F74)),
        SamsungCatalogEntry("SM-F966", "Galaxy Z Fold7", DeviceCategory.FOLDABLE, SamsungIconStyle.Z_FOLD_UNFOLDED, Color(0xFFD4DCEB), Color(0xFF9FADCB), Color(0xFF5E6F91), Color(0xFF2563EB)),
        SamsungCatalogEntry("SM-F956", "Galaxy Z Fold6", DeviceCategory.FOLDABLE, SamsungIconStyle.Z_FOLD_UNFOLDED, Color(0xFFDDDCE5), Color(0xFFB3B0C4), Color(0xFF726E87), Color(0xFF475569)),
        SamsungCatalogEntry("SM-F946", "Galaxy Z Fold5", DeviceCategory.FOLDABLE, SamsungIconStyle.Z_FOLD_UNFOLDED, Color(0xFFD6E4F0), Color(0xFFA6C0D6), Color(0xFF638099), Color(0xFF0284C7)),

        // Galaxy Z Flip Series (Folder Flex Window)
        SamsungCatalogEntry("SM-F761", "Galaxy Z Flip7", DeviceCategory.FOLDABLE, SamsungIconStyle.Z_FLIP_FLEX_WINDOW, Color(0xFFE7DAF2), Color(0xFFC1A8DB), Color(0xFF7E619E), Color(0xFF9333EA)),
        SamsungCatalogEntry("SM-F741", "Galaxy Z Flip6", DeviceCategory.FOLDABLE, SamsungIconStyle.Z_FLIP_FLEX_WINDOW, Color(0xFFD5F0E3), Color(0xFF9DD6BC), Color(0xFF55997A), Color(0xFF10B981)),
        SamsungCatalogEntry("SM-F731", "Galaxy Z Flip5", DeviceCategory.FOLDABLE, SamsungIconStyle.Z_FLIP_FLEX_WINDOW, Color(0xFFDCF2E7), Color(0xFFA7DBC2), Color(0xFF5E9C7F), Color(0xFF059669)),

        // Galaxy Tab S Series
        SamsungCatalogEntry("SM-X920", "Galaxy Tab S10 Ultra", DeviceCategory.TABLET, SamsungIconStyle.TAB_S_ULTRA, Color(0xFFD7DCE2), Color(0xFFA7B0BA), Color(0xFF646F7A), Color(0xFF0B8F74)),
        SamsungCatalogEntry("SM-X820", "Galaxy Tab S10+", DeviceCategory.TABLET, SamsungIconStyle.TAB_S_ULTRA, Color(0xFFDCE1E8), Color(0xFFAFB9C4), Color(0xFF6C7885), Color(0xFF0284C7)),
        SamsungCatalogEntry("SM-X910", "Galaxy Tab S9 Ultra", DeviceCategory.TABLET, SamsungIconStyle.TAB_S_ULTRA, Color(0xFFD5D7DB), Color(0xFFA5A9B0), Color(0xFF636870), Color(0xFF475569)),

        // Galaxy Watch Series
        SamsungCatalogEntry("SM-L705", "Galaxy Watch Ultra", DeviceCategory.WATCH, SamsungIconStyle.WATCH_ULTRA, Color(0xFFD2D8DE), Color(0xFF9EA8B3), Color(0xFF5E6873), Color(0xFFF97316)),
        SamsungCatalogEntry("SM-L715", "Galaxy Watch Ultra 2", DeviceCategory.WATCH, SamsungIconStyle.WATCH_ULTRA, Color(0xFFD2D8DE), Color(0xFF9EA8B3), Color(0xFF5E6873), Color(0xFFF97316)),
        SamsungCatalogEntry("SM-L300", "Galaxy Watch7", DeviceCategory.WATCH, SamsungIconStyle.WATCH_CLASSIC, Color(0xFFD8E6DF), Color(0xFFA8C4B6), Color(0xFF658777), Color(0xFF0B8F74)),
        SamsungCatalogEntry("SM-L310", "Galaxy Watch7 44mm", DeviceCategory.WATCH, SamsungIconStyle.WATCH_CLASSIC, Color(0xFFD8E6DF), Color(0xFFA8C4B6), Color(0xFF658777), Color(0xFF0B8F74)),
        SamsungCatalogEntry("SM-R940", "Galaxy Watch6", DeviceCategory.WATCH, SamsungIconStyle.WATCH_CLASSIC, Color(0xFFDAE0E8), Color(0xFFACB6C4), Color(0xFF6A7585), Color(0xFF0284C7)),

        // Galaxy Buds Series
        SamsungCatalogEntry("SM-R640", "Galaxy Buds4 Pro", DeviceCategory.BUDS, SamsungIconStyle.BUDS_PRO_BLADE, Color(0xFFDCE4EC), Color(0xFFB2C0CF), Color(0xFF6E7F91), Color(0xFF0B8F74)),
        SamsungCatalogEntry("SM-R630", "Galaxy Buds3 Pro", DeviceCategory.BUDS, SamsungIconStyle.BUDS_PRO_BLADE, Color(0xFFDDE3EB), Color(0xFFB3BECD), Color(0xFF707E91), Color(0xFF38BDF8)),
        SamsungCatalogEntry("SM-R530", "Galaxy Buds3", DeviceCategory.BUDS, SamsungIconStyle.BUDS_PRO_BLADE, Color(0xFFE6EBF0), Color(0xFFC2CCD6), Color(0xFF7E8B99), Color(0xFF0B8F74))
    )

    fun lookup(modelCode: String): SamsungCatalogEntry? {
        val norm = modelCode.trim().uppercase(Locale.US)
        if (norm.isBlank()) return null
        return entries.firstOrNull { norm.startsWith(it.modelPrefix) }
    }

    fun inferStyle(modelCode: String, fallbackCategory: DeviceCategory): SamsungIconStyle {
        lookup(modelCode)?.let { return it.iconStyle }
        val norm = modelCode.trim().uppercase(Locale.US)
        return when {
            norm.startsWith("SM-S9") && norm.length >= 6 && norm[5] == '8' -> SamsungIconStyle.S_ULTRA_TITANIUM
            norm.startsWith("SM-S") -> SamsungIconStyle.S_FLAGSHIP_FLOATING
            norm.startsWith("SM-A") && (norm.contains("66") || norm.contains("65")) -> SamsungIconStyle.A_SERIES_PILL_ISLAND
            norm.startsWith("SM-A") -> SamsungIconStyle.A_SERIES_TRIPLE_RINGS
            norm.startsWith("SM-F0") || norm.startsWith("SM-E") || norm.startsWith("SM-M") -> SamsungIconStyle.F_M_SERIES_DUAL_CAM
            norm.startsWith("SM-F9") -> SamsungIconStyle.Z_FOLD_UNFOLDED
            norm.startsWith("SM-F7") -> SamsungIconStyle.Z_FLIP_FLEX_WINDOW
            norm.startsWith("SM-X") || norm.startsWith("SM-T") -> SamsungIconStyle.TAB_S_ULTRA
            norm.startsWith("SM-L7") -> SamsungIconStyle.WATCH_ULTRA
            norm.startsWith("SM-L") || norm.startsWith("SM-R9") || norm.startsWith("SM-R8") -> SamsungIconStyle.WATCH_CLASSIC
            norm.startsWith("SM-R6") || norm.startsWith("SM-R5") || norm.startsWith("SM-R4") -> SamsungIconStyle.BUDS_PRO_BLADE
            else -> when (fallbackCategory) {
                DeviceCategory.PHONE -> SamsungIconStyle.A_SERIES_TRIPLE_RINGS
                DeviceCategory.FOLDABLE -> SamsungIconStyle.Z_FOLD_UNFOLDED
                DeviceCategory.TABLET -> SamsungIconStyle.TAB_S_ULTRA
                DeviceCategory.WATCH -> SamsungIconStyle.WATCH_CLASSIC
                DeviceCategory.BUDS -> SamsungIconStyle.BUDS_PRO_BLADE
            }
        }
    }

    fun colorsFor(modelCode: String, style: SamsungIconStyle): Triple<Color, Color, Color> {
        lookup(modelCode)?.let { return Triple(it.chassisTop, it.chassisBottom, it.accentColor) }
        return when (style) {
            SamsungIconStyle.S_ULTRA_TITANIUM -> Triple(Color(0xFFD5DCE4), Color(0xFFA2AEBC), Color(0xFF0B8F74))
            SamsungIconStyle.S_FLAGSHIP_FLOATING -> Triple(Color(0xFFD6E5F5), Color(0xFFA5C2E3), Color(0xFF2563EB))
            SamsungIconStyle.A_SERIES_PILL_ISLAND -> Triple(Color(0xFFE0ECF5), Color(0xFFACC6DB), Color(0xFF0EA5E9))
            SamsungIconStyle.A_SERIES_TRIPLE_RINGS -> Triple(Color(0xFFD8F0D8), Color(0xFFA5D6A7), Color(0xFF16A34A))
            SamsungIconStyle.F_M_SERIES_DUAL_CAM -> Triple(Color(0xFFD3EFE9), Color(0xFF9BD4C9), Color(0xFF0D9488))
            SamsungIconStyle.Z_FOLD_UNFOLDED -> Triple(Color(0xFFD6DEE8), Color(0xFFA5B3C4), Color(0xFF0B8F74))
            SamsungIconStyle.Z_FLIP_FLEX_WINDOW -> Triple(Color(0xFFE6DAF2), Color(0xFFC0A9DB), Color(0xFF9333EA))
            SamsungIconStyle.TAB_S_ULTRA -> Triple(Color(0xFFD7DCE2), Color(0xFFA8B0BA), Color(0xFF0B8F74))
            SamsungIconStyle.WATCH_ULTRA -> Triple(Color(0xFFD2D8DE), Color(0xFF9EA8B3), Color(0xFFF97316))
            SamsungIconStyle.WATCH_CLASSIC -> Triple(Color(0xFFD8E6DF), Color(0xFFA8C4B6), Color(0xFF0B8F74))
            SamsungIconStyle.BUDS_PRO_BLADE -> Triple(Color(0xFFDCE4EC), Color(0xFFB3C0CF), Color(0xFF38BDF8))
        }
    }
}
