package com.freshfastfood.feature.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.freshfastfood.core.result.AppResult
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CustomerResetPasswordUiState(
    val password: String = "",
    val confirmPassword: String = "",
    val passwordError: String? = null,
    val confirmPasswordError: String? = null,
    val bannerError: String? = null,
    val isLoading: Boolean = false,
    val completedMessage: String? = null
)

class CustomerResetPasswordViewModel(
    private val repository: CustomerAuthRepository = RemoteCustomerAuthRepository(),
    private val dispatcher: CoroutineDispatcher = Dispatchers.Main.immediate
) : ViewModel() {

    private val _uiState = MutableStateFlow(CustomerResetPasswordUiState())
    val uiState: StateFlow<CustomerResetPasswordUiState> = _uiState.asStateFlow()

    fun onPasswordChange(value: String) = _uiState.update { it.copy(password = value, passwordError = null, bannerError = null) }
    fun onConfirmPasswordChange(value: String) = _uiState.update { it.copy(confirmPassword = value, confirmPasswordError = null, bannerError = null) }

    fun submit(
        phone: String,
        passwordRequiredError: String,
        confirmRequiredError: String,
        mismatchError: String
    ) {
        val current = _uiState.value
        if (current.isLoading) return

        var passErr: String? = null
        var confErr: String? = null

        if (current.password.isEmpty()) passErr = passwordRequiredError
        if (current.confirmPassword.isEmpty()) confErr = confirmRequiredError
        if (passErr == null && confErr == null && current.password != current.confirmPassword) {
            passErr = mismatchError
            confErr = mismatchError
        }

        if (passErr != null || confErr != null) {
            _uiState.update { it.copy(passwordError = passErr, confirmPasswordError = confErr) }
            return
        }

        _uiState.update { it.copy(isLoading = true, bannerError = null) }
        viewModelScope.launch(dispatcher) {
            when (val res = repository.resetPassword(phone, current.password)) {
                is AppResult.Success -> {
                    if ("true".equals(res.data.result, ignoreCase = true)) {
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                completedMessage = res.data.responseMsg ?: "Contraseña actualizada correctamente."
                            )
                        }
                    } else {
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                bannerError = res.data.responseMsg ?: "No se pudo actualizar la contraseña."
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
