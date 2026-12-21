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

data class CustomerForgotPasswordUiState(
    val countryCodes: List<String> = listOf("+57"),
    val selectedCode: String = "+57",
    val mobile: String = "",
    val mobileError: String? = null,
    val bannerError: String? = null,
    val isLoading: Boolean = false,
    val readyForOtp: Pair<String, String>? = null
)

class CustomerForgotPasswordViewModel(
    private val repository: CustomerAuthRepository = RemoteCustomerAuthRepository(),
    private val dispatcher: CoroutineDispatcher = Dispatchers.Main.immediate
) : ViewModel() {

    private val _uiState = MutableStateFlow(CustomerForgotPasswordUiState())
    val uiState: StateFlow<CustomerForgotPasswordUiState> = _uiState.asStateFlow()

    fun loadCountryCodes() {
        viewModelScope.launch(dispatcher) {
            when (val res = repository.getCountryCodes()) {
                is AppResult.Success -> {
                    val codes = res.data.ifEmpty { listOf("+57") }
                    _uiState.update { state ->
                        val current = if (codes.contains(state.selectedCode)) state.selectedCode else codes.first()
                        state.copy(countryCodes = codes, selectedCode = current)
                    }
                }
                is AppResult.Error -> Unit
            }
        }
    }

    fun onCodeSelect(value: String) = _uiState.update { it.copy(selectedCode = value, bannerError = null) }
    fun onMobileChange(value: String) = _uiState.update { it.copy(mobile = value, mobileError = null, bannerError = null) }
    fun consumeReadyForOtp() = _uiState.update { it.copy(readyForOtp = null) }

    fun submit(mobileRequiredError: String) {
        val current = _uiState.value
        if (current.isLoading) return
        val mobile = current.mobile.trim()
        if (mobile.isEmpty()) {
            _uiState.update { it.copy(mobileError = mobileRequiredError) }
            return
        }
        _uiState.update { it.copy(isLoading = true, mobileError = null, bannerError = null) }
        viewModelScope.launch(dispatcher) {
            when (val res = repository.checkMobile(mobile, current.selectedCode)) {
                is AppResult.Success -> {
                    if ("true".equals(res.data.result, ignoreCase = true)) {
                        _uiState.update {
                            it.copy(isLoading = false, readyForOtp = current.selectedCode to mobile)
                        }
                    } else {
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                bannerError = res.data.responseMsg?.takeIf { m -> m.isNotBlank() }
                                    ?: "No se encontró una cuenta asociada a este número."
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
