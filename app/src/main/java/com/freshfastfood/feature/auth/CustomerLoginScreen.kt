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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.freshfastfood.ui.components.ChasquiErrorBanner
import com.freshfastfood.ui.components.ChasquiPrimaryButton
import com.freshfastfood.ui.components.ChasquiSecondaryButton
import com.freshfastfood.ui.components.ChasquiSystemBars
import com.freshfastfood.ui.components.ChasquiTextField
import com.freshfastfood.ui.theme.ChasquiColors

@Composable
fun CustomerLoginScreen(
    state: CustomerLoginUiState,
    onUsernameChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onSignUp: () -> Unit,
    onForgotPassword: () -> Unit
) {
    val focusManager = LocalFocusManager.current
    ChasquiSystemBars(statusBarColor = ChasquiColors.Background, darkIcons = true)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ChasquiColors.Background)
            .systemBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Spacer(modifier = Modifier.height(6.dp))
        Image(
            painter = painterResource(id = R.drawable.chasqui_logo_official),
            contentDescription = stringResource(id = R.string.chasqui_badge_client),
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .width(188.dp)
                .height(64.dp)
        )
        ChasquiAppBadge(label = stringResource(id = R.string.chasqui_badge_client))
        Text(
            text = stringResource(id = R.string.login_welcome),
            style = MaterialTheme.typography.headlineMedium,
            color = ChasquiColors.BrandPrimary,
            textAlign = TextAlign.Center
        )
        Text(
            text = stringResource(id = R.string.login_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(4.dp))

        ChasquiCard {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (!state.bannerError.isNullOrBlank()) {
                    ChasquiErrorBanner(message = state.bannerError)
                }

                ChasquiTextField(
                    value = state.username,
                    onValueChange = onUsernameChange,
                    label = stringResource(id = R.string.hint_email_mobile),
                    errorText = state.usernameError,
                    enabled = !state.isLoading,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Email,
                        imeAction = ImeAction.Next
                    ),
                    keyboardActions = KeyboardActions(
                        onNext = { focusManager.moveFocus(FocusDirection.Down) }
                    )
                )

                ChasquiTextField(
                    value = state.password,
                    onValueChange = onPasswordChange,
                    label = stringResource(id = R.string.hint_password),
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

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(
                        onClick = onForgotPassword,
                        enabled = !state.isLoading
                    ) {
                        Text(
                            text = stringResource(id = R.string.forgot_password),
                            style = MaterialTheme.typography.labelLarge,
                            color = ChasquiColors.BrandAction
                        )
                    }
                }

                ChasquiPrimaryButton(
                    text = stringResource(id = R.string.login),
                    loadingText = stringResource(id = R.string.chasqui_logging_in),
                    onClick = {
                        focusManager.clearFocus()
                        onSubmit()
                    },
                    loading = state.isLoading
                )

                ChasquiSecondaryButton(
                    text = stringResource(id = R.string.sing),
                    onClick = onSignUp,
                    enabled = !state.isLoading
                )
            }
        }
    }
}
