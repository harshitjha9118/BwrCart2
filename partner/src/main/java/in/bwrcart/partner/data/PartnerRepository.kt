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
import kotlinx.coroutines.flow.Flow

data class PartnerSyncSnapshot(
    val riderLive: RiderLiveDto?,
    val myOrders: List<OrderDto>,
    val availableOffers: List<OrderDto>,
    val settlements: List<RiderSettlementDto>,
    val codDeposits: List<CodDepositDto>,
    val settings: AppSettingsDto
)

class PartnerRepository(private val gateway: SupabaseGateway) {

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
        accuracy: Float? = null,
        heading: Float? = null
    ): ApiResult<Boolean> {
        val service = gateway.api ?: return ApiResult.Error("Backend unavailable.")
        return gateway.authorizedCall { bearer ->
            service.rpcReportRider(
                apiKey = gateway.config.supabaseAnonKey,
                bearer = bearer,
                payload = ReportRiderRpcRequest(
                    isOnline = isOnline,
                    lat = lat,
                    lng = lng,
                    accuracy = accuracy,
                    heading = heading
                )
            )
        }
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
        val myOrders = when (myOrdersRes) {
            is ApiResult.Success -> myOrdersRes.data
            is ApiResult.Error -> return myOrdersRes
        }

        val liveRes = gateway.authorizedCall { bearer ->
            service.getRiderLive(
                apiKey = gateway.config.supabaseAnonKey,
                bearer = bearer,
                riderFilter = "eq.$riderId"
            )
        }
        val live = (liveRes as? ApiResult.Success)?.data?.firstOrNull()

        // Fetch open customer orders ready for automatic rider dispatch when online
        val offers = if (isCurrentlyOnline || live?.isOnline == true) {
            val openRes = gateway.authorizedCall { bearer ->
                service.getOrders(
                    apiKey = gateway.config.supabaseAnonKey,
                    bearer = bearer,
                    statusFilter = "in.(pending,accepted,preparing,ready)"
                )
            }
            (openRes as? ApiResult.Success)?.data.orEmpty().filter { order ->
                order.riderId.isNullOrBlank() && riderId !in order.rejectedRiderIds
            }
        } else {
            emptyList()
        }

        val settlementsRes = gateway.authorizedCall { bearer ->
            service.getRiderSettlements(
                apiKey = gateway.config.supabaseAnonKey,
                bearer = bearer,
                riderFilter = "eq.$riderId"
            )
        }
        val codRes = gateway.authorizedCall { bearer ->
            service.getCodDeposits(
                apiKey = gateway.config.supabaseAnonKey,
                bearer = bearer,
                riderFilter = "eq.$riderId"
            )
        }
        val settingsRes = gateway.publicCall { api, bearer ->
            api.getSettings(gateway.config.supabaseAnonKey, bearer)
        }

        return ApiResult.Success(
            PartnerSyncSnapshot(
                riderLive = live,
                myOrders = myOrders,
                availableOffers = offers,
                settlements = (settlementsRes as? ApiResult.Success)?.data.orEmpty(),
                codDeposits = (codRes as? ApiResult.Success)?.data.orEmpty(),
                settings = (settingsRes as? ApiResult.Success)?.data?.firstOrNull() ?: AppSettingsDto()
            )
        )
    }

    suspend fun respondToDeliveryOffer(orderId: String, accept: Boolean): ApiResult<OrderDto> {
        val service = gateway.api ?: return ApiResult.Error("Backend unavailable.")
        return gateway.authorizedCall { bearer ->
            service.rpcRespondDelivery(
                apiKey = gateway.config.supabaseAnonKey,
                bearer = bearer,
                payload = RespondDeliveryRpcRequest(orderId = orderId, accept = accept)
            )
        }
    }

    suspend fun advanceOrderStatus(orderId: String, nextStatus: String): ApiResult<OrderDto> {
        val service = gateway.api ?: return ApiResult.Error("Backend unavailable.")
        val result = gateway.authorizedCall { bearer ->
            service.rpcAdvanceOrder(
                apiKey = gateway.config.supabaseAnonKey,
                bearer = bearer,
                payload = AdvanceOrderRpcRequest(orderId = orderId, nextStatus = nextStatus)
            )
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
