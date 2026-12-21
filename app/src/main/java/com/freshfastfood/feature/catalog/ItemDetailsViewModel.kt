package com.freshfastfood.feature.catalog

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.freshfastfood.core.result.AppResult
import com.freshfastfood.model.Price
import com.freshfastfood.model.ProductItem
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ItemDetailsUiState(
    val selectedPriceIndex: Int = 0,
    val selectedQuantity: Int = 0,
    val totalCartCount: Int = 0,
    val relatedProducts: List<ProductItem> = emptyList(),
    val isLoadingRelated: Boolean = false
)

class ItemDetailsViewModel(
    private val repository: CustomerCatalogRepository = RemoteCustomerCatalogRepository(),
    private val dispatcher: CoroutineDispatcher = Dispatchers.Main.immediate
) : ViewModel() {

    private val _uiState = MutableStateFlow(ItemDetailsUiState())
    val uiState: StateFlow<ItemDetailsUiState> = _uiState.asStateFlow()

    fun selectPriceIndex(index: Int, currentQtyInCart: Int) {
        _uiState.update { it.copy(selectedPriceIndex = index, selectedQuantity = currentQtyInCart.coerceAtLeast(0)) }
    }

    fun updateCounts(itemQty: Int, totalCart: Int) {
        _uiState.update {
            it.copy(
                selectedQuantity = itemQty.coerceAtLeast(0),
                totalCartCount = totalCart.coerceAtLeast(0)
            )
        }
    }

    fun loadRelated(productId: String, catId: String, subcatId: String) {
        if (productId.isBlank()) return
        _uiState.update { it.copy(isLoadingRelated = true) }
        viewModelScope.launch(dispatcher) {
            when (val res = repository.getRelatedProducts(productId, catId, subcatId)) {
                is AppResult.Success -> _uiState.update {
                    it.copy(isLoadingRelated = false, relatedProducts = res.data)
                }
                is AppResult.Error -> _uiState.update { it.copy(isLoadingRelated = false) }
            }
        }
    }

    companion object {
        fun computeDiscountedPrice(price: Price, discountPercent: Int): Double {
            val base = price.productPrice?.trim()?.replace(",", "")?.toDoubleOrNull() ?: 0.0
            if (discountPercent <= 0) return base
            return base - ((base / 100.0) * discountPercent)
        }
    }
}
