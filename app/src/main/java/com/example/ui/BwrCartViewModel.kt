package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.model.BaruaSagarGeo
import com.example.data.model.BusinessHoursStatus
import com.example.data.model.CartItem
import com.example.data.model.NotificationPrefs
import com.example.data.model.Order
import com.example.data.model.Product
import com.example.data.model.PromoBanner
import com.example.data.model.QuickFilter
import com.example.data.model.SavedAddress
import com.example.data.model.ServiceTab
import com.example.data.model.Store
import com.example.data.model.UserSession
import com.example.data.repository.AuthResult
import com.example.data.repository.BwrCartRepository
import com.example.data.repository.PlaceOrderResult
import com.example.util.DetectedLocationResult
import com.example.util.LocationHelper
import com.example.util.NetworkMonitor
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
import java.util.UUID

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
    val isRefreshing: Boolean = false
)

class BwrCartViewModel(
    private val repository: BwrCartRepository,
    private val networkMonitor: NetworkMonitor,
    private val locationHelper: LocationHelper
) : ViewModel() {

    val promoBanners: List<PromoBanner> = repository.getPromoBanners()
    val allStores: List<Store> = repository.getStores()
    val allProducts: List<Product> = repository.getProducts()
    val isSupabaseConfigured: Boolean = repository.isSupabaseConfigured

    private val _homeState = MutableStateFlow(HomeFilterState())
    val homeState: StateFlow<HomeFilterState> = _homeState.asStateFlow()

    private val _businessHours = MutableStateFlow(BaruaSagarGeo.currentBusinessHoursStatus())
    val businessHours: StateFlow<BusinessHoursStatus> = _businessHours.asStateFlow()

    val isOnline: StateFlow<Boolean> = networkMonitor.observeOnlineState()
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

    val orders: StateFlow<List<Order>> = repository.orders
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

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

    private val _checkoutIdempotencyKey = MutableStateFlow(UUID.randomUUID().toString())
    val checkoutIdempotencyKey: StateFlow<String> = _checkoutIdempotencyKey.asStateFlow()

    private val _authLoading = MutableStateFlow(false)
    val authLoading: StateFlow<Boolean> = _authLoading.asStateFlow()

    private val _detectingGps = MutableStateFlow(false)
    val detectingGps: StateFlow<Boolean> = _detectingGps.asStateFlow()

    private val _snackbarMessages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val snackbarMessages = _snackbarMessages.asSharedFlow()

    init {
        viewModelScope.launch {
            repository.ensureDefaultAddressesSeeded()
            // Brief realistic skeleton shimmer on cold start
            delay(550)
            _homeState.update { it.copy(isInitialLoading = false) }
        }
        viewModelScope.launch {
            while (true) {
                delay(60_000L)
                _businessHours.value = BaruaSagarGeo.currentBusinessHoursStatus()
            }
        }
    }

    fun selectServiceTab(tab: ServiceTab) {
        _homeState.update {
            it.copy(
                selectedServiceTab = tab,
                selectedCategoryId = null,
                selectedFilter = QuickFilter.ALL
            )
        }
    }

    fun selectCategory(categoryId: String?) {
        _homeState.update {
            val toggled = if (it.selectedCategoryId == categoryId) null else categoryId
            it.copy(selectedCategoryId = toggled)
        }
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
        _homeState.update { it.copy(searchQuery = query) }
    }

    fun refreshHome() {
        if (_homeState.value.isRefreshing) return
        viewModelScope.launch {
            _homeState.update { it.copy(isRefreshing = true) }
            _businessHours.value = BaruaSagarGeo.currentBusinessHoursStatus()
            delay(650)
            _homeState.update { it.copy(isRefreshing = false) }
            if (!isOnline.value) {
                emitMessage("You are offline. Showing saved local catalog preview.")
            }
        }
    }

    fun getStoreById(storeId: String): Store? = repository.getStoreById(storeId)

    fun getProductsForStore(storeId: String): List<Product> = repository.getProductsForStore(storeId)

    fun observeOrder(orderId: String) = repository.observeOrderById(orderId)

    fun addProductToCart(product: Product) {
        viewModelScope.launch {
            val added = repository.addOrIncrementCartItem(product, clearExistingDifferentStore = false)
            if (!added) {
                val existingStoreName = cartItems.value.firstOrNull()?.storeName ?: "another store"
                _storeSwitchPrompt.value = StoreSwitchPrompt(
                    currentStoreName = existingStoreName,
                    pendingProduct = product
                )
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
        viewModelScope.launch {
            repository.updateCartQuantity(productId, delta)
        }
    }

    fun removeCartItem(productId: String) {
        viewModelScope.launch {
            repository.removeCartItem(productId)
        }
    }

    fun toggleFavoriteStore(storeId: String) {
        viewModelScope.launch {
            repository.toggleFavoriteStore(storeId)
        }
    }

    fun detectGpsLocation(onResult: (DetectedLocationResult) -> Unit) {
        viewModelScope.launch {
            _detectingGps.value = true
            val result = locationHelper.detectCurrentLocation()
            _detectingGps.value = false
            onResult(result)
            emitMessage(result.sourceNote)
        }
    }

    fun reverseGeocodePin(lat: Double, lng: Double, onResult: (DetectedLocationResult) -> Unit) {
        viewModelScope.launch {
            val result = locationHelper.reverseGeocode(lat, lng)
            onResult(result)
        }
    }

    fun saveAddress(address: SavedAddress, onSaved: () -> Unit = {}) {
        viewModelScope.launch {
            repository.saveAddress(address, selectImmediately = true)
            emitMessage("Address saved for Barua Sagar (${address.pinCode})")
            onSaved()
        }
    }

    fun selectAddress(addressId: String) {
        viewModelScope.launch {
            repository.selectAddress(addressId)
        }
    }

    fun deleteAddress(addressId: String) {
        viewModelScope.launch {
            repository.deleteAddress(addressId)
            emitMessage("Address removed")
        }
    }

    fun refreshCheckoutSessionKey() {
        _checkoutIdempotencyKey.value = UUID.randomUUID().toString()
    }

    fun submitOrder(
        address: SavedAddress,
        customerName: String,
        customerPhone: String,
        onSuccess: (Order) -> Unit
    ) {
        if (_isSubmittingOrder.value) return
        viewModelScope.launch {
            _isSubmittingOrder.value = true
            val result = repository.placeOrder(
                idempotencyKey = _checkoutIdempotencyKey.value,
                address = address,
                customerName = customerName,
                customerPhone = customerPhone
            )
            _isSubmittingOrder.value = false
            when (result) {
                is PlaceOrderResult.Success -> {
                    _checkoutIdempotencyKey.value = UUID.randomUUID().toString()
                    onSuccess(result.order)
                }
                is PlaceOrderResult.Error -> {
                    emitMessage(result.message)
                }
            }
        }
    }

    fun cancelOrder(orderId: String) {
        viewModelScope.launch {
            val cancelled = repository.cancelOrderWithinWindow(orderId)
            if (cancelled) {
                emitMessage("Order cancelled within 60-second window")
            } else {
                emitMessage("Cancellation window (60s) has expired")
            }
        }
    }

    fun advanceOrderStatusDemo(orderId: String) {
        viewModelScope.launch {
            repository.advanceOrderStatusManually(orderId)
        }
    }

    fun submitReview(orderId: String, stars: Int, comment: String) {
        viewModelScope.launch {
            repository.submitOrderReview(orderId, stars, comment)
            emitMessage("Thank you for rating your order $stars/5!")
        }
    }

    fun reorder(order: Order, onDone: () -> Unit) {
        viewModelScope.launch {
            repository.reorderFromPastOrder(order)
            emitMessage("Items from ${order.storeName} added to your cart")
            onDone()
        }
    }

    fun signIn(email: String, password: String, onSuccess: () -> Unit) {
        if (_authLoading.value) return
        viewModelScope.launch {
            _authLoading.value = true
            val res = repository.signIn(email, password)
            _authLoading.value = false
            when (res) {
                is AuthResult.Success -> {
                    emitMessage(res.message)
                    onSuccess()
                }
                is AuthResult.Error -> emitMessage(res.message)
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
                is AuthResult.Success -> {
                    emitMessage(res.message)
                    onSuccess()
                }
                is AuthResult.Error -> emitMessage(res.message)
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
                is AuthResult.Success -> {
                    emitMessage(res.message)
                    onSent()
                }
                is AuthResult.Error -> emitMessage(res.message)
            }
        }
    }

    fun updateProfile(fullName: String, phone: String) {
        val cleanName = fullName.trim()
        val cleanPhone = phone.filter { it.isDigit() }
        if (cleanName.length < 2) {
            emitMessage("Name must be at least 2 characters.")
            return
        }
        if (cleanPhone.isNotEmpty() && cleanPhone.length != 10) {
            emitMessage("Mobile number must be 10 digits.")
            return
        }
        viewModelScope.launch {
            repository.updateCustomerProfile(cleanName, cleanPhone)
            emitMessage("Profile updated")
        }
    }

    fun updateNotificationPrefs(prefs: NotificationPrefs) {
        viewModelScope.launch {
            repository.saveNotificationPrefs(prefs)
        }
    }

    fun logout(onDone: () -> Unit) {
        viewModelScope.launch {
            repository.signOut()
            emitMessage("Logged out securely")
            onDone()
        }
    }

    fun emitMessage(msg: String) {
        _snackbarMessages.tryEmit(msg)
    }

    class Factory(
        private val repository: BwrCartRepository,
        private val networkMonitor: NetworkMonitor,
        private val locationHelper: LocationHelper
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return BwrCartViewModel(repository, networkMonitor, locationHelper) as T
        }
    }
}
