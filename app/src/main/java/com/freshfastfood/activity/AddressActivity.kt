package com.freshfastfood.activity

import android.os.Bundle
import android.widget.Toast
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.freshfastfood.R
import com.freshfastfood.feature.checkout.AddressFormViewModel
import com.freshfastfood.model.Address
import com.freshfastfood.ui.components.ChasquiCard
import com.freshfastfood.ui.components.ChasquiErrorBanner
import com.freshfastfood.ui.components.ChasquiPrimaryButton
import com.freshfastfood.ui.components.ChasquiSystemBars
import com.freshfastfood.ui.components.ChasquiTextField
import com.freshfastfood.ui.components.ChasquiTopBar
import com.freshfastfood.ui.theme.ChasquiColors
import com.freshfastfood.ui.theme.ChasquiTheme
import com.freshfastfood.utils.AddressTypes
import com.freshfastfood.utils.SessionManager
import com.freshfastfood.utils.Utiles

/**
 * CHASQUI Clientes Address create/edit screen migrated to Kotlin + Compose + MVVM (Bloque 11).
 */
class AddressActivity : LocaleAwareActivity() {

    private val viewModel: AddressFormViewModel by viewModels()

    @OptIn(ExperimentalLayoutApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        supportActionBar?.hide()
        val sessionManager = SessionManager(this)
        val user = sessionManager.getUserDetails("")
        @Suppress("DEPRECATION")
        val existing = intent.getSerializableExtra("MyClass") as? Address
        viewModel.init(existing)

        setContent {
            ChasquiTheme {
                ChasquiSystemBars(statusBarColor = ChasquiColors.BrandPrimary, darkIcons = false, edgeToEdge = true)
                val state by viewModel.uiState.collectAsState()

                LaunchedEffect(state.savedMessage) {
                    val msg = state.savedMessage ?: return@LaunchedEffect
                    Toast.makeText(this@AddressActivity, msg, Toast.LENGTH_LONG).show()
                    state.savedAddress?.let { sessionManager.setAddress("", it) }
                    Utiles.isRef = true
                    finish()
                }

                Scaffold(
                    containerColor = ChasquiColors.Background,
                    topBar = {
                        ChasquiTopBar(
                            title = if (existing == null) "Nueva dirección" else "Editar dirección",
                            onNavigateBack = { finish() },
                            containerColor = ChasquiColors.BrandPrimary,
                            contentColor = Color.White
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
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        ChasquiCard {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                if (!state.bannerError.isNullOrBlank()) {
                                    ChasquiErrorBanner(message = state.bannerError!!)
                                }

                                Text(
                                    text = "Tipo de dirección",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                                )
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    AddressTypes.keys().forEach { key ->
                                        FilterChip(
                                            selected = state.selectedTypeKey == key,
                                            onClick = { viewModel.onTypeSelect(key) },
                                            label = { Text(AddressTypes.label(this@AddressActivity, key)) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = ChasquiColors.BrandAction,
                                                selectedLabelColor = Color.White
                                            )
                                        )
                                    }
                                }

                                if (state.cities.isNotEmpty()) {
                                    Text(
                                        text = "Ciudad",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                                    )
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        state.cities.forEach { city ->
                                            FilterChip(
                                                selected = state.selectedCityId == city.cityId,
                                                onClick = { viewModel.onCitySelect(city.cityId.orEmpty()) },
                                                label = { Text(city.cityName.orEmpty()) },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = ChasquiColors.BrandPrimary,
                                                    selectedLabelColor = Color.White
                                                )
                                            )
                                        }
                                    }
                                }

                                if (state.filteredAreas.isNotEmpty()) {
                                    Text(
                                        text = "Zona / Cobertura",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                                    )
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        state.filteredAreas.forEach { area ->
                                            FilterChip(
                                                selected = state.selectedAreaName == area.name,
                                                onClick = { viewModel.onAreaSelect(area.name.orEmpty()) },
                                                label = { Text(area.name.orEmpty()) },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = ChasquiColors.BrandAction,
                                                    selectedLabelColor = Color.White
                                                )
                                            )
                                        }
                                    }
                                }

                                ChasquiTextField(
                                    value = state.name,
                                    onValueChange = viewModel::onNameChange,
                                    label = "Nombre de quien recibe",
                                    enabled = !state.isLoading
                                )
                                ChasquiTextField(
                                    value = state.houseNo,
                                    onValueChange = viewModel::onHouseNoChange,
                                    label = "Dirección / Casa o Apto",
                                    enabled = !state.isLoading
                                )
                                ChasquiTextField(
                                    value = state.society,
                                    onValueChange = viewModel::onSocietyChange,
                                    label = "Barrio o conjunto",
                                    enabled = !state.isLoading
                                )
                                ChasquiTextField(
                                    value = state.landmark,
                                    onValueChange = viewModel::onLandmarkChange,
                                    label = "Punto de referencia (opcional)",
                                    enabled = !state.isLoading
                                )
                                ChasquiTextField(
                                    value = state.pincode,
                                    onValueChange = viewModel::onPincodeChange,
                                    label = "Código postal (opcional)",
                                    enabled = !state.isLoading
                                )

                                ChasquiPrimaryButton(
                                    text = "Guardar dirección",
                                    loadingText = "Guardando…",
                                    onClick = {
                                        val uid = sessionManager.uidForApi()
                                        if (uid.isNullOrBlank()) {
                                            Toast.makeText(this@AddressActivity, R.string.login, Toast.LENGTH_LONG).show()
                                        } else {
                                            viewModel.submit(
                                                uid = uid,
                                                mobile = user?.mobile.orEmpty(),
                                                imei = Utiles.getIMEI(this@AddressActivity)
                                            )
                                        }
                                    },
                                    loading = state.isLoading
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                    }
                }
            }
        }
    }
}
