package com.freshfastfood.activity

import android.os.Bundle
import android.widget.Toast
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.freshfastfood.core.result.AppResult
import com.freshfastfood.feature.profile.RemoteCustomerProfileRepository
import com.freshfastfood.ui.components.ChasquiCard
import com.freshfastfood.ui.components.ChasquiErrorBanner
import com.freshfastfood.ui.components.ChasquiPrimaryButton
import com.freshfastfood.ui.theme.ChasquiColors
import com.freshfastfood.ui.theme.ChasquiTheme
import com.freshfastfood.utils.SessionManager
import kotlinx.coroutines.launch

class FeedBackActivity : BaseActivity() {

    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        supportActionBar?.hide()
        enableEdgeToEdge()

        val sessionManager = SessionManager(this)
        val uid = sessionManager.uidForApi() ?: ""
        val repo = RemoteCustomerProfileRepository()

        setContent {
            ChasquiTheme {
                var rating by remember { mutableIntStateOf(0) }
                var feedback by remember { mutableStateOf("") }
                var loading by remember { mutableStateOf(false) }
                var error by remember { mutableStateOf<String?>(null) }
                val scope = rememberCoroutineScope()

                Scaffold(
                    containerColor = ChasquiColors.Background,
                    topBar = {
                        TopAppBar(
                            title = { Text("Comentarios", color = Color.White) },
                            navigationIcon = {
                                IconButton(onClick = { finish() }) {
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
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        if (!error.isNullOrBlank()) {
                            ChasquiErrorBanner(message = error!!)
                        }
                        ChasquiCard {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text(
                                    text = "Califica tu experiencia con CHASQUI",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = ChasquiColors.TextPrimary
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    for (star in 1..5) {
                                        IconButton(onClick = { rating = star; error = null }) {
                                            Icon(
                                                imageVector = Icons.Filled.Star,
                                                contentDescription = "$star estrellas",
                                                tint = if (star <= rating) ChasquiColors.Warning else ChasquiColors.Border
                                            )
                                        }
                                    }
                                }
                                OutlinedTextField(
                                    value = feedback,
                                    onValueChange = { feedback = it; error = null },
                                    label = { Text("Tu comentario") },
                                    minLines = 3,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                ChasquiPrimaryButton(
                                    text = "Enviar comentario",
                                    loading = loading,
                                    loadingText = "Enviando…",
                                    onClick = {
                                        if (feedback.trim().isEmpty()) {
                                            error = "Ingresa tu comentario."
                                            return@ChasquiPrimaryButton
                                        }
                                        if (rating == 0) {
                                            error = "Selecciona una calificación."
                                            return@ChasquiPrimaryButton
                                        }
                                        loading = true
                                        scope.launch {
                                            when (val res = repo.sendFeedback(uid, feedback, rating.toFloat().toString())) {
                                                is AppResult.Success -> {
                                                    loading = false
                                                    rating = 0
                                                    feedback = ""
                                                    Toast.makeText(this@FeedBackActivity, res.data, Toast.LENGTH_SHORT).show()
                                                }
                                                is AppResult.Error -> {
                                                    loading = false
                                                    error = res.message
                                                }
                                            }
                                        }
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
