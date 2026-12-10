package com.example.data.remote

import com.example.R
import com.example.data.model.AddressLabel
import com.example.data.model.BaruaSagarGeo
import com.example.data.model.Product
import com.example.data.model.PromoBanner
import com.example.data.model.SavedAddress
import com.example.data.model.ServiceTab
import com.example.data.model.Store
import com.example.data.model.StoreCategory

/**
 * Clearly identified SAMPLE PREVIEW catalog data for Barua Sagar, Jhansi (284201).
 * Prices, ratings, and store availability below are sample preview placeholders only
 * until connected to the live Supabase database.
 */
object SampleCatalogData {

    val promoBanners: List<PromoBanner> = listOf(
        PromoBanner(
            id = "banner_food_north",
            badge = "BARUA SAGAR EXPRESS",
            title = "Hot Meals Delivered Fast",
            subtitle = "Fresh thalis, paneer specials & tandoori breads from local kitchens",
            ctaLabel = "Explore Food",
            targetServiceTab = ServiceTab.FOOD,
            targetCategoryId = StoreCategory.RESTAURANTS.id,
            imageRes = R.drawable.img_banner_food_1796866624130
        ),
        PromoBanner(
            id = "banner_sweets",
            badge = "FRESH MITHAI",
            title = "Traditional Barua Sagar Sweets",
            subtitle = "Warm gulab jamun, kaju katli, laddoo & morning jalebi",
            ctaLabel = "Order Sweets",
            targetServiceTab = ServiceTab.FOOD,
            targetCategoryId = StoreCategory.SWEETS.id,
            imageRes = R.drawable.img_sweets_mithai_1796866626016
        ),
        PromoBanner(
            id = "banner_grocery_stationery",
            badge = "DAILY ESSENTIALS",
            title = "Groceries & Stationery at Your Door",
            subtitle = "Fresh veggies, kitchen staples, notebooks & school supplies",
            ctaLabel = "Shop Grocery",
            targetServiceTab = ServiceTab.GROCERY,
            targetCategoryId = StoreCategory.STATIONERY.id,
            imageRes = R.drawable.img_grocery_stationery_1796866626478
        )
    )

    val sampleStores: List<Store> = emptyList()
    val sampleProducts: List<Product> = emptyList()
    val defaultAddresses: List<SavedAddress> = emptyList()
}
