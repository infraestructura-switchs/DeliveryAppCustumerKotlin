package com.freshfastfood.activity

import android.content.Intent
import android.os.Bundle
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.freshfastfood.R
import com.freshfastfood.feature.auth.CustomerSignUpScreen
import com.freshfastfood.feature.auth.CustomerSignUpViewModel
import com.freshfastfood.model.User
import com.freshfastfood.ui.theme.ChasquiTheme
import com.freshfastfood.utils.SessionManager
import com.freshfastfood.utils.Utiles

class SingActivity : LocaleAwareActivity() {

    private val viewModel: CustomerSignUpViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val sessionManager = SessionManager(this)
        viewModel.loadCountryCodes()

        val goBackToLogin = {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
        }

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                goBackToLogin()
            }
        })

        setContent {
            ChasquiTheme {
                val state by viewModel.uiState.collectAsState()

                LaunchedEffect(state.readyForOtp) {
                    val (code, phone) = state.readyForOtp ?: return@LaunchedEffect
                    // Store non-secret user profile fields only (password stays in PendingRegistrationHolder)
                    val tempUser = User().apply {
                        name = state.name.trim()
                        email = state.email.trim()
                        mobile = phone
                        ccode = code
                    }
                    sessionManager.setUserDetails("", tempUser)
                    Utiles.isvarification = 1
                    viewModel.consumeReadyForOtp()
                    startActivity(
                        Intent(this@SingActivity, VerifyPhoneActivity::class.java)
                            .putExtra("code", code)
                            .putExtra("phone", phone)
                    )
                }

                CustomerSignUpScreen(
                    state = state,
                    onBackToLogin = goBackToLogin,
                    onNameChange = viewModel::onNameChange,
                    onEmailChange = viewModel::onEmailChange,
                    onCodeSelect = viewModel::onCodeSelect,
                    onMobileChange = viewModel::onMobileChange,
                    onPasswordChange = viewModel::onPasswordChange,
                    onSubmit = {
                        viewModel.submit(
                            nameRequiredError = getString(R.string.error_enter_name),
                            emailRequiredError = getString(R.string.error_enter_valid_email),
                            mobileRequiredError = getString(R.string.error_enter_valid_mobile),
                            passwordRequiredError = getString(R.string.error_enter_password),
                            mobileAlreadyRegisteredError = getString(R.string.error_mobile_registered)
                        )
                    }
                )
            }
        }
    }
}
