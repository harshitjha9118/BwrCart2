package `in`.bwrcart.core.model

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

enum class UserRole(val dbValue: String) {
    CUSTOMER("customer"),
    RIDER("rider"),
    ADMIN("admin");

    companion object {
        fun fromDb(value: String?): UserRole? =
            entries.firstOrNull { it.dbValue.equals(value?.trim(), ignoreCase = true) }
    }
}

sealed class ApiResult<out T> {
    data class Success<T>(val data: T) : ApiResult<T>()
    data class Error(val message: String, val code: Int? = null, val isAuthError: Boolean = false) : ApiResult<Nothing>()
}

data class AuthSession(
    val userId: String = "",
    val role: UserRole? = null,
    val fullName: String = "",
    val email: String = "",
    val phone: String = "",
    val avatarUrl: String? = null,
    val vehicleInfo: String = "",
    val isActive: Boolean = true,
    val accessToken: String = "",
    val refreshToken: String = ""
) {
    val isAuthenticated: Boolean
        get() = userId.isNotBlank() && accessToken.isNotBlank() && isActive
}

@JsonClass(generateAdapter = true)
data class ProfileDto(
    val id: String = "",
    val role: String = "customer",
    @Json(name = "name") val name: String? = null,
    @Json(name = "full_name") val legacyName: String? = null,
    val email: String? = null,
    val phone: String? = null,
    @Json(name = "avatar_url") val avatarUrl: String? = null,
    @Json(name = "vehicle_info") val vehicleInfo: String? = null,
    @Json(name = "is_active") val isActive: Boolean = true,
    @Json(name = "created_at") val createdAt: String? = null
) {
    val fullName get() = name?.takeIf { it.isNotBlank() } ?: legacyName.orEmpty()
}

@JsonClass(generateAdapter = true)
data class ShopDto(
    val id: String = "",
    val name: String = "",
    @Json(name = "service_tab") val serviceTab: String = "FOOD",
    val category: String = "restaurants",
    val description: String = "",
    @Json(name = "contact_phone") val contactPhone: String? = null,
    val address: String = "",
    val locality: String = "Barua Sagar",
    @Json(name = "pickup_lat") val pickupLat: Double? = null,
    @Json(name = "pickup_lng") val pickupLng: Double? = null,
    @Json(name = "logo_url") val logoUrl: String? = null,
    @Json(name = "image_url") val coverUrl: String? = null,
    @Json(name = "is_pure_veg") val isPureVeg: Boolean = false,
    @Json(name = "is_open") val isOpen: Boolean = true,
    @Json(name = "active") val isActive: Boolean = true
) {
    val latitude get() = pickupLat ?: Double.NaN
    val longitude get() = pickupLng ?: Double.NaN
}

@JsonClass(generateAdapter = true)
data class ProductDto(
    val id: String = "",
    @Json(name = "shop_id") val shopId: String = "",
    val name: String = "",
    val category: String = "General",
    val description: String = "",
    @Json(name = "pack_info") val packInfo: String = "",
    @Json(name = "price") val priceInr: Int = 0,
    @Json(name = "image_url") val imageUrl: String? = null,
    @Json(name = "is_veg") val isVeg: Boolean? = null,
    @Json(name = "available") val isAvailable: Boolean = true,
    @Json(name = "is_active") val isActive: Boolean = true
)

@JsonClass(generateAdapter = true)
data class OrderItemDto(
    @Json(name = "id") val productId: String = "",
    val name: String = "",
    @Json(name = "qty") val quantity: Int = 1,
    @Json(name = "price") val unitPriceInr: Int = 0,
    @Json(name = "is_veg") val isVeg: Boolean = true,
    val shop: String = "",
    val pickup: String = ""
)

@JsonClass(generateAdapter = true)
data class OrderDto(
    val id: String = "",
    @Json(name = "idempotency_key") val idempotencyKey: String? = null,
    @Json(name = "customer_id") val customerId: String = "",
    @Json(name = "shop_id") val shopId: String = "",
    @Json(name = "shop_name") val shopTitle: String? = null,
    val shops: List<String?> = emptyList(),
    @Json(name = "shop_address") val pickupAddress: String? = null,
    @Json(name = "shop_phone") val shopPhone: String? = null,
    @Json(name = "shop_lat") val shopLat: Double = Double.NaN,
    @Json(name = "shop_lng") val shopLng: Double = Double.NaN,
    @Json(name = "rider_id") val riderId: String? = null,
    @Json(name = "rider_accepted_at") val riderAcceptedAt: String? = null,
    @Json(name = "rider_name") val riderName: String? = null,
    @Json(name = "rider_phone") val riderPhone: String? = null,
    val items: List<OrderItemDto> = emptyList(),
    @Json(name = "subtotal") val subtotalInr: Int = 0,
    @Json(name = "delivery_fee") val deliveryChargeInr: Int = 0,
    @Json(name = "rider_fee") val riderEarningInr: Int = 0,
    @Json(name = "total") val totalInr: Int = 0,
    @Json(name = "payment_method") val paymentMethod: String = "COD",
    val status: String = "pending",
    @Json(name = "customer_name") val customerName: String = "",
    @Json(name = "phone") val customerPhone: String = "",
    @Json(name = "address") val deliveryAddress: String = "",
    @Json(name = "house_number") val houseNumber: String = "",
    val street: String = "",
    val landmark: String = "",
    @Json(name = "pin_code") val pinCode: String = "",
    @Json(name = "delivery_lat") val dropLat: Double? = null,
    @Json(name = "delivery_lng") val dropLng: Double? = null,
    @Json(name = "pickup_instructions") val pickupInstructions: String = "",
    @Json(name = "rejected_rider_ids") val rejectedRiderIds: List<String> = emptyList(),
    @Json(name = "offer_expires_at") val offerExpiresAt: String? = null,
    @Json(name = "created_at") val createdAt: String? = null,
    @Json(name = "updated_at") val updatedAt: String? = null
) {
    val shopName get() = shopTitle ?: (shops.filterNotNull() + items.map { it.shop })
        .filter(String::isNotBlank).distinct().joinToString(", ")
    val shopAddress get() = pickupAddress ?: items.map { it.pickup }.filter(String::isNotBlank).distinct().joinToString(", ")
    val needsResponse get() = status == "assigned" && riderAcceptedAt == null
    val inProgress get() = !needsResponse && status in setOf("assigned", "arrived_shop", "picked_up")
    val hasPickup get() = shopLat.isFinite() && shopLng.isFinite()
    val deliveryLat get() = dropLat ?: Double.NaN
    val deliveryLng get() = dropLng ?: Double.NaN
    val hasDrop get() = deliveryLat.isFinite() && deliveryLng.isFinite()
}

@JsonClass(generateAdapter = true)
data class AppSettingsDto(
    val id: Int = 1,
    @Json(name = "delivery_fee") val deliveryFeeInr: Int = 25,
    @Json(name = "rider_fee") val riderEarningInr: Int = 20,
    @Json(name = "accepting_orders") val acceptingOrders: Boolean = true,
    @Json(name = "open_hour_ist") val openHourIst: Int = 6,
    @Json(name = "close_hour_ist") val closeHourIst: Int = 22,
    @Json(name = "support_phone") val supportPhone: String = "9118572113",
    @Json(name = "service_area") val serviceAreaName: String = "Barua Sagar, Jhansi (284201)",
    @Json(name = "request_expiry_seconds") val requestExpirySeconds: Int = 45
)

@JsonClass(generateAdapter = true)
data class RiderLiveDto(
    @Json(name = "rider_id") val riderId: String = "",
    @Json(name = "online") val isOnline: Boolean = false,
    @Json(name = "lat") val latitude: Double? = null,
    @Json(name = "lng") val longitude: Double? = null,
    @Json(name = "accuracy_meters") val accuracyMeters: Float? = null,
    val heading: Float? = null,
    @Json(name = "online_since") val onlineSince: String? = null,
    @Json(name = "updated_at") val updatedAt: String? = null
)

@JsonClass(generateAdapter = true)
data class RiderSettlementDto(
    val id: String = "",
    @Json(name = "idempotency_key") val idempotencyKey: String? = null,
    @Json(name = "rider_id") val riderId: String = "",
    @Json(name = "amount") val amountInr: Int = 0,
    @Json(name = "reference") val transactionRef: String? = null,
    @Json(name = "created_at") val settledAt: String? = null
)

@JsonClass(generateAdapter = true)
data class CodDepositDto(
    val id: String = "",
    @Json(name = "idempotency_key") val idempotencyKey: String? = null,
    @Json(name = "rider_id") val riderId: String = "",
    @Json(name = "amount") val amountInr: Int = 0,
    @Json(name = "reference") val transactionRef: String? = null,
    @Json(name = "created_at") val depositedAt: String? = null
)

@JsonClass(generateAdapter = true)
data class BoundaryPointDto(
    val lat: Double,
    val lng: Double
)

@JsonClass(generateAdapter = true)
data class DeliveryBoundaryDto(
    val id: Int = 1,
    @Json(name = "polygon") val polygon: List<List<Double>> = emptyList(),
    @Json(name = "updated_at") val updatedAt: String? = null
) {
    val polygonJson get() = polygon.filter { it.size >= 2 }.map { BoundaryPointDto(it[1], it[0]) }
}

@JsonClass(generateAdapter = true)
data class OrderReviewDto(
    val id: String = "",
    @Json(name = "order_id") val orderId: String = "",
    @Json(name = "customer_id") val customerId: String = "",
    @Json(name = "shop_id") val shopId: String? = null,
    @Json(name = "rating") val stars: Int = 5,
    @Json(name = "review") val comment: String = "",
    @Json(name = "created_at") val createdAt: String? = null
)

@JsonClass(generateAdapter = true)
data class TrackMyRiderDto(
    val assigned: Boolean = false,
    @Json(name = "rider_id") val riderId: String? = null,
    @Json(name = "rider_name") val riderName: String? = null,
    @Json(name = "rider_phone") val riderPhone: String? = null,
    @Json(name = "lat") val latitude: Double? = null,
    @Json(name = "lng") val longitude: Double? = null,
    @Json(name = "updated_at") val updatedAt: String? = null
)
