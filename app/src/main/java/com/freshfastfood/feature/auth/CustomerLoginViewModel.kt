package com.freshfastfood.feature.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.freshfastfood.core.result.AppResult
import com.freshfastfood.model.LoginUser
import com.freshfastfood.model.User
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CustomerLoginUiState(
    val username: String = "",
    val password: String = "",
    val usernameError: String? = null,
    val passwordError: String? = null,
    val bannerError: String? = null,
    val isLoading: Boolean = false
)

sealed interface CustomerLoginEffect {
    data class Authenticated(val response: LoginUser, val user: User) : CustomerLoginEffect
    data object NavigateSignUp : CustomerLoginEffect
    data object NavigateForgotPassword : CustomerLoginEffect
}

class CustomerLoginViewModel(
    private val repository: CustomerAuthRepository,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Main
) : ViewModel() {

    private val _uiState = MutableStateFlow(CustomerLoginUiState())
    val uiState: StateFlow<CustomerLoginUiState> = _uiState.asStateFlow()

    private val _effects = MutableSharedFlow<CustomerLoginEffect>(extraBufferCapacity = 1)
    val effects: SharedFlow<CustomerLoginEffect> = _effects.asSharedFlow()

    fun onUsernameChanged(value: String) {
        _uiState.update { it.copy(username = value, usernameError = null, bannerError = null) }
    }

    fun onPasswordChanged(value: String) {
        _uiState.update { it.copy(password = value, passwordError = null, bannerError = null) }
    }

    fun onSignUpClicked() {
        _effects.tryEmit(CustomerLoginEffect.NavigateSignUp)
    }

    fun onForgotPasswordClicked() {
        _effects.tryEmit(CustomerLoginEffect.NavigateForgotPassword)
    }

    fun submit(
        imei: String,
        emptyUserMsg: String,
        emptyPasswordMsg: String,
        genericErrorMsg: String
    ) {
        val current = _uiState.value
        if (current.isLoading) {
            return
        }
        val trimmedUser = current.username.trim()
        val rawPassword = current.password

        if (trimmedUser.isEmpty() || rawPassword.isEmpty()) {
            _uiState.update {
                it.copy(
                    usernameError = if (trimmedUser.isEmpty()) emptyUserMsg else null,
                    passwordError = if (rawPassword.isEmpty()) emptyPasswordMsg else null
                )
            }
            return
        }

        viewModelScope.launch(dispatcher) {
            _uiState.update { it.copy(isLoading = true, bannerError = null) }
            when (val result = repository.login(trimmedUser, rawPassword, imei)) {
                is AppResult.Error -> {
                    _uiState.update { it.copy(isLoading = false, bannerError = result.message) }
                }

                is AppResult.Success -> {
                    val response = result.data
                    if (!"true".equals(response.result, ignoreCase = true)) {
                        val msg = response.responseMsg?.takeIf { it.isNotBlank() } ?: genericErrorMsg
                        _uiState.update { it.copy(isLoading = false, bannerError = msg) }
                        return@launch
                    }
                    val logged = response.user
                    if (logged == null || !User.isRealId(logged.resolveUid())) {
                        _uiState.update { it.copy(isLoading = false, bannerError = genericErrorMsg) }
                        return@launch
                    }
                    _uiState.update { it.copy(isLoading = false) }
                    _effects.emit(CustomerLoginEffect.Authenticated(response = response, user = logged))
                }
            }
        }
    }

    class Factory(
        private val repository: CustomerAuthRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return CustomerLoginViewModel(repository) as T
        }
    }
}
