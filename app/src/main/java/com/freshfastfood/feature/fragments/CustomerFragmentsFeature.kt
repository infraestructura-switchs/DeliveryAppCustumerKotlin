package com.freshfastfood.feature.fragments

import com.freshfastfood.MyApplication
import com.freshfastfood.core.network.ApiEnvironment
import com.freshfastfood.core.network.NestJsClientMobileService
import com.freshfastfood.core.result.AppResult
import com.freshfastfood.core.result.ErrorKind
import com.freshfastfood.database.MyCart
import com.freshfastfood.feature.integration.NestJsClientMappers
import com.freshfastfood.model.AddressData
import com.freshfastfood.model.CatItem
import com.freshfastfood.model.Category
import com.freshfastfood.model.Order
import com.freshfastfood.model.OrderDatum
import com.freshfastfood.model.Payment
import com.freshfastfood.model.PaymentItem
import com.freshfastfood.model.Product
import com.freshfastfood.model.ProductItem
import com.freshfastfood.model.RestResponse
import com.freshfastfood.model.SubCategory
import com.freshfastfood.model.SubcatItem
import com.freshfastfood.model.TimeDatum
import com.freshfastfood.model.Times
import com.freshfastfood.retrofit.APIClient
import com.freshfastfood.retrofit.ApiErrorMapper
import com.freshfastfood.utils.PaymentGateways
import com.freshfastfood.utils.SessionManager
import com.google.gson.Gson
import com.google.gson.JsonArray
import com.google.gson.JsonObject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.net.SocketTimeoutException

data class CartTotals(
    val subtotal: Double,
    val totalItems: Int
)

data class CheckoutPriceSummary(
    val subtotal: Double,
    val taxPercent: Double,
    val taxAmount: Double,
    val deliveryCharge: Double,
    val couponDiscount: Double,
    val walletDeduction: Double,
    val finalTotal: Double
)

object CartPricingCalculator {
    fun discountedUnitPrice(costRaw: String?, discountPercent: Int): Double {
        val base = costRaw?.trim()?.toDoubleOrNull() ?: 0.0
        val disc = (base * discountPercent) / 100.0
        return (base - disc).coerceAtLeast(0.0)
    }

    fun calculateCartTotals(items: List<MyCart>): CartTotals {
        var total = 0.0
        var count = 0
        for (item in items) {
            val qty = item.qty?.trim()?.toIntOrNull() ?: 0
            if (qty <= 0) continue
            total += discountedUnitPrice(item.cost, item.discount) * qty
            count += qty
        }
        return CartTotals(subtotal = total, totalItems = count)
    }

    fun calculateCheckoutSummary(
        subtotal: Double,
        taxPercent: Double,
        deliveryCharge: Double,
        isPickupMyself: Boolean,
        couponDiscount: Int,
        walletApplied: Float,
        walletBalance: Float,
        isOnlineGateway: Boolean
    ): CheckoutPriceSummary {
        val safeTaxPct = taxPercent.coerceAtLeast(0.0)
        val taxAmount = (subtotal / 100.0) * safeTaxPct
        val effectiveDelivery = if (isPickupMyself) 0.0 else deliveryCharge.coerceAtLeast(0.0)
        var running = subtotal + taxAmount + effectiveDelivery - couponDiscount.coerceAtLeast(0)
        val walletDeduction = if (walletApplied > 0f && walletApplied < running && isOnlineGateway) {
            walletBalance.toDouble().coerceAtLeast(0.0)
        } else {
            0.0
        }
        running = (running - walletDeduction).coerceAtLeast(0.0)
        return CheckoutPriceSummary(
            subtotal = subtotal,
            taxPercent = safeTaxPct,
            taxAmount = taxAmount,
            deliveryCharge = effectiveDelivery,
            couponDiscount = couponDiscount.coerceAtLeast(0).toDouble(),
            walletDeduction = walletDeduction,
            finalTotal = running
        )
    }
}

interface CustomerFragmentsRepository {
    suspend fun fetchAddresses(uid: String): AppResult<AddressData>
    suspend fun deleteAddress(uid: String, aid: String): AppResult<RestResponse>
    suspend fun fetchTimeslots(): AppResult<List<TimeDatum>>
    suspend fun fetchActivePaymentGateways(): AppResult<List<PaymentItem>>
    suspend fun placeOrder(payload: JsonObject): AppResult<RestResponse>
    suspend fun fetchOrderHistory(uid: String): AppResult<List<OrderDatum>>
    suspend fun cancelOrder(uid: String, oid: String): AppResult<RestResponse>
    suspend fun fetchCategories(uid: String): AppResult<List<CatItem>>
    suspend fun fetchSubCategories(categoryId: Int): AppResult<List<SubcatItem>>
    suspend fun fetchProductsByCategory(cid: Int, scid: Int): AppResult<List<ProductItem>>
    suspend fun searchProducts(keyword: String): AppResult<List<ProductItem>>
}

class RemoteCustomerFragmentsRepository(
    private val gson: Gson = Gson()
) : CustomerFragmentsRepository {

    private fun nestService(): NestJsClientMobileService =
        NestJsClientMobileService.create(APIClient.baseUrl) {
            MyApplication.mContext?.let { SessionManager(it).getStringData(SessionManager.KEY_TOKEN) }
        }

    override suspend fun fetchAddresses(uid: String): AppResult<AddressData> =
        if (ApiEnvironment.current() == ApiEnvironment.INTEGRATED_LAB) {
            withContext(Dispatchers.IO) {
                runCatching {
                    val api = nestService()
                    val addrs = NestJsClientMappers.mapAddresses(api.addresses().execute().body())
                    val walletBal = runCatching { api.wallet().execute().body()?.get("balance")?.asFloat ?: 0f }.getOrDefault(0f)
                    val data = AddressData().apply {
                        result = "true"
                        responseCode = "200"
                        resultData = addrs
                        wallet = walletBal
                    }
                    AppResult.Success(data)
                }.getOrElse { AppResult.Error(ApiErrorMapper.mapFailure(it), ErrorKind.NETWORK) }
            }
        } else {
            execute(
                call = {
                    APIClient.getInterface().getAddress(JsonObject().apply { addProperty("uid", uid) }).execute()
                },
                mapper = { raw -> gson.fromJson(raw, AddressData::class.java) }
            )
        }

    override suspend fun deleteAddress(uid: String, aid: String): AppResult<RestResponse> =
        if (ApiEnvironment.current() == ApiEnvironment.INTEGRATED_LAB) {
            withContext(Dispatchers.IO) {
                runCatching {
                    val resp = nestService().deleteAddress(aid).execute()
                    val ok = resp.isSuccessful && resp.body()?.get("deleted")?.asBoolean == true
                    val rr = RestResponse().apply {
                        result = if (ok) "true" else "false"
                        responseMsg = if (ok) "Dirección eliminada." else "No se pudo eliminar la dirección."
                    }
                    AppResult.Success(rr)
                }.getOrElse { AppResult.Error(ApiErrorMapper.mapFailure(it), ErrorKind.NETWORK) }
            }
        } else {
            execute(
                call = {
                    APIClient.getInterface().deleteAddress(JsonObject().apply {
                        addProperty("uid", uid)
                        addProperty("aid", aid)
                    }).execute()
                },
                mapper = { raw -> gson.fromJson(raw, RestResponse::class.java) }
            )
        }

    override suspend fun fetchTimeslots(): AppResult<List<TimeDatum>> =
        if (ApiEnvironment.current() == ApiEnvironment.INTEGRATED_LAB) {
            AppResult.Success(
                listOf("09:00", "12:00", "15:00", "18:00").mapIndexed { idx, slot ->
                    gson.fromJson(
                        JsonObject().apply {
                            addProperty("id", (idx + 1).toString())
                            addProperty("mintime", slot)
                            addProperty("maxtime", slot)
                        },
                        TimeDatum::class.java
                    )
                }
            )
        } else {
            execute(
                call = { APIClient.getInterface().getTimeslot(JsonObject()).execute() },
                mapper = { raw -> gson.fromJson(raw, Times::class.java)?.data.orEmpty() }
            )
        }

    override suspend fun fetchActivePaymentGateways(): AppResult<List<PaymentItem>> =
        if (ApiEnvironment.current() == ApiEnvironment.INTEGRATED_LAB) {
            AppResult.Success(
                listOf(
                    gson.fromJson(
                        JsonObject().apply {
                            addProperty("id", "1")
                            addProperty("title", "Efectivo contra entrega")
                            addProperty("subtitle", "Pago al recibir tu pedido")
                            addProperty("status", "1")
                            addProperty("p_show", "1")
                        },
                        PaymentItem::class.java
                    )
                )
            )
        } else {
            execute(
                call = { APIClient.getInterface().getpaymentgateway(JsonObject()).execute() },
                mapper = { raw ->
                    gson.fromJson(raw, Payment::class.java)?.data.orEmpty().filter { PaymentGateways.isActive(it) }
                }
            )
        }

    override suspend fun placeOrder(payload: JsonObject): AppResult<RestResponse> =
        if (ApiEnvironment.usesNestJs()) {
            withContext(Dispatchers.IO) {
                runCatching {
                    val api = nestService()
                    val addressId = payload.get("aid")?.takeIf { !it.isJsonNull }?.asString?.toIntOrNull()
                        ?: payload.get("address_id")?.takeIf { !it.isJsonNull }?.asInt
                        ?: 0
                    if (addressId <= 0) {
                        return@runCatching AppResult.Error(
                            "Selecciona una dirección de entrega válida antes de confirmar.",
                            ErrorKind.VALIDATION
                        )
                    }
                    val paymentId = payload.get("payment_id")?.takeIf { !it.isJsonNull }?.asInt ?: 1
                    val rawDate = payload.get("ddate")?.takeIf { !it.isJsonNull }?.asString
                    val date = com.freshfastfood.core.checkout.CheckoutContractNormalizer.normalizeDateToIso(rawDate)
                        ?: return@runCatching AppResult.Error(
                            "La fecha de entrega no tiene un formato válido (dd-MM-yyyy o yyyy-MM-dd).",
                            ErrorKind.VALIDATION
                        )
                    val rawTime = payload.get("timesloat")?.takeIf { !it.isJsonNull }?.asString
                    val time = com.freshfastfood.core.checkout.CheckoutContractNormalizer.normalizeTimeTo24h(rawTime)
                        ?: return@runCatching AppResult.Error(
                            "La franja horaria seleccionada no es válida.",
                            ErrorKind.VALIDATION
                        )
                    val linesArr = com.google.gson.JsonArray()
                    val pnameArr = payload.getAsJsonArray("pname")
                    pnameArr?.forEach { elem ->
                        if (elem.isJsonObject) {
                            val o = elem.asJsonObject
                            val pid = o.get("pid")?.takeIf { !it.isJsonNull }?.asString?.toIntOrNull() ?: return@forEach
                            val variant = o.get("weight")?.takeIf { !it.isJsonNull }?.asString?.trim()?.ifBlank { "Unidad" } ?: "Unidad"
                            val qty = o.get("qty")?.takeIf { !it.isJsonNull }?.asString?.toIntOrNull() ?: 1
                            linesArr.add(JsonObject().apply {
                                addProperty("productId", pid)
                                addProperty("variant", variant)
                                addProperty("quantity", qty)
                            })
                        }
                    }
                    if (linesArr.size() == 0) {
                        return@runCatching AppResult.Error(
                            "El carrito no contiene productos válidos para cotizar.",
                            ErrorKind.VALIDATION
                        )
                    }
                    // M02-A04: Strict area_id resolution by address city & area name (no silent areas.first() / 1 fallback)
                    val requestedAreaId = payload.get("area_id")?.takeIf { !it.isJsonNull }?.asInt
                    val areaId = if (requestedAreaId != null && requestedAreaId > 0) {
                        requestedAreaId
                    } else {
                        val addrListEl = api.addresses().execute().body()
                        val addrArr = when {
                            addrListEl != null && addrListEl.isJsonArray -> addrListEl.asJsonArray
                            addrListEl != null && addrListEl.isJsonObject -> addrListEl.asJsonObject.getAsJsonArray("items")
                                ?: addrListEl.asJsonObject.getAsJsonArray("addresses")
                            else -> null
                        }
                        val matchedAddr = addrArr?.firstOrNull {
                            it.isJsonObject && it.asJsonObject.get("id")?.takeIf { idEl -> !idEl.isJsonNull }?.asInt == addressId
                        }?.asJsonObject
                        val cityId = matchedAddr?.get("city_id")?.takeIf { !it.isJsonNull }?.asInt ?: 0
                        val areaName = matchedAddr?.get("area")?.takeIf { !it.isJsonNull }?.asString
                        if (cityId <= 0) {
                            return@runCatching AppResult.Error(
                                "La dirección seleccionada no tiene ciudad asociada. Actualiza tu dirección e intenta nuevamente.",
                                ErrorKind.VALIDATION
                            )
                        }
                        val areasEl = api.areas(cityId).execute().body()
                        val areasArr = when {
                            areasEl != null && areasEl.isJsonArray -> areasEl.asJsonArray
                            areasEl != null && areasEl.isJsonObject -> areasEl.asJsonObject.getAsJsonArray("items")
                                ?: areasEl.asJsonObject.getAsJsonArray("areas")
                            else -> null
                        }
                        val areaPairs = buildList {
                            areasArr?.forEach { el ->
                                if (el.isJsonObject) {
                                    val ao = el.asJsonObject
                                    val id = ao.get("id")?.takeIf { !it.isJsonNull }?.asInt ?: return@forEach
                                    val name = ao.get("name")?.takeIf { !it.isJsonNull }?.asString.orEmpty()
                                    add(id to name)
                                }
                            }
                        }
                        com.freshfastfood.core.checkout.CheckoutContractNormalizer.resolveAreaId(
                            requestedAreaId = null,
                            addressAreaName = areaName,
                            areas = areaPairs
                        ) ?: return@runCatching AppResult.Error(
                            "No se pudo validar la zona de cobertura para la dirección seleccionada. Actualiza tu dirección e intenta nuevamente.",
                            ErrorKind.VALIDATION
                        )
                    }

                    val quoteBody = JsonObject().apply {
                        addProperty("address_id", addressId)
                        addProperty("area_id", areaId)
                        addProperty("payment_id", paymentId)
                        addProperty("date", date)
                        addProperty("time", time)
                        addProperty("timing", "on_delivery")
                        add("lines", linesArr)
                    }
                    val quoteResp = api.quoteOrder(quoteBody).execute()
                    if (!quoteResp.isSuccessful || quoteResp.body() == null) {
                        val isUnauth = quoteResp.code() == 401
                        return@runCatching AppResult.Error(
                            if (isUnauth) "Tu sesión expiró o fue revocada. Inicia sesión nuevamente."
                            else "No se pudo cotizar el pedido (código ${quoteResp.code()}).",
                            if (isUnauth) ErrorKind.UNAUTHORIZED else ErrorKind.SERVER,
                            quoteResp.code()
                        )
                    }
                    val expectedTotal = quoteResp.body()!!.get("total").asDouble
                    val fingerprint = "$addressId|$paymentId|$date|$time|${linesArr}"
                    val idempotencyKey = payload.get("idempotency_key")?.takeIf { !it.isJsonNull }?.asString
                        ?: com.freshfastfood.core.network.CheckoutIdempotencyStore.getOrCreateKey(fingerprint)
                    val orderBody = quoteBody.deepCopy().apply {
                        addProperty("expected_total", expectedTotal)
                        addProperty("idempotency_key", idempotencyKey)
                    }
                    val createResp = api.createOrder(orderBody).execute()
                    if (!createResp.isSuccessful || createResp.body() == null) {
                        val isUnauth = createResp.code() == 401
                        val msg = when {
                            isUnauth -> "Tu sesión expiró o fue revocada. Inicia sesión nuevamente."
                            createResp.code() == 409 -> "El total del pedido cambió o la operación está en conflicto. Verifica el resumen e intenta nuevamente."
                            else -> "No se pudo crear el pedido (código ${createResp.code()})."
                        }
                        return@runCatching AppResult.Error(
                            msg,
                            if (isUnauth) ErrorKind.UNAUTHORIZED else ErrorKind.SERVER,
                            createResp.code()
                        )
                    }
                    com.freshfastfood.core.network.CheckoutIdempotencyStore.markCompleted(fingerprint)
                    val created = createResp.body()!!
                    val createdId = created.get("id")?.takeIf { !it.isJsonNull }?.asString.orEmpty()
                    val createdOid = created.get("oid")?.takeIf { !it.isJsonNull }?.asString.orEmpty()
                    val mapped = JsonObject().apply {
                        addProperty("Result", "true")
                        addProperty("ResponseCode", "200")
                        addProperty("ResponseMsg", "Pedido #$createdId ($createdOid) creado en servidor.")
                        addProperty("order_id", createdId)
                    }
                    AppResult.Success(gson.fromJson(mapped, RestResponse::class.java))
                }.getOrElse { AppResult.Error(ApiErrorMapper.mapFailure(it), ErrorKind.NETWORK) }
            }
        } else {
            execute(
                call = { APIClient.getInterface().order(payload).execute() },
                mapper = { raw -> gson.fromJson(raw, RestResponse::class.java) }
            )
        }

    override suspend fun fetchOrderHistory(uid: String): AppResult<List<OrderDatum>> =
        if (ApiEnvironment.current() == ApiEnvironment.INTEGRATED_LAB) {
            withContext(Dispatchers.IO) {
                runCatching {
                    val resp = nestService().orders(limit = 50, offset = 0).execute()
                    if (!resp.isSuccessful) {
                        return@runCatching AppResult.Error(
                            if (resp.code() == 401) "Tu sesión expiró o fue revocada. Inicia sesión nuevamente."
                            else "Error ${resp.code()} al consultar pedidos.",
                            if (resp.code() == 401) ErrorKind.UNAUTHORIZED else ErrorKind.SERVER,
                            resp.code()
                        )
                    }
                    AppResult.Success(resp.body()?.let { NestJsClientMappers.mapOrders(it) }.orEmpty())
                }.getOrElse { AppResult.Error(ApiErrorMapper.mapFailure(it), ErrorKind.NETWORK) }
            }
        } else {
            execute(
                call = {
                    APIClient.getInterface().getHistory(JsonObject().apply { addProperty("uid", uid) }).execute()
                },
                mapper = { raw ->
                    val order = gson.fromJson(raw, Order::class.java)
                    if (order != null && "true".equals(order.result, ignoreCase = true)) {
                        order.data.orEmpty()
                    } else {
                        emptyList()
                    }
                }
            )
        }

    override suspend fun cancelOrder(uid: String, oid: String): AppResult<RestResponse> =
        if (ApiEnvironment.usesNestJs()) {
            // SEC-12 / M02-A05: Never fall back silently to PHP in INTEGRATED_LAB;
            // client order cancellation endpoint is pending in NestJS Mobile API v1.
            AppResult.Error(
                "La cancelación de pedidos desde App Cliente aún no está habilitada en el backend móvil integrado.",
                ErrorKind.SERVER,
                501
            )
        } else {
            execute(
                call = {
                    APIClient.getInterface().getOdercancle(JsonObject().apply {
                        addProperty("oid", oid)
                        addProperty("uid", uid)
                    }).execute()
                },
                mapper = { raw -> gson.fromJson(raw, RestResponse::class.java) }
            )
        }

    override suspend fun fetchCategories(uid: String): AppResult<List<CatItem>> =
        if (ApiEnvironment.current() == ApiEnvironment.INTEGRATED_LAB) {
            withContext(Dispatchers.IO) {
                runCatching {
                    val body = nestService().categories().execute().body()
                    val (cats, _) = body?.let { NestJsClientMappers.mapCategories(it) } ?: (emptyList<CatItem>() to emptyList())
                    AppResult.Success(cats)
                }.getOrElse { AppResult.Error(ApiErrorMapper.mapFailure(it), ErrorKind.NETWORK) }
            }
        } else {
            execute(
                call = {
                    APIClient.getInterface().getCat(JsonObject().apply { addProperty("uid", uid) }).execute()
                },
                mapper = { raw -> gson.fromJson(raw, Category::class.java)?.data.orEmpty() }
            )
        }

    override suspend fun fetchSubCategories(categoryId: Int): AppResult<List<SubcatItem>> =
        if (ApiEnvironment.current() == ApiEnvironment.INTEGRATED_LAB) {
            withContext(Dispatchers.IO) {
                runCatching {
                    val body = nestService().categories().execute().body()
                    val (_, subs) = body?.let { NestJsClientMappers.mapCategories(it) } ?: (emptyList<CatItem>() to emptyList())
                    AppResult.Success(subs.filter { it.catId == categoryId.toString() })
                }.getOrElse { AppResult.Error(ApiErrorMapper.mapFailure(it), ErrorKind.NETWORK) }
            }
        } else {
            execute(
                call = {
                    APIClient.getInterface().getSubcategory(JsonObject().apply {
                        addProperty("category_id", categoryId)
                    }).execute()
                },
                mapper = { raw ->
                    val parsed = gson.fromJson(raw, SubCategory::class.java)
                    if (parsed != null && "true".equals(parsed.result, ignoreCase = true)) {
                        parsed.data.orEmpty()
                    } else {
                        emptyList()
                    }
                }
            )
        }

    override suspend fun fetchProductsByCategory(cid: Int, scid: Int): AppResult<List<ProductItem>> =
        if (ApiEnvironment.current() == ApiEnvironment.INTEGRATED_LAB) {
            withContext(Dispatchers.IO) {
                runCatching {
                    val body = nestService().products(limit = 50, categoryId = cid, subcategoryId = scid.takeIf { it > 0 }).execute().body()
                    AppResult.Success(body?.let { NestJsClientMappers.mapProducts(it) }.orEmpty())
                }.getOrElse { AppResult.Error(ApiErrorMapper.mapFailure(it), ErrorKind.NETWORK) }
            }
        } else {
            execute(
                call = {
                    APIClient.getInterface().getGetProduct(JsonObject().apply {
                        addProperty("cid", cid)
                        addProperty("sid", scid)
                    }).execute()
                },
                mapper = { raw ->
                    val parsed = gson.fromJson(raw, Product::class.java)
                    if (parsed != null && "true".equals(parsed.result, ignoreCase = true)) {
                        parsed.data.orEmpty()
                    } else {
                        emptyList()
                    }
                }
            )
        }

    override suspend fun searchProducts(keyword: String): AppResult<List<ProductItem>> =
        if (ApiEnvironment.current() == ApiEnvironment.INTEGRATED_LAB) {
            withContext(Dispatchers.IO) {
                runCatching {
                    val body = nestService().products(limit = 50, search = keyword.trim()).execute().body()
                    AppResult.Success(body?.let { NestJsClientMappers.mapProducts(it) }.orEmpty())
                }.getOrElse { AppResult.Error(ApiErrorMapper.mapFailure(it), ErrorKind.NETWORK) }
            }
        } else {
            execute(
                call = {
                    APIClient.getInterface().getSearch(JsonObject().apply {
                        addProperty("keyword", keyword.trim())
                    }).execute()
                },
                mapper = { raw ->
                    val parsed = gson.fromJson(raw, Product::class.java)
                    if (parsed != null && "true".equals(parsed.result, ignoreCase = true)) {
                        parsed.data.orEmpty()
                    } else {
                        emptyList()
                    }
                }
            )
        }

    private suspend fun <T> execute(
        call: () -> retrofit2.Response<JsonObject>,
        mapper: (JsonObject) -> T
    ): AppResult<T> = withContext(Dispatchers.IO) {
        try {
            val response = call()
            val raw = response.body()
                ?: return@withContext AppResult.Error(
                    "El servidor respondió ${response.code()} sin datos.",
                    if (response.code() == 401) ErrorKind.UNAUTHORIZED else ErrorKind.SERVER,
                    response.code()
                )
            AppResult.Success(mapper(raw))
        } catch (t: Throwable) {
            val kind = when (t) {
                is SocketTimeoutException -> ErrorKind.TIMEOUT
                is IOException -> ErrorKind.NETWORK
                else -> ErrorKind.UNKNOWN
            }
            AppResult.Error(ApiErrorMapper.mapFailure(t), kind)
        }
    }

    companion object {
        fun buildOrderPayload(
            uid: String,
            time: String,
            date: String,
            total: Double,
            payment: String,
            addressLine: String,
            addressId: String,
            cityId: String?,
            tax: String,
            tid: String,
            couponAmt: Int,
            couponId: Int,
            walletAmt: Float,
            items: List<MyCart>
        ): JsonObject {
            val arr = JsonArray()
            for (item in items) {
                arr.add(JsonObject().apply {
                    addProperty("id", item.id.orEmpty())
                    addProperty("pid", item.pid.orEmpty())
                    addProperty("image", item.image.orEmpty())
                    addProperty("title", item.title.orEmpty())
                    addProperty("weight", item.weight.orEmpty())
                    addProperty("cost", item.cost.orEmpty())
                    addProperty("qty", item.qty.orEmpty())
                })
            }
            return JsonObject().apply {
                addProperty("uid", uid)
                addProperty("timesloat", time)
                addProperty("ddate", date)
                addProperty("total", total)
                addProperty("p_method", payment)
                addProperty("address", addressLine)
                addProperty("address_id", addressId)
                if (!cityId.isNullOrBlank() && cityId != "0") {
                    addProperty("city_id", cityId)
                }
                addProperty("tax", tax)
                addProperty("tid", tid)
                addProperty("cou_amt", couponAmt)
                addProperty("coupon_id", couponId)
                addProperty("wal_amt", walletAmt)
                add("pname", arr)
            }
        }
    }
}
