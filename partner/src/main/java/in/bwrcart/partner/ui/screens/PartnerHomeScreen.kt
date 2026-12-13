package `in`.bwrcart.partner.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeliveryDining
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import `in`.bwrcart.core.geo.GeoUtils
import `in`.bwrcart.core.model.AuthSession
import `in`.bwrcart.core.model.OrderDto
import `in`.bwrcart.core.ui.CoreColors
import `in`.bwrcart.core.ui.CoreEmptyState
import `in`.bwrcart.core.ui.CoreErrorBanner
import `in`.bwrcart.core.ui.CoreShimmerCard
import `in`.bwrcart.core.ui.CoreStatusBadge
import `in`.bwrcart.partner.ui.PartnerUiState
import java.util.Locale

@Composable
fun PartnerHomeScreen(
    session: AuthSession,
    uiState: PartnerUiState,
    isNetworkOnline: Boolean,
    onToggleDuty: (Boolean) -> Unit,
    onRefresh: () -> Unit,
    onOpenActiveOrder: (OrderDto) -> Unit,
    onAcceptOffer: (String) -> Unit,
    onRejectOffer: (String) -> Unit,
    bottomContentPadding: Dp
) {
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { granted ->
        val hasLoc = granted[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            granted[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (hasLoc) {
            onToggleDuty(true)
        }
    }

    val formatDuration: (Long) -> String = { totalSec ->
        val h = totalSec / 3600
        val m = (totalSec % 3600) / 60
        String.format(Locale.US, "%dh %02dm", h, m)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            // Top Rider Identity & Online Switch Header
            Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 3.dp) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(CoreColors.RedSoft)
                            ) {
                                if (!session.avatarUrl.isNullOrBlank()) {
                                    AsyncImage(
                                        model = session.avatarUrl,
                                        contentDescription = session.fullName,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Text(
                                        text = session.fullName.firstOrNull()?.uppercase() ?: "R",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = CoreColors.Red
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = session.fullName.ifBlank { "BwrCart Rider" },
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Rounded.GpsFixed,
                                        contentDescription = null,
                                        tint = if (uiState.isOnlineDuty) CoreColors.Green else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = uiState.gpsStatusText,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        IconButton(onClick = onRefresh, modifier = Modifier.testTag("partner_refresh_btn")) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Refresh dispatch")
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Large Zomato-Partner style Go Online / Offline Toggle Card
                    Surface(
                        color = if (uiState.isOnlineDuty) CoreColors.Green else CoreColors.Ink,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (uiState.isOnlineDuty) "YOU ARE ONLINE" else "YOU ARE OFFLINE",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = CoreColors.White
                                )
                                Text(
                                    text = if (uiState.isOnlineDuty) {
                                        "Live GPS active • Receiving Barua Sagar orders automatically"
                                    } else {
                                        "Go online to start receiving real-time customer deliveries"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CoreColors.White.copy(alpha = 0.85f)
                                )
                            }
                            Switch(
                                checked = uiState.isOnlineDuty,
                                onCheckedChange = { wantOnline ->
                                    if (wantOnline) {
                                        val perms = buildList {
                                            add(Manifest.permission.ACCESS_FINE_LOCATION)
                                            add(Manifest.permission.ACCESS_COARSE_LOCATION)
                                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                                add(Manifest.permission.POST_NOTIFICATIONS)
                                            }
                                        }.toTypedArray()
                                        permissionLauncher.launch(perms)
                                    } else {
                                        onToggleDuty(false)
                                    }
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = CoreColors.Green,
                                    checkedTrackColor = CoreColors.White,
                                    uncheckedThumbColor = CoreColors.White,
                                    uncheckedTrackColor = CoreColors.Red
                                ),
                                modifier = Modifier.testTag("partner_online_switch")
                            )
                        }
                    }
                }
            }

            LazyColumn(
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 14.dp,
                    bottom = bottomContentPadding + 20.dp
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                if (!isNetworkOnline) {
                    item(key = "offline_net") {
                        CoreErrorBanner(
                            message = "No internet connection. Reconnect to receive live delivery dispatches.",
                            onRetry = onRefresh
                        )
                    }
                }
                if (uiState.syncError != null) {
                    item(key = "sync_err") {
                        CoreErrorBanner(message = uiState.syncError, onRetry = onRefresh)
                    }
                }

                // Active Delivery Jump Banner
                val active = uiState.activeOrder
                if (active != null) {
                    item(key = "active_order_banner") {
                        Surface(
                            onClick = { onOpenActiveOrder(active) },
                            color = CoreColors.Red,
                            shape = RoundedCornerShape(16.dp),
                            shadowElevation = 4.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("active_delivery_card")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(16.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(CoreColors.White.copy(alpha = 0.2f))
                                ) {
                                    Icon(Icons.Rounded.DeliveryDining, contentDescription = null, tint = CoreColors.White)
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "ACTIVE DELIVERY • ${active.status.uppercase()}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = CoreColors.White.copy(alpha = 0.9f)
                                    )
                                    Text(
                                        text = active.shopName,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                        color = CoreColors.White
                                    )
                                    Text(
                                        text = "Deliver to ${active.customerName} • COD ₹${active.totalInr}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = CoreColors.White.copy(alpha = 0.9f)
                                    )
                                }
                                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "Open active delivery", tint = CoreColors.White)
                            }
                        }
                    }
                }

                // Daily Performance 2x2 KPI Grid
                item(key = "kpi_grid") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            PartnerKpiCard(
                                title = "Today's Earnings",
                                value = "₹${uiState.todayEarningsInr}",
                                icon = Icons.Rounded.AccountBalanceWallet,
                                tint = CoreColors.Green,
                                modifier = Modifier.weight(1f)
                            )
                            PartnerKpiCard(
                                title = "Deliveries Today",
                                value = uiState.todayDeliveredCount.toString(),
                                icon = Icons.Rounded.CheckCircle,
                                tint = CoreColors.Red,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            PartnerKpiCard(
                                title = "Online Duration",
                                value = formatDuration(uiState.onlineDurationSeconds),
                                icon = Icons.Rounded.Timer,
                                tint = CoreColors.Blue,
                                modifier = Modifier.weight(1f)
                            )
                            PartnerKpiCard(
                                title = "Pending COD Cash",
                                value = "₹${uiState.outstandingCodCashInr}",
                                icon = Icons.Rounded.Payments,
                                tint = CoreColors.Amber,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // Available Delivery Requests Section
                item(key = "offers_title") {
                    Text(
                        text = "Available Delivery Requests (${uiState.availableOffers.size})",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
                    )
                }

                if (uiState.isLoading) {
                    item(key = "loading_shimmer") {
                        CoreShimmerCard(height = 130.dp)
                    }
                } else if (!uiState.isOnlineDuty) {
                    item(key = "offline_empty") {
                        CoreEmptyState(
                            icon = Icons.Rounded.DeliveryDining,
                            title = "Go Online to Receive Orders",
                            subtitle = "Toggle the online switch above to share live GPS and accept real-time Barua Sagar orders."
                        )
                    }
                } else if (uiState.availableOffers.isEmpty()) {
                    item(key = "no_offers_empty") {
                        CoreEmptyState(
                            icon = Icons.Rounded.NotificationsActive,
                            title = "Waiting for new orders",
                            subtitle = "New Barua Sagar customer orders dispatch directly to online riders with instant bell alerts."
                        )
                    }
                } else {
                    items(uiState.availableOffers, key = { it.id }) { offer ->
                        AvailableOfferCard(
                            order = offer,
                            riderLat = uiState.riderLat,
                            riderLng = uiState.riderLng,
                            isBusy = uiState.isRespondingOffer,
                            onAccept = { onAcceptOffer(offer.id) },
                            onReject = { onRejectOffer(offer.id) }
                        )
                    }
                }
            }
        }

        // Loud Full-Screen Incoming Delivery Request Popup
        val popupOffer = uiState.incomingOfferPopup
        if (popupOffer != null && uiState.activeOrder == null) {
            IncomingOrderPopupOverlay(
                order = popupOffer,
                countdownSec = uiState.incomingCountdownSec,
                riderLat = uiState.riderLat,
                riderLng = uiState.riderLng,
                isBusy = uiState.isRespondingOffer,
                onAccept = { onAcceptOffer(popupOffer.id) },
                onReject = { onRejectOffer(popupOffer.id) }
            )
        }
    }
}

@Composable
private fun PartnerKpiCard(
    title: String,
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
            Spacer(modifier = Modifier.height(8.dp))
            Text(value, style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold))
            Text(title, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun AvailableOfferCard(
    order: OrderDto,
    riderLat: Double?,
    riderLng: Double?,
    isBusy: Boolean,
    onAccept: () -> Unit,
    onReject: () -> Unit
) {
    val pickupDist = if (riderLat != null && riderLng != null) {
        GeoUtils.formatStraightLineDistance(riderLat, riderLng, order.shopLat, order.shopLng)
    } else "GPS pending"
    val dropDist = GeoUtils.formatStraightLineDistance(order.shopLat, order.shopLng, order.deliveryLat, order.deliveryLng)

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(14.dp)) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Order #${order.id.take(8)}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold))
                CoreStatusBadge("Earn ₹${order.riderEarningInr}", CoreColors.GreenSoft, CoreColors.Green)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Storefront, contentDescription = null, tint = CoreColors.Red, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "${order.shopName} • $pickupDist",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold)
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = CoreColors.Green, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (order.hasDrop) "${order.deliveryAddress} • $dropDist" else "Delivery details after acceptance",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = "Collect ₹${order.totalInr} on delivery",
                style = MaterialTheme.typography.labelMedium,
                color = CoreColors.Amber
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    enabled = !isBusy,
                    onClick = onReject,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Reject", color = CoreColors.Red)
                }
                Button(
                    enabled = !isBusy,
                    onClick = onAccept,
                    colors = ButtonDefaults.buttonColors(containerColor = CoreColors.Green),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1.4f)
                ) {
                    Text("Accept Order")
                }
            }
        }
    }
}

@Composable
private fun IncomingOrderPopupOverlay(
    order: OrderDto,
    countdownSec: Int,
    riderLat: Double?,
    riderLng: Double?,
    isBusy: Boolean,
    onAccept: () -> Unit,
    onReject: () -> Unit
) {
    val pickupDist = if (riderLat != null && riderLng != null) {
        GeoUtils.formatStraightLineDistance(riderLat, riderLng, order.shopLat, order.shopLng)
    } else "Acquiring GPS"
    val dropDist = GeoUtils.formatStraightLineDistance(order.shopLat, order.shopLng, order.deliveryLat, order.deliveryLng)

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.72f))
            .padding(18.dp)
            .testTag("incoming_order_popup")
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(22.dp),
            shadowElevation = 12.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.verticalScroll(rememberScrollState()).padding(18.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = CoreColors.Red)
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(if (order.needsResponse) "ASSIGNED TO YOU" else "NEW DELIVERY", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), color = CoreColors.Red)
                            Text("Order #${order.id.take(10)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Surface(color = CoreColors.Red, shape = CircleShape) {
                        Text(
                            text = "${countdownSec}s",
                            style = MaterialTheme.typography.labelLarge,
                            color = CoreColors.White,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }

                // Earnings & COD Strip
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Surface(color = CoreColors.GreenSoft, shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f)) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text("RIDER EARNING", style = MaterialTheme.typography.labelSmall, color = CoreColors.Green)
                            Text("₹${order.riderEarningInr}", style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold), color = CoreColors.Green)
                        }
                    }
                    Surface(color = CoreColors.AmberSoft, shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f)) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text("COD TO COLLECT", style = MaterialTheme.typography.labelSmall, color = CoreColors.Amber)
                            Text("₹${order.totalInr}", style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold), color = CoreColors.Ink)
                        }
                    }
                }

                // Pickup & Drop Details
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(12.dp)) {
                        Column {
                            Text(if (order.hasPickup) "PICKUP • $pickupDist" else "PICKUP", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = CoreColors.Red)
                            Text(order.shopName, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold))
                            Text(order.shopAddress.ifBlank { "Barua Sagar" }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Column {
                            Text(if (order.hasDrop) "DELIVERY • $dropDist" else "DELIVERY", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = CoreColors.Green)
                            Text(order.customerName.ifBlank { "Details after acceptance" }, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold))
                            Text(order.deliveryAddress.ifBlank { "${order.houseNumber} ${order.street}" }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        enabled = !isBusy,
                        onClick = onReject,
                        border = BorderStroke(1.2.dp, CoreColors.Red),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("popup_reject_btn")
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = null, tint = CoreColors.Red, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Reject", color = CoreColors.Red, style = MaterialTheme.typography.labelLarge)
                    }
                    Button(
                        enabled = !isBusy,
                        onClick = onAccept,
                        colors = ButtonDefaults.buttonColors(containerColor = CoreColors.Green),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1.6f)
                            .height(50.dp)
                            .testTag("popup_accept_btn")
                    ) {
                        Text("Accept Delivery", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}
