package `in`.bwrcart.partner.ui

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.ReceiptLong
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
import `in`.bwrcart.core.ui.CoreColors
import `in`.bwrcart.partner.ui.screens.ActiveDeliveryFlowScreen
import `in`.bwrcart.partner.ui.screens.PartnerEarningsAndCodScreen
import `in`.bwrcart.partner.ui.screens.PartnerHomeScreen
import `in`.bwrcart.partner.ui.screens.PartnerLoginScreen
import `in`.bwrcart.partner.ui.screens.PartnerOrdersHistoryScreen
import `in`.bwrcart.partner.ui.screens.PartnerProfileScreen
import `in`.bwrcart.partner.ui.screens.PartnerSplashScreen

object PartnerRoutes {
    const val SPLASH = "partner_splash"
    const val LOGIN = "partner_login"
    const val HOME = "partner_home"
    const val EARNINGS = "partner_earnings"
    const val ORDERS = "partner_orders"
    const val PROFILE = "partner_profile"
    const val ACTIVE_DELIVERY = "partner_active_delivery"
}

private data class PartnerTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val partnerTabs = listOf(
    PartnerTab(PartnerRoutes.HOME, "Home", Icons.Rounded.Home, Icons.Outlined.Home),
    PartnerTab(PartnerRoutes.EARNINGS, "Earnings", Icons.Rounded.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet),
    PartnerTab(PartnerRoutes.ORDERS, "Orders", Icons.Rounded.ReceiptLong, Icons.Outlined.ReceiptLong),
    PartnerTab(PartnerRoutes.PROFILE, "Profile", Icons.Rounded.Person, Icons.Outlined.Person)
)

@Composable
fun PartnerApp(viewModel: PartnerViewModel) {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    val session by viewModel.session.collectAsStateWithLifecycle()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val isDarkMode by viewModel.isDarkMode.collectAsStateWithLifecycle()
    val isNetworkOnline by viewModel.isOnlineNetwork.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.messages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route
    LaunchedEffect(uiState.incomingOfferPopup?.id, currentRoute) {
        if (uiState.incomingOfferPopup != null && currentRoute in partnerTabs.map { it.route } && currentRoute != PartnerRoutes.HOME) {
            navController.navigate(PartnerRoutes.HOME) {
                popUpTo(PartnerRoutes.HOME)
                launchSingleTop = true
            }
        }
    }
    val showBottomBar = currentRoute in setOf(
        PartnerRoutes.HOME, PartnerRoutes.EARNINGS, PartnerRoutes.ORDERS, PartnerRoutes.PROFILE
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
                    partnerTabs.forEach { tab ->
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
                            icon = {
                                Icon(if (selected) tab.selectedIcon else tab.unselectedIcon, contentDescription = tab.label)
                            },
                            label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = CoreColors.Red,
                                selectedTextColor = CoreColors.Red,
                                indicatorColor = CoreColors.RedSoft
                            ),
                            modifier = Modifier.testTag("partner_tab_${tab.route}")
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(navController = navController, startDestination = PartnerRoutes.SPLASH) {
            composable(PartnerRoutes.SPLASH) {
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
                } else PartnerSplashScreen {
                    viewModel.verifySessionOnLaunch(onRetryNeeded = { error = it }) { valid ->
                        val dest = if (valid) PartnerRoutes.HOME else PartnerRoutes.LOGIN
                        navController.navigate(dest) {
                            popUpTo(PartnerRoutes.SPLASH) { inclusive = true }
                        }
                    }
                }
            }

            composable(PartnerRoutes.LOGIN) {
                PartnerLoginScreen(
                    isLoading = uiState.isAuthLoading,
                    isConfigured = viewModel.isConfigured,
                    onSignIn = { email, password ->
                        viewModel.signIn(email, password) {
                            navController.navigate(PartnerRoutes.HOME) {
                                popUpTo(PartnerRoutes.LOGIN) { inclusive = true }
                            }
                        }
                    },
                    onForgotPassword = viewModel::forgotPassword
                )
            }

            composable(PartnerRoutes.HOME) {
                PartnerHomeScreen(
                    session = session,
                    uiState = uiState,
                    isNetworkOnline = isNetworkOnline,
                    onToggleDuty = viewModel::toggleOnlineDuty,
                    onRefresh = viewModel::syncNow,
                    onOpenActiveOrder = { navController.navigate(PartnerRoutes.ACTIVE_DELIVERY) },
                    onAcceptOffer = { orderId ->
                        viewModel.acceptOrder(orderId) {
                            navController.navigate(PartnerRoutes.ACTIVE_DELIVERY)
                        }
                    },
                    onRejectOffer = viewModel::rejectOrder,
                    bottomContentPadding = innerPadding.calculateBottomPadding()
                )
            }

            composable(PartnerRoutes.EARNINGS) {
                PartnerEarningsAndCodScreen(
                    uiState = uiState,
                    bottomContentPadding = innerPadding.calculateBottomPadding()
                )
            }

            composable(PartnerRoutes.ORDERS) {
                PartnerOrdersHistoryScreen(
                    orders = uiState.myOrders,
                    onOpenOrder = { navController.navigate(PartnerRoutes.ACTIVE_DELIVERY) },
                    bottomContentPadding = innerPadding.calculateBottomPadding()
                )
            }

            composable(PartnerRoutes.PROFILE) {
                PartnerProfileScreen(
                    session = session,
                    supportPhone = uiState.settings.supportPhone,
                    isDarkMode = isDarkMode,
                    onToggleDarkMode = viewModel::setDarkMode,
                    onSignOut = {
                        viewModel.signOut {
                            navController.navigate(PartnerRoutes.LOGIN) {
                                popUpTo(0) { inclusive = true }
                            }
                        }
                    },
                    bottomContentPadding = innerPadding.calculateBottomPadding()
                )
            }

            composable(PartnerRoutes.ACTIVE_DELIVERY) {
                ActiveDeliveryFlowScreen(
                    order = uiState.activeOrder,
                    riderLat = uiState.riderLat,
                    riderLng = uiState.riderLng,
                    isAdvancing = uiState.isAdvancingOrder,
                    completedOrder = uiState.completedDeliveryCelebration,
                    onBack = { navController.popBackStack() },
                    onAdvanceStatus = { id, next, code -> viewModel.advanceActiveOrder(id, next, code) },
                    onDoneAfterCompletion = {
                        viewModel.dismissCompletedCelebration()
                        navController.navigate(PartnerRoutes.HOME) {
                            popUpTo(PartnerRoutes.HOME) { inclusive = true }
                        }
                    }
                )
            }
        }
    }
}
