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
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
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
import `in`.bwrcart.core.ui.CoreErrorBanner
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
    bottomContentPadding: Dp
) {
    var searching by rememberSaveable { mutableStateOf(false) }
    val menus = remember(allProducts) { allProducts.groupBy(Product::storeId) }
    if (searching) {
        CatalogSearch(allStores, menus, favoriteStoreIds, homeState.searchQuery,
            onClose = { searching = false },
            onOpen = { id -> searching = false; onStoreClick(id) })
    }
    val voiceLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
            if (!spoken.isNullOrBlank()) onSearchQueryChange(spoken)
        }
    }

    val cartQtyMap = remember(cartItems) { cartItems.associate { it.productId to it.quantity } }

    val circularCategories = remember(homeState.selectedServiceTab, allStores) {
        val choices = if (homeState.selectedServiceTab == ServiceTab.FOOD) {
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
        choices.filter { choice -> allStores.any { it.primaryCategory == choice.category } }
    }

    val filteredStores = remember(homeState, allStores, allProducts) {
        val query = homeState.searchQuery.trim().lowercase()
        allStores.filter { store ->
            val matchesTab = if (query.isNotEmpty()) true else store.serviceTab == homeState.selectedServiceTab
            val matchesCat = homeState.selectedCategoryId == null ||
                store.primaryCategory.id == homeState.selectedCategoryId ||
                (homeState.selectedCategoryId == StoreCategory.RESTAURANTS.id && store.serviceTab == ServiceTab.FOOD && store.primaryCategory != StoreCategory.SWEETS)

            val matchesFilter = when (homeState.selectedFilter) {
                QuickFilter.ALL -> true
                QuickFilter.PURE_VEG -> store.isPureVeg
                QuickFilter.OPEN_NOW -> store.isOpen
                QuickFilter.SWEETS -> store.primaryCategory == StoreCategory.SWEETS
                QuickFilter.STATIONERY -> store.primaryCategory == StoreCategory.STATIONERY
                QuickFilter.UNDER_200 -> menus[store.id].orEmpty().any { it.priceInr <= 200 && it.isAvailable }
            }

            val matchesQuery = query.isEmpty() ||
                store.name.lowercase().contains(query) ||
                store.locality.lowercase().contains(query) ||
                store.tags.any { it.lowercase().contains(query) } ||
                menus[store.id].orEmpty().any { it.name.contains(query, true) || it.description.contains(query, true) }

            matchesTab && matchesCat && matchesFilter && matchesQuery
        }
    }

    val featuredProducts = remember(homeState, allProducts, allStores) {
        val query = homeState.searchQuery.trim().lowercase()
        val tabStoreIds = filteredStores.filter { it.isOpen }.map { it.id }.toSet()
        allProducts.filter { prod ->
            val inTab = prod.storeId in tabStoreIds
            val matchesFilter = when (homeState.selectedFilter) {
                QuickFilter.PURE_VEG -> prod.isVeg == true
                QuickFilter.UNDER_200 -> prod.priceInr <= 200
                else -> true
            }
            val matchesQuery = query.isEmpty() ||
                prod.name.lowercase().contains(query) ||
                prod.menuSection.lowercase().contains(query)
            prod.isAvailable && inTab && matchesFilter && matchesQuery
        }.take(10)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BwrCanvas)
    ) {
        // Preserved Zomato-inspired Sticky Header
        Surface(color = BwrWhite, shadowElevation = 2.dp) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(top = 6.dp)
            ) {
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
                                    text = activeAddress?.let { "Deliver to ${it.label.displayName}  ·  ${it.pinCode}" } ?: "Set delivery location",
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
                                text = activeAddress?.shortLine?.ifBlank { activeAddress.fullAddress }
                                    ?: "Tap to detect GPS or pin your Barua Sagar address",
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

                // Premium Search Bar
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
                        Icon(Icons.Rounded.Search, contentDescription = "Search", tint = BwrRed, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(contentAlignment = Alignment.CenterStart, modifier = Modifier.weight(1f)) {
                            if (homeState.searchQuery.isEmpty()) {
                                Text(
                                    text = "Search dishes or shops",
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
                            IconButton(onClick = { onSearchQueryChange("") }, modifier = Modifier.size(32.dp)) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear search", tint = BwrMuted, modifier = Modifier.size(18.dp))
                            }
                        }
                        IconButton(onClick = { searching = true }, modifier = Modifier.size(40.dp).testTag("advanced_search")) {
                            Icon(Icons.Rounded.Tune, contentDescription = "Search filters", tint = BwrBlack)
                        }
                        Box(modifier = Modifier.height(20.dp).width(1.dp).background(BwrBorder))
                        IconButton(
                            onClick = {
                                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                    putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak dish, sweet, or grocery item")
                                }
                                runCatching { voiceLauncher.launch(intent) }
                                    .onFailure { onVoiceSearchUnavailable("Voice input is unavailable on this device.") }
                            },
                            modifier = Modifier.size(34.dp).testTag("home_voice_search_btn")
                        ) {
                            Icon(Icons.Rounded.Mic, contentDescription = "Voice search", tint = BwrRed, modifier = Modifier.size(20.dp))
                        }
                    }
                }

                // Food & Grocery Tabs
                Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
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

        PullToRefreshBox(
            isRefreshing = homeState.isRefreshing,
            onRefresh = onRefresh,
            modifier = Modifier.weight(1f)
        ) {
            if (homeState.isInitialLoading) {
                ShimmerSkeletonHome()
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(top = 10.dp, bottom = bottomContentPadding + 16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    if (!isOnline) {
                        item(key = "offline_banner") { OfflineNetworkBanner(onRetry = onRefresh) }
                    }

                    if (homeState.catalogError != null) {
                        item(key = "catalog_error") {
                            CoreErrorBanner(
                                message = homeState.catalogError,
                                onRetry = onRefresh,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }
                    }

                    if (!businessHours.isOpenNow) item(key = "hours_banner") {
                        Surface(
                            color = if (businessHours.isOpenNow) VegGreenSoft else BwrRedSoft,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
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
                    }

                    if (homeState.searchQuery.isBlank()) {
                        item(key = "promo_carousel") {
                            PromoBannerCarousel(banners = promoBanners, onBannerClick = onBannerClick)
                        }
                    }

                    // Circular Categories
                    item(key = "circular_categories") {
                        Column {
                            Text(
                                text = if (homeState.selectedServiceTab == ServiceTab.FOOD) "What's on your mind?" else "Grocery & Stationery",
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
                                                modifier = Modifier.fillMaxSize().clip(CircleShape)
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

                    // Filter Chips
                    item(key = "filter_chips") {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(QuickFilter.entries.filter { filter ->
                                when (filter) {
                                    QuickFilter.PURE_VEG -> allStores.any { it.isPureVeg }
                                    QuickFilter.SWEETS -> homeState.selectedServiceTab == ServiceTab.FOOD
                                    QuickFilter.STATIONERY -> allStores.any { it.primaryCategory == StoreCategory.STATIONERY }
                                    else -> true
                                }
                            }, key = { it.name }) { filter ->
                                val selected = homeState.selectedFilter == filter
                                FilterChip(
                                    selected = selected,
                                    onClick = { onFilterSelected(filter) },
                                    label = { Text(filter.label, style = MaterialTheme.typography.labelMedium) },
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

                    if (featuredProducts.isNotEmpty()) {
                        item(key = "featured_products") {
                            Column {
                                Text(
                                    text = if (homeState.searchQuery.isBlank()) "Explore the menu" else "Matching items",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = BwrBlack,
                                    modifier = Modifier.padding(horizontal = 16.dp)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    items(featuredProducts, key = { it.id }) { product ->
                                        LiveProductRecommendationCard(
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

                    item(key = "stores_header") {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
                        ) {
                            Text(
                                text = if (homeState.selectedServiceTab == ServiceTab.FOOD) {
                                    "Restaurants & sweets  ·  ${filteredStores.size}"
                                } else {
                                    "Local shops  ·  ${filteredStores.size}"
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

                    if (filteredStores.isEmpty()) {
                        item(key = "stores_empty") {
                            EmptyStateView(
                                icon = Icons.Rounded.Storefront,
                                title = if (allStores.isEmpty()) "No active stores yet" else "No matching stores",
                                subtitle = if (allStores.isEmpty()) {
                                    "Stores added in BwrCart Admin will appear here live once connected to Supabase."
                                } else {
                                    "Try clearing your filter or search query to view all available Barua Sagar shops."
                                },
                                ctaLabel = "Refresh Catalog",
                                onCtaClick = onRefresh
                            )
                        }
                    } else {
                        items(filteredStores, key = { it.id }) { store ->
                            LiveStoreCard(
                                store = store,
                                menu = menus[store.id].orEmpty(),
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
private fun PromoBannerCarousel(banners: List<PromoBanner>, onBannerClick: (PromoBanner) -> Unit) {
    val pagerState = rememberPagerState(pageCount = { banners.size })
    LaunchedEffect(pagerState) {
        while (true) {
            delay(4500L)
            pagerState.animateScrollToPage((pagerState.currentPage + 1) % banners.size)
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
                modifier = Modifier.fillMaxWidth().height(148.dp)
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Image(
                        painter = painterResource(id = banner.imageRes),
                        contentDescription = banner.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier.fillMaxSize().background(
                            Brush.horizontalGradient(
                                listOf(BwrBlack.copy(alpha = 0.86f), BwrBlack.copy(alpha = 0.50f), Color.Transparent)
                            )
                        )
                    )
                    Column(
                        verticalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxSize().padding(14.dp)
                    ) {
                        Surface(color = BwrRed, shape = RoundedCornerShape(6.dp)) {
                            Text(
                                text = banner.badge,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = BwrWhite,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }
                        Column(modifier = Modifier.fillMaxWidth(0.75f)) {
                            Text(banner.title, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold), color = BwrWhite, maxLines = 2)
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(banner.subtitle, style = MaterialTheme.typography.bodySmall, color = BwrWhite.copy(alpha = 0.88f), maxLines = 2)
                        }
                        Surface(color = BwrWhite, shape = RoundedCornerShape(8.dp)) {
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
private fun LiveProductRecommendationCard(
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
        modifier = Modifier.width(172.dp)
    ) {
        Column {
            Box(modifier = Modifier.fillMaxWidth().height(104.dp)) {
                AsyncImage(
                    model = product.remoteImageUrl ?: product.fallbackImageRes,
                    placeholder = painterResource(id = product.fallbackImageRes),
                    error = painterResource(id = product.fallbackImageRes),
                    contentDescription = product.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                if (product.isVeg != null) Surface(
                    color = BwrWhite.copy(alpha = 0.92f),
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier.align(Alignment.TopStart).padding(7.dp)
                ) {
                    Box(modifier = Modifier.padding(4.dp)) {
                        VegNonVegIndicator(isVeg = product.isVeg, size = 12.dp)
                    }
                }
            }
            Column(modifier = Modifier.padding(10.dp)) {
                Text(product.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = BwrBlack, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(product.storeName, style = MaterialTheme.typography.labelSmall, color = BwrMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("₹${product.priceInr}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold), color = BwrBlack)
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
private fun LiveStoreCard(
    store: Store,
    menu: List<Product>,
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
        modifier = modifier.fillMaxWidth().testTag("store_card_${store.id}")
    ) {
        Column {
            Box(modifier = Modifier.fillMaxWidth().height(166.dp)) {
                AsyncImage(
                    model = store.remoteCoverUrl ?: store.coverImageRes,
                    placeholder = painterResource(id = store.coverImageRes),
                    error = painterResource(id = store.coverImageRes),
                    contentDescription = store.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier.fillMaxSize().background(
                        Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.25f), Color.Transparent, Color.Black.copy(alpha = 0.62f)))
                    )
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.align(Alignment.TopStart).padding(10.dp)
                ) {
                    if (store.isPureVeg) {
                        Surface(color = VegGreen, shape = RoundedCornerShape(6.dp)) {
                            Text("PURE VEG", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold), color = BwrWhite, modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp))
                        }
                    }
                    Surface(
                        color = if (store.isOpen) VegGreen else BwrBlack.copy(alpha = 0.8f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = if (store.isOpen) "OPEN NOW" else "CLOSED",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = BwrWhite,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                }
                menu.minOfOrNull { it.priceInr }?.let { from ->
                    Text("${menu.size} items  ·  From ₹$from", color = BwrWhite,
                        style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold,
                        modifier = Modifier.align(Alignment.BottomStart).padding(14.dp))
                }
                Surface(
                    onClick = onToggleFavorite,
                    shape = CircleShape,
                    color = BwrWhite.copy(alpha = 0.9f),
                    modifier = Modifier.align(Alignment.TopEnd).padding(10.dp).size(34.dp)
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
                            text = store.primaryCategory.title,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (store.serviceTab == ServiceTab.GROCERY) GroceryEmerald else BwrCharcoal,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Storefront, contentDescription = null, tint = BwrMuted, modifier = Modifier.size(13.dp))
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


@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CatalogSearch(
    stores: List<Store>,
    menus: Map<String, List<Product>>,
    favorites: Set<String>,
    initialQuery: String,
    onClose: () -> Unit,
    onOpen: (String) -> Unit
) {
    var query by rememberSaveable { mutableStateOf(initialQuery) }
    var favoritesOnly by rememberSaveable { mutableStateOf(false) }
    var budget by rememberSaveable { mutableStateOf(false) }
    var cheapest by rememberSaveable { mutableStateOf(false) }
    val results = remember(stores, menus, favorites, query, favoritesOnly, budget, cheapest) {
        val q = query.trim()
        stores.mapNotNull { store ->
            if (favoritesOnly && store.id !in favorites) return@mapNotNull null
            val match = listOf(store.name, store.address, store.primaryCategory.title).any { it.contains(q, true) }
            val dishes = menus[store.id].orEmpty().filter { product ->
                product.isAvailable && (!budget || product.priceInr <= 200) &&
                    (match || listOf(product.name, product.description, product.menuSection).any { it.contains(q, true) })
            }
            if (dishes.isEmpty() && (!match || budget)) null else store to dishes.minByOrNull { it.priceInr }
        }.sortedBy { if (cheapest) it.second?.priceInr ?: Int.MAX_VALUE else 0 }
    }
    ModalBottomSheet(onDismissRequest = onClose, containerColor = BwrWhite) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding().imePadding().padding(horizontal = 18.dp)) {
            Text("Find food & groceries", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold, color = BwrBlack)
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(value = query, onValueChange = { query = it },
                placeholder = { Text("Search menus, shops or streets") },
                leadingIcon = { Icon(Icons.Rounded.Search, null, tint = BwrRed) },
                shape = RoundedCornerShape(16.dp), singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("catalog_search_query"))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item { FilterChip(budget, { budget = !budget }, { Text("Up to ₹200") }) }
                item { FilterChip(cheapest, { cheapest = !cheapest }, { Text("Lowest price") }) }
                item { FilterChip(favoritesOnly, { favoritesOnly = !favoritesOnly }, { Text("Favorites") }) }
            }
            Text(if (results.isEmpty()) "No matches. Try another search or clear a filter." else "${results.size} places",
                color = BwrMuted, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(vertical = 8.dp))
            LazyColumn(modifier = Modifier.weight(1f, fill = false), contentPadding = PaddingValues(bottom = 24.dp)) {
                items(results, key = { it.first.id }) { (shop, dish) ->
                    Row(Modifier.fillMaxWidth().clickable { onOpen(shop.id) }.padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        AsyncImage(model = dish?.remoteImageUrl ?: shop.remoteCoverUrl ?: shop.coverImageRes,
                            contentDescription = null, contentScale = ContentScale.Crop,
                            modifier = Modifier.size(60.dp).clip(RoundedCornerShape(12.dp)))
                        Column(Modifier.weight(1f)) {
                            Text(shop.name, color = BwrBlack, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text(dish?.name ?: shop.address, color = BwrMuted, maxLines = 2, overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.bodySmall)
                        }
                        if (dish != null) Text("₹${dish.priceInr}", color = BwrRed, fontWeight = FontWeight.Bold)
                    }
                    HorizontalDivider(color = BwrBorder)
                }
            }
        }
    }
}
