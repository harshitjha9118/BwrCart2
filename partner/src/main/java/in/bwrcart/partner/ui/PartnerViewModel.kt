package `in`.bwrcart.partner.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import `in`.bwrcart.core.geo.GeoUtils
import `in`.bwrcart.core.geo.NetworkStatusMonitor
import `in`.bwrcart.core.geo.RealLocationHelper
import `in`.bwrcart.core.model.ApiResult
import `in`.bwrcart.core.model.AppSettingsDto
import `in`.bwrcart.core.model.AuthSession
import `in`.bwrcart.core.model.CodDepositDto
import `in`.bwrcart.core.model.OrderDto
import `in`.bwrcart.core.model.RiderSettlementDto
import `in`.bwrcart.partner.data.PartnerRepository
import `in`.bwrcart.partner.service.IncomingOrderAlertManager
import `in`.bwrcart.partner.service.RiderLocationService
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
import java.util.Calendar

data class PartnerUiState(
    val isLoading: Boolean = false,
    val isAuthLoading: Boolean = false,
    val isOnlineDuty: Boolean = false,
    val isAdvancingOrder: Boolean = false,
    val isRespondingOffer: Boolean = false,
    val riderLat: Double? = null,
    val riderLng: Double? = null,
    val gpsStatusText: String = "Location waiting for GPS fix",
    val onlineDurationSeconds: Long = 0L,
    val myOrders: List<OrderDto> = emptyList(),
    val availableOffers: List<OrderDto> = emptyList(),
    val incomingOfferPopup: OrderDto? = null,
    val incomingCountdownSec: Int = 45,
    val settlements: List<RiderSettlementDto> = emptyList(),
    val codDeposits: List<CodDepositDto> = emptyList(),
    val settings: AppSettingsDto = AppSettingsDto(),
    val completedDeliveryCelebration: OrderDto? = null,
    val syncError: String? = null
) {
    val activeOrder: OrderDto?
        get() = myOrders.firstOrNull {
            it.status.lowercase() in setOf("assigned", "arrived_shop", "picked_up")
        }

    val deliveredOrders: List<OrderDto>
        get() = myOrders.filter { it.status.equals("delivered", ignoreCase = true) }

    val totalEarnedInr: Int
        get() = deliveredOrders.sumOf { it.riderEarningInr }

    val totalPaidSettlementsInr: Int
        get() = settlements.sumOf { it.amountInr }

    val pendingPayoutInr: Int
        get() = (totalEarnedInr - totalPaidSettlementsInr).coerceAtLeast(0)

    val totalCodCollectedInr: Int
        get() = deliveredOrders
            .filter { it.paymentMethod.equals("COD", ignoreCase = true) }
            .sumOf { it.totalInr }

    val totalCodDepositedInr: Int
        get() = codDeposits.sumOf { it.amountInr }

    val outstandingCodCashInr: Int
        get() = (totalCodCollectedInr - totalCodDepositedInr).coerceAtLeast(0)

    fun isToday(iso: String?): Boolean {
        val millis = GeoUtils.parseIsoMillis(iso) ?: return false
        val now = Calendar.getInstance()
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        return now.get(Calendar.YEAR) == cal.get(Calendar.YEAR) &&
            now.get(Calendar.DAY_OF_YEAR) == cal.get(Calendar.DAY_OF_YEAR)
    }

    val todayDeliveredCount: Int
        get() = deliveredOrders.count { isToday(it.updatedAt ?: it.createdAt) }

    val todayEarningsInr: Int
        get() = deliveredOrders.filter { isToday(it.updatedAt ?: it.createdAt) }.sumOf { it.riderEarningInr }
}

class PartnerViewModel(
    private val appContext: Context,
    private val repository: PartnerRepository,
    private val networkMonitor: NetworkStatusMonitor,
    private val locationHelper: RealLocationHelper,
    private val alertManager: IncomingOrderAlertManager
) : ViewModel() {

    val session: StateFlow<AuthSession> = repository.sessionFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AuthSession())

    val isDarkMode: StateFlow<Boolean> = repository.darkModeFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val isOnlineNetwork: StateFlow<Boolean> = networkMonitor.observeOnline()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val isConfigured: Boolean = repository.isConfigured

    private val _uiState = MutableStateFlow(PartnerUiState())
    val uiState: StateFlow<PartnerUiState> = _uiState.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages = _messages.asSharedFlow()

    private val dismissedOfferIds = mutableSetOf<String>()
    private var countdownJob: Job? = null
    private var onlineTimerJob: Job? = null
    private var pollingJob: Job? = null

    fun verifySessionOnLaunch(onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            when (val res = repository.verifyActiveRiderSession()) {
                is ApiResult.Success -> {
                    startRealtimePollingLoop(res.data.userId)
                    onResult(true)
                }
                is ApiResult.Error -> {
                    stopAllActiveServices()
                    onResult(false)
                }
            }
        }
    }

    fun signIn(email: String, password: String, onSuccess: () -> Unit) {
        if (_uiState.value.isAuthLoading) return
        viewModelScope.launch {
            _uiState.update { it.copy(isAuthLoading = true) }
            val res = repository.signInRider(email, password)
            _uiState.update { it.copy(isAuthLoading = false) }
            when (res) {
                is ApiResult.Success -> {
                    startRealtimePollingLoop(res.data.userId)
                    emitMessage("Welcome, ${res.data.fullName.ifBlank { "Partner" }}")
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

    fun setDarkMode(enabled: Boolean) {
        viewModelScope.launch { repository.setDarkMode(enabled) }
    }

    fun toggleOnlineDuty(goOnline: Boolean) {
        val currentSession = session.value
        if (!currentSession.isAuthenticated) return

        if (goOnline && !locationHelper.hasLocationPermission()) {
            emitMessage("Location permission is required to go online and receive Barua Sagar deliveries.")
            return
        }

        viewModelScope.launch {
            if (goOnline) {
                val loc = locationHelper.fetchCurrentGpsLocation()
                val res = repository.reportRiderStatus(
                    isOnline = true,
                    lat = loc?.latitude,
                    lng = loc?.longitude,
                    accuracy = loc?.accuracy
                )
                when (res) {
                    is ApiResult.Success -> {
                        RiderLocationService.start(appContext)
                        startOnlineDurationTimer()
                        _uiState.update {
                            it.copy(
                                isOnlineDuty = true,
                                riderLat = loc?.latitude ?: it.riderLat,
                                riderLng = loc?.longitude ?: it.riderLng,
                                gpsStatusText = if (loc != null) {
                                    "Live GPS active (${String.format("%.4f", loc.latitude)}, ${String.format("%.4f", loc.longitude)})"
                                } else {
                                    "Online • Acquiring high-accuracy GPS fix…"
                                }
                            )
                        }
                        syncNow()
                        emitMessage("You are now ONLINE for automatic Barua Sagar dispatch")
                    }
                    is ApiResult.Error -> emitMessage(res.message)
                }
            } else {
                val hasActive = _uiState.value.activeOrder != null
                if (hasActive) {
                    emitMessage("Complete your active delivery before going offline.")
                    return@launch
                }
                alertManager.stopAlertImmediately()
                countdownJob?.cancel()
                onlineTimerJob?.cancel()
                RiderLocationService.stop(appContext)
                repository.reportRiderStatus(isOnline = false, lat = _uiState.value.riderLat, lng = _uiState.value.riderLng)
                _uiState.update {
                    it.copy(
                        isOnlineDuty = false,
                        incomingOfferPopup = null,
                        availableOffers = emptyList(),
                        gpsStatusText = "Offline • GPS tracking paused"
                    )
                }
                emitMessage("You are now OFFLINE")
            }
        }
    }

    fun syncNow() {
        val riderId = session.value.userId
        if (riderId.isBlank()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = it.myOrders.isEmpty(), syncError = null) }
            // Refresh GPS fix if permitted
            if (_uiState.value.isOnlineDuty && locationHelper.hasLocationPermission()) {
                locationHelper.fetchCurrentGpsLocation()?.let { loc ->
                    _uiState.update {
                        it.copy(
                            riderLat = loc.latitude,
                            riderLng = loc.longitude,
                            gpsStatusText = "GPS active (${String.format("%.4f", loc.latitude)}, ${String.format("%.4f", loc.longitude)})"
                        )
                    }
                }
            }

            when (val res = repository.syncPartnerDashboard(riderId, _uiState.value.isOnlineDuty)) {
                is ApiResult.Success -> {
                    val snap = res.data
                    val active = snap.myOrders.firstOrNull {
                        it.status.lowercase() in setOf("assigned", "arrived_shop", "picked_up")
                    }
                    val currentPopup = _uiState.value.incomingOfferPopup
                    val stillValidPopup = currentPopup?.takeIf { popup ->
                        active == null && snap.availableOffers.any { it.id == popup.id }
                    }
                    if (currentPopup != null && stillValidPopup == null) {
                        // Offer was accepted by another rider, cancelled, or withdrawn -> stop alarm immediately!
                        alertManager.stopAlertImmediately()
                        countdownJob?.cancel()
                    }

                    val nextOfferToPop = if (stillValidPopup != null) {
                        stillValidPopup
                    } else if (active == null && _uiState.value.isOnlineDuty) {
                        snap.availableOffers.firstOrNull { it.id !in dismissedOfferIds }
                    } else {
                        null
                    }

                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            myOrders = snap.myOrders,
                            availableOffers = if (active == null) snap.availableOffers else emptyList(),
                            incomingOfferPopup = nextOfferToPop,
                            settlements = snap.settlements,
                            codDeposits = snap.codDeposits,
                            settings = snap.settings,
                            syncError = null
                        )
                    }

                    if (nextOfferToPop != null && currentPopup?.id != nextOfferToPop.id) {
                        triggerIncomingOfferAlert(nextOfferToPop, snap.settings.requestExpirySeconds)
                    }
                }
                is ApiResult.Error -> {
                    _uiState.update { it.copy(isLoading = false, syncError = res.message) }
                }
            }
        }
    }

    private fun triggerIncomingOfferAlert(offer: OrderDto, expirySeconds: Int) {
        alertManager.startRepeatingAlert()
        countdownJob?.cancel()
        val totalSec = expirySeconds.coerceIn(15, 120)
        _uiState.update { it.copy(incomingCountdownSec = totalSec) }
        countdownJob = viewModelScope.launch {
            var remaining = totalSec
            while (remaining > 0) {
                delay(1000L)
                remaining -= 1
                _uiState.update { it.copy(incomingCountdownSec = remaining) }
            }
            // Expired: stop sound immediately and dismiss so backend can reoffer to other riders
            alertManager.stopAlertImmediately()
            dismissedOfferIds.add(offer.id)
            _uiState.update { it.copy(incomingOfferPopup = null) }
            emitMessage("Delivery request expired and returned to dispatch pool.")
        }
    }

    fun acceptOrder(orderId: String, onAccepted: () -> Unit = {}) {
        if (_uiState.value.isRespondingOffer) return
        alertManager.stopAlertImmediately()
        countdownJob?.cancel()
        viewModelScope.launch {
            _uiState.update { it.copy(isRespondingOffer = true) }
            val res = repository.respondToDeliveryOffer(orderId = orderId, accept = true)
            _uiState.update { it.copy(isRespondingOffer = false, incomingOfferPopup = null) }
            when (res) {
                is ApiResult.Success -> {
                    emitMessage("Order accepted! Proceed to pickup shop.")
                    syncNow()
                    onAccepted()
                }
                is ApiResult.Error -> {
                    dismissedOfferIds.add(orderId)
                    emitMessage(res.message)
                    syncNow()
                }
            }
        }
    }

    fun rejectOrder(orderId: String) {
        if (_uiState.value.isRespondingOffer) return
        alertManager.stopAlertImmediately()
        countdownJob?.cancel()
        dismissedOfferIds.add(orderId)
        viewModelScope.launch {
            _uiState.update { it.copy(isRespondingOffer = true, incomingOfferPopup = null) }
            val res = repository.respondToDeliveryOffer(orderId = orderId, accept = false)
            _uiState.update { it.copy(isRespondingOffer = false) }
            when (res) {
                is ApiResult.Success -> emitMessage("Order declined and reoffered to other online riders.")
                is ApiResult.Error -> emitMessage(res.message)
            }
            syncNow()
        }
    }

    fun advanceActiveOrder(orderId: String, nextStatus: String, onCompleted: (OrderDto) -> Unit = {}) {
        if (_uiState.value.isAdvancingOrder) return
        viewModelScope.launch {
            _uiState.update { it.copy(isAdvancingOrder = true) }
            val res = repository.advanceOrderStatus(orderId, nextStatus)
            _uiState.update { it.copy(isAdvancingOrder = false) }
            when (res) {
                is ApiResult.Success -> {
                    val updated = res.data
                    if (nextStatus.equals("delivered", ignoreCase = true)) {
                        _uiState.update { it.copy(completedDeliveryCelebration = updated) }
                        onCompleted(updated)
                    } else {
                        val label = when (nextStatus) {
                            "arrived_shop" -> "Marked arrived at pickup shop"
                            "picked_up" -> "Pickup confirmed — head to customer"
                            else -> "Order status updated"
                        }
                        emitMessage(label)
                    }
                    syncNow()
                }
                is ApiResult.Error -> emitMessage(res.message)
            }
        }
    }

    fun dismissCompletedCelebration() {
        _uiState.update { it.copy(completedDeliveryCelebration = null) }
    }

    fun signOut(onSignedOut: () -> Unit) {
        viewModelScope.launch {
            stopAllActiveServices()
            repository.signOutRider()
            _uiState.value = PartnerUiState()
            emitMessage("Signed out securely")
            onSignedOut()
        }
    }

    private fun startRealtimePollingLoop(riderId: String) {
        pollingJob?.cancel()
        pollingJob = viewModelScope.launch {
            syncNow()
            while (true) {
                delay(6_000L)
                if (session.value.userId == riderId && session.value.isAuthenticated) {
                    syncNow()
                } else {
                    break
                }
            }
        }
    }

    private fun startOnlineDurationTimer() {
        onlineTimerJob?.cancel()
        onlineTimerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                _uiState.update { it.copy(onlineDurationSeconds = it.onlineDurationSeconds + 1) }
            }
        }
    }

    private fun stopAllActiveServices() {
        alertManager.stopAlertImmediately()
        countdownJob?.cancel()
        onlineTimerJob?.cancel()
        pollingJob?.cancel()
        RiderLocationService.stop(appContext)
    }

    fun emitMessage(msg: String) {
        _messages.tryEmit(msg)
    }

    override fun onCleared() {
        alertManager.stopAlertImmediately()
        super.onCleared()
    }

    class Factory(
        private val appContext: Context,
        private val repository: PartnerRepository,
        private val networkMonitor: NetworkStatusMonitor,
        private val locationHelper: RealLocationHelper,
        private val alertManager: IncomingOrderAlertManager
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return PartnerViewModel(appContext, repository, networkMonitor, locationHelper, alertManager) as T
        }
    }
}
