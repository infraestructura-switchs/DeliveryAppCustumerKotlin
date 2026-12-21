package com.freshfastfood.fragment

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.lifecycle.lifecycleScope
import com.freshfastfood.activity.HomeActivity
import com.freshfastfood.activity.ItemDetailsActivity
import com.freshfastfood.core.result.AppResult
import com.freshfastfood.database.DatabaseHelper
import com.freshfastfood.database.MyCart
import com.freshfastfood.feature.fragments.CartPricingCalculator
import com.freshfastfood.feature.fragments.CartTotals
import com.freshfastfood.feature.fragments.RemoteCustomerFragmentsRepository
import com.freshfastfood.model.ProductItem
import com.freshfastfood.ui.components.ChasquiCard
import com.freshfastfood.ui.components.ChasquiErrorBanner
import com.freshfastfood.ui.components.ChasquiPrimaryButton
import com.freshfastfood.ui.theme.ChasquiColors
import com.freshfastfood.ui.theme.ChasquiTheme
import com.freshfastfood.utils.SessionManager
import kotlinx.coroutines.launch
import java.text.DecimalFormat

class ItemListFragment : Fragment() {

    companion object {
        @JvmField
        var itemListFragment: ItemListFragment? = null

        @JvmStatic
        fun getInstance(): ItemListFragment? = itemListFragment
    }

    private lateinit var databaseHelper: DatabaseHelper
    private lateinit var sessionManager: SessionManager
    private val repo = RemoteCustomerFragmentsRepository()

    private var cid: Int = 0
    private var scid: Int = 0
    private var loading by mutableStateOf(false)
    private var products by mutableStateOf<List<ProductItem>>(emptyList())
    private var errorMsg by mutableStateOf<String?>(null)
    private var cartTotals by mutableStateOf(CartTotals(0.0, 0))
    private var cartVersion by mutableIntStateOf(0)

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        itemListFragment = this
        databaseHelper = DatabaseHelper(requireContext())
        sessionManager = SessionManager(requireContext())
        HomeActivity.getInstance()?.setFrameMargin(60)

        cid = arguments?.getInt("cid") ?: 0
        scid = arguments?.getInt("scid") ?: 0
        if (cid == 0) {
            val kw = arguments?.getString("search").orEmpty().trim()
            if (kw.isNotEmpty()) getSearch(kw)
        } else {
            loadProducts()
        }
        updateItem()

        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                ChasquiTheme {
                    val currency = sessionManager.getStringData(SessionManager.currncy).orEmpty().ifBlank { "$" }
                    ItemListScreen(
                        loading = loading,
                        products = products,
                        currency = currency,
                        cartTotals = cartTotals,
                        cartVersion = cartVersion,
                        errorMsg = errorMsg,
                        qtyOf = { pid, cost -> databaseHelper.getCard(pid, cost).coerceAtLeast(0) },
                        onOpenProduct = { product ->
                            startActivity(
                                Intent(requireContext(), ItemDetailsActivity::class.java)
                                    .putExtra("MyClass", product)
                                    .putParcelableArrayListExtra("MyList", product.price ?: ArrayList())
                            )
                        },
                        onAdjustCart = { product, delta -> adjustCart(product, delta) },
                        onGoCart = { HomeActivity.getInstance()?.callFragment(CardFragment()) }
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        HomeActivity.getInstance()?.serchviewShow()
        HomeActivity.getInstance()?.setFrameMargin(60)
        if (SessionManager.iscart) {
            SessionManager.iscart = false
            HomeActivity.getInstance()?.callFragment(CardFragment())
        } else {
            updateItem()
        }
    }

    fun updateItem() {
        val list = mutableListOf<MyCart>()
        databaseHelper.allData?.use { res ->
            while (res.moveToNext()) {
                list.add(MyCart().apply {
                    cost = res.getString(5)
                    qty = res.getString(6)
                    discount = res.getInt(7)
                })
            }
        }
        cartTotals = CartPricingCalculator.calculateCartTotals(list)
        cartVersion++
    }

    fun getSearch(keyword: String) {
        loading = true
        errorMsg = null
        viewLifecycleOwner.lifecycleScope.launch {
            when (val res = repo.searchProducts(keyword)) {
                is AppResult.Success -> {
                    loading = false
                    products = res.data
                }
                is AppResult.Error -> {
                    loading = false
                    errorMsg = res.message
                }
            }
        }
    }

    private fun loadProducts() {
        loading = true
        errorMsg = null
        viewLifecycleOwner.lifecycleScope.launch {
            when (val res = repo.fetchProductsByCategory(cid, scid)) {
                is AppResult.Success -> {
                    loading = false
                    products = res.data
                }
                is AppResult.Error -> {
                    loading = false
                    errorMsg = res.message
                }
            }
        }
    }

    private fun adjustCart(product: ProductItem, delta: Int) {
        val firstPrice = product.price?.firstOrNull() ?: return
        val pid = product.id.orEmpty()
        val cost = firstPrice.productPrice.orEmpty()
        val current = databaseHelper.getCard(pid, cost).coerceAtLeast(0)
        val next = current + delta
        if (next <= 0) {
            databaseHelper.deleteRData(pid, cost)
        } else {
            val cart = MyCart().apply {
                this.pid = pid
                this.image = product.productImage.orEmpty()
                this.title = product.productName.orEmpty()
                this.weight = firstPrice.productType.orEmpty()
                this.cost = cost
                this.discount = product.getmDiscount()
                this.qty = next.toString()
            }
            databaseHelper.insertData(cart)
        }
        updateItem()
    }
}

@Composable
private fun ItemListScreen(
    loading: Boolean,
    products: List<ProductItem>,
    currency: String,
    cartTotals: CartTotals,
    cartVersion: Int,
    errorMsg: String?,
    qtyOf: (String, String) -> Int,
    onOpenProduct: (ProductItem) -> Unit,
    onAdjustCart: (ProductItem, Int) -> Unit,
    onGoCart: () -> Unit
) {
    val fmt = remember { DecimalFormat("##.##") }
    Column(modifier = Modifier.fillMaxSize()) {
        if (!errorMsg.isNullOrBlank()) {
            Box(modifier = Modifier.padding(16.dp)) {
                ChasquiErrorBanner(message = errorMsg)
            }
        }
        if (loading && products.isEmpty()) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = ChasquiColors.BrandAction)
            }
        } else if (products.isEmpty()) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                ChasquiCard {
                    Text(
                        text = "No se encontraron productos.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = ChasquiColors.TextSecondary
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(products, key = { "${it.id}_$cartVersion" }) { product ->
                    val firstPrice = product.price?.firstOrNull()
                    val cost = firstPrice?.productPrice.orEmpty()
                    val unitPrice = CartPricingCalculator.discountedUnitPrice(cost, product.getmDiscount())
                    val qty = if (cost.isNotBlank()) qtyOf(product.id.orEmpty(), cost) else 0
                    ChasquiCard(modifier = Modifier.clickable { onOpenProduct(product) }) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = product.productName.orEmpty(),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = ChasquiColors.TextPrimary
                                )
                                if (!firstPrice?.productType.isNullOrBlank()) {
                                    Text(
                                        text = firstPrice?.productType.orEmpty(),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ChasquiColors.TextSecondary
                                    )
                                }
                                Text(
                                    text = "$currency${fmt.format(unitPrice)}",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = ChasquiColors.BrandPrimary
                                )
                            }
                            if (firstPrice != null) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (qty > 0) {
                                        OutlinedButton(onClick = { onAdjustCart(product, -1) }) { Text("-") }
                                        Text(qty.toString(), fontWeight = FontWeight.Bold)
                                    }
                                    OutlinedButton(onClick = { onAdjustCart(product, 1) }) { Text("+") }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (cartTotals.totalItems > 0) {
            Surface(
                color = ChasquiColors.Surface,
                shadowElevation = 6.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "${cartTotals.totalItems} productos",
                            style = MaterialTheme.typography.labelMedium,
                            color = ChasquiColors.TextSecondary
                        )
                        Text(
                            text = "$currency${fmt.format(cartTotals.subtotal)}",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = ChasquiColors.BrandPrimary
                        )
                    }
                    ChasquiPrimaryButton(
                        text = "Ver carrito",
                        onClick = onGoCart,
                        modifier = Modifier.fillMaxWidth(0.5f)
                    )
                }
            }
        }
    }
}
