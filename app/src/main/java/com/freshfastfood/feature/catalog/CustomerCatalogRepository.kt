package com.freshfastfood.feature.catalog

import com.freshfastfood.core.result.AppResult
import com.freshfastfood.core.result.ErrorKind
import com.freshfastfood.model.ProductItem
import com.freshfastfood.model.ReletedProduct
import com.freshfastfood.retrofit.APIClient
import com.freshfastfood.retrofit.ApiErrorMapper
import com.google.gson.Gson
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.net.SocketTimeoutException

interface CustomerCatalogRepository {
    suspend fun getRelatedProducts(productId: String, catId: String, subcatId: String): AppResult<List<ProductItem>>
}

class RemoteCustomerCatalogRepository(
    private val gson: Gson = Gson()
) : CustomerCatalogRepository {

    override suspend fun getRelatedProducts(
        productId: String,
        catId: String,
        subcatId: String
    ): AppResult<List<ProductItem>> = withContext(Dispatchers.IO) {
        try {
            val body = JsonObject().apply {
                addProperty("pid", productId)
                addProperty("cid", catId)
                addProperty("sid", subcatId)
            }
            val response = APIClient.getInterface().related(body).execute()
            val raw = response.body() ?: response.errorBody()?.string()?.let {
                runCatching { JsonParser.parseString(it).asJsonObject }.getOrNull()
            }
            if (raw == null) {
                return@withContext AppResult.Error("Sin respuesta del servidor.", ErrorKind.SERVER, response.code())
            }
            val parsed = gson.fromJson(raw, ReletedProduct::class.java)
            AppResult.Success(parsed?.data.orEmpty())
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
