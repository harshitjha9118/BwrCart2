package `in`.bwrcart.admin.ui

import android.content.Context
import android.media.RingtoneManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import `in`.bwrcart.admin.data.AdminRepository
import `in`.bwrcart.core.geo.GeoUtils
import `in`.bwrcart.core.geo.NetworkStatusMonitor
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
import `in`.bwrcart.core.network.ManageRiderEdgeRequest
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.util.Calendar
import java.util.UUID

data class RiderFinanceSummary(
    val profile: ProfileDto,
    val live: RiderLiveDto?,
    val completedDeliveries: Int,
    val totalEarnedInr: Int,
    val totalPaidOutInr: Int,
    val pendingPayoutInr: Int,
    val totalCodCollectedInr: Int,
    val totalCodDepositedInr: Int,
    val outstandingCodInr: Int
)

data class AdminUiState(
    val isLoading: Boolean = false,
    val isAuthLoading: Boolean = false,
    val isBusyAction: Boolean = false,
    val newOrderSoundEnabled: Boolean = true,
    val orders: List<OrderDto> = emptyList(),
    val shops: List<ShopDto> = emptyList(),
    val products: List<ProductDto> = emptyList(),
    val profiles: List<ProfileDto> = emptyList(),
    val riderLive: List<RiderLiveDto> = emptyList(),
    val settlements: List<RiderSettlementDto> = emptyList(),
    val codDeposits: List<CodDepositDto> = emptyList(),
    val reviews: List<OrderReviewDto> = emptyList(),
    val settings: AppSettingsDto = AppSettingsDto(),
    val boundaryPolygon: List<BoundaryPointDto> = emptyList(),
    val syncError: String? = null
) {
    val riders: List<ProfileDto>
        get() = profiles.filter { it.role.equals("rider", ignoreCase = true) }

    val customers: List<ProfileDto>
        get() = profiles.filter { it.role.equals("customer", ignoreCase = true) }

    val onlineRidersCount: Int
        get() = riderLive.count { it.isOnline && !GeoUtils.isLocationStale(it.updatedAt, maxAgeMillis = 10 * 60 * 1000L) }

    val offlineRidersCount: Int
        get() = (riders.size - onlineRidersCount).coerceAtLeast(0)

    val deliveredOrders: List<OrderDto>
        get() = orders.filter { it.status.equals("delivered", ignoreCase = true) }

    val pendingOrdersCount: Int
        get() = orders.count { it.status.lowercase() in setOf("pending", "accepted", "preparing", "ready") }

    val activeOrdersCount: Int
        get() = orders.count { it.status.lowercase() in setOf("assigned", "arrived_shop", "picked_up") }

    val cancelledOrdersCount: Int
        get() = orders.count { it.status.equals("cancelled", ignoreCase = true) }

    private fun isToday(iso: String?): Boolean {
        val ms = GeoUtils.parseIsoMillis(iso) ?: return false
        val now = Calendar.getInstance()
        val cal = Calendar.getInstance().apply { timeInMillis = ms }
        return now.get(Calendar.YEAR) == cal.get(Calendar.YEAR) &&
            now.get(Calendar.DAY_OF_YEAR) == cal.get(Calendar.DAY_OF_YEAR)
    }

    val todayOrdersCount: Int
        get() = orders.count { isToday(it.createdAt) }

    val todaySalesInr: Int
        get() = orders.filter { isToday(it.createdAt) && !it.status.equals("cancelled", true) }.sumOf { it.totalInr }

    val totalOrderValueInr: Int
        get() = deliveredOrders.sumOf { it.totalInr }

    val totalDeliveryFeeRevenueInr: Int
        get() = deliveredOrders.sumOf { it.deliveryChargeInr }

    val totalRiderEarningsInr: Int
        get() = deliveredOrders.sumOf { it.riderEarningInr }

    /**
     * Explicitly labeled as Gross Delivery Margin (Delivery Fee Revenue minus Rider Earnings).
     * Never misrepresented as net profit because store/operating costs are external.
     */
    val grossDeliveryMarginInr: Int
        get() = totalDeliveryFeeRevenueInr - totalRiderEarningsInr

    val totalRiderPayoutsSettledInr: Int
        get() = settlements.sumOf { it.amountInr }

    val totalPendingRiderPayoutsInr: Int
        get() = (totalRiderEarningsInr - totalRiderPayoutsSettledInr).coerceAtLeast(0)

    val totalCodCollectedInr: Int
        get() = deliveredOrders.filter { it.paymentMethod.equals("COD", true) }.sumOf { it.totalInr }

    val totalCodDepositedInr: Int
        get() = codDeposits.sumOf { it.amountInr }

    val totalOutstandingCodInr: Int
        get() = (totalCodCollectedInr - totalCodDepositedInr).coerceAtLeast(0)

    val riderFinanceSummaries: List<RiderFinanceSummary>
        get() {
            val liveMap = riderLive.associateBy { it.riderId }
            return riders.map { r ->
                val rDelivered = deliveredOrders.filter { it.riderId == r.id }
                val earned = rDelivered.sumOf { it.riderEarningInr }
                val paid = settlements.filter { it.riderId == r.id }.sumOf { it.amountInr }
                val codCollected = rDelivered.filter { it.paymentMethod.equals("COD", true) }.sumOf { it.totalInr }
                val codDeposited = codDeposits.filter { it.riderId == r.id }.sumOf { it.amountInr }
                RiderFinanceSummary(
                    profile = r,
                    live = liveMap[r.id],
                    completedDeliveries = rDelivered.size,
                    totalEarnedInr = earned,
                    totalPaidOutInr = paid,
                    pendingPayoutInr = (earned - paid).coerceAtLeast(0),
                    totalCodCollectedInr = codCollected,
                    totalCodDepositedInr = codDeposited,
                    outstandingCodInr = (codCollected - codDeposited).coerceAtLeast(0)
                )
            }
        }
}

class AdminViewModel(
    private val appContext: Context,
    private val repository: AdminRepository,
    private val networkMonitor: NetworkStatusMonitor
) : ViewModel() {

    val session: StateFlow<AuthSession> = repository.sessionFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AuthSession())

    val isOnlineNetwork: StateFlow<Boolean> = networkMonitor.observeOnline()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val isConfigured: Boolean = repository.isConfigured

    private val _uiState = MutableStateFlow(AdminUiState())
    val uiState: StateFlow<AdminUiState> = _uiState.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages = _messages.asSharedFlow()

    private var pollingJob: Job? = null
    private var knownOrderIds: Set<String> = emptySet()

    fun verifySessionOnLaunch(onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            when (val res = repository.verifyActiveAdminSession()) {
                is ApiResult.Success -> {
                    startPolling()
                    onResult(true)
                }
                is ApiResult.Error -> {
                    pollingJob?.cancel()
                    onResult(false)
                }
            }
        }
    }

    fun signIn(email: String, password: String, onSuccess: () -> Unit) {
        if (_uiState.value.isAuthLoading) return
        viewModelScope.launch {
            _uiState.update { it.copy(isAuthLoading = true) }
            val res = repository.signInAdmin(email, password)
            _uiState.update { it.copy(isAuthLoading = false) }
            when (res) {
                is ApiResult.Success -> {
                    startPolling()
                    emitMessage("Signed in as BwrCart Admin")
                    onSuccess()
                }
                is ApiResult.Error -> emitMessage(res.message)
            }
        }
    }

    fun forgotPassword(email: String) {
        if (_uiState.value.isAuthLoading) return
        viewModelScope.launch {
            _uiState.update { it.copy(isAuthLoading = true) }
            val res = repository.recoverPassword(email)
            _uiState.update { it.copy(isAuthLoading = false) }
            when (res) {
                is ApiResult.Success -> emitMessage(res.data)
                is ApiResult.Error -> emitMessage(res.message)
            }
        }
    }

    fun toggleNewOrderSound(enabled: Boolean) {
        _uiState.update { it.copy(newOrderSoundEnabled = enabled) }
    }

    fun syncNow(initial: Boolean = false) {
        viewModelScope.launch {
            if (initial) _uiState.update { it.copy(isLoading = true, syncError = null) }
            when (val res = repository.syncAllAdminData()) {
                is ApiResult.Success -> {
                    val snap = res.data
                    val newIds = snap.orders.map { it.id }.toSet()
                    if (knownOrderIds.isNotEmpty() && (newIds - knownOrderIds).isNotEmpty() && _uiState.value.newOrderSoundEnabled) {
                        playNewOrderChime()
                        emitMessage("New Barua Sagar order received!")
                    }
                    knownOrderIds = newIds
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            orders = snap.orders,
                            shops = snap.shops,
                            products = snap.products,
                            profiles = snap.profiles,
                            riderLive = snap.riderLive,
                            settlements = snap.settlements,
                            codDeposits = snap.codDeposits,
                            reviews = snap.reviews,
                            settings = snap.settings,
                            boundaryPolygon = snap.boundaryPolygon,
                            syncError = null
                        )
                    }
                }
                is ApiResult.Error -> {
                    _uiState.update { it.copy(isLoading = false, syncError = res.message) }
                }
            }
        }
    }

    private fun startPolling() {
        pollingJob?.cancel()
        pollingJob = viewModelScope.launch {
            syncNow(initial = true)
            while (true) {
                delay(10_000L)
                if (session.value.isAuthenticated) {
                    syncNow(initial = false)
                } else {
                    break
                }
            }
        }
    }

    private fun playNewOrderChime() {
        runCatching {
            val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            RingtoneManager.getRingtone(appContext, uri)?.play()
        }
    }

    // -------- CATALOG: SHOPS & PRODUCTS --------
    fun saveShop(
        shopId: String?,
        name: String,
        serviceTab: String,
        category: String,
        description: String,
        phone: String,
        address: String,
        locality: String,
        lat: Double,
        lng: Double,
        isPureVeg: Boolean,
        isOpen: Boolean,
        isActive: Boolean,
        logoBytes: ByteArray?,
        coverBytes: ByteArray?,
        existingLogoUrl: String?,
        existingCoverUrl: String?,
        onSaved: () -> Unit
    ) {
        if (_uiState.value.isBusyAction) return
        viewModelScope.launch {
            _uiState.update { it.copy(isBusyAction = true) }
            var finalLogo = existingLogoUrl
            var finalCover = existingCoverUrl
            if (logoBytes != null) {
                val up = repository.uploadImage("bwrcart-media", "shops/logo_${UUID.randomUUID()}.jpg", logoBytes, "image/jpeg")
                if (up is ApiResult.Success) finalLogo = up.data
                else if (up is ApiResult.Error) emitMessage("Logo upload failed: ${up.message}")
            }
            if (coverBytes != null) {
                val up = repository.uploadImage("bwrcart-media", "shops/cover_${UUID.randomUUID()}.jpg", coverBytes, "image/jpeg")
                if (up is ApiResult.Success) finalCover = up.data
                else if (up is ApiResult.Error) emitMessage("Cover upload failed: ${up.message}")
            }
            val payload = mapOf(
                "name" to name.trim(),
                "service_tab" to serviceTab,
                "category" to category,
                "description" to description.trim(),
                "contact_phone" to phone.trim().ifBlank { null },
                "address" to address.trim(),
                "locality" to locality.trim().ifBlank { "Barua Sagar" },
                "latitude" to lat,
                "longitude" to lng,
                "is_pure_veg" to isPureVeg,
                "is_open" to isOpen,
                "is_active" to isActive,
                "logo_url" to finalLogo,
                "cover_url" to finalCover
            )
            val res = repository.saveShop(shopId, payload)
            _uiState.update { it.copy(isBusyAction = false) }
            when (res) {
                is ApiResult.Success -> {
                    emitMessage("Shop saved successfully")
                    syncNow()
                    onSaved()
                }
                is ApiResult.Error -> emitMessage(res.message)
            }
        }
    }

    fun toggleShopOpen(shop: ShopDto) {
        viewModelScope.launch {
            when (val res = repository.saveShop(shop.id, mapOf("is_open" to !shop.isOpen))) {
                is ApiResult.Success -> {
                    emitMessage("${shop.name} marked ${if (!shop.isOpen) "Open" else "Closed"}")
                    syncNow()
                }
                is ApiResult.Error -> emitMessage(res.message)
            }
        }
    }

    fun deactivateShop(shop: ShopDto) {
        viewModelScope.launch {
            when (val res = repository.saveShop(shop.id, mapOf("is_active" to !shop.isActive))) {
                is ApiResult.Success -> {
                    emitMessage("${shop.name} ${if (!shop.isActive) "activated" else "deactivated"}")
                    syncNow()
                }
                is ApiResult.Error -> emitMessage(res.message)
            }
        }
    }

    fun saveProduct(
        productId: String?,
        shopId: String,
        name: String,
        category: String,
        description: String,
        packInfo: String,
        priceInr: Int,
        isVeg: Boolean,
        isAvailable: Boolean,
        isActive: Boolean,
        imageBytes: ByteArray?,
        existingImageUrl: String?,
        onSaved: () -> Unit
    ) {
        if (_uiState.value.isBusyAction) return
        viewModelScope.launch {
            _uiState.update { it.copy(isBusyAction = true) }
            var finalImage = existingImageUrl
            if (imageBytes != null) {
                val up = repository.uploadImage("bwrcart-media", "products/prod_${UUID.randomUUID()}.jpg", imageBytes, "image/jpeg")
                if (up is ApiResult.Success) finalImage = up.data
                else if (up is ApiResult.Error) emitMessage("Photo upload failed: ${up.message}")
            }
            val payload = mapOf(
                "shop_id" to shopId,
                "name" to name.trim(),
                "category" to category.trim().ifBlank { "General" },
                "description" to description.trim(),
                "pack_info" to packInfo.trim(),
                "price_inr" to priceInr.coerceAtLeast(1),
                "is_veg" to isVeg,
                "is_available" to isAvailable,
                "is_active" to isActive,
                "image_url" to finalImage
            )
            val res = repository.saveProduct(productId, payload)
            _uiState.update { it.copy(isBusyAction = false) }
            when (res) {
                is ApiResult.Success -> {
                    emitMessage("Product saved successfully")
                    syncNow()
                    onSaved()
                }
                is ApiResult.Error -> emitMessage(res.message)
            }
        }
    }

    fun toggleProductAvailability(product: ProductDto) {
        viewModelScope.launch {
            when (val res = repository.saveProduct(product.id, mapOf("is_available" to !product.isAvailable))) {
                is ApiResult.Success -> {
                    emitMessage("${product.name} marked ${if (!product.isAvailable) "In Stock" else "Out of Stock"}")
                    syncNow()
                }
                is ApiResult.Error -> emitMessage(res.message)
            }
        }
    }

    fun bulkToggleShopStock(shopId: String, inStock: Boolean) {
        viewModelScope.launch {
            when (val res = repository.bulkUpdateShopStock(shopId, inStock)) {
                is ApiResult.Success -> {
                    emitMessage("Bulk stock updated (${res.data.size} items)")
                    syncNow()
                }
                is ApiResult.Error -> emitMessage(res.message)
            }
        }
    }

    // -------- ORDERS FALLBACK MANAGEMENT --------
    fun assignRiderFallback(orderId: String, rider: ProfileDto) {
        viewModelScope.launch {
            when (val res = repository.assignRiderManually(orderId, rider)) {
                is ApiResult.Success -> {
                    emitMessage("Assigned ${rider.fullName} to order #${orderId.take(8)}")
                    syncNow()
                }
                is ApiResult.Error -> emitMessage(res.message)
            }
        }
    }

    fun cancelOrderAdmin(orderId: String) {
        viewModelScope.launch {
            when (val res = repository.updateOrderStatusAdmin(orderId, "cancelled")) {
                is ApiResult.Success -> {
                    emitMessage("Order #${orderId.take(8)} cancelled by admin")
                    syncNow()
                }
                is ApiResult.Error -> emitMessage(res.message)
            }
        }
    }

    // -------- RIDER MANAGEMENT VIA EDGE FUNCTION --------
    fun createRider(fullName: String, email: String, password: String, phone: String, vehicle: String, onDone: () -> Unit) {
        if (_uiState.value.isBusyAction) return
        viewModelScope.launch {
            _uiState.update { it.copy(isBusyAction = true) }
            val res = repository.manageRider(
                ManageRiderEdgeRequest(
                    action = "create",
                    email = email.trim().lowercase(),
                    password = password,
                    fullName = fullName.trim(),
                    phone = phone.filter(Char::isDigit).take(10),
                    vehicleInfo = vehicle.trim()
                )
            )
            _uiState.update { it.copy(isBusyAction = false) }
            when (res) {
                is ApiResult.Success -> {
                    emitMessage("Rider account created securely")
                    syncNow()
                    onDone()
                }
                is ApiResult.Error -> emitMessage(res.message)
            }
        }
    }

    fun updateRiderProfile(riderId: String, fullName: String, phone: String, vehicle: String, onDone: () -> Unit) {
        if (_uiState.value.isBusyAction) return
        viewModelScope.launch {
            _uiState.update { it.copy(isBusyAction = true) }
            val res = repository.manageRider(
                ManageRiderEdgeRequest(
                    action = "update",
                    riderId = riderId,
                    fullName = fullName.trim(),
                    phone = phone.filter(Char::isDigit).take(10),
                    vehicleInfo = vehicle.trim()
                )
            )
            _uiState.update { it.copy(isBusyAction = false) }
            when (res) {
                is ApiResult.Success -> {
                    emitMessage("Rider updated")
                    syncNow()
                    onDone()
                }
                is ApiResult.Error -> emitMessage(res.message)
            }
        }
    }

    fun setRiderActive(riderId: String, active: Boolean) {
        viewModelScope.launch {
            val res = repository.manageRider(
                ManageRiderEdgeRequest(action = "set_active", riderId = riderId, isActive = active)
            )
            when (res) {
                is ApiResult.Success -> {
                    emitMessage(if (active) "Rider activated" else "Rider deactivated & blocked from access")
                    syncNow()
                }
                is ApiResult.Error -> emitMessage(res.message)
            }
        }
    }

    fun removeRiderAccess(riderId: String) {
        viewModelScope.launch {
            val res = repository.manageRider(
                ManageRiderEdgeRequest(action = "remove_access", riderId = riderId)
            )
            when (res) {
                is ApiResult.Success -> {
                    emitMessage("Rider access permanently revoked")
                    syncNow()
                }
                is ApiResult.Error -> emitMessage(res.message)
            }
        }
    }

    // -------- SETTLEMENTS & COD DEPOSITS --------
    fun settleRiderPayout(riderSummary: RiderFinanceSummary, amountInr: Int, ref: String) {
        if (_uiState.value.isBusyAction) return
        if (amountInr <= 0 || amountInr > riderSummary.pendingPayoutInr) {
            emitMessage("Invalid payout amount. Max pending balance is ₹${riderSummary.pendingPayoutInr}.")
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isBusyAction = true) }
            val res = repository.recordRiderPayout(
                idempotencyKey = UUID.randomUUID().toString(),
                riderId = riderSummary.profile.id,
                amountInr = amountInr,
                ref = ref.trim()
            )
            _uiState.update { it.copy(isBusyAction = false) }
            when (res) {
                is ApiResult.Success -> {
                    emitMessage("Recorded ₹$amountInr payout to ${riderSummary.profile.fullName}")
                    syncNow()
                }
                is ApiResult.Error -> emitMessage(res.message)
            }
        }
    }

    fun recordCodDeposit(riderSummary: RiderFinanceSummary, amountInr: Int, ref: String) {
        if (_uiState.value.isBusyAction) return
        if (amountInr <= 0 || amountInr > riderSummary.outstandingCodInr) {
            emitMessage("Invalid COD deposit. Max outstanding cash is ₹${riderSummary.outstandingCodInr}.")
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isBusyAction = true) }
            val res = repository.recordCodDeposit(
                idempotencyKey = UUID.randomUUID().toString(),
                riderId = riderSummary.profile.id,
                amountInr = amountInr,
                ref = ref.trim()
            )
            _uiState.update { it.copy(isBusyAction = false) }
            when (res) {
                is ApiResult.Success -> {
                    emitMessage("Recorded ₹$amountInr COD deposit from ${riderSummary.profile.fullName}")
                    syncNow()
                }
                is ApiResult.Error -> emitMessage(res.message)
            }
        }
    }

    // -------- POLYGON BOUNDARY & SETTINGS --------
    fun saveDeliveryBoundary(polygon: List<BoundaryPointDto>) {
        if (polygon.size < 3) {
            emitMessage("Delivery polygon must have at least 3 vertices.")
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isBusyAction = true) }
            val res = repository.saveDeliveryBoundary(polygon)
            _uiState.update { it.copy(isBusyAction = false) }
            when (res) {
                is ApiResult.Success -> {
                    emitMessage("Barua Sagar delivery polygon saved (${polygon.size} vertices)")
                    syncNow()
                }
                is ApiResult.Error -> emitMessage(res.message)
            }
        }
    }

    fun saveSettings(updated: AppSettingsDto) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusyAction = true) }
            val res = repository.saveBusinessSettings(updated)
            _uiState.update { it.copy(isBusyAction = false) }
            when (res) {
                is ApiResult.Success -> {
                    emitMessage("Business settings saved")
                    syncNow()
                }
                is ApiResult.Error -> emitMessage(res.message)
            }
        }
    }

    /**
     * Generates a real CSV financial report file inside cache/exports/ for Android share sheet.
     */
    fun exportFinancialCsv(): File? {
        return runCatching {
            val dir = File(appContext.cacheDir, "exports").apply { mkdirs() }
            val file = File(dir, "bwrcart_financial_report_${System.currentTimeMillis()}.csv")
            val state = _uiState.value
            val sb = StringBuilder()
            sb.appendLine("BwrCart Barua Sagar Financial Summary")
            sb.appendLine("Metric,Amount_INR")
            sb.appendLine("Total Delivered Order Value,${state.totalOrderValueInr}")
            sb.appendLine("Total Delivery Fee Revenue,${state.totalDeliveryFeeRevenueInr}")
            sb.appendLine("Total Rider Earnings,${state.totalRiderEarningsInr}")
            sb.appendLine("Gross Delivery Margin (Delivery Fees minus Rider Earnings - NOT Net Profit),${state.grossDeliveryMarginInr}")
            sb.appendLine("Total COD Cash Collected,${state.totalCodCollectedInr}")
            sb.appendLine("Total COD Deposited,${state.totalCodDepositedInr}")
            sb.appendLine("Total Outstanding COD Cash,${state.totalOutstandingCodInr}")
            sb.appendLine("Total Rider Payouts Settled,${state.totalRiderPayoutsSettledInr}")
            sb.appendLine("Total Pending Rider Payouts,${state.totalPendingRiderPayoutsInr}")
            sb.appendLine()
            sb.appendLine("OrderID,Shop,Customer,Status,SubtotalINR,DeliveryFeeINR,RiderEarningINR,TotalINR,CreatedAt")
            state.orders.forEach { o ->
                val safeShop = o.shopName.replace(",", " ")
                val safeCust = o.customerName.replace(",", " ")
                sb.appendLine("${o.id},$safeShop,$safeCust,${o.status},${o.subtotalInr},${o.deliveryChargeInr},${o.riderEarningInr},${o.totalInr},${o.createdAt.orEmpty()}")
            }
            file.writeText(sb.toString())
            file
        }.getOrNull()
    }

    fun signOut(onSignedOut: () -> Unit) {
        viewModelScope.launch {
            pollingJob?.cancel()
            repository.signOutAdmin()
            knownOrderIds = emptySet()
            _uiState.value = AdminUiState()
            emitMessage("Signed out from BwrCart Admin")
            onSignedOut()
        }
    }

    fun emitMessage(msg: String) {
        _messages.tryEmit(msg)
    }

    class Factory(
        private val appContext: Context,
        private val repository: AdminRepository,
        private val networkMonitor: NetworkStatusMonitor
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return AdminViewModel(appContext, repository, networkMonitor) as T
        }
    }
}
