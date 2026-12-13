package `in`.bwrcart.admin.ui

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.DeliveryDining
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.DeliveryDining
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import `in`.bwrcart.admin.ui.screens.AdminBoundaryEditorScreen
import `in`.bwrcart.admin.ui.screens.AdminCatalogScreen
import `in`.bwrcart.admin.ui.screens.AdminCustomersScreen
import `in`.bwrcart.admin.ui.screens.AdminDashboardScreen
import `in`.bwrcart.admin.ui.screens.AdminFinancialReportsScreen
import `in`.bwrcart.admin.ui.screens.AdminLoginScreen
import `in`.bwrcart.admin.ui.screens.AdminMoreHubScreen
import `in`.bwrcart.admin.ui.screens.AdminOrdersScreen
import `in`.bwrcart.admin.ui.screens.AdminReviewsScreen
import `in`.bwrcart.admin.ui.screens.AdminRidersScreen
import `in`.bwrcart.admin.ui.screens.AdminSettingsScreen
import `in`.bwrcart.admin.ui.screens.AdminSettlementScreen
import `in`.bwrcart.admin.ui.screens.AdminSplashScreen
import `in`.bwrcart.core.ui.CoreColors

object AdminRoutes {
    const val SPLASH = "admin_splash"
    const val LOGIN = "admin_login"
    const val DASHBOARD = "admin_dashboard"
    const val ORDERS = "admin_orders"
    const val CATALOG = "admin_catalog"
    const val RIDERS = "admin_riders"
    const val MORE = "admin_more"
    const val CUSTOMERS = "admin_customers"
    const val FINANCE = "admin_finance"
    const val PAYOUTS = "admin_payouts"
    const val COD = "admin_cod"
    const val REVIEWS = "admin_reviews"
    const val BOUNDARY = "admin_boundary"
    const val SETTINGS = "admin_settings"
}

private data class AdminTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val adminTabs = listOf(
    AdminTab(AdminRoutes.DASHBOARD, "Dashboard", Icons.Rounded.Dashboard, Icons.Outlined.Dashboard),
    AdminTab(AdminRoutes.ORDERS, "Orders", Icons.Rounded.ReceiptLong, Icons.Outlined.ReceiptLong),
    AdminTab(AdminRoutes.CATALOG, "Catalog", Icons.Rounded.Storefront, Icons.Outlined.Storefront),
    AdminTab(AdminRoutes.RIDERS, "Riders", Icons.Rounded.DeliveryDining, Icons.Outlined.DeliveryDining),
    AdminTab(AdminRoutes.MORE, "More", Icons.Rounded.MoreHoriz, Icons.Outlined.MoreHoriz)
)

@Composable
fun AdminApp(viewModel: AdminViewModel) {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val isNetworkOnline by viewModel.isOnlineNetwork.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.messages.collect { snackbarHostState.showSnackbar(it) }
    }

    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route
    `in`.bwrcart.core.ui.RequestOrderNotifications(currentRoute == AdminRoutes.DASHBOARD)
    val showBottomBar = currentRoute in setOf(
        AdminRoutes.DASHBOARD, AdminRoutes.ORDERS, AdminRoutes.CATALOG, AdminRoutes.RIDERS, AdminRoutes.MORE
    )

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState, modifier = Modifier.navigationBarsPadding())
        },
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 6.dp,
                    windowInsets = WindowInsets.navigationBars
                ) {
                    adminTabs.forEach { tab ->
                        val selected = currentRoute == tab.route
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                navController.navigate(tab.route) {
                                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(if (selected) tab.selectedIcon else tab.unselectedIcon, contentDescription = tab.label) },
                            label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = CoreColors.RedDark,
                                selectedTextColor = CoreColors.RedDark,
                                indicatorColor = CoreColors.RedSoft
                            ),
                            modifier = Modifier.testTag("admin_tab_${tab.route}")
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(navController = navController, startDestination = AdminRoutes.SPLASH) {
            composable(AdminRoutes.SPLASH) {
                var error by remember { mutableStateOf<String?>(null) }
                val retryMessage = error
                if (retryMessage != null) {
                    AlertDialog(
                        onDismissRequest = {},
                        title = { Text("Couldn’t verify your session") },
                        text = { Text(retryMessage) },
                        confirmButton = { TextButton(onClick = { error = null }) { Text("Retry") } },
                        dismissButton = {
                            TextButton(onClick = { viewModel.signOut { error = null } }) { Text("Sign out") }
                        }
                    )
                } else AdminSplashScreen {
                    viewModel.verifySessionOnLaunch(onRetryNeeded = { error = it }) { valid ->
                        val dest = if (valid) AdminRoutes.DASHBOARD else AdminRoutes.LOGIN
                        navController.navigate(dest) {
                            popUpTo(AdminRoutes.SPLASH) { inclusive = true }
                        }
                    }
                }
            }

            composable(AdminRoutes.LOGIN) {
                AdminLoginScreen(
                    isLoading = uiState.isAuthLoading,
                    isConfigured = viewModel.isConfigured,
                    onSignIn = { email, password ->
                        viewModel.signIn(email, password) {
                            navController.navigate(AdminRoutes.DASHBOARD) {
                                popUpTo(AdminRoutes.LOGIN) { inclusive = true }
                            }
                        }
                    },
                    onForgotPassword = viewModel::forgotPassword
                )
            }

            composable(AdminRoutes.DASHBOARD) {
                AdminDashboardScreen(
                    uiState = uiState,
                    isNetworkOnline = isNetworkOnline,
                    onRefresh = { viewModel.syncNow(false) },
                    bottomContentPadding = innerPadding.calculateBottomPadding()
                )
            }

            composable(AdminRoutes.ORDERS) {
                AdminOrdersScreen(
                    uiState = uiState,
                    onToggleOrderSound = viewModel::toggleNewOrderSound,
                    onAssignRiderFallback = viewModel::assignRiderFallback,
                    onAdvance = viewModel::advanceOrder,
                    onCancelOrder = viewModel::cancelOrderAdmin,
                    bottomContentPadding = innerPadding.calculateBottomPadding()
                )
            }

            composable(AdminRoutes.CATALOG) {
                AdminCatalogScreen(
                    uiState = uiState,
                    onSaveShop = viewModel::saveShop,
                    onToggleShopOpen = viewModel::toggleShopOpen,
                    onSaveProduct = viewModel::saveProduct,
                    onToggleProductStock = viewModel::toggleProductAvailability,
                    onBulkStockUpdate = viewModel::bulkToggleShopStock,
                    bottomContentPadding = innerPadding.calculateBottomPadding()
                )
            }

            composable(AdminRoutes.RIDERS) {
                AdminRidersScreen(
                    uiState = uiState,
                    onRefresh = { viewModel.syncNow(false) },
                    onCreateRider = viewModel::createRider,
                    onUpdateRider = viewModel::updateRiderProfile,
                    onSetRiderActive = viewModel::setRiderActive,
                    onRemoveRiderAccess = viewModel::removeRiderAccess,
                    bottomContentPadding = innerPadding.calculateBottomPadding()
                )
            }

            composable(AdminRoutes.MORE) {
                AdminMoreHubScreen(
                    onOpenCustomers = { navController.navigate(AdminRoutes.CUSTOMERS) },
                    onOpenFinance = { navController.navigate(AdminRoutes.FINANCE) },
                    onOpenPayouts = { navController.navigate(AdminRoutes.PAYOUTS) },
                    onOpenCod = { navController.navigate(AdminRoutes.COD) },
                    onOpenReviews = { navController.navigate(AdminRoutes.REVIEWS) },
                    onOpenBoundary = { navController.navigate(AdminRoutes.BOUNDARY) },
                    onOpenSettings = { navController.navigate(AdminRoutes.SETTINGS) },
                    onSignOut = {
                        viewModel.signOut {
                            navController.navigate(AdminRoutes.LOGIN) {
                                popUpTo(0) { inclusive = true }
                            }
                        }
                    },
                    bottomContentPadding = innerPadding.calculateBottomPadding()
                )
            }

            composable(AdminRoutes.CUSTOMERS) {
                AdminCustomersScreen(uiState = uiState, onBack = { navController.popBackStack() })
            }
            composable(AdminRoutes.FINANCE) {
                AdminFinancialReportsScreen(uiState = uiState, onExportCsv = viewModel::exportFinancialCsv, onBack = { navController.popBackStack() })
            }
            composable(AdminRoutes.PAYOUTS) {
                AdminSettlementScreen(
                    mode = "PAYOUT",
                    uiState = uiState,
                    onRecordPayout = viewModel::settleRiderPayout,
                    onRecordCodDeposit = viewModel::recordCodDeposit,
                    onBack = { navController.popBackStack() }
                )
            }
            composable(AdminRoutes.COD) {
                AdminSettlementScreen(
                    mode = "COD",
                    uiState = uiState,
                    onRecordPayout = viewModel::settleRiderPayout,
                    onRecordCodDeposit = viewModel::recordCodDeposit,
                    onBack = { navController.popBackStack() }
                )
            }
            composable(AdminRoutes.REVIEWS) {
                AdminReviewsScreen(uiState = uiState, onBack = { navController.popBackStack() })
            }
            composable(AdminRoutes.BOUNDARY) {
                AdminBoundaryEditorScreen(
                    initialPolygon = uiState.boundaryPolygon,
                    isBusy = uiState.isBusyAction,
                    onSaveBoundary = viewModel::saveDeliveryBoundary,
                    onBack = { navController.popBackStack() }
                )
            }
            composable(AdminRoutes.SETTINGS) {
                AdminSettingsScreen(
                    settings = uiState.settings,
                    isBusy = uiState.isBusyAction,
                    onSaveSettings = viewModel::saveSettings,
                    onBack = { navController.popBackStack() }
                )
            }
        }
    }
}
