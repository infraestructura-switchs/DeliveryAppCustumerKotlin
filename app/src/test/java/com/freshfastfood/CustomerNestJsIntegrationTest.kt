package com.freshfastfood

import com.freshfastfood.core.network.ApiEnvironment
import com.freshfastfood.core.network.NestJsClientMobileService
import com.freshfastfood.feature.integration.NestJsClientMappers
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assume
import org.junit.Test
import java.io.File
import java.net.Socket

class CustomerNestJsIntegrationTest {

    @Test
    fun mappers_mapNestJsProfileCatalogAddressesAndOrdersCleanly() {
        val profile = JsonParser.parseString(
            """{"id":9001,"name":"Camila Nest","mobile":"3000000001","email":"client@lab.test","status":1}"""
        ).asJsonObject
        val user = NestJsClientMappers.mapProfileToUser(profile, "25000")
        assertEquals("9001", user.id)
        assertEquals("25000", user.wallet)
        assertEquals("", user.password)

        val catsRaw = JsonParser.parseString(
            """{"categories":[{"id":1,"catname":"Mercado","catimg":"c.png"}],"subcategories":[{"id":10,"cat_id":1,"name":"Frutas","img":"s.png"}]}"""
        ).asJsonObject
        val (cats, subs) = NestJsClientMappers.mapCategories(catsRaw)
        assertEquals(1, cats.size)
        assertEquals(1, subs.size)

        val prodsRaw = JsonParser.parseString(
            """{"items":[{"id":101,"pname":"Combo","sname":"Aliado","psdesc":"Desc","pgms":"1 und","pprice":"18500","pimg":"p.png","discount":10}]}"""
        ).asJsonObject
        val prods = NestJsClientMappers.mapProducts(prodsRaw)
        assertEquals(1, prods.size)
        assertEquals("Combo", prods.first().productName)
        assertEquals(10, prods.first().getmDiscount())

        val ordersRaw = JsonParser.parseString(
            """{"items":[{"id":77,"oid":"CHQ-77","order_date":"2026-12-18","status":"pending","total":"20650"}]}"""
        ).asJsonObject
        val orders = NestJsClientMappers.mapOrders(ordersRaw)
        assertEquals(1, orders.size)
        assertEquals("77", orders.first().id)
        assertEquals("20650", orders.first().totalamt)
    }

    @Test
    fun environment_resolvesPort6284AsIntegratedLab() {
        assertEquals(ApiEnvironment.INTEGRATED_LAB, ApiEnvironment.resolve("http://127.0.0.1:6284/", true))
        assertEquals(ApiEnvironment.INTEGRATED_LAB, ApiEnvironment.resolve("http://10.0.2.2:6284/", true))
        assertEquals(ApiEnvironment.MOCK_LAB, ApiEnvironment.resolve("http://127.0.0.1:18080/", true))
    }

    @Test
    fun liveIntegratedLab_clientAuthCatalogAddressesOrdersWalletAndLogout() {
        Assume.assumeTrue(
            "Skipping live 6284 test unless -DrunNestJsTests=true",
            "true".equals(System.getProperty("runNestJsTests"), ignoreCase = true)
        )
        val portOpen = runCatching { Socket("127.0.0.1", 6284).use { true } }.getOrDefault(false)
        Assume.assumeTrue("Skipping live 6284 test when chasqui-mobile-lab is offline", portOpen)

        val acctFile = listOf(
            File("../../LOCAL-INFRA/.local/mobile-lab/accounts.json"),
            File("../../../LOCAL-INFRA/.local/mobile-lab/accounts.json")
        ).firstOrNull { it.exists() }
        Assume.assumeNotNull("Local synthetic accounts.json required for live 6284 test", acctFile)

        val client = JsonParser.parseString(acctFile!!.readText()).asJsonObject.getAsJsonObject("client")
        var activeToken: String? = null
        val api = NestJsClientMobileService.create("http://127.0.0.1:6284/") { activeToken }

        val docsResp = api.identificationDocuments().execute()
        assertEquals(200, docsResp.code())

        val loginResp = api.login(JsonObject().apply {
            addProperty("mobile", client.get("mobile").asString)
            addProperty("password", client.get("password").asString)
        }).execute()
        assertEquals(200, loginResp.code())
        val loginBody = loginResp.body()!!
        activeToken = loginBody.get("token").asString
        assertFalse(activeToken.isNullOrBlank())
        assertEquals("client", loginBody.get("kind").asString)

        assertEquals(200, api.session().execute().code())

        val profileResp = api.profile().execute()
        assertEquals(200, profileResp.code())
        val walletResp = api.wallet().execute()
        assertEquals(200, walletResp.code())
        val mappedUser = NestJsClientMappers.mapProfileToUser(
            profileResp.body()!!,
            walletResp.body()?.get("balance")?.asString
        )
        assertTrue(mappedUser.id.isNotBlank())
        assertEquals("", mappedUser.password)

        val catResp = api.categories().execute()
        assertEquals(200, catResp.code())
        val (cats, subs) = NestJsClientMappers.mapCategories(catResp.body()!!)
        assertTrue(cats.isNotEmpty())
        assertNotNull(subs)

        val prodResp = api.products(limit = 5).execute()
        assertEquals(200, prodResp.code())
        val prods = NestJsClientMappers.mapProducts(prodResp.body()!!)
        assertTrue(prods.isNotEmpty())

        val areasResp = api.areas(1).execute()
        assertEquals(200, areasResp.code())

        val addrResp = api.addresses().execute()
        assertEquals(200, addrResp.code())
        val addrs = NestJsClientMappers.mapAddresses(addrResp.body())
        assertTrue(addrs.isNotEmpty())

        // Live MariaDB write cycle: create -> update -> delete synthetic address (cleans up after itself)
        val createAddrResp = api.createAddress(JsonObject().apply {
            addProperty("city_id", "1")
            addProperty("hno", "Calle Prueba Android 99-99")
            addProperty("society", "Centro Lab")
            addProperty("area", "Centro")
            addProperty("landmark", "Test automatizado")
            addProperty("type", "Otro")
            addProperty("name", "Direccion Test Android")
        }).execute()
        assertTrue("Expected 200/201 on createAddress, got ${createAddrResp.code()}", createAddrResp.code() in 200..201)
        val createdAddrId = createAddrResp.body()?.get("id")?.asString
        assertFalse(createdAddrId.isNullOrBlank())

        val patchResp = api.updateAddress(createdAddrId!!, JsonObject().apply {
            addProperty("city_id", "1")
            addProperty("hno", "Calle Prueba Android 99-99 Actualizada")
            addProperty("society", "Centro Lab")
            addProperty("area", "Centro")
            addProperty("type", "Otro")
            addProperty("name", "Direccion Test Android")
        }).execute()
        assertEquals(200, patchResp.code())

        val delResp = api.deleteAddress(createdAddrId).execute()
        assertEquals(200, delResp.code())
        assertTrue(delResp.body()?.get("deleted")?.asBoolean == true)

        val orderResp = api.orders(limit = 10).execute()
        assertEquals(200, orderResp.code())
        val orders = NestJsClientMappers.mapOrders(orderResp.body()!!)
        assertTrue(orders.isNotEmpty())

        val firstOrderId = orders.first().id
        val detailResp = api.orderDetail(firstOrderId).execute()
        assertEquals(200, detailResp.code())
        val timelineResp = api.orderTimeline(firstOrderId).execute()
        assertEquals(200, timelineResp.code())

        // Live server-side order quote calculation (read-only, zero orders created)
        val rawAddrEl = addrResp.body()
        val rawAddrArr = when {
            rawAddrEl != null && rawAddrEl.isJsonArray -> rawAddrEl.asJsonArray
            rawAddrEl != null && rawAddrEl.isJsonObject -> rawAddrEl.asJsonObject.getAsJsonArray("items")
                ?: rawAddrEl.asJsonObject.getAsJsonArray("addresses")
            else -> null
        }
        val firstRawAddr = rawAddrArr?.firstOrNull()?.asJsonObject
        val addrCityId = firstRawAddr?.get("city_id")?.takeIf { !it.isJsonNull }?.asInt
            ?: firstRawAddr?.get("cityId")?.takeIf { !it.isJsonNull }?.asInt
            ?: 1
        val addrAreasResp = api.areas(addrCityId).execute()
        assertEquals(200, addrAreasResp.code())
        val areasEl = addrAreasResp.body()
        val areasArr = when {
            areasEl != null && areasEl.isJsonArray -> areasEl.asJsonArray
            areasEl != null && areasEl.isJsonObject -> areasEl.asJsonObject.getAsJsonArray("items")
                ?: areasEl.asJsonObject.getAsJsonArray("areas")
            else -> null
        }
        val firstAreaId = areasArr?.firstOrNull()?.asJsonObject?.get("id")?.asInt ?: 1
        val firstProd = prods.firstOrNull { !it.price.isNullOrEmpty() } ?: prods.first()
        val firstVariant = firstProd.price?.firstOrNull()?.productType?.takeIf { it.isNotBlank() } ?: "Unidad"
        val quoteBody = JsonObject().apply {
            addProperty("address_id", addrs.first().id.toInt())
            addProperty("area_id", firstAreaId)
            addProperty("payment_id", 1)
            addProperty("date", "2030-01-01")
            addProperty("time", "12:00")
            addProperty("timing", "on_delivery")
            val lines = com.google.gson.JsonArray().apply {
                add(JsonObject().apply {
                    addProperty("productId", firstProd.id.toInt())
                    addProperty("variant", firstVariant)
                    addProperty("quantity", 1)
                })
            }
            add("lines", lines)
        }
        val quoteResp = api.quoteOrder(quoteBody).execute()
        assertTrue("Expected 200/201 on quoteOrder (city=$addrCityId area=$firstAreaId prod=${firstProd.id}), got ${quoteResp.code()} ${quoteResp.errorBody()?.string()}", quoteResp.code() in 200..201)
        val quotedTotal = quoteResp.body()?.get("total")?.asDouble
        assertNotNull(quotedTotal)

        // Security & consistency checks on live NestJS 6284
        // 1. Cross-role isolation: client Bearer token must be rejected on rider endpoint
        val rawHttp = okhttp3.OkHttpClient()
        val crossRoleReq = okhttp3.Request.Builder()
            .url("http://127.0.0.1:6284/api/mobile/v1/rider/orders")
            .header("Authorization", "Bearer $activeToken")
            .build()
        rawHttp.newCall(crossRoleReq).execute().use { resp ->
            assertTrue("Expected 401/403 for client token on rider endpoint, got ${resp.code}", resp.code in listOf(401, 403))
        }

        // 2. Owner isolation: non-existent or unauthorized order detail returns 404/403
        val foreignOrderResp = api.orderDetail("999999999").execute()
        assertTrue("Expected 403/404 on non-owned order detail, got ${foreignOrderResp.code()}", foreignOrderResp.code() in listOf(403, 404))

        // 3. Server rejects tampered expected_total with 409 Conflict (without creating an order)
        val tamperedOrder = quoteBody.deepCopy().apply {
            addProperty("expected_total", 1.0)
            addProperty("idempotency_key", "tamper-check-${System.currentTimeMillis()}")
        }
        val tamperedResp = api.createOrder(tamperedOrder).execute()
        assertEquals("Server must reject manipulated expected_total with 409", 409, tamperedResp.code())

        // 4. Recovery request contract validation (synthetic unknown identifier -> 200/400/404)
        val recResp = api.recoveryRequest(JsonObject().apply {
            addProperty("identifier", "0000000000")
        }).execute()
        assertTrue("Expected 200/400/404 on recoveryRequest, got ${recResp.code()}", recResp.code() in listOf(200, 400, 404))

        val notiResp = api.notifications().execute()
        assertEquals(200, notiResp.code())
        val notiEl = notiResp.body()
        val notiArr = when {
            notiEl != null && notiEl.isJsonArray -> notiEl.asJsonArray
            notiEl != null && notiEl.isJsonObject -> notiEl.asJsonObject.getAsJsonArray("items")
                ?: notiEl.asJsonObject.getAsJsonArray("notifications")
            else -> null
        }
        val firstNotiId = notiArr?.firstOrNull()?.asJsonObject?.get("id")?.takeIf { !it.isJsonNull }?.asString
        if (!firstNotiId.isNullOrBlank()) {
            val readResp = api.markNotificationRead(firstNotiId).execute()
            assertEquals(200, readResp.code())
        }

        val logoutResp = api.logout().execute()
        assertEquals(200, logoutResp.code())
        assertTrue(logoutResp.body()!!.get("revoked").asBoolean)

        // Verify token is revoked in MariaDB after logout
        assertEquals(401, api.session().execute().code())
    }
}
