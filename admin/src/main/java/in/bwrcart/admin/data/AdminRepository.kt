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
import `in`.bwrcart.core.network.orderChanges
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import `in`.bwrcart.core.network.AdvanceOrderRpcRequest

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
    val orderChanges = gateway.orderChanges()

    val sessionFlow: Flow<AuthSession> = gateway.sessionStorage.sessionFlow
    val isConfigured: Boolean get() = gateway.config.isConfigured

    suspend fun signInAdmin(email: String, password: String): ApiResult<AuthSession> =
        gateway.signInWithRoleCheck(email, password, UserRole.ADMIN)

    suspend fun recoverPassword(email: String): ApiResult<String> =
        gateway.recoverPassword(email)

    suspend fun verifyActiveAdminSession(): ApiResult<AuthSession> =
        gateway.verifyActiveSessionForRole(UserRole.ADMIN)

    suspend fun signOutAdmin() = gateway.signOutAndCleanup()

    suspend fun syncAllAdminData(): ApiResult<AdminDashboardSnapshot> = coroutineScope {
        val service = gateway.api ?: return@coroutineScope ApiResult.Error("Backend unavailable.")
        val ordersRes = gateway.authorizedCall { bearer ->
            service.getOrders(apiKey = gateway.config.supabaseAnonKey, bearer = bearer)
        }
        val orders = when (ordersRes) {
            is ApiResult.Success -> ordersRes.data
            is ApiResult.Error -> return@coroutineScope ordersRes
        }

        val shopsTask = async { gateway.authorizedCall { service.getShops(gateway.config.supabaseAnonKey, it) } }
        val productsTask = async { gateway.authorizedCall { service.getProducts(gateway.config.supabaseAnonKey, it) } }
        val profilesTask = async { gateway.authorizedCall { service.getProfiles(gateway.config.supabaseAnonKey, it) } }
        val liveTask = async { gateway.authorizedCall { service.getRiderLive(gateway.config.supabaseAnonKey, it) } }
        val settlementsTask = async { gateway.authorizedCall { service.getRiderSettlements(gateway.config.supabaseAnonKey, it) } }
        val codTask = async { gateway.authorizedCall { service.getCodDeposits(gateway.config.supabaseAnonKey, it) } }
        val reviewsTask = async { gateway.authorizedCall { service.getOrderReviews(gateway.config.supabaseAnonKey, it) } }
        val settingsTask = async { gateway.authorizedCall { service.getSettings(gateway.config.supabaseAnonKey, it) } }
        val boundaryTask = async { gateway.authorizedCall { service.getDeliveryBoundary(gateway.config.supabaseAnonKey, it) } }

        val shopsRes = shopsTask.await()
        val productsRes = productsTask.await()
        val profilesRes = profilesTask.await()
        val liveRes = liveTask.await()
        val settlementsRes = settlementsTask.await()
        val codRes = codTask.await()
        val reviewsRes = reviewsTask.await()
        val settingsRes = settingsTask.await()
        val boundaryRes = boundaryTask.await()
        listOf(shopsRes, productsRes, profilesRes).filterIsInstance<ApiResult.Error>().firstOrNull()?.let {
            return@coroutineScope it
        }
        val profiles = (profilesRes as? ApiResult.Success)?.data.orEmpty().associateBy { it.id }
        ApiResult.Success(
            AdminDashboardSnapshot(
                orders = orders.map { order ->
                    val rider = profiles[order.riderId]
                    order.copy(riderName = rider?.fullName ?: order.riderName, riderPhone = rider?.phone ?: order.riderPhone)
                },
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
                updates = mapOf("available" to inStock)
            )
        }
    }

    suspend fun assignRiderManually(orderId: String, rider: ProfileDto) =
        updateOrderStatusAdmin(orderId, "assigned", rider.id)

    suspend fun updateOrderStatusAdmin(orderId: String, status: String, riderId: String? = null): ApiResult<Unit> =
        gateway.command { bearer ->
            gateway.api!!.rpcAdvanceOrder(gateway.config.supabaseAnonKey, bearer, AdvanceOrderRpcRequest(orderId, status, riderId))
        }

    // -------- RIDER MANAGEMENT VIA SERVER EDGE FUNCTION (ZERO SERVICE-ROLE KEYS IN APK) --------
    suspend fun manageRider(request: ManageRiderEdgeRequest): ApiResult<String> {
        val service = gateway.api ?: return ApiResult.Error("Backend unavailable.")
        val res = gateway.authorizedCall { bearer ->
            service.invokeManageRider(gateway.config.supabaseAnonKey, bearer, request)
        }
        return when (res) {
            is ApiResult.Success -> {
                if (res.data.ok || !res.data.id.isNullOrBlank()) ApiResult.Success(res.data.riderId ?: res.data.id.orEmpty())
                else ApiResult.Error(res.data.error ?: "Rider operation failed on server.")
            }
            is ApiResult.Error -> res
        }
    }

    // -------- SETTLEMENTS & COD DEPOSITS (ATOMIC RPCs) --------
    suspend fun recordRiderPayout(riderId: String, amountInr: Int, ref: String): ApiResult<Unit> {
        val service = gateway.api ?: return ApiResult.Error("Backend unavailable.")
        return gateway.command { bearer ->
            service.rpcRecordRiderSettlement(
                apiKey = gateway.config.supabaseAnonKey,
                bearer = bearer,
                payload = SettlementRpcRequest(riderId, amountInr, ref)
            )
        }
    }

    suspend fun recordCodDeposit(riderId: String, amountInr: Int, ref: String): ApiResult<Unit> {
        val service = gateway.api ?: return ApiResult.Error("Backend unavailable.")
        return gateway.command { bearer ->
            service.rpcRecordCodDeposit(
                apiKey = gateway.config.supabaseAnonKey,
                bearer = bearer,
                payload = SettlementRpcRequest(riderId, amountInr, ref)
            )
        }
    }

    // -------- BOUNDARY & SETTINGS --------
    suspend fun saveDeliveryBoundary(polygon: List<BoundaryPointDto>): ApiResult<Unit> {
        val service = gateway.api ?: return ApiResult.Error("Backend unavailable.")
        return gateway.command { bearer ->
            service.rpcSaveDeliveryBoundary(
                apiKey = gateway.config.supabaseAnonKey,
                bearer = bearer,
                payload = SaveBoundaryRpcRequest(polygon.map { listOf(it.lng, it.lat) })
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
                    "delivery_fee" to settings.deliveryFeeInr,
                    "rider_fee" to settings.riderEarningInr,
                    "accepting_orders" to settings.acceptingOrders,
                    "service_area" to settings.serviceAreaName
                )
            )
        }
        return when (res) {
            is ApiResult.Success -> res.data.firstOrNull()?.let { ApiResult.Success(it) }
                ?: ApiResult.Error("No settings were updated.")
            is ApiResult.Error -> res
        }
    }
}
