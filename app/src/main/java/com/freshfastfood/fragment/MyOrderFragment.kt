package com.freshfastfood.fragment

import android.app.DatePickerDialog
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.freshfastfood.R
import com.freshfastfood.activity.HomeActivity
import com.freshfastfood.activity.MyOrderListActivity
import com.freshfastfood.activity.OrderTrackActivity
import com.freshfastfood.core.result.AppResult
import com.freshfastfood.feature.fragments.RemoteCustomerFragmentsRepository
import com.freshfastfood.model.OrderDatum
import com.freshfastfood.ui.components.ChasquiCard
import com.freshfastfood.ui.components.ChasquiErrorBanner
import com.freshfastfood.ui.components.ChasquiSecondaryButton
import com.freshfastfood.ui.theme.ChasquiColors
import com.freshfastfood.ui.theme.ChasquiTheme
import com.freshfastfood.utils.DisplayText
import com.freshfastfood.utils.OrderHistoryDates
import com.freshfastfood.utils.SessionManager
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Calendar
import java.util.Locale

class MyOrderFragment : Fragment() {

    private lateinit var sessionManager: SessionManager
    private val repo = RemoteCustomerFragmentsRepository()

    private var loading by mutableStateOf(false)
    private var cancellingOrderId by mutableStateOf<String?>(null)
    private var orders by mutableStateOf<List<OrderDatum>>(emptyList())
    private var allDates by mutableStateOf(true)
    private var selectedDayKey by mutableStateOf(OrderHistoryDates.todayKey())
    private var selectedStatusKey by mutableStateOf<String?>(null)
    private var errorMsg by mutableStateOf<String?>(null)

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        sessionManager = SessionManager(requireContext())
        HomeActivity.getInstance()?.setFrameMargin(0)
        loadHistory()

        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                ChasquiTheme {
                    val currency = sessionManager.getStringData(SessionManager.currncy).orEmpty().ifBlank { "$" }
                    MyOrdersScreen(
                        loading = loading,
                        cancellingOrderId = cancellingOrderId,
                        orders = orders,
                        currency = currency,
                        allDates = allDates,
                        selectedDayKey = selectedDayKey,
                        selectedStatusKey = selectedStatusKey,
                        errorMsg = errorMsg,
                        onAllDates = { allDates = true },
                        onToday = {
                            allDates = false
                            selectedDayKey = OrderHistoryDates.todayKey()
                        },
                        onShiftDay = { delta ->
                            allDates = false
                            selectedDayKey = OrderHistoryDates.shiftKey(selectedDayKey, delta)
                        },
                        onPickDay = { key ->
                            allDates = false
                            selectedDayKey = key
                        },
                        onSelectStatus = { selectedStatusKey = it },
                        onOpenDetail = { oid ->
                            startActivity(Intent(requireContext(), MyOrderListActivity::class.java).putExtra("oid", oid))
                        },
                        onTrack = { oid -> OrderTrackActivity.open(requireContext(), oid) },
                        onCancel = { oid -> cancelOrder(oid) },
                        onRetry = { loadHistory() }
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        HomeActivity.getInstance()?.serchviewHide()
        HomeActivity.getInstance()?.setFrameMargin(0)
        HomeActivity.getInstance()?.titleChange("Mis pedidos")
        if (orders.isNotEmpty()) loadHistory()
    }

    private fun loadHistory() {
        val uid = sessionManager.uidForApi() ?: ""
        loading = true
        errorMsg = null
        viewLifecycleOwner.lifecycleScope.launch {
            when (val res = repo.fetchOrderHistory(uid)) {
                is AppResult.Success -> {
                    loading = false
                    orders = res.data
                }
                is AppResult.Error -> {
                    loading = false
                    errorMsg = res.message
                }
            }
        }
    }

    private fun cancelOrder(oid: String) {
        if (cancellingOrderId != null) return
        val uid = sessionManager.uidForApi() ?: ""
        cancellingOrderId = oid
        viewLifecycleOwner.lifecycleScope.launch {
            when (val res = repo.cancelOrder(uid, oid)) {
                is AppResult.Success -> {
                    cancellingOrderId = null
                    Toast.makeText(requireContext(), res.data.responseMsg ?: "Pedido actualizado.", Toast.LENGTH_LONG).show()
                    if ("true".equals(res.data.result, ignoreCase = true)) {
                        orders = orders.map {
                            if (it.id == oid) it.apply { status = "cancelled" } else it
                        }
                    }
                }
                is AppResult.Error -> {
                    cancellingOrderId = null
                    Toast.makeText(requireContext(), res.message, Toast.LENGTH_LONG).show()
                }
            }
        }
    }
}

@Composable
private fun MyOrdersScreen(
    loading: Boolean,
    cancellingOrderId: String?,
    orders: List<OrderDatum>,
    currency: String,
    allDates: Boolean,
    selectedDayKey: String,
    selectedStatusKey: String?,
    errorMsg: String?,
    onAllDates: () -> Unit,
    onToday: () -> Unit,
    onShiftDay: (Int) -> Unit,
    onPickDay: (String) -> Unit,
    onSelectStatus: (String?) -> Unit,
    onOpenDetail: (String) -> Unit,
    onTrack: (String) -> Unit,
    onCancel: (String) -> Unit,
    onRetry: () -> Unit
) {
    val context = LocalContext.current
    var pendingCancelId by remember { mutableStateOf<String?>(null) }

    pendingCancelId?.let { oid ->
        AlertDialog(
            onDismissRequest = { pendingCancelId = null },
            title = { Text("Cancelar pedido") },
            text = { Text("¿Seguro que deseas cancelar el pedido #$oid?") },
            confirmButton = {
                TextButton(onClick = {
                    onCancel(oid)
                    pendingCancelId = null
                }) { Text("Sí, cancelar", color = ChasquiColors.Danger) }
            },
            dismissButton = {
                TextButton(onClick = { pendingCancelId = null }) { Text("No") }
            }
        )
    }

    val filtered = remember(orders, allDates, selectedDayKey, selectedStatusKey) {
        OrderHistoryDates.filter(orders, if (allDates) null else selectedDayKey, selectedStatusKey)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { onShiftDay(-1) }) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Anterior")
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.clickable {
                            val cal = OrderHistoryDates.parseKey(selectedDayKey)
                            DatePickerDialog(
                                context,
                                { _, y, m, d ->
                                    val picked = Calendar.getInstance().apply { set(y, m, d) }
                                    onPickDay(OrderHistoryDates.dayKey(picked))
                                },
                                cal.get(Calendar.YEAR),
                                cal.get(Calendar.MONTH),
                                cal.get(Calendar.DAY_OF_MONTH)
                            ).show()
                        }
                    ) {
                        Icon(Icons.Filled.DateRange, contentDescription = null, tint = ChasquiColors.BrandPrimary)
                        val label = if (allDates) "Todas las fechas" else {
                            DateFormat.getDateInstance(DateFormat.MEDIUM, Locale("es", "CO"))
                                .format(OrderHistoryDates.parseKey(selectedDayKey).time)
                        }
                        Text(label, style = MaterialTheme.typography.labelLarge, color = ChasquiColors.BrandPrimary)
                    }
                    IconButton(onClick = { onShiftDay(1) }) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Siguiente")
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = allDates,
                    onClick = onAllDates,
                    label = { Text("Todas") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ChasquiColors.BrandAction,
                        selectedLabelColor = Color.White
                    )
                )
                FilterChip(
                    selected = !allDates && OrderHistoryDates.isToday(selectedDayKey),
                    onClick = onToday,
                    label = { Text("Hoy") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ChasquiColors.BrandAction,
                        selectedLabelColor = Color.White
                    )
                )
                listOf(
                    null to "Todos",
                    "pending" to "Pendiente",
                    "asignado" to "Asignado",
                    "processing" to "En camino",
                    "completed" to "Completado",
                    "cancelled" to "Cancelado"
                ).forEach { (key, label) ->
                    FilterChip(
                        selected = selectedStatusKey == key,
                        onClick = { onSelectStatus(key) },
                        label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ChasquiColors.BrandPrimary,
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }
        }

        if (!errorMsg.isNullOrBlank()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ChasquiErrorBanner(message = errorMsg)
                ChasquiSecondaryButton(text = "Reintentar", onClick = onRetry)
            }
        }

        if (loading && orders.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = ChasquiColors.BrandAction)
            }
            return
        }

        if (filtered.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                ChasquiCard {
                    Text(
                        text = if (orders.isEmpty()) "Aún no tienes pedidos registrados." else "No hay pedidos para el filtro seleccionado.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = ChasquiColors.TextSecondary
                    )
                }
            }
            return
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(filtered, key = { it.id ?: it.hashCode().toString() }) { order ->
                val rawStatus = order.statusRaw
                val canCancel = "pending".equals(DisplayText.statusKey(rawStatus), ignoreCase = true) ||
                    DisplayText.isPickupMyself(context, rawStatus)
                val canTrack = DisplayText.canTrack(rawStatus)
                ChasquiCard {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Pedido #${order.id.orEmpty()}",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = com.freshfastfood.core.format.ChasquiFormatters.formatCop(order.totalamt, currency),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = ChasquiColors.BrandPrimary
                            )
                        }
                        val statusColor = when (DisplayText.statusKey(rawStatus)) {
                            "completed" -> ChasquiColors.Success
                            "cancelled" -> ChasquiColors.Danger
                            "processing", "asignado" -> ChasquiColors.Warning
                            else -> ChasquiColors.BrandAction
                        }
                        Text(
                            text = DisplayText.orderStatus(context, rawStatus),
                            style = MaterialTheme.typography.labelLarge,
                            color = statusColor
                        )
                        if (!order.orderDate.isNullOrBlank()) {
                            Text(
                                text = com.freshfastfood.core.format.ChasquiFormatters.formatDisplayDate(order.orderDate),
                                style = MaterialTheme.typography.bodySmall,
                                color = ChasquiColors.TextSecondary
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            TextButton(onClick = { onOpenDetail(order.id.orEmpty()) }) {
                                Text("Ver detalle", color = ChasquiColors.BrandPrimary)
                            }
                            if (canTrack) {
                                TextButton(onClick = { onTrack(order.id.orEmpty()) }) {
                                    Text("Rastrear", color = ChasquiColors.BrandAction)
                                }
                            }
                            if (canCancel) {
                                val isRowCancelling = cancellingOrderId == order.id
                                TextButton(
                                    onClick = { pendingCancelId = order.id },
                                    enabled = cancellingOrderId == null
                                ) {
                                    Text(
                                        if (isRowCancelling) "Cancelando…" else "Cancelar",
                                        color = ChasquiColors.Danger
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
