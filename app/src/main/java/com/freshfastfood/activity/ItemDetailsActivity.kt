package com.freshfastfood.activity

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.freshfastfood.database.DatabaseHelper
import com.freshfastfood.database.MyCart
import com.freshfastfood.feature.catalog.ItemDetailsViewModel
import com.freshfastfood.fragment.ItemListFragment
import com.freshfastfood.model.Price
import com.freshfastfood.model.ProductItem
import com.freshfastfood.ui.components.ChasquiCard
import com.freshfastfood.ui.components.ChasquiPrimaryButton
import com.freshfastfood.ui.components.ChasquiSecondaryButton
import com.freshfastfood.ui.components.ChasquiSystemBars
import com.freshfastfood.ui.components.ChasquiTopBar
import com.freshfastfood.ui.theme.ChasquiColors
import com.freshfastfood.ui.theme.ChasquiTheme
import com.freshfastfood.utils.SessionManager
import java.text.NumberFormat
import java.util.Locale

/**
 * CHASQUI Clientes Product Detail migrated to Kotlin + Jetpack Compose + MVVM.
 * Preserves variant selection, discount math, SQLite cart sync (DatabaseHelper), and related products.
 */
class ItemDetailsActivity : LocaleAwareActivity() {

    companion object {
        @JvmField
        var itemDetailsActivity: ItemDetailsActivity? = null

        @JvmStatic
        fun getInstance(): ItemDetailsActivity? = itemDetailsActivity
    }

    private val viewModel: ItemDetailsViewModel by viewModels()
    private lateinit var databaseHelper: DatabaseHelper
    private lateinit var sessionManager: SessionManager
    private lateinit var productItem: ProductItem
    private lateinit var pricesList: ArrayList<Price>

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        itemDetailsActivity = this
        sessionManager = SessionManager(this)
        databaseHelper = DatabaseHelper(this)

        @Suppress("DEPRECATION")
        val incoming = intent.getParcelableExtra<ProductItem>("MyClass")
        @Suppress("DEPRECATION")
        val incomingPrices = intent.getParcelableArrayListExtra<Price>("MyList") ?: ArrayList()
        if (incoming == null) {
            finish()
            return
        }
        productItem = incoming
        pricesList = incomingPrices
        val currency = sessionManager.getStringData(SessionManager.currncy).orEmpty().ifBlank { "$" }

        syncCartState(0)
        viewModel.loadRelated(
            productItem.id.orEmpty(),
            productItem.catId.orEmpty(),
            productItem.subcatId.orEmpty()
        )

        setContent {
            ChasquiTheme {
                ChasquiSystemBars(statusBarColor = ChasquiColors.BrandPrimary, darkIcons = false, edgeToEdge = true)
                val state by viewModel.uiState.collectAsState()
                val currentPrice = pricesList.getOrNull(state.selectedPriceIndex) ?: pricesList.firstOrNull()

                Scaffold(
                    containerColor = ChasquiColors.Background,
                    topBar = {
                        ChasquiTopBar(
                            title = productItem.productName.orEmpty().ifBlank { "Detalle de producto" },
                            onNavigateBack = { finish() },
                            containerColor = ChasquiColors.BrandPrimary,
                            contentColor = Color.White,
                            actions = {
                                IconButton(
                                    onClick = {
                                        SessionManager.iscart = true
                                        finish()
                                    }
                                ) {
                                    BadgedBox(
                                        badge = {
                                            if (state.totalCartCount > 0) {
                                                Badge(containerColor = ChasquiColors.Success) {
                                                    Text(state.totalCartCount.toString(), color = Color.White)
                                                }
                                            }
                                        }
                                    ) {
                                        Icon(Icons.Filled.ShoppingCart, contentDescription = "Carrito", tint = Color.White)
                                    }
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
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        ChasquiCard {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (!productItem.sellerName.isNullOrBlank()) {
                                        Text(
                                            text = productItem.sellerName,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = ChasquiColors.BrandAction
                                        )
                                    }
                                    if (productItem.getmDiscount() > 0) {
                                        Surface(shape = RoundedCornerShape(6.dp), color = ChasquiColors.Success) {
                                            Text(
                                                text = "-${productItem.getmDiscount()}%",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = Color.White,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                }

                                Text(
                                    text = productItem.productName.orEmpty(),
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                    color = ChasquiColors.TextPrimary
                                )

                                if (!productItem.shortDesc.isNullOrBlank()) {
                                    Text(
                                        text = productItem.shortDesc,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = ChasquiColors.TextSecondary
                                    )
                                }

                                if (pricesList.isNotEmpty()) {
                                    Text(
                                        text = "Presentación",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                        color = ChasquiColors.TextPrimary
                                    )
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        items(pricesList.indices.toList()) { idx ->
                                            val p = pricesList[idx]
                                            FilterChip(
                                                selected = state.selectedPriceIndex == idx,
                                                onClick = { syncCartState(idx) },
                                                label = { Text(p.productType.orEmpty()) },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = ChasquiColors.BrandAction,
                                                    selectedLabelColor = Color.White
                                                )
                                            )
                                        }
                                    }
                                }

                                if (currentPrice != null) {
                                    val finalPrice = ItemDetailsViewModel.computeDiscountedPrice(
                                        currentPrice,
                                        productItem.getmDiscount()
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Text(
                                            text = formatCop(currency, finalPrice),
                                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                            color = ChasquiColors.BrandPrimary
                                        )
                                        if (productItem.getmDiscount() > 0) {
                                            val original = currentPrice.productPrice?.replace(",", "")?.toDoubleOrNull() ?: 0.0
                                            Text(
                                                text = formatCop(currency, original),
                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                    textDecoration = TextDecoration.LineThrough
                                                ),
                                                color = ChasquiColors.TextSecondary
                                            )
                                        }
                                    }

                                    // Quantity stepper / Add to cart
                                    if (state.selectedQuantity <= 0) {
                                        ChasquiPrimaryButton(
                                            text = "Agregar al carrito",
                                            onClick = { adjustCartQty(currentPrice, +1) }
                                        )
                                    } else {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            ChasquiSecondaryButton(
                                                text = "−",
                                                onClick = { adjustCartQty(currentPrice, -1) },
                                                modifier = Modifier.width(68.dp)
                                            )
                                            Text(
                                                text = "${state.selectedQuantity} en carrito",
                                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                                color = ChasquiColors.BrandPrimary
                                            )
                                            ChasquiPrimaryButton(
                                                text = "+",
                                                onClick = { adjustCartQty(currentPrice, +1) },
                                                modifier = Modifier.width(68.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (state.relatedProducts.isNotEmpty()) {
                            Text(
                                text = "Productos relacionados",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = ChasquiColors.TextPrimary
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                items(state.relatedProducts) { rel ->
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = ChasquiColors.Surface,
                                        border = BorderStroke(1.dp, ChasquiColors.Border),
                                        modifier = Modifier
                                            .width(164.dp)
                                            .clickable {
                                                startActivity(
                                                    Intent(this@ItemDetailsActivity, ItemDetailsActivity::class.java)
                                                        .putExtra("MyClass", rel)
                                                        .putParcelableArrayListExtra("MyList", rel.price ?: ArrayList())
                                                )
                                            }
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = rel.productName.orEmpty(),
                                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            val p = rel.price?.firstOrNull()?.productPrice?.replace(",", "")?.toDoubleOrNull() ?: 0.0
                                            Text(
                                                text = formatCop(currency, p),
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                color = ChasquiColors.BrandPrimary
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                    }
                }
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        if (itemDetailsActivity === this) itemDetailsActivity = null
    }

    fun updateItem() {
        syncCartState(viewModel.uiState.value.selectedPriceIndex)
    }

    private fun syncCartState(priceIndex: Int) {
        val price = pricesList.getOrNull(priceIndex)
        val itemQty = if (price != null) {
            val q = databaseHelper.getCard(productItem.id, price.productPrice)
            if (q == -1) 0 else q
        } else 0
        val cursor = databaseHelper.allData
        val total = cursor?.count ?: 0
        cursor?.close()
        viewModel.selectPriceIndex(priceIndex, itemQty)
        viewModel.updateCounts(itemQty, total)
    }

    private fun adjustCartQty(price: Price, delta: Int) {
        val current = viewModel.uiState.value.selectedQuantity
        val next = (current + delta).coerceAtLeast(0)
        val cart = MyCart().apply {
            pid = productItem.id
            image = productItem.productImage
            title = productItem.productName
            weight = price.productType
            cost = price.productPrice
            discount = productItem.getmDiscount()
            qty = next.toString()
        }
        if (next <= 0) {
            databaseHelper.deleteRData(cart.pid, cart.cost)
        } else {
            databaseHelper.insertData(cart)
        }
        syncCartState(viewModel.uiState.value.selectedPriceIndex)
        ItemListFragment.itemListFragment?.updateItem()
    }

    private fun formatCop(currencySymbol: String, value: Double): String {
        val nf = NumberFormat.getNumberInstance(Locale.forLanguageTag("es-CO"))
        nf.maximumFractionDigits = if (value % 1.0 == 0.0) 0 else 2
        return "${currencySymbol.ifBlank { "$" }}${nf.format(value)}"
    }
}
