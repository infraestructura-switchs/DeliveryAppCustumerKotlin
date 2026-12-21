package com.freshfastfood.activity

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.freshfastfood.R
import com.freshfastfood.feature.auth.CustomerResetPasswordViewModel
import com.freshfastfood.ui.components.ChasquiAppBadge
import com.freshfastfood.ui.components.ChasquiCard
import com.freshfastfood.ui.components.ChasquiErrorBanner
import com.freshfastfood.ui.components.ChasquiPrimaryButton
import com.freshfastfood.ui.components.ChasquiSystemBars
import com.freshfastfood.ui.components.ChasquiTextField
import com.freshfastfood.ui.components.ChasquiTopBar
import com.freshfastfood.ui.theme.ChasquiColors
import com.freshfastfood.ui.theme.ChasquiTheme

class ChanegPasswordActivity : LocaleAwareActivity() {

    private val viewModel: CustomerResetPasswordViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val phoneNumber = intent.getStringExtra("phone").orEmpty()

        setContent {
            ChasquiTheme {
                ChasquiSystemBars(statusBarColor = ChasquiColors.Surface, darkIcons = true)
                val state by viewModel.uiState.collectAsState()
                val focusManager = LocalFocusManager.current

                LaunchedEffect(state.completedMessage) {
                    val msg = state.completedMessage ?: return@LaunchedEffect
                    Toast.makeText(this@ChanegPasswordActivity, msg, Toast.LENGTH_LONG).show()
                    startActivity(
                        Intent(this@ChanegPasswordActivity, LoginActivity::class.java)
                            .setFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                    )
                    finish()
                }

                Scaffold(
                    containerColor = ChasquiColors.Background,
                    topBar = {
                        ChasquiTopBar(
                            title = stringResource(id = R.string.chasqui_reset_title),
                            onNavigateBack = { finish() }
                        )
                    }
                ) { innerPadding ->
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(ChasquiColors.Background)
                            .padding(innerPadding)
                            .navigationBarsPadding()
                            .imePadding()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 18.dp, vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        ChasquiAppBadge(label = stringResource(id = R.string.chasqui_badge_client))

                        Text(
                            text = stringResource(id = R.string.chasqui_reset_subtitle),
                            style = MaterialTheme.typography.bodyLarge,
                            color = ChasquiColors.TextSecondary
                        )

                        ChasquiCard {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                if (!state.bannerError.isNullOrBlank()) {
                                    ChasquiErrorBanner(message = state.bannerError!!)
                                }

                                ChasquiTextField(
                                    value = state.password,
                                    onValueChange = viewModel::onPasswordChange,
                                    label = stringResource(id = R.string.chasqui_field_password),
                                    errorText = state.passwordError,
                                    isPassword = true,
                                    enabled = !state.isLoading,
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Password,
                                        imeAction = ImeAction.Next
                                    ),
                                    keyboardActions = KeyboardActions(
                                        onNext = { focusManager.moveFocus(FocusDirection.Down) }
                                    )
                                )

                                ChasquiTextField(
                                    value = state.confirmPassword,
                                    onValueChange = viewModel::onConfirmPasswordChange,
                                    label = stringResource(id = R.string.chasqui_field_confirm_password),
                                    errorText = state.confirmPasswordError,
                                    isPassword = true,
                                    enabled = !state.isLoading,
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Password,
                                        imeAction = ImeAction.Done
                                    ),
                                    keyboardActions = KeyboardActions(
                                        onDone = {
                                            focusManager.clearFocus()
                                            viewModel.submit(
                                                phone = phoneNumber,
                                                passwordRequiredError = getString(R.string.error_enter_password),
                                                confirmRequiredError = getString(R.string.error_enter_confirm),
                                                mismatchError = getString(R.string.error_password_mismatch)
                                            )
                                        }
                                    )
                                )

                                ChasquiPrimaryButton(
                                    text = stringResource(id = R.string.chasqui_reset_button),
                                    loadingText = stringResource(id = R.string.chasqui_processing),
                                    onClick = {
                                        focusManager.clearFocus()
                                        viewModel.submit(
                                            phone = phoneNumber,
                                            passwordRequiredError = getString(R.string.error_enter_password),
                                            confirmRequiredError = getString(R.string.error_enter_confirm),
                                            mismatchError = getString(R.string.error_password_mismatch)
                                        )
                                    },
                                    loading = state.isLoading
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))
                    }
                }
            }
        }
    }
}
