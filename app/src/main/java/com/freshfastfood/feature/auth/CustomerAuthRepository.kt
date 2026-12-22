package com.freshfastfood.feature.auth

import com.freshfastfood.core.network.ApiEnvironment
import com.freshfastfood.core.network.NestJsClientMobileService
import com.freshfastfood.core.result.AppResult
import com.freshfastfood.core.result.ErrorKind
import com.freshfastfood.feature.integration.NestJsClientMappers
import com.freshfastfood.model.Contry
import com.freshfastfood.model.LoginUser
import com.freshfastfood.model.RestResponse
import com.freshfastfood.model.User
import com.freshfastfood.retrofit.APIClient
import com.freshfastfood.retrofit.ApiErrorMapper
import com.freshfastfood.utils.SessionManager
import com.google.gson.Gson
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.net.SocketTimeoutException

/**
 * Ephemeral in-memory holder for pending registration credentials during OTP verification.
 * Security (M03): avoids persisting plaintext passwords into SharedPreferences.
 */
object PendingRegistrationHolder {
    @Volatile
    var pendingName: String = ""
    @Volatile
    var pendingEmail: String = ""
    @Volatile
    var pendingMobile: String = ""
    @Volatile
    var pendingCcode: String = "+57"
    @Volatile
    var pendingPassword: String = ""

    fun set(name: String, email: String, mobile: String, ccode: String, password: String) {
        pendingName = name
        pendingEmail = email
        pendingMobile = mobile
        pendingCcode = ccode
        pendingPassword = password
    }

    fun clear() {
        pendingName = ""
        pendingEmail = ""
        pendingMobile = ""
        pendingCcode = "+57"
        pendingPassword = ""
    }
}

interface CustomerAuthRepository {
    suspend fun login(mobileOrEmail: String, password: String, imei: String): AppResult<LoginUser>
    suspend fun getCountryCodes(): AppResult<List<String>>
    suspend fun checkMobile(mobile: String, ccode: String): AppResult<RestResponse>
    suspend fun register(
        name: String,
        email: String,
        mobile: String,
        ccode: String,
        password: String,
        imei: String
    ): AppResult<RestResponse>
    suspend fun updateProfileAfterOtp(user: User, imei: String): AppResult<LoginUser>
    suspend fun resetPassword(phone: String, newPassword: String): AppResult<RestResponse>
}

class RemoteCustomerAuthRepository(
    private val gson: Gson = Gson()
) : CustomerAuthRepository {

    override suspend fun login(
        mobileOrEmail: String,
        password: String,
        imei: String
    ): AppResult<LoginUser> = withContext(Dispatchers.IO) {
        if (ApiEnvironment.current() == ApiEnvironment.INTEGRATED_LAB) {
            return@withContext loginIntegratedLab(mobileOrEmail, password)
        }
        try {
            val body = JsonObject().apply {
                addProperty("mobile", mobileOrEmail.trim())
                addProperty("password", password)
                addProperty("imei", imei)
            }
            val response = APIClient.getInterface().getLogin(body).execute()
            val rawJson = response.body() ?: response.errorBody()?.string()?.let { raw ->
                runCatching { JsonParser.parseString(raw).asJsonObject }.getOrNull()
            }
            if (rawJson == null) {
                return@withContext AppResult.Error(
                    message = "El servidor respondió ${response.code()} sin datos.",
                    kind = if (response.code() == 401) ErrorKind.UNAUTHORIZED else ErrorKind.SERVER,
                    httpCode = response.code()
                )
            }
            val parsed = gson.fromJson(rawJson, LoginUser::class.java)
                ?: return@withContext AppResult.Error(
                    message = "Respuesta inválida del servidor.",
                    kind = ErrorKind.SERVER,
                    httpCode = response.code()
                )
            AppResult.Success(parsed)
        } catch (t: Throwable) {
            mapThrowable(t)
        }
    }

    private fun loginIntegratedLab(mobileOrEmail: String, password: String): AppResult<LoginUser> {
        return try {
            var token: String? = null
            val api = NestJsClientMobileService.create(APIClient.baseUrl) { token }
            val loginResp = api.login(JsonObject().apply {
                addProperty("mobile", mobileOrEmail.trim())
                addProperty("password", password)
            }).execute()
            val body = loginResp.body()
            if (!loginResp.isSuccessful || body == null) {
                return AppResult.Error(
                    message = if (loginResp.code() == 401) "Credenciales inválidas." else "Error ${loginResp.code()} al iniciar sesión.",
                    kind = if (loginResp.code() == 401) ErrorKind.UNAUTHORIZED else ErrorKind.SERVER,
                    httpCode = loginResp.code()
                )
            }
            token = body.get("token")?.asString
            if (token.isNullOrBlank()) {
                return AppResult.Error("El servidor no retornó token de sesión.", ErrorKind.SERVER, loginResp.code())
            }
            val profile = api.profile().execute().body() ?: JsonObject()
            val walletBal = api.wallet().execute().body()?.get("balance")?.asString ?: "0"
            val user = NestJsClientMappers.mapProfileToUser(profile, walletBal)
            val loginUser = LoginUser().apply {
                result = "true"
                responseCode = "200"
                responseMsg = "Inicio de sesión exitoso (INTEGRATED_LAB)"
                setToken(token)
                setUser(user)
            }
            AppResult.Success(loginUser)
        } catch (t: Throwable) {
            mapThrowable(t)
        }
    }

    override suspend fun getCountryCodes(): AppResult<List<String>> = withContext(Dispatchers.IO) {
        if (ApiEnvironment.usesNestJs()) {
            return@withContext AppResult.Success(listOf("+57"))
        }
        try {
            val response = APIClient.getInterface().getCode(JsonObject()).execute()
            val rawJson = response.body() ?: return@withContext AppResult.Success(listOf("+57"))
            val parsed = gson.fromJson(rawJson, Contry::class.java)
            val active = parsed?.data
                ?.filter { it.status.equals("1", ignoreCase = true) && !it.ccode.isNullOrBlank() }
                ?.map { it.ccode.trim() }
                .orEmpty()
            AppResult.Success(if (active.isNotEmpty()) active else listOf("+57"))
        } catch (t: Throwable) {
            mapThrowable(t)
        }
    }

    override suspend fun checkMobile(mobile: String, ccode: String): AppResult<RestResponse> =
        withContext(Dispatchers.IO) {
            if (ApiEnvironment.usesNestJs()) {
                return@withContext try {
                    val api = NestJsClientMobileService.create(APIClient.baseUrl) { null }
                    val resp = api.recoveryRequest(JsonObject().apply {
                        addProperty("mobile", mobile.trim())
                        addProperty("ccode", ccode.trim())
                    }).execute()
                    val raw = resp.body() ?: resp.errorBody()?.string()?.let {
                        runCatching { JsonParser.parseString(it).asJsonObject }.getOrNull()
                    }
                    if (!resp.isSuccessful) {
                        val msg = raw?.get("message")?.takeIf { !it.isJsonNull }?.asString
                            ?: "No se pudo iniciar la recuperación (código ${resp.code()})."
                        return@withContext AppResult.Error(msg, ErrorKind.SERVER, resp.code())
                    }
                    val mapped = JsonObject().apply {
                        addProperty("Result", "true")
                        addProperty("ResponseCode", "200")
                        addProperty("ResponseMsg", raw?.get("message")?.takeIf { !it.isJsonNull }?.asString ?: "Código de recuperación enviado.")
                    }
                    AppResult.Success(gson.fromJson(mapped, RestResponse::class.java))
                } catch (t: Throwable) {
                    mapThrowable(t)
                }
            }
            try {
                val body = JsonObject().apply {
                    addProperty("email", mobile.trim())
                    addProperty("ccode", ccode.trim())
                }
                val response = APIClient.getInterface().getForgot(body).execute()
                val rawJson = response.body() ?: response.errorBody()?.string()?.let { raw ->
                    runCatching { JsonParser.parseString(raw).asJsonObject }.getOrNull()
                }
                if (rawJson == null) {
                    return@withContext AppResult.Error(
                        message = "El servidor respondió ${response.code()} sin datos.",
                        kind = ErrorKind.SERVER,
                        httpCode = response.code()
                    )
                }
                val parsed = gson.fromJson(rawJson, RestResponse::class.java)
                    ?: return@withContext AppResult.Error("Respuesta inválida del servidor.", ErrorKind.SERVER)
                AppResult.Success(parsed)
            } catch (t: Throwable) {
                mapThrowable(t)
            }
        }

    override suspend fun register(
        name: String,
        email: String,
        mobile: String,
        ccode: String,
        password: String,
        imei: String
    ): AppResult<RestResponse> = withContext(Dispatchers.IO) {
        if (ApiEnvironment.usesNestJs()) {
            return@withContext try {
                val api = NestJsClientMobileService.create(APIClient.baseUrl) { null }
                val resp = api.register(JsonObject().apply {
                    addProperty("name", name.trim())
                    addProperty("email", email.trim())
                    addProperty("mobile", mobile.trim())
                    addProperty("ccode", ccode.trim())
                    addProperty("password", password)
                }).execute()
                val raw = resp.body() ?: resp.errorBody()?.string()?.let {
                    runCatching { JsonParser.parseString(it).asJsonObject }.getOrNull()
                }
                if (!resp.isSuccessful) {
                    val msg = raw?.get("message")?.takeIf { !it.isJsonNull }?.asString
                        ?: "No se pudo completar el registro (código ${resp.code()})."
                    return@withContext AppResult.Error(msg, ErrorKind.SERVER, resp.code())
                }
                val mapped = JsonObject().apply {
                    addProperty("Result", "true")
                    addProperty("ResponseCode", "200")
                    addProperty("ResponseMsg", raw?.get("message")?.takeIf { !it.isJsonNull }?.asString ?: "Registro iniciado correctamente.")
                }
                AppResult.Success(gson.fromJson(mapped, RestResponse::class.java))
            } catch (t: Throwable) {
                mapThrowable(t)
            }
        }
        try {
            val body = JsonObject().apply {
                addProperty("name", name.trim())
                addProperty("email", email.trim())
                addProperty("mobile", mobile.trim())
                addProperty("ccode", ccode.trim())
                addProperty("password", password)
                addProperty("imei", imei)
            }
            val response = APIClient.getInterface().getRegister(body).execute()
            val rawJson = response.body() ?: response.errorBody()?.string()?.let { raw ->
                runCatching { JsonParser.parseString(raw).asJsonObject }.getOrNull()
            }
            if (rawJson == null) {
                return@withContext AppResult.Error(
                    message = "El servidor respondió ${response.code()} sin datos.",
                    kind = ErrorKind.SERVER,
                    httpCode = response.code()
                )
            }
            val parsed = gson.fromJson(rawJson, RestResponse::class.java)
                ?: return@withContext AppResult.Error("Respuesta inválida del servidor.", ErrorKind.SERVER)
            AppResult.Success(parsed)
        } catch (t: Throwable) {
            mapThrowable(t)
        }
    }

    override suspend fun updateProfileAfterOtp(user: User, imei: String): AppResult<LoginUser> =
        withContext(Dispatchers.IO) {
            try {
                val body = JsonObject().apply {
                    addProperty("uid", SessionManager.uidForApi(user))
                    addProperty("name", user.name ?: "")
                    addProperty("email", user.email ?: "")
                    addProperty("mobile", user.mobile ?: "")
                    addProperty("ccode", user.ccode ?: "+57")
                    addProperty("password", user.password ?: "")
                    addProperty("imei", imei)
                    if (!user.identificationDocumentId.isNullOrEmpty()) {
                        addProperty("identification_document_id", user.identificationDocumentId)
                    }
                    if (user.identificationNumber != null) {
                        addProperty("identification_number", user.identificationNumber)
                    }
                }
                val response = APIClient.getInterface().updateProfile(body).execute()
                val rawJson = response.body() ?: response.errorBody()?.string()?.let { raw ->
                    runCatching { JsonParser.parseString(raw).asJsonObject }.getOrNull()
                }
                if (rawJson == null) {
                    return@withContext AppResult.Error(
                        message = "El servidor respondió ${response.code()} sin datos.",
                        kind = ErrorKind.SERVER,
                        httpCode = response.code()
                    )
                }
                val parsed = gson.fromJson(rawJson, LoginUser::class.java)
                    ?: return@withContext AppResult.Error("Respuesta inválida del servidor.", ErrorKind.SERVER)
                AppResult.Success(parsed)
            } catch (t: Throwable) {
                mapThrowable(t)
            }
        }

    override suspend fun resetPassword(phone: String, newPassword: String): AppResult<RestResponse> =
        withContext(Dispatchers.IO) {
            if (ApiEnvironment.usesNestJs()) {
                return@withContext try {
                    val api = NestJsClientMobileService.create(APIClient.baseUrl) { null }
                    val resp = api.recoveryConfirm(JsonObject().apply {
                        addProperty("mobile", phone.trim())
                        addProperty("password", newPassword)
                    }).execute()
                    val raw = resp.body() ?: resp.errorBody()?.string()?.let {
                        runCatching { JsonParser.parseString(it).asJsonObject }.getOrNull()
                    }
                    if (!resp.isSuccessful) {
                        val msg = raw?.get("message")?.takeIf { !it.isJsonNull }?.asString
                            ?: "No se pudo restablecer la contraseña (código ${resp.code()})."
                        return@withContext AppResult.Error(msg, ErrorKind.SERVER, resp.code())
                    }
                    val mapped = JsonObject().apply {
                        addProperty("Result", "true")
                        addProperty("ResponseCode", "200")
                        addProperty("ResponseMsg", raw?.get("message")?.takeIf { !it.isJsonNull }?.asString ?: "Contraseña actualizada correctamente.")
                    }
                    AppResult.Success(gson.fromJson(mapped, RestResponse::class.java))
                } catch (t: Throwable) {
                    mapThrowable(t)
                }
            }
            try {
                val body = JsonObject().apply {
                    addProperty("pin", phone.trim())
                    addProperty("password", newPassword)
                }
                val response = APIClient.getInterface().getPinmatch(body).execute()
                val rawJson = response.body() ?: response.errorBody()?.string()?.let { raw ->
                    runCatching { JsonParser.parseString(raw).asJsonObject }.getOrNull()
                }
                if (rawJson == null) {
                    return@withContext AppResult.Error(
                        message = "El servidor respondió ${response.code()} sin datos.",
                        kind = ErrorKind.SERVER,
                        httpCode = response.code()
                    )
                }
                val parsed = gson.fromJson(rawJson, RestResponse::class.java)
                    ?: return@withContext AppResult.Error("Respuesta inválida del servidor.", ErrorKind.SERVER)
                AppResult.Success(parsed)
            } catch (t: Throwable) {
                mapThrowable(t)
            }
        }

    private fun mapThrowable(t: Throwable): AppResult.Error {
        val kind = when (t) {
            is SocketTimeoutException -> ErrorKind.TIMEOUT
            is IOException -> ErrorKind.NETWORK
            else -> ErrorKind.UNKNOWN
        }
        return AppResult.Error(message = ApiErrorMapper.mapFailure(t), kind = kind)
    }
}
