package com.freshfastfood.fragment

import android.app.DatePickerDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.freshfastfood.R
import com.freshfastfood.activity.HomeActivity
import com.freshfastfood.core.result.AppResult
import com.freshfastfood.feature.fragments.RemoteCustomerFragmentsRepository
import com.freshfastfood.model.PaymentItem
import com.freshfastfood.model.TimeDatum
import com.freshfastfood.ui.components.ChasquiCard
import com.freshfastfood.ui.components.ChasquiErrorBanner
import com.freshfastfood.ui.theme.ChasquiColors
import com.freshfastfood.ui.theme.ChasquiTheme
import com.freshfastfood.utils.PlaceOrderDates
import com.freshfastfood.utils.SessionManager
import kotlinx.coroutines.launch
import java.util.Calendar

class PlaceOrderFragment : Fragment() {

    companion object {
        @JvmStatic
        fun newInstance(param1: String?, param2: String?): PlaceOrderFragment = PlaceOrderFragment().apply {
            arguments = Bundle().apply {
                putString("param1", param1)
                putString("param2", param2)
            }
        }
    }

    private lateinit var sessionManager: SessionManager
    private val repo = RemoteCustomerFragmentsRepository()

    private var selectedDate by mutableStateOf("")
    private var timeslots by mutableStateOf<List<TimeDatum>>(emptyList())
    private var selectedSlotLabel by mutableStateOf("")
    private var payments by mutableStateOf<List<PaymentItem>>(emptyList())
    private var loading by mutableStateOf(false)
    private var errorMsg by mutableStateOf<String?>(null)

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        sessionManager = SessionManager(requireContext())
        if (selectedDate.isBlank()) {
            selectedDate = PlaceOrderDates.format(PlaceOrderDates.minDeliveryDate())
        }
        HomeActivity.getInstance()?.setFrameMargin(0)
        loadCheckoutOptions()

        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                ChasquiTheme {
                    PlaceOrderScreen(
                        loading = loading,
                        selectedDate = selectedDate,
                        timeslots = timeslots,
                        selectedSlotLabel = selectedSlotLabel,
                        payments = payments,
                        errorMsg = errorMsg,
                        onShiftDate = { delta ->
                            selectedDate = PlaceOrderDates.format(PlaceOrderDates.shift(selectedDate, delta))
                        },
                        onDatePicked = { cal ->
                            selectedDate = PlaceOrderDates.format(PlaceOrderDates.clamp(cal))
                        },
                        onSelectSlot = { selectedSlotLabel = it },
                        onSelectPayment = { paymentItem -> goToSummary(paymentItem) }
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        HomeActivity.getInstance()?.serchviewHide()
        HomeActivity.getInstance()?.setFrameMargin(0)
    }

    private fun loadCheckoutOptions() {
        loading = true
        errorMsg = null
        viewLifecycleOwner.lifecycleScope.launch {
            val slotsRes = repo.fetchTimeslots()
            val payRes = repo.fetchActivePaymentGateways()
            loading = false
            if (slotsRes is AppResult.Success) {
                timeslots = slotsRes.data
                if (selectedSlotLabel.isBlank() && slotsRes.data.isNotEmpty()) {
                    val first = slotsRes.data.first()
                    selectedSlotLabel = "${first.mintime} - ${first.maxtime}"
                }
            } else if (slotsRes is AppResult.Error) {
                errorMsg = slotsRes.message
            }
            if (payRes is AppResult.Success) {
                payments = payRes.data
            } else if (payRes is AppResult.Error && errorMsg == null) {
                errorMsg = payRes.message
            }
        }
    }

    private fun goToSummary(paymentItem: PaymentItem) {
        if (selectedSlotLabel.isBlank()) {
            Toast.makeText(requireContext(), R.string.error_select_timeslot, Toast.LENGTH_LONG).show()
            return
        }
        sessionManager.setIntData(SessionManager.COUPON, 0)
        val fragment = OrderSumrryFragment().apply {
            arguments = Bundle().apply {
                putString("DATE", selectedDate)
                putString("TIME", selectedSlotLabel)
                putString("PAYMENT", paymentItem.title)
                putSerializable("PAYMENTDETAILS", paymentItem)
            }
        }
        HomeActivity.getInstance()?.callFragment(fragment)
    }
}

@Composable
private fun PlaceOrderScreen(
    loading: Boolean,
    selectedDate: String,
    timeslots: List<TimeDatum>,
    selectedSlotLabel: String,
    payments: List<PaymentItem>,
    errorMsg: String?,
    onShiftDate: (Int) -> Unit,
    onDatePicked: (Calendar) -> Unit,
    onSelectSlot: (String) -> Unit,
    onSelectPayment: (PaymentItem) -> Unit
) {
    val context = LocalContext.current
    if (loading && timeslots.isEmpty() && payments.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = ChasquiColors.BrandAction)
        }
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (!errorMsg.isNullOrBlank()) {
            ChasquiErrorBanner(message = errorMsg)
        }

        ChasquiCard {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Fecha de entrega",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = ChasquiColors.TextPrimary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { onShiftDate(-1) }) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Día anterior")
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.clickable {
                            val cal = PlaceOrderDates.clamp(PlaceOrderDates.parse(selectedDate))
                            val dlg = DatePickerDialog(
                                context,
                                { _, y, m, d ->
                                    val picked = Calendar.getInstance().apply { set(y, m, d) }
                                    onDatePicked(picked)
                                },
                                cal.get(Calendar.YEAR),
                                cal.get(Calendar.MONTH),
                                cal.get(Calendar.DAY_OF_MONTH)
                            )
                            dlg.datePicker.minDate = PlaceOrderDates.minDeliveryDate().timeInMillis
                            dlg.datePicker.maxDate = PlaceOrderDates.maxDeliveryDate().timeInMillis
                            dlg.show()
                        }
                    ) {
                        Icon(Icons.Filled.DateRange, contentDescription = null, tint = ChasquiColors.BrandPrimary)
                        Text(
                            text = selectedDate,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = ChasquiColors.BrandPrimary
                        )
                    }
                    IconButton(onClick = { onShiftDate(1) }) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Día siguiente")
                    }
                }
            }
        }

        ChasquiCard {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Franja horaria",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = ChasquiColors.TextPrimary
                )
                if (timeslots.isEmpty()) {
                    Text(
                        text = "No hay franjas horarias disponibles.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ChasquiColors.TextSecondary
                    )
                } else {
                    timeslots.forEach { slot ->
                        val label = "${slot.mintime} - ${slot.maxtime}"
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectSlot(label) }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = selectedSlotLabel == label,
                                onClick = { onSelectSlot(label) }
                            )
                            Text(text = label, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            }
        }

        ChasquiCard {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Selecciona método de pago",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = ChasquiColors.TextPrimary
                )
                if (payments.isEmpty()) {
                    Text(
                        text = "No hay métodos de pago disponibles.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ChasquiColors.TextSecondary
                    )
                } else {
                    payments.forEach { item ->
                        ChasquiCard(
                            modifier = Modifier.clickable { onSelectPayment(item) }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = item.title.orEmpty(),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = ChasquiColors.TextPrimary
                                )
                                Icon(
                                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = ChasquiColors.BrandAction
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
