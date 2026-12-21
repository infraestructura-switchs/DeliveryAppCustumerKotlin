package com.freshfastfood.activity

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.freshfastfood.R
import com.freshfastfood.feature.auth.CustomerForgotPasswordViewModel
import com.freshfastfood.ui.components.ChasquiAppBadge
import com.freshfastfood.ui.components.ChasquiCard
import com.freshfastfood.ui.components.ChasquiCountryCodeSelector
import com.freshfastfood.ui.components.ChasquiErrorBanner
import com.freshfastfood.ui.components.ChasquiPrimaryButton
import com.freshfastfood.ui.components.ChasquiSystemBars
import com.freshfastfood.ui.components.ChasquiTextField
import com.freshfastfood.ui.components.ChasquiTopBar
import com.freshfastfood.ui.theme.ChasquiColors
import com.freshfastfood.ui.theme.ChasquiTheme
import com.freshfastfood.utils.Utiles

class ForgotActivity : LocaleAwareActivity() {

    private val viewModel: CustomerForgotPasswordViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        viewModel.loadCountryCodes()

        setContent {
            ChasquiTheme {
                ChasquiSystemBars(statusBarColor = ChasquiColors.Surface, darkIcons = true)
                val state by viewModel.uiState.collectAsState()
                val focusManager = LocalFocusManager.current

                LaunchedEffect(state.readyForOtp) {
                    val (code, phone) = state.readyForOtp ?: return@LaunchedEffect
                    Utiles.isvarification = 0
                    viewModel.consumeReadyForOtp()
                    startActivity(
                        Intent(this@ForgotActivity, VerifyPhoneActivity::class.java)
                            .putExtra("code", code)
                            .putExtra("phone", phone)
                    )
                }

                Scaffold(
                    containerColor = ChasquiColors.Background,
                    topBar = {
                        ChasquiTopBar(
                            title = stringResource(id = R.string.chasqui_forgot_title),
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
                            text = stringResource(id = R.string.chasqui_forgot_subtitle),
                            style = MaterialTheme.typography.bodyLarge,
                            color = ChasquiColors.TextSecondary
                        )

                        ChasquiCard {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                if (!state.bannerError.isNullOrBlank()) {
                                    ChasquiErrorBanner(message = state.bannerError!!)
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    ChasquiCountryCodeSelector(
                                        codes = state.countryCodes,
                                        selectedCode = state.selectedCode,
                                        onSelect = viewModel::onCodeSelect,
                                        enabled = !state.isLoading,
                                        modifier = Modifier.padding(top = 4.dp)
                                    )
                                    ChasquiTextField(
                                        value = state.mobile,
                                        onValueChange = viewModel::onMobileChange,
                                        label = stringResource(id = R.string.chasqui_field_mobile),
                                        errorText = state.mobileError,
                                        leadingIcon = Icons.Filled.Phone,
                                        enabled = !state.isLoading,
                                        modifier = Modifier.weight(1f),
                                        keyboardOptions = KeyboardOptions(
                                            keyboardType = KeyboardType.Phone,
                                            imeAction = ImeAction.Done
                                        ),
                                        keyboardActions = KeyboardActions(
                                            onDone = {
                                                focusManager.clearFocus()
                                                viewModel.submit(getString(R.string.error_enter_mobile_short))
                                            }
                                        )
                                    )
                                }

                                ChasquiPrimaryButton(
                                    text = stringResource(id = R.string.action_submit),
                                    loadingText = stringResource(id = R.string.chasqui_processing),
                                    onClick = {
                                        focusManager.clearFocus()
                                        viewModel.submit(getString(R.string.error_enter_mobile_short))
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
