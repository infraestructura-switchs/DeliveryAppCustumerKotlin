package com.freshfastfood.feature.checkout

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.freshfastfood.core.result.AppResult
import com.freshfastfood.model.Address
import com.freshfastfood.model.AddressCity
import com.freshfastfood.model.AreaD
import com.freshfastfood.model.Couponlist
import com.freshfastfood.utils.AddressTypes
import com.google.gson.JsonObject
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Pure domain validator for Cart & Checkout business rules (Bloque 10).
 * Final purchase totals are always validated authoritatively by the backend.
 */
object CustomerCheckoutValidator {
    data class CheckoutValidationResult(val valid: Boolean, val errorMessage: String? = null)

    fun validateBeforeSubmit(
        cartItemCount: Int,
        hasOutOfStockItem: Boolean,
        subtotal: Double,
        minOrderAmount: Int,
        hasSelectedAddress: Boolean,
        hasPaymentMethod: Boolean,
        isSubmitting: Boolean
    ): CheckoutValidationResult {
        if (isSubmitting) return CheckoutValidationResult(false, "Pedido en proceso, evita envíos duplicados.")
        if (cartItemCount <= 0) return CheckoutValidationResult(false, "Tu carrito está vacío.")
        if (hasOutOfStockItem) return CheckoutValidationResult(false, "Uno o más productos están agotados.")
        if (!hasSelectedAddress) return CheckoutValidationResult(false, "Selecciona una dirección de entrega.")
        if (!hasPaymentMethod) return CheckoutValidationResult(false, "Selecciona un método de pago.")
        if (minOrderAmount > 0 && subtotal < minOrderAmount) {
            return CheckoutValidationResult(false, "El pedido mínimo es de $$minOrderAmount.")
        }
        return CheckoutValidationResult(true)
    }
}

data class AddressFormUiState(
    val addressId: String = "0",
    val name: String = "",
    val houseNo: String = "",
    val society: String = "",
    val landmark: String = "",
    val pincode: String = "",
    val selectedTypeKey: String = AddressTypes.HOME,
    val cities: List<AddressCity> = emptyList(),
    val selectedCityId: String = "",
    val allAreas: List<AreaD> = emptyList(),
    val filteredAreas: List<AreaD> = emptyList(),
    val selectedAreaName: String = "",
    val isLoading: Boolean = false,
    val bannerError: String? = null,
    val savedAddress: Address? = null,
    val savedMessage: String? = null
)

class AddressFormViewModel(
    private val repository: CustomerCheckoutRepository = RemoteCustomerCheckoutRepository(),
    private val dispatcher: CoroutineDispatcher = Dispatchers.Main.immediate
) : ViewModel() {

    private val _uiState = MutableStateFlow(AddressFormUiState())
    val uiState: StateFlow<AddressFormUiState> = _uiState.asStateFlow()

    fun init(existing: Address?) {
        if (existing != null) {
            _uiState.update {
                it.copy(
                    addressId = existing.id.orEmpty().ifBlank { "0" },
                    name = existing.name.orEmpty(),
                    houseNo = existing.hno.orEmpty(),
                    society = existing.society.orEmpty(),
                    landmark = existing.landmark.orEmpty(),
                    pincode = existing.pincode.orEmpty(),
                    selectedTypeKey = AddressTypes.normalize(existing.type),
                    selectedCityId = existing.cityId.orEmpty(),
                    selectedAreaName = existing.area.orEmpty()
                )
            }
        }
        loadCoverageAreas()
    }

    private fun loadCoverageAreas() {
        viewModelScope.launch(dispatcher) {
            when (val res = repository.getAreas()) {
                is AppResult.Success -> {
                    val cities = res.data.cities.orEmpty()
                    val areas = res.data.data.orEmpty()
                    val cityId = _uiState.value.selectedCityId.takeIf { id -> cities.any { it.cityId == id } }
                        ?: cities.firstOrNull()?.cityId.orEmpty()
                    val filtered = filterAreas(areas, cityId)
                    val areaName = _uiState.value.selectedAreaName.takeIf { n -> filtered.any { it.name == n } }
                        ?: filtered.firstOrNull()?.name.orEmpty()
                    _uiState.update {
                        it.copy(
                            cities = cities,
                            selectedCityId = cityId,
                            allAreas = areas,
                            filteredAreas = filtered,
                            selectedAreaName = areaName
                        )
                    }
                }
                is AppResult.Error -> Unit
            }
        }
    }

    private fun filterAreas(areas: List<AreaD>, cityId: String): List<AreaD> {
        if (cityId.isBlank()) return areas
        val byCity = areas.filter { it.cityId == cityId }
        return if (byCity.isNotEmpty()) byCity else areas
    }

    fun onNameChange(v: String) = _uiState.update { it.copy(name = v, bannerError = null) }
    fun onHouseNoChange(v: String) = _uiState.update { it.copy(houseNo = v, bannerError = null) }
    fun onSocietyChange(v: String) = _uiState.update { it.copy(society = v, bannerError = null) }
    fun onLandmarkChange(v: String) = _uiState.update { it.copy(landmark = v, bannerError = null) }
    fun onPincodeChange(v: String) = _uiState.update { it.copy(pincode = v, bannerError = null) }
    fun onTypeSelect(key: String) = _uiState.update { it.copy(selectedTypeKey = key) }
    fun onAreaSelect(name: String) = _uiState.update { it.copy(selectedAreaName = name) }

    fun onCitySelect(cityId: String) {
        _uiState.update { cur ->
            val filtered = filterAreas(cur.allAreas, cityId)
            cur.copy(
                selectedCityId = cityId,
                filteredAreas = filtered,
                selectedAreaName = filtered.firstOrNull()?.name.orEmpty()
            )
        }
    }

    fun submit(uid: String, mobile: String, imei: String) {
        val cur = _uiState.value
        if (cur.isLoading) return
        if (cur.name.trim().isEmpty()) {
            _uiState.update { it.copy(bannerError = "Ingresa el nombre de quien recibe.") }
            return
        }
        if (cur.houseNo.trim().isEmpty()) {
            _uiState.update { it.copy(bannerError = "Ingresa la dirección / número de casa o apartamento.") }
            return
        }
        if (cur.society.trim().isEmpty()) {
            _uiState.update { it.copy(bannerError = "Ingresa el barrio o conjunto.") }
            return
        }
        val areaToUse = cur.selectedAreaName.ifBlank {
            cur.cities.firstOrNull { it.cityId == cur.selectedCityId }?.cityName.orEmpty()
        }
        val body = JsonObject().apply {
            addProperty("uid", uid)
            addProperty("aid", cur.addressId)
            addProperty("name", cur.name.trim())
            addProperty("hno", cur.houseNo.trim())
            addProperty("society", cur.society.trim())
            addProperty("area", areaToUse)
            addProperty("city_id", cur.selectedCityId)
            addProperty("landmark", cur.landmark.trim())
            addProperty("pincode", cur.pincode.trim())
            addProperty("type", cur.selectedTypeKey)
            addProperty("mobile", mobile)
            addProperty("imei", imei)
        }
        _uiState.update { it.copy(isLoading = true, bannerError = null) }
        viewModelScope.launch(dispatcher) {
            when (val res = repository.saveAddress(body)) {
                is AppResult.Success -> {
                    if ("true".equals(res.data.result, ignoreCase = true)) {
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                savedAddress = res.data.address,
                                savedMessage = res.data.responseMsg ?: "Dirección guardada."
                            )
                        }
                    } else {
                        _uiState.update {
                            it.copy(isLoading = false, bannerError = res.data.responseMsg ?: "No se pudo guardar la dirección.")
                        }
                    }
                }
                is AppResult.Error -> _uiState.update { it.copy(isLoading = false, bannerError = res.message) }
            }
        }
    }
}

data class CouponUiState(
    val coupons: List<Couponlist> = emptyList(),
    val isLoading: Boolean = false,
    val bannerError: String? = null,
    val appliedCoupon: Triple<Int, Int, String>? = null
)

class CouponViewModel(
    private val repository: CustomerCheckoutRepository = RemoteCustomerCheckoutRepository(),
    private val dispatcher: CoroutineDispatcher = Dispatchers.Main.immediate
) : ViewModel() {

    private val _uiState = MutableStateFlow(CouponUiState())
    val uiState: StateFlow<CouponUiState> = _uiState.asStateFlow()

    fun loadCoupons() {
        if (_uiState.value.isLoading) return
        _uiState.update { it.copy(isLoading = true, bannerError = null) }
        viewModelScope.launch(dispatcher) {
            when (val res = repository.getCoupons()) {
                is AppResult.Success -> _uiState.update { it.copy(isLoading = false, coupons = res.data) }
                is AppResult.Error -> _uiState.update { it.copy(isLoading = false, bannerError = res.message) }
            }
        }
    }

    fun applyCoupon(uid: String, coupon: Couponlist, orderAmount: Int, notAppliedError: String) {
        if (_uiState.value.isLoading) return
        if (coupon.minAmt >= orderAmount) {
            _uiState.update { it.copy(bannerError = notAppliedError) }
            return
        }
        val cid = coupon.id.orEmpty()
        val valueInt = coupon.cValue?.toIntOrNull() ?: 0
        val idInt = cid.toIntOrNull() ?: 0
        _uiState.update { it.copy(isLoading = true, bannerError = null) }
        viewModelScope.launch(dispatcher) {
            when (val res = repository.checkCoupon(uid, cid)) {
                is AppResult.Success -> {
                    if ("true".equals(res.data.result, ignoreCase = true)) {
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                appliedCoupon = Triple(valueInt, idInt, res.data.responseMsg ?: "Cupón aplicado.")
                            )
                        }
                    } else {
                        _uiState.update {
                            it.copy(isLoading = false, bannerError = res.data.responseMsg ?: notAppliedError)
                        }
                    }
                }
                is AppResult.Error -> _uiState.update { it.copy(isLoading = false, bannerError = res.message) }
            }
        }
    }
}
