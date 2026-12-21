package com.freshfastfood.activity

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.freshfastfood.R
import com.freshfastfood.core.result.AppResult
import com.freshfastfood.feature.checkout.RemoteCustomerCheckoutRepository
import com.freshfastfood.model.MyOrder
import com.freshfastfood.model.OrderTrack
import com.freshfastfood.ui.components.ChasquiCard
import com.freshfastfood.ui.components.ChasquiErrorBanner
import com.freshfastfood.ui.components.ChasquiOsmMap
import com.freshfastfood.ui.components.ChasquiSystemBars
import com.freshfastfood.ui.components.ChasquiTopBar
import com.freshfastfood.ui.theme.ChasquiColors
import com.freshfastfood.ui.theme.ChasquiTheme
import com.freshfastfood.utils.DisplayText
import com.freshfastfood.utils.SessionManager
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * CHASQUI Clientes Live Order Tracking migrated to Kotlin + Compose + OpenStreetMap (Bloque 14).
 */
class OrderTrackActivity : LocaleAwareActivity() {

    companion object {
        @JvmStatic
        fun open(context: Context?, oid: String?) {
            if (context == null || oid.isNullOrBlank()) return
            context.startActivity(Intent(context, OrderTrackActivity::class.java).putExtra("oid", oid))
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        supportActionBar?.hide()
        val oid = intent.getStringExtra("oid").orEmpty()
        if (oid.isBlank()) {
            finish()
            return
        }
        val sessionManager = SessionManager(this)
        val uid = sessionManager.uidForApi().orEmpty()
        val repo = RemoteCustomerCheckoutRepository()

        setContent {
            ChasquiTheme {
                ChasquiSystemBars(statusBarColor = ChasquiColors.BrandPrimary, darkIcons = false, edgeToEdge = true)
                var order by remember { mutableStateOf<MyOrder?>(null) }
                var track by remember { mutableStateOf<OrderTrack?>(null) }
                var error by remember { mutableStateOf<String?>(null) }
                val scope = rememberCoroutineScope()

                suspend fun refreshAll() {
                    when (val o = repo.getOrderForTracking(uid, oid)) {
                        is AppResult.Success -> {
                            order = o.data
                            error = null
                        }
                        is AppResult.Error -> error = o.message
                    }
                    when (val t = repo.getOrderTrackCoordinates(uid, oid)) {
                        is AppResult.Success -> track = t.data
                        is AppResult.Error -> Unit
                    }
                }

                LaunchedEffect(oid) {
                    refreshAll()
                    while (true) {
                        delay(15_000L)
                        if (DisplayText.canTrack(order?.statusRaw)) {
                            when (val t = repo.getOrderTrackCoordinates(uid, oid)) {
                                is AppResult.Success -> track = t.data
                                is AppResult.Error -> Unit
                            }
                        }
                    }
                }

                val riderMobile = order?.riderMobile
                val riderName = order?.riderName?.takeIf { it.isNotBlank() }
                    ?: getString(R.string.track_finding_rider)

                Scaffold(
                    containerColor = ChasquiColors.Background,
                    topBar = {
                        ChasquiTopBar(
                            title = stringResource(id = R.string.title_order_track),
                            onNavigateBack = { finish() },
                            containerColor = ChasquiColors.BrandPrimary,
                            contentColor = Color.White,
                            actions = {
                                if (!riderMobile.isNullOrBlank()) {
                                    IconButton(
                                        onClick = {
                                            startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$riderMobile")))
                                        }
                                    ) {
                                        Icon(Icons.Filled.Call, contentDescription = "Llamar domiciliario", tint = Color.White)
                                    }
                                }
                                IconButton(onClick = { scope.launch { refreshAll() } }) {
                                    Icon(Icons.Filled.Refresh, contentDescription = "Actualizar", tint = Color.White)
                                }
                            }
                        )
                    }
                ) { innerPadding ->
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(ChasquiColors.Background)
                            .padding(innerPadding)
                            .navigationBarsPadding()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (!error.isNullOrBlank()) {
                            ChasquiErrorBanner(message = error!!)
                        }

                        ChasquiOsmMap(
                            destLat = track?.destLat,
                            destLng = track?.destLng,
                            riderLat = track?.riderLat,
                            riderLng = track?.riderLng,
                            destTitle = order?.address.orEmpty().ifBlank { "Tu dirección" },
                            riderTitle = riderName,
                            height = 310.dp
                        )

                        ChasquiCard {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Pedido #$oid",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                    )
                                    Text(
                                        text = DisplayText.orderStatus(this@OrderTrackActivity, order?.statusRaw),
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                        color = ChasquiColors.BrandAction
                                    )
                                }
                                Text("Domiciliario: $riderName", style = MaterialTheme.typography.bodyLarge)
                                if (!order?.address.isNullOrBlank()) {
                                    Text(order!!.address, style = MaterialTheme.typography.bodyMedium, color = ChasquiColors.TextSecondary)
                                }
                                if (!order?.timesloat.isNullOrBlank()) {
                                    Text("Horario: ${order!!.timesloat}", style = MaterialTheme.typography.bodySmall, color = ChasquiColors.TextSecondary)
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                }
            }
        }
    }
}
