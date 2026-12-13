package `in`.bwrcart.core.network

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import `in`.bwrcart.core.model.AppSettingsDto
import `in`.bwrcart.core.model.BoundaryPointDto
import `in`.bwrcart.core.model.CodDepositDto
import `in`.bwrcart.core.model.DeliveryBoundaryDto
import `in`.bwrcart.core.model.OrderDto
import `in`.bwrcart.core.model.OrderReviewDto
import `in`.bwrcart.core.model.ProductDto
import `in`.bwrcart.core.model.ProfileDto
import `in`.bwrcart.core.model.RiderLiveDto
import `in`.bwrcart.core.model.RiderSettlementDto
import `in`.bwrcart.core.model.ShopDto
import `in`.bwrcart.core.model.TrackMyRiderDto
import okhttp3.RequestBody
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Headers
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

@JsonClass(generateAdapter = true)
data class AuthPasswordRequest(val email: String, val password: String)

@JsonClass(generateAdapter = true)
data class AuthSignUpRequest(
    val email: String,
    val password: String,
    val data: Map<String, String> = emptyMap()
)

@JsonClass(generateAdapter = true)
data class AuthRefreshRequest(@Json(name = "refresh_token") val refreshToken: String)

@JsonClass(generateAdapter = true)
data class AuthRecoverRequest(val email: String)

@JsonClass(generateAdapter = true)
data class AuthUserPayload(
    val id: String = "",
    val email: String? = null,
    @Json(name = "user_metadata") val userMetadata: Map<String, Any>? = null
)

@JsonClass(generateAdapter = true)
data class AuthTokenResponse(
    @Json(name = "access_token") val accessToken: String? = null,
    @Json(name = "refresh_token") val refreshToken: String? = null,
    val user: AuthUserPayload? = null
)

@JsonClass(generateAdapter = true)
data class PlaceLocalOrderItemParam(
    @Json(name = "id") val productId: String,
    @Json(name = "qty") val quantity: Int
)

@JsonClass(generateAdapter = true)
data class PlaceLocalOrderRpcRequest(
    @Json(name = "p_items") val items: List<PlaceLocalOrderItemParam>,
    @Json(name = "p_name") val customerName: String,
    @Json(name = "p_phone") val customerPhone: String,
    @Json(name = "p_address") val address: String,
    @Json(name = "p_lat") val deliveryLat: Double,
    @Json(name = "p_lng") val deliveryLng: Double
)

@JsonClass(generateAdapter = true)
data class InDeliveryAreaRpcRequest(
    @Json(name = "lat") val lat: Double,
    @Json(name = "lng") val lng: Double
)

@JsonClass(generateAdapter = true)
data class SaveBoundaryRpcRequest(
    @Json(name = "p_polygon") val polygon: List<List<Double>>
)

@JsonClass(generateAdapter = true)
data class ReportRiderRpcRequest(
    @Json(name = "p_online") val isOnline: Boolean,
    @Json(name = "p_lat") val lat: Double?,
    @Json(name = "p_lng") val lng: Double?,
)

@JsonClass(generateAdapter = true)
data class RespondDeliveryRpcRequest(
    @Json(name = "p_id") val orderId: String,
    @Json(name = "p_accept") val accept: Boolean
)

@JsonClass(generateAdapter = true)
data class AdvanceOrderRpcRequest(
    @Json(name = "p_id") val orderId: String,
    @Json(name = "p_status") val nextStatus: String,
    @Json(name = "p_rider") val rider: String? = null
)

@JsonClass(generateAdapter = true)
data class OrderIdRpcRequest(
    @Json(name = "p_id") val orderId: String
)

@JsonClass(generateAdapter = true)
data class ReviewOrderRpcRequest(
    @Json(name = "p_id") val orderId: String,
    @Json(name = "p_rating") val stars: Int,
    @Json(name = "p_review") val comment: String
)

@JsonClass(generateAdapter = true)
data class SettlementRpcRequest(
    @Json(name = "p_rider") val riderId: String,
    @Json(name = "p_amount") val amountInr: Int,
    @Json(name = "p_reference") val transactionRef: String
)

@JsonClass(generateAdapter = true)
data class PushTokenRpcRequest(@Json(name = "p_token") val token: String)

@JsonClass(generateAdapter = true)
data class ConfirmDeliveryRequest(@Json(name = "p_id") val id: String, @Json(name = "p_code") val code: String)

@JsonClass(generateAdapter = true)
data class ManageRiderEdgeRequest(
    val action: String,
    @Json(name = "rider_id") val riderId: String? = null,
    val email: String? = null,
    val password: String? = null,
    @Json(name = "full_name") val fullName: String? = null,
    val name: String? = fullName,
    val phone: String? = null,
    @Json(name = "vehicle_info") val vehicleInfo: String? = null,
    @Json(name = "is_active") val isActive: Boolean? = null
)

@JsonClass(generateAdapter = true)
data class ManageRiderEdgeResponse(
    val ok: Boolean = false,
    val id: String? = null,
    @Json(name = "rider_id") val riderId: String? = null,
    val error: String? = null
)

interface SupabaseEcosystemApi {

    // -------- AUTH --------
    @POST("auth/v1/token?grant_type=password")
    suspend fun signInWithPassword(
        @Header("apikey") apiKey: String,
        @Body body: AuthPasswordRequest
    ): Response<AuthTokenResponse>

    @POST("auth/v1/signup")
    suspend fun signUp(
        @Header("apikey") apiKey: String,
        @Body body: AuthSignUpRequest
    ): Response<AuthTokenResponse>

    @POST("auth/v1/token?grant_type=refresh_token")
    suspend fun refreshSession(
        @Header("apikey") apiKey: String,
        @Body body: AuthRefreshRequest
    ): Response<AuthTokenResponse>

    @POST("auth/v1/recover")
    suspend fun recoverPassword(
        @Header("apikey") apiKey: String,
        @Body body: AuthRecoverRequest
    ): Response<Unit>

    @POST("auth/v1/logout?scope=local")
    suspend fun signOut(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String
    ): Response<Unit>

    // -------- PROFILES --------
    @GET("rest/v1/profiles")
    suspend fun getProfiles(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String,
        @Query("id") idFilter: String? = null,
        @Query("role") roleFilter: String? = null,
        @Query("order") order: String = "id.asc"
    ): Response<List<ProfileDto>>

    @Headers("Prefer: return=representation")
    @PATCH("rest/v1/profiles")
    suspend fun updateProfile(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String,
        @Query("id") idFilter: String,
        @Body updates: Map<String, @JvmSuppressWildcards Any?>
    ): Response<List<ProfileDto>>

    // -------- SHOPS --------
    @GET("rest/v1/shops")
    suspend fun getShops(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String?,
        @Query("active") activeFilter: String? = null,
        @Query("order") order: String = "id.asc"
    ): Response<List<ShopDto>>

    @Headers("Prefer: return=representation")
    @POST("rest/v1/shops")
    suspend fun createShop(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String,
        @Body payload: Map<String, @JvmSuppressWildcards Any?>
    ): Response<List<ShopDto>>

    @Headers("Prefer: return=representation")
    @PATCH("rest/v1/shops")
    suspend fun updateShop(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String,
        @Query("id") idFilter: String,
        @Body updates: Map<String, @JvmSuppressWildcards Any?>
    ): Response<List<ShopDto>>

    // -------- PRODUCTS --------
    @GET("rest/v1/products")
    suspend fun getProducts(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String?,
        @Query("shop_id") shopFilter: String? = null,
        @Query("available") activeFilter: String? = null,
        @Query("order") order: String = "id.asc"
    ): Response<List<ProductDto>>

    @Headers("Prefer: return=representation")
    @POST("rest/v1/products")
    suspend fun createProduct(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String,
        @Body payload: Map<String, @JvmSuppressWildcards Any?>
    ): Response<List<ProductDto>>

    @Headers("Prefer: return=representation")
    @PATCH("rest/v1/products")
    suspend fun updateProducts(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String,
        @Query("id") idFilter: String? = null,
        @Query("shop_id") shopFilter: String? = null,
        @Body updates: Map<String, @JvmSuppressWildcards Any?>
    ): Response<List<ProductDto>>

    // -------- ORDERS --------
    @GET("rest/v1/orders")
    suspend fun getOrders(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String,
        @Query("id") idFilter: String? = null,
        @Query("customer_id") customerFilter: String? = null,
        @Query("rider_id") riderFilter: String? = null,
        @Query("status") statusFilter: String? = null,
        @Query("order") order: String = "created_at.desc"
    ): Response<List<OrderDto>>

    // -------- SETTINGS, BOUNDARY, RIDER LIVE, FINANCIALS, REVIEWS --------
    @GET("rest/v1/settings")
    suspend fun getSettings(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String?,
        @Query("id") idFilter: String = "eq.1"
    ): Response<List<AppSettingsDto>>

    @Headers("Prefer: return=representation")
    @PATCH("rest/v1/settings")
    suspend fun updateSettings(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String,
        @Query("id") idFilter: String = "eq.1",
        @Body updates: Map<String, @JvmSuppressWildcards Any?>
    ): Response<List<AppSettingsDto>>

    @GET("rest/v1/delivery_boundary")
    suspend fun getDeliveryBoundary(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String?,
        @Query("id") idFilter: String = "eq.1"
    ): Response<List<DeliveryBoundaryDto>>

    @GET("rest/v1/rider_live")
    suspend fun getRiderLive(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String,
        @Query("rider_id") riderFilter: String? = null
    ): Response<List<RiderLiveDto>>

    @GET("rest/v1/rider_settlements")
    suspend fun getRiderSettlements(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String,
        @Query("rider_id") riderFilter: String? = null,
        @Query("order") order: String = "created_at.desc"
    ): Response<List<RiderSettlementDto>>

    @GET("rest/v1/cod_deposits")
    suspend fun getCodDeposits(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String,
        @Query("rider_id") riderFilter: String? = null,
        @Query("order") order: String = "created_at.desc"
    ): Response<List<CodDepositDto>>

    @GET("rest/v1/order_reviews")
    suspend fun getOrderReviews(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String,
        @Query("order") order: String = "created_at.desc"
    ): Response<List<OrderReviewDto>>

    // -------- SUPABASE STORAGE UPLOAD --------
    @Headers("x-upsert: true")
    @POST("storage/v1/object/{bucket}/{path}")
    suspend fun uploadStorageObject(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String,
        @Header("Content-Type") contentType: String,
        @Path("bucket") bucket: String,
        @Path(value = "path", encoded = true) objectPath: String,
        @Body fileBody: RequestBody
    ): Response<Map<String, Any>>

    // -------- EDGE FUNCTION: manage-rider --------
    @POST("functions/v1/manage-rider")
    suspend fun invokeManageRider(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String,
        @Body payload: ManageRiderEdgeRequest
    ): Response<ManageRiderEdgeResponse>

    @POST("rest/v1/rpc/available_delivery_offers")
    suspend fun offers(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String,
        @Body payload: Map<String, String> = emptyMap()
    ): Response<List<OrderDto>>

    @POST("rest/v1/rpc/claim_delivery_offer")
    suspend fun claimOffer(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String,
        @Body payload: RespondDeliveryRpcRequest
    ): Response<ResponseBody>

    @POST("rest/v1/rpc/my_delivery_otp")
    suspend fun deliveryCode(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String,
        @Body payload: OrderIdRpcRequest
    ): Response<String>

    @POST("rest/v1/rpc/confirm_delivery_otp")
    suspend fun confirmDelivery(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String,
        @Body payload: ConfirmDeliveryRequest
    ): Response<Boolean>

    @POST("rest/v1/rpc/place_local_order")
    suspend fun rpcPlaceLocalOrder(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String,
        @Body payload: PlaceLocalOrderRpcRequest
    ): Response<Long>

    @POST("rest/v1/rpc/in_delivery_area")
    suspend fun rpcInDeliveryArea(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String?,
        @Body payload: InDeliveryAreaRpcRequest
    ): Response<Boolean>

    @POST("rest/v1/rpc/save_delivery_boundary")
    suspend fun rpcSaveDeliveryBoundary(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String,
        @Body payload: SaveBoundaryRpcRequest
    ): Response<ResponseBody>

    @POST("rest/v1/rpc/report_rider")
    suspend fun rpcReportRider(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String,
        @Body payload: ReportRiderRpcRequest
    ): Response<ResponseBody>

    @POST("rest/v1/rpc/respond_delivery")
    suspend fun rpcRespondDelivery(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String,
        @Body payload: RespondDeliveryRpcRequest
    ): Response<ResponseBody>

    @POST("rest/v1/rpc/advance_order")
    suspend fun rpcAdvanceOrder(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String,
        @Body payload: AdvanceOrderRpcRequest
    ): Response<ResponseBody>

    @POST("rest/v1/rpc/track_my_rider")
    suspend fun rpcTrackMyRider(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String,
        @Body payload: OrderIdRpcRequest
    ): Response<List<TrackMyRiderDto>>

    @POST("rest/v1/rpc/cancel_customer_order")
    suspend fun rpcCancelCustomerOrder(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String,
        @Body payload: OrderIdRpcRequest
    ): Response<ResponseBody>

    @POST("rest/v1/rpc/review_order")
    suspend fun rpcReviewOrder(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String,
        @Body payload: ReviewOrderRpcRequest
    ): Response<ResponseBody>

    @POST("rest/v1/rpc/record_rider_settlement")
    suspend fun rpcRecordRiderSettlement(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String,
        @Body payload: SettlementRpcRequest
    ): Response<ResponseBody>

    @POST("rest/v1/rpc/record_cod_deposit")
    suspend fun rpcRecordCodDeposit(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String,
        @Body payload: SettlementRpcRequest
    ): Response<ResponseBody>

    @POST("rest/v1/rpc/register_push_token")
    suspend fun rpcRegisterPushToken(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String,
        @Body payload: PushTokenRpcRequest
    ): Response<ResponseBody>

    @POST("rest/v1/rpc/unregister_push_token")
    suspend fun rpcUnregisterPushToken(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String,
        @Body payload: PushTokenRpcRequest
    ): Response<ResponseBody>
}
