package com.freshfastfood.fragment

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentManager
import androidx.lifecycle.lifecycleScope
import com.freshfastfood.R
import com.freshfastfood.activity.CoupunActivity
import com.freshfastfood.activity.HomeActivity
import com.freshfastfood.activity.LoginActivity
import com.freshfastfood.activity.OrderTrackActivity
import com.freshfastfood.activity.PaypalActivity
import com.freshfastfood.activity.RazerpayActivity
import com.freshfastfood.core.result.AppResult
import com.freshfastfood.database.DatabaseHelper
import com.freshfastfood.database.MyCart
import com.freshfastfood.feature.fragments.CartPricingCalculator
import com.freshfastfood.feature.fragments.CheckoutPriceSummary
import com.freshfastfood.feature.fragments.RemoteCustomerFragmentsRepository
import com.freshfastfood.model.Address
import com.freshfastfood.model.AddressData
import com.freshfastfood.model.PaymentItem
import com.freshfastfood.ui.components.ChasquiCard
import com.freshfastfood.ui.components.ChasquiErrorBanner
import com.freshfastfood.ui.components.ChasquiPrimaryButton
import com.freshfastfood.ui.components.ChasquiSecondaryButton
import com.freshfastfood.ui.theme.ChasquiColors
import com.freshfastfood.ui.theme.ChasquiTheme
import com.freshfastfood.utils.DisplayText
import com.freshfastfood.utils.PaymentGateways
import com.freshfastfood.utils.SessionManager
import com.freshfastfood.utils.Utiles
import kotlinx.coroutines.launch
import java.text.DecimalFormat
import kotlin.math.roundToInt

class OrderSumrryFragment : Fragment() {

    companion object {
        @JvmField
        var paymentsucsses: Int = 0

        @JvmField
        var tragectionID: String = "0"

        @JvmField
        var isorder: Boolean = false
    }

    private lateinit var databaseHelper: DatabaseHelper
    private lateinit var sessionManager: SessionManager
    private val repo = RemoteCustomerFragmentsRepository()

    private var time: String = ""
    private var dateStr: String = ""
    private var paymentTitle: String = ""
    private var paymentItem: PaymentItem? = null

    private var loading by mutableStateOf(false)
    private var submitting by mutableStateOf(false)
    private var cartItems by mutableStateOf<List<MyCart>>(emptyList())
    private var addressData by mutableStateOf<AddressData?>(null)
    private var selectedAddress by mutableStateOf<Address?>(null)
    private var couponAmount by mutableIntStateOf(0)
    private var walletApplied by mutableFloatStateOf(0f)
    private var orderPlaced by mutableStateOf(false)
    private var placedOrderId by mutableStateOf<String?>(null)
    private var errorMsg by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        arguments?.let { args ->
            time = args.getString("TIME").orEmpty()
            dateStr = args.getString("DATE").orEmpty()
            paymentTitle = args.getString("PAYMENT").orEmpty()
            @Suppress("DEPRECATION")
            paymentItem = args.getSerializable("PAYMENTDETAILS") as? PaymentItem
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        databaseHelper = DatabaseHelper(requireContext())
        sessionManager = SessionManager(requireContext())
        sessionManager.setFloatData(SessionManager.WALLET, 0f)
        HomeActivity.getInstance()?.setFrameMargin(0)
        reloadCart()
        loadAddresses()

        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                ChasquiTheme {
                    val currency = sessionManager.getStringData(SessionManager.CURRUNCY).orEmpty().ifBlank { "$" }
                    val taxPct = sessionManager.getStringData(SessionManager.tax)?.trim()?.toDoubleOrNull() ?: 0.0
                    val subtotal = CartPricingCalculator.calculateCartTotals(cartItems).subtotal
                    val isPickup = DisplayText.isPickupMyself(requireContext(), paymentTitle)
                    val isOnline = DisplayText.isRazorpay(paymentTitle) || DisplayText.isPaypal(paymentTitle)
                    val walletBalance = addressData?.wallet ?: 0f
                    val summary = CartPricingCalculator.calculateCheckoutSummary(
                        subtotal = subtotal,
                        taxPercent = taxPct,
                        deliveryCharge = selectedAddress?.deliveryCharge?.toDouble() ?: 0.0,
                        isPickupMyself = isPickup,
                        couponDiscount = couponAmount,
                        walletApplied = walletApplied,
                        walletBalance = walletBalance,
                        isOnlineGateway = isOnline
                    )

                    val deliveryQuotePending = !isPickup &&
                        com.freshfastfood.core.network.ApiEnvironment.usesNestJs() &&
                        ((selectedAddress?.deliveryCharge ?: 0f) <= 0f)

                    OrderSummaryScreen(
                        loading = loading,
                        submitting = submitting,
                        orderPlaced = orderPlaced,
                        placedOrderId = placedOrderId,
                        currency = currency,
                        paymentTitle = paymentTitle,
                        dateStr = dateStr,
                        timeSlot = time,
                        addressLine = selectedAddress?.displayLine().orEmpty(),
                        cartItems = cartItems,
                        summary = summary,
                        deliveryQuotePending = deliveryQuotePending,
                        couponApplied = couponAmount > 0,
                        walletBalance = walletBalance,
                        walletApplied = walletApplied > 0f,
                        showWalletOption = isOnline && walletBalance > 0f && walletBalance < summary.subtotal + summary.taxAmount + summary.deliveryCharge,
                        errorMsg = errorMsg,
                        onChangeAddress = {
                            Utiles.isSelect = true
                            HomeActivity.getInstance()?.callFragment(AddressFragment())
                        },
                        onToggleCoupon = {
                            if (sessionManager.getIntData(SessionManager.COUPON) != 0) {
                                sessionManager.setIntData(SessionManager.COUPON, 0)
                                couponAmount = 0
                            } else {
                                val pMethod = if (PaymentGateways.useRazorpaySdk(paymentItem) || PaymentGateways.usePaypalSdk(paymentItem)) {
                                    "Pay with online"
                                } else paymentTitle
                                startActivity(
                                    Intent(requireContext(), CoupunActivity::class.java)
                                        .putExtra("amount", summary.finalTotal.roundToInt())
                                        .putExtra("payment", pMethod)
                                )
                            }
                        },
                        onToggleWallet = {
                            val bal = addressData?.wallet ?: return@OrderSummaryScreen
                            if (sessionManager.getFloatData(SessionManager.WALLET) != 0f) {
                                sessionManager.setFloatData(SessionManager.WALLET, 0f)
                                walletApplied = 0f
                            } else {
                                sessionManager.setFloatData(SessionManager.WALLET, bal)
                                walletApplied = bal
                            }
                        },
                        onPlaceOrder = { validateAndSubmitOrder(summary.finalTotal) },
                        onTrackOrder = {
                            val oid = placedOrderId
                            if (!oid.isNullOrBlank()) {
                                OrderTrackActivity.open(requireContext(), oid)
                            } else {
                                navigateToMyOrders()
                            }
                        },
                        onGoMyOrders = { navigateToMyOrders() }
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        HomeActivity.getInstance()?.serchviewHide()
        HomeActivity.getInstance()?.setFrameMargin(0)
        couponAmount = sessionManager.getIntData(SessionManager.COUPON)
        walletApplied = sessionManager.getFloatData(SessionManager.WALLET)
        sessionManager.getAddress(SessionManager.address1)?.let { selectedAddress = it }
        reloadCart()
        if (paymentsucsses == 1) {
            paymentsucsses = 0
            val subtotal = CartPricingCalculator.calculateCartTotals(cartItems).subtotal
            val taxPct = sessionManager.getStringData(SessionManager.tax)?.trim()?.toDoubleOrNull() ?: 0.0
            val summary = CartPricingCalculator.calculateCheckoutSummary(
                subtotal = subtotal,
                taxPercent = taxPct,
                deliveryCharge = selectedAddress?.deliveryCharge?.toDouble() ?: 0.0,
                isPickupMyself = DisplayText.isPickupMyself(requireContext(), paymentTitle),
                couponDiscount = couponAmount,
                walletApplied = walletApplied,
                walletBalance = addressData?.wallet ?: 0f,
                isOnlineGateway = DisplayText.isRazorpay(paymentTitle) || DisplayText.isPaypal(paymentTitle)
            )
            submitOrderToServer(summary.finalTotal)
        }
    }

    private fun resolveUid(): String? {
        val fromSession = sessionManager.uidForApi()
        if (!fromSession.isNullOrBlank()) return fromSession
        val raw = sessionManager.getUserDetails("")?.resolveUid()
        return if (raw != null && raw.trim() == "0") "00" else raw
    }

    private fun reloadCart() {
        val list = mutableListOf<MyCart>()
        databaseHelper.allData?.use { res ->
            while (res.moveToNext()) {
                list.add(MyCart().apply {
                    id = res.getString(0)
                    pid = res.getString(1)
                    image = res.getString(2)
                    title = res.getString(3)
                    weight = res.getString(4)
                    cost = res.getString(5)
                    qty = res.getString(6)
                    discount = res.getInt(7)
                })
            }
        }
        cartItems = list
    }

    private fun loadAddresses() {
        val uid = resolveUid()
        if (uid.isNullOrBlank()) {
            Toast.makeText(requireContext(), R.string.login, Toast.LENGTH_LONG).show()
            startActivity(Intent(requireContext(), LoginActivity::class.java))
            return
        }
        loading = true
        viewLifecycleOwner.lifecycleScope.launch {
            when (val res = repo.fetchAddresses(uid)) {
                is AppResult.Success -> {
                    loading = false
                    val data = res.data
                    addressData = data
                    if ("true".equals(data.result, ignoreCase = true) && !data.resultData.isNullOrEmpty()) {
                        val idx = Utiles.seletAddress.takeIf { it in data.resultData.indices } ?: 0
                        val chosen = data.resultData[idx]
                        selectedAddress = chosen
                        sessionManager.setAddress(SessionManager.address1, chosen)
                        if (chosen.isUpdateNeed) {
                            Toast.makeText(requireContext(), R.string.error_update_area, Toast.LENGTH_SHORT).show()
                        }
                    } else {
                        Toast.makeText(requireContext(), R.string.error_add_address, Toast.LENGTH_LONG).show()
                        HomeActivity.getInstance()?.callFragment(AddressFragment())
                    }
                }
                is AppResult.Error -> {
                    loading = false
                    errorMsg = res.message
                }
            }
        }
    }

    private fun validateAndSubmitOrder(finalTotal: Double) {
        if (submitting) return
        if (cartItems.isEmpty()) {
            Toast.makeText(requireContext(), R.string.cart_empty, Toast.LENGTH_LONG).show()
            return
        }
        submitting = true
        errorMsg = null
        viewLifecycleOwner.lifecycleScope.launch {
            when (val payRes = repo.fetchActivePaymentGateways()) {
                is AppResult.Error -> {
                    submitting = false
                    errorMsg = payRes.message
                }
                is AppResult.Success -> {
                    var live = PaymentGateways.findActive(payRes.data, paymentItem)
                    if (live == null && paymentTitle.isNotBlank()) {
                        val byTitle = PaymentItem().apply { title = paymentTitle }
                        live = PaymentGateways.findActive(payRes.data, byTitle)
                    }
                    if (live == null) {
                        submitting = false
                        errorMsg = getString(R.string.error_payment_unavailable)
                        return@launch
                    }
                    paymentItem = live
                    if (!live.title.isNullOrBlank()) paymentTitle = live.title
                    when {
                        PaymentGateways.useRazorpaySdk(live) -> {
                            submitting = false
                            startActivity(
                                Intent(requireContext(), RazerpayActivity::class.java)
                                    .putExtra("amount", finalTotal.roundToInt())
                                    .putExtra("detail", live)
                            )
                        }
                        PaymentGateways.usePaypalSdk(live) -> {
                            submitting = false
                            startActivity(
                                Intent(requireContext(), PaypalActivity::class.java)
                                    .putExtra("amount", finalTotal)
                                    .putExtra("detail", live)
                            )
                        }
                        else -> submitOrderToServer(finalTotal)
                    }
                }
            }
        }
    }

    private fun submitOrderToServer(finalTotal: Double) {
        val uid = resolveUid()
        if (uid.isNullOrBlank()) {
            submitting = false
            startActivity(Intent(requireContext(), LoginActivity::class.java))
            return
        }
        val addr = selectedAddress ?: sessionManager.getAddress(SessionManager.address1)
        if (addr == null) {
            submitting = false
            Toast.makeText(requireContext(), R.string.error_add_address, Toast.LENGTH_LONG).show()
            HomeActivity.getInstance()?.callFragment(AddressFragment())
            return
        }
        submitting = true
        val payload = RemoteCustomerFragmentsRepository.buildOrderPayload(
            uid = uid,
            time = time,
            date = dateStr,
            total = finalTotal,
            payment = paymentTitle,
            addressLine = addr.displayLine(),
            addressId = addr.id.orEmpty(),
            cityId = addr.cityId,
            tax = sessionManager.getStringData(SessionManager.tax).orEmpty(),
            tid = tragectionID,
            couponAmt = sessionManager.getIntData(SessionManager.COUPON),
            couponId = sessionManager.getIntData(SessionManager.COUPONID),
            walletAmt = sessionManager.getFloatData(SessionManager.WALLET),
            items = cartItems
        )
        viewLifecycleOwner.lifecycleScope.launch {
            when (val res = repo.placeOrder(payload)) {
                is AppResult.Success -> {
                    submitting = false
                    Toast.makeText(requireContext(), res.data.responseMsg ?: "Pedido procesado.", Toast.LENGTH_LONG).show()
                    if ("true".equals(res.data.result, ignoreCase = true)) {
                        databaseHelper.deleteCard()
                        isorder = true
                        placedOrderId = res.data.orderid
                        orderPlaced = true
                    } else {
                        errorMsg = res.data.responseMsg
                    }
                }
                is AppResult.Error -> {
                    submitting = false
                    errorMsg = res.message
                }
            }
        }
    }

    private fun navigateToMyOrders() {
        val user = sessionManager.getUserDetails("")
        HomeActivity.getInstance()?.titleChange(getString(R.string.hello_user, user?.name.orEmpty()))
        requireActivity().supportFragmentManager.popBackStack(null, FragmentManager.POP_BACK_STACK_INCLUSIVE)
        HomeActivity.getInstance()?.callFragment(MyOrderFragment())
    }
}

@Composable
private fun OrderSummaryScreen(
    loading: Boolean,
    submitting: Boolean,
    orderPlaced: Boolean,
    placedOrderId: String?,
    currency: String,
    paymentTitle: String,
    dateStr: String,
    timeSlot: String,
    addressLine: String,
    cartItems: List<MyCart>,
    summary: CheckoutPriceSummary,
    deliveryQuotePending: Boolean = false,
    couponApplied: Boolean,
    walletBalance: Float,
    walletApplied: Boolean,
    showWalletOption: Boolean,
    errorMsg: String?,
    onChangeAddress: () -> Unit,
    onToggleCoupon: () -> Unit,
    onToggleWallet: () -> Unit,
    onPlaceOrder: () -> Unit,
    onTrackOrder: () -> Unit,
    onGoMyOrders: () -> Unit
) {
    val fmt = remember { DecimalFormat("##.##") }

    if (orderPlaced) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            ChasquiCard {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "¡Pedido confirmado!",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = ChasquiColors.Success
                    )
                    if (!placedOrderId.isNullOrBlank()) {
                        Text(
                            text = "Número de pedido: #$placedOrderId",
                            style = MaterialTheme.typography.titleMedium,
                            color = ChasquiColors.TextPrimary
                        )
                    }
                    Text(
                        text = "Tu pedido fue registrado correctamente. Puedes hacer seguimiento en tiempo real o ver tu historial.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ChasquiColors.TextSecondary
                    )
                    ChasquiPrimaryButton(text = "Rastrear pedido", onClick = onTrackOrder)
                    ChasquiSecondaryButton(text = "Ver mis pedidos", onClick = onGoMyOrders)
                }
            }
        }
        return
    }

    if (loading && addressLine.isBlank()) {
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
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Dirección de entrega",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                    TextButton(onClick = onChangeAddress) {
                        Text("Cambiar", color = ChasquiColors.BrandAction)
                    }
                }
                Text(
                    text = addressLine.ifBlank { "Sin dirección seleccionada" },
                    style = MaterialTheme.typography.bodyMedium,
                    color = ChasquiColors.TextSecondary
                )
                Text(
                    text = "Entrega: $dateStr · $timeSlot · Pago: $paymentTitle",
                    style = MaterialTheme.typography.bodySmall,
                    color = ChasquiColors.BrandPrimary
                )
            }
        }

        ChasquiCard {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Productos (${cartItems.size})",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                )
                cartItems.forEach { item ->
                    val unit = CartPricingCalculator.discountedUnitPrice(item.cost, item.discount)
                    val qty = item.qty?.toIntOrNull() ?: 1
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${qty}x ${item.title.orEmpty()}",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "$currency${fmt.format(unit * qty)}",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                        )
                    }
                }
            }
        }

        ChasquiCard {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Cupón de descuento", style = MaterialTheme.typography.bodyMedium)
                    TextButton(onClick = onToggleCoupon) {
                        Text(if (couponApplied) "Quitar cupón" else "Aplicar cupón", color = ChasquiColors.BrandAction)
                    }
                }
                if (showWalletOption) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Billetera ($currency$walletBalance)", style = MaterialTheme.typography.bodyMedium)
                        TextButton(onClick = onToggleWallet) {
                            Text(if (walletApplied) "Quitar saldo" else "Usar saldo", color = ChasquiColors.BrandAction)
                        }
                    }
                }
                HorizontalDivider(color = ChasquiColors.Border)
                SummaryLine("Subtotal", com.freshfastfood.core.format.ChasquiFormatters.formatCop(summary.subtotal, currency))
                SummaryLine("Impuesto (${summary.taxPercent}%)", com.freshfastfood.core.format.ChasquiFormatters.formatCop(summary.taxAmount, currency))
                SummaryLine(
                    "Domicilio",
                    if (deliveryQuotePending) "Pendiente de cotización"
                    else com.freshfastfood.core.format.ChasquiFormatters.formatCop(summary.deliveryCharge, currency)
                )
                if (summary.couponDiscount > 0) {
                    SummaryLine("Descuento cupón", "-${com.freshfastfood.core.format.ChasquiFormatters.formatCop(summary.couponDiscount, currency)}")
                }
                if (summary.walletDeduction > 0) {
                    SummaryLine("Saldo billetera", "-${com.freshfastfood.core.format.ChasquiFormatters.formatCop(summary.walletDeduction, currency)}")
                }
                HorizontalDivider(color = ChasquiColors.Border)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        if (deliveryQuotePending) "Total estimado (sin domicilio)" else "Total a pagar",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = com.freshfastfood.core.format.ChasquiFormatters.formatCop(summary.finalTotal, currency),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = ChasquiColors.BrandPrimary
                    )
                }
            }
        }

        ChasquiPrimaryButton(
            text = if (deliveryQuotePending) "Cotizar y confirmar pedido"
            else "Confirmar pedido (${com.freshfastfood.core.format.ChasquiFormatters.formatCop(summary.finalTotal, currency)})",
            loading = submitting,
            loadingText = "Enviando pedido…",
            onClick = onPlaceOrder
        )
    }
}

@Composable
private fun SummaryLine(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = ChasquiColors.TextSecondary)
        Text(value, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium))
    }
}
