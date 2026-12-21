package com.freshfastfood.feature.orders

import com.freshfastfood.core.result.AppResult
import com.freshfastfood.core.result.ErrorKind
import com.freshfastfood.feature.catalog.ItemDetailsViewModel
import com.freshfastfood.model.MyOrder
import com.freshfastfood.model.Price
import com.freshfastfood.model.RestResponse
import com.google.gson.Gson
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class CustomerCatalogAndOrderViewModelTest {

    @Test
    fun itemDetails_discountComputation_isAccurate() {
        val p = Gson().fromJson("""{"product_type":"1 kg","product_price":"20000"}""", Price::class.java)
        assertEquals(18000.0, ItemDetailsViewModel.computeDiscountedPrice(p, 10), 0.01)
        assertEquals(20000.0, ItemDetailsViewModel.computeDiscountedPrice(p, 0), 0.01)
    }

    @Test
    fun orderDetail_loadsAndCancelsCleanly() {
        val sampleOrder = Gson().fromJson(
            """{"Result":"true","ResponseMsg":"OK","orderid":"7001","status":"Pending","total_amt":22500,"sub_total":18500,"d_charge":"4000","tax":0,"israted":"No"}""",
            MyOrder::class.java
        )
        val okRest = Gson().fromJson("""{"Result":"true","ResponseMsg":"Pedido cancelado"}""", RestResponse::class.java)

        val vm = CustomerOrderDetailViewModel(
            repository = object : CustomerOrderRepository {
                override suspend fun getOrderDetail(uid: String, orderId: String) = AppResult.Success(sampleOrder)
                override suspend fun cancelOrder(uid: String, orderId: String) = AppResult.Success(okRest)
            },
            dispatcher = Dispatchers.Unconfined
        )

        vm.loadOrder("9001", "7001")
        assertNotNull(vm.uiState.value.order)
        assertEquals("7001", vm.uiState.value.order!!.getmOrderid())

        vm.cancelOrder("9001", "7001")
        assertEquals("Pedido cancelado", vm.uiState.value.cancelledMessage)
    }

    @Test
    fun orderDetail_onNetworkError_surfacesMessage() {
        val vm = CustomerOrderDetailViewModel(
            repository = object : CustomerOrderRepository {
                override suspend fun getOrderDetail(uid: String, orderId: String) =
                    AppResult.Error("Sin conexión", ErrorKind.NETWORK)
                override suspend fun cancelOrder(uid: String, orderId: String) =
                    AppResult.Error("Sin conexión", ErrorKind.NETWORK)
            },
            dispatcher = Dispatchers.Unconfined
        )

        vm.loadOrder("9001", "7001")
        assertEquals("Sin conexión", vm.uiState.value.errorMessage)
    }
}
