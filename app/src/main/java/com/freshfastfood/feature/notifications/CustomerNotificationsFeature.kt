package com.freshfastfood.feature.notifications

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.freshfastfood.MyApplication
import com.freshfastfood.core.network.ApiEnvironment
import com.freshfastfood.core.network.NestJsClientMobileService
import com.freshfastfood.core.result.AppResult
import com.freshfastfood.core.result.ErrorKind
import com.freshfastfood.model.Noti
import com.freshfastfood.model.ReadNoti
import com.freshfastfood.model.ResNoti
import com.freshfastfood.retrofit.APIClient
import com.freshfastfood.retrofit.ApiErrorMapper
import com.freshfastfood.utils.SessionManager
import com.google.gson.Gson
import com.google.gson.JsonElement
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

    private fun nestService(): NestJsClientMobileService =
        NestJsClientMobileService.create(APIClient.baseUrl) {
            MyApplication.mContext?.let { SessionManager(it).getStringData(SessionManager.KEY_TOKEN) }
        }

    override suspend fun fetchNotifications(uid: String): AppResult<List<Noti>> =
        withContext(Dispatchers.IO) {
            if (ApiEnvironment.usesNestJs()) {
                return@withContext try {
                    val response = nestService().notifications().execute()
                    if (!response.isSuccessful) {
                        val isUnauth = response.code() == 401
                        AppResult.Error(
                            if (isUnauth) "Tu sesión expiró o fue revocada. Inicia sesión nuevamente."
                            else "No se pudieron cargar las notificaciones (código ${response.code()}).",
                            if (isUnauth) ErrorKind.UNAUTHORIZED else ErrorKind.SERVER,
                            response.code()
                        )
                    } else {
                        AppResult.Success(parseNestNotifications(response.body()))
                    }
                } catch (t: Throwable) {
                    mapThrowable(t)
                }
            }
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
                mapThrowable(t)
            }
        }

    override suspend fun markAsRead(uid: String, nid: String): AppResult<Int> =
        withContext(Dispatchers.IO) {
            if (ApiEnvironment.usesNestJs()) {
                return@withContext try {
                    val response = nestService().markNotificationRead(nid).execute()
                    if (!response.isSuccessful) {
                        val isUnauth = response.code() == 401
                        AppResult.Error(
                            if (isUnauth) "Tu sesión expiró o fue revocada. Inicia sesión nuevamente."
                            else "No se pudo marcar la notificación como leída (código ${response.code()}).",
                            if (isUnauth) ErrorKind.UNAUTHORIZED else ErrorKind.SERVER,
                            response.code()
                        )
                    } else {
                        val body = response.body()
                        val remaining = body?.get("unread_count")?.takeIf { !it.isJsonNull }?.asInt
                            ?: body?.get("remain_notification")?.takeIf { !it.isJsonNull }?.asInt
                            ?: 0
                        AppResult.Success(remaining)
                    }
                } catch (t: Throwable) {
                    mapThrowable(t)
                }
            }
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
                mapThrowable(t)
            }
        }

    private fun parseNestNotifications(raw: JsonElement?): List<Noti> {
        val arr = when {
            raw != null && raw.isJsonArray -> raw.asJsonArray
            raw != null && raw.isJsonObject -> raw.asJsonObject.getAsJsonArray("items")
                ?: raw.asJsonObject.getAsJsonArray("notifications")
                ?: raw.asJsonObject.getAsJsonArray("data")
            else -> null
        } ?: return emptyList()

        return buildList {
            for (i in 0 until arr.size()) {
                val obj = arr.get(i)?.takeIf { it.isJsonObject }?.asJsonObject ?: continue
                val normalized = JsonObject().apply {
                    addProperty("id", str(obj, "id"))
                    addProperty("title", str(obj, "title"))
                    addProperty("msg", str(obj, "msg").ifBlank { str(obj, "body").ifBlank { str(obj, "message") } })
                    addProperty("date", str(obj, "date").ifBlank { str(obj, "created_at") })
                    addProperty("img", str(obj, "img").ifBlank { str(obj, "image_url") })
                    val isReadInt = when {
                        obj.has("is_read") && !obj.get("is_read").isJsonNull -> {
                            val el = obj.get("is_read")
                            if (el.isJsonPrimitive && el.asJsonPrimitive.isBoolean) {
                                if (el.asBoolean) 1 else 0
                            } else {
                                el.asString.toIntOrNull() ?: 0
                            }
                        }
                        obj.has("IS_READ") && !obj.get("IS_READ").isJsonNull -> obj.get("IS_READ").asInt
                        else -> 0
                    }
                    addProperty("IS_READ", isReadInt)
                }
                gson.fromJson(normalized, Noti::class.java)?.let { add(it) }
            }
        }
    }

    private fun str(obj: JsonObject, key: String): String =
        if (obj.has(key) && !obj.get(key).isJsonNull) runCatching { obj.get(key).asString }.getOrDefault("") else ""

    private fun mapThrowable(t: Throwable): AppResult.Error {
        val kind = when (t) {
            is SocketTimeoutException -> ErrorKind.TIMEOUT
            is IOException -> ErrorKind.NETWORK
            else -> ErrorKind.UNKNOWN
        }
        return AppResult.Error(ApiErrorMapper.mapFailure(t), kind)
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
