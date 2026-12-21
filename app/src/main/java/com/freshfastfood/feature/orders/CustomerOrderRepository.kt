package com.freshfastfood.feature.orders

import com.freshfastfood.MyApplication
import com.freshfastfood.core.network.ApiEnvironment
import com.freshfastfood.core.network.NestJsClientMobileService
import com.freshfastfood.core.result.AppResult
import com.freshfastfood.core.result.ErrorKind
import com.freshfastfood.model.MyOrder
import com.freshfastfood.model.RestResponse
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

interface CustomerOrderRepository {
    suspend fun getOrderDetail(uid: String, orderId: String): AppResult<MyOrder>
    suspend fun cancelOrder(uid: String, orderId: String): AppResult<RestResponse>
}

class RemoteCustomerOrderRepository(
    private val gson: Gson = Gson()
) : CustomerOrderRepository {

    private fun nestService(): NestJsClientMobileService =
        NestJsClientMobileService.create(APIClient.baseUrl) {
            MyApplication.mContext?.let { SessionManager(it).getStringData(SessionManager.KEY_TOKEN) }
        }

    override suspend fun getOrderDetail(uid: String, orderId: String): AppResult<MyOrder> =
        withContext(Dispatchers.IO) {
            if (ApiEnvironment.current() == ApiEnvironment.INTEGRATED_LAB) {
                return@withContext executeJson(
                    call = { nestService().orderDetail(orderId).execute() },
                    parse = { raw ->
                        val mapped = JsonObject().apply {
                            addProperty("Result", "true")
                            addProperty("ResponseCode", "200")
                            addProperty("order_status", raw.get("status")?.takeIf { !it.isJsonNull }?.asString.orEmpty())
                            addProperty("total_amt", raw.get("total")?.takeIf { !it.isJsonNull }?.asString ?: "0")
                            addProperty("d_charge", raw.get("d_charge")?.takeIf { !it.isJsonNull }?.asString ?: "0")
                            addProperty("p_method", raw.get("p_method")?.takeIf { !it.isJsonNull }?.asString ?: "Efectivo")
                            addProperty("address", raw.get("address")?.takeIf { !it.isJsonNull }?.asString.orEmpty())
                            add("productinfo", raw.getAsJsonArray("lines") ?: com.google.gson.JsonArray())
                        }
                        gson.fromJson(mapped, MyOrder::class.java)
                    }
                )
            }
            executeJson(
                call = {
                    val body = JsonObject().apply {
                        addProperty("id", orderId)
                        addProperty("uid", uid)
                    }
                    APIClient.getInterface().getPlist(body).execute()
                },
                parse = { raw -> gson.fromJson(raw, MyOrder::class.java) }
            )
        }

    override suspend fun cancelOrder(uid: String, orderId: String): AppResult<RestResponse> =
        withContext(Dispatchers.IO) {
            executeJson(
                call = {
                    val body = JsonObject().apply {
                        addProperty("uid", uid)
                        addProperty("oid", orderId)
                    }
                    APIClient.getInterface().getOdercancle(body).execute()
                },
                parse = { raw -> gson.fromJson(raw, RestResponse::class.java) }
            )
        }

    private inline fun <T> executeJson(
        call: () -> retrofit2.Response<JsonObject>,
        parse: (JsonObject) -> T?
    ): AppResult<T> {
        return try {
            val response = call()
            val raw = response.body() ?: response.errorBody()?.string()?.let {
                runCatching { JsonParser.parseString(it).asJsonObject }.getOrNull()
            }
            if (raw == null) {
                return AppResult.Error(
                    message = "El servidor respondió ${response.code()} sin datos.",
                    kind = if (response.code() == 401) ErrorKind.UNAUTHORIZED else ErrorKind.SERVER,
                    httpCode = response.code()
                )
            }
            val parsed = parse(raw)
                ?: return AppResult.Error("Respuesta inválida del servidor.", ErrorKind.SERVER, response.code())
            AppResult.Success(parsed)
        } catch (t: Throwable) {
            val kind = when (t) {
                is SocketTimeoutException -> ErrorKind.TIMEOUT
                is IOException -> ErrorKind.NETWORK
                else -> ErrorKind.UNKNOWN
            }
            AppResult.Error(ApiErrorMapper.mapFailure(t), kind)
        }
    }
}
