package com.example.ui

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Button
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ui.components.FloatingCartSummaryBar
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CartScreen
import com.example.ui.screens.CheckoutScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LocationAddressScreen
import com.example.ui.screens.OrderTrackingScreen
import com.example.ui.screens.OrdersHistoryScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.StoreDetailScreen
import com.example.ui.theme.BwrBlack
import com.example.ui.theme.BwrMuted
import com.example.ui.theme.BwrRed
import com.example.ui.theme.BwrRedSoft
import com.example.ui.theme.BwrWhite

object Routes {
    const val SPLASH = "splash"
    const val EXPLORE = "explore"
    const val CART = "cart"
    const val ORDERS = "orders"
    const val PROFILE = "profile"
    const val STORE_DETAIL = "store_detail/{storeId}"
    const val LOCATION = "location"
    const val CHECKOUT = "checkout"
    const val ORDER_TRACKING = "order_tracking/{orderId}"
    const val AUTH = "auth"

    fun storeDetail(storeId: String) = "store_detail/$storeId"
    fun orderTracking(orderId: String) = "order_tracking/$orderId"
}

private data class BottomNavTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val mainTabs = listOf(
    BottomNavTab(Routes.EXPLORE, "Explore", Icons.Rounded.Explore, Icons.Outlined.Explore),
    BottomNavTab(Routes.CART, "Cart", Icons.Rounded.ShoppingBag, Icons.Outlined.ShoppingBag),
    BottomNavTab(Routes.ORDERS, "Orders", Icons.Rounded.ReceiptLong, Icons.Outlined.ReceiptLong),
    BottomNavTab(Routes.PROFILE, "Profile", Icons.Rounded.Person, Icons.Outlined.Person)
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BwrCartApp(
    viewModel: BwrCartViewModel,
    initialTrackOrderId: String? = null
) {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    val homeState by viewModel.homeState.collectAsStateWithLifecycle()
    val stores by viewModel.stores.collectAsStateWithLifecycle()
    val products by viewModel.products.collectAsStateWithLifecycle()
    val storefrontConfig by viewModel.storefrontConfig.collectAsStateWithLifecycle()
    val businessHours by viewModel.businessHours.collectAsStateWithLifecycle()
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val cartItems by viewModel.cartItems.collectAsStateWithLifecycle()
    val savedAddresses by viewModel.savedAddresses.collectAsStateWithLifecycle()
    val activeAddressId by viewModel.activeAddressId.collectAsStateWithLifecycle()
    val activeAddress by viewModel.activeAddress.collectAsStateWithLifecycle()
    val orders by viewModel.orders.collectAsStateWithLifecycle()
    val trackedOrder by viewModel.trackedOrder.collectAsStateWithLifecycle()
    val trackedRider by viewModel.trackedRider.collectAsStateWithLifecycle()
    val userSession by viewModel.userSession.collectAsStateWithLifecycle()
    val notificationPrefs by viewModel.notificationPrefs.collectAsStateWithLifecycle()
    val favoriteStoreIds by viewModel.favoriteStoreIds.collectAsStateWithLifecycle()
    val storeSwitchPrompt by viewModel.storeSwitchPrompt.collectAsStateWithLifecycle()
    val isSubmittingOrder by viewModel.isSubmittingOrder.collectAsStateWithLifecycle()
    val authLoading by viewModel.authLoading.collectAsStateWithLifecycle()
    val detectingGps by viewModel.detectingGps.collectAsStateWithLifecycle()

    `in`.bwrcart.core.ui.RequestOrderNotifications(userSession.isLoggedIn)
    val totalCartItems = remember(cartItems) { cartItems.sumOf { it.quantity } }
    val cartSubtotal = remember(cartItems) { cartItems.sumOf { it.lineTotalInr } }

    LaunchedEffect(Unit) {
        viewModel.snackbarMessages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    LaunchedEffect(Unit) {
        viewModel.notificationOrders.collect { id ->
            navController.navigate(Routes.orderTracking(id)) { launchSingleTop = true }
        }
    }
    var locationPromptShown by rememberSaveable { mutableStateOf(false) }
    var showLocationPrompt by rememberSaveable { mutableStateOf(false) }
    val context = androidx.compose.ui.platform.LocalContext.current
    LaunchedEffect(currentRoute, activeAddress, savedAddresses) {
        if (currentRoute == Routes.EXPLORE && activeAddress == null && savedAddresses.isEmpty() && !locationPromptShown) {
            kotlinx.coroutines.delay(700)
            locationPromptShown = true
            if (androidx.core.content.ContextCompat.checkSelfPermission(context, android.Manifest.permission.ACCESS_FINE_LOCATION)
                == android.content.pm.PackageManager.PERMISSION_GRANTED) {
                navController.navigate(Routes.LOCATION)
            } else showLocationPrompt = true
        }
    }
    if (showLocationPrompt && currentRoute == Routes.EXPLORE) {
        ModalBottomSheet(onDismissRequest = { showLocationPrompt = false }, containerColor = BwrWhite) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).navigationBarsPadding()) {
                Text("Where should we deliver?", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = BwrBlack)
                Spacer(Modifier.height(8.dp))
                Text("Enable location to automatically find your delivery address in Barua Sagar.", color = BwrMuted)
                Spacer(Modifier.height(20.dp))
                Button(onClick = { showLocationPrompt = false; navController.navigate(Routes.LOCATION) }, modifier = Modifier.fillMaxWidth()) { Text("Use my current location") }
                TextButton(onClick = { showLocationPrompt = false; navController.navigate(Routes.LOCATION + "?manual=true") }, modifier = Modifier.fillMaxWidth()) { Text("Enter address manually", color = BwrRed) }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
    LaunchedEffect(currentRoute) {
        if (currentRoute == Routes.ORDERS) viewModel.refreshOrders()
    }
    val showBottomBar = currentRoute in setOf(Routes.EXPLORE, Routes.CART, Routes.ORDERS, Routes.PROFILE)

    fun navigateToTab(route: String) {
        navController.navigate(route) {
            popUpTo(Routes.EXPLORE) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        containerColor = BwrWhite,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.navigationBarsPadding()
            )
        },
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(
                    containerColor = BwrWhite,
                    tonalElevation = 6.dp,
                    windowInsets = WindowInsets.navigationBars
                ) {
                    mainTabs.forEach { tab ->
                        val selected = currentRoute == tab.route
                        NavigationBarItem(
                            selected = selected,
                            onClick = { navigateToTab(tab.route) },
                            icon = {
                                if (tab.route == Routes.CART && totalCartItems > 0) {
                                    BadgedBox(
                                        badge = {
                                            Badge(containerColor = BwrRed, contentColor = BwrWhite) {
                                                Text(totalCartItems.toString())
                                            }
                                        }
                                    ) {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    }
                                } else {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                }
                            },
                            label = {
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    )
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = BwrRed,
                                selectedTextColor = BwrRed,
                                indicatorColor = BwrRedSoft,
                                unselectedIconColor = BwrMuted,
                                unselectedTextColor = BwrMuted
                            ),
                            modifier = Modifier.testTag("bottom_tab_${tab.route}")
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize()) {
            NavHost(
                navController = navController,
                startDestination = Routes.SPLASH,
                enterTransition = {
                    slideIntoContainer(
                        towards = AnimatedContentTransitionScope.SlideDirection.Start,
                        animationSpec = tween(240)
                    ) + fadeIn(tween(200))
                },
                exitTransition = {
                    fadeOut(tween(180))
                },
                popEnterTransition = {
                    slideIntoContainer(
                        towards = AnimatedContentTransitionScope.SlideDirection.End,
                        animationSpec = tween(240)
                    ) + fadeIn(tween(200))
                },
                popExitTransition = {
                    fadeOut(tween(180))
                }
            ) {
                composable(Routes.SPLASH) {
                    SplashScreen(
                        onFinished = {
                            navController.navigate(Routes.EXPLORE) {
                                popUpTo(Routes.SPLASH) { inclusive = true }
                            }
                            if (!initialTrackOrderId.isNullOrBlank()) {
                                navController.navigate(Routes.orderTracking(initialTrackOrderId))
                            }
                        }
                    )
                }

                composable(Routes.EXPLORE) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        HomeScreen(
                            homeState = homeState,
                            activeAddress = activeAddress,
                            businessHours = businessHours,
                            isOnline = isOnline,
                            userSession = userSession,
                            promoBanners = viewModel.promoBanners,
                            allStores = stores,
                            allProducts = products,
                            cartItems = cartItems,
                            favoriteStoreIds = favoriteStoreIds,
                            onLocationClick = { navController.navigate(Routes.LOCATION) },
                            onProfileClick = { navigateToTab(Routes.PROFILE) },
                            onServiceTabSelected = viewModel::selectServiceTab,
                            onCategorySelected = viewModel::selectCategory,
                            onBannerClick = viewModel::selectBannerTarget,
                            onFilterSelected = viewModel::selectFilter,
                            onSearchQueryChange = viewModel::updateSearchQuery,
                            onVoiceSearchUnavailable = viewModel::emitMessage,
                            onRefresh = { viewModel.refreshCatalog(initial = false) },
                            onStoreClick = { storeId -> navController.navigate(Routes.storeDetail(storeId)) },
                            onToggleFavorite = viewModel::toggleFavoriteStore,
                            onAddProduct = viewModel::addProductToCart,
                            onUpdateCartQty = viewModel::updateCartQuantity,
                            bottomContentPadding = innerPadding.calculateBottomPadding() + if (totalCartItems > 0) 72.dp else 0.dp
                        )

                        if (totalCartItems > 0) {
                            FloatingCartSummaryBar(
                                itemCount = totalCartItems,
                                subtotalInr = cartSubtotal,
                                storeName = cartItems.firstOrNull()?.storeName ?: "BwrCart",
                                onViewCart = { navigateToTab(Routes.CART) },
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(bottom = innerPadding.calculateBottomPadding())
                            )
                        }
                    }
                }

                composable(
                    route = Routes.STORE_DETAIL,
                    arguments = listOf(navArgument("storeId") { type = NavType.StringType })
                ) { backStackEntry ->
                    val storeId = backStackEntry.arguments?.getString("storeId").orEmpty()
                    val store = stores.firstOrNull { it.id == storeId }
                    if (store != null) {
                        val storeProducts = remember(store.id, products) { viewModel.getProductsForStore(store.id) }
                        StoreDetailScreen(
                            store = store,
                            products = storeProducts,
                            cartItems = cartItems,
                            isFavorite = store.id in favoriteStoreIds,
                            onBack = { navController.popBackStack() },
                            onToggleFavorite = { viewModel.toggleFavoriteStore(store.id) },
                            onAddProduct = viewModel::addProductToCart,
                            onUpdateCartQty = viewModel::updateCartQuantity,
                            onViewCart = { navigateToTab(Routes.CART) }
                        )
                    } else {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                            Text("Store not found or unavailable.", color = BwrMuted)
                        }
                    }
                }

                composable(Routes.LOCATION + "?manual={manual}", arguments = listOf(navArgument("manual") { type = NavType.BoolType; defaultValue = false })) { entry ->
                    LocationAddressScreen(
                        autoDetect = entry.arguments?.getBoolean("manual") != true,
                        savedAddresses = savedAddresses,
                        activeAddressId = activeAddressId,
                        boundaryPolygon = storefrontConfig.boundaryPolygon,
                        detectingGps = detectingGps,
                        onBack = { navController.popBackStack() },
                        onDetectGps = viewModel::detectRealGpsLocation,
                        onReverseGeocodePin = viewModel::reverseGeocodeAndVerifyPin,
                        onSaveAddress = { address ->
                            viewModel.saveAddress(address) {
                                navController.popBackStack()
                            }
                        },
                        onSelectAddress = viewModel::selectAddress,
                        onDeleteAddress = viewModel::deleteAddress
                    )
                }

                composable(Routes.CART) {
                    Box(Modifier.padding(bottom = innerPadding.calculateBottomPadding())) {
                        CartScreen(
                            cartItems = cartItems,
                            dietaryLabels = remember(products) { products.associate { it.id to it.isVeg } },
                            deliveryFeeInr = storefrontConfig.deliveryFeeInr,
                            onUpdateQuantity = viewModel::updateCartQuantity,
                            onRemoveItem = viewModel::removeCartItem,
                            onAddMoreFromStore = { storeId -> navController.navigate(Routes.storeDetail(storeId)) },
                            onBrowseExplore = { navigateToTab(Routes.EXPLORE) },
                            onProceedToCheckout = {
                                navController.navigate(Routes.CHECKOUT) { launchSingleTop = true }
                            },
                            bottomContentPadding = 0.dp
                        )
                    }
                }

                composable(Routes.CHECKOUT) {
                    CheckoutScreen(
                        cartItems = cartItems,
                        activeAddress = activeAddress,
                        userSession = userSession,
                        businessHours = businessHours,
                        storefrontConfig = storefrontConfig,
                        isSubmitting = isSubmittingOrder,
                        onBack = { navController.popBackStack() },
                        onOpenAuth = { navController.navigate(Routes.AUTH) { launchSingleTop = true } },
                        onChangeAddress = { navController.navigate(Routes.LOCATION) },
                        onSubmitOrder = viewModel::submitOrder,
                        onTrackOrder = { orderId ->
                            navController.navigate(Routes.orderTracking(orderId)) {
                                popUpTo(Routes.EXPLORE) { inclusive = false }
                            }
                        },
                        onReturnHome = {
                            navController.navigate(Routes.EXPLORE) {
                                popUpTo(Routes.EXPLORE) { inclusive = true }
                            }
                        }
                    )
                }

                composable(Routes.ORDERS) {
                    OrdersHistoryScreen(
                        orders = orders,
                        isLoggedIn = userSession.isLoggedIn,
                        onRefreshOrders = viewModel::refreshOrders,
                        onOpenAuth = { navController.navigate(Routes.AUTH) { launchSingleTop = true } },
                        onTrackOrder = { orderId -> navController.navigate(Routes.orderTracking(orderId)) },
                        onReorder = { order ->
                            viewModel.reorder(order) {
                                navigateToTab(Routes.CART)
                            }
                        },
                        onBrowseExplore = { navigateToTab(Routes.EXPLORE) },
                        bottomContentPadding = innerPadding.calculateBottomPadding()
                    )
                }

                composable(
                    route = Routes.ORDER_TRACKING,
                    arguments = listOf(navArgument("orderId") { type = NavType.StringType })
                ) { backStackEntry ->
                    val orderId = backStackEntry.arguments?.getString("orderId").orEmpty()
                    androidx.compose.runtime.DisposableEffect(orderId) {
                        onDispose { viewModel.stopTracking(orderId) }
                    }
                    val currentOrder = trackedOrder?.takeIf { it.id == orderId }
                        ?: orders.firstOrNull { it.id == orderId }

                    OrderTrackingScreen(
                        orderId = orderId,
                        order = currentOrder,
                        liveRider = trackedRider.takeIf { trackedOrder?.id == orderId },
                        deliveryCode = viewModel.deliveryCode.collectAsStateWithLifecycle().value.takeIf { trackedOrder?.id == orderId },
                        boundaryPolygon = storefrontConfig.boundaryPolygon,
                        onBack = { navController.popBackStack() },
                        onPollTracking = viewModel::pollTrackedOrderOnce,
                        onCancelOrder = viewModel::cancelOrder,
                        onSubmitReview = viewModel::submitReview,
                        onReorder = { order ->
                            viewModel.reorder(order) {
                                navigateToTab(Routes.CART)
                            }
                        }
                    )
                }

                composable(Routes.PROFILE) {
                    ProfileScreen(
                        userSession = userSession,
                        notificationPrefs = notificationPrefs,
                        savedAddressCount = savedAddresses.size,
                        orderCount = orders.size,
                        onOpenAuth = { navController.navigate(Routes.AUTH) { launchSingleTop = true } },
                        onUpdateProfile = viewModel::updateProfile,
                        onOpenAddresses = { navController.navigate(Routes.LOCATION) },
                        onOpenOrders = { navigateToTab(Routes.ORDERS) },
                        onUpdateNotificationPrefs = viewModel::updateNotificationPrefs,
                        onLogout = { viewModel.logout {} },
                        bottomContentPadding = innerPadding.calculateBottomPadding()
                    )
                }

                composable(Routes.AUTH) {
                    AuthScreen(
                        isLoading = authLoading,
                        isSupabaseConfigured = viewModel.isSupabaseConfigured,
                        onBack = { navController.popBackStack() },
                        onSignIn = { email, password ->
                            viewModel.signIn(email, password) {
                                navController.popBackStack()
                            }
                        },
                        onSignUp = { name, phone, email, password ->
                            viewModel.signUp(name, phone, email, password) {
                                navController.popBackStack()
                            }
                        },
                        onForgotPassword = { email ->
                            viewModel.forgotPassword(email) {}
                        }
                    )
                }
            }
        }
    }

    val switchPrompt = storeSwitchPrompt
    if (switchPrompt != null) {
        AlertDialog(
            onDismissRequest = viewModel::dismissStoreSwitchPrompt,
            title = { Text("Replace cart items?") },
            text = {
                Text(
                    "Your cart currently contains items from ${switchPrompt.currentStoreName}. Clear it and add ${switchPrompt.pendingProduct.name} from ${switchPrompt.pendingProduct.storeName}?"
                )
            },
            confirmButton = {
                TextButton(onClick = viewModel::confirmReplaceCartAndAdd) {
                    Text("Replace Cart", color = BwrRed, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::dismissStoreSwitchPrompt) {
                    Text("Keep Current", color = BwrBlack)
                }
            }
        )
    }
}
