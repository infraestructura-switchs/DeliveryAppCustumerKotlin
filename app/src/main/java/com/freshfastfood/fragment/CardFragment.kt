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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.fragment.app.Fragment
import com.freshfastfood.R
import com.freshfastfood.activity.HomeActivity
import com.freshfastfood.activity.LoginActivity
import com.freshfastfood.database.DatabaseHelper
import com.freshfastfood.database.MyCart
import com.freshfastfood.feature.fragments.CartPricingCalculator
import com.freshfastfood.ui.components.ChasquiCard
import com.freshfastfood.ui.components.ChasquiPrimaryButton
import com.freshfastfood.ui.theme.ChasquiColors
import com.freshfastfood.ui.theme.ChasquiTheme
import com.freshfastfood.utils.SessionManager
import java.text.DecimalFormat

class CardFragment : Fragment() {

    private lateinit var databaseHelper: DatabaseHelper
    private lateinit var sessionManager: SessionManager
    private var itemsState by mutableStateOf<List<MyCart>>(emptyList())

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        databaseHelper = DatabaseHelper(requireContext())
        sessionManager = SessionManager(requireContext())
        HomeActivity.getInstance()?.serchviewShow()
        reloadCart()

        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                ChasquiTheme {
                    val currency = sessionManager.getStringData(SessionManager.currncy).orEmpty().ifBlank { "$" }
                    CartScreen(
                        items = itemsState,
                        currency = currency,
                        onDecrement = { item -> decrementItem(item) },
                        onIncrement = { item -> incrementItem(item) },
                        onDelete = { item -> deleteItem(item) },
                        onContinue = { total -> proceedToCheckout(total, currency) }
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        HomeActivity.getInstance()?.serchviewShow()
        HomeActivity.getInstance()?.setFrameMargin(60)
        HomeActivity.getInstance()?.titleChange(getString(R.string.nav_mycart))
        reloadCart()
    }

    private fun reloadCart() {
        val list = mutableListOf<MyCart>()
        val cursor = databaseHelper.allData
        cursor?.use { res ->
            while (res.moveToNext()) {
                val model = MyCart().apply {
                    id = res.getString(0)
                    pid = res.getString(1)
                    image = res.getString(2)
                    title = res.getString(3)
                    weight = res.getString(4)
                    cost = res.getString(5)
                    qty = res.getString(6)
                    discount = res.getInt(7)
                }
                list.add(model)
            }
        }
        itemsState = list
        HomeActivity.getInstance()?.setFrameMargin(60)
    }

    private fun decrementItem(cart: MyCart) {
        val current = databaseHelper.getCard(cart.pid, cart.cost)
        val next = current - 1
        if (next <= 0) {
            databaseHelper.deleteRData(cart.pid, cart.cost)
            Toast.makeText(
                requireContext(),
                getString(R.string.cart_item_removed, cart.title.orEmpty(), cart.weight.orEmpty()),
                Toast.LENGTH_LONG
            ).show()
        } else {
            val updated = MyCart().apply {
                pid = cart.pid
                image = cart.image
                title = cart.title
                weight = cart.weight
                cost = cart.cost
                discount = cart.discount
                qty = next.toString()
            }
            databaseHelper.insertData(updated)
        }
        reloadCart()
    }

    private fun incrementItem(cart: MyCart) {
        val current = databaseHelper.getCard(cart.pid, cart.cost).coerceAtLeast(0)
        val updated = MyCart().apply {
            pid = cart.pid
            image = cart.image
            title = cart.title
            weight = cart.weight
            cost = cart.cost
            discount = cart.discount
            qty = (current + 1).toString()
        }
        databaseHelper.insertData(updated)
        reloadCart()
    }

    private fun deleteItem(cart: MyCart) {
        databaseHelper.deleteRData(cart.pid, cart.cost)
        reloadCart()
    }

    private fun proceedToCheckout(total: Double, currency: String) {
        if (sessionManager.getBooleanData(SessionManager.login) || sessionManager.uidForApi() != null) {
            val minOrder = sessionManager.getIntData(SessionManager.oMin)
            if (minOrder <= total) {
                HomeActivity.getInstance()?.serchviewHide()
                HomeActivity.getInstance()?.titleChange(getString(R.string.title_place_order_now))
                HomeActivity.getInstance()?.callFragment(PlaceOrderFragment())
            } else {
                Toast.makeText(
                    requireContext(),
                    getString(R.string.min_order_value, currency, minOrder),
                    Toast.LENGTH_SHORT
                ).show()
            }
        } else {
            Toast.makeText(requireContext(), R.string.login, Toast.LENGTH_SHORT).show()
            startActivity(Intent(requireContext(), LoginActivity::class.java))
        }
    }
}

@Composable
private fun CartScreen(
    items: List<MyCart>,
    currency: String,
    onDecrement: (MyCart) -> Unit,
    onIncrement: (MyCart) -> Unit,
    onDelete: (MyCart) -> Unit,
    onContinue: (Double) -> Unit
) {
    val totals = remember(items) { CartPricingCalculator.calculateCartTotals(items) }
    val fmt = remember { DecimalFormat("##.##") }
    var pendingDelete by remember { mutableStateOf<MyCart?>(null) }

    pendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Eliminar producto") },
            text = { Text("¿Deseas eliminar ${target.title.orEmpty()} del carrito?") },
            confirmButton = {
                TextButton(onClick = {
                    onDelete(target)
                    pendingDelete = null
                }) { Text("Eliminar", color = ChasquiColors.Danger) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("Cancelar") }
            }
        )
    }

    if (items.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            ChasquiCard {
                Text(
                    text = "Tu carrito está vacío.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = ChasquiColors.TextSecondary
                )
            }
        }
        return
    }

    Column(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(items, key = { "${it.pid}_${it.cost}" }) { item ->
                val unitPrice = CartPricingCalculator.discountedUnitPrice(item.cost, item.discount)
                val qty = item.qty?.toIntOrNull() ?: 1
                ChasquiCard {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.title.orEmpty(),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = ChasquiColors.TextPrimary
                                )
                                Text(
                                    text = item.weight.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ChasquiColors.TextSecondary
                                )
                            }
                            IconButton(onClick = { pendingDelete = item }) {
                                Icon(Icons.Filled.Delete, contentDescription = "Eliminar", tint = ChasquiColors.Danger)
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = com.freshfastfood.core.format.ChasquiFormatters.formatCop(unitPrice, currency),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = ChasquiColors.BrandPrimary
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { onDecrement(item) },
                                    modifier = Modifier.semantics {
                                        contentDescription = "Disminuir cantidad de ${item.title.orEmpty()}"
                                    }
                                ) { Text("-") }
                                Text(
                                    text = qty.toString(),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                )
                                OutlinedButton(
                                    onClick = { onIncrement(item) },
                                    modifier = Modifier.semantics {
                                        contentDescription = "Aumentar cantidad de ${item.title.orEmpty()}"
                                    }
                                ) { Text("+") }
                            }
                        }
                    }
                }
            }
        }

        Surface(
            color = ChasquiColors.Surface,
            shadowElevation = 6.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (totals.totalItems == 1) "1 producto" else "${totals.totalItems} productos",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ChasquiColors.TextSecondary
                    )
                    Text(
                        text = com.freshfastfood.core.format.ChasquiFormatters.formatCop(totals.subtotal, currency),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = ChasquiColors.BrandPrimary
                    )
                }
                HorizontalDivider(color = ChasquiColors.Border)
                ChasquiPrimaryButton(
                    text = "Continuar al pedido",
                    onClick = { onContinue(totals.subtotal) }
                )
            }
        }
    }
}
