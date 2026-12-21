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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.freshfastfood.BuildConfig
import com.freshfastfood.R
import com.freshfastfood.feature.auth.CustomerVerifyPhoneViewModel
import com.freshfastfood.feature.auth.VerifyPhoneEffect
import com.freshfastfood.model.User
import com.freshfastfood.retrofit.APIClient
import com.freshfastfood.ui.components.ChasquiAppBadge
import com.freshfastfood.ui.components.ChasquiCard
import com.freshfastfood.ui.components.ChasquiErrorBanner
import com.freshfastfood.ui.components.ChasquiInfoBanner
import com.freshfastfood.ui.components.ChasquiPrimaryButton
import com.freshfastfood.ui.components.ChasquiSecondaryButton
import com.freshfastfood.ui.components.ChasquiSystemBars
import com.freshfastfood.ui.components.ChasquiTextField
import com.freshfastfood.ui.components.ChasquiTopBar
import com.freshfastfood.ui.theme.ChasquiColors
import com.freshfastfood.ui.theme.ChasquiTheme
import com.freshfastfood.utils.SessionManager
import com.freshfastfood.utils.Utiles
import com.google.firebase.FirebaseException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import java.util.concurrent.TimeUnit

/**
 * OTP Phone verification screen (Compose + MVVM).
 * Preserves Firebase PhoneAuthProvider in release and supports isolated loopback debug lab mode
 * when running against 127.0.0.1 without external Firebase connectivity.
 */
class VerifyPhoneActivity : LocaleAwareActivity() {

    private val viewModel: CustomerVerifyPhoneViewModel by viewModels()
    private var verificationId: String? = null
    private var firebaseAuth: FirebaseAuth? = null
    private var phoneNumber: String = ""
    private var phoneCode: String = "+57"
    private var user: User? = null
    private var isLocalMockLab: Boolean = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val sessionManager = SessionManager(this)
        @Suppress("DEPRECATION")
        user = if (Utiles.isvarification == 2) {
            intent.getSerializableExtra("user") as? User
        } else {
            sessionManager.getUserDetails("")
        }
        phoneNumber = intent.getStringExtra("phone").orEmpty()
        phoneCode = intent.getStringExtra("code").orEmpty().ifBlank { "+57" }
        isLocalMockLab = BuildConfig.DEBUG && APIClient.baseUrl.contains("127.0.0.1")

        viewModel.startCountdown()
        if (isLocalMockLab) {
            viewModel.setInfoMessage("Laboratorio aislado: ingresa cualquier código de 6 dígitos (ej. 123456).")
        } else {
            firebaseAuth = FirebaseAuth.getInstance()
            sendFirebaseVerificationCode(phoneCode + phoneNumber)
        }

        setContent {
            ChasquiTheme {
                ChasquiSystemBars(statusBarColor = ChasquiColors.Surface, darkIcons = true)
                val state by viewModel.uiState.collectAsState()
                val focusManager = LocalFocusManager.current

                LaunchedEffect(state.effect) {
                    when (val eff = state.effect) {
                        is VerifyPhoneEffect.GoToResetPassword -> {
                            startActivity(
                                Intent(this@VerifyPhoneActivity, ChanegPasswordActivity::class.java)
                                    .putExtra("phone", eff.phone)
                                    .setFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                            )
                            finish()
                        }
                        is VerifyPhoneEffect.RegistrationCompleted -> {
                            Utiles.isvarification = -1
                            Toast.makeText(this@VerifyPhoneActivity, eff.message, Toast.LENGTH_LONG).show()
                            startActivity(
                                Intent(this@VerifyPhoneActivity, LoginActivity::class.java)
                                    .setFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                            )
                            finish()
                        }
                        is VerifyPhoneEffect.ProfileUpdated -> {
                            Utiles.isvarification = -1
                            Toast.makeText(this@VerifyPhoneActivity, eff.message, Toast.LENGTH_LONG).show()
                            if (eff.user != null) {
                                sessionManager.setUserDetails("", eff.user)
                            }
                            startActivity(
                                Intent(this@VerifyPhoneActivity, HomeActivity::class.java)
                                    .setFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                            )
                            finish()
                        }
                        null -> Unit
                    }
                }

                Scaffold(
                    containerColor = ChasquiColors.Background,
                    topBar = {
                        ChasquiTopBar(
                            title = stringResource(id = R.string.chasqui_otp_title),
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
                            text = getString(R.string.otp_sent, phoneCode, phoneNumber),
                            style = MaterialTheme.typography.bodyLarge,
                            color = ChasquiColors.TextSecondary
                        )

                        ChasquiCard {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                if (!state.infoMessage.isNullOrBlank()) {
                                    ChasquiInfoBanner(message = state.infoMessage!!)
                                }
                                if (!state.bannerError.isNullOrBlank()) {
                                    ChasquiErrorBanner(message = state.bannerError!!)
                                }

                                ChasquiTextField(
                                    value = state.otpCode,
                                    onValueChange = viewModel::onOtpChange,
                                    label = stringResource(id = R.string.chasqui_otp_label),
                                    errorText = state.otpError,
                                    leadingIcon = Icons.Filled.Lock,
                                    enabled = !state.isLoading,
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Number,
                                        imeAction = ImeAction.Done
                                    ),
                                    keyboardActions = KeyboardActions(
                                        onDone = {
                                            focusManager.clearFocus()
                                            verifyCurrentCode()
                                        }
                                    )
                                )

                                ChasquiPrimaryButton(
                                    text = stringResource(id = R.string.chasqui_otp_verify_button),
                                    loadingText = stringResource(id = R.string.chasqui_processing),
                                    onClick = {
                                        focusManager.clearFocus()
                                        verifyCurrentCode()
                                    },
                                    loading = state.isLoading
                                )

                                if (state.secondsRemaining > 0) {
                                    Text(
                                        text = getString(R.string.otp_wait_seconds, state.secondsRemaining),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = ChasquiColors.TextSecondary
                                    )
                                } else {
                                    ChasquiSecondaryButton(
                                        text = stringResource(id = R.string.chasqui_otp_resend_button),
                                        onClick = {
                                            viewModel.startCountdown()
                                            if (!isLocalMockLab) {
                                                sendFirebaseVerificationCode(phoneCode + phoneNumber)
                                            }
                                        },
                                        enabled = !state.isLoading
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))
                    }
                }
            }
        }
    }

    private fun verifyCurrentCode() {
        val code = viewModel.validateOtp(getString(R.string.chasqui_otp_invalid)) ?: return
        if (isLocalMockLab) {
            viewModel.onOtpVerified(
                mode = Utiles.isvarification,
                phone = phoneNumber,
                fallbackUser = user,
                imei = Utiles.getIMEI(this)
            )
            return
        }
        val vId = verificationId
        if (vId.isNullOrBlank()) {
            viewModel.setBannerError("Esperando confirmación del servicio de verificación.")
            return
        }
        viewModel.setLoading(true)
        val credential = PhoneAuthProvider.getCredential(vId, code)
        signInWithCredential(credential)
    }

    private fun signInWithCredential(credential: PhoneAuthCredential) {
        val auth = firebaseAuth ?: return
        auth.signInWithCredential(credential).addOnCompleteListener { task ->
            if (task.isSuccessful) {
                viewModel.onOtpVerified(
                    mode = Utiles.isvarification,
                    phone = phoneNumber,
                    fallbackUser = user,
                    imei = Utiles.getIMEI(this)
                )
            } else {
                viewModel.setBannerError(task.exception?.message ?: "Código de verificación incorrecto.")
            }
        }
    }

    private fun sendFirebaseVerificationCode(number: String) {
        val auth = firebaseAuth ?: return
        val options = PhoneAuthOptions.newBuilder(auth)
            .setPhoneNumber(number)
            .setTimeout(60L, TimeUnit.SECONDS)
            .setActivity(this)
            .setCallbacks(object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
                override fun onCodeSent(s: String, token: PhoneAuthProvider.ForceResendingToken) {
                    super.onCodeSent(s, token)
                    verificationId = s
                }

                override fun onVerificationCompleted(credential: PhoneAuthCredential) {
                    val code = credential.smsCode
                    if (!code.isNullOrBlank()) {
                        viewModel.onOtpChange(code)
                        signInWithCredential(credential)
                    }
                }

                override fun onVerificationFailed(e: FirebaseException) {
                    viewModel.setBannerError(e.message ?: "Error al enviar el código de verificación.")
                }
            })
            .build()
        PhoneAuthProvider.verifyPhoneNumber(options)
    }
}
