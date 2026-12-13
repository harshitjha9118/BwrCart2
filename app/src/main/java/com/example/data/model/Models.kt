package com.example.data.model

import androidx.annotation.DrawableRes
import `in`.bwrcart.core.geo.GeoUtils
import `in`.bwrcart.core.model.BoundaryPointDto

enum class ServiceTab(val label: String) {
    FOOD("Food"),
    GROCERY("Grocery")
}

enum class StoreCategory(
    val id: String,
    val title: String,
    val serviceTab: ServiceTab
) {
    RESTAURANTS("restaurants", "Restaurants", ServiceTab.FOOD),
    SWEETS("sweets", "Sweets", ServiceTab.FOOD),
    NORTH_INDIAN("north_indian", "North Indian", ServiceTab.FOOD),
    SNACKS("snacks", "Snacks & Chaat", ServiceTab.FOOD),
    GROCERY("grocery", "Grocery", ServiceTab.GROCERY),
    STATIONERY("stationery", "Stationery", ServiceTab.GROCERY),
    DAILY_NEEDS("daily_needs", "Daily Needs", ServiceTab.GROCERY),
    FRESH_PRODUCE("fresh_produce", "Fresh Produce", ServiceTab.GROCERY)
}

enum class QuickFilter(val label: String) {
    ALL("All"),
    PURE_VEG("Pure Veg"),
    OPEN_NOW("Open Now"),
    SWEETS("Sweets"),
    STATIONERY("Stationery"),
    UNDER_200("Under ₹200")
}

data class PromoBanner(
    val id: String,
    val badge: String,
    val title: String,
    val subtitle: String,
    val ctaLabel: String,
    val targetServiceTab: ServiceTab,
    val targetCategoryId: String?,
    @DrawableRes val imageRes: Int
)

data class Store(
    val id: String,
    val name: String,
    val serviceTab: ServiceTab,
    val primaryCategory: StoreCategory,
    val tags: List<String>,
    val locality: String,
    val address: String,
    val contactPhone: String?,
    val isOpen: Boolean,
    val isPureVeg: Boolean,
    val availabilityLabel: String,
    @DrawableRes val coverImageRes: Int,
    val remoteCoverUrl: String? = null,
    val remoteLogoUrl: String? = null,
    val latitude: Double,
    val longitude: Double
)

data class Product(
    val id: String,
    val storeId: String,
    val storeName: String,
    val name: String,
    val menuSection: String,
    val description: String,
    val packInfo: String,
    val priceInr: Int,
    val isVeg: Boolean?,
    val isAvailable: Boolean,
    @DrawableRes val fallbackImageRes: Int,
    val remoteImageUrl: String? = null
)

data class CartItem(
    val productId: String,
    val storeId: String,
    val storeName: String,
    val name: String,
    val packInfo: String,
    val unitPriceInr: Int,
    val quantity: Int,
    val isVeg: Boolean,
    val imageUrl: String?,
    @DrawableRes val fallbackImageRes: Int
) {
    val lineTotalInr: Int get() = unitPriceInr * quantity
}

enum class AddressLabel(val displayName: String) {
    HOME("Home"),
    WORK("Work"),
    OTHER("Other")
}

data class SavedAddress(
    val id: String,
    val label: AddressLabel,
    val houseNumber: String,
    val street: String,
    val landmark: String,
    val pinCode: String,
    val latitude: Double,
    val longitude: Double,
    val isWithinBoundary: Boolean
) {
    val shortLine: String
        get() = listOf(houseNumber, street)
            .filter { it.isNotBlank() }
            .joinToString(", ")

    val fullAddress: String
        get() = listOfNotNull(
            houseNumber.takeIf { it.isNotBlank() },
            street.takeIf { it.isNotBlank() },
            landmark.takeIf { it.isNotBlank() }?.let { "Near $it" },
            pinCode.takeIf { it.isNotBlank() }?.let { "PIN $it" }
        ).joinToString(", ")
}

enum class OrderStatus(val stepIndex: Int, val title: String, val subtitle: String) {
    PENDING(0, "Order Placed", "Sent to Barua Sagar store and eligible online riders"),
    ACCEPTED(1, "Accepted", "Store confirmed your order"),
    PREPARING(1, "Preparing", "Your order is being prepared and packed"),
    READY(2, "Ready for Pickup", "Order packed and ready for rider pickup"),
    ASSIGNED(2, "Rider Assigned", "A BwrCart rider accepted and is heading to the shop"),
    ARRIVED_SHOP(2, "Rider at Shop", "Rider has reached the pickup store"),
    PICKED_UP(3, "Picked Up", "Rider is on the way to your delivery location"),
    DELIVERED(4, "Delivered", "Order delivered safely"),
    CANCELLED(-1, "Cancelled", "Order was cancelled");

    companion object {
        fun fromBackend(status: String?): OrderStatus = when (status?.trim()?.lowercase()) {
            "pending" -> PENDING
            "accepted" -> ACCEPTED
            "preparing" -> PREPARING
            "ready" -> READY
            "assigned" -> ASSIGNED
            "arrived_shop" -> ARRIVED_SHOP
            "picked_up" -> PICKED_UP
            "delivered" -> DELIVERED
            "cancelled" -> CANCELLED
            else -> PENDING
        }
    }
}

data class OrderItemSnapshot(
    val productId: String,
    val name: String,
    val quantity: Int,
    val unitPriceInr: Int,
    val isVeg: Boolean
)

data class LiveRiderLocation(
    val riderId: String,
    val riderName: String,
    val riderPhone: String,
    val latitude: Double?,
    val longitude: Double?,
    val updatedAtIso: String?
)

data class Order(
    val id: String,
    val storeId: String,
    val storeName: String,
    val items: List<OrderItemSnapshot>,
    val subtotalInr: Int,
    val deliveryChargeInr: Int,
    val totalInr: Int,
    val addressSummary: String,
    val deliveryLat: Double,
    val deliveryLng: Double,
    val storeLat: Double,
    val storeLng: Double,
    val customerName: String,
    val customerPhone: String,
    val paymentMethod: String,
    val status: OrderStatus,
    val createdAtMillis: Long,
    val createdAtLabel: String,
    val riderName: String?,
    val riderPhone: String?,
    val ratingStars: Int? = null,
    val reviewComment: String? = null
) {
    fun canCancel(nowMillis: Long = System.currentTimeMillis()): Boolean {
        if (status == OrderStatus.CANCELLED || status == OrderStatus.DELIVERED || status == OrderStatus.PICKED_UP) {
            return false
        }
        return (nowMillis - createdAtMillis) <= 60_000L
    }

    fun remainingCancelSeconds(nowMillis: Long = System.currentTimeMillis()): Int {
        val elapsed = nowMillis - createdAtMillis
        val remainingMs = (60_000L - elapsed).coerceAtLeast(0L)
        return ((remainingMs + 999L) / 1000L).toInt()
    }
}

data class UserSession(
    val userId: String = "",
    val fullName: String = "",
    val email: String = "",
    val phone: String = "",
    val isLoggedIn: Boolean = false
)

data class NotificationPrefs(
    val orderUpdatesEnabled: Boolean = true,
    val riderArrivalAlertsEnabled: Boolean = true,
    val storeAnnouncementsEnabled: Boolean = false
)

data class StorefrontConfig(
    val deliveryFeeInr: Int = 25,
    val acceptingOrders: Boolean = true,
    val openHourIst: Int = 6,
    val closeHourIst: Int = 22,
    val supportPhone: String = GeoUtils.DEFAULT_SUPPORT_PHONE,
    val boundaryPolygon: List<BoundaryPointDto> = emptyList()
)

data class BusinessHoursStatus(
    val isOpenNow: Boolean,
    val currentIstFormatted: String,
    val statusHeadline: String
)

object BaruaSagarGeo {
    const val CENTER_LAT = GeoUtils.BARUA_SAGAR_LAT
    const val CENTER_LNG = GeoUtils.BARUA_SAGAR_LNG
    const val SUPPORT_PHONE = GeoUtils.DEFAULT_SUPPORT_PHONE

    fun currentBusinessHoursStatus(openHour: Int = 6, closeHour: Int = 22): BusinessHoursStatus {
        val ist = GeoUtils.istOperatingStatus(openHour, closeHour)
        return BusinessHoursStatus(
            isOpenNow = ist.isOpenNow,
            currentIstFormatted = ist.currentIstTime,
            statusHeadline = ist.summaryText
        )
    }
}
