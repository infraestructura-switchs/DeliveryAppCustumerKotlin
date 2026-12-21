package com.freshfastfood.activity

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.compose.setContent
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.freshfastfood.R
import com.freshfastfood.feature.auth.CustomerLoginEffect
import com.freshfastfood.feature.auth.CustomerLoginScreen
import com.freshfastfood.feature.auth.CustomerLoginViewModel
import com.freshfastfood.feature.auth.RemoteCustomerAuthRepository
import com.freshfastfood.ui.theme.ChasquiTheme
import com.freshfastfood.utils.SessionManager
import com.freshfastfood.utils.Utiles
import com.onesignal.OneSignal

/**
 * M04-M06 Pilot: Migrated from Java/XML/ButterKnife to Kotlin + Jetpack Compose + Material 3 + ViewModel.
 * Preserves 100% functional parity with legacy LoginActivity while removing ButterKnife and static GetResult.
 */
class LoginActivity : LocaleAwareActivity() {

    private lateinit var sessionManager: SessionManager
    private lateinit var viewModel: CustomerLoginViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        sessionManager = SessionManager(this)
        val factory = CustomerLoginViewModel.Factory(RemoteCustomerAuthRepository())
        viewModel = ViewModelProvider(this, factory)[CustomerLoginViewModel::class.java]

        setContent {
            ChasquiTheme {
                val state by viewModel.uiState.collectAsStateWithLifecycle()

                LaunchedEffect(Unit) {
                    viewModel.effects.collect { effect ->
                        when (effect) {
                            CustomerLoginEffect.NavigateSignUp -> {
                                startActivity(Intent(this@LoginActivity, SingActivity::class.java))
                                finish()
                            }

                            CustomerLoginEffect.NavigateForgotPassword -> {
                                startActivity(Intent(this@LoginActivity, ForgotActivity::class.java))
                            }

                            is CustomerLoginEffect.Authenticated -> {
                                val response = effect.response
                                val logged = effect.user
                                if (!response.responseMsg.isNullOrBlank()) {
                                    Toast.makeText(this@LoginActivity, response.responseMsg, Toast.LENGTH_LONG).show()
                                }
                                sessionManager.setUserDetails("", logged)
                                sessionManager.setBooleanData(SessionManager.login, true)
                                sessionManager.setStringData(
                                    SessionManager.KEY_TOKEN,
                                    response.token ?: ""
                                )
                                runCatching {
                                    OneSignal.User.addTag("userId", logged.resolveUid())
                                }
                                if (!response.currency.isNullOrEmpty()) {
                                    sessionManager.setStringData(SessionManager.currncy, response.currency)
                                }
                                startActivity(Intent(this@LoginActivity, HomeActivity::class.java))
                                finish()
                            }
                        }
                    }
                }

                CustomerLoginScreen(
                    state = state,
                    onUsernameChange = viewModel::onUsernameChanged,
                    onPasswordChange = viewModel::onPasswordChanged,
                    onSubmit = {
                        viewModel.submit(
                            imei = Utiles.getIMEI(this@LoginActivity),
                            emptyUserMsg = getString(R.string.error_enter_mobile),
                            emptyPasswordMsg = getString(R.string.error_enter_password),
                            genericErrorMsg = getString(R.string.error_login_failed)
                        )
                    },
                    onSignUp = viewModel::onSignUpClicked,
                    onForgotPassword = viewModel::onForgotPasswordClicked
                )
            }
        }
    }
}
