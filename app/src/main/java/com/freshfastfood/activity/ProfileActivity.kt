package com.freshfastfood.activity

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.freshfastfood.R
import com.freshfastfood.feature.profile.CustomerProfileUiState
import com.freshfastfood.feature.profile.CustomerProfileViewModel
import com.freshfastfood.model.User
import com.freshfastfood.ui.components.ChasquiCard
import com.freshfastfood.ui.components.ChasquiErrorBanner
import com.freshfastfood.ui.components.ChasquiPrimaryButton
import com.freshfastfood.ui.theme.ChasquiColors
import com.freshfastfood.ui.theme.ChasquiTheme
import com.freshfastfood.utils.AddressTypes
import com.freshfastfood.utils.SessionManager
import com.freshfastfood.utils.Utiles

class ProfileActivity : BaseActivity() {

    companion object {
        @JvmStatic
        fun isEmailValid(email: String): Boolean = CustomerProfileViewModel.isEmailValid(email)
    }

    private val viewModel: CustomerProfileViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        supportActionBar?.hide()
        enableEdgeToEdge()

        val sessionManager = SessionManager(this)
        val user = sessionManager.getUserDetails("")
        if (!sessionManager.isClientLoggedIn || user == null) {
            Toast.makeText(this, R.string.error_profile_login_required, Toast.LENGTH_LONG).show()
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
            return
        }
        val uid = user.resolveUid() ?: sessionManager.uidForApi() ?: ""
        val symbol = sessionManager.getStringData(SessionManager.currncy) ?: "$"
        viewModel.initialize(user, uid)

        setContent {
            ChasquiTheme {
                val state by viewModel.uiState.collectAsState()
                LaunchedEffect(state.savedUser) {
                    val saved = state.savedUser
                    if (saved != null) {
                        sessionManager.setUserDetails("", saved)
                        Toast.makeText(this@ProfileActivity, state.successMessage ?: "Perfil actualizado.", Toast.LENGTH_LONG).show()
                        startActivity(Intent(this@ProfileActivity, HomeActivity::class.java))
                        finish()
                    }
                }
                CustomerProfileScreen(
                    state = state,
                    currencySymbol = symbol,
                    onBack = { finish() },
                    onUpdate = viewModel::updateField,
                    onManageAddresses = {
                        val home = Intent(this, HomeActivity::class.java).apply {
                            putExtra(HomeActivity.EXTRA_OPEN, HomeActivity.OPEN_ADDRESS)
                            addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                        }
                        startActivity(home)
                        finish()
                    },
                    onSave = {
                        val err = viewModel.validate()
                        if (err != null) {
                            viewModel.updateField { it.copy(fieldError = err) }
                            return@CustomerProfileScreen
                        }
                        val samePhone = state.mobile.equals(CustomerProfileViewModel.safe(user.mobile), ignoreCase = true)
                        val sameCode = state.selectedCcode.equals(CustomerProfileViewModel.safe(user.ccode), ignoreCase = true)
                        if (samePhone && sameCode) {
                            viewModel.saveDirect(sessionManager.uidForApi() ?: uid, Utiles.getIMEI(this))
                        } else {
                            Utiles.isvarification = 2
                            val pendingUser = User().apply {
                                id = user.id
                                email = state.email.trim()
                                mobile = state.mobile.trim()
                                name = state.name.trim()
                                password = state.password
                                ccode = state.selectedCcode
                                identificationDocumentId = state.selectedDocId
                                identificationNumber = state.idNumber.trim()
                            }
                            startActivity(
                                Intent(this, VerifyPhoneActivity::class.java)
                                    .putExtra("code", state.selectedCcode)
                                    .putExtra("phone", state.mobile.trim())
                                    .putExtra("user", pendingUser)
                            )
                        }
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CustomerProfileScreen(
    state: CustomerProfileUiState,
    currencySymbol: String,
    onBack: () -> Unit,
    onUpdate: ((CustomerProfileUiState) -> CustomerProfileUiState) -> Unit,
    onManageAddresses: () -> Unit,
    onSave: () -> Unit
) {
    val context = LocalContext.current
    Scaffold(
        containerColor = ChasquiColors.Background,
        topBar = {
            TopAppBar(
                title = { Text("Mi perfil", color = Color.White) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver", tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = ChasquiColors.BrandPrimary,
                    titleContentColor = Color.White
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            val error = state.fieldError ?: state.errorMessage
            if (!error.isNullOrBlank()) {
                ChasquiErrorBanner(message = error)
            }

            ChasquiCard {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(id = R.string.label_wallet_value, currencySymbol, state.wallet),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = ChasquiColors.BrandPrimary
                    )
                    val statusLabel = stringResource(
                        id = if (state.isActive) R.string.label_account_active else R.string.label_account_inactive
                    )
                    Text(
                        text = stringResource(id = R.string.label_account_status, statusLabel),
                        style = MaterialTheme.typography.bodyMedium,
                        color = ChasquiColors.TextSecondary
                    )
                    if (state.memberSince.isNotBlank()) {
                        Text(
                            text = stringResource(id = R.string.label_member_since, state.memberSince),
                            style = MaterialTheme.typography.bodySmall,
                            color = ChasquiColors.TextSecondary
                        )
                    }
                }
            }

            ChasquiCard {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = state.name,
                        onValueChange = { v -> onUpdate { it.copy(name = v) } },
                        label = { Text("Nombre completo") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = state.email,
                        onValueChange = { v -> onUpdate { it.copy(email = v) } },
                        label = { Text("Correo electrónico") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(modifier = Modifier.weight(0.35f)) {
                            SimpleDropdown(
                                label = "Indicativo",
                                selected = state.selectedCcode,
                                options = state.countryCodes.map { it.ccode.orEmpty() to it.ccode.orEmpty() },
                                onSelect = { code -> onUpdate { it.copy(selectedCcode = code) } }
                            )
                        }
                        OutlinedTextField(
                            value = state.mobile,
                            onValueChange = { v -> onUpdate { it.copy(mobile = v) } },
                            label = { Text("Celular") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            modifier = Modifier.weight(0.65f)
                        )
                    }
                    if (state.idDocs.isNotEmpty()) {
                        SimpleDropdown(
                            label = "Tipo de documento",
                            selected = state.idDocs.firstOrNull { it.id == state.selectedDocId }?.label().orEmpty(),
                            options = state.idDocs.map { it.id.orEmpty() to it.label() },
                            onSelect = { id -> onUpdate { it.copy(selectedDocId = id) } }
                        )
                    }
                    OutlinedTextField(
                        value = state.idNumber,
                        onValueChange = { v -> onUpdate { it.copy(idNumber = v) } },
                        label = { Text("Número de identificación") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = state.password,
                        onValueChange = { v -> onUpdate { it.copy(password = v) } },
                        label = { Text("Nueva contraseña (opcional)") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    ChasquiPrimaryButton(
                        text = "Guardar cambios",
                        loading = state.isSaving,
                        loadingText = "Guardando…",
                        onClick = onSave
                    )
                }
            }

            ChasquiCard {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Mis direcciones",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = ChasquiColors.TextPrimary
                        )
                        TextButton(onClick = onManageAddresses) {
                            Text("Gestionar", color = ChasquiColors.BrandAction)
                        }
                    }
                    if (state.addresses.isEmpty()) {
                        Text(
                            text = "No tienes direcciones guardadas.",
                            style = MaterialTheme.typography.bodySmall,
                            color = ChasquiColors.TextSecondary
                        )
                    } else {
                        state.addresses.forEach { addr ->
                            val type = CustomerProfileViewModel.safe(addr.type).ifBlank {
                                CustomerProfileViewModel.safe(addr.name)
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                if (type.isNotBlank()) {
                                    Text(
                                        text = AddressTypes.label(context, type),
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = ChasquiColors.BrandPrimary
                                    )
                                }
                                Text(
                                    text = addr.displayLine(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ChasquiColors.TextSecondary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SimpleDropdown(
    label: String,
    selected: String,
    options: List<Pair<String, String>>,
    onSelect: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { if (options.isNotEmpty()) expanded = !expanded }
    ) {
        OutlinedTextField(
            value = selected,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier
                .menuAnchor()
                .fillMaxWidth()
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            options.forEach { (id, text) ->
                DropdownMenuItem(
                    text = { Text(text) },
                    onClick = {
                        onSelect(id)
                        expanded = false
                    }
                )
            }
        }
    }
}
