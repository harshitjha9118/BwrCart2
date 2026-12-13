package `in`.bwrcart.partner.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.HeadsetMic
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Policy
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import `in`.bwrcart.core.geo.GeoUtils
import `in`.bwrcart.core.model.AuthSession
import `in`.bwrcart.core.model.OrderDto
import `in`.bwrcart.core.ui.BarChartEntry
import `in`.bwrcart.core.ui.CoreBarChartCard
import `in`.bwrcart.core.ui.CoreColors
import `in`.bwrcart.core.ui.CoreEmptyState
import `in`.bwrcart.core.ui.CoreStatusBadge
import `in`.bwrcart.partner.ui.PartnerUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun PartnerEarningsAndCodScreen(
    uiState: PartnerUiState,
    bottomContentPadding: Dp
) {
    var selectedSection by remember { mutableStateOf("EARNINGS") }
    var periodFilter by remember { mutableStateOf("WEEK") }

    val now = System.currentTimeMillis()
    val windowMs = when (periodFilter) {
        "TODAY" -> 24L * 3600 * 1000
        "WEEK" -> 7L * 24 * 3600 * 1000
        else -> 30L * 24 * 3600 * 1000
    }
    val filteredDelivered = remember(uiState.deliveredOrders, periodFilter) {
        uiState.deliveredOrders.filter {
            val ts = GeoUtils.parseIsoMillis(it.updatedAt ?: it.createdAt) ?: 0L
            (now - ts) <= windowMs
        }
    }

    val chartEntries = remember(filteredDelivered) {
        val fmt = SimpleDateFormat("dd/MM", Locale.US)
        filteredDelivered
            .groupBy { fmt.format(Date(GeoUtils.parseIsoMillis(it.updatedAt ?: it.createdAt) ?: now)) }
            .entries
            .take(7)
            .map { BarChartEntry(it.key, it.value.sumOf { o -> o.riderEarningInr }.toFloat()) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 2.dp) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Text("Earnings & COD Cash", style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold))
                Text("Separate ledgers for rider payouts and collected COD cash", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = selectedSection == "EARNINGS",
                        onClick = { selectedSection = "EARNINGS" },
                        label = { Text("Rider Earnings") }
                    )
                    FilterChip(
                        selected = selectedSection == "COD",
                        onClick = { selectedSection = "COD" },
                        label = { Text("COD Cash Ledger") }
                    )
                }
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = bottomContentPadding + 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f)
        ) {
            if (selectedSection == "EARNINGS") {
                item(key = "earnings_summary") {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(16.dp)) {
                            Text("Rider Payout Summary", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold))
                            LedgerRow("Today's Earnings", "₹${uiState.todayEarningsInr}")
                            LedgerRow("Selected Period Earnings", "₹${filteredDelivered.sumOf { it.riderEarningInr }}")
                            LedgerRow("Total Lifetime Earned (${uiState.deliveredOrders.size} deliveries)", "₹${uiState.totalEarnedInr}")
                            LedgerRow("Paid Settlements", "₹${uiState.totalPaidSettlementsInr}")
                            HorizontalDivider()
                            LedgerRow("Pending Payout Balance", "₹${uiState.pendingPayoutInr}", highlight = true)
                        }
                    }
                }

                item(key = "period_filters") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("TODAY" to "Today", "WEEK" to "7 Days", "MONTH" to "30 Days").forEach { (key, label) ->
                            FilterChip(selected = periodFilter == key, onClick = { periodFilter = key }, label = { Text(label) })
                        }
                    }
                }

                item(key = "earnings_chart") {
                    CoreBarChartCard(
                        title = "Earnings Trend",
                        subtitle = "Actual credited rider earnings (INR)",
                        entries = chartEntries,
                        barColor = CoreColors.Green
                    )
                }

                item(key = "settlements_header") {
                    Text("Settlement History (${uiState.settlements.size})", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                }
                if (uiState.settlements.isEmpty()) {
                    item(key = "no_settlements") {
                        Text("No payouts settled yet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                } else {
                    items(uiState.settlements, key = { it.id }) { s ->
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(12.dp)
                            ) {
                                Column {
                                    Text("Payout Settled", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                    Text(
                                        text = "${GeoUtils.formatLocalTimestamp(s.settledAt)} • Ref: ${s.transactionRef.orEmpty().ifBlank { "Recorded" }}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text("₹${s.amountInr}", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), color = CoreColors.Green)
                            }
                        }
                    }
                }
            } else {
                // Separate COD Cash Management Ledger
                item(key = "cod_summary") {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.2.dp, CoreColors.Amber),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(16.dp)) {
                            Text("COD Cash Ledger (Separate from Earnings)", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold))
                            LedgerRow("Total COD Collected", "₹${uiState.totalCodCollectedInr}")
                            LedgerRow("COD Deposited to Admin", "₹${uiState.totalCodDepositedInr}")
                            HorizontalDivider()
                            LedgerRow("Outstanding COD Cash in Hand", "₹${uiState.outstandingCodCashInr}", highlight = true)
                        }
                    }
                }

                item(key = "cod_deposits_hdr") {
                    Text("Admin COD Deposit History (${uiState.codDeposits.size})", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                }
                if (uiState.codDeposits.isEmpty()) {
                    item(key = "no_cod_deposits") {
                        Text("No COD deposits recorded yet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                } else {
                    items(uiState.codDeposits, key = { it.id }) { dep ->
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(12.dp)
                            ) {
                                Column {
                                    Text("COD Deposit Confirmed", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                    Text("${GeoUtils.formatLocalTimestamp(dep.depositedAt)} • ${dep.transactionRef.orEmpty().ifBlank { "Cash handover" }}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text("₹${dep.amountInr}", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), color = CoreColors.Amber)
                            }
                        }
                    }
                }

                item(key = "cod_orders_hdr") {
                    Text("Per-Order COD Breakdown", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                }
                items(uiState.deliveredOrders.filter { it.paymentMethod.equals("COD", ignoreCase = true) }, key = { "cod_${it.id}" }) { ord ->
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(12.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${ord.shopName} → ${ord.customerName}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                Text("#${ord.id.take(10)} • ${GeoUtils.formatLocalTimestamp(ord.updatedAt ?: ord.createdAt)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text("₹${ord.totalInr}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LedgerRow(label: String, value: String, highlight: Boolean = false) {
    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = if (highlight) MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold) else MaterialTheme.typography.bodyMedium
        )
        Text(
            text = value,
            style = if (highlight) MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold) else MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
            color = if (highlight) CoreColors.Red else MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
fun PartnerOrdersHistoryScreen(
    orders: List<OrderDto>,
    onOpenOrder: (OrderDto) -> Unit,
    bottomContentPadding: Dp
) {
    var filter by remember { mutableStateOf("ALL") }
    var search by remember { mutableStateOf("") }

    val filtered = remember(orders, filter, search) {
        orders.filter { o ->
            val matchesFilter = when (filter) {
                "ACTIVE" -> o.status.lowercase() in setOf("assigned", "arrived_shop", "picked_up")
                "COMPLETED" -> o.status.equals("delivered", ignoreCase = true)
                "CANCELLED" -> o.status.equals("cancelled", ignoreCase = true)
                else -> true
            }
            val q = search.trim()
            val matchesQuery = q.isBlank() ||
                o.id.contains(q, ignoreCase = true) ||
                o.shopName.contains(q, ignoreCase = true) ||
                o.customerName.contains(q, ignoreCase = true)
            matchesFilter && matchesQuery
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 2.dp) {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(16.dp)
            ) {
                Text("Order History", style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold))
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text("Search order ID, shop, or customer") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("ALL" to "All", "ACTIVE" to "Active", "COMPLETED" to "Completed", "CANCELLED" to "Cancelled").forEach { (k, lbl) ->
                        FilterChip(selected = filter == k, onClick = { filter = k }, label = { Text(lbl) })
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.weight(1f).padding(bottom = bottomContentPadding)) {
                CoreEmptyState(
                    icon = Icons.Rounded.History,
                    title = "No matching deliveries",
                    subtitle = "Accepted, delivered, and cancelled Barua Sagar assignments appear here."
                )
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = bottomContentPadding + 20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(filtered, key = { it.id }) { order ->
                    val active = order.status.lowercase() in setOf("assigned", "arrived_shop", "picked_up")
                    Surface(
                        onClick = { if (active) onOpenOrder(order) },
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, if (active) CoreColors.Red else MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(14.dp)) {
                            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                Text("#${order.id.take(10)}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold))
                                CoreStatusBadge(
                                    text = order.status.uppercase(),
                                    background = if (order.status.equals("delivered", true)) CoreColors.GreenSoft else CoreColors.RedSoft,
                                    foreground = if (order.status.equals("delivered", true)) CoreColors.Green else CoreColors.Red
                                )
                            }
                            Text("${order.shopName} → ${order.customerName}", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
                            Text(
                                text = "Earning ₹${order.riderEarningInr} • COD ₹${order.totalInr} • ${GeoUtils.formatLocalTimestamp(order.createdAt)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PartnerProfileScreen(
    session: AuthSession,
    supportPhone: String,
    isDarkMode: Boolean,
    onToggleDarkMode: (Boolean) -> Unit,
    onSignOut: () -> Unit,
    bottomContentPadding: Dp
) {
    val context = LocalContext.current
    var showLogoutDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 2.dp) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(16.dp)
            ) {
                Text("Partner Profile", style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold))
                Text("BwrCart Barua Sagar Delivery Fleet", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = bottomContentPadding + 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f)
        ) {
            item(key = "rider_card") {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(16.dp)) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(54.dp)
                                .clip(CircleShape)
                                .background(CoreColors.Red)
                        ) {
                            Text(session.fullName.firstOrNull()?.uppercase() ?: "R", style = MaterialTheme.typography.headlineSmall, color = CoreColors.White)
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(session.fullName.ifBlank { "BwrCart Rider" }, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold))
                            Text(session.email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (session.phone.isNotBlank()) Text("+91 ${session.phone}", style = MaterialTheme.typography.labelSmall)
                            if (session.vehicleInfo.isNotBlank()) Text("Vehicle: ${session.vehicleInfo}", style = MaterialTheme.typography.labelSmall, color = CoreColors.Green)
                        }
                    }
                }
            }

            item(key = "theme_toggle") {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.DarkMode, contentDescription = null, tint = CoreColors.Red)
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text("Dark Mode", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                Text("Easier visibility during evening Barua Sagar shifts", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Switch(checked = isDarkMode, onCheckedChange = onToggleDarkMode)
                    }
                }
            }

            item(key = "support_card") {
                Surface(
                    onClick = {
                        val dial = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$supportPhone"))
                        runCatching { context.startActivity(dial) }
                    },
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(16.dp)) {
                        Icon(Icons.Rounded.HeadsetMic, contentDescription = null, tint = CoreColors.Green)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Rider Support • $supportPhone", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                            Text("Tap to call Barua Sagar operations desk", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            item(key = "policy_info") {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(16.dp)) {
                        Icon(Icons.Rounded.Policy, contentDescription = null, tint = CoreColors.Red)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text("Privacy & Fleet Compliance", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                            Text("GPS is streamed only while Online or delivering. Going Offline or Logging Out stops foreground tracking immediately.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            item(key = "logout") {
                OutlinedButton(
                    onClick = { showLogoutDialog = true },
                    border = BorderStroke(1.dp, CoreColors.Red),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("partner_logout_btn")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, tint = CoreColors.Red)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Sign Out", color = CoreColors.Red, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }

    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            title = { Text("Sign out from BwrCart Partner?") },
            text = { Text("Live GPS tracking will stop and push notifications on this device will be unregistered.") },
            confirmButton = {
                TextButton(onClick = { showLogoutDialog = false; onSignOut() }) {
                    Text("Sign Out", color = CoreColors.Red, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutDialog = false }) { Text("Cancel") }
            }
        )
    }
}
