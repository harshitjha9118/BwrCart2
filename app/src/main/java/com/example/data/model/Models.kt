package com.example.data.model

import androidx.annotation.DrawableRes
import java.util.Calendar
import java.util.TimeZone
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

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
    FAST_DELIVERY("Under 30 mins"),
    SWEETS("Sweets"),
    STATIONERY("Stationery"),
    UNDER_200("Budget Picks")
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
    val deliveryEstimateText: String,
    val deliveryMinutesEstimate: Int,
    val isPureVeg: Boolean,
    val availabilityLabel: String,
    val sampleRatingLabel: String,
    @DrawableRes val coverImageRes: Int,
    val remoteImageUrl: String? = null,
    val latitude: Double,
    val longitude: Double,
    val isSamplePreview: Boolean = true
)

data class Product(
    val id: String,
    val storeId: String,
    val storeName: String,
    val name: String,
    val menuSection: String,
    val description: String,
    val packInfo: String,
    val samplePriceInr: Int,
    val isVeg: Boolean,
    val isRecommended: Boolean,
    val isAvailable: Boolean,
    @DrawableRes val imageRes: Int,
    val remoteImageUrl: String? = null,
    val isSamplePreview: Boolean = true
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
    @DrawableRes val imageRes: Int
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
        get() = buildString {
            if (houseNumber.isNotBlank()) append(houseNumber).append(", ")
            if (street.isNotBlank()) append(street).append(", ")
            if (landmark.isNotBlank()) append("Near ").append(landmark).append(", ")
            append("Barua Sagar, Jhansi - ").append(pinCode.ifBlank { BaruaSagarGeo.DEFAULT_PIN })
        }
}

enum class OrderStatus(val stepIndex: Int, val title: String, val subtitle: String) {
    ACCEPTED(0, "Order Accepted", "Store confirmed your BwrCart order"),
    PREPARING(1, "Preparing Order", "Carefully packing fresh items for you"),
    READY(2, "Ready for Pickup", "Packed and awaiting your BwrCart rider"),
    PICKED_UP(3, "Picked Up", "Rider is on the way to your location"),
    DELIVERED(4, "Delivered", "Order delivered safely. Enjoy!"),
    CANCELLED(-1, "Cancelled", "Order was cancelled within the 60s window");

    companion object {
        fun fromNameSafe(name: String): OrderStatus =
            entries.firstOrNull { it.name == name } ?: ACCEPTED
    }
}

data class OrderItemSnapshot(
    val productId: String,
    val name: String,
    val quantity: Int,
    val unitPriceInr: Int,
    val isVeg: Boolean
)

data class RiderInfo(
    val name: String,
    val phone: String,
    val vehicleNumber: String
)

data class Order(
    val id: String,
    val idempotencyKey: String,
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
    val paymentMethod: String = "Cash on Delivery",
    val status: OrderStatus,
    val createdAtMillis: Long,
    val updatedAtMillis: Long,
    val riderProgress: Float = 0f,
    val rider: RiderInfo,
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
    val accessToken: String = "",
    val isLoggedIn: Boolean = false,
    val isPreviewSession: Boolean = true
)

data class NotificationPrefs(
    val orderUpdatesEnabled: Boolean = true,
    val riderArrivalAlertsEnabled: Boolean = true,
    val storeAnnouncementsEnabled: Boolean = false
)

data class BusinessHoursStatus(
    val isOpenNow: Boolean,
    val currentIstFormatted: String,
    val statusHeadline: String,
    val hoursLabel: String = "6:00 AM – 10:00 PM IST"
)

object BaruaSagarGeo {
    const val CENTER_LAT = 25.3778
    const val CENTER_LNG = 78.7364
    const val DEFAULT_PIN = "284201"
    const val DELIVERY_RADIUS_KM = 6.5
    const val SUPPORT_PHONE = "9118572113"
    const val DELIVERY_CHARGE_INR = 25

    // Approximate bounding box for interactive map canvas mapping
    const val MIN_LAT = 25.3150
    const val MAX_LAT = 25.4400
    const val MIN_LNG = 78.6700
    const val MAX_LNG = 78.8030

    fun distanceKmFromCenter(lat: Double, lng: Double): Double {
        val earthRadiusKm = 6371.0
        val dLat = Math.toRadians(lat - CENTER_LAT)
        val dLng = Math.toRadians(lng - CENTER_LNG)
        val a = sin(dLat / 2).pow(2) +
            cos(Math.toRadians(CENTER_LAT)) * cos(Math.toRadians(lat)) *
            sin(dLng / 2).pow(2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return earthRadiusKm * c
    }

    fun isWithinBaruaSagar(lat: Double, lng: Double, pinCode: String? = null): Boolean {
        val geoOk = distanceKmFromCenter(lat, lng) <= DELIVERY_RADIUS_KM
        val cleanPin = pinCode?.trim().orEmpty()
        val pinOk = cleanPin.isEmpty() || cleanPin == DEFAULT_PIN
        return geoOk && pinOk
    }

    fun currentBusinessHoursStatus(): BusinessHoursStatus {
        val ist = TimeZone.getTimeZone("Asia/Kolkata")
        val cal = Calendar.getInstance(ist)
        val hour24 = cal.get(Calendar.HOUR_OF_DAY)
        val minute = cal.get(Calendar.MINUTE)
        val isOpen = hour24 in 6..21 // 06:00 through 21:59 IST (closes at 10:00 PM IST)
        val amPm = if (hour24 < 12) "AM" else "PM"
        val hour12 = when {
            hour24 == 0 -> 12
            hour24 > 12 -> hour24 - 12
            else -> hour24
        }
        val formattedTime = String.format("%d:%02d %s IST", hour12, minute, amPm)
        val headline = if (isOpen) {
            "Delivering now in Barua Sagar • Open till 10 PM IST"
        } else {
            "Closed now ($formattedTime) • Service hours 6 AM – 10 PM IST"
        }
        return BusinessHoursStatus(
            isOpenNow = isOpen,
            currentIstFormatted = formattedTime,
            statusHeadline = headline
        )
    }
}
