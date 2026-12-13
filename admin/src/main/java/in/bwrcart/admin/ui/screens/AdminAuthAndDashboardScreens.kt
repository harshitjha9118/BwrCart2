package `in`.bwrcart.admin.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeliveryDining
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import `in`.bwrcart.admin.R
import `in`.bwrcart.admin.ui.AdminUiState
import `in`.bwrcart.core.geo.GeoUtils
import `in`.bwrcart.core.ui.BarChartEntry
import `in`.bwrcart.core.ui.CoreBarChartCard
import `in`.bwrcart.core.ui.CoreColors
import `in`.bwrcart.core.ui.CoreErrorBanner
import `in`.bwrcart.core.ui.CoreShimmerCard
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun AdminSplashScreen(onCheckComplete: () -> Unit) {
    val scale = remember { Animatable(0.78f) }
    val alpha = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        launch { scale.animateTo(1f, tween(480, easing = FastOutSlowInEasing)) }
        launch { alpha.animateTo(1f, tween(380)) }
        delay(850L)
        onCheckComplete()
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(CoreColors.RedDark, CoreColors.Ink)))
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.scale(scale.value).alpha(alpha.value).padding(24.dp)
        ) {
            Image(
                painter = painterResource(id = `in`.bwrcart.core.R.drawable.bwrcart_brand),
                contentDescription = "BwrCart Admin",
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(92.dp).clip(RoundedCornerShape(24.dp))
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text("BwrCart Admin", style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.ExtraBold), color = CoreColors.White)
            Spacer(modifier = Modifier.height(4.dp))
            Text("Barua Sagar Business Operations Suite", style = MaterialTheme.typography.bodyMedium, color = CoreColors.White.copy(alpha = 0.85f))
        }
    }
}

@Composable
fun AdminLoginScreen(
    isLoading: Boolean,
    isConfigured: Boolean,
    onSignIn: (String, String) -> Unit,
    onForgotPassword: (String) -> Unit
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var forgotMode by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(22.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Image(
                painter = painterResource(id = `in`.bwrcart.core.R.drawable.bwrcart_brand),
                contentDescription = "BwrCart Admin",
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(56.dp).clip(RoundedCornerShape(16.dp))
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text("BwrCart Admin", style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold))
                Text("Restricted Operations Console • Barua Sagar", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(18.dp),
            shadowElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.padding(18.dp)) {
                Text(
                    text = if (forgotMode) "Reset Admin Password" else "Admin Sign In",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold)
                )
                Text(
                    text = "Only authorized admin accounts in Supabase profiles can access this application. No public signup.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Admin Email") },
                    leadingIcon = { Icon(Icons.Rounded.Email, contentDescription = null) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("admin_email_input")
                )
                if (!forgotMode) {
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("Password") },
                        leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
                        trailingIcon = {
                            IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                Icon(if (passwordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility, contentDescription = "Toggle password")
                            }
                        },
                        visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().testTag("admin_password_input")
                    )
                }
                Button(
                    enabled = !isLoading,
                    onClick = { if (forgotMode) onForgotPassword(email) else onSignIn(email, password) },
                    colors = ButtonDefaults.buttonColors(containerColor = CoreColors.RedDark),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("admin_login_btn")
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(color = CoreColors.White, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                    } else {
                        Text(if (forgotMode) "Send Reset Email" else "Sign In to Admin Suite", style = MaterialTheme.typography.labelLarge)
                    }
                }
                TextButton(onClick = { forgotMode = !forgotMode }, modifier = Modifier.align(Alignment.End)) {
                    Text(if (forgotMode) "Back to Sign In" else "Forgot Password?", color = CoreColors.RedDark)
                }
            }
        }

        if (!isConfigured) {
            Spacer(modifier = Modifier.height(14.dp))
            CoreErrorBanner("Configure SUPABASE_ANON_KEY in Secrets to authenticate against BwrCart Supabase.")
        }
    }
}

@Composable
fun AdminDashboardScreen(
    uiState: AdminUiState,
    isNetworkOnline: Boolean,
    onRefresh: () -> Unit,
    bottomContentPadding: Dp
) {
    var chartWindow by remember { mutableStateOf("WEEK") }
    val now = System.currentTimeMillis()
    val windowMs = when (chartWindow) {
        "DAY" -> 24L * 3600 * 1000
        "WEEK" -> 7L * 24 * 3600 * 1000
        else -> 30L * 24 * 3600 * 1000
    }
    val windowedOrders = remember(uiState.orders, chartWindow) {
        uiState.orders.filter {
            val ts = GeoUtils.parseIsoMillis(it.createdAt) ?: 0L
            (now - ts) <= windowMs && !it.status.equals("cancelled", true)
        }
    }
    val salesChart = remember(windowedOrders, chartWindow) {
        val fmt = SimpleDateFormat(if (chartWindow == "DAY") "HH:00" else "dd/MM", Locale.US)
        windowedOrders
            .groupBy { fmt.format(Date(GeoUtils.parseIsoMillis(it.createdAt) ?: now)) }
            .entries
            .take(7)
            .map { BarChartEntry(it.key, it.value.sumOf { o -> o.totalInr }.toFloat()) }
    }
    val ordersCountChart = remember(windowedOrders, chartWindow) {
        val fmt = SimpleDateFormat(if (chartWindow == "DAY") "HH:00" else "dd/MM", Locale.US)
        windowedOrders
            .groupBy { fmt.format(Date(GeoUtils.parseIsoMillis(it.createdAt) ?: now)) }
            .entries
            .take(7)
            .map { BarChartEntry(it.key, it.value.size.toFloat()) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 2.dp) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, tint = CoreColors.RedDark, modifier = Modifier.size(28.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text("BwrCart Operations", style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold))
                        Text("Barua Sagar, Jhansi • Live Dashboard", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                IconButton(onClick = onRefresh, modifier = Modifier.testTag("admin_dashboard_refresh")) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Refresh dashboard")
                }
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = bottomContentPadding + 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f)
        ) {
            if (!isNetworkOnline) {
                item(key = "net_offline") {
                    CoreErrorBanner("No internet connection. Live operations metrics require network access.", onRetry = onRefresh)
                }
            }
            if (uiState.syncError != null) {
                item(key = "sync_err") {
                    CoreErrorBanner(uiState.syncError, onRetry = onRefresh)
                }
            }

            if (uiState.isLoading) {
                item(key = "shimmer") { CoreShimmerCard(height = 140.dp) }
            }

            item(key = "kpi_row_1") {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    AdminKpiTile("Today's Orders", uiState.todayOrdersCount.toString(), Icons.Rounded.ReceiptLong, CoreColors.Red, Modifier.weight(1f))
                    AdminKpiTile("Today's Sales", "₹${uiState.todaySalesInr}", Icons.Rounded.Payments, CoreColors.Green, Modifier.weight(1f))
                }
            }
            item(key = "kpi_row_2") {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    AdminKpiTile("Active / Pending", "${uiState.activeOrdersCount} / ${uiState.pendingOrdersCount}", Icons.Rounded.HourglassTop, CoreColors.Amber, Modifier.weight(1f))
                    AdminKpiTile("Delivered / Cancelled", "${uiState.deliveredOrders.size} / ${uiState.cancelledOrdersCount}", Icons.Rounded.CheckCircle, CoreColors.Green, Modifier.weight(1f))
                }
            }
            item(key = "kpi_row_3") {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    AdminKpiTile("Online / Offline Riders", "${uiState.onlineRidersCount} / ${uiState.offlineRidersCount}", Icons.Rounded.DeliveryDining, CoreColors.Blue, Modifier.weight(1f))
                    AdminKpiTile("Customers / Shops", "${uiState.customers.size} / ${uiState.shops.size}", Icons.Rounded.Storefront, CoreColors.Ink, Modifier.weight(1f))
                }
            }
            item(key = "kpi_row_4") {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    AdminKpiTile("Delivery Fee Rev", "₹${uiState.totalDeliveryFeeRevenueInr}", Icons.Rounded.AccountBalanceWallet, CoreColors.Green, Modifier.weight(1f))
                    AdminKpiTile("Rider Earnings", "₹${uiState.totalRiderEarningsInr}", Icons.Rounded.Groups, CoreColors.Blue, Modifier.weight(1f))
                }
            }
            item(key = "kpi_row_5") {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    AdminKpiTile("Pending Payouts", "₹${uiState.totalPendingRiderPayoutsInr}", Icons.Rounded.Cancel, CoreColors.Red, Modifier.weight(1f))
                    AdminKpiTile("Outstanding COD", "₹${uiState.totalOutstandingCodInr}", Icons.Rounded.Payments, CoreColors.Amber, Modifier.weight(1f))
                }
            }

            item(key = "chart_period_chips") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("DAY" to "Daily", "WEEK" to "Weekly", "MONTH" to "Monthly").forEach { (k, lbl) ->
                        FilterChip(selected = chartWindow == k, onClick = { chartWindow = k }, label = { Text(lbl) })
                    }
                }
            }

            item(key = "sales_chart") {
                CoreBarChartCard(
                    title = "Sales Revenue",
                    subtitle = "Non-cancelled Barua Sagar order totals (INR)",
                    entries = salesChart,
                    barColor = CoreColors.Red
                )
            }
            item(key = "orders_chart") {
                CoreBarChartCard(
                    title = "Order Volume",
                    subtitle = "Orders placed per period",
                    entries = ordersCountChart,
                    barColor = CoreColors.Green
                )
            }
        }
    }
}

@Composable
private fun AdminKpiTile(
    label: String,
    value: String,
    icon: ImageVector,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.height(6.dp))
            Text(value, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold))
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
