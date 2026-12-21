package com.freshfastfood

import com.freshfastfood.core.result.AppResult
import com.freshfastfood.feature.notifications.CustomerNotificationsRepository
import com.freshfastfood.feature.profile.CustomerProfileRepository
import com.freshfastfood.feature.profile.CustomerProfileUpdateRequest
import com.freshfastfood.feature.profile.CustomerProfileViewModel
import com.freshfastfood.model.AreaD
import com.freshfastfood.model.CCode
import com.freshfastfood.model.LoginUser
import com.freshfastfood.model.Noti
import com.freshfastfood.model.User
import com.google.gson.Gson
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CustomerWave4ViewModelsTest {

    @Test
    fun notifications_supportsImageUrlIconUrlAndFallback() = runBlocking {
        val gson = Gson()
        val withNewFields = gson.fromJson(
            """{"id":"n1","title":"Pedido entregado","msg":"Tu pedido fue entregado","img":"legacy.png","image_url":"https://lab.local/banner.png","icon_url":"https://lab.local/icon.png","IS_READ":0}""",
            Noti::class.java
        )
        val legacyOnly = gson.fromJson(
            """{"id":"n2","title":"Promo","img":"legacy_only.png"}""",
            Noti::class.java
        )
        val repo = object : CustomerNotificationsRepository {
            override suspend fun fetchNotifications(uid: String) = AppResult.Success(listOf(withNewFields, legacyOnly))
            override suspend fun markAsRead(uid: String, nid: String) = AppResult.Success(0)
        }
        val list = (repo.fetchNotifications("u1") as AppResult.Success).data
        assertEquals(2, list.size)
        assertEquals("https://lab.local/banner.png", list[0].resolvedImageUrl())
        assertEquals("https://lab.local/icon.png", list[0].iconUrl)
        assertEquals("legacy_only.png", list[1].resolvedImageUrl())
        assertEquals(0, (repo.markAsRead("u1", "n1") as AppResult.Success).data)
    }

    @Test
    fun profile_validationHelpersAndDirectUpdateContract() = runBlocking {
        assertTrue(CustomerProfileViewModel.isEmailValid("cliente@chasqui.test"))
        assertFalse(CustomerProfileViewModel.isEmailValid("sin-arroba"))
        assertEquals("", CustomerProfileViewModel.safe("null"))
        assertEquals("2026-04-16", CustomerProfileViewModel.formatMemberSince("2026-04-16 10:22:00"))
        assertEquals("", CustomerProfileViewModel.formatMemberSince("0000-00-00"))
        assertTrue(CustomerProfileViewModel.isActiveStatus("1"))
        assertFalse(CustomerProfileViewModel.isActiveStatus("0"))

        val fakeRepo = object : CustomerProfileRepository {
            override suspend fun fetchCountryCodes() = AppResult.Success(emptyList<CCode>())
            override suspend fun fetchProfile(uid: String, userId: String?) = AppResult.Success(LoginUser())
            override suspend fun updateProfile(req: CustomerProfileUpdateRequest): AppResult<LoginUser> {
                val u = User().apply {
                    id = req.uid
                    name = req.name
                    email = req.email
                    mobile = req.mobile
                    password = ""
                }
                val resp = LoginUser().apply {
                    result = "true"
                    responseMsg = "Actualizado"
                    user = u
                }
                return AppResult.Success(resp)
            }
            override suspend fun fetchActiveAreas() = AppResult.Success(emptyList<AreaD>())
            override suspend fun sendFeedback(uid: String, msg: String, rate: String) = AppResult.Success("OK")
            override suspend fun sendOrderRating(uid: String, oid: String, msg: String, rate: Int) = AppResult.Success("OK")
        }

        val vm = CustomerProfileViewModel(fakeRepo)
        vm.updateField { it.copy(name = "", email = "bad", mobile = "") }
        assertNotNull(vm.validate())

        vm.updateField { it.copy(name = "Cliente Demo", email = "cliente@chasqui.test", mobile = "3001234567") }
        assertNull(vm.validate())

        val updateRes = fakeRepo.updateProfile(
            CustomerProfileUpdateRequest("u1", "Cliente Demo", "cliente@chasqui.test", "3001234567", "+57", "", "imei", "1", "102030")
        ) as AppResult.Success
        assertEquals("", updateRes.data.user.password)
    }
}
