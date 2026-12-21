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

data class CustomerSignUpUiState(
    val name: String = "",
    val email: String = "",
    val countryCodes: List<String> = listOf("+57"),
    val selectedCode: String = "+57",
    val mobile: String = "",
    val password: String = "",
    val nameError: String? = null,
    val emailError: String? = null,
    val mobileError: String? = null,
    val passwordError: String? = null,
    val bannerError: String? = null,
    val isLoading: Boolean = false,
    val readyForOtp: Pair<String, String>? = null
)

class CustomerSignUpViewModel(
    private val repository: CustomerAuthRepository = RemoteCustomerAuthRepository(),
    private val dispatcher: CoroutineDispatcher = Dispatchers.Main.immediate
) : ViewModel() {

    private val _uiState = MutableStateFlow(CustomerSignUpUiState())
    val uiState: StateFlow<CustomerSignUpUiState> = _uiState.asStateFlow()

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

    fun onNameChange(value: String) = _uiState.update { it.copy(name = value, nameError = null, bannerError = null) }
    fun onEmailChange(value: String) = _uiState.update { it.copy(email = value, emailError = null, bannerError = null) }
    fun onCodeSelect(value: String) = _uiState.update { it.copy(selectedCode = value, bannerError = null) }
    fun onMobileChange(value: String) = _uiState.update { it.copy(mobile = value, mobileError = null, bannerError = null) }
    fun onPasswordChange(value: String) = _uiState.update { it.copy(password = value, passwordError = null, bannerError = null) }
    fun consumeReadyForOtp() = _uiState.update { it.copy(readyForOtp = null) }

    fun submit(
        nameRequiredError: String,
        emailRequiredError: String,
        mobileRequiredError: String,
        passwordRequiredError: String,
        mobileAlreadyRegisteredError: String
    ) {
        val current = _uiState.value
        if (current.isLoading) return

        val name = current.name.trim()
        val email = current.email.trim()
        val mobile = current.mobile.trim()
        val password = current.password

        var nameErr: String? = null
        var emailErr: String? = null
        var mobErr: String? = null
        var passErr: String? = null

        if (name.isEmpty()) nameErr = nameRequiredError
        if (email.isEmpty()) emailErr = emailRequiredError
        if (mobile.isEmpty()) mobErr = mobileRequiredError
        if (password.isEmpty()) passErr = passwordRequiredError

        if (nameErr != null || emailErr != null || mobErr != null || passErr != null) {
            _uiState.update {
                it.copy(
                    nameError = nameErr,
                    emailError = emailErr,
                    mobileError = mobErr,
                    passwordError = passErr
                )
            }
            return
        }

        _uiState.update { it.copy(isLoading = true, bannerError = null) }
        viewModelScope.launch(dispatcher) {
            when (val res = repository.checkMobile(mobile, current.selectedCode)) {
                is AppResult.Success -> {
                    // Legacy PHP rule: in registration, Result=="true" means mobile IS ALREADY registered.
                    if ("true".equals(res.data.result, ignoreCase = true)) {
                        _uiState.update {
                            it.copy(isLoading = false, bannerError = mobileAlreadyRegisteredError)
                        }
                    } else {
                        PendingRegistrationHolder.set(
                            name = name,
                            email = email,
                            mobile = mobile,
                            ccode = current.selectedCode,
                            password = password
                        )
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                readyForOtp = current.selectedCode to mobile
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
