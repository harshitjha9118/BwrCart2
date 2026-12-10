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
    val imageUrl: String?,
    val fallbackImageRes: Int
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
