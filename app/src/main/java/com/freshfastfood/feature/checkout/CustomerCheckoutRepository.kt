package com.freshfastfood.feature.checkout

import com.freshfastfood.MyApplication
import com.freshfastfood.core.network.ApiEnvironment
import com.freshfastfood.core.network.NestJsClientMobileService
import com.freshfastfood.core.result.AppResult
import com.freshfastfood.core.result.ErrorKind
import com.freshfastfood.model.Area
import com.freshfastfood.model.Coupon
import com.freshfastfood.model.Couponlist
import com.freshfastfood.model.MyOrder
import com.freshfastfood.model.OrderTrack
import com.freshfastfood.model.RestResponse
import com.freshfastfood.model.UpdateAddress
import com.freshfastfood.retrofit.APIClient
import com.freshfastfood.retrofit.ApiErrorMapper
import com.freshfastfood.utils.SessionManager
import com.google.gson.Gson
import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.net.SocketTimeoutException

interface CustomerCheckoutRepository {
    suspend fun getAreas(): AppResult<Area>
    suspend fun saveAddress(body: JsonObject): AppResult<UpdateAddress>
    suspend fun getCoupons(): AppResult<List<Couponlist>>
    suspend fun checkCoupon(uid: String, couponId: String): AppResult<RestResponse>
    suspend fun getOrderForTracking(uid: String, orderId: String): AppResult<MyOrder>
    suspend fun getOrderTrackCoordinates(uid: String, orderId: String): AppResult<OrderTrack>
}

class RemoteCustomerCheckoutRepository(
    private val gson: Gson = Gson()
) : CustomerCheckoutRepository {

    private fun nestService(): NestJsClientMobileService =
        NestJsClientMobileService.create(APIClient.baseUrl) {
            MyApplication.mContext?.let { SessionManager(it).getStringData(SessionManager.KEY_TOKEN) }
        }

    override suspend fun getAreas(): AppResult<Area> = withContext(Dispatchers.IO) {
        if (ApiEnvironment.current() == ApiEnvironment.INTEGRATED_LAB) {
            return@withContext runCatching {
                val resp = nestService().areas(cityId = 1).execute()
                if (!resp.isSuccessful || resp.body() == null) {
                    AppResult.Error("Error ${resp.code()} al consultar áreas.", ErrorKind.SERVER, resp.code())
                } else {
                    val el = resp.body()!!
                    val arr = when {
                        el.isJsonArray -> el.asJsonArray
                        el.isJsonObject -> el.asJsonObject.getAsJsonArray("items")
                            ?: el.asJsonObject.getAsJsonArray("areas")
                        else -> null
                    } ?: JsonArray()
                    val dataArr = JsonArray()
                    arr.forEach { item ->
                        if (item.isJsonObject) {
                            val o = item.asJsonObject
                            dataArr.add(JsonObject().apply {
                                addProperty("id", o.get("id")?.asString.orEmpty())
                                addProperty("name", o.get("name")?.takeIf { !it.isJsonNull }?.asString.orEmpty())
                                addProperty("dcharge", o.get("dcharge")?.takeIf { !it.isJsonNull }?.asString
                                    ?: o.get("delivery_charge")?.takeIf { !it.isJsonNull }?.asString ?: "0")
                                addProperty("status", "1")
                            })
                        }
                    }
                    val wrapped = JsonObject().apply {
                        addProperty("Result", "true")
                        addProperty("ResponseCode", "200")
                        add("ResultData", dataArr)
                    }
                    AppResult.Success(gson.fromJson(wrapped, Area::class.java))
                }
            }.getOrElse { AppResult.Error(ApiErrorMapper.mapFailure(it), ErrorKind.NETWORK) }
        }
        executeJson(
            call = { APIClient.getInterface().getArea(JsonObject()).execute() },
            parse = { raw -> gson.fromJson(raw, Area::class.java) }
        )
    }

    override suspend fun saveAddress(body: JsonObject): AppResult<UpdateAddress> =
        withContext(Dispatchers.IO) {
            if (ApiEnvironment.current() == ApiEnvironment.INTEGRATED_LAB) {
                return@withContext runCatching {
                    val existingAid = body.get("aid")?.takeIf { !it.isJsonNull }?.asString?.trim()
                    val nestBody = JsonObject().apply {
                        addProperty("city_id", body.get("city_id")?.takeIf { !it.isJsonNull }?.asInt ?: 1)
                        addProperty("hno", body.get("hno")?.takeIf { !it.isJsonNull }?.asString.orEmpty())
                        addProperty("society", body.get("society")?.takeIf { !it.isJsonNull }?.asString.orEmpty())
                        addProperty("area", body.get("area")?.takeIf { !it.isJsonNull }?.asString.orEmpty())
                        addProperty("landmark", body.get("landmark")?.takeIf { !it.isJsonNull }?.asString.orEmpty())
                        addProperty("type", body.get("type")?.takeIf { !it.isJsonNull }?.asString?.ifBlank { "Casa" } ?: "Casa")
                        addProperty("name", body.get("name")?.takeIf { !it.isJsonNull }?.asString.orEmpty())
                    }
                    val resp = if (!existingAid.isNullOrBlank() && existingAid != "0") {
                        nestService().updateAddress(existingAid, nestBody).execute()
                    } else {
                        nestService().createAddress(nestBody).execute()
                    }
                    if (!resp.isSuccessful) {
                        AppResult.Error("Error ${resp.code()} al guardar dirección.", ErrorKind.SERVER, resp.code())
                    } else {
                        val wrapped = JsonObject().apply {
                            addProperty("Result", "true")
                            addProperty("ResponseCode", "200")
                            addProperty("ResponseMsg", "Dirección guardada en servidor.")
                        }
                        AppResult.Success(gson.fromJson(wrapped, UpdateAddress::class.java))
                    }
                }.getOrElse { AppResult.Error(ApiErrorMapper.mapFailure(it), ErrorKind.NETWORK) }
            }
            executeJson(
                call = { APIClient.getInterface().updateAddress(body).execute() },
                parse = { raw -> gson.fromJson(raw, UpdateAddress::class.java) }
            )
        }

    override suspend fun getCoupons(): AppResult<List<Couponlist>> = withContext(Dispatchers.IO) {
        executeJson(
            call = { APIClient.getInterface().getCoupuns(JsonObject()).execute() },
            parse = { raw ->
                val c = gson.fromJson(raw, Coupon::class.java)
                if (c != null && "true".equals(c.result, ignoreCase = true)) {
                    c.couponlist.orEmpty()
                } else emptyList()
            }
        )
    }

    override suspend fun checkCoupon(uid: String, couponId: String): AppResult<RestResponse> =
        withContext(Dispatchers.IO) {
            executeJson(
                call = {
                    val body = JsonObject().apply {
                        addProperty("uid", uid)
                        addProperty("cid", couponId)
                    }
                    APIClient.getInterface().CheckCoupun(body).execute()
                },
                parse = { raw -> gson.fromJson(raw, RestResponse::class.java) }
            )
        }

    override suspend fun getOrderForTracking(uid: String, orderId: String): AppResult<MyOrder> =
        withContext(Dispatchers.IO) {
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

    override suspend fun getOrderTrackCoordinates(uid: String, orderId: String): AppResult<OrderTrack> =
        withContext(Dispatchers.IO) {
            executeJson(
                call = {
                    val body = JsonObject().apply {
                        addProperty("id", orderId)
                        addProperty("uid", uid)
                    }
                    APIClient.getInterface().getOrderTrack(body).execute()
                },
                parse = { raw -> gson.fromJson(raw, OrderTrack::class.java) }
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
