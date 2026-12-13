package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.local.AddressDao
import com.example.data.local.CartDao
import com.example.data.local.CartItemEntity
import com.example.data.local.SavedAddressEntity
import com.example.data.local.SessionPreferences
import com.example.data.model.AddressLabel
import com.example.data.model.CartItem
import com.example.data.model.LiveRiderLocation
import com.example.data.model.NotificationPrefs
import com.example.data.model.Order
import com.example.data.model.OrderItemSnapshot
import com.example.data.model.OrderStatus
import com.example.data.model.Product
import com.example.data.model.PromoBanner
import com.example.data.model.SavedAddress
import com.example.data.model.ServiceTab
import com.example.data.model.Store
import com.example.data.model.StoreCategory
import com.example.data.model.StorefrontConfig
import com.example.data.model.UserSession
import `in`.bwrcart.core.geo.GeoUtils
import `in`.bwrcart.core.model.ApiResult
import `in`.bwrcart.core.model.OrderDto
import `in`.bwrcart.core.model.ProductDto
import `in`.bwrcart.core.model.ShopDto
import `in`.bwrcart.core.model.UserRole
import `in`.bwrcart.core.network.InDeliveryAreaRpcRequest
import `in`.bwrcart.core.network.OrderIdRpcRequest
import `in`.bwrcart.core.network.PlaceLocalOrderItemParam
import `in`.bwrcart.core.network.PlaceLocalOrderRpcRequest
import `in`.bwrcart.core.network.ReviewOrderRpcRequest
import `in`.bwrcart.core.network.SupabaseGateway
import `in`.bwrcart.core.network.orderChanges
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

data class CatalogSnapshot(
    val stores: List<Store>,
    val products: List<Product>,
    val config: StorefrontConfig
)

class BwrCartRepository(
    private val appContext: Context,
    private val cartDao: CartDao,
    private val addressDao: AddressDao,
    private val sessionPreferences: SessionPreferences,
    private val gateway: SupabaseGateway
) {
    val orderChanges = gateway.orderChanges()
    private val orderSubmitMutex = Mutex()
    @Volatile private var pickupByProduct = emptyMap<String, Store>()


    val isSupabaseConfigured: Boolean get() = gateway.config.isConfigured

    val cartItems: Flow<List<CartItem>> = cartDao.observeCartItems().map { list ->
        list.map { it.toDomain() }
    }

    val savedAddresses: Flow<List<SavedAddress>> = addressDao.observeAddresses().map { list ->
        list.map { it.toDomain() }
    }

    val activeAddressId: Flow<String?> = sessionPreferences.activeAddressId
    val notificationPrefs: Flow<NotificationPrefs> = sessionPreferences.notificationPrefs
    val favoriteStoreIds: Flow<Set<String>> = sessionPreferences.favoriteStoreIds

    val userSession: Flow<UserSession> = gateway.sessionStorage.sessionFlow.map { s ->
        UserSession(
            userId = s.userId,
            fullName = s.fullName,
            email = s.email,
            phone = s.phone,
            isLoggedIn = s.isAuthenticated
        )
    }

    fun getPromoBanners(): List<PromoBanner> = listOf(
        PromoBanner(
            id = "banner_food",
            badge = "BARUA SAGAR EXPRESS",
            title = "Hot Meals Delivered Fast",
            subtitle = "Order fresh meals directly from local Barua Sagar kitchens",
            ctaLabel = "Explore Food",
            targetServiceTab = ServiceTab.FOOD,
            targetCategoryId = StoreCategory.RESTAURANTS.id,
            imageRes = R.drawable.img_banner_food_1796866624130
        ),
        PromoBanner(
            id = "banner_sweets",
            badge = "FRESH MITHAI",
            title = "Traditional Barua Sagar Sweets",
            subtitle = "Fresh sweets & snacks from trusted local shops",
            ctaLabel = "Order Sweets",
            targetServiceTab = ServiceTab.FOOD,
            targetCategoryId = StoreCategory.SWEETS.id,
            imageRes = R.drawable.img_sweets_mithai_1796866626016
        ),
        PromoBanner(
            id = "banner_grocery",
            badge = "DAILY ESSENTIALS",
            title = "Groceries & Stationery",
            subtitle = "Daily kitchen essentials, fresh produce & school stationery",
            ctaLabel = "Shop Grocery",
            targetServiceTab = ServiceTab.GROCERY,
            targetCategoryId = null,
            imageRes = R.drawable.img_grocery_stationery_1796866626478
        )
    )

    suspend fun fetchLiveCatalog(): ApiResult<CatalogSnapshot> = coroutineScope {
        val shopsTask = async { gateway.publicCall { api, bearer ->
            api.getShops(gateway.config.supabaseAnonKey, bearer, activeFilter = "eq.true")
        } }
        val productsTask = async { gateway.publicCall { api, bearer ->
            api.getProducts(gateway.config.supabaseAnonKey, bearer, activeFilter = "eq.true")
        } }
        val settingsTask = async { gateway.publicCall { api, bearer ->
            api.getSettings(gateway.config.supabaseAnonKey, bearer)
        } }
        val boundaryTask = async { gateway.publicCall { api, bearer ->
            api.getDeliveryBoundary(gateway.config.supabaseAnonKey, bearer)
        } }
        val shopsRes = shopsTask.await()
        if (shopsRes is ApiResult.Error) return@coroutineScope shopsRes
        val productsRes = productsTask.await()
        if (productsRes is ApiResult.Error) return@coroutineScope productsRes
        val settingsRes = settingsTask.await()
        val boundaryRes = boundaryTask.await()

        val shops = (shopsRes as ApiResult.Success).data.map { it.toStore() }
        val shopNameMap = shops.associate { it.id to it.name }
        val products = (productsRes as ApiResult.Success).data.filter { it.shopId in shopNameMap }.map { dto ->
            dto.toProduct(shopName = shopNameMap[dto.shopId].orEmpty())
        }

        val byId = shops.associateBy { it.id }
        pickupByProduct = products.mapNotNull { product -> byId[product.storeId]?.let { product.id to it } }.toMap()
        val settingsDto = (settingsRes as? ApiResult.Success)?.data?.firstOrNull()
        val polygon = (boundaryRes as? ApiResult.Success)?.data?.firstOrNull()?.polygonJson.orEmpty()

        val config = StorefrontConfig(
            deliveryFeeInr = settingsDto?.deliveryFeeInr ?: 25,
            acceptingOrders = settingsDto?.acceptingOrders ?: true,
            openHourIst = settingsDto?.openHourIst ?: 6,
            closeHourIst = settingsDto?.closeHourIst ?: 22,
            supportPhone = settingsDto?.supportPhone?.ifBlank { GeoUtils.DEFAULT_SUPPORT_PHONE }
                ?: GeoUtils.DEFAULT_SUPPORT_PHONE,
            boundaryPolygon = polygon
        )

        ApiResult.Success(CatalogSnapshot(stores = shops, products = products, config = config))
    }

    suspend fun verifyDeliveryBoundaryServer(lat: Double, lng: Double): ApiResult<Boolean> {
        return gateway.publicCall { api, bearer ->
            api.rpcInDeliveryArea(
                apiKey = gateway.config.supabaseAnonKey,
                bearer = bearer,
                payload = InDeliveryAreaRpcRequest(lat = lat, lng = lng)
            )
        }
    }

    suspend fun fetchCustomerOrders(): ApiResult<List<Order>> {
        val session = gateway.sessionStorage.currentSession()
        if (!session.isAuthenticated) {
            return ApiResult.Success(emptyList())
        }
        val ordersRes = gateway.authorizedCall { bearer ->
            gateway.api!!.getOrders(
                apiKey = gateway.config.supabaseAnonKey,
                bearer = bearer,
                customerFilter = "eq.${session.userId}"
            )
        }
        if (ordersRes is ApiResult.Error) return ordersRes

        val reviewsRes = gateway.authorizedCall { bearer ->
            gateway.api!!.getOrderReviews(
                apiKey = gateway.config.supabaseAnonKey,
                bearer = bearer
            )
        }
        val reviewMap = (reviewsRes as? ApiResult.Success)?.data?.associateBy { it.orderId }.orEmpty()

        val mapped = (ordersRes as ApiResult.Success).data.map { dto ->
            val rev = reviewMap[dto.id]
            dto.toDomain(ratingStars = rev?.stars, reviewComment = rev?.comment)
        }
        return ApiResult.Success(mapped)
    }

    suspend fun fetchSingleOrder(orderId: String): ApiResult<Order?> {
        val ordersRes = gateway.authorizedCall { bearer ->
            gateway.api!!.getOrders(
                apiKey = gateway.config.supabaseAnonKey,
                bearer = bearer,
                idFilter = "eq.$orderId"
            )
        }
        if (ordersRes is ApiResult.Error) return ordersRes
        val dto = (ordersRes as ApiResult.Success).data.firstOrNull() ?: return ApiResult.Success(null)
        if (dto.status != "delivered") return ApiResult.Success(dto.toDomain())
        val reviewsRes = gateway.authorizedCall { bearer ->
            gateway.api!!.getOrderReviews(
                apiKey = gateway.config.supabaseAnonKey,
                bearer = bearer
            )
        }
        val rev = (reviewsRes as? ApiResult.Success)?.data?.firstOrNull { it.orderId == orderId }
        return ApiResult.Success(dto.toDomain(ratingStars = rev?.stars, reviewComment = rev?.comment))
    }

    suspend fun trackMyRider(orderId: String): ApiResult<LiveRiderLocation?> {
        val res = gateway.authorizedCall { bearer ->
            gateway.api!!.rpcTrackMyRider(
                apiKey = gateway.config.supabaseAnonKey,
                bearer = bearer,
                payload = OrderIdRpcRequest(orderId)
            )
        }
        return when (res) {
            is ApiResult.Success -> {
                val dto = res.data.firstOrNull()
                if (dto?.latitude == null || dto.longitude == null || GeoUtils.isLocationStale(dto.updatedAt, 90_000)) {
                    ApiResult.Success(null)
                } else {
                    ApiResult.Success(
                        LiveRiderLocation(
                            riderId = dto.riderId.orEmpty(),
                            riderName = dto.riderName.orEmpty(),
                            riderPhone = dto.riderPhone.orEmpty(),
                            latitude = dto.latitude,
                            longitude = dto.longitude,
                            updatedAtIso = dto.updatedAt
                        )
                    )
                }
            }
            is ApiResult.Error -> res
        }
    }

    suspend fun deliveryCode(orderId: String): String? {
        val result = gateway.authorizedCall {
            gateway.api!!.deliveryCode(gateway.config.supabaseAnonKey, it, OrderIdRpcRequest(orderId))
        }
        return (result as? ApiResult.Success)?.data?.takeIf { it.matches(Regex("[0-9]{6}")) }
    }

    suspend fun placeOrderOnServer(
        address: SavedAddress,
        customerName: String,
        customerPhone: String
    ): ApiResult<Order> = orderSubmitMutex.withLock {
        val cleanName = customerName.trim()
        val cleanPhone = customerPhone.filter { it.isDigit() }
        if (cleanName.length < 2) return ApiResult.Error("Enter the recipient's full name.")
        if (cleanPhone.length != 10) return ApiResult.Error("Enter a valid 10-digit mobile number.")
        if (address.fullAddress.length > 500) return ApiResult.Error("Shorten your address to 500 characters.")

        val currentCart = cartDao.getCartItemsSnapshot()
        if (currentCart.isEmpty()) return ApiResult.Error("Your cart is empty.")
        if (currentCart.size > 50 || currentCart.any { it.quantity !in 1..20 }) {
            return ApiResult.Error("Choose up to 50 products and 20 units of each.")
        }

        // Server-side boundary verification before submitting order
        val boundaryCheck = verifyDeliveryBoundaryServer(address.latitude, address.longitude)
        if (boundaryCheck is ApiResult.Error) return boundaryCheck
        if ((boundaryCheck as ApiResult.Success).data != true) {
            return ApiResult.Error("Selected delivery location is outside the active Barua Sagar delivery boundary.")
        }

        val rpcReq = PlaceLocalOrderRpcRequest(
            items = currentCart.map { PlaceLocalOrderItemParam(productId = it.productId, quantity = it.quantity) },
            customerName = cleanName,
            customerPhone = cleanPhone,
            address = address.fullAddress,
            deliveryLat = address.latitude,
            deliveryLng = address.longitude
        )

        val res = gateway.authorizedCall { bearer ->
            gateway.api!!.rpcPlaceLocalOrder(
                apiKey = gateway.config.supabaseAnonKey,
                bearer = bearer,
                payload = rpcReq
            )
        }

        return when (res) {
            is ApiResult.Success -> {
                cartDao.clearCart()
                readConfirmedOrder(res.data.toString())
            }
            is ApiResult.Error -> res
        }
    }

    private suspend fun readConfirmedOrder(id: String): ApiResult<Order> {
        val current = fetchSingleOrder(id)
        val order = (current as? ApiResult.Success)?.data
        return if (order != null) ApiResult.Success(order)
        else ApiResult.Error("Order #$id was recorded. Refresh Orders to see its status.")
    }

    suspend fun cancelOrderOnServer(orderId: String): ApiResult<Order> {
        val res = gateway.command { bearer ->
            gateway.api!!.rpcCancelCustomerOrder(
                apiKey = gateway.config.supabaseAnonKey,
                bearer = bearer,
                payload = OrderIdRpcRequest(orderId)
            )
        }
        return when (res) {
            is ApiResult.Success -> readConfirmedOrder(orderId)
            is ApiResult.Error -> res
        }
    }

    suspend fun submitOrderReviewOnServer(orderId: String, stars: Int, comment: String): ApiResult<Unit> {
        val res = gateway.command { bearer ->
            gateway.api!!.rpcReviewOrder(
                apiKey = gateway.config.supabaseAnonKey,
                bearer = bearer,
                payload = ReviewOrderRpcRequest(
                    orderId = orderId,
                    stars = stars.coerceIn(1, 5),
                    comment = comment.trim().take(500)
                )
            )
        }
        return when (res) {
            is ApiResult.Success -> ApiResult.Success(Unit)
            is ApiResult.Error -> res
        }
    }

    suspend fun addOrIncrementCartItem(product: Product, clearExistingDifferentStore: Boolean = false): Boolean {
        if (!product.isAvailable) return false
        val currentItems = cartDao.getCartItemsSnapshot()
        val existingStoreId = currentItems.firstOrNull()?.storeId
        if (existingStoreId != null && existingStoreId != product.storeId) {
            if (!clearExistingDifferentStore) return false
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
                unitPriceInr = product.priceInr,
                quantity = newQty.coerceAtMost(20),
                isVeg = product.isVeg == true,
                imageUrl = product.remoteImageUrl,
                fallbackImageRes = product.fallbackImageRes
            )
        )
        return true
    }

    suspend fun updateCartQuantity(productId: String, delta: Int) {
        val existing = cartDao.getItemById(productId) ?: return
        val nextQty = existing.quantity + delta
        if (nextQty <= 0) cartDao.deleteItem(productId)
        else cartDao.upsertItem(existing.copy(quantity = nextQty.coerceAtMost(20)))
    }

    suspend fun removeCartItem(productId: String) = cartDao.deleteItem(productId)

    suspend fun reorderFromPastOrder(order: Order, liveProducts: List<Product>): Boolean {
        val liveById = liveProducts.associateBy { it.id }
        val availableSnapshots = order.items.mapNotNull { snap ->
            val live = liveById[snap.productId]
            if (live != null && live.isAvailable) snap to live else null
        }
        if (availableSnapshots.isEmpty()) return false
        cartDao.clearCart()
        availableSnapshots.forEach { (snap, live) ->
            cartDao.upsertItem(
                CartItemEntity(
                    productId = live.id,
                    storeId = live.storeId,
                    storeName = live.storeName,
                    name = live.name,
                    packInfo = live.packInfo,
                    unitPriceInr = live.priceInr,
                    quantity = snap.quantity.coerceIn(1, 20),
                    isVeg = live.isVeg == true,
                    imageUrl = live.remoteImageUrl,
                    fallbackImageRes = live.fallbackImageRes
                )
            )
        }
        return true
    }

    suspend fun saveAddress(address: SavedAddress, selectImmediately: Boolean = true) {
        addressDao.upsertAddress(address.toEntity(System.currentTimeMillis()))
        if (selectImmediately) {
            sessionPreferences.setActiveAddressId(address.id)
        }
    }

    suspend fun selectAddress(addressId: String) = sessionPreferences.setActiveAddressId(addressId)

    suspend fun deleteAddress(addressId: String) {
        addressDao.deleteAddress(addressId)
        val remaining = addressDao.getAddressesSnapshot()
        val currentActive = sessionPreferences.activeAddressId.first()
        if (currentActive == addressId && remaining.isNotEmpty()) {
            sessionPreferences.setActiveAddressId(remaining.first().id)
        }
    }

    suspend fun toggleFavoriteStore(storeId: String) = sessionPreferences.toggleFavoriteStore(storeId)
    suspend fun saveNotificationPrefs(prefs: NotificationPrefs) = sessionPreferences.saveNotificationPrefs(prefs)
    suspend fun registerFcmToken(token: String) = gateway.registerPushToken(token)

    suspend fun signIn(email: String, password: String): ApiResult<UserSession> {
        return when (val res = gateway.signInWithRoleCheck(email, password, UserRole.CUSTOMER)) {
            is ApiResult.Success -> ApiResult.Success(
                UserSession(
                    userId = res.data.userId,
                    fullName = res.data.fullName,
                    email = res.data.email,
                    phone = res.data.phone,
                    isLoggedIn = true
                )
            )
            is ApiResult.Error -> res
        }
    }

    suspend fun signUp(fullName: String, phone: String, email: String, password: String): ApiResult<UserSession> {
        return when (val res = gateway.signUpCustomer(fullName, phone, email, password)) {
            is ApiResult.Success -> ApiResult.Success(
                UserSession(
                    userId = res.data.userId,
                    fullName = res.data.fullName,
                    email = res.data.email,
                    phone = res.data.phone,
                    isLoggedIn = true
                )
            )
            is ApiResult.Error -> res
        }
    }

    suspend fun sendPasswordReset(email: String): ApiResult<String> = gateway.recoverPassword(email)

    suspend fun updateCustomerProfile(fullName: String, phone: String): ApiResult<Unit> {
        val current = gateway.sessionStorage.currentSession()
        if (!current.isAuthenticated) return ApiResult.Error("Sign in to update your profile.")
        val res = gateway.authorizedCall { bearer ->
            gateway.api!!.updateProfile(
                apiKey = gateway.config.supabaseAnonKey,
                bearer = bearer,
                idFilter = "eq.${current.userId}",
                updates = mapOf("name" to fullName.trim(), "phone" to phone.trim())
            )
        }
        return when (res) {
            is ApiResult.Success -> {
                val saved = res.data.singleOrNull() ?: return ApiResult.Error("Profile was not updated.")
                gateway.updateProfile(current.userId, saved, current.email)
                ApiResult.Success(Unit)
            }
            is ApiResult.Error -> res
        }
    }

    suspend fun signOut() {
        gateway.signOutAndCleanup()
    }

    private fun ShopDto.toStore(): Store {
        val tab = if (serviceTab.equals("GROCERY", ignoreCase = true) || category.equals("grocery", true) || category.equals("stationery", true)) {
            ServiceTab.GROCERY
        } else {
            ServiceTab.FOOD
        }
        val cat = StoreCategory.entries.firstOrNull { it.id.equals(category, ignoreCase = true) }
            ?: if (tab == ServiceTab.GROCERY) StoreCategory.GROCERY else StoreCategory.RESTAURANTS
        val fallbackCover = when (cat) {
            StoreCategory.SWEETS -> R.drawable.img_sweets_mithai_1796866626016
            StoreCategory.SNACKS -> R.drawable.img_food_snacks_1796866625390
            StoreCategory.GROCERY, StoreCategory.STATIONERY, StoreCategory.DAILY_NEEDS, StoreCategory.FRESH_PRODUCE ->
                R.drawable.img_grocery_stationery_1796866626478
            else -> R.drawable.img_banner_food_1796866624130
        }
        return Store(
            id = id,
            name = name,
            serviceTab = tab,
            primaryCategory = cat,
            tags = listOfNotNull(cat.title, description.takeIf { it.isNotBlank() }?.take(36)),
            locality = address.ifBlank { locality },
            address = address,
            contactPhone = contactPhone,
            isOpen = isOpen,
            isPureVeg = isPureVeg,
            availabilityLabel = if (isOpen) "Open" else "Closed",
            coverImageRes = fallbackCover,
            remoteCoverUrl = gateway.config.storagePublicUrl("product-images", coverUrl),
            remoteLogoUrl = gateway.config.storagePublicUrl("product-images", logoUrl),
            latitude = latitude,
            longitude = longitude
        )
    }

    private fun ProductDto.toProduct(shopName: String): Product {
        val fallback = when {
            category.contains("sweet", true) || category.contains("mithai", true) -> R.drawable.img_sweets_mithai_1796866626016
            category.contains("snack", true) || category.contains("chaat", true) -> R.drawable.img_food_snacks_1796866625390
            category.contains("stationery", true) || category.contains("grocery", true) || category.contains("dairy", true) ->
                R.drawable.img_grocery_stationery_1796866626478
            else -> R.drawable.img_banner_food_1796866624130
        }
        return Product(
            id = id,
            storeId = shopId,
            storeName = shopName,
            name = name,
            menuSection = category.ifBlank { "Menu" },
            // Hide the stock import placeholder without changing the shop's product record.
            description = description.takeUnless { it.trim().equals("Sample product", ignoreCase = true) }.orEmpty(),
            packInfo = packInfo,
            priceInr = priceInr,
            isVeg = isVeg,
            isAvailable = isAvailable,
            fallbackImageRes = fallback,
            remoteImageUrl = gateway.config.storagePublicUrl("product-images", imageUrl)
        )
    }

    private fun OrderDto.toDomain(ratingStars: Int? = null, reviewComment: String? = null): Order {
        val createdMillis = GeoUtils.parseIsoMillis(createdAt) ?: System.currentTimeMillis()
        val pickup = items.firstOrNull()?.let { pickupByProduct[it.productId] }
        return Order(
            id = id,
            storeId = shopId.ifBlank { pickup?.id.orEmpty() },
            storeName = shopName,
            items = items.map {
                OrderItemSnapshot(
                    productId = it.productId,
                    name = it.name,
                    quantity = it.quantity,
                    unitPriceInr = it.unitPriceInr,
                    isVeg = it.isVeg
                )
            },
            subtotalInr = subtotalInr,
            deliveryChargeInr = deliveryChargeInr,
            totalInr = totalInr,
            addressSummary = deliveryAddress,
            deliveryLat = deliveryLat,
            deliveryLng = deliveryLng,
            storeLat = pickup?.latitude ?: shopLat,
            storeLng = pickup?.longitude ?: shopLng,
            customerName = customerName,
            customerPhone = customerPhone,
            paymentMethod = paymentMethod,
            status = OrderStatus.fromBackend(status),
            createdAtMillis = createdMillis,
            createdAtLabel = GeoUtils.formatLocalTimestamp(createdAt),
            riderName = riderName,
            riderPhone = riderPhone,
            ratingStars = ratingStars,
            reviewComment = reviewComment
        )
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
        imageUrl = imageUrl,
        fallbackImageRes = fallbackImageRes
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
}
