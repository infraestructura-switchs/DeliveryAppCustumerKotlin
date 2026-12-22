package com.freshfastfood.core.network

import com.google.gson.JsonElement
import com.google.gson.JsonObject
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Call
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

/**
 * Retrofit contract for CHASQUI NestJS Mobile API v1 (/api/mobile/v1/client, /catalog, /coverage).
 * Activated strictly in INTEGRATED_LAB (e.g. http://127.0.0.1:6284/ or http://10.0.2.2:6284/).
 * MOCK_LAB (http://127.0.0.1:18080/) remains untouched on UserService.
 */
interface NestJsClientMobileService {

    @GET("api/mobile/v1/identification-documents")
    fun identificationDocuments(): Call<JsonElement>

    @POST("api/mobile/v1/client/login")
    fun login(@Body body: JsonObject): Call<JsonObject>

    @GET("api/mobile/v1/client/session")
    fun session(): Call<JsonObject>

    @POST("api/mobile/v1/client/logout")
    fun logout(@Body body: JsonObject = JsonObject()): Call<JsonObject>

    @POST("api/mobile/v1/client/password")
    fun changePassword(@Body body: JsonObject): Call<JsonObject>

    @POST("api/mobile/v1/client/register")
    fun register(@Body body: JsonObject): Call<JsonObject>

    @POST("api/mobile/v1/client/register/verify")
    fun verifyRegister(@Body body: JsonObject): Call<JsonObject>

    @POST("api/mobile/v1/client/recovery/request")
    fun recoveryRequest(@Body body: JsonObject): Call<JsonObject>

    @POST("api/mobile/v1/client/recovery/confirm")
    fun recoveryConfirm(@Body body: JsonObject): Call<JsonObject>

    @GET("api/mobile/v1/client/profile")
    fun profile(): Call<JsonObject>

    @GET("api/mobile/v1/client/wallet")
    fun wallet(): Call<JsonObject>

    @GET("api/mobile/v1/catalog/categories")
    fun categories(): Call<JsonObject>

    @GET("api/mobile/v1/catalog/products")
    fun products(
        @Query("limit") limit: Int = 20,
        @Query("offset") offset: Int = 0,
        @Query("category_id") categoryId: Int? = null,
        @Query("subcategory_id") subcategoryId: Int? = null,
        @Query("search") search: String? = null
    ): Call<JsonObject>

    @GET("api/mobile/v1/coverage/areas")
    fun areas(@Query("city_id") cityId: Int): Call<JsonElement>

    @GET("api/mobile/v1/client/addresses")
    fun addresses(): Call<JsonElement>

    @POST("api/mobile/v1/client/addresses")
    fun createAddress(@Body body: JsonObject): Call<JsonObject>

    @PATCH("api/mobile/v1/client/addresses/{id}")
    fun updateAddress(@Path("id") id: String, @Body body: JsonObject): Call<JsonObject>

    @DELETE("api/mobile/v1/client/addresses/{id}")
    fun deleteAddress(@Path("id") id: String): Call<JsonObject>

    @GET("api/mobile/v1/client/orders")
    fun orders(
        @Query("limit") limit: Int = 20,
        @Query("offset") offset: Int = 0
    ): Call<JsonObject>

    @GET("api/mobile/v1/client/orders/{id}")
    fun orderDetail(@Path("id") id: String): Call<JsonObject>

    @GET("api/mobile/v1/client/orders/{id}/timeline")
    fun orderTimeline(@Path("id") id: String): Call<JsonObject>

    @POST("api/mobile/v1/client/orders/quote")
    fun quoteOrder(@Body body: JsonObject): Call<JsonObject>

    @POST("api/mobile/v1/client/orders")
    fun createOrder(@Body body: JsonObject): Call<JsonObject>

    @GET("api/mobile/v1/client/notifications")
    fun notifications(): Call<JsonElement>

    @POST("api/mobile/v1/client/notifications/{id}/read")
    fun markNotificationRead(@Path("id") id: String, @Body body: JsonObject = JsonObject()): Call<JsonObject>

    companion object {
        fun create(baseUrl: String, tokenProvider: () -> String?): NestJsClientMobileService =
            create(
                baseUrl = baseUrl,
                isDebug = com.freshfastfood.BuildConfig.DEBUG,
                onUnauthorized = null,
                tokenProvider = tokenProvider
            )

        fun create(
            baseUrl: String,
            isDebug: Boolean,
            onUnauthorized: (() -> Unit)? = null,
            tokenProvider: () -> String?
        ): NestJsClientMobileService {
            val normalized = if (baseUrl.endsWith("/")) baseUrl else "$baseUrl/"
            val logging = HttpLoggingInterceptor().apply {
                redactHeader("Authorization")
                redactHeader("X-Session-Token")
                redactHeader("Cookie")
                redactHeader("Set-Cookie")
                level = if (isDebug) HttpLoggingInterceptor.Level.BASIC else HttpLoggingInterceptor.Level.NONE
            }
            val client = OkHttpClient.Builder()
                .connectTimeout(20, TimeUnit.SECONDS)
                .readTimeout(20, TimeUnit.SECONDS)
                .writeTimeout(20, TimeUnit.SECONDS)
                .addInterceptor { chain ->
                    val origReq = chain.request()
                    val builder: Request.Builder = origReq.newBuilder()
                        .header("Accept", "application/json")
                    val token = tokenProvider()?.trim().orEmpty()
                    val hasAuth = token.isNotEmpty()
                    if (hasAuth) {
                        builder.header("Authorization", "Bearer $token")
                    }
                    val resp = chain.proceed(builder.build())
                    val path = origReq.url.encodedPath.lowercase()
                    val isAuthRoute = path.endsWith("/login") || path.endsWith("/logout") || path.contains("/recovery/")
                    if (resp.code == 401 && hasAuth && !isAuthRoute) {
                        if (onUnauthorized != null) {
                            onUnauthorized.invoke()
                        } else {
                            AuthSessionCoordinator.handleHttpStatus(401, hasAuthHeader = true, isAuthEndpoint = false)
                        }
                    }
                    resp
                }
                .addInterceptor(logging)
                .build()

            return Retrofit.Builder()
                .baseUrl(normalized)
                .addConverterFactory(GsonConverterFactory.create())
                .client(client)
                .build()
                .create(NestJsClientMobileService::class.java)
        }
    }
}
