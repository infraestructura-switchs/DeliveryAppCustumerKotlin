package com.freshfastfood

import com.freshfastfood.core.checkout.CheckoutContractNormalizer
import com.freshfastfood.core.format.ChasquiFormatters
import com.freshfastfood.feature.integration.NestJsClientMappers
import com.google.gson.JsonParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Deterministic JVM regression tests for M02 Oleada 2 — App Cliente:
 * - M02-A04: strict dd-MM-yyyy -> yyyy-MM-dd, 12h AM/PM -> 24h, strict area_id matching, delivery_charge mapping.
 * - M02-A09..A11: es-CO COP currency and ISO-8601 date formatting.
 */
class M02Oleada2ClienteTest {

    @Test
    fun normalizeDate_convertsDdMmYyyyAndSlashToIso() {
        assertEquals("2026-04-12", CheckoutContractNormalizer.normalizeDateToIso("12-04-2026"))
        assertEquals("2026-04-12", CheckoutContractNormalizer.normalizeDateToIso("12/04/2026"))
        assertEquals("2026-04-12", CheckoutContractNormalizer.normalizeDateToIso("2026-04-12"))
    }

    @Test
    fun normalizeDate_rejectsImpossibleAndMalformedDatesWithoutFallback() {
        assertNull(CheckoutContractNormalizer.normalizeDateToIso("31-02-2026"))
        assertNull(CheckoutContractNormalizer.normalizeDateToIso("not-a-date"))
        assertNull(CheckoutContractNormalizer.normalizeDateToIso(""))
        assertNull(CheckoutContractNormalizer.normalizeDateToIso(null))
    }

    @Test
    fun normalizeTime_converts12hAmPmAndRangesTo24h() {
        assertEquals("14:30", CheckoutContractNormalizer.normalizeTimeTo24h("02:30 PM - 04:00 PM"))
        assertEquals("09:00", CheckoutContractNormalizer.normalizeTimeTo24h("9:00 AM"))
        assertEquals("00:15", CheckoutContractNormalizer.normalizeTimeTo24h("12:15 AM"))
        assertEquals("12:00", CheckoutContractNormalizer.normalizeTimeTo24h("12:00 PM"))
        assertEquals("18:45", CheckoutContractNormalizer.normalizeTimeTo24h("18:45"))
    }

    @Test
    fun normalizeTime_rejectsInvalidTimesWithoutSilentDefault() {
        assertNull(CheckoutContractNormalizer.normalizeTimeTo24h("25:99"))
        assertNull(CheckoutContractNormalizer.normalizeTimeTo24h("sin franja"))
        assertNull(CheckoutContractNormalizer.normalizeTimeTo24h(""))
    }

    @Test
    fun resolveAreaId_matchesCaseAndAccentInsensitivelyWithoutArbitraryFallback() {
        val areas = listOf(10 to "Centro", 22 to "La Pradera", 35 to "San José")
        assertEquals(35, CheckoutContractNormalizer.resolveAreaId(null, "san jose", areas))
        assertEquals(22, CheckoutContractNormalizer.resolveAreaId(22, "Centro", areas))
        assertNull(CheckoutContractNormalizer.resolveAreaId(null, "Zona Inexistente", areas))
        assertNull(CheckoutContractNormalizer.resolveAreaId(null, "", areas))
    }

    @Test
    fun mapAddresses_preservesDeliveryChargeFromNestJsPayload() {
        val raw = JsonParser.parseString(
            """[{"id":5,"city_id":1,"hno":"Cra 10 #20-30","society":"Edificio Sol","area":"Centro","landmark":"Parque","type":"Casa","name":"Cliente Demo","delivery_charge":4500}]"""
        )
        val addresses = NestJsClientMappers.mapAddresses(raw)
        assertEquals(1, addresses.size)
        assertEquals(4500f, addresses[0].deliveryCharge, 0.01f)
        assertEquals("Centro", addresses[0].area)
    }

    @Test
    fun chasquiFormatters_formatsCopAndIsoDateInEsCo() {
        val formattedCop = ChasquiFormatters.formatCop(12500.0, "$")
        assertTrue("Expected COP thousands separator, got: $formattedCop", formattedCop.startsWith("$") && formattedCop.contains("12") && formattedCop.contains("500"))
        assertEquals("$0", ChasquiFormatters.formatCop("invalid", "$"))

        val formattedDate = ChasquiFormatters.formatDisplayDate("2026-04-12T15:30:00.000Z")
        assertFalse("ISO T/Z must not be shown verbatim", formattedDate.contains("T") || formattedDate.endsWith("Z"))
        assertTrue("Expected 2026 in formatted date: $formattedDate", formattedDate.contains("2026"))
    }
}
