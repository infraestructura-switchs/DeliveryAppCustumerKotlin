package com.freshfastfood.activity

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.freshfastfood.R
import com.freshfastfood.feature.orders.CustomerOrderDetailViewModel
import com.freshfastfood.ui.components.ChasquiCard
import com.freshfastfood.ui.components.ChasquiErrorBanner
import com.freshfastfood.ui.components.ChasquiInfoBanner
import com.freshfastfood.ui.components.ChasquiPrimaryButton
import com.freshfastfood.ui.components.ChasquiSecondaryButton
import com.freshfastfood.ui.components.ChasquiSystemBars
import com.freshfastfood.ui.components.ChasquiTopBar
import com.freshfastfood.ui.theme.ChasquiColors
import com.freshfastfood.ui.theme.ChasquiTheme
import com.freshfastfood.utils.DisplayText
import com.freshfastfood.utils.SessionManager
import java.text.NumberFormat
import java.util.Locale

/**
 * CHASQUI Clientes Order Detail migrated to Kotlin + Jetpack Compose + MVVM.
 * Preserves full cost breakdown, status, tracking launch, rider call, rating, and cancellation.
 */
class MyOrderListActivity : LocaleAwareActivity() {

    companion object {
        @JvmField
        var orderListActivity: MyOrderListActivity? = null

        @JvmStatic
        fun getInstance(): MyOrderListActivity? = orderListActivity
    }

    private val viewModel: CustomerOrderDetailViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        orderListActivity = this
        val sessionManager = SessionManager(this)
        val orderId = intent.getStringExtra("oid").orEmpty()
        val uid = sessionManager.uidForApi().orEmpty()
        val currency = sessionManager.getStringData(SessionManager.currncy).orEmpty().ifBlank { "$" }

        viewModel.loadOrder(uid, orderId)

        setContent {
            ChasquiTheme {
                ChasquiSystemBars(statusBarColor = ChasquiColors.BrandPrimary, darkIcons = false, edgeToEdge = true)
                val state by viewModel.uiState.collectAsState()
                var showCancelDialog by remember { mutableStateOf(false) }

                LaunchedEffect(state.cancelledMessage) {
                    val msg = state.cancelledMessage ?: return@LaunchedEffect
                    Toast.makeText(this@MyOrderListActivity, msg, Toast.LENGTH_LONG).show()
                    finish()
                }

                val order = state.order
                val statusKey = DisplayText.statusKey(order?.statusRaw)
                val canRate = order != null && "No".equals(order.getmIsrated(), ignoreCase = true) && statusKey == "completed"
                val canCallRider = order != null && !order.riderMobile.isNullOrBlank() && (
                    statusKey == "processing" || statusKey == "asignado" || DisplayText.isPickupMyself(this, order.statusRaw)
                )
                val canCancel = order != null && statusKey == "pending"

                Scaffold(
                    containerColor = ChasquiColors.Background,
                    topBar = {
                        ChasquiTopBar(
                            title = stringResource(id = R.string.title_order_list),
                            onNavigateBack = { finish() },
                            containerColor = ChasquiColors.BrandPrimary,
                            contentColor = Color.White,
                            actions = {
                                if (canCallRider) {
                                    IconButton(
                                        onClick = {
                                            startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${order!!.riderMobile}")))
                                        }
                                    ) {
                                        Icon(Icons.Filled.Call, contentDescription = "Llamar domiciliario", tint = Color.White)
                                    }
                                }
                                if (canRate) {
                                    IconButton(
                                        onClick = {
                                            startActivity(
                                                Intent(this@MyOrderListActivity, RatesActivity::class.java)
                                                    .putExtra("oid", order!!.getmOrderid())
                                            )
                                        }
                                    ) {
                                        Icon(Icons.Filled.Star, contentDescription = "Calificar", tint = Color.White)
                                    }
                                }
                            }
                        )
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(ChasquiColors.Background)
                            .padding(innerPadding)
                            .navigationBarsPadding()
                    ) {
                        if (state.isLoading && order == null) {
                            CircularProgressIndicator(
                                color = ChasquiColors.BrandAction,
                                modifier = Modifier.align(Alignment.Center)
                            )
                        } else if (!state.errorMessage.isNullOrBlank() && order == null) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                ChasquiErrorBanner(message = state.errorMessage!!)
                                ChasquiSecondaryButton(
                                    text = stringResource(id = R.string.chasqui_retry),
                                    onClick = { viewModel.loadOrder(uid, orderId) }
                                )
                            }
                        } else if (order != null) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState())
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                if (!state.errorMessage.isNullOrBlank()) {
                                    ChasquiErrorBanner(message = state.errorMessage!!)
                                }
                                if (DisplayText.isPickupMyself(this@MyOrderListActivity, order.getpMethod())) {
                                    ChasquiInfoBanner(message = "Modalidad: Recoger personalmente en tienda.")
                                }

                                ChasquiCard {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = "Pedido #${order.getmOrderid().orEmpty()}",
                                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                                color = ChasquiColors.TextPrimary
                                            )
                                            Text(
                                                text = DisplayText.orderStatus(this@MyOrderListActivity, order.statusRaw),
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                                color = ChasquiColors.BrandAction
                                            )
                                        }
                                        HorizontalDivider(color = ChasquiColors.Border)
                                        OrderRow("Fecha", com.freshfastfood.core.format.ChasquiFormatters.formatDisplayDate(order.orderDate))
                                        if (!order.timesloat.isNullOrBlank()) OrderRow("Franja", order.timesloat)
                                        OrderRow("Dirección", order.address.orEmpty())
                                        OrderRow(
                                            "Método de pago",
                                            DisplayText.paymentMethod(this@MyOrderListActivity, order.getpMethod())
                                        )
                                    }
                                }

                                // Products breakdown
                                val items = order.productinfo.orEmpty()
                                if (items.isNotEmpty()) {
                                    ChasquiCard {
                                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Text(
                                                text = "Productos (${items.size})",
                                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                                color = ChasquiColors.BrandPrimary
                                            )
                                            items.forEachIndexed { idx, prod ->
                                                if (idx > 0) HorizontalDivider(color = ChasquiColors.Border)
                                                val unit = prod.productPrice?.replace(",", "")?.toDoubleOrNull() ?: 0.0
                                                val discounted = unit - (unit * prod.discount / 100.0)
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(
                                                            text = prod.productName.orEmpty(),
                                                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold)
                                                        )
                                                        Text(
                                                            text = "Cant: ${prod.productQty} · ${prod.productWeight.orEmpty()}",
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = ChasquiColors.TextSecondary
                                                        )
                                                    }
                                                    Text(
                                                        text = formatCop(currency, discounted),
                                                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                                                        color = ChasquiColors.BrandPrimary
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                // Cost breakdown
                                ChasquiCard {
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(
                                            text = "Resumen de pago",
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            color = ChasquiColors.BrandPrimary
                                        )
                                        OrderRow("Subtotal", formatCop(currency, order.subTotal))
                                        OrderRow("Domicilio", formatCop(currency, order.getdCharge()?.toDoubleOrNull() ?: 0.0))
                                        val taxAmt = (order.subTotal / 100.0) * order.tax
                                        OrderRow("Impuesto (${order.tax}%)", formatCop(currency, taxAmt))
                                        if (!order.counponDiscount.isNullOrBlank() && order.counponDiscount != "0") {
                                            OrderRow("Cupón", "-${formatCop(currency, order.counponDiscount.toDoubleOrNull() ?: 0.0)}")
                                        }
                                        val walletAmt = order.walletDiscount?.toDoubleOrNull() ?: 0.0
                                        if (walletAmt > 0.0) {
                                            OrderRow("Saldo billetera", "-${formatCop(currency, walletAmt)}")
                                        }
                                        HorizontalDivider(color = ChasquiColors.Border)
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = "Total",
                                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                            )
                                            Text(
                                                text = formatCop(currency, order.totalAmt),
                                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                                color = ChasquiColors.BrandPrimary
                                            )
                                        }
                                    }
                                }

                                if (DisplayText.canTrack(order.statusRaw)) {
                                    ChasquiPrimaryButton(
                                        text = "Seguir pedido en vivo",
                                        onClick = { OrderTrackActivity.open(this@MyOrderListActivity, orderId) }
                                    )
                                }

                                if (canCancel) {
                                    ChasquiSecondaryButton(
                                        text = if (state.isCancelling) "Cancelando…" else "Cancelar pedido",
                                        onClick = { showCancelDialog = true },
                                        enabled = !state.isCancelling
                                    )
                                }

                                Spacer(modifier = Modifier.height(12.dp))
                            }
                        }
                    }
                }

                if (showCancelDialog) {
                    AlertDialog(
                        onDismissRequest = { showCancelDialog = false },
                        title = { Text("Cancelar pedido") },
                        text = { Text("¿Seguro que deseas cancelar este pedido?") },
                        confirmButton = {
                            TextButton(
                                onClick = {
                                    showCancelDialog = false
                                    viewModel.cancelOrder(uid, order?.getmOrderid() ?: orderId)
                                }
                            ) {
                                Text("Sí, cancelar", color = ChasquiColors.Danger)
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { showCancelDialog = false }) { Text("Volver") }
                        }
                    )
                }
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        if (orderListActivity === this) orderListActivity = null
    }

    private fun formatCop(currencySymbol: String, value: Double): String {
        val nf = NumberFormat.getNumberInstance(Locale.forLanguageTag("es-CO"))
        nf.maximumFractionDigits = if (value % 1.0 == 0.0) 0 else 2
        return "${currencySymbol.ifBlank { "$" }}${nf.format(value)}"
    }
}

@androidx.compose.runtime.Composable
private fun OrderRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = ChasquiColors.TextSecondary)
        Text(value, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
    }
}
