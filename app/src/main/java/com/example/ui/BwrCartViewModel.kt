package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.model.BaruaSagarGeo
import com.example.data.model.BusinessHoursStatus
import com.example.data.model.CartItem
import com.example.data.model.LiveRiderLocation
import com.example.data.model.NotificationPrefs
import com.example.data.model.Order
import com.example.data.model.Product
import com.example.data.model.PromoBanner
import com.example.data.model.QuickFilter
import com.example.data.model.SavedAddress
import com.example.data.model.ServiceTab
import com.example.data.model.Store
import com.example.data.model.StorefrontConfig
import com.example.data.model.UserSession
import com.example.data.repository.BwrCartRepository
import `in`.bwrcart.core.geo.NetworkStatusMonitor
import `in`.bwrcart.core.geo.RealGeocodedAddress
import `in`.bwrcart.core.geo.RealLocationHelper
import `in`.bwrcart.core.model.ApiResult
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.Job

data class StoreSwitchPrompt(
    val currentStoreName: String,
    val pendingProduct: Product
)

data class HomeFilterState(
    val selectedServiceTab: ServiceTab = ServiceTab.FOOD,
    val selectedCategoryId: String? = null,
    val selectedFilter: QuickFilter = QuickFilter.ALL,
    val searchQuery: String = "",
    val isInitialLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val catalogError: String? = null
)

class BwrCartViewModel(
    private val repository: BwrCartRepository,
    private val networkMonitor: NetworkStatusMonitor,
    private val locationHelper: RealLocationHelper
) : ViewModel() {

    private val _notificationOrders = MutableSharedFlow<String>(extraBufferCapacity = 1)
    val notificationOrders = _notificationOrders.asSharedFlow()
    fun openNotification(id: String) { _notificationOrders.tryEmit(id) }

    val promoBanners: List<PromoBanner> = repository.getPromoBanners()
    val isSupabaseConfigured: Boolean = repository.isSupabaseConfigured

    private val _stores = MutableStateFlow<List<Store>>(emptyList())
    val stores: StateFlow<List<Store>> = _stores.asStateFlow()

    private val _products = MutableStateFlow<List<Product>>(emptyList())
    val products: StateFlow<List<Product>> = _products.asStateFlow()

    private val _storefrontConfig = MutableStateFlow(StorefrontConfig())
    val storefrontConfig: StateFlow<StorefrontConfig> = _storefrontConfig.asStateFlow()

    private val _orders = MutableStateFlow<List<Order>>(emptyList())
    val orders: StateFlow<List<Order>> = _orders.asStateFlow()

    private val _trackedOrder = MutableStateFlow<Order?>(null)
    val trackedOrder: StateFlow<Order?> = _trackedOrder.asStateFlow()

    private val _trackedRider = MutableStateFlow<LiveRiderLocation?>(null)
    val trackedRider: StateFlow<LiveRiderLocation?> = _trackedRider.asStateFlow()

    private val _homeState = MutableStateFlow(HomeFilterState())
    val homeState: StateFlow<HomeFilterState> = _homeState.asStateFlow()

    private val _businessHours = MutableStateFlow(BaruaSagarGeo.currentBusinessHoursStatus())
    val businessHours: StateFlow<BusinessHoursStatus> = _businessHours.asStateFlow()

    val isOnline: StateFlow<Boolean> = networkMonitor.observeOnline()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val cartItems: StateFlow<List<CartItem>> = repository.cartItems
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val savedAddresses: StateFlow<List<SavedAddress>> = repository.savedAddresses
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeAddressId: StateFlow<String?> = repository.activeAddressId
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val activeAddress: StateFlow<SavedAddress?> = combine(savedAddresses, activeAddressId) { list, activeId ->
        list.firstOrNull { it.id == activeId } ?: list.firstOrNull()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val userSession: StateFlow<UserSession> = repository.userSession
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserSession())

    val notificationPrefs: StateFlow<NotificationPrefs> = repository.notificationPrefs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), NotificationPrefs())

    val favoriteStoreIds: StateFlow<Set<String>> = repository.favoriteStoreIds
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    private val _storeSwitchPrompt = MutableStateFlow<StoreSwitchPrompt?>(null)
    val storeSwitchPrompt: StateFlow<StoreSwitchPrompt?> = _storeSwitchPrompt.asStateFlow()

    private val _isSubmittingOrder = MutableStateFlow(false)
    val isSubmittingOrder: StateFlow<Boolean> = _isSubmittingOrder.asStateFlow()


    private val _authLoading = MutableStateFlow(false)
    val authLoading: StateFlow<Boolean> = _authLoading.asStateFlow()

    private val _detectingGps = MutableStateFlow(false)
    val detectingGps: StateFlow<Boolean> = _detectingGps.asStateFlow()

    private val _snackbarMessages = MutableSharedFlow<String>(extraBufferCapacity = 6)
    val snackbarMessages = _snackbarMessages.asSharedFlow()

    init {
        viewModelScope.launch {
            repository.orderChanges.collect {
                refreshOrders()
                trackingId?.let { pollTrackedOrderOnce(it) }
            }
        }
        refreshCatalog(initial = true)
        refreshOrders()
        viewModelScope.launch {
            while (true) {
                delay(60_000L)
                val cfg = _storefrontConfig.value
                _businessHours.value = BaruaSagarGeo.currentBusinessHoursStatus(cfg.openHourIst, cfg.closeHourIst)
            }
        }
    }

    fun refreshCatalog(initial: Boolean = false) {
        viewModelScope.launch {
            _homeState.update {
                it.copy(
                    isInitialLoading = initial,
                    isRefreshing = !initial,
                    catalogError = null
                )
            }
            when (val res = repository.fetchLiveCatalog()) {
                is ApiResult.Success -> {
                    _stores.value = res.data.stores
                    _products.value = res.data.products
                    _storefrontConfig.value = res.data.config
                    _businessHours.value = BaruaSagarGeo.currentBusinessHoursStatus(
                        res.data.config.openHourIst,
                        res.data.config.closeHourIst
                    )
                    _homeState.update { it.copy(isInitialLoading = false, isRefreshing = false, catalogError = null) }
                }
                is ApiResult.Error -> {
                    _homeState.update { it.copy(isInitialLoading = false, isRefreshing = false, catalogError = res.message) }
                }
            }
        }
    }

    fun refreshOrders() {
        viewModelScope.launch {
            when (val res = repository.fetchCustomerOrders()) {
                is ApiResult.Success -> _orders.value = res.data
                is ApiResult.Error -> if (!res.isAuthError) emitMessage(res.message)
            }
        }
    }

    private var trackingJob: Job? = null
    private var trackingId: String? = null
    private val _deliveryCode = MutableStateFlow<String?>(null)
    val deliveryCode = _deliveryCode.asStateFlow()

    fun stopTracking(orderId: String) {
        if (trackingId != orderId) return
        trackingJob?.cancel()
        trackingId = null
        _trackedRider.value = null
        _deliveryCode.value = null
    }

    fun pollTrackedOrderOnce(orderId: String) {
        if (trackingId != orderId) {
            trackingJob?.cancel()
            _deliveryCode.value = null
            _trackedRider.value = null
            _trackedOrder.value = null
            trackingId = orderId
        } else if (trackingJob?.isActive == true) return
        trackingJob = viewModelScope.launch {
            when (val orderRes = repository.fetchSingleOrder(orderId)) {
                is ApiResult.Success -> {
                    _trackedOrder.value = orderRes.data
                    val updatedList = _orders.value.toMutableList()
                    orderRes.data?.let { fresh ->
                        val idx = updatedList.indexOfFirst { it.id == fresh.id }
                        if (idx >= 0) updatedList[idx] = fresh else updatedList.add(0, fresh)
                        _orders.value = updatedList
                    }
                }
                is ApiResult.Error -> {
                    _trackedRider.value = null
                    return@launch
                }
            }
            if (_trackedOrder.value?.status != com.example.data.model.OrderStatus.PICKED_UP) {
                _trackedRider.value = null
                _deliveryCode.value = null
                return@launch
            }
            if (_deliveryCode.value == null) _deliveryCode.value = repository.deliveryCode(orderId)
            when (val riderRes = repository.trackMyRider(orderId)) {
                is ApiResult.Success -> _trackedRider.value = riderRes.data
                is ApiResult.Error -> _trackedRider.value = null
            }
        }
    }

    fun selectServiceTab(tab: ServiceTab) {
        _homeState.update { it.copy(selectedServiceTab = tab, selectedCategoryId = null, selectedFilter = QuickFilter.ALL) }
    }

    fun selectCategory(categoryId: String?) {
        _homeState.update { it.copy(selectedCategoryId = if (it.selectedCategoryId == categoryId) null else categoryId) }
    }

    fun selectBannerTarget(banner: PromoBanner) {
        _homeState.update {
            it.copy(
                selectedServiceTab = banner.targetServiceTab,
                selectedCategoryId = banner.targetCategoryId,
                selectedFilter = QuickFilter.ALL
            )
        }
    }

    fun selectFilter(filter: QuickFilter) {
        _homeState.update { it.copy(selectedFilter = filter) }
    }

    fun updateSearchQuery(query: String) {
        _homeState.update {
            if (query.isBlank()) it.copy(searchQuery = "")
            else it.copy(searchQuery = query, selectedCategoryId = null, selectedFilter = QuickFilter.ALL)
        }
    }

    fun getStoreById(storeId: String): Store? = _stores.value.firstOrNull { it.id == storeId }

    fun getProductsForStore(storeId: String): List<Product> =
        _products.value.filter { it.storeId == storeId }

    fun addProductToCart(product: Product) {
        if (!product.isAvailable) {
            emitMessage("${product.name} is currently out of stock.")
            return
        }
        viewModelScope.launch {
            val added = repository.addOrIncrementCartItem(product, clearExistingDifferentStore = false)
            if (!added) {
                val existingStoreName = cartItems.value.firstOrNull()?.storeName ?: "another shop"
                _storeSwitchPrompt.value = StoreSwitchPrompt(existingStoreName, product)
            }
        }
    }

    fun confirmReplaceCartAndAdd() {
        val prompt = _storeSwitchPrompt.value ?: return
        _storeSwitchPrompt.value = null
        viewModelScope.launch {
            repository.addOrIncrementCartItem(prompt.pendingProduct, clearExistingDifferentStore = true)
            emitMessage("Cart updated with ${prompt.pendingProduct.name}")
        }
    }

    fun dismissStoreSwitchPrompt() {
        _storeSwitchPrompt.value = null
    }

    fun updateCartQuantity(productId: String, delta: Int) {
        viewModelScope.launch { repository.updateCartQuantity(productId, delta) }
    }

    fun removeCartItem(productId: String) {
        viewModelScope.launch { repository.removeCartItem(productId) }
    }

    fun toggleFavoriteStore(storeId: String) {
        viewModelScope.launch { repository.toggleFavoriteStore(storeId) }
    }

    fun detectRealGpsLocation(onResult: (RealGeocodedAddress, Boolean?) -> Unit) {
        viewModelScope.launch {
            _detectingGps.value = true
            val loc = locationHelper.fetchCurrentGpsLocation()
            if (loc == null) {
                _detectingGps.value = false
                emitMessage("Unable to obtain GPS fix. Enable location services or tap your location on the map.")
                return@launch
            }
            val geocoded = locationHelper.reverseGeocodeExact(loc.latitude, loc.longitude, hasGpsFix = true)
            val serverCheck = repository.verifyDeliveryBoundaryServer(loc.latitude, loc.longitude)
            val within = (serverCheck as? ApiResult.Success)?.data
            _detectingGps.value = false
            onResult(geocoded, within)
        }
    }

    fun reverseGeocodeAndVerifyPin(lat: Double, lng: Double, onResult: (RealGeocodedAddress, Boolean?) -> Unit) {
        viewModelScope.launch {
            val geocoded = locationHelper.reverseGeocodeExact(lat, lng, hasGpsFix = false)
            val serverCheck = repository.verifyDeliveryBoundaryServer(lat, lng)
            val within = (serverCheck as? ApiResult.Success)?.data
            onResult(geocoded, within)
        }
    }

    private var savingAddress: Job? = null

    fun saveAddress(address: SavedAddress, onSaved: () -> Unit = {}) {
        if (savingAddress?.isActive == true) return
        savingAddress = viewModelScope.launch {
            val serverCheck = repository.verifyDeliveryBoundaryServer(address.latitude, address.longitude)
            val verifiedWithin = when (serverCheck) {
                is ApiResult.Success -> serverCheck.data
                is ApiResult.Error -> {
                    emitMessage(serverCheck.message)
                    return@launch
                }
            }
            if (!verifiedWithin) {
                emitMessage("This pin is outside the Barua Sagar delivery boundary.")
                return@launch
            }
            repository.saveAddress(address.copy(isWithinBoundary = true), selectImmediately = true)
            emitMessage("Address saved")
            onSaved()
        }
    }

    fun selectAddress(addressId: String) {
        viewModelScope.launch { repository.selectAddress(addressId) }
    }

    fun deleteAddress(addressId: String) {
        viewModelScope.launch {
            repository.deleteAddress(addressId)
            emitMessage("Address deleted")
        }
    }

    fun submitOrder(
        address: SavedAddress,
        customerName: String,
        customerPhone: String,
        onSuccess: (Order) -> Unit
    ) {
        if (_isSubmittingOrder.value) return
        if (!userSession.value.isLoggedIn) {
            emitMessage("Please sign in to your BwrCart account before placing an order.")
            return
        }
        viewModelScope.launch {
            _isSubmittingOrder.value = true
            val res = repository.placeOrderOnServer(
                address = address,
                customerName = customerName,
                customerPhone = customerPhone
            )
            _isSubmittingOrder.value = false
            when (res) {
                is ApiResult.Success -> {
                    refreshOrders()
                    onSuccess(res.data)
                }
                is ApiResult.Error -> {
                    emitMessage(res.message)
                }
            }
        }
    }

    fun cancelOrder(orderId: String) {
        viewModelScope.launch {
            when (val res = repository.cancelOrderOnServer(orderId)) {
                is ApiResult.Success -> {
                    _trackedOrder.value = res.data
                    refreshOrders()
                    emitMessage("Order cancelled.")
                }
                is ApiResult.Error -> emitMessage(res.message)
            }
        }
    }

    fun submitReview(orderId: String, stars: Int, comment: String) {
        viewModelScope.launch {
            when (val res = repository.submitOrderReviewOnServer(orderId, stars, comment)) {
                is ApiResult.Success -> {
                    pollTrackedOrderOnce(orderId)
                    refreshOrders()
                    emitMessage("Review submitted ($stars/5).")
                }
                is ApiResult.Error -> emitMessage(res.message)
            }
        }
    }

    fun reorder(order: Order, onDone: () -> Unit) {
        viewModelScope.launch {
            val added = repository.reorderFromPastOrder(order, _products.value)
            if (added) {
                emitMessage("Available items added to your cart")
                onDone()
            } else {
                emitMessage("Items from this past order are currently unavailable.")
            }
        }
    }

    fun signIn(email: String, password: String, onSuccess: () -> Unit) {
        if (_authLoading.value) return
        viewModelScope.launch {
            _authLoading.value = true
            val res = repository.signIn(email, password)
            _authLoading.value = false
            when (res) {
                is ApiResult.Success -> {
                    refreshOrders()
                    emitMessage("Signed in as ${res.data.fullName.ifBlank { res.data.email }}")
                    onSuccess()
                }
                is ApiResult.Error -> emitMessage(res.message)
            }
        }
    }

    fun signUp(fullName: String, phone: String, email: String, password: String, onSuccess: () -> Unit) {
        if (_authLoading.value) return
        viewModelScope.launch {
            _authLoading.value = true
            val res = repository.signUp(fullName, phone, email, password)
            _authLoading.value = false
            when (res) {
                is ApiResult.Success -> {
                    emitMessage("Account created successfully.")
                    onSuccess()
                }
                is ApiResult.Error -> emitMessage(res.message)
            }
        }
    }

    fun forgotPassword(email: String, onSent: () -> Unit) {
        if (_authLoading.value) return
        viewModelScope.launch {
            _authLoading.value = true
            val res = repository.sendPasswordReset(email)
            _authLoading.value = false
            when (res) {
                is ApiResult.Success -> {
                    emitMessage(res.data)
                    onSent()
                }
                is ApiResult.Error -> emitMessage(res.message)
            }
        }
    }

    fun updateProfile(fullName: String, phone: String) {
        viewModelScope.launch {
            when (val res = repository.updateCustomerProfile(fullName, phone)) {
                is ApiResult.Success -> emitMessage("Profile updated")
                is ApiResult.Error -> emitMessage(res.message)
            }
        }
    }

    fun updateNotificationPrefs(prefs: NotificationPrefs) {
        viewModelScope.launch { repository.saveNotificationPrefs(prefs) }
    }

    fun logout(onDone: () -> Unit) {
        viewModelScope.launch {
            trackingJob?.cancel()
            _deliveryCode.value = null
            repository.signOut()
            _orders.value = emptyList()
            _trackedOrder.value = null
            _trackedRider.value = null
            emitMessage("Signed out securely")
            onDone()
        }
    }

    fun emitMessage(msg: String) {
        _snackbarMessages.tryEmit(msg)
    }

    class Factory(
        private val repository: BwrCartRepository,
        private val networkMonitor: NetworkStatusMonitor,
        private val locationHelper: RealLocationHelper
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return BwrCartViewModel(repository, networkMonitor, locationHelper) as T
        }
    }
}
