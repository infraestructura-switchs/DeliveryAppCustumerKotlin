package com.freshfastfood.feature.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.freshfastfood.core.result.AppResult
import com.freshfastfood.model.User
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface VerifyPhoneEffect {
    data class GoToResetPassword(val phone: String) : VerifyPhoneEffect
    data class RegistrationCompleted(val message: String) : VerifyPhoneEffect
    data class ProfileUpdated(val user: User?, val message: String) : VerifyPhoneEffect
}

data class CustomerVerifyPhoneUiState(
    val otpCode: String = "",
    val otpError: String? = null,
    val bannerError: String? = null,
    val infoMessage: String? = null,
    val secondsRemaining: Int = 60,
    val isLoading: Boolean = false,
    val effect: VerifyPhoneEffect? = null
)

class CustomerVerifyPhoneViewModel(
    private val repository: CustomerAuthRepository = RemoteCustomerAuthRepository(),
    private val dispatcher: CoroutineDispatcher = Dispatchers.Main.immediate
) : ViewModel() {

    private val _uiState = MutableStateFlow(CustomerVerifyPhoneUiState())
    val uiState: StateFlow<CustomerVerifyPhoneUiState> = _uiState.asStateFlow()

    fun startCountdown() {
        _uiState.update { it.copy(secondsRemaining = 60) }
        viewModelScope.launch(dispatcher) {
            for (sec in 59 downTo 0) {
                delay(1000L)
                _uiState.update { it.copy(secondsRemaining = sec) }
            }
        }
    }

    fun onOtpChange(value: String) {
        val clean = value.filter { it.isDigit() }.take(6)
        _uiState.update { it.copy(otpCode = clean, otpError = null, bannerError = null) }
    }

    fun setInfoMessage(message: String) {
        _uiState.update { it.copy(infoMessage = message) }
    }

    fun setBannerError(message: String) {
        _uiState.update { it.copy(isLoading = false, bannerError = message) }
    }

    fun setLoading(loading: Boolean) {
        _uiState.update { it.copy(isLoading = loading) }
    }

    fun validateOtp(invalidOtpError: String): String? {
        val code = _uiState.value.otpCode.trim()
        if (code.length != 6) {
            _uiState.update { it.copy(otpError = invalidOtpError) }
            return null
        }
        return code
    }

    fun onOtpVerified(
        mode: Int,
        phone: String,
        fallbackUser: User?,
        imei: String
    ) {
        when (mode) {
            0 -> {
                _uiState.update {
                    it.copy(isLoading = false, effect = VerifyPhoneEffect.GoToResetPassword(phone))
                }
            }
            1 -> {
                val name = PendingRegistrationHolder.pendingName.ifBlank { fallbackUser?.name ?: "" }
                val email = PendingRegistrationHolder.pendingEmail.ifBlank { fallbackUser?.email ?: "" }
                val mobile = PendingRegistrationHolder.pendingMobile.ifBlank { fallbackUser?.mobile ?: phone }
                val ccode = PendingRegistrationHolder.pendingCcode.ifBlank { fallbackUser?.ccode ?: "+57" }
                val password = PendingRegistrationHolder.pendingPassword.ifBlank { fallbackUser?.password ?: "" }
                _uiState.update { it.copy(isLoading = true, bannerError = null) }
                viewModelScope.launch(dispatcher) {
                    when (val res = repository.register(name, email, mobile, ccode, password, imei)) {
                        is AppResult.Success -> {
                            PendingRegistrationHolder.clear()
                            if ("true".equals(res.data.result, ignoreCase = true)) {
                                _uiState.update {
                                    it.copy(
                                        isLoading = false,
                                        effect = VerifyPhoneEffect.RegistrationCompleted(
                                            res.data.responseMsg ?: "Registro exitoso."
                                        )
                                    )
                                }
                            } else {
                                _uiState.update {
                                    it.copy(
                                        isLoading = false,
                                        bannerError = res.data.responseMsg ?: "No se pudo completar el registro."
                                    )
                                }
                            }
                        }
                        is AppResult.Error -> {
                            _uiState.update { it.copy(isLoading = false, bannerError = res.message) }
                        }
                    }
                }
            }
            2 -> {
                if (fallbackUser == null) {
                    _uiState.update { it.copy(isLoading = false, bannerError = "Usuario no disponible.") }
                    return
                }
                _uiState.update { it.copy(isLoading = true, bannerError = null) }
                viewModelScope.launch(dispatcher) {
                    when (val res = repository.updateProfileAfterOtp(fallbackUser, imei)) {
                        is AppResult.Success -> {
                            if ("true".equals(res.data.result, ignoreCase = true)) {
                                _uiState.update {
                                    it.copy(
                                        isLoading = false,
                                        effect = VerifyPhoneEffect.ProfileUpdated(
                                            res.data.user,
                                            res.data.responseMsg ?: "Perfil actualizado."
                                        )
                                    )
                                }
                            } else {
                                _uiState.update {
                                    it.copy(
                                        isLoading = false,
                                        bannerError = res.data.responseMsg ?: "No se pudo actualizar el perfil."
                                    )
                                }
                            }
                        }
                        is AppResult.Error -> {
                            _uiState.update { it.copy(isLoading = false, bannerError = res.message) }
                        }
                    }
                }
            }
        }
    }
}
