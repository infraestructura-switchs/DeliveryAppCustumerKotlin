package com.freshfastfood.feature.auth

import com.freshfastfood.core.result.AppResult
import com.freshfastfood.core.result.ErrorKind
import com.freshfastfood.model.LoginUser
import com.freshfastfood.model.RestResponse
import com.freshfastfood.model.User
import com.google.gson.Gson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class CustomerLoginViewModelTest {

    private fun fakeResponse(result: String = "true", uid: String = "9001"): LoginUser {
        val json = """
            {
              "ResponseCode": "200",
              "Result": "$result",
              "ResponseMsg": "OK",
              "token": "synthetic-customer-token",
              "currency": "$",
              "user": { "id": "$uid", "name": "Cliente Lab" }
            }
        """.trimIndent()
        return Gson().fromJson(json, LoginUser::class.java)
    }

    private open class FakeCustomerRepo(
        private val onLogin: () -> AppResult<LoginUser>
    ) : CustomerAuthRepository {
        override suspend fun login(mobileOrEmail: String, password: String, imei: String): AppResult<LoginUser> = onLogin()
        override suspend fun getCountryCodes(): AppResult<List<String>> = AppResult.Success(listOf("+57"))
        override suspend fun checkMobile(mobile: String, ccode: String): AppResult<RestResponse> =
            AppResult.Error("unused", ErrorKind.UNKNOWN)
        override suspend fun register(name: String, email: String, mobile: String, ccode: String, password: String, imei: String): AppResult<RestResponse> =
            AppResult.Error("unused", ErrorKind.UNKNOWN)
        override suspend fun updateProfileAfterOtp(user: User, imei: String): AppResult<LoginUser> =
            AppResult.Error("unused", ErrorKind.UNKNOWN)
        override suspend fun resetPassword(phone: String, newPassword: String): AppResult<RestResponse> =
            AppResult.Error("unused", ErrorKind.UNKNOWN)
    }

    @Test
    fun submit_withEmptyInputs_setsFieldErrors() {
        var called = false
        val vm = CustomerLoginViewModel(
            repository = FakeCustomerRepo {
                called = true
                AppResult.Success(fakeResponse())
            },
            dispatcher = Dispatchers.Unconfined
        )

        vm.submit("LAB", "Enter mobile", "Enter pass", "Login failed")

        assertFalse(called)
        assertEquals("Enter mobile", vm.uiState.value.usernameError)
        assertEquals("Enter pass", vm.uiState.value.passwordError)
    }

    @Test
    fun submit_withValidUser_emitsAuthenticated() = runBlocking {
        val vm = CustomerLoginViewModel(
            repository = FakeCustomerRepo {
                AppResult.Success(fakeResponse(uid = "9001"))
            },
            dispatcher = Dispatchers.Unconfined
        )
        vm.onUsernameChanged("3000000001")
        vm.onPasswordChanged("synthetic-pass")

        var effect: CustomerLoginEffect? = null
        val job = launch(Dispatchers.Unconfined) { effect = vm.effects.first() }
        vm.submit("LAB", "m", "p", "f")
        job.cancel()

        val auth = effect as? CustomerLoginEffect.Authenticated
        assertNotNull(auth)
        assertEquals("9001", auth!!.user.resolveUid())
        assertNull(vm.uiState.value.bannerError)
    }

    @Test
    fun submit_withGuestUid00_rejectsLogin() {
        val vm = CustomerLoginViewModel(
            repository = FakeCustomerRepo {
                AppResult.Success(fakeResponse(uid = "00"))
            },
            dispatcher = Dispatchers.Unconfined
        )
        vm.onUsernameChanged("3000000001")
        vm.onPasswordChanged("synthetic-pass")

        vm.submit("LAB", "m", "p", "Invalid session")

        assertEquals("Invalid session", vm.uiState.value.bannerError)
    }

    @Test
    fun submit_onNetworkFailure_surfacesBannerError() {
        val vm = CustomerLoginViewModel(
            repository = FakeCustomerRepo {
                AppResult.Error("No connection", ErrorKind.NETWORK)
            },
            dispatcher = Dispatchers.Unconfined
        )
        vm.onUsernameChanged("3000000001")
        vm.onPasswordChanged("synthetic-pass")

        vm.submit("LAB", "m", "p", "f")

        assertEquals("No connection", vm.uiState.value.bannerError)
    }
}
