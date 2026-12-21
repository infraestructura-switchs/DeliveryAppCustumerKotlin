package com.freshfastfood.feature.home

import com.freshfastfood.MyApplication
import com.freshfastfood.core.network.ApiEnvironment
import com.freshfastfood.core.network.NestJsClientMobileService
import com.freshfastfood.core.result.AppResult
import com.freshfastfood.core.result.ErrorKind
import com.freshfastfood.feature.integration.NestJsClientMappers
import com.freshfastfood.model.Home
import com.freshfastfood.model.ResultHome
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

interface CustomerHomeRepository {
    suspend fun getHome(uid: String): AppResult<Home>
}

class RemoteCustomerHomeRepository(
    private val gson: Gson = Gson()
) : CustomerHomeRepository {

    override suspend fun getHome(uid: String): AppResult<Home> = withContext(Dispatchers.IO) {
        if (ApiEnvironment.current() == ApiEnvironment.INTEGRATED_LAB) {
            return@withContext fetchIntegratedHome()
        }
        try {
            val body = JsonObject().apply {
                addProperty("uid", uid.ifBlank { "00" })
            }
            val response = APIClient.getInterface().getHome(body).execute()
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
            val parsed = gson.fromJson(rawJson, Home::class.java)
                ?: return@withContext AppResult.Error(
                    message = "Respuesta inválida del servidor.",
                    kind = ErrorKind.SERVER,
                    httpCode = response.code()
                )
            AppResult.Success(parsed)
        } catch (t: Throwable) {
            val kind = when (t) {
                is SocketTimeoutException -> ErrorKind.TIMEOUT
                is IOException -> ErrorKind.NETWORK
                else -> ErrorKind.UNKNOWN
            }
            AppResult.Error(message = ApiErrorMapper.mapFailure(t), kind = kind)
        }
    }

    private fun fetchIntegratedHome(): AppResult<Home> {
        return try {
            val api = NestJsClientMobileService.create(APIClient.baseUrl) {
                MyApplication.mContext?.let { SessionManager(it).getStringData(SessionManager.KEY_TOKEN) }
            }
            val catsResp = api.categories().execute()
            if (catsResp.code() == 401) {
                return AppResult.Error(
                    "Tu sesión expiró o fue revocada. Inicia sesión nuevamente.",
                    ErrorKind.UNAUTHORIZED,
                    401
                )
            }
            val prodsResp = api.products(limit = 20).execute()
            if (prodsResp.code() == 401) {
                return AppResult.Error(
                    "Tu sesión expiró o fue revocada. Inicia sesión nuevamente.",
                    ErrorKind.UNAUTHORIZED,
                    401
                )
            }
            val walletBal = runCatching { api.wallet().execute().body()?.get("balance")?.asInt ?: 0 }.getOrDefault(0)
            val (cats, _) = catsResp.body()?.let { NestJsClientMappers.mapCategories(it) } ?: (emptyList<com.freshfastfood.model.CatItem>() to emptyList())
            val prods = prodsResp.body()?.let { NestJsClientMappers.mapProducts(it) }.orEmpty()

            val resultHome = ResultHome().apply {
                catItems = cats
                productItems = prods
                bannerItems = emptyList()
                dynamicData = emptyList()
                wallet = walletBal.toFloat()
                remainNotification = 0
            }
            val home = Home().apply {
                setmResult("true")
                setmResponseCode("200")
                currency = "$"
                this.resultHome = resultHome
            }
            AppResult.Success(home)
        } catch (t: Throwable) {
            AppResult.Error(ApiErrorMapper.mapFailure(t), ErrorKind.NETWORK)
        }
    }
}
