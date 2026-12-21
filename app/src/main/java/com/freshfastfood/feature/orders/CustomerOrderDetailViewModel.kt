package com.freshfastfood.feature.orders

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.freshfastfood.core.result.AppResult
import com.freshfastfood.model.MyOrder
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CustomerOrderDetailUiState(
    val order: MyOrder? = null,
    val isLoading: Boolean = false,
    val isCancelling: Boolean = false,
    val errorMessage: String? = null,
    val cancelledMessage: String? = null
)

class CustomerOrderDetailViewModel(
    private val repository: CustomerOrderRepository = RemoteCustomerOrderRepository(),
    private val dispatcher: CoroutineDispatcher = Dispatchers.Main.immediate
) : ViewModel() {

    private val _uiState = MutableStateFlow(CustomerOrderDetailUiState())
    val uiState: StateFlow<CustomerOrderDetailUiState> = _uiState.asStateFlow()

    fun loadOrder(uid: String, orderId: String) {
        if (orderId.isBlank()) return
        _uiState.update { it.copy(isLoading = true, errorMessage = null) }
        viewModelScope.launch(dispatcher) {
            when (val res = repository.getOrderDetail(uid, orderId)) {
                is AppResult.Success -> {
                    val data = res.data
                    if ("true".equals(data.result, ignoreCase = true)) {
                        _uiState.update { it.copy(isLoading = false, order = data, errorMessage = null) }
                    } else {
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                errorMessage = data.responseMsg?.takeIf { m -> m.isNotBlank() }
                                    ?: "No se pudo cargar el detalle del pedido."
                            )
                        }
                    }
                }
                is AppResult.Error -> _uiState.update { it.copy(isLoading = false, errorMessage = res.message) }
            }
        }
    }

    fun cancelOrder(uid: String, orderId: String) {
        if (_uiState.value.isCancelling || orderId.isBlank()) return
        _uiState.update { it.copy(isCancelling = true, errorMessage = null) }
        viewModelScope.launch(dispatcher) {
            when (val res = repository.cancelOrder(uid, orderId)) {
                is AppResult.Success -> {
                    if ("true".equals(res.data.result, ignoreCase = true)) {
                        _uiState.update {
                            it.copy(
                                isCancelling = false,
                                cancelledMessage = res.data.responseMsg ?: "Pedido cancelado."
                            )
                        }
                    } else {
                        _uiState.update {
                            it.copy(
                                isCancelling = false,
                                errorMessage = res.data.responseMsg ?: "No se pudo cancelar el pedido."
                            )
                        }
                    }
                }
                is AppResult.Error -> _uiState.update { it.copy(isCancelling = false, errorMessage = res.message) }
            }
        }
    }
}
