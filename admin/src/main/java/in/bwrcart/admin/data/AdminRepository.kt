package `in`.bwrcart.admin.data

import `in`.bwrcart.core.model.ApiResult
import `in`.bwrcart.core.model.AppSettingsDto
import `in`.bwrcart.core.model.AuthSession
import `in`.bwrcart.core.model.BoundaryPointDto
import `in`.bwrcart.core.model.CodDepositDto
import `in`.bwrcart.core.model.OrderDto
import `in`.bwrcart.core.model.OrderReviewDto
import `in`.bwrcart.core.model.ProductDto
import `in`.bwrcart.core.model.ProfileDto
import `in`.bwrcart.core.model.RiderLiveDto
import `in`.bwrcart.core.model.RiderSettlementDto
import `in`.bwrcart.core.model.ShopDto
import `in`.bwrcart.core.model.UserRole
import `in`.bwrcart.core.network.ManageRiderEdgeRequest
import `in`.bwrcart.core.network.SaveBoundaryRpcRequest
import `in`.bwrcart.core.network.SettlementRpcRequest
import `in`.bwrcart.core.network.SupabaseGateway
import kotlinx.coroutines.flow.Flow

data class AdminDashboardSnapshot(
    val orders: List<OrderDto>,
    val shops: List<ShopDto>,
    val products: List<ProductDto>,
    val profiles: List<ProfileDto>,
    val riderLive: List<RiderLiveDto>,
    val settlements: List<RiderSettlementDto>,
    val codDeposits: List<CodDepositDto>,
    val reviews: List<OrderReviewDto>,
    val settings: AppSettingsDto,
    val boundaryPolygon: List<BoundaryPointDto>
)

class AdminRepository(private val gateway: SupabaseGateway) {

    val sessionFlow: Flow<AuthSession> = gateway.sessionStorage.sessionFlow
    val isConfigured: Boolean get() = gateway.config.isConfigured

    suspend fun signInAdmin(email: String, password: String): ApiResult<AuthSession> =
        gateway.signInWithRoleCheck(email, password, UserRole.ADMIN)

    suspend fun recoverPassword(email: String): ApiResult<String> =
        gateway.recoverPassword(email)

    suspend fun verifyActiveAdminSession(): ApiResult<AuthSession> =
        gateway.verifyActiveSessionForRole(UserRole.ADMIN)

    suspend fun signOutAdmin() = gateway.signOutAndCleanup()

    suspend fun syncAllAdminData(): ApiResult<AdminDashboardSnapshot> {
        val service = gateway.api ?: return ApiResult.Error("Backend unavailable.")
        val ordersRes = gateway.authorizedCall { bearer ->
            service.getOrders(apiKey = gateway.config.supabaseAnonKey, bearer = bearer)
        }
        val orders = when (ordersRes) {
            is ApiResult.Success -> ordersRes.data
            is ApiResult.Error -> return ordersRes
        }

        val shopsRes = gateway.authorizedCall { bearer ->
            service.getShops(apiKey = gateway.config.supabaseAnonKey, bearer = bearer)
        }
        val productsRes = gateway.authorizedCall { bearer ->
            service.getProducts(apiKey = gateway.config.supabaseAnonKey, bearer = bearer)
        }
        val profilesRes = gateway.authorizedCall { bearer ->
            service.getProfiles(apiKey = gateway.config.supabaseAnonKey, bearer = bearer)
        }
        val liveRes = gateway.authorizedCall { bearer ->
            service.getRiderLive(apiKey = gateway.config.supabaseAnonKey, bearer = bearer)
        }
        val settlementsRes = gateway.authorizedCall { bearer ->
            service.getRiderSettlements(apiKey = gateway.config.supabaseAnonKey, bearer = bearer)
        }
        val codRes = gateway.authorizedCall { bearer ->
            service.getCodDeposits(apiKey = gateway.config.supabaseAnonKey, bearer = bearer)
        }
        val reviewsRes = gateway.authorizedCall { bearer ->
            service.getOrderReviews(apiKey = gateway.config.supabaseAnonKey, bearer = bearer)
        }
        val settingsRes = gateway.authorizedCall { bearer ->
            service.getSettings(apiKey = gateway.config.supabaseAnonKey, bearer = bearer)
        }
        val boundaryRes = gateway.authorizedCall { bearer ->
            service.getDeliveryBoundary(apiKey = gateway.config.supabaseAnonKey, bearer = bearer)
        }

        return ApiResult.Success(
            AdminDashboardSnapshot(
                orders = orders,
                shops = (shopsRes as? ApiResult.Success)?.data.orEmpty(),
                products = (productsRes as? ApiResult.Success)?.data.orEmpty(),
                profiles = (profilesRes as? ApiResult.Success)?.data.orEmpty(),
                riderLive = (liveRes as? ApiResult.Success)?.data.orEmpty(),
                settlements = (settlementsRes as? ApiResult.Success)?.data.orEmpty(),
                codDeposits = (codRes as? ApiResult.Success)?.data.orEmpty(),
                reviews = (reviewsRes as? ApiResult.Success)?.data.orEmpty(),
                settings = (settingsRes as? ApiResult.Success)?.data?.firstOrNull() ?: AppSettingsDto(),
                boundaryPolygon = (boundaryRes as? ApiResult.Success)?.data?.firstOrNull()?.polygonJson.orEmpty()
            )
        )
    }

    suspend fun uploadImage(bucket: String, path: String, bytes: ByteArray, mimeType: String): ApiResult<String> =
        gateway.uploadImageBytes(bucket, path, bytes, mimeType)

    // -------- SHOP MANAGEMENT --------
    suspend fun saveShop(shopId: String?, fields: Map<String, Any?>): ApiResult<ShopDto> {
        val service = gateway.api ?: return ApiResult.Error("Backend unavailable.")
        val res = gateway.authorizedCall { bearer ->
            if (shopId.isNullOrBlank()) {
                service.createShop(gateway.config.supabaseAnonKey, bearer, fields)
            } else {
                service.updateShop(gateway.config.supabaseAnonKey, bearer, "eq.$shopId", fields)
            }
        }
        return when (res) {
            is ApiResult.Success -> res.data.firstOrNull()?.let { ApiResult.Success(it) }
                ?: ApiResult.Error("Shop saved but server returned empty row.")
            is ApiResult.Error -> res
        }
    }

    // -------- PRODUCT MANAGEMENT --------
    suspend fun saveProduct(productId: String?, fields: Map<String, Any?>): ApiResult<ProductDto> {
        val service = gateway.api ?: return ApiResult.Error("Backend unavailable.")
        val res = gateway.authorizedCall { bearer ->
            if (productId.isNullOrBlank()) {
                service.createProduct(gateway.config.supabaseAnonKey, bearer, fields)
            } else {
                service.updateProducts(gateway.config.supabaseAnonKey, bearer, idFilter = "eq.$productId", updates = fields)
            }
        }
        return when (res) {
            is ApiResult.Success -> res.data.firstOrNull()?.let { ApiResult.Success(it) }
                ?: ApiResult.Error("Product saved but server returned empty row.")
            is ApiResult.Error -> res
        }
    }

    suspend fun bulkUpdateShopStock(shopId: String, inStock: Boolean): ApiResult<List<ProductDto>> {
        val service = gateway.api ?: return ApiResult.Error("Backend unavailable.")
        return gateway.authorizedCall { bearer ->
            service.updateProducts(
                apiKey = gateway.config.supabaseAnonKey,
                bearer = bearer,
                shopFilter = "eq.$shopId",
                updates = mapOf("is_available" to inStock)
            )
        }
    }

    // -------- ORDER FALLBACK MANAGEMENT --------
    suspend fun assignRiderManually(orderId: String, rider: ProfileDto): ApiResult<OrderDto> {
        val service = gateway.api ?: return ApiResult.Error("Backend unavailable.")
        val res = gateway.authorizedCall { bearer ->
            service.patchOrderAdmin(
                apiKey = gateway.config.supabaseAnonKey,
                bearer = bearer,
                idFilter = "eq.$orderId",
                updates = mapOf(
                    "rider_id" to rider.id,
                    "rider_name" to rider.fullName,
                    "rider_phone" to rider.phone,
                    "status" to "assigned"
                )
            )
        }
        return when (res) {
            is ApiResult.Success -> res.data.firstOrNull()?.let { ApiResult.Success(it) }
                ?: ApiResult.Error("Unable to assign rider.")
            is ApiResult.Error -> res
        }
    }

    suspend fun updateOrderStatusAdmin(orderId: String, status: String): ApiResult<OrderDto> {
        val service = gateway.api ?: return ApiResult.Error("Backend unavailable.")
        val res = gateway.authorizedCall { bearer ->
            service.patchOrderAdmin(
                apiKey = gateway.config.supabaseAnonKey,
                bearer = bearer,
                idFilter = "eq.$orderId",
                updates = mapOf("status" to status)
            )
        }
        return when (res) {
            is ApiResult.Success -> res.data.firstOrNull()?.let { ApiResult.Success(it) }
                ?: ApiResult.Error("Unable to update order status.")
            is ApiResult.Error -> res
        }
    }

    // -------- RIDER MANAGEMENT VIA SERVER EDGE FUNCTION (ZERO SERVICE-ROLE KEYS IN APK) --------
    suspend fun manageRider(request: ManageRiderEdgeRequest): ApiResult<String> {
        val service = gateway.api ?: return ApiResult.Error("Backend unavailable.")
        val res = gateway.authorizedCall { bearer ->
            service.invokeManageRider(gateway.config.supabaseAnonKey, bearer, request)
        }
        return when (res) {
            is ApiResult.Success -> {
                if (res.data.ok) ApiResult.Success(res.data.riderId.orEmpty())
                else ApiResult.Error(res.data.error ?: "Rider operation failed on server.")
            }
            is ApiResult.Error -> res
        }
    }

    // -------- SETTLEMENTS & COD DEPOSITS (ATOMIC RPCs) --------
    suspend fun recordRiderPayout(idempotencyKey: String, riderId: String, amountInr: Int, ref: String): ApiResult<RiderSettlementDto> {
        val service = gateway.api ?: return ApiResult.Error("Backend unavailable.")
        return gateway.authorizedCall { bearer ->
            service.rpcRecordRiderSettlement(
                apiKey = gateway.config.supabaseAnonKey,
                bearer = bearer,
                payload = SettlementRpcRequest(idempotencyKey, riderId, amountInr, ref)
            )
        }
    }

    suspend fun recordCodDeposit(idempotencyKey: String, riderId: String, amountInr: Int, ref: String): ApiResult<CodDepositDto> {
        val service = gateway.api ?: return ApiResult.Error("Backend unavailable.")
        return gateway.authorizedCall { bearer ->
            service.rpcRecordCodDeposit(
                apiKey = gateway.config.supabaseAnonKey,
                bearer = bearer,
                payload = SettlementRpcRequest(idempotencyKey, riderId, amountInr, ref)
            )
        }
    }

    // -------- BOUNDARY & SETTINGS --------
    suspend fun saveDeliveryBoundary(polygon: List<BoundaryPointDto>): ApiResult<Boolean> {
        val service = gateway.api ?: return ApiResult.Error("Backend unavailable.")
        return gateway.authorizedCall { bearer ->
            service.rpcSaveDeliveryBoundary(
                apiKey = gateway.config.supabaseAnonKey,
                bearer = bearer,
                payload = SaveBoundaryRpcRequest(polygon)
            )
        }
    }

    suspend fun saveBusinessSettings(settings: AppSettingsDto): ApiResult<AppSettingsDto> {
        val service = gateway.api ?: return ApiResult.Error("Backend unavailable.")
        val res = gateway.authorizedCall { bearer ->
            service.updateSettings(
                apiKey = gateway.config.supabaseAnonKey,
                bearer = bearer,
                updates = mapOf(
                    "delivery_fee_inr" to settings.deliveryFeeInr,
                    "rider_earning_inr" to settings.riderEarningInr,
                    "accepting_orders" to settings.acceptingOrders,
                    "open_hour_ist" to settings.openHourIst,
                    "close_hour_ist" to settings.closeHourIst,
                    "support_phone" to settings.supportPhone,
                    "service_area_name" to settings.serviceAreaName,
                    "request_expiry_seconds" to settings.requestExpirySeconds
                )
            )
        }
        return when (res) {
            is ApiResult.Success -> res.data.firstOrNull()?.let { ApiResult.Success(it) }
                ?: ApiResult.Success(settings)
            is ApiResult.Error -> res
        }
    }
}
