package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "cart_items")
data class CartItemEntity(
    @PrimaryKey val productId: String,
    val storeId: String,
    val storeName: String,
    val name: String,
    val packInfo: String,
    val unitPriceInr: Int,
    val quantity: Int,
    val isVeg: Boolean,
    val imageRes: Int
)

@Entity(tableName = "saved_addresses")
data class SavedAddressEntity(
    @PrimaryKey val id: String,
    val label: String,
    val houseNumber: String,
    val street: String,
    val landmark: String,
    val pinCode: String,
    val latitude: Double,
    val longitude: Double,
    val isWithinBoundary: Boolean,
    val updatedAtMillis: Long
)

@Entity(tableName = "orders")
data class OrderEntity(
    @PrimaryKey val id: String,
    val idempotencyKey: String,
    val storeId: String,
    val storeName: String,
    val itemsJson: String,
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
    val status: String,
    val createdAtMillis: Long,
    val updatedAtMillis: Long,
    val riderProgress: Float,
    val riderName: String,
    val riderPhone: String,
    val riderVehicle: String,
    val ratingStars: Int?,
    val reviewComment: String?
)
