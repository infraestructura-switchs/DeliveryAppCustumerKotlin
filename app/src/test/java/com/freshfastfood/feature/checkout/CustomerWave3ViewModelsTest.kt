package com.freshfastfood.feature.checkout

import com.freshfastfood.core.network.ApiEnvironment
import com.freshfastfood.core.result.AppResult
import com.freshfastfood.core.result.ErrorKind
import com.freshfastfood.model.Area
import com.freshfastfood.model.Couponlist
import com.freshfastfood.model.MyOrder
import com.freshfastfood.model.OrderTrack
import com.freshfastfood.model.RestResponse
import com.freshfastfood.model.UpdateAddress
import com.google.gson.Gson
import com.google.gson.JsonObject
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CustomerWave3ViewModelsTest {

    private class FakeCheckoutRepo : CustomerCheckoutRepository {
        override suspend fun getAreas() = AppResult.Success(
            Gson().fromJson("""{"Result":"true","cities":[{"city_id":"1","city_name":"Tuluá"}],"ResultData":[{"id":"1","name":"Centro","city_id":"1"}]}""", Area::class.java)
        )
        override suspend fun saveAddress(body: JsonObject) = AppResult.Success(
            Gson().fromJson("""{"Result":"true","ResponseMsg":"Dirección guardada"}""", UpdateAddress::class.java)
        )
        override suspend fun getCoupons() = AppResult.Success(
            listOf(Gson().fromJson("""{"id":"1","c_title":"LAB10","c_value":"2000","min_amt":10000}""", Couponlist::class.java))
        )
        override suspend fun checkCoupon(uid: String, couponId: String) = AppResult.Success(
            Gson().fromJson("""{"Result":"true","ResponseMsg":"Cupón válido"}""", RestResponse::class.java)
        )
        override suspend fun getOrderForTracking(uid: String, orderId: String) = AppResult.Error("unused", ErrorKind.UNKNOWN)
        override suspend fun getOrderTrackCoordinates(uid: String, orderId: String) = AppResult.Error("unused", ErrorKind.UNKNOWN)
    }

    @Test
    fun checkoutValidator_blocksEmptyCartOutOfStockAndDuplicateSubmit() {
        assertFalse(CustomerCheckoutValidator.validateBeforeSubmit(0, false, 20000.0, 10000, true, true, false).valid)
        assertFalse(CustomerCheckoutValidator.validateBeforeSubmit(2, true, 20000.0, 10000, true, true, false).valid)
        assertFalse(CustomerCheckoutValidator.validateBeforeSubmit(2, false, 20000.0, 10000, true, true, true).valid)
        assertFalse(CustomerCheckoutValidator.validateBeforeSubmit(2, false, 5000.0, 10000, true, true, false).valid)
        assertTrue(CustomerCheckoutValidator.validateBeforeSubmit(2, false, 20000.0, 10000, true, true, false).valid)
    }

    @Test
    fun couponViewModel_enforcesMinimumAmountAndBackendCheck() {
        val vm = CouponViewModel(FakeCheckoutRepo(), Dispatchers.Unconfined)
        vm.loadCoupons()
        val coupon = vm.uiState.value.coupons.first()

        // Below minimum rejected
        vm.applyCoupon("9001", coupon, 8000, "Monto insuficiente")
        assertEquals("Monto insuficiente", vm.uiState.value.bannerError)

        // Above minimum accepted after backend check
        vm.applyCoupon("9001", coupon, 20000, "Monto insuficiente")
        assertNotNull(vm.uiState.value.appliedCoupon)
        assertEquals(2000, vm.uiState.value.appliedCoupon!!.first)
    }

    @Test
    fun apiEnvironment_blocksProductionInDebugLabGuardrail() {
        assertEquals(ApiEnvironment.MOCK_LAB, ApiEnvironment.resolve("http://127.0.0.1:18080/", true))
        assertEquals(ApiEnvironment.INTEGRATED_LAB, ApiEnvironment.resolve("http://127.0.0.1:3000/", true))
        var blocked = false
        try {
            ApiEnvironment.assertLabSafe("https://delivery-prod.example/", isDebug = true)
        } catch (_: IllegalStateException) {
            blocked = true
        }
        assertTrue(blocked)
    }
}
