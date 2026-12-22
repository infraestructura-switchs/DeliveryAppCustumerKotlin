package com.freshfastfood.feature.integration

import com.freshfastfood.model.Address
import com.freshfastfood.model.CatItem
import com.freshfastfood.model.OrderDatum
import com.freshfastfood.model.Price
import com.freshfastfood.model.ProductItem
import com.freshfastfood.model.SubcatItem
import com.freshfastfood.model.User
import com.google.gson.Gson
import com.google.gson.JsonArray
import com.google.gson.JsonElement
import com.google.gson.JsonObject

/**
 * Pure mappers from NestJS /api/mobile/v1 JSON payloads to Android Customer domain models.
 */
object NestJsClientMappers {

    private val gson = Gson()

    private fun str(obj: JsonObject?, key: String): String {
        if (obj == null || !obj.has(key) || obj.get(key).isJsonNull) return ""
        return runCatching { obj.get(key).asString }.getOrDefault("")
    }

    fun mapProfileToUser(profile: JsonObject, walletBalance: String? = null): User = User().apply {
        id = str(profile, "id")
        name = str(profile, "name")
        mobile = str(profile, "mobile")
        email = str(profile, "email")
        status = str(profile, "status")
        wallet = walletBalance ?: "0"
        password = "" // Security M03: never store plaintext password
    }

    fun mapCategories(raw: JsonObject): Pair<List<CatItem>, List<SubcatItem>> {
        val cats = buildList {
            val arr = raw.get("categories")?.takeIf { it.isJsonArray }?.asJsonArray
            if (arr != null) {
                for (i in 0 until arr.size()) {
                    val obj = arr.get(i)?.takeIf { it.isJsonObject }?.asJsonObject ?: continue
                    add(CatItem().apply {
                        id = str(obj, "id")
                        catname = str(obj, "catname")
                        catimg = str(obj, "catimg")
                    })
                }
            }
        }
        val subs = buildList {
            val arr = raw.get("subcategories")?.takeIf { it.isJsonArray }?.asJsonArray
            if (arr != null) {
                for (i in 0 until arr.size()) {
                    val obj = arr.get(i)?.takeIf { it.isJsonObject }?.asJsonObject ?: continue
                    add(SubcatItem().apply {
                        id = str(obj, "id")
                        catId = str(obj, "cat_id")
                        name = str(obj, "name")
                        img = str(obj, "img")
                    })
                }
            }
        }
        return cats to subs
    }

    fun mapProducts(raw: JsonObject): List<ProductItem> {
        val arr = raw.get("items")?.takeIf { it.isJsonArray }?.asJsonArray ?: return emptyList()
        return buildList {
            for (i in 0 until arr.size()) {
                val obj = arr.get(i)?.takeIf { it.isJsonObject }?.asJsonObject ?: continue
                val pricesArr = JsonArray()
                val variants = obj.get("variants")?.takeIf { it.isJsonArray }?.asJsonArray
                if (variants != null && variants.size() > 0) {
                    for (j in 0 until variants.size()) {
                        val v = variants.get(j)?.takeIf { it.isJsonObject }?.asJsonObject ?: continue
                        pricesArr.add(JsonObject().apply {
                            addProperty("product_type", str(v, "variant").ifBlank { str(v, "label") })
                            addProperty("product_price", str(v, "price"))
                        })
                    }
                } else if (str(obj, "pprice").isNotBlank()) {
                    pricesArr.add(JsonObject().apply {
                        addProperty("product_type", str(obj, "pgms").ifBlank { "Unidad" })
                        addProperty("product_price", str(obj, "pprice"))
                    })
                }
                val normalized = JsonObject().apply {
                    addProperty("id", str(obj, "id"))
                    addProperty("product_name", str(obj, "pname"))
                    addProperty("seller_name", str(obj, "sname"))
                    addProperty("short_desc", str(obj, "psdesc"))
                    addProperty("product_image", str(obj, "pimg"))
                    addProperty("discount", str(obj, "discount").toIntOrNull() ?: 0)
                    add("price", pricesArr)
                }
                gson.fromJson(normalized, ProductItem::class.java)?.let { add(it) }
            }
        }
    }

    fun mapAddresses(raw: JsonElement?): List<Address> {
        val arr: JsonArray = raw?.takeIf { it.isJsonArray }?.asJsonArray ?: return emptyList()
        return buildList {
            for (i in 0 until arr.size()) {
                val obj = arr.get(i)?.takeIf { it.isJsonObject }?.asJsonObject ?: continue
                add(Address().apply {
                    id = str(obj, "id")
                    cityId = str(obj, "city_id")
                    hno = str(obj, "hno")
                    society = str(obj, "society")
                    area = str(obj, "area")
                    landmark = str(obj, "landmark")
                    type = str(obj, "type")
                    name = str(obj, "name")
                    val charge = str(obj, "delivery_charge").ifBlank { str(obj, "dcharge") }
                    charge.toFloatOrNull()?.let { deliveryCharge = it }
                })
            }
        }
    }

    fun mapOrders(raw: JsonObject): List<OrderDatum> {
        val arr = raw.get("items")?.takeIf { it.isJsonArray }?.asJsonArray ?: return emptyList()
        return buildList {
            for (i in 0 until arr.size()) {
                val obj = arr.get(i)?.takeIf { it.isJsonObject }?.asJsonObject ?: continue
                add(OrderDatum().apply {
                    id = str(obj, "id")
                    oid = str(obj, "oid")
                    orderDate = str(obj, "order_date")
                    status = str(obj, "status")
                    totalamt = str(obj, "total")
                })
            }
        }
    }
}
