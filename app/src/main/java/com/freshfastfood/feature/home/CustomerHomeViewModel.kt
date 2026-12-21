package com.freshfastfood.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.freshfastfood.core.result.AppResult
import com.freshfastfood.core.result.ErrorKind
import com.freshfastfood.model.BannerItem
import com.freshfastfood.model.CatItem
import com.freshfastfood.model.DynamicData
import com.freshfastfood.model.Home
import com.freshfastfood.model.ProductItem
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CustomerHomeUiState(
    val userName: String = "Invitado",
    val userEmail: String = "",
    val userMobile: String = "",
    val isLoggedIn: Boolean = false,
    val walletRaw: String = "0",
    val currencySymbol: String = "$",
    val title: String = "CHASQUI Clientes",
    val searchQuery: String = "",
    val showSearchBar: Boolean = true,
    val showActionBar: Boolean = true,
    val showNotificationsIcon: Boolean = true,
    val showCartIcon: Boolean = true,
    val cartCount: Int = 0,
    val unreadNotifications: Int = 0,
    val isShowingSubFragment: Boolean = false,
    val isMaintenanceMode: Boolean = false,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val banners: List<BannerItem> = emptyList(),
    val categories: List<CatItem> = emptyList(),
    val products: List<ProductItem> = emptyList(),
    val dynamicSections: List<DynamicData> = emptyList(),
    val sessionExpired: Boolean = false
)

class CustomerHomeViewModel(
    private val repository: CustomerHomeRepository = RemoteCustomerHomeRepository(),
    private val dispatcher: CoroutineDispatcher = Dispatchers.Main.immediate
) : ViewModel() {

    private val _uiState = MutableStateFlow(CustomerHomeUiState())
    val uiState: StateFlow<CustomerHomeUiState> = _uiState.asStateFlow()

    fun syncUserHeader(
        name: String,
        email: String,
        mobile: String,
        isLoggedIn: Boolean,
        currency: String,
        greetingTitle: String
    ) {
        _uiState.update {
            it.copy(
                userName = name.ifBlank { "Invitado" },
                userEmail = email,
                userMobile = mobile,
                isLoggedIn = isLoggedIn,
                currencySymbol = currency.ifBlank { "$" },
                title = if (it.isShowingSubFragment) it.title else greetingTitle
            )
        }
    }

    fun loadHome(uid: String, onHomeLoaded: ((Home) -> Unit)? = null) {
        if (_uiState.value.isLoading) return
        _uiState.update { it.copy(isLoading = true, errorMessage = null) }
        viewModelScope.launch(dispatcher) {
            when (val res = repository.getHome(uid)) {
                is AppResult.Success -> {
                    val home = res.data
                    val data = home.resultHome
                    if (data == null) {
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                errorMessage = home.getmResponseMsg()?.takeIf { m -> m.isNotBlank() }
                                    ?: "No se pudo cargar el catálogo."
                            )
                        }
                        return@launch
                    }
                    val maintenance = data.mainData?.maintaince == 1
                    val currency = data.mainData?.currency?.takeIf { it.isNotBlank() }
                        ?: home.currency?.takeIf { it.isNotBlank() }
                        ?: _uiState.value.currencySymbol
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = null,
                            isMaintenanceMode = maintenance,
                            showActionBar = !maintenance,
                            currencySymbol = currency,
                            unreadNotifications = data.remainNotification,
                            walletRaw = data.wallet?.toString() ?: it.walletRaw,
                            banners = data.bannerItems.orEmpty(),
                            categories = data.catItems.orEmpty(),
                            products = data.productItems.orEmpty(),
                            dynamicSections = data.dynamicData.orEmpty()
                        )
                    }
                    onHomeLoaded?.invoke(home)
                }
                is AppResult.Error -> {
                    val expired = _uiState.value.isLoggedIn &&
                        (res.kind == ErrorKind.UNAUTHORIZED || res.httpCode == 401)
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = if (expired) "Tu sesión expiró o fue revocada. Inicia sesión nuevamente." else res.message,
                            sessionExpired = it.sessionExpired || expired
                        )
                    }
                }
            }
        }
    }

    fun onSearchQueryChange(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun updateCartCount(count: Int) {
        _uiState.update { it.copy(cartCount = count.coerceAtLeast(0)) }
    }

    fun updateNotificationCount(count: Int) {
        _uiState.update { it.copy(unreadNotifications = count.coerceAtLeast(0)) }
    }

    fun setWallet(wallet: String) {
        _uiState.update { it.copy(walletRaw = wallet) }
    }

    fun setTitle(title: String) {
        _uiState.update { it.copy(title = title) }
    }

    fun setSearchVisible(visible: Boolean) {
        _uiState.update { it.copy(showSearchBar = visible) }
    }

    fun setActionBarVisible(visible: Boolean) {
        _uiState.update { it.copy(showActionBar = visible) }
    }

    fun setIconsVisibility(showNoti: Boolean, showCart: Boolean) {
        _uiState.update { it.copy(showNotificationsIcon = showNoti, showCartIcon = showCart) }
    }

    fun setShowingSubFragment(showing: Boolean) {
        _uiState.update { it.copy(isShowingSubFragment = showing) }
    }
}
