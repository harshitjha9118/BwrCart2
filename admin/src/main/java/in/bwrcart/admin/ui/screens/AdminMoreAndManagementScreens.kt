package `in`.bwrcart.admin.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import `in`.bwrcart.admin.ui.AdminUiState
import `in`.bwrcart.admin.ui.RiderFinanceSummary
import `in`.bwrcart.core.geo.GeoUtils
import `in`.bwrcart.core.model.AppSettingsDto
import `in`.bwrcart.core.model.BoundaryPointDto
import `in`.bwrcart.core.ui.CoreColors
import `in`.bwrcart.core.ui.OsmMapMarker
import `in`.bwrcart.core.ui.OsmMapView
import `in`.bwrcart.core.ui.OsmPinStyle
import java.io.File

@Composable
fun AdminMoreHubScreen(
    onOpenCustomers: () -> Unit,
    onOpenFinance: () -> Unit,
    onOpenPayouts: () -> Unit,
    onOpenCod: () -> Unit,
    onOpenReviews: () -> Unit,
    onOpenBoundary: () -> Unit,
    onOpenSettings: () -> Unit,
    onSignOut: () -> Unit,
    bottomContentPadding: Dp
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 2.dp) {
            Column(modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(16.dp)) {
                Text("Business Suite", style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold))
                Text("Finance, Settlements, Delivery Polygon, Customers & Settings", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = bottomContentPadding + 20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f)
        ) {
            item { MoreRowCard(Icons.Rounded.Assessment, "Financial Reports & CSV Export", "Gross Delivery Margin, COD & settlement reports", onOpenFinance) }
            item { MoreRowCard(Icons.Rounded.AccountBalanceWallet, "Rider Payouts Settlement", "Pay verified pending rider earnings safely", onOpenPayouts) }
            item { MoreRowCard(Icons.Rounded.Payments, "COD Cash Settlements", "Record rider cash deposits & audit balances", onOpenCod) }
            item { MoreRowCard(Icons.Rounded.Map, "Delivery Area Polygon Editor", "Draw & save Barua Sagar service polygon", onOpenBoundary) }
            item { MoreRowCard(Icons.Rounded.Groups, "Customers Directory", "View customer profiles & order counts", onOpenCustomers) }
            item { MoreRowCard(Icons.Rounded.Star, "Ratings & Reviews", "Inspect customer 5-star ratings & feedback", onOpenReviews) }
            item { MoreRowCard(Icons.Rounded.Settings, "Business Settings", "6 AM–10 PM IST hours, delivery fee, rider earning", onOpenSettings) }
            item {
                OutlinedButton(
                    onClick = onSignOut,
                    border = BorderStroke(1.dp, CoreColors.Red),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, tint = CoreColors.Red)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Sign Out of Admin", color = CoreColors.Red, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun MoreRowCard(icon: ImageVector, title: String, subtitle: String, onClick: () -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(14.dp)) {
            Icon(icon, contentDescription = null, tint = CoreColors.Red, modifier = Modifier.size(24.dp))
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold))
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null)
        }
    }
}

@Composable
private fun SubScreenTopBar(title: String, onBack: () -> Unit) {
    Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 2.dp) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 8.dp, vertical = 8.dp)
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
            }
            Text(title, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold))
        }
    }
}

@Composable
fun AdminFinancialReportsScreen(
    uiState: AdminUiState,
    onExportCsv: () -> File?,
    onBack: () -> Unit
) {
    val context = LocalContext.current

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        SubScreenTopBar("Financial Reports", onBack)
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f).navigationBarsPadding()
        ) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(16.dp)) {
                        Text("Verified Ledger Summary", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold))
                        FinRow("Total Delivered Order Value", "₹${uiState.totalOrderValueInr}")
                        FinRow("Total Delivery Fee Revenue", "₹${uiState.totalDeliveryFeeRevenueInr}")
                        FinRow("Total Rider Earnings", "₹${uiState.totalRiderEarningsInr}")
                        HorizontalDivider()
                        FinRow("Gross Delivery Margin*", "₹${uiState.grossDeliveryMarginInr}", bold = true)
                        Text(
                            text = "*Gross Delivery Margin = Delivery Fees minus Rider Earnings. This is NOT net profit and excludes shop settlements and fixed operating expenses.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        HorizontalDivider()
                        FinRow("Total COD Cash Collected", "₹${uiState.totalCodCollectedInr}")
                        FinRow("Total COD Deposited", "₹${uiState.totalCodDepositedInr}")
                        FinRow("Total Outstanding COD Cash", "₹${uiState.totalOutstandingCodInr}", bold = true)
                        HorizontalDivider()
                        FinRow("Rider Payouts Settled", "₹${uiState.totalRiderPayoutsSettledInr}")
                        FinRow("Pending Rider Payouts", "₹${uiState.totalPendingRiderPayoutsInr}", bold = true)
                    }
                }
            }
            item {
                Button(
                    onClick = {
                        val file = onExportCsv() ?: return@Button
                        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/csv"
                            putExtra(Intent.EXTRA_STREAM, uri)
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        runCatching { context.startActivity(Intent.createChooser(shareIntent, "Export BwrCart CSV Report")) }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CoreColors.Red),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Export Financial Report (CSV)", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun FinRow(label: String, value: String, bold: Boolean = false) {
    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
        Text(label, style = if (bold) MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold) else MaterialTheme.typography.bodyMedium)
        Text(value, style = if (bold) MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold) else MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = if (bold) CoreColors.Red else MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
fun AdminSettlementScreen(
    mode: String, // "PAYOUT" or "COD"
    uiState: AdminUiState,
    onRecordPayout: (RiderFinanceSummary, Int, String) -> Unit,
    onRecordCodDeposit: (RiderFinanceSummary, Int, String) -> Unit,
    onBack: () -> Unit
) {
    var activeRider by remember { mutableStateOf<RiderFinanceSummary?>(null) }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        SubScreenTopBar(if (mode == "PAYOUT") "Rider Payouts" else "COD Cash Settlements", onBack)
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f).navigationBarsPadding()
        ) {
            items(uiState.riderFinanceSummaries, key = { it.profile.id }) { rf ->
                val due = if (mode == "PAYOUT") rf.pendingPayoutInr else rf.outstandingCodInr
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.padding(14.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(rf.profile.fullName, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold))
                            Text(
                                text = if (mode == "PAYOUT") {
                                    "Earned ₹${rf.totalEarnedInr} • Paid ₹${rf.totalPaidOutInr} • Pending ₹${rf.pendingPayoutInr}"
                                } else {
                                    "Collected ₹${rf.totalCodCollectedInr} • Deposited ₹${rf.totalCodDepositedInr} • Due ₹${rf.outstandingCodInr}"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Button(
                            enabled = due > 0 && !uiState.isBusyAction,
                            onClick = { activeRider = rf },
                            colors = ButtonDefaults.buttonColors(containerColor = if (mode == "PAYOUT") CoreColors.Green else CoreColors.Amber),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(if (mode == "PAYOUT") "Settle" else "Record")
                        }
                    }
                }
            }
        }
    }

    val target = activeRider
    if (target != null) {
        val maxAmount = if (mode == "PAYOUT") target.pendingPayoutInr else target.outstandingCodInr
        var amtText by remember(target.profile.id) { mutableStateOf(maxAmount.toString()) }
        var refText by remember(target.profile.id) { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { activeRider = null },
            title = { Text(if (mode == "PAYOUT") "Settle Rider Payout" else "Record COD Cash Deposit") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("${target.profile.fullName} • Max allowed: ₹$maxAmount", style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(
                        value = amtText,
                        onValueChange = { amtText = it.filter(Char::isDigit) },
                        label = { Text("Amount (INR)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = refText,
                        onValueChange = { refText = it },
                        label = { Text("Transaction / Receipt Ref") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val amt = amtText.toIntOrNull() ?: 0
                    if (mode == "PAYOUT") onRecordPayout(target, amt, refText)
                    else onRecordCodDeposit(target, amt, refText)
                    activeRider = null
                }) {
                    Text("Confirm", color = CoreColors.Red, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { activeRider = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
fun AdminBoundaryEditorScreen(
    initialPolygon: List<BoundaryPointDto>,
    isBusy: Boolean,
    onSaveBoundary: (List<BoundaryPointDto>) -> Unit,
    onBack: () -> Unit
) {
    val points = remember(initialPolygon) {
        mutableStateListOf<BoundaryPointDto>().apply { addAll(initialPolygon) }
    }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        SubScreenTopBar("Barua Sagar Delivery Polygon", onBack)
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f).padding(16.dp).navigationBarsPadding()
        ) {
            Text(
                text = "Tap on the OpenStreetMap to add polygon vertices around Barua Sagar (${points.size} vertices). Customer orders outside this polygon are blocked server-side.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OsmMapView(
                centerLat = points.firstOrNull()?.lat ?: GeoUtils.BARUA_SAGAR_LAT,
                centerLng = points.firstOrNull()?.lng ?: GeoUtils.BARUA_SAGAR_LNG,
                zoomLevel = 13.8,
                markers = points.mapIndexed { idx, p ->
                    OsmMapMarker("v_$idx", p.lat, p.lng, "Vertex #${idx + 1}", style = OsmPinStyle.POLYGON_VERTEX)
                },
                polygonPoints = points.toList(),
                onMapTap = { lat, lng -> points.add(BoundaryPointDto(lat, lng)) },
                modifier = Modifier.fillMaxWidth().weight(1f)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    enabled = points.isNotEmpty(),
                    onClick = { if (points.isNotEmpty()) points.removeAt(points.lastIndex) },
                    modifier = Modifier.weight(1f)
                ) { Text("Undo Point") }
                OutlinedButton(
                    enabled = points.isNotEmpty(),
                    onClick = { points.clear() },
                    modifier = Modifier.weight(1f)
                ) { Text("Clear All", color = CoreColors.Red) }
            }
            Button(
                enabled = points.size >= 3 && !isBusy,
                onClick = { onSaveBoundary(points.toList()) },
                colors = ButtonDefaults.buttonColors(containerColor = CoreColors.Red),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Text("Save Delivery Boundary (${points.size} vertices)", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
fun AdminCustomersScreen(uiState: AdminUiState, onBack: () -> Unit) {
    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        SubScreenTopBar("Customers (${uiState.customers.size})", onBack)
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f).navigationBarsPadding()
        ) {
            items(uiState.customers, key = { it.id }) { cust ->
                val count = uiState.orders.count { it.customerId == cust.id }
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(cust.fullName.ifBlank { "Customer" }, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold))
                        Text("${cust.email.orEmpty()} • +91 ${cust.phone.orEmpty()}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("$count orders placed", style = MaterialTheme.typography.labelSmall, color = CoreColors.Red)
                    }
                }
            }
        }
    }
}

@Composable
fun AdminReviewsScreen(uiState: AdminUiState, onBack: () -> Unit) {
    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        SubScreenTopBar("Ratings & Reviews (${uiState.reviews.size})", onBack)
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f).navigationBarsPadding()
        ) {
            items(uiState.reviews, key = { it.id }) { rev ->
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(14.dp)) {
                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Text("Order #${rev.orderId.take(10)}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                            Text("${rev.stars} / 5 Stars", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold), color = CoreColors.Amber)
                        }
                        if (rev.comment.isNotBlank()) Text(rev.comment, style = MaterialTheme.typography.bodySmall)
                        Text(GeoUtils.formatLocalTimestamp(rev.createdAt), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
fun AdminSettingsScreen(
    settings: AppSettingsDto,
    isBusy: Boolean,
    onSaveSettings: (AppSettingsDto) -> Unit,
    onBack: () -> Unit
) {
    var deliveryFee by remember(settings) { mutableStateOf(settings.deliveryFeeInr.toString()) }
    var riderEarning by remember(settings) { mutableStateOf(settings.riderEarningInr.toString()) }
    var openHour by remember(settings) { mutableStateOf(settings.openHourIst.toString()) }
    var closeHour by remember(settings) { mutableStateOf(settings.closeHourIst.toString()) }
    var supportPhone by remember(settings) { mutableStateOf(settings.supportPhone) }
    var requestExpiry by remember(settings) { mutableStateOf(settings.requestExpirySeconds.toString()) }
    var accepting by remember(settings) { mutableStateOf(settings.acceptingOrders) }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        SubScreenTopBar("Business Settings", onBack)
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f).navigationBarsPadding()
        ) {
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        Text("Accepting Customer Orders", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        Text("Toggle Barua Sagar ordering open or paused", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = accepting, onCheckedChange = { accepting = it })
                }
            }
            item { OutlinedTextField(value = deliveryFee, onValueChange = { deliveryFee = it.filter(Char::isDigit) }, label = { Text("Customer Delivery Fee (INR)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth()) }
            item { OutlinedTextField(value = riderEarning, onValueChange = { riderEarning = it.filter(Char::isDigit) }, label = { Text("Rider Earning per Delivery (INR)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth()) }
            item { OutlinedTextField(value = openHour, onValueChange = { openHour = it.filter(Char::isDigit) }, label = { Text("Opening Hour IST (0-23, default 6)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth()) }
            item { OutlinedTextField(value = closeHour, onValueChange = { closeHour = it.filter(Char::isDigit) }, label = { Text("Closing Hour IST (0-23, default 22)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth()) }
            item { OutlinedTextField(value = requestExpiry, onValueChange = { requestExpiry = it.filter(Char::isDigit) }, label = { Text("Rider Dispatch Request Expiry (seconds)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth()) }
            item { OutlinedTextField(value = supportPhone, onValueChange = { supportPhone = it.filter(Char::isDigit).take(12) }, label = { Text("Support Phone (default 9118572113)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), modifier = Modifier.fillMaxWidth()) }
            item {
                Button(
                    enabled = !isBusy,
                    onClick = {
                        onSaveSettings(
                            settings.copy(
                                deliveryFeeInr = deliveryFee.toIntOrNull() ?: settings.deliveryFeeInr,
                                riderEarningInr = riderEarning.toIntOrNull() ?: settings.riderEarningInr,
                                acceptingOrders = accepting,
                                openHourIst = (openHour.toIntOrNull() ?: 6).coerceIn(0, 23),
                                closeHourIst = (closeHour.toIntOrNull() ?: 22).coerceIn(1, 24),
                                supportPhone = supportPhone.ifBlank { "9118572113" },
                                requestExpirySeconds = (requestExpiry.toIntOrNull() ?: 45).coerceIn(15, 120)
                            )
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CoreColors.Red),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) {
                    Text("Save Business Settings", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}
