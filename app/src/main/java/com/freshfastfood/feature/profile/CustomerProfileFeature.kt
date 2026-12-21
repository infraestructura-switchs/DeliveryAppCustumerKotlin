package com.freshfastfood.feature.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.freshfastfood.core.result.AppResult
import com.freshfastfood.core.result.ErrorKind
import com.freshfastfood.model.Address
import com.freshfastfood.model.Area
import com.freshfastfood.model.AreaD
import com.freshfastfood.model.CCode
import com.freshfastfood.model.Contry
import com.freshfastfood.model.IdDocument
import com.freshfastfood.model.LoginUser
import com.freshfastfood.model.User
import com.freshfastfood.retrofit.APIClient
import com.freshfastfood.retrofit.ApiErrorMapper
import com.google.gson.Gson
import com.google.gson.JsonObject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException
import java.net.SocketTimeoutException
import java.util.regex.Pattern

data class CustomerProfileUpdateRequest(
    val uid: String,
    val name: String,
    val email: String,
    val mobile: String,
    val ccode: String,
    val password: String,
    val imei: String,
    val idDocId: String,
    val idNumber: String
)

interface CustomerProfileRepository {
    suspend fun fetchCountryCodes(): AppResult<List<CCode>>
    suspend fun fetchProfile(uid: String, userId: String?): AppResult<LoginUser>
    suspend fun updateProfile(req: CustomerProfileUpdateRequest): AppResult<LoginUser>
    suspend fun fetchActiveAreas(): AppResult<List<AreaD>>
    suspend fun sendFeedback(uid: String, msg: String, rate: String): AppResult<String>
    suspend fun sendOrderRating(uid: String, oid: String, msg: String, rate: Int): AppResult<String>
}

class RemoteCustomerProfileRepository(
    private val gson: Gson = Gson()
) : CustomerProfileRepository {

    override suspend fun fetchCountryCodes(): AppResult<List<CCode>> = withContext(Dispatchers.IO) {
        try {
            val response = APIClient.getInterface().getCode(JsonObject()).execute()
            val raw = response.body() ?: return@withContext AppResult.Success(emptyList())
            val parsed = gson.fromJson(raw, Contry::class.java)
            val active = parsed?.data.orEmpty().filter { "1".equals(it.status, ignoreCase = true) }
            AppResult.Success(active)
        } catch (t: Throwable) {
            AppResult.Error(ApiErrorMapper.mapFailure(t), ErrorKind.NETWORK)
        }
    }

    override suspend fun fetchProfile(uid: String, userId: String?): AppResult<LoginUser> = withContext(Dispatchers.IO) {
        try {
            val body = JsonObject().apply {
                addProperty("uid", uid)
                addProperty("get", "1")
                if (User.isRealId(userId)) {
                    addProperty("user_id", userId!!.trim())
                }
            }
            val response = APIClient.getInterface().updateProfile(body).execute()
            val raw = response.body() ?: return@withContext AppResult.Error("Sin respuesta del servidor.", ErrorKind.SERVER, response.code())
            val parsed = gson.fromJson(raw, LoginUser::class.java)
            if (parsed != null && "true".equals(parsed.result, ignoreCase = true)) {
                AppResult.Success(parsed)
            } else {
                AppResult.Error(parsed?.responseMsg ?: "No se pudo cargar el perfil.", ErrorKind.SERVER, response.code())
            }
        } catch (t: Throwable) {
            val kind = if (t is SocketTimeoutException) ErrorKind.TIMEOUT else ErrorKind.NETWORK
            AppResult.Error(ApiErrorMapper.mapFailure(t), kind)
        }
    }

    override suspend fun updateProfile(req: CustomerProfileUpdateRequest): AppResult<LoginUser> = withContext(Dispatchers.IO) {
        try {
            val body = JsonObject().apply {
                addProperty("uid", req.uid)
                addProperty("name", req.name.trim())
                addProperty("email", req.email.trim())
                addProperty("mobile", req.mobile.trim())
                addProperty("ccode", req.ccode.trim())
                addProperty("password", req.password)
                addProperty("imei", req.imei)
                if (req.idDocId.isNotBlank()) {
                    addProperty("identification_document_id", req.idDocId)
                }
                addProperty("identification_number", req.idNumber.trim())
            }
            val response = APIClient.getInterface().updateProfile(body).execute()
            val raw = response.body() ?: return@withContext AppResult.Error("Sin respuesta del servidor.", ErrorKind.SERVER, response.code())
            val parsed = gson.fromJson(raw, LoginUser::class.java)
            if (parsed != null && "true".equals(parsed.result, ignoreCase = true)) {
                AppResult.Success(parsed)
            } else {
                AppResult.Error(parsed?.responseMsg ?: "No se pudo actualizar el perfil.", ErrorKind.SERVER, response.code())
            }
        } catch (t: Throwable) {
            val kind = if (t is SocketTimeoutException) ErrorKind.TIMEOUT else ErrorKind.NETWORK
            AppResult.Error(ApiErrorMapper.mapFailure(t), kind)
        }
    }

    override suspend fun fetchActiveAreas(): AppResult<List<AreaD>> = withContext(Dispatchers.IO) {
        try {
            val response = APIClient.getInterface().getArea(JsonObject()).execute()
            val raw = response.body() ?: return@withContext AppResult.Error("Sin respuesta del servidor.", ErrorKind.SERVER, response.code())
            val parsed = gson.fromJson(raw, Area::class.java)
            val list = parsed?.data.orEmpty().filter { "1".equals(it.status, ignoreCase = true) }
            AppResult.Success(list)
        } catch (t: Throwable) {
            AppResult.Error(ApiErrorMapper.mapFailure(t), if (t is IOException) ErrorKind.NETWORK else ErrorKind.UNKNOWN)
        }
    }

    override suspend fun sendFeedback(uid: String, msg: String, rate: String): AppResult<String> = withContext(Dispatchers.IO) {
        try {
            val body = JsonObject().apply {
                addProperty("msg", msg.trim())
                addProperty("rate", rate)
                addProperty("uid", uid)
            }
            val response = APIClient.getInterface().sendFeed(body).execute()
            val raw = response.body() ?: return@withContext AppResult.Error("Sin respuesta del servidor.", ErrorKind.SERVER, response.code())
            val ok = raw.get("Result")?.asString?.equals("true", ignoreCase = true) == true
            val message = raw.get("ResponseMsg")?.asString.orEmpty()
            if (ok) AppResult.Success(message.ifBlank { "Gracias por tus comentarios." })
            else AppResult.Error(message.ifBlank { "No se pudo enviar tu comentario." }, ErrorKind.SERVER, response.code())
        } catch (t: Throwable) {
            AppResult.Error(ApiErrorMapper.mapFailure(t), ErrorKind.NETWORK)
        }
    }

    override suspend fun sendOrderRating(uid: String, oid: String, msg: String, rate: Int): AppResult<String> = withContext(Dispatchers.IO) {
        try {
            val body = JsonObject().apply {
                addProperty("msg", msg.trim())
                addProperty("rate", rate.toString())
                addProperty("uid", uid)
                addProperty("oid", oid)
            }
            val response = APIClient.getInterface().rates(body).execute()
            val raw = response.body() ?: return@withContext AppResult.Error("Sin respuesta del servidor.", ErrorKind.SERVER, response.code())
            val ok = raw.get("Result")?.asString?.equals("true", ignoreCase = true) == true
            val message = raw.get("ResponseMsg")?.asString.orEmpty()
            if (ok) AppResult.Success(message.ifBlank { "Calificación registrada." })
            else AppResult.Error(message.ifBlank { "No se pudo registrar la calificación." }, ErrorKind.SERVER, response.code())
        } catch (t: Throwable) {
            AppResult.Error(ApiErrorMapper.mapFailure(t), ErrorKind.NETWORK)
        }
    }
}

data class CustomerProfileUiState(
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val name: String = "",
    val email: String = "",
    val mobile: String = "",
    val password: String = "",
    val idNumber: String = "",
    val wallet: String = "0",
    val isActive: Boolean = true,
    val memberSince: String = "",
    val countryCodes: List<CCode> = emptyList(),
    val selectedCcode: String = "+57",
    val idDocs: List<IdDocument> = emptyList(),
    val selectedDocId: String = "",
    val addresses: List<Address> = emptyList(),
    val fieldError: String? = null,
    val errorMessage: String? = null,
    val savedUser: User? = null,
    val successMessage: String? = null
)

class CustomerProfileViewModel(
    private val repository: CustomerProfileRepository = RemoteCustomerProfileRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(CustomerProfileUiState())
    val uiState: StateFlow<CustomerProfileUiState> = _uiState.asStateFlow()

    private var loaded = false

    fun initialize(user: User, uid: String) {
        if (loaded) return
        loaded = true
        applyUser(user, emptyList(), emptyList())
        _uiState.update { it.copy(isLoading = true) }
        viewModelScope.launch {
            val codes = (repository.fetchCountryCodes() as? AppResult.Success)?.data.orEmpty()
            _uiState.update { state ->
                val chosen = codes.firstOrNull { it.ccode.equals(state.selectedCcode, ignoreCase = true) }?.ccode
                    ?: codes.firstOrNull()?.ccode
                    ?: state.selectedCcode
                state.copy(countryCodes = codes, selectedCcode = chosen)
            }
            when (val res = repository.fetchProfile(uid, user.userId)) {
                is AppResult.Success -> {
                    val u = res.data.user
                    if (u != null) {
                        applyUser(u, res.data.idDocs.orEmpty(), res.data.addresses.orEmpty())
                    }
                    _uiState.update { it.copy(isLoading = false) }
                }
                is AppResult.Error -> _uiState.update {
                    it.copy(isLoading = false, errorMessage = res.message)
                }
            }
        }
    }

    private fun applyUser(user: User, docs: List<IdDocument>, addresses: List<Address>) {
        _uiState.update { current ->
            val effectiveDocs = if (docs.isNotEmpty()) docs else current.idDocs
            val chosenDoc = effectiveDocs.firstOrNull { it.id == user.identificationDocumentId }?.id
                ?: effectiveDocs.firstOrNull()?.id.orEmpty()
            current.copy(
                name = safe(user.name),
                email = safe(user.email),
                mobile = safe(user.mobile),
                password = "",
                idNumber = safe(user.identificationNumber),
                wallet = safe(user.wallet).ifBlank { "0" },
                isActive = isActiveStatus(user.status),
                memberSince = formatMemberSince(user.rdate),
                selectedCcode = safe(user.ccode).ifBlank { current.selectedCcode },
                idDocs = effectiveDocs,
                selectedDocId = chosenDoc,
                addresses = if (addresses.isNotEmpty()) addresses else current.addresses
            )
        }
    }

    fun updateField(transform: (CustomerProfileUiState) -> CustomerProfileUiState) {
        _uiState.update { transform(it).copy(fieldError = null, errorMessage = null) }
    }

    fun validate(): String? {
        val s = _uiState.value
        if (s.name.trim().isEmpty()) return "Ingresa tu nombre."
        if (s.email.trim().isEmpty() || !isEmailValid(s.email)) return "Ingresa un correo electrónico válido."
        if (s.mobile.trim().isEmpty()) return "Ingresa un número de celular válido."
        if (s.idDocs.isNotEmpty() && s.idNumber.trim().isEmpty()) return "Ingresa tu número de identificación."
        return null
    }

    fun saveDirect(uid: String, imei: String) {
        val s = _uiState.value
        if (s.isSaving) return
        val err = validate()
        if (err != null) {
            _uiState.update { it.copy(fieldError = err) }
            return
        }
        _uiState.update { it.copy(isSaving = true, fieldError = null, errorMessage = null) }
        viewModelScope.launch {
            val req = CustomerProfileUpdateRequest(
                uid = uid,
                name = s.name,
                email = s.email,
                mobile = s.mobile,
                ccode = s.selectedCcode,
                password = s.password,
                imei = imei,
                idDocId = s.selectedDocId,
                idNumber = s.idNumber
            )
            when (val res = repository.updateProfile(req)) {
                is AppResult.Success -> {
                    val saved = res.data.user
                    saved?.password = ""
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            savedUser = saved,
                            successMessage = res.data.responseMsg ?: "Perfil actualizado."
                        )
                    }
                }
                is AppResult.Error -> _uiState.update {
                    it.copy(isSaving = false, errorMessage = res.message)
                }
            }
        }
    }

    companion object {
        private val EMAIL_PATTERN = Pattern.compile("^[\\w.-]+@([\\w-]+\\.)+[A-Z]{2,4}$", Pattern.CASE_INSENSITIVE)

        fun isEmailValid(email: String): Boolean = EMAIL_PATTERN.matcher(email.trim()).matches()

        fun safe(value: String?): String =
            if (value == null || value.trim().equals("null", ignoreCase = true)) "" else value

        fun isActiveStatus(status: String?): Boolean {
            if (status.isNullOrBlank() || status.trim().equals("null", ignoreCase = true)) return true
            val t = status.trim()
            return t == "1" || t.equals("true", true) || t.equals("active", true) || t.equals("activo", true)
        }

        fun formatMemberSince(rdate: String?): String {
            val t = rdate?.trim().orEmpty()
            if (t.isEmpty() || t.equals("null", true) || t.startsWith("0000-00-00")) return ""
            return if (t.length >= 10 && t[4] == '-') t.substring(0, 10) else t
        }
    }
}
