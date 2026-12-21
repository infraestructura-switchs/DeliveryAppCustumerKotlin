package com.freshfastfood.feature.notifications

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.freshfastfood.core.result.AppResult
import com.freshfastfood.core.result.ErrorKind
import com.freshfastfood.model.Noti
import com.freshfastfood.model.ReadNoti
import com.freshfastfood.model.ResNoti
import com.freshfastfood.retrofit.APIClient
import com.freshfastfood.retrofit.ApiErrorMapper
import com.google.gson.Gson
import com.google.gson.JsonObject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.IOException
import java.net.SocketTimeoutException

interface CustomerNotificationsRepository {
    suspend fun fetchNotifications(uid: String): AppResult<List<Noti>>
    suspend fun markAsRead(uid: String, nid: String): AppResult<Int>
}

class RemoteCustomerNotificationsRepository(
    private val gson: Gson = Gson()
) : CustomerNotificationsRepository {

    override suspend fun fetchNotifications(uid: String): AppResult<List<Noti>> =
        withContext(Dispatchers.IO) {
            try {
                val body = JsonObject().apply { addProperty("uid", uid) }
                val response = APIClient.getInterface().getNoti(body).execute()
                val raw = response.body()
                    ?: return@withContext AppResult.Error("El servidor respondió ${response.code()} sin datos.", ErrorKind.SERVER, response.code())
                val resNoti = gson.fromJson(raw, ResNoti::class.java)
                if (resNoti != null && "true".equals(resNoti.result, ignoreCase = true)) {
                    AppResult.Success(resNoti.data.orEmpty())
                } else {
                    AppResult.Success(emptyList())
                }
            } catch (t: Throwable) {
                val kind = when (t) {
                    is SocketTimeoutException -> ErrorKind.TIMEOUT
                    is IOException -> ErrorKind.NETWORK
                    else -> ErrorKind.UNKNOWN
                }
                AppResult.Error(ApiErrorMapper.mapFailure(t), kind)
            }
        }

    override suspend fun markAsRead(uid: String, nid: String): AppResult<Int> =
        withContext(Dispatchers.IO) {
            try {
                val body = JsonObject().apply {
                    addProperty("uid", uid)
                    addProperty("nid", nid)
                }
                val response = APIClient.getInterface().readNoti(body).execute()
                val raw = response.body()
                    ?: return@withContext AppResult.Error("Sin respuesta del servidor.", ErrorKind.SERVER, response.code())
                val parsed = gson.fromJson(raw, ReadNoti::class.java)
                AppResult.Success(parsed?.remainNotification ?: 0)
            } catch (t: Throwable) {
                AppResult.Error(ApiErrorMapper.mapFailure(t), ErrorKind.NETWORK)
            }
        }
}

data class NotificationsUiState(
    val isLoading: Boolean = false,
    val items: List<Noti> = emptyList(),
    val errorMessage: String? = null
)

class CustomerNotificationsViewModel(
    private val repository: CustomerNotificationsRepository = RemoteCustomerNotificationsRepository()
) : ViewModel() {
    private val _uiState = MutableStateFlow(NotificationsUiState())
    val uiState: StateFlow<NotificationsUiState> = _uiState.asStateFlow()

    fun load(uid: String) {
        if (_uiState.value.isLoading) return
        _uiState.update { it.copy(isLoading = true, errorMessage = null) }
        viewModelScope.launch {
            when (val res = repository.fetchNotifications(uid)) {
                is AppResult.Success -> _uiState.update {
                    it.copy(isLoading = false, items = res.data)
                }
                is AppResult.Error -> _uiState.update {
                    it.copy(isLoading = false, errorMessage = res.message)
                }
            }
        }
    }

    fun markLocalRead(id: String?) {
        if (id.isNullOrBlank()) return
        _uiState.update { state ->
            state.items.forEach { if (it.id == id) it.setiSread(1) }
            state.copy(items = state.items.toList())
        }
    }
}
