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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.fragment.app.Fragment
import com.freshfastfood.activity.HomeActivity
import com.freshfastfood.activity.ItemDetailsActivity
import com.freshfastfood.feature.fragments.CartPricingCalculator
import com.freshfastfood.ui.components.ChasquiCard
import com.freshfastfood.ui.theme.ChasquiColors
import com.freshfastfood.ui.theme.ChasquiTheme
import com.freshfastfood.utils.SessionManager
import com.freshfastfood.utils.Utiles
import java.text.DecimalFormat

class PopularFragment : Fragment() {

    private lateinit var sessionManager: SessionManager

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        sessionManager = SessionManager(requireContext())
        HomeActivity.getInstance()?.setFrameMargin(0)
        val items = Utiles.productItems.orEmpty()
        val currency = sessionManager.getStringData(SessionManager.currncy).orEmpty().ifBlank { "$" }
        val fmt = DecimalFormat("##.##")

        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                ChasquiTheme {
                    if (items.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                            ChasquiCard {
                                Text(
                                    text = "No hay productos populares disponibles.",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = ChasquiColors.TextSecondary
                                )
                            }
                        }
                    } else {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(2),
                            contentPadding = PaddingValues(14.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(items, key = { it.id ?: it.productName.orEmpty() }) { product ->
                                val firstPrice = product.price?.firstOrNull()
                                val unitPrice = CartPricingCalculator.discountedUnitPrice(
                                    firstPrice?.productPrice,
                                    product.getmDiscount()
                                )
                                ChasquiCard(
                                    modifier = Modifier.clickable {
                                        startActivity(
                                            Intent(requireContext(), ItemDetailsActivity::class.java)
                                                .putExtra("MyClass", product)
                                                .putParcelableArrayListExtra("MyList", product.price ?: ArrayList())
                                        )
                                    }
                                ) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = product.productName.orEmpty(),
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = ChasquiColors.TextPrimary,
                                            maxLines = 2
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
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        HomeActivity.getInstance()?.titleChange()
        HomeActivity.getInstance()?.setFrameMargin(60)
        if (SessionManager.iscart) {
            SessionManager.iscart = false
            HomeActivity.getInstance()?.callFragment(CardFragment())
        }
    }
}
