package `in`.bwrcart.partner.data

import `in`.bwrcart.core.model.ApiResult
import `in`.bwrcart.core.model.AppSettingsDto
import `in`.bwrcart.core.model.AuthSession
import `in`.bwrcart.core.model.CodDepositDto
import `in`.bwrcart.core.model.OrderDto
import `in`.bwrcart.core.model.RiderLiveDto
import `in`.bwrcart.core.model.RiderSettlementDto
import `in`.bwrcart.core.model.UserRole
import `in`.bwrcart.core.network.AdvanceOrderRpcRequest
import `in`.bwrcart.core.network.ReportRiderRpcRequest
import `in`.bwrcart.core.network.RespondDeliveryRpcRequest
import `in`.bwrcart.core.network.SupabaseGateway
import `in`.bwrcart.core.network.orderChanges
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import `in`.bwrcart.core.network.ConfirmDeliveryRequest

data class PartnerSyncSnapshot(
    val riderLive: RiderLiveDto?,
    val myOrders: List<OrderDto>,
    val availableOffers: List<OrderDto>,
    val settlements: List<RiderSettlementDto>,
    val codDeposits: List<CodDepositDto>,
    val settings: AppSettingsDto
)

class PartnerRepository(private val gateway: SupabaseGateway) {
    val orderChanges = gateway.orderChanges()

    val sessionFlow: Flow<AuthSession> = gateway.sessionStorage.sessionFlow
    val darkModeFlow: Flow<Boolean> = gateway.sessionStorage.darkModeFlow
    val isConfigured: Boolean get() = gateway.config.isConfigured

    suspend fun setDarkMode(enabled: Boolean) {
        gateway.sessionStorage.setDarkMode(enabled)
    }

    suspend fun signInRider(email: String, password: String): ApiResult<AuthSession> {
        return gateway.signInWithRoleCheck(email, password, UserRole.RIDER)
    }

    suspend fun recoverPassword(email: String): ApiResult<String> {
        return gateway.recoverPassword(email)
    }

    suspend fun verifyActiveRiderSession(): ApiResult<AuthSession> {
        return gateway.verifyActiveSessionForRole(UserRole.RIDER)
    }

    suspend fun signOutRider() {
        runCatching { reportRiderStatus(isOnline = false, lat = null, lng = null) }
        gateway.signOutAndCleanup()
    }

    suspend fun reportRiderStatus(
        isOnline: Boolean,
        lat: Double?,
        lng: Double?,
    ): ApiResult<Unit> {
        val service = gateway.api ?: return ApiResult.Error("Backend unavailable.")
        return gateway.command { bearer ->
            service.rpcReportRider(gateway.config.supabaseAnonKey, bearer, ReportRiderRpcRequest(isOnline, lat, lng))
        }
    }

    private suspend fun openOffers(): ApiResult<List<OrderDto>> =
        gateway.authorizedCall { gateway.api!!.offers(gateway.config.supabaseAnonKey, it) }

    // A manually assigned job is visible to its rider but requires respond_delivery.
    // Direct offers contain only shop names and amounts until claim_delivery_offer wins.
    suspend fun pendingOffers(riderId: String, assigned: List<OrderDto>? = null): ApiResult<List<OrderDto>> {
        val orders = assigned ?: when (val result = gateway.authorizedCall {
            gateway.api!!.getOrders(gateway.config.supabaseAnonKey, it, riderFilter = "eq.$riderId",
                statusFilter = "in.(assigned,picked_up)")
        }) {
            is ApiResult.Error -> return result
            is ApiResult.Success -> result.data
        }
        if (orders.any { it.inProgress }) return ApiResult.Success(emptyList())
        val manual = orders.filter { it.needsResponse }
        return if (manual.isNotEmpty()) ApiResult.Success(manual) else openOffers()
    }

    suspend fun syncPartnerDashboard(riderId: String, isCurrentlyOnline: Boolean): ApiResult<PartnerSyncSnapshot> {
        val service = gateway.api ?: return ApiResult.Error("Backend unavailable.")
        val myOrdersRes = gateway.authorizedCall { bearer ->
            service.getOrders(
                apiKey = gateway.config.supabaseAnonKey,
                bearer = bearer,
                riderFilter = "eq.$riderId"
            )
        }
        val orders = when (myOrdersRes) {
            is ApiResult.Success -> myOrdersRes.data
            is ApiResult.Error -> return myOrdersRes
        }
        val offers = if (isCurrentlyOnline || orders.any { it.needsResponse }) {
            when (val response = pendingOffers(riderId, orders)) {
                is ApiResult.Error -> return response
                is ApiResult.Success -> response.data
            }
        } else emptyList()

        return coroutineScope {
            val live = async { gateway.authorizedCall { service.getRiderLive(gateway.config.supabaseAnonKey, it, "eq.$riderId") } }
            val payments = async { gateway.authorizedCall { service.getRiderSettlements(gateway.config.supabaseAnonKey, it, "eq.$riderId") } }
            val deposits = async { gateway.authorizedCall { service.getCodDeposits(gateway.config.supabaseAnonKey, it, "eq.$riderId") } }
            val settings = async { gateway.publicCall { api, bearer -> api.getSettings(gateway.config.supabaseAnonKey, bearer) } }
            val active = orders.firstOrNull { it.inProgress || it.needsResponse }
            val shop = if (active?.shopName.isNullOrBlank()) null else {
                val shops = gateway.publicCall { api, bearer -> api.getShops(gateway.config.supabaseAnonKey, bearer) }
                (shops as? ApiResult.Success)?.data?.singleOrNull { it.name == active?.shopName }
            }
            ApiResult.Success(PartnerSyncSnapshot(
                riderLive = (live.await() as? ApiResult.Success)?.data?.firstOrNull(),
                myOrders = orders.map {
                    if (shop != null && it.id == active?.id) it.copy(shopLat = shop.latitude, shopLng = shop.longitude) else it
                },
                availableOffers = offers,
                settlements = (payments.await() as? ApiResult.Success)?.data.orEmpty(),
                codDeposits = (deposits.await() as? ApiResult.Success)?.data.orEmpty(),
                settings = (settings.await() as? ApiResult.Success)?.data?.firstOrNull() ?: AppSettingsDto()
            ))
        }
    }

    suspend fun respondToDeliveryOffer(offer: OrderDto, accept: Boolean): ApiResult<Unit> {
        val service = gateway.api ?: return ApiResult.Error("Backend unavailable.")
        val body = RespondDeliveryRpcRequest(offer.id, accept)
        return gateway.command { bearer ->
            if (offer.needsResponse) service.rpcRespondDelivery(gateway.config.supabaseAnonKey, bearer, body)
            else service.claimOffer(gateway.config.supabaseAnonKey, bearer, body)
        }
    }

    suspend fun advanceOrderStatus(orderId: String, nextStatus: String, code: String): ApiResult<OrderDto> {
        val service = gateway.api ?: return ApiResult.Error("Backend unavailable.")
        val result = if (nextStatus == "delivered" && code.isNotBlank()) {
            if (!code.matches(Regex("[0-9]{6}"))) return ApiResult.Error("Enter the six-digit delivery code.")
            val confirmation = gateway.authorizedCall {
                service.confirmDelivery(gateway.config.supabaseAnonKey, it, ConfirmDeliveryRequest(orderId, code))
            }
            if (confirmation is ApiResult.Success && !confirmation.data) return ApiResult.Error("Delivery code rejected.")
            confirmation
        } else gateway.command {
            service.rpcAdvanceOrder(gateway.config.supabaseAnonKey, it, AdvanceOrderRpcRequest(orderId, nextStatus))
        }
        val refreshed = gateway.authorizedCall { bearer ->
            service.getOrders(gateway.config.supabaseAnonKey, bearer, idFilter = "eq.$orderId")
        }
        val order = (refreshed as? ApiResult.Success)?.data?.firstOrNull()
        if (order != null && order.status.equals(nextStatus, ignoreCase = true)) return ApiResult.Success(order)
        if (result is ApiResult.Error) return result
        return ApiResult.Error("Order update could not be verified. Refresh before retrying.")
    }
}
