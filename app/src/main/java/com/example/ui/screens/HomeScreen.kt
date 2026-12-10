package com.example.ui.screens

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LocalDining
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.ShoppingBasket
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.BusinessHoursStatus
import com.example.data.model.CartItem
import com.example.data.model.Product
import com.example.data.model.PromoBanner
import com.example.data.model.QuickFilter
import com.example.data.model.SavedAddress
import com.example.data.model.ServiceTab
import com.example.data.model.Store
import com.example.data.model.StoreCategory
import com.example.data.model.UserSession
import com.example.ui.HomeFilterState
import com.example.ui.components.AddOrQuantityStepper
import com.example.ui.components.EmptyStateView
import com.example.ui.components.OfflineNetworkBanner
import com.example.ui.components.SamplePreviewNoticeBanner
import com.example.ui.components.ShimmerSkeletonHome
import com.example.ui.components.VegNonVegIndicator
import com.example.ui.theme.BwrBlack
import com.example.ui.theme.BwrBorder
import com.example.ui.theme.BwrCanvas
import com.example.ui.theme.BwrCharcoal
import com.example.ui.theme.BwrHint
import com.example.ui.theme.BwrMuted
import com.example.ui.theme.BwrRed
import com.example.ui.theme.BwrRedSoft
import com.example.ui.theme.BwrSurfaceSubtle
import com.example.ui.theme.BwrWhite
import com.example.ui.theme.GroceryEmerald
import com.example.ui.theme.GroceryEmeraldSoft
import com.example.ui.theme.VegGreen
import com.example.ui.theme.VegGreenSoft
import kotlinx.coroutines.delay

private data class CircularCategoryUi(
    val category: StoreCategory,
    val imageRes: Int
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    homeState: HomeFilterState,
    activeAddress: SavedAddress?,
    businessHours: BusinessHoursStatus,
    isOnline: Boolean,
    isSupabaseConfigured: Boolean,
    userSession: UserSession,
    promoBanners: List<PromoBanner>,
    allStores: List<Store>,
    allProducts: List<Product>,
    cartItems: List<CartItem>,
    favoriteStoreIds: Set<String>,
    onLocationClick: () -> Unit,
    onProfileClick: () -> Unit,
    onServiceTabSelected: (ServiceTab) -> Unit,
    onCategorySelected: (String?) -> Unit,
    onBannerClick: (PromoBanner) -> Unit,
    onFilterSelected: (QuickFilter) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onVoiceSearchUnavailable: (String) -> Unit,
    onRefresh: () -> Unit,
    onStoreClick: (String) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onAddProduct: (Product) -> Unit,
    onUpdateCartQty: (String, Int) -> Unit,
    bottomContentPadding: androidx.compose.ui.unit.Dp
) {
    val voiceLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
            if (!spoken.isNullOrBlank()) {
                onSearchQueryChange(spoken)
            }
        }
    }

    val cartQtyMap = remember(cartItems) { cartItems.associate { it.productId to it.quantity } }

    val circularCategories = remember(homeState.selectedServiceTab) {
        if (homeState.selectedServiceTab == ServiceTab.FOOD) {
            listOf(
                CircularCategoryUi(StoreCategory.RESTAURANTS, R.drawable.img_banner_food_1796866624130),
                CircularCategoryUi(StoreCategory.SWEETS, R.drawable.img_sweets_mithai_1796866626016),
                CircularCategoryUi(StoreCategory.NORTH_INDIAN, R.drawable.img_banner_food_1796866624130),
                CircularCategoryUi(StoreCategory.SNACKS, R.drawable.img_food_snacks_1796866625390)
            )
        } else {
            listOf(
                CircularCategoryUi(StoreCategory.GROCERY, R.drawable.img_grocery_stationery_1796866626478),
                CircularCategoryUi(StoreCategory.STATIONERY, R.drawable.img_grocery_stationery_1796866626478),
                CircularCategoryUi(StoreCategory.DAILY_NEEDS, R.drawable.img_grocery_stationery_1796866626478),
                CircularCategoryUi(StoreCategory.FRESH_PRODUCE, R.drawable.img_grocery_stationery_1796866626478)
            )
        }
    }

    val filteredStores = remember(homeState, allStores, allProducts) {
        val query = homeState.searchQuery.trim().lowercase()
        allStores.filter { store ->
            val matchesTab = if (query.isNotEmpty()) true else store.serviceTab == homeState.selectedServiceTab
            val matchesCat = homeState.selectedCategoryId == null ||
                store.primaryCategory.id == homeState.selectedCategoryId ||
                (homeState.selectedCategoryId == StoreCategory.RESTAURANTS.id && store.serviceTab == ServiceTab.FOOD && store.primaryCategory != StoreCategory.SWEETS) ||
                (homeState.selectedCategoryId == StoreCategory.DAILY_NEEDS.id && store.primaryCategory == StoreCategory.GROCERY) ||
                (homeState.selectedCategoryId == StoreCategory.FRESH_PRODUCE.id && store.primaryCategory == StoreCategory.GROCERY)

            val matchesFilter = when (homeState.selectedFilter) {
                QuickFilter.ALL -> true
                QuickFilter.PURE_VEG -> store.isPureVeg
                QuickFilter.FAST_DELIVERY -> store.deliveryMinutesEstimate <= 26
                QuickFilter.SWEETS -> store.primaryCategory == StoreCategory.SWEETS
                QuickFilter.STATIONERY -> store.primaryCategory == StoreCategory.STATIONERY
                QuickFilter.UNDER_200 -> allProducts.any { it.storeId == store.id && it.samplePriceInr <= 180 }
            }

            val matchesQuery = query.isEmpty() ||
                store.name.lowercase().contains(query) ||
                store.locality.lowercase().contains(query) ||
                store.tags.any { it.lowercase().contains(query) } ||
                allProducts.any { it.storeId == store.id && it.name.lowercase().contains(query) }

            matchesTab && matchesCat && matchesFilter && matchesQuery
        }
    }

    val recommendedProducts = remember(homeState, allProducts, allStores) {
        val query = homeState.searchQuery.trim().lowercase()
        val tabStoreIds = allStores.filter { it.serviceTab == homeState.selectedServiceTab }.map { it.id }.toSet()
        allProducts.filter { prod ->
            val inTab = if (query.isNotEmpty()) true else prod.storeId in tabStoreIds
            val matchesFilter = when (homeState.selectedFilter) {
                QuickFilter.PURE_VEG -> prod.isVeg
                QuickFilter.UNDER_200 -> prod.samplePriceInr <= 180
                else -> true
            }
            val matchesQuery = query.isEmpty() ||
                prod.name.lowercase().contains(query) ||
                prod.menuSection.lowercase().contains(query) ||
                prod.description.lowercase().contains(query)
            inTab && matchesFilter && matchesQuery && (prod.isRecommended || query.isNotEmpty())
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BwrCanvas)
    ) {
        // Compact Sticky Top Header (Location + Profile + Search + Service Tabs)
        Surface(
            color = BwrWhite,
            shadowElevation = 2.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(top = 6.dp)
            ) {
                // Row 1: Compact delivery location dropdown + Profile icon
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onLocationClick)
                            .padding(vertical = 2.dp)
                            .testTag("home_location_header")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocationOn,
                            contentDescription = "Delivery location",
                            tint = BwrRed,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = activeAddress?.label?.displayName ?: "Barua Sagar",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = BwrBlack,
                                    maxLines = 1
                                )
                                Icon(
                                    imageVector = Icons.Rounded.KeyboardArrowDown,
                                    contentDescription = "Change address",
                                    tint = BwrBlack,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Text(
                                text = activeAddress?.shortLine?.ifBlank { "Barua Sagar, Jhansi - 284201" }
                                    ?: "Detecting Barua Sagar location…",
                                style = MaterialTheme.typography.bodySmall,
                                color = BwrMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Surface(
                        onClick = onProfileClick,
                        shape = CircleShape,
                        color = if (userSession.isLoggedIn) BwrBlack else BwrRedSoft,
                        border = BorderStroke(1.dp, if (userSession.isLoggedIn) BwrBlack else BwrRed.copy(alpha = 0.25f)),
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("home_profile_btn")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (userSession.isLoggedIn && userSession.fullName.isNotBlank()) {
                                Text(
                                    text = userSession.fullName.first().uppercase(),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = BwrWhite
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Person,
                                    contentDescription = "Customer profile",
                                    tint = BwrRed,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }

                // Row 2: Premium Search Bar with Search + Microphone icons
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = BwrCanvas,
                    border = BorderStroke(1.dp, BwrBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .height(44.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = "Search",
                            tint = BwrRed,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            contentAlignment = Alignment.CenterStart,
                            modifier = Modifier.weight(1f)
                        ) {
                            if (homeState.searchQuery.isEmpty()) {
                                Text(
                                    text = "Search paneer, sweets, dal, notebooks…",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = BwrHint,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            BasicTextField(
                                value = homeState.searchQuery,
                                onValueChange = onSearchQueryChange,
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(color = BwrBlack),
                                cursorBrush = SolidColor(BwrRed),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("home_search_input")
                            )
                        }
                        if (homeState.searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { onSearchQueryChange("") },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Clear search",
                                    tint = BwrMuted,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .height(20.dp)
                                .width(1.dp)
                                .background(BwrBorder)
                        )
                        IconButton(
                            onClick = {
                                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                    putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak dish, sweet, or grocery item")
                                }
                                runCatching { voiceLauncher.launch(intent) }
                                    .onFailure {
                                        onVoiceSearchUnavailable("Voice input is unavailable on this device. Type to search.")
                                    }
                            },
                            modifier = Modifier
                                .size(34.dp)
                                .testTag("home_voice_search_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Mic,
                                contentDescription = "Voice search",
                                tint = BwrRed,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                // Row 3: Food & Grocery Service Tabs
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    ServiceTab.entries.forEach { tab ->
                        val selected = homeState.selectedServiceTab == tab
                        val activeColor = if (tab == ServiceTab.FOOD) BwrRed else GroceryEmerald
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onServiceTabSelected(tab) }
                                .padding(top = 6.dp)
                                .testTag("service_tab_${tab.name.lowercase()}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(bottom = 8.dp)
                            ) {
                                Icon(
                                    imageVector = if (tab == ServiceTab.FOOD) Icons.Rounded.LocalDining else Icons.Rounded.ShoppingBasket,
                                    contentDescription = tab.label,
                                    tint = if (selected) activeColor else BwrMuted,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold
                                    ),
                                    color = if (selected) activeColor else BwrMuted
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.75f)
                                    .height(3.dp)
                                    .clip(RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp))
                                    .background(if (selected) activeColor else Color.Transparent)
                            )
                        }
                    }
                }
                HorizontalDivider(color = BwrBorder, thickness = 0.8.dp)
            }
        }

        // Scrollable Body with Pull-To-Refresh
        PullToRefreshBox(
            isRefreshing = homeState.isRefreshing,
            onRefresh = onRefresh,
            modifier = Modifier.weight(1f)
        ) {
            if (homeState.isInitialLoading) {
                ShimmerSkeletonHome()
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(
                        top = 10.dp,
                        bottom = bottomContentPadding + 16.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    if (!isOnline) {
                        item(key = "offline_banner") {
                            OfflineNetworkBanner(onRetry = onRefresh)
                        }
                    }

                    // Business Hours + Sample Preview Notice
                    item(key = "hours_and_preview") {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(horizontal = 16.dp)
                        ) {
                            Surface(
                                color = if (businessHours.isOpenNow) VegGreenSoft else BwrRedSoft,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AccessTime,
                                        contentDescription = null,
                                        tint = if (businessHours.isOpenNow) VegGreen else BwrRed,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = businessHours.statusHeadline,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = if (businessHours.isOpenNow) VegGreen else BwrRed
                                    )
                                }
                            }
                            SamplePreviewNoticeBanner(isSupabaseConfigured = isSupabaseConfigured)
                        }
                    }

                    // Promotional Banner Carousel (hidden while typing search)
                    if (homeState.searchQuery.isBlank()) {
                        item(key = "promo_carousel") {
                            PromoBannerCarousel(
                                banners = promoBanners,
                                onBannerClick = onBannerClick
                            )
                        }
                    }

                    // Horizontal Circular Image-Based Categories
                    item(key = "circular_categories") {
                        Column {
                            Text(
                                text = if (homeState.selectedServiceTab == ServiceTab.FOOD) {
                                    "What's on your mind?"
                                } else {
                                    "Grocery & Stationery Essentials"
                                },
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = BwrBlack,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                items(circularCategories, key = { it.category.id }) { catUi ->
                                    val isSelected = homeState.selectedCategoryId == catUi.category.id
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier
                                            .width(74.dp)
                                            .clickable { onCategorySelected(catUi.category.id) }
                                            .testTag("category_chip_${catUi.category.id}")
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(66.dp)
                                                .clip(CircleShape)
                                                .border(
                                                    width = if (isSelected) 2.5.dp else 1.dp,
                                                    color = if (isSelected) BwrRed else BwrBorder,
                                                    shape = CircleShape
                                                )
                                                .padding(2.dp)
                                        ) {
                                            Image(
                                                painter = painterResource(id = catUi.imageRes),
                                                contentDescription = catUi.category.title,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .clip(CircleShape)
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = catUi.category.title,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                                fontSize = 11.sp
                                            ),
                                            color = if (isSelected) BwrRed else BwrCharcoal,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Horizontal Filter Chips
                    item(key = "filter_chips") {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(QuickFilter.entries, key = { it.name }) { filter ->
                                val selected = homeState.selectedFilter == filter
                                FilterChip(
                                    selected = selected,
                                    onClick = { onFilterSelected(filter) },
                                    label = {
                                        Text(
                                            text = filter.label,
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = BwrRedSoft,
                                        selectedLabelColor = BwrRed,
                                        containerColor = BwrWhite,
                                        labelColor = BwrCharcoal
                                    ),
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = selected,
                                        borderColor = BwrBorder,
                                        selectedBorderColor = BwrRed
                                    ),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.testTag("filter_${filter.name.lowercase()}")
                                )
                            }
                        }
                    }

                    // Product Recommendations Strip
                    if (recommendedProducts.isNotEmpty()) {
                        item(key = "recommended_products") {
                            Column {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp)
                                ) {
                                    Text(
                                        text = "Popular Picks in Barua Sagar",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = BwrBlack
                                    )
                                    Text(
                                        text = "Sample prices",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = BwrMuted
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    items(recommendedProducts, key = { it.id }) { product ->
                                        RecommendedProductCard(
                                            product = product,
                                            quantityInCart = cartQtyMap[product.id] ?: 0,
                                            onStoreClick = { onStoreClick(product.storeId) },
                                            onAdd = { onAddProduct(product) },
                                            onIncrement = { onUpdateCartQty(product.id, +1) },
                                            onDecrement = { onUpdateCartQty(product.id, -1) }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Store Section Header
                    item(key = "stores_header") {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                        ) {
                            Text(
                                text = if (homeState.selectedServiceTab == ServiceTab.FOOD) {
                                    "Restaurants & Sweet Shops (${filteredStores.size})"
                                } else {
                                    "Grocery & Stationery Stores (${filteredStores.size})"
                                },
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = BwrBlack
                            )
                            if (homeState.selectedCategoryId != null || homeState.selectedFilter != QuickFilter.ALL) {
                                Text(
                                    text = "Reset",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = BwrRed,
                                    modifier = Modifier.clickable {
                                        onCategorySelected(null)
                                        onFilterSelected(QuickFilter.ALL)
                                    }
                                )
                            }
                        }
                    }

                    // Store Cards or Empty State
                    if (filteredStores.isEmpty()) {
                        item(key = "stores_empty") {
                            EmptyStateView(
                                icon = Icons.Rounded.SearchOff,
                                title = "No matching stores found",
                                subtitle = "Try clearing your search or filter to browse all Barua Sagar food, sweets, grocery, and stationery partners.",
                                ctaLabel = "Show All Stores",
                                onCtaClick = {
                                    onSearchQueryChange("")
                                    onCategorySelected(null)
                                    onFilterSelected(QuickFilter.ALL)
                                }
                            )
                        }
                    } else {
                        items(filteredStores, key = { it.id }) { store ->
                            PremiumStoreCard(
                                store = store,
                                isFavorite = store.id in favoriteStoreIds,
                                onClick = { onStoreClick(store.id) },
                                onToggleFavorite = { onToggleFavorite(store.id) },
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PromoBannerCarousel(
    banners: List<PromoBanner>,
    onBannerClick: (PromoBanner) -> Unit
) {
    val pagerState = rememberPagerState(pageCount = { banners.size })

    LaunchedEffect(pagerState) {
        while (true) {
            delay(4500L)
            val next = (pagerState.currentPage + 1) % banners.size
            pagerState.animateScrollToPage(next)
        }
    }

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        HorizontalPager(
            state = pagerState,
            contentPadding = PaddingValues(horizontal = 16.dp),
            pageSpacing = 12.dp,
            modifier = Modifier.fillMaxWidth()
        ) { page ->
            val banner = banners[page]
            Surface(
                onClick = { onBannerClick(banner) },
                shape = RoundedCornerShape(16.dp),
                shadowElevation = 3.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(152.dp)
                    .testTag("promo_banner_${banner.id}")
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Image(
                        painter = painterResource(id = banner.imageRes),
                        contentDescription = banner.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        BwrBlack.copy(alpha = 0.86f),
                                        BwrBlack.copy(alpha = 0.52f),
                                        Color.Transparent
                                    )
                                )
                            )
                    )
                    Column(
                        verticalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(14.dp)
                    ) {
                        Surface(
                            color = BwrRed,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = banner.badge,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.7.sp
                                ),
                                color = BwrWhite,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }
                        Column(modifier = Modifier.fillMaxWidth(0.75f)) {
                            Text(
                                text = banner.title,
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                                color = BwrWhite,
                                maxLines = 2
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = banner.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = BwrWhite.copy(alpha = 0.88f),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Surface(
                            color = BwrWhite,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = banner.ctaLabel,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = BwrBlack,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            repeat(banners.size) { index ->
                val active = pagerState.currentPage == index
                Box(
                    modifier = Modifier
                        .height(5.dp)
                        .width(if (active) 18.dp else 5.dp)
                        .clip(CircleShape)
                        .background(if (active) BwrRed else BwrBorder)
                )
            }
        }
    }
}

@Composable
private fun RecommendedProductCard(
    product: Product,
    quantityInCart: Int,
    onStoreClick: () -> Unit,
    onAdd: () -> Unit,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit
) {
    Surface(
        onClick = onStoreClick,
        shape = RoundedCornerShape(14.dp),
        color = BwrWhite,
        border = BorderStroke(1.dp, BwrBorder),
        shadowElevation = 1.dp,
        modifier = Modifier
            .width(172.dp)
            .testTag("recommended_card_${product.id}")
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(104.dp)
            ) {
                Image(
                    painter = painterResource(id = product.imageRes),
                    contentDescription = product.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Surface(
                    color = BwrWhite.copy(alpha = 0.92f),
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(7.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 3.dp)
                    ) {
                        VegNonVegIndicator(isVeg = product.isVeg, size = 12.dp)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Sample",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                            color = BwrMuted
                        )
                    }
                }
            }
            Column(modifier = Modifier.padding(10.dp)) {
                Text(
                    text = product.name,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = BwrBlack,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = product.storeName.removePrefix("Sample: "),
                    style = MaterialTheme.typography.labelSmall,
                    color = BwrMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "₹${product.samplePriceInr}",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = BwrBlack
                    )
                    AddOrQuantityStepper(
                        quantity = quantityInCart,
                        onAdd = onAdd,
                        onIncrement = onIncrement,
                        onDecrement = onDecrement,
                        testTagPrefix = "rec_${product.id}"
                    )
                }
            }
        }
    }
}

@Composable
private fun PremiumStoreCard(
    store: Store,
    isFavorite: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = BwrWhite,
        border = BorderStroke(1.dp, BwrBorder),
        shadowElevation = 2.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("store_card_${store.id}")
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(166.dp)
            ) {
                Image(
                    painter = painterResource(id = store.coverImageRes),
                    contentDescription = store.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Black.copy(alpha = 0.25f),
                                    Color.Transparent,
                                    Color.Black.copy(alpha = 0.65f)
                                )
                            )
                        )
                )

                // Top-left Pure Veg / Sample Preview Pill
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp)
                ) {
                    if (store.isPureVeg) {
                        Surface(
                            color = VegGreen,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = "PURE VEG",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = BwrWhite,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }
                    }
                    Surface(
                        color = BwrBlack.copy(alpha = 0.78f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = "SAMPLE PREVIEW",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = BwrWhite,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                }

                // Top-right Favorite Heart
                Surface(
                    onClick = onToggleFavorite,
                    shape = CircleShape,
                    color = BwrWhite.copy(alpha = 0.9f),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp)
                        .size(34.dp)
                        .testTag("fav_${store.id}")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = "Favorite store",
                            tint = if (isFavorite) BwrRed else BwrBlack,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // Bottom-left Delivery Estimate Badge
                Surface(
                    color = BwrWhite,
                    shape = RoundedCornerShape(topEnd = 10.dp),
                    modifier = Modifier.align(Alignment.BottomStart)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AccessTime,
                            contentDescription = null,
                            tint = BwrRed,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = store.deliveryEstimateText,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = BwrBlack
                        )
                    }
                }
            }

            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = store.name,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = BwrBlack,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        color = if (store.serviceTab == ServiceTab.GROCERY) GroceryEmeraldSoft else BwrSurfaceSubtle,
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = store.availabilityLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (store.serviceTab == ServiceTab.GROCERY) GroceryEmerald else BwrCharcoal,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = store.tags.joinToString(" • "),
                    style = MaterialTheme.typography.bodySmall,
                    color = BwrCharcoal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Storefront,
                        contentDescription = null,
                        tint = BwrMuted,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "${store.locality} • Cash on Delivery",
                        style = MaterialTheme.typography.bodySmall,
                        color = BwrMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
