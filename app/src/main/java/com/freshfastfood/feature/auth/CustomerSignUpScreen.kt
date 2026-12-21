package com.freshfastfood.feature.auth

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.freshfastfood.R
import com.freshfastfood.ui.components.ChasquiAppBadge
import com.freshfastfood.ui.components.ChasquiCard
import com.freshfastfood.ui.components.ChasquiCountryCodeSelector
import com.freshfastfood.ui.components.ChasquiErrorBanner
import com.freshfastfood.ui.components.ChasquiPrimaryButton
import com.freshfastfood.ui.components.ChasquiSecondaryButton
import com.freshfastfood.ui.components.ChasquiSystemBars
import com.freshfastfood.ui.components.ChasquiTextField
import com.freshfastfood.ui.components.ChasquiTopBar
import com.freshfastfood.ui.theme.ChasquiColors

@Composable
fun CustomerSignUpScreen(
    state: CustomerSignUpUiState,
    onBackToLogin: () -> Unit,
    onNameChange: (String) -> Unit,
    onEmailChange: (String) -> Unit,
    onCodeSelect: (String) -> Unit,
    onMobileChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onSubmit: () -> Unit
) {
    val focusManager = LocalFocusManager.current
    ChasquiSystemBars(statusBarColor = ChasquiColors.Surface, darkIcons = true)

    Scaffold(
        containerColor = ChasquiColors.Background,
        topBar = {
            ChasquiTopBar(
                title = stringResource(id = R.string.chasqui_signup_title),
                onNavigateBack = onBackToLogin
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
                .padding(horizontal = 18.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.chasqui_logo_official),
                contentDescription = stringResource(id = R.string.chasqui_badge_client),
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .width(164.dp)
                    .height(54.dp)
            )
            ChasquiAppBadge(label = stringResource(id = R.string.chasqui_badge_client))
            Text(
                text = stringResource(id = R.string.chasqui_signup_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = ChasquiColors.TextSecondary,
                textAlign = TextAlign.Center
            )

            ChasquiCard {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (!state.bannerError.isNullOrBlank()) {
                        ChasquiErrorBanner(message = state.bannerError)
                    }

                    ChasquiTextField(
                        value = state.name,
                        onValueChange = onNameChange,
                        label = stringResource(id = R.string.chasqui_field_name),
                        errorText = state.nameError,
                        leadingIcon = Icons.Filled.Person,
                        enabled = !state.isLoading,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Text,
                            imeAction = ImeAction.Next
                        ),
                        keyboardActions = KeyboardActions(
                            onNext = { focusManager.moveFocus(FocusDirection.Down) }
                        )
                    )

                    ChasquiTextField(
                        value = state.email,
                        onValueChange = onEmailChange,
                        label = stringResource(id = R.string.chasqui_field_email),
                        errorText = state.emailError,
                        leadingIcon = Icons.Filled.Email,
                        enabled = !state.isLoading,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Email,
                            imeAction = ImeAction.Next
                        ),
                        keyboardActions = KeyboardActions(
                            onNext = { focusManager.moveFocus(FocusDirection.Down) }
                        )
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        ChasquiCountryCodeSelector(
                            codes = state.countryCodes,
                            selectedCode = state.selectedCode,
                            onSelect = onCodeSelect,
                            enabled = !state.isLoading,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                        ChasquiTextField(
                            value = state.mobile,
                            onValueChange = onMobileChange,
                            label = stringResource(id = R.string.chasqui_field_mobile),
                            errorText = state.mobileError,
                            leadingIcon = Icons.Filled.Phone,
                            enabled = !state.isLoading,
                            modifier = Modifier.weight(1f),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Phone,
                                imeAction = ImeAction.Next
                            ),
                            keyboardActions = KeyboardActions(
                                onNext = { focusManager.moveFocus(FocusDirection.Down) }
                            )
                        )
                    }

                    ChasquiTextField(
                        value = state.password,
                        onValueChange = onPasswordChange,
                        label = stringResource(id = R.string.chasqui_field_password),
                        errorText = state.passwordError,
                        isPassword = true,
                        enabled = !state.isLoading,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                focusManager.clearFocus()
                                onSubmit()
                            }
                        )
                    )

                    ChasquiPrimaryButton(
                        text = stringResource(id = R.string.chasqui_signup_title),
                        loadingText = stringResource(id = R.string.chasqui_processing),
                        onClick = {
                            focusManager.clearFocus()
                            onSubmit()
                        },
                        loading = state.isLoading
                    )

                    ChasquiSecondaryButton(
                        text = stringResource(id = R.string.chasqui_signup_have_account),
                        onClick = onBackToLogin,
                        enabled = !state.isLoading
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
