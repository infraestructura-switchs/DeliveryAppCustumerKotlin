package com.freshfastfood

import com.freshfastfood.database.MyCart
import com.freshfastfood.feature.fragments.CartPricingCalculator
import com.freshfastfood.feature.fragments.RemoteCustomerFragmentsRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CustomerWave5FragmentsTest {

    @Test
    fun cartPricing_computesDiscountsAndTotalsAccurately() {
        val item1 = MyCart().apply {
            pid = "101"
            title = "Combo Desayuno"
            cost = "20000"
            qty = "2"
            discount = 10 // 18000 * 2 = 36000
        }
        val item2 = MyCart().apply {
            pid = "102"
            title = "Jugo Natural"
            cost = "5000"
            qty = "1"
            discount = 0 // 5000 * 1 = 5000
        }
        val totals = CartPricingCalculator.calculateCartTotals(listOf(item1, item2))
        assertEquals(3, totals.totalItems)
        assertEquals(41000.0, totals.subtotal, 0.01)
    }

    @Test
    fun checkoutSummary_appliesDeliveryTaxCouponAndPickupRules() {
        val deliverySummary = CartPricingCalculator.calculateCheckoutSummary(
            subtotal = 20000.0,
            taxPercent = 5.0, // 1000
            deliveryCharge = 4000.0,
            isPickupMyself = false,
            couponDiscount = 2000,
            walletApplied = 0f,
            walletBalance = 10000f,
            isOnlineGateway = false
        )
        assertEquals(1000.0, deliverySummary.taxAmount, 0.01)
        assertEquals(4000.0, deliverySummary.deliveryCharge, 0.01)
        assertEquals(23000.0, deliverySummary.finalTotal, 0.01)

        val pickupSummary = CartPricingCalculator.calculateCheckoutSummary(
            subtotal = 20000.0,
            taxPercent = 0.0,
            deliveryCharge = 4000.0,
            isPickupMyself = true,
            couponDiscount = 0,
            walletApplied = 5000f,
            walletBalance = 5000f,
            isOnlineGateway = true
        )
        assertEquals(0.0, pickupSummary.deliveryCharge, 0.01)
        assertEquals(5000.0, pickupSummary.walletDeduction, 0.01)
        assertEquals(15000.0, pickupSummary.finalTotal, 0.01)
    }

    @Test
    fun orderPayload_preservesExactPhpContractKeys() {
        val item = MyCart().apply {
            id = "1"
            pid = "101"
            image = "media/prod.png"
            title = "Combo"
            weight = "1 und"
            cost = "18500"
            qty = "1"
        }
        val payload = RemoteCustomerFragmentsRepository.buildOrderPayload(
            uid = "9001",
            time = "08:00 AM - 12:00 PM",
            date = "18-12-2026",
            total = 22500.0,
            payment = "Efectivo contra entrega",
            addressLine = "Cra 25 # 28-14",
            addressId = "501",
            cityId = "1",
            tax = "0",
            tid = "0",
            couponAmt = 0,
            couponId = 0,
            walletAmt = 0f,
            items = listOf(item)
        )
        assertEquals("9001", payload.get("uid").asString)
        assertEquals("08:00 AM - 12:00 PM", payload.get("timesloat").asString)
        assertEquals("501", payload.get("address_id").asString)
        assertEquals("1", payload.get("city_id").asString)
        assertTrue(payload.get("pname").isJsonArray)
        assertEquals(1, payload.getAsJsonArray("pname").size())
        assertFalse(payload.get("p_method").asString.isEmpty())
    }
}
