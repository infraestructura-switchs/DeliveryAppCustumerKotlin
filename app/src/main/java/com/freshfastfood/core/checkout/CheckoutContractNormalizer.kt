package com.freshfastfood.core.checkout

import java.text.Normalizer
import java.text.SimpleDateFormat
import java.util.Locale

/**
 * Strict checkout payload normalizer for M02-A04 (B02-V01 Android-independent fixes).
 * Never substitutes silent fallback dates ("2030-01-01"), times ("12:00"), or arbitrary areas.
 */
object CheckoutContractNormalizer {

    private val isoDateRegex = Regex("^(\\d{4})-(\\d{2})-(\\d{2})$")
    private val dmyDashRegex = Regex("^(\\d{1,2})-(\\d{1,2})-(\\d{4})$")
    private val dmySlashRegex = Regex("^(\\d{1,2})/(\\d{1,2})/(\\d{4})$")
    private val time12hRegex = Regex("(\\d{1,2}):(\\d{2})\\s*([AaPp]\\.?\\s*[Mm]\\.?)")
    private val time24hRegex = Regex("\\b(\\d{1,2}):(\\d{2})\\b")

    /**
     * Normalizes yyyy-MM-dd, dd-MM-yyyy, or dd/MM/yyyy into strict yyyy-MM-dd.
     * Returns null on malformed or impossible calendar dates (e.g. 31-02-2026).
     */
    fun normalizeDateToIso(raw: String?): String? {
        val value = raw?.trim().orEmpty()
        if (value.isEmpty()) return null

        val (year, month, day) = when {
            isoDateRegex.matches(value) -> {
                val m = isoDateRegex.matchEntire(value)!!
                Triple(m.groupValues[1].toInt(), m.groupValues[2].toInt(), m.groupValues[3].toInt())
            }
            dmyDashRegex.matches(value) -> {
                val m = dmyDashRegex.matchEntire(value)!!
                Triple(m.groupValues[3].toInt(), m.groupValues[2].toInt(), m.groupValues[1].toInt())
            }
            dmySlashRegex.matches(value) -> {
                val m = dmySlashRegex.matchEntire(value)!!
                Triple(m.groupValues[3].toInt(), m.groupValues[2].toInt(), m.groupValues[1].toInt())
            }
            else -> return null
        }

        val formatted = String.format(Locale.US, "%04d-%02d-%02d", year, month, day)
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }
        return runCatching {
            val parsed = sdf.parse(formatted) ?: return null
            if (sdf.format(parsed) == formatted) formatted else null
        }.getOrNull()
    }

    /**
     * Normalizes 12h AM/PM (single or range like "02:30 PM - 04:00 PM") or 24h ("09:00")
     * into strict 24h HH:mm. Returns null if unparseable or out of range.
     */
    fun normalizeTimeTo24h(raw: String?): String? {
        val value = raw?.trim().orEmpty()
        if (value.isEmpty()) return null

        val match12 = time12hRegex.find(value)
        if (match12 != null) {
            val hour12 = match12.groupValues[1].toIntOrNull() ?: return null
            val minute = match12.groupValues[2].toIntOrNull() ?: return null
            if (hour12 !in 1..12 || minute !in 0..59) return null
            val meridiem = match12.groupValues[3].replace(".", "").replace(" ", "").uppercase(Locale.US)
            val hour24 = when {
                meridiem == "AM" && hour12 == 12 -> 0
                meridiem == "AM" -> hour12
                meridiem == "PM" && hour12 == 12 -> 12
                meridiem == "PM" -> hour12 + 12
                else -> return null
            }
            return String.format(Locale.US, "%02d:%02d", hour24, minute)
        }

        val match24 = time24hRegex.find(value) ?: return null
        val hour24 = match24.groupValues[1].toIntOrNull() ?: return null
        val minute = match24.groupValues[2].toIntOrNull() ?: return null
        if (hour24 !in 0..23 || minute !in 0..59) return null
        return String.format(Locale.US, "%02d:%02d", hour24, minute)
    }

    /**
     * Resolves area_id strictly without arbitrary fallback to areas.first() or 1.
     * - If requestedAreaId is > 0 and present in areas (or areas is empty), returns it.
     * - Otherwise matches addressAreaName normalized (case- and accent-insensitive) against areas.
     * - Returns null if no deterministic match exists.
     */
    fun resolveAreaId(
        requestedAreaId: Int?,
        addressAreaName: String?,
        areas: List<Pair<Int, String>>
    ): Int? {
        if (requestedAreaId != null && requestedAreaId > 0) {
            if (areas.isEmpty() || areas.any { it.first == requestedAreaId }) {
                return requestedAreaId
            }
        }
        val target = normalizeLabel(addressAreaName)
        if (target.isEmpty() || areas.isEmpty()) return null
        return areas.firstOrNull { normalizeLabel(it.second) == target }?.first
    }

    private fun normalizeLabel(raw: String?): String {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.isEmpty()) return ""
        val decomposed = Normalizer.normalize(trimmed, Normalizer.Form.NFD)
        return decomposed.replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
            .lowercase(Locale.US)
            .replace(Regex("\\s+"), " ")
    }
}
