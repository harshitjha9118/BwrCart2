package com.example.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Headers
import retrofit2.http.POST
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class SupabaseSignInRequest(
    val email: String,
    val password: String
)

@JsonClass(generateAdapter = true)
data class SupabaseSignUpRequest(
    val email: String,
    val password: String,
    val data: Map<String, String> = emptyMap()
)

@JsonClass(generateAdapter = true)
data class SupabaseRecoverRequest(
    val email: String
)

@JsonClass(generateAdapter = true)
data class SupabaseAuthUserDto(
    val id: String = "",
    val email: String? = null,
    @Json(name = "user_metadata") val userMetadata: Map<String, Any>? = null
)

@JsonClass(generateAdapter = true)
data class SupabaseAuthResponseDto(
    @Json(name = "access_token") val accessToken: String? = null,
    val user: SupabaseAuthUserDto? = null
)

@JsonClass(generateAdapter = true)
data class SupabaseOrderInsertDto(
    val id: String,
    @Json(name = "idempotency_key") val idempotencyKey: String,
    @Json(name = "user_id") val userId: String,
    @Json(name = "store_id") val storeId: String,
    @Json(name = "store_name") val storeName: String,
    @Json(name = "subtotal_inr") val subtotalInr: Int,
    @Json(name = "delivery_charge_inr") val deliveryChargeInr: Int,
    @Json(name = "total_inr") val totalInr: Int,
    @Json(name = "address_summary") val addressSummary: String,
    @Json(name = "customer_name") val customerName: String,
    @Json(name = "customer_phone") val customerPhone: String,
    @Json(name = "payment_method") val paymentMethod: String,
    val status: String
)

@JsonClass(generateAdapter = true)
data class SupabaseReviewInsertDto(
    @Json(name = "order_id") val orderId: String,
    @Json(name = "user_id") val userId: String,
    val stars: Int,
    val comment: String
)

@JsonClass(generateAdapter = true)
data class SupabaseDeviceTokenDto(
    @Json(name = "user_id") val userId: String,
    @Json(name = "fcm_token") val fcmToken: String,
    val platform: String = "android"
)

interface SupabaseApiService {
    @POST("auth/v1/token?grant_type=password")
    suspend fun signInWithPassword(
        @Header("apikey") apiKey: String,
        @Body request: SupabaseSignInRequest
    ): Response<SupabaseAuthResponseDto>

    @POST("auth/v1/signup")
    suspend fun signUp(
        @Header("apikey") apiKey: String,
        @Body request: SupabaseSignUpRequest
    ): Response<SupabaseAuthResponseDto>

    @POST("auth/v1/recover")
    suspend fun recoverPassword(
        @Header("apikey") apiKey: String,
        @Body request: SupabaseRecoverRequest
    ): Response<Unit>

    @Headers("Prefer: return=minimal")
    @POST("rest/v1/orders")
    suspend fun createOrder(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearerToken: String,
        @Body payload: SupabaseOrderInsertDto
    ): Response<Unit>

    @Headers("Prefer: return=minimal")
    @POST("rest/v1/order_reviews")
    suspend fun submitReview(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearerToken: String,
        @Body payload: SupabaseReviewInsertDto
    ): Response<Unit>

    @Headers("Prefer: resolution=merge-duplicates,return=minimal")
    @POST("rest/v1/device_tokens")
    suspend fun upsertDeviceToken(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearerToken: String,
        @Body payload: SupabaseDeviceTokenDto
    ): Response<Unit>

    @GET("rest/v1/stores")
    suspend fun pingCatalog(
        @Header("apikey") apiKey: String,
        @Query("select") select: String = "id",
        @Query("limit") limit: Int = 1
    ): Response<List<Map<String, Any>>>
}

object SupabaseClientFactory {
    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    fun createIfConfigured(): SupabaseApiService? {
        if (!SupabaseConfig.isConfigured) return null
        val client = OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .build()
        return Retrofit.Builder()
            .baseUrl("${SupabaseConfig.baseUrl}/")
            .client(client)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(SupabaseApiService::class.java)
    }
}
