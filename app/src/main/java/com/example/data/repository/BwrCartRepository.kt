package com.example.data.repository

import android.content.Context
import com.example.data.local.AddressDao
import com.example.data.local.CartDao
import com.example.data.local.CartItemEntity
import com.example.data.local.OrderDao
import com.example.data.local.OrderEntity
import com.example.data.local.SavedAddressEntity
import com.example.data.local.SessionPreferences
import com.example.data.model.AddressLabel
import com.example.data.model.BaruaSagarGeo
import com.example.data.model.CartItem
import com.example.data.model.NotificationPrefs
import com.example.data.model.Order
import com.example.data.model.OrderItemSnapshot
import com.example.data.model.OrderStatus
import com.example.data.model.Product
import com.example.data.model.PromoBanner
import com.example.data.model.RiderInfo
import com.example.data.model.SavedAddress
import com.example.data.model.Store
import com.example.data.model.UserSession
import com.example.data.remote.SampleCatalogData
import com.example.data.remote.SupabaseApiService
import com.example.data.remote.SupabaseConfig
import com.example.data.remote.SupabaseDeviceTokenDto
import com.example.data.remote.SupabaseOrderInsertDto
import com.example.data.remote.SupabaseRecoverRequest
import com.example.data.remote.SupabaseReviewInsertDto
import com.example.data.remote.SupabaseSignInRequest
import com.example.data.remote.SupabaseSignUpRequest
import com.example.notifications.NotificationHelper
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.UUID

sealed class AuthResult {
    data class Success(val session: UserSession, val message: String) : AuthResult()
    data class Error(val message: String) : AuthResult()
}

sealed class PlaceOrderResult {
    data class Success(val order: Order) : PlaceOrderResult()
    data class Error(val message: String) : PlaceOrderResult()
}

class BwrCartRepository(
    private val appContext: Context,
    private val cartDao: CartDao,
    private val addressDao: AddressDao,
    private val orderDao: OrderDao,
    private val sessionPreferences: SessionPreferences,
    private val supabaseApi: SupabaseApiService?
) {
    private val repoScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val orderSubmitMutex = Mutex()
    private val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
    private val orderItemsAdapter = moshi.adapter<List<OrderItemSnapshot>>(
        Types.newParameterizedType(List::class.java, OrderItemSnapshot::class.java)
    )

    val isSupabaseConfigured: Boolean get() = SupabaseConfig.isConfigured

    val cartItems: Flow<List<CartItem>> = cartDao.observeCartItems().map { list ->
        list.map { it.toDomain() }
    }

    val savedAddresses: Flow<List<SavedAddress>> = addressDao.observeAddresses().map { list ->
        list.map { it.toDomain() }
    }

    val orders: Flow<List<Order>> = orderDao.observeOrders().map { list ->
        list.map { it.toDomain() }
    }

    val userSession: Flow<UserSession> = sessionPreferences.userSession
    val activeAddressId: Flow<String?> = sessionPreferences.activeAddressId
    val notificationPrefs: Flow<NotificationPrefs> = sessionPreferences.notificationPrefs
    val favoriteStoreIds: Flow<Set<String>> = sessionPreferences.favoriteStoreIds

    fun observeOrderById(orderId: String): Flow<Order?> =
        orderDao.observeOrderById(orderId).map { it?.toDomain() }

    fun getPromoBanners(): List<PromoBanner> = SampleCatalogData.promoBanners

    fun getStores(): List<Store> = SampleCatalogData.sampleStores

    fun getProducts(): List<Product> = SampleCatalogData.sampleProducts

    fun getStoreById(storeId: String): Store? = SampleCatalogData.sampleStores.firstOrNull { it.id == storeId }

    fun getProductsForStore(storeId: String): List<Product> =
        SampleCatalogData.sampleProducts.filter { it.storeId == storeId }

    suspend fun ensureDefaultAddressesSeeded() {
        val existing = addressDao.getAddressesSnapshot()
        if (existing.isEmpty()) {
            val now = System.currentTimeMillis()
            SampleCatalogData.defaultAddresses.forEachIndexed { index, addr ->
                addressDao.upsertAddress(addr.toEntity(now - index * 1000L))
            }
            sessionPreferences.setActiveAddressId(SampleCatalogData.defaultAddresses.first().id)
        } else if (sessionPreferences.activeAddressId.first().isNullOrBlank()) {
            sessionPreferences.setActiveAddressId(existing.first().id)
        }
    }

    suspend fun addOrIncrementCartItem(product: Product, clearExistingDifferentStore: Boolean = false): Boolean {
        val currentItems = cartDao.getCartItemsSnapshot()
        val existingStoreId = currentItems.firstOrNull()?.storeId
        if (existingStoreId != null && existingStoreId != product.storeId) {
            if (!clearExistingDifferentStore) {
                return false // Signal caller to prompt store switch
            }
            cartDao.clearCart()
        }
        val existing = cartDao.getItemById(product.id)
        val newQty = (existing?.quantity ?: 0) + 1
        cartDao.upsertItem(
            CartItemEntity(
                productId = product.id,
                storeId = product.storeId,
                storeName = product.storeName,
                name = product.name,
                packInfo = product.packInfo,
                unitPriceInr = product.samplePriceInr,
                quantity = newQty.coerceAtMost(20),
                isVeg = product.isVeg,
                imageRes = product.imageRes
            )
        )
        return true
    }

    suspend fun updateCartQuantity(productId: String, delta: Int) {
        val existing = cartDao.getItemById(productId) ?: return
        val nextQty = existing.quantity + delta
        if (nextQty <= 0) {
            cartDao.deleteItem(productId)
        } else {
            cartDao.upsertItem(existing.copy(quantity = nextQty.coerceAtMost(20)))
        }
    }

    suspend fun removeCartItem(productId: String) {
        cartDao.deleteItem(productId)
    }

    suspend fun clearCart() {
        cartDao.clearCart()
    }

    suspend fun saveAddress(address: SavedAddress, selectImmediately: Boolean = true) {
        val verified = address.copy(
            isWithinBoundary = BaruaSagarGeo.isWithinBaruaSagar(
                lat = address.latitude,
                lng = address.longitude,
                pinCode = address.pinCode
            )
        )
        addressDao.upsertAddress(verified.toEntity(System.currentTimeMillis()))
        if (selectImmediately) {
            sessionPreferences.setActiveAddressId(verified.id)
        }
    }

    suspend fun selectAddress(addressId: String) {
        sessionPreferences.setActiveAddressId(addressId)
    }

    suspend fun deleteAddress(addressId: String) {
        addressDao.deleteAddress(addressId)
        val remaining = addressDao.getAddressesSnapshot()
        val currentActive = sessionPreferences.activeAddressId.first()
        if (currentActive == addressId && remaining.isNotEmpty()) {
            sessionPreferences.setActiveAddressId(remaining.first().id)
        }
    }

    suspend fun toggleFavoriteStore(storeId: String) {
        sessionPreferences.toggleFavoriteStore(storeId)
    }

    suspend fun saveNotificationPrefs(prefs: NotificationPrefs) {
        sessionPreferences.saveNotificationPrefs(prefs)
    }

    suspend fun updateCustomerProfile(fullName: String, phone: String) {
        sessionPreferences.updateProfile(fullName, phone)
    }

    suspend fun signIn(email: String, password: String): AuthResult {
        val cleanEmail = email.trim().lowercase()
        if (!cleanEmail.contains("@") || !cleanEmail.contains(".")) {
            return AuthResult.Error("Please enter a valid email address.")
        }
        if (password.length < 6) {
            return AuthResult.Error("Password must be at least 6 characters.")
        }

        val api = supabaseApi
        if (api != null && SupabaseConfig.isConfigured) {
            return runCatching {
                val resp = api.signInWithPassword(
                    apiKey = SupabaseConfig.anonKey,
                    request = SupabaseSignInRequest(email = cleanEmail, password = password)
                )
                if (resp.isSuccessful) {
                    val body = resp.body()
                    val user = body?.user
                    val metaName = user?.userMetadata?.get("full_name")?.toString().orEmpty()
                    val metaPhone = user?.userMetadata?.get("phone")?.toString().orEmpty()
                    val session = UserSession(
                        userId = user?.id ?: UUID.randomUUID().toString(),
                        fullName = metaName.ifBlank { cleanEmail.substringBefore("@").replaceFirstChar { it.uppercase() } },
                        email = user?.email ?: cleanEmail,
                        phone = metaPhone,
                        accessToken = body?.accessToken.orEmpty(),
                        isLoggedIn = true,
                        isPreviewSession = false
                    )
                    sessionPreferences.saveSession(session)
                    syncStoredFcmTokenToSupabase(session)
                    AuthResult.Success(session, "Signed in with Supabase")
                } else {
                    AuthResult.Error("Invalid email or password (${resp.code()}).")
                }
            }.getOrElse {
                AuthResult.Error("Unable to reach Supabase right now. Check your connection.")
            }
        }

        // Preview-mode session when Supabase credentials are not yet configured in Secrets
        val derivedName = cleanEmail.substringBefore("@")
            .replace(".", " ")
            .replace("_", " ")
            .split(" ")
            .filter { it.isNotBlank() }
            .joinToString(" ") { it.replaceFirstChar { ch -> ch.uppercase() } }
            .ifBlank { "Barua Sagar Customer" }

        val previewSession = UserSession(
            userId = "preview_${cleanEmail.hashCode().toUInt()}",
            fullName = derivedName,
            email = cleanEmail,
            phone = "9876543210",
            accessToken = "preview_session_${UUID.randomUUID()}",
            isLoggedIn = true,
            isPreviewSession = true
        )
        sessionPreferences.saveSession(previewSession)
        return AuthResult.Success(previewSession, "Signed in (Preview session)")
    }

    suspend fun signUp(fullName: String, phone: String, email: String, password: String): AuthResult {
        val cleanName = fullName.trim()
        val cleanPhone = phone.filter { it.isDigit() }
        val cleanEmail = email.trim().lowercase()
        if (cleanName.length < 2) return AuthResult.Error("Please enter your full name.")
        if (cleanPhone.length != 10) return AuthResult.Error("Enter a valid 10-digit mobile number.")
        if (!cleanEmail.contains("@") || !cleanEmail.contains(".")) return AuthResult.Error("Enter a valid email address.")
        if (password.length < 6) return AuthResult.Error("Password must be at least 6 characters.")

        val api = supabaseApi
        if (api != null && SupabaseConfig.isConfigured) {
            return runCatching {
                val resp = api.signUp(
                    apiKey = SupabaseConfig.anonKey,
                    request = SupabaseSignUpRequest(
                        email = cleanEmail,
                        password = password,
                        data = mapOf("full_name" to cleanName, "phone" to cleanPhone)
                    )
                )
                if (resp.isSuccessful) {
                    val body = resp.body()
                    val session = UserSession(
                        userId = body?.user?.id ?: UUID.randomUUID().toString(),
                        fullName = cleanName,
                        email = cleanEmail,
                        phone = cleanPhone,
                        accessToken = body?.accessToken.orEmpty(),
                        isLoggedIn = true,
                        isPreviewSession = false
                    )
                    sessionPreferences.saveSession(session)
                    syncStoredFcmTokenToSupabase(session)
                    AuthResult.Success(session, "Account created on Supabase")
                } else {
                    AuthResult.Error("Sign up failed (${resp.code()}). Account may already exist.")
                }
            }.getOrElse {
                AuthResult.Error("Network error while creating your account.")
            }
        }

        val previewSession = UserSession(
            userId = "preview_${UUID.randomUUID()}",
            fullName = cleanName,
            email = cleanEmail,
            phone = cleanPhone,
            accessToken = "preview_session_${UUID.randomUUID()}",
            isLoggedIn = true,
            isPreviewSession = true
        )
        sessionPreferences.saveSession(previewSession)
        return AuthResult.Success(previewSession, "Account created (Preview mode)")
    }

    suspend fun sendPasswordReset(email: String): AuthResult {
        val cleanEmail = email.trim().lowercase()
        if (!cleanEmail.contains("@") || !cleanEmail.contains(".")) {
            return AuthResult.Error("Please enter a valid registered email.")
        }
        val api = supabaseApi
        if (api != null && SupabaseConfig.isConfigured) {
            return runCatching {
                val resp = api.recoverPassword(
                    apiKey = SupabaseConfig.anonKey,
                    request = SupabaseRecoverRequest(email = cleanEmail)
                )
                if (resp.isSuccessful) {
                    AuthResult.Success(UserSession(), "Password reset link sent to $cleanEmail")
                } else {
                    AuthResult.Error("Could not send reset email (${resp.code()}).")
                }
            }.getOrElse {
                AuthResult.Error("Network error while requesting password reset.")
            }
        }
        return AuthResult.Success(
            UserSession(),
            "Preview mode: password reset instructions prepared for $cleanEmail"
        )
    }

    suspend fun signOut() {
        sessionPreferences.clearSession()
    }

    suspend fun placeOrder(
        idempotencyKey: String,
        address: SavedAddress,
        customerName: String,
        customerPhone: String
    ): PlaceOrderResult = orderSubmitMutex.withLock {
        val cleanName = customerName.trim()
        val cleanPhone = customerPhone.filter { it.isDigit() }
        if (cleanName.length < 2) {
            return PlaceOrderResult.Error("Please enter the recipient's full name.")
        }
        if (cleanPhone.length != 10) {
            return PlaceOrderResult.Error("Please enter a valid 10-digit mobile number.")
        }
        if (!BaruaSagarGeo.isWithinBaruaSagar(address.latitude, address.longitude, address.pinCode)) {
            return PlaceOrderResult.Error("Delivery is exclusively available within Barua Sagar (PIN 284201).")
        }

        // Prevent duplicate order submissions using idempotencyKey
        val duplicate = orderDao.getOrderByIdempotencyKey(idempotencyKey)
        if (duplicate != null) {
            return PlaceOrderResult.Success(duplicate.toDomain())
        }

        val currentCart = cartDao.getCartItemsSnapshot()
        if (currentCart.isEmpty()) {
            return PlaceOrderResult.Error("Your cart is empty.")
        }

        val storeId = currentCart.first().storeId
        val storeName = currentCart.first().storeName
        val store = getStoreById(storeId)
        val subtotal = currentCart.sumOf { it.unitPriceInr * it.quantity }
        val deliveryCharge = BaruaSagarGeo.DELIVERY_CHARGE_INR
        val total = subtotal + deliveryCharge
        val now = System.currentTimeMillis()
        val orderId = "BWR-${(100000..999999).random()}"

        val snapshots = currentCart.map {
            OrderItemSnapshot(
                productId = it.productId,
                name = it.name,
                quantity = it.quantity,
                unitPriceInr = it.unitPriceInr,
                isVeg = it.isVeg
            )
        }

        val rider = RiderInfo(
            name = "Rohan Kushwaha",
            phone = BaruaSagarGeo.SUPPORT_PHONE,
            vehicleNumber = "UP 93 BX 4201"
        )

        val order = Order(
            id = orderId,
            idempotencyKey = idempotencyKey,
            storeId = storeId,
            storeName = storeName,
            items = snapshots,
            subtotalInr = subtotal,
            deliveryChargeInr = deliveryCharge,
            totalInr = total,
            addressSummary = address.fullAddress,
            deliveryLat = address.latitude,
            deliveryLng = address.longitude,
            storeLat = store?.latitude ?: BaruaSagarGeo.CENTER_LAT,
            storeLng = store?.longitude ?: BaruaSagarGeo.CENTER_LNG,
            customerName = cleanName,
            customerPhone = cleanPhone,
            paymentMethod = "Cash on Delivery",
            status = OrderStatus.ACCEPTED,
            createdAtMillis = now,
            updatedAtMillis = now,
            riderProgress = 0.05f,
            rider = rider
        )

        // Sync to Supabase if configured & signed in
        val session = sessionPreferences.userSession.first()
        val api = supabaseApi
        if (api != null && SupabaseConfig.isConfigured && session.accessToken.isNotBlank() && !session.isPreviewSession) {
            runCatching {
                api.createOrder(
                    apiKey = SupabaseConfig.anonKey,
                    bearerToken = "Bearer ${session.accessToken}",
                    payload = SupabaseOrderInsertDto(
                        id = order.id,
                        idempotencyKey = order.idempotencyKey,
                        userId = session.userId,
                        storeId = order.storeId,
                        storeName = order.storeName,
                        subtotalInr = order.subtotalInr,
                        deliveryChargeInr = order.deliveryChargeInr,
                        totalInr = order.totalInr,
                        addressSummary = order.addressSummary,
                        customerName = order.customerName,
                        customerPhone = order.customerPhone,
                        paymentMethod = order.paymentMethod,
                        status = order.status.name
                    )
                )
            }
        }

        orderDao.upsertOrder(order.toEntity())
        cartDao.clearCart()
        sessionPreferences.updateProfile(cleanName, cleanPhone)

        dispatchOrderNotificationIfAllowed(
            orderId = order.id,
            title = "Order Confirmed • ${order.id}",
            body = "${order.storeName} accepted your Cash on Delivery order (₹${order.totalInr})."
        )

        // Start live preview status timeline progression so user experiences live tracking & notifications
        startLiveTrackingProgression(order.id)

        return PlaceOrderResult.Success(order)
    }

    suspend fun cancelOrderWithinWindow(orderId: String): Boolean {
        val entity = orderDao.getOrderById(orderId) ?: return false
        val domain = entity.toDomain()
        if (!domain.canCancel()) return false
        orderDao.updateOrderStatus(
            orderId = orderId,
            status = OrderStatus.CANCELLED.name,
            progress = 0f,
            updatedAt = System.currentTimeMillis()
        )
        dispatchOrderNotificationIfAllowed(
            orderId = orderId,
            title = "Order Cancelled • $orderId",
            body = "Your BwrCart order was cancelled within the 60-second window."
        )
        return true
    }

    suspend fun advanceOrderStatusManually(orderId: String) {
        val current = orderDao.getOrderById(orderId)?.toDomain() ?: return
        val next = when (current.status) {
            OrderStatus.ACCEPTED -> OrderStatus.PREPARING to 0.25f
            OrderStatus.PREPARING -> OrderStatus.READY to 0.45f
            OrderStatus.READY -> OrderStatus.PICKED_UP to 0.72f
            OrderStatus.PICKED_UP -> OrderStatus.DELIVERED to 1.0f
            OrderStatus.DELIVERED, OrderStatus.CANCELLED -> return
        }
        orderDao.updateOrderStatus(
            orderId = orderId,
            status = next.first.name,
            progress = next.second,
            updatedAt = System.currentTimeMillis()
        )
        dispatchOrderNotificationIfAllowed(
            orderId = orderId,
            title = "${next.first.title} • $orderId",
            body = next.first.subtitle
        )
    }

    suspend fun submitOrderReview(orderId: String, stars: Int, comment: String) {
        val clampedStars = stars.coerceIn(1, 5)
        val cleanComment = comment.trim().take(300)
        orderDao.updateOrderReview(
            orderId = orderId,
            stars = clampedStars,
            comment = cleanComment,
            updatedAt = System.currentTimeMillis()
        )
        val session = sessionPreferences.userSession.first()
        val api = supabaseApi
        if (api != null && SupabaseConfig.isConfigured && session.accessToken.isNotBlank() && !session.isPreviewSession) {
            runCatching {
                api.submitReview(
                    apiKey = SupabaseConfig.anonKey,
                    bearerToken = "Bearer ${session.accessToken}",
                    payload = SupabaseReviewInsertDto(
                        orderId = orderId,
                        userId = session.userId,
                        stars = clampedStars,
                        comment = cleanComment
                    )
                )
            }
        }
    }

    suspend fun reorderFromPastOrder(order: Order) {
        cartDao.clearCart()
        val catalogProducts = SampleCatalogData.sampleProducts.associateBy { it.id }
        order.items.forEach { snapshot ->
            val product = catalogProducts[snapshot.productId]
            cartDao.upsertItem(
                CartItemEntity(
                    productId = snapshot.productId,
                    storeId = order.storeId,
                    storeName = order.storeName,
                    name = snapshot.name,
                    packInfo = product?.packInfo ?: "Standard Pack",
                    unitPriceInr = snapshot.unitPriceInr,
                    quantity = snapshot.quantity,
                    isVeg = snapshot.isVeg,
                    imageRes = product?.imageRes ?: SampleCatalogData.sampleProducts.first().imageRes
                )
            )
        }
    }

    suspend fun registerFcmToken(token: String) {
        sessionPreferences.saveFcmToken(token)
        val session = sessionPreferences.userSession.first()
        syncStoredFcmTokenToSupabase(session, tokenOverride = token)
    }

    private suspend fun syncStoredFcmTokenToSupabase(session: UserSession, tokenOverride: String? = null) {
        val token = tokenOverride ?: sessionPreferences.fcmToken.first() ?: return
        val api = supabaseApi
        if (api != null && SupabaseConfig.isConfigured && session.accessToken.isNotBlank() && !session.isPreviewSession) {
            runCatching {
                api.upsertDeviceToken(
                    apiKey = SupabaseConfig.anonKey,
                    bearerToken = "Bearer ${session.accessToken}",
                    payload = SupabaseDeviceTokenDto(
                        userId = session.userId,
                        fcmToken = token
                    )
                )
            }
        }
    }

    private fun startLiveTrackingProgression(orderId: String) {
        repoScope.launch {
            val stages = listOf(
                Triple(OrderStatus.PREPARING, 0.20f, 18_000L),
                Triple(OrderStatus.READY, 0.40f, 18_000L),
                Triple(OrderStatus.PICKED_UP, 0.55f, 15_000L),
                Triple(OrderStatus.PICKED_UP, 0.78f, 12_000L),
                Triple(OrderStatus.DELIVERED, 1.00f, 12_000L)
            )
            for ((nextStatus, progress, waitMs) in stages) {
                delay(waitMs)
                val latest = orderDao.getOrderById(orderId)?.toDomain() ?: break
                if (latest.status == OrderStatus.CANCELLED || latest.status == OrderStatus.DELIVERED) {
                    break
                }
                if (nextStatus.stepIndex < latest.status.stepIndex) continue
                orderDao.updateOrderStatus(
                    orderId = orderId,
                    status = nextStatus.name,
                    progress = maxOf(latest.riderProgress, progress),
                    updatedAt = System.currentTimeMillis()
                )
                if (nextStatus != latest.status) {
                    dispatchOrderNotificationIfAllowed(
                        orderId = orderId,
                        title = "${nextStatus.title} • $orderId",
                        body = nextStatus.subtitle
                    )
                }
            }
        }
    }

    private suspend fun dispatchOrderNotificationIfAllowed(orderId: String, title: String, body: String) {
        val prefs = sessionPreferences.notificationPrefs.first()
        if (prefs.orderUpdatesEnabled) {
            NotificationHelper.showOrderStatusNotification(
                context = appContext,
                orderId = orderId,
                title = title,
                body = body
            )
        }
    }

    private fun CartItemEntity.toDomain() = CartItem(
        productId = productId,
        storeId = storeId,
        storeName = storeName,
        name = name,
        packInfo = packInfo,
        unitPriceInr = unitPriceInr,
        quantity = quantity,
        isVeg = isVeg,
        imageRes = imageRes
    )

    private fun SavedAddressEntity.toDomain() = SavedAddress(
        id = id,
        label = AddressLabel.entries.firstOrNull { it.name == label } ?: AddressLabel.HOME,
        houseNumber = houseNumber,
        street = street,
        landmark = landmark,
        pinCode = pinCode,
        latitude = latitude,
        longitude = longitude,
        isWithinBoundary = isWithinBoundary
    )

    private fun SavedAddress.toEntity(updatedAt: Long) = SavedAddressEntity(
        id = id,
        label = label.name,
        houseNumber = houseNumber,
        street = street,
        landmark = landmark,
        pinCode = pinCode,
        latitude = latitude,
        longitude = longitude,
        isWithinBoundary = isWithinBoundary,
        updatedAtMillis = updatedAt
    )

    private fun Order.toEntity() = OrderEntity(
        id = id,
        idempotencyKey = idempotencyKey,
        storeId = storeId,
        storeName = storeName,
        itemsJson = orderItemsAdapter.toJson(items),
        subtotalInr = subtotalInr,
        deliveryChargeInr = deliveryChargeInr,
        totalInr = totalInr,
        addressSummary = addressSummary,
        deliveryLat = deliveryLat,
        deliveryLng = deliveryLng,
        storeLat = storeLat,
        storeLng = storeLng,
        customerName = customerName,
        customerPhone = customerPhone,
        paymentMethod = paymentMethod,
        status = status.name,
        createdAtMillis = createdAtMillis,
        updatedAtMillis = updatedAtMillis,
        riderProgress = riderProgress,
        riderName = rider.name,
        riderPhone = rider.phone,
        riderVehicle = rider.vehicleNumber,
        ratingStars = ratingStars,
        reviewComment = reviewComment
    )

    private fun OrderEntity.toDomain(): Order {
        val parsedItems = runCatching {
            orderItemsAdapter.fromJson(itemsJson).orEmpty()
        }.getOrDefault(emptyList())
        return Order(
            id = id,
            idempotencyKey = idempotencyKey,
            storeId = storeId,
            storeName = storeName,
            items = parsedItems,
            subtotalInr = subtotalInr,
            deliveryChargeInr = deliveryChargeInr,
            totalInr = totalInr,
            addressSummary = addressSummary,
            deliveryLat = deliveryLat,
            deliveryLng = deliveryLng,
            storeLat = storeLat,
            storeLng = storeLng,
            customerName = customerName,
            customerPhone = customerPhone,
            paymentMethod = paymentMethod,
            status = OrderStatus.fromNameSafe(status),
            createdAtMillis = createdAtMillis,
            updatedAtMillis = updatedAtMillis,
            riderProgress = riderProgress,
            rider = RiderInfo(
                name = riderName,
                phone = riderPhone,
                vehicleNumber = riderVehicle
            ),
            ratingStars = ratingStars,
            reviewComment = reviewComment
        )
    }
}
