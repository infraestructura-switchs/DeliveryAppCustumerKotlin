package com.freshfastfood.feature.home

import com.freshfastfood.core.result.AppResult
import com.freshfastfood.core.result.ErrorKind
import com.freshfastfood.model.Home
import com.google.gson.Gson
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CustomerHomeViewModelTest {

    private fun sampleHome(maintenance: Int = 0): Home {
        val json = """
            {
              "ResponseCode": "200",
              "Result": "true",
              "ResponseMsg": "OK",
              "ResultData": {
                "Banner": [{"id": "1", "bimg": "", "cid": "10"}],
                "Catlist": [{"id": "10", "catname": "Restaurantes", "catimg": "", "count": "5"}],
                "Productlist": [{"id": "501", "product_name": "Combo Almuerzo", "seller_name": "Aliado Lab", "discount": 10, "stock": 1, "price": [{"product_price": "18500", "product_type": "Personal"}]}],
                "Dynamic_section": [],
                "Main_Data": {"currency": "$", "o_min": 10000, "tax": "0", "maintaince": $maintenance},
                "Remain_notification": 3,
                "wallet": 15000
              }
            }
        """.trimIndent()
        return Gson().fromJson(json, Home::class.java)
    }

    @Test
    fun loadHome_populatesCategoriesProductsAndNotifications() {
        val vm = CustomerHomeViewModel(
            repository = object : CustomerHomeRepository {
                override suspend fun getHome(uid: String) = AppResult.Success(sampleHome(0))
            },
            dispatcher = Dispatchers.Unconfined
        )

        vm.loadHome("9001")
        val state = vm.uiState.value
        assertFalse(state.isMaintenanceMode)
        assertEquals(1, state.categories.size)
        assertEquals("Restaurantes", state.categories.first().catname)
        assertEquals(1, state.products.size)
        assertEquals(3, state.unreadNotifications)
    }

    @Test
    fun loadHome_whenMaintenanceEnabled_hidesActionBarAndSetsFlag() {
        val vm = CustomerHomeViewModel(
            repository = object : CustomerHomeRepository {
                override suspend fun getHome(uid: String) = AppResult.Success(sampleHome(1))
            },
            dispatcher = Dispatchers.Unconfined
        )

        vm.loadHome("9001")
        assertTrue(vm.uiState.value.isMaintenanceMode)
        assertFalse(vm.uiState.value.showActionBar)
    }

    @Test
    fun loadHome_onNetworkError_setsErrorMessage() {
        val vm = CustomerHomeViewModel(
            repository = object : CustomerHomeRepository {
                override suspend fun getHome(uid: String) = AppResult.Error("Sin conexión", ErrorKind.NETWORK)
            },
            dispatcher = Dispatchers.Unconfined
        )

        vm.loadHome("9001")
        assertEquals("Sin conexión", vm.uiState.value.errorMessage)
    }
}
