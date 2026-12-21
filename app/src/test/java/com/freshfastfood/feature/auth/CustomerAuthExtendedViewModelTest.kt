package com.freshfastfood.feature.auth

import com.freshfastfood.core.result.AppResult
import com.freshfastfood.core.result.ErrorKind
import com.freshfastfood.model.LoginUser
import com.freshfastfood.model.RestResponse
import com.freshfastfood.model.User
import com.google.gson.Gson
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class CustomerAuthExtendedViewModelTest {

    private fun rest(result: String, msg: String): RestResponse =
        Gson().fromJson("""{"ResponseCode":"200","Result":"$result","ResponseMsg":"$msg"}""", RestResponse::class.java)

    private inner class StubRepo(
        private val checkMobileResult: RestResponse = rest("false", "Disponible")
    ) : CustomerAuthRepository {
        override suspend fun login(mobileOrEmail: String, password: String, imei: String): AppResult<LoginUser> =
            AppResult.Error("unused", ErrorKind.UNKNOWN)
        override suspend fun getCountryCodes(): AppResult<List<String>> = AppResult.Success(listOf("+57", "+1"))
        override suspend fun checkMobile(mobile: String, ccode: String): AppResult<RestResponse> =
            AppResult.Success(checkMobileResult)
        override suspend fun register(name: String, email: String, mobile: String, ccode: String, password: String, imei: String): AppResult<RestResponse> =
            AppResult.Success(rest("true", "Registrado"))
        override suspend fun updateProfileAfterOtp(user: User, imei: String): AppResult<LoginUser> =
            AppResult.Error("unused", ErrorKind.UNKNOWN)
        override suspend fun resetPassword(phone: String, newPassword: String): AppResult<RestResponse> =
            AppResult.Success(rest("true", "Contraseña cambiada"))
    }

    @Test
    fun signUp_whenMobileAlreadyRegistered_showsError() {
        val vm = CustomerSignUpViewModel(StubRepo(rest("true", "Existe")), Dispatchers.Unconfined)
        vm.onNameChange("Ana")
        vm.onEmailChange("ana@lab.local")
        vm.onMobileChange("3000000001")
        vm.onPasswordChange("pass123")

        vm.submit("Nombre", "Correo", "Móvil", "Clave", "Ya registrado")
        assertEquals("Ya registrado", vm.uiState.value.bannerError)
        assertNull(vm.uiState.value.readyForOtp)
    }

    @Test
    fun signUp_whenMobileAvailable_proceedsToOtpAndHoldsEphemeralPassword() {
        val vm = CustomerSignUpViewModel(StubRepo(rest("false", "Disponible")), Dispatchers.Unconfined)
        vm.onNameChange("Ana")
        vm.onEmailChange("ana@lab.local")
        vm.onMobileChange("3009999999")
        vm.onPasswordChange("secret123")

        vm.submit("Nombre", "Correo", "Móvil", "Clave", "Ya registrado")
        assertEquals("+57" to "3009999999", vm.uiState.value.readyForOtp)
        assertEquals("secret123", PendingRegistrationHolder.pendingPassword)
        PendingRegistrationHolder.clear()
    }

    @Test
    fun forgotPassword_whenAccountExists_proceedsToOtp() {
        val vm = CustomerForgotPasswordViewModel(StubRepo(rest("true", "OK")), Dispatchers.Unconfined)
        vm.onMobileChange("3000000001")
        vm.submit("Móvil requerido")
        assertEquals("+57" to "3000000001", vm.uiState.value.readyForOtp)
    }

    @Test
    fun resetPassword_mismatchThenSuccess() {
        val vm = CustomerResetPasswordViewModel(StubRepo(), Dispatchers.Unconfined)
        vm.onPasswordChange("abc123")
        vm.onConfirmPasswordChange("xyz999")
        vm.submit("3000000001", "Clave", "Confirmar", "No coinciden")
        assertEquals("No coinciden", vm.uiState.value.confirmPasswordError)

        vm.onConfirmPasswordChange("abc123")
        vm.submit("3000000001", "Clave", "Confirmar", "No coinciden")
        assertNotNull(vm.uiState.value.completedMessage)
        assertEquals("Contraseña cambiada", vm.uiState.value.completedMessage)
    }
}
