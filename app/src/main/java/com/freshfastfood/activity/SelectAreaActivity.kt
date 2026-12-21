package com.freshfastfood.activity

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.freshfastfood.core.result.AppResult
import com.freshfastfood.feature.profile.RemoteCustomerProfileRepository
import com.freshfastfood.model.AreaD
import com.freshfastfood.ui.components.ChasquiCard
import com.freshfastfood.ui.components.ChasquiErrorBanner
import com.freshfastfood.ui.components.ChasquiPrimaryButton
import com.freshfastfood.ui.theme.ChasquiColors
import com.freshfastfood.ui.theme.ChasquiTheme
import com.freshfastfood.utils.SessionManager

class SelectAreaActivity : LocaleAwareActivity() {

    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        supportActionBar?.hide()
        enableEdgeToEdge()

        val sessionManager = SessionManager(this)
        val repo = RemoteCustomerProfileRepository()

        setContent {
            ChasquiTheme {
                var areas by remember { mutableStateOf<List<AreaD>>(emptyList()) }
                var selectedName by remember { mutableStateOf("") }
                var loading by remember { mutableStateOf(true) }
                var error by remember { mutableStateOf<String?>(null) }
                var expanded by remember { mutableStateOf(false) }

                LaunchedEffect(Unit) {
                    when (val res = repo.fetchActiveAreas()) {
                        is AppResult.Success -> {
                            areas = res.data
                            selectedName = res.data.firstOrNull()?.name.orEmpty()
                            if (selectedName.isNotBlank()) {
                                sessionManager.setStringData(SessionManager.area, selectedName)
                            }
                            loading = false
                        }
                        is AppResult.Error -> {
                            error = res.message
                            loading = false
                        }
                    }
                }

                Scaffold(
                    containerColor = ChasquiColors.Background,
                    topBar = {
                        TopAppBar(
                            title = { Text("Seleccionar zona", color = Color.White) },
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
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        if (!error.isNullOrBlank()) {
                            ChasquiErrorBanner(message = error!!)
                        }
                        if (loading) {
                            CircularProgressIndicator(color = ChasquiColors.BrandAction)
                        } else {
                            ChasquiCard {
                                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                    Text(
                                        text = "Elige tu zona de cobertura para continuar",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = ChasquiColors.TextPrimary
                                    )
                                    ExposedDropdownMenuBox(
                                        expanded = expanded,
                                        onExpandedChange = { if (areas.isNotEmpty()) expanded = !expanded }
                                    ) {
                                        OutlinedTextField(
                                            value = selectedName,
                                            onValueChange = {},
                                            readOnly = true,
                                            label = { Text("Zona / Barrio") },
                                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                                            modifier = Modifier
                                                .menuAnchor()
                                                .fillMaxWidth()
                                        )
                                        ExposedDropdownMenu(
                                            expanded = expanded,
                                            onDismissRequest = { expanded = false }
                                        ) {
                                            areas.forEach { item ->
                                                DropdownMenuItem(
                                                    text = { Text(item.name.orEmpty()) },
                                                    onClick = {
                                                        selectedName = item.name.orEmpty()
                                                        sessionManager.setStringData(SessionManager.area, selectedName)
                                                        expanded = false
                                                    }
                                                )
                                            }
                                        }
                                    }
                                    ChasquiPrimaryButton(
                                        text = "Continuar",
                                        onClick = {
                                            startActivity(Intent(this@SelectAreaActivity, LoginActivity::class.java))
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
