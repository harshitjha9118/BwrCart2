package com.example.ui.screens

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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeliveryDining
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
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
import com.example.data.model.LiveRiderLocation
import com.example.data.model.Order
import com.example.data.model.OrderStatus
import com.example.ui.components.EmptyStateView
import com.example.ui.theme.BwrBlack
import com.example.ui.theme.BwrBorder
import com.example.ui.theme.BwrCanvas
import com.example.ui.theme.BwrCharcoal
import com.example.ui.theme.BwrMuted
import com.example.ui.theme.BwrRed
import com.example.ui.theme.BwrRedSoft
import com.example.ui.theme.BwrSurfaceSubtle
import com.example.ui.theme.BwrWhite
import com.example.ui.theme.NonVegRed
import com.example.ui.theme.StarAmber
import com.example.ui.theme.VegGreen
import com.example.ui.theme.VegGreenSoft
import `in`.bwrcart.core.model.BoundaryPointDto
import `in`.bwrcart.core.ui.OsmMapMarker
import `in`.bwrcart.core.ui.OsmMapView
import `in`.bwrcart.core.ui.OsmPinStyle
import kotlinx.coroutines.delay

@Composable
fun OrdersHistoryScreen(
    orders: List<Order>,
    isLoggedIn: Boolean,
    onRefreshOrders: () -> Unit,
    onOpenAuth: () -> Unit,
    onTrackOrder: (String) -> Unit,
    onReorder: (Order) -> Unit,
    onBrowseExplore: () -> Unit,
    bottomContentPadding: Dp
) {
    LaunchedEffect(isLoggedIn) {
        if (isLoggedIn) onRefreshOrders()
    }

    val activeOrders = remember(orders) {
        orders.filter { it.status != OrderStatus.DELIVERED && it.status != OrderStatus.CANCELLED }
    }
    val pastOrders = remember(orders) {
        orders.filter { it.status == OrderStatus.DELIVERED || it.status == OrderStatus.CANCELLED }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BwrCanvas)
    ) {
        Surface(color = BwrWhite, shadowElevation = 2.dp) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "My Orders",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = BwrBlack
                    )
                    Text(
                        text = "Live Barua Sagar order status & history",
                        style = MaterialTheme.typography.bodySmall,
                        color = BwrMuted
                    )
                }
                if (isLoggedIn) {
                    IconButton(onClick = onRefreshOrders, modifier = Modifier.testTag("orders_refresh_btn")) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Refresh orders", tint = BwrBlack)
                    }
                }
            }
        }

        if (!isLoggedIn) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .padding(bottom = bottomContentPadding)
            ) {
                EmptyStateView(
                    icon = Icons.Rounded.ReceiptLong,
                    title = "Sign in to view your orders",
                    subtitle = "Your live Barua Sagar deliveries, rider tracking, and past orders sync securely with your account.",
                    ctaLabel = "Login / Sign Up",
                    onCtaClick = onOpenAuth
                )
            }
        } else if (orders.isEmpty()) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .padding(bottom = bottomContentPadding)
            ) {
                EmptyStateView(
                    icon = Icons.Rounded.ReceiptLong,
                    title = "No orders placed yet",
                    subtitle = "Your live deliveries and Barua Sagar order history will appear here once you place an order.",
                    ctaLabel = "Start Exploring",
                    onCtaClick = onBrowseExplore
                )
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 14.dp,
                    bottom = bottomContentPadding + 16.dp
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                if (activeOrders.isNotEmpty()) {
                    item(key = "active_orders_header") {
                        Text(
                            text = "Live Orders (${activeOrders.size})",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = BwrBlack
                        )
                    }
                    items(activeOrders, key = { it.id }) { order ->
                        OrderHistoryCard(
                            order = order,
                            isActive = true,
                            onTrack = { onTrackOrder(order.id) },
                            onReorder = { onReorder(order) }
                        )
                    }
                }

                if (pastOrders.isNotEmpty()) {
                    item(key = "past_orders_header") {
                        Text(
                            text = "Order History (${pastOrders.size})",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = BwrBlack,
                            modifier = Modifier.padding(top = if (activeOrders.isNotEmpty()) 6.dp else 0.dp)
                        )
                    }
                    items(pastOrders, key = { it.id }) { order ->
                        OrderHistoryCard(
                            order = order,
                            isActive = false,
                            onTrack = { onTrackOrder(order.id) },
                            onReorder = { onReorder(order) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OrderHistoryCard(
    order: Order,
    isActive: Boolean,
    onTrack: () -> Unit,
    onReorder: () -> Unit
) {
    val statusBg = when (order.status) {
        OrderStatus.DELIVERED -> VegGreenSoft
        OrderStatus.CANCELLED -> BwrSurfaceSubtle
        else -> BwrRedSoft
    }
    val statusColor = when (order.status) {
        OrderStatus.DELIVERED -> VegGreen
        OrderStatus.CANCELLED -> BwrMuted
        else -> BwrRed
    }

    Surface(
        onClick = onTrack,
        color = BwrWhite,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(if (isActive) 1.4.dp else 1.dp, if (isActive) BwrRed else BwrBorder),
        shadowElevation = if (isActive) 2.dp else 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("order_card_${order.id}")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = order.storeName,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = BwrBlack
                    )
                    Text(
                        text = "${order.id.take(12)}  •  ${order.createdAtLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = BwrMuted
                    )
                }
                Surface(
                    color = statusBg,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = order.status.title,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = statusColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = order.items.joinToString(", ") { "${it.quantity}× ${it.name}" },
                style = MaterialTheme.typography.bodySmall,
                color = BwrCharcoal
            )
            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = BwrBorder)
            Spacer(modifier = Modifier.height(10.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Text(
                        text = "₹${order.totalInr} • COD",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = BwrBlack
                    )
                    if (order.ratingStars != null) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Star,
                                contentDescription = null,
                                tint = StarAmber,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = "Rated ${order.ratingStars}/5",
                                style = MaterialTheme.typography.labelSmall,
                                color = BwrMuted
                            )
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (isActive) {
                        Button(
                            onClick = onTrack,
                            colors = ButtonDefaults.buttonColors(containerColor = BwrRed),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Text("Track Live", style = MaterialTheme.typography.labelMedium)
                        }
                    } else {
                        if (order.status == OrderStatus.DELIVERED && order.ratingStars == null) {
                            OutlinedButton(
                                onClick = onTrack,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, BwrBorder),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Text("Rate", color = BwrBlack, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                        Button(
                            onClick = onReorder,
                            colors = ButtonDefaults.buttonColors(containerColor = BwrRed),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier.testTag("reorder_${order.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Replay,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Reorder", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun OrderTrackingScreen(
    orderId: String,
    order: Order?,
    liveRider: LiveRiderLocation?,
    deliveryCode: String?,
    boundaryPolygon: List<BoundaryPointDto>,
    onBack: () -> Unit,
    onPollTracking: (String) -> Unit,
    onCancelOrder: (String) -> Unit,
    onSubmitReview: (String, Int, String) -> Unit,
    onReorder: (Order) -> Unit
) {
    val context = LocalContext.current
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var showCancelConfirm by remember { mutableStateOf(false) }

    var selectedStars by remember(order?.id) { mutableIntStateOf(order?.ratingStars ?: 5) }
    var reviewComment by remember(order?.id) { mutableStateOf(order?.reviewComment ?: "") }

    // Poll live order status & real rider GPS every 8 seconds while active
    LaunchedEffect(orderId, order?.status) {
        onPollTracking(orderId)
        while (order == null || (order.status != OrderStatus.DELIVERED && order.status != OrderStatus.CANCELLED)) {
            delay(8_000L)
            onPollTracking(orderId)
        }
    }

    LaunchedEffect(order?.id, order?.status) {
        while (order != null && order.canCancel(System.currentTimeMillis())) {
            nowMillis = System.currentTimeMillis()
            delay(1000L)
        }
        nowMillis = System.currentTimeMillis()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BwrCanvas)
    ) {
        Surface(color = BwrWhite, shadowElevation = 2.dp) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 8.dp)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("tracking_back_btn")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = BwrBlack
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = order?.id?.take(14) ?: "Order Tracking",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = BwrBlack
                    )
                    Text(
                        text = order?.storeName ?: "Syncing live order status…",
                        style = MaterialTheme.typography.labelSmall,
                        color = BwrMuted
                    )
                }
                IconButton(
                    onClick = { onPollTracking(orderId) },
                    modifier = Modifier.testTag("tracking_refresh_btn")
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Refresh status", tint = BwrBlack)
                }
            }
        }

        if (order == null) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                Text("Loading live order details from server…", color = BwrMuted)
            }
            return
        }

        val canCancel = order.canCancel(nowMillis)
        val cancelSeconds = order.remainingCancelSeconds(nowMillis)

        // Real OSM map markers: Shop, Customer, and real live rider GPS if available
        val mapMarkers = remember(order, liveRider) {
            buildList {
                add(
                    OsmMapMarker(
                        id = "shop",
                        lat = order.storeLat,
                        lng = order.storeLng,
                        title = order.storeName,
                        snippet = "Pickup shop",
                        style = OsmPinStyle.SHOP
                    )
                )
                add(
                    OsmMapMarker(
                        id = "customer",
                        lat = order.deliveryLat,
                        lng = order.deliveryLng,
                        title = "Delivery Address",
                        snippet = order.addressSummary,
                        style = OsmPinStyle.CUSTOMER
                    )
                )
                if (liveRider?.latitude != null && liveRider.longitude != null &&
                    order.status != OrderStatus.DELIVERED && order.status != OrderStatus.CANCELLED
                ) {
                    add(
                        OsmMapMarker(
                            id = "rider",
                            lat = liveRider.latitude,
                            lng = liveRider.longitude,
                            title = liveRider.riderName.ifBlank { "BwrCart Rider" },
                            snippet = "Live GPS location",
                            style = OsmPinStyle.RIDER_LIVE
                        )
                    )
                }
            }
        }

        val mapCenterLat = liveRider?.latitude ?: order.deliveryLat
        val mapCenterLng = liveRider?.longitude ?: order.deliveryLng

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .weight(1f)
                .navigationBarsPadding()
        ) {
            // Real OpenStreetMap Live Tracking Map
            item(key = "live_rider_map") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                ) {
                    OsmMapView(
                        centerLat = mapCenterLat,
                        centerLng = mapCenterLng,
                        zoomLevel = 15.0,
                        markers = mapMarkers,
                        polygonPoints = boundaryPolygon,
                        modifier = Modifier.fillMaxSize()
                    )
                    Surface(
                        color = BwrBlack.copy(alpha = 0.78f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(10.dp)
                    ) {
                        Text(
                            text = if (liveRider?.latitude != null) {
                                "Live Rider GPS Active"
                            } else {
                                "Waiting for live GPS • OpenStreetMap"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = BwrWhite,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            if (order.status == OrderStatus.PICKED_UP && deliveryCode != null) {
                item(key = "delivery_code") {
                    Surface(color = BwrRedSoft, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp)) {
                            Text("Delivery code  $deliveryCode", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = BwrBlack)
                            Text("Share with your rider only when you receive this order.", color = BwrCharcoal)
                        }
                    }
                }
            }
            // Live Status Timeline Card
            item(key = "status_timeline") {
                Surface(
                    color = BwrWhite,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, BwrBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = if (order.status == OrderStatus.CANCELLED) "Order Cancelled" else "Live Order Status",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = if (order.status == OrderStatus.CANCELLED) NonVegRed else BwrBlack
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        if (order.status == OrderStatus.CANCELLED) {
                            Text(
                                text = "This order has been cancelled. No charges apply.",
                                style = MaterialTheme.typography.bodySmall,
                                color = BwrMuted
                            )
                        } else {
                            val timelineStates = listOf(
                                OrderStatus.PENDING,
                                OrderStatus.ACCEPTED,
                                OrderStatus.READY,
                                OrderStatus.PICKED_UP,
                                OrderStatus.DELIVERED
                            )
                            timelineStates.forEachIndexed { idx, step ->
                                val completed = order.status.stepIndex > step.stepIndex
                                val isCurrent = order.status.stepIndex == step.stepIndex
                                Row(
                                    verticalAlignment = Alignment.Top,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(22.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    when {
                                                        completed -> VegGreen
                                                        isCurrent -> BwrRed
                                                        else -> BwrBorder
                                                    }
                                                )
                                        ) {
                                            if (completed || isCurrent) {
                                                Icon(
                                                    imageVector = Icons.Rounded.CheckCircle,
                                                    contentDescription = null,
                                                    tint = BwrWhite,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                            }
                                        }
                                        if (idx < timelineStates.lastIndex) {
                                            Box(
                                                modifier = Modifier
                                                    .width(2.dp)
                                                    .height(26.dp)
                                                    .background(if (completed) VegGreen else BwrBorder)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.padding(bottom = if (idx < timelineStates.lastIndex) 12.dp else 0.dp)) {
                                        Text(
                                            text = if (isCurrent) order.status.title else step.title,
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontWeight = if (isCurrent || completed) FontWeight.Bold else FontWeight.Medium
                                            ),
                                            color = if (isCurrent) BwrRed else if (completed) BwrBlack else BwrMuted
                                        )
                                        Text(
                                            text = if (isCurrent) order.status.subtitle else step.subtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = BwrMuted
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 60-Second Cancel Window Card
            if (canCancel) {
                item(key = "cancel_window_card") {
                    Surface(
                        color = BwrRedSoft,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, BwrRed.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Need to cancel?",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = BwrBlack
                                )
                                Text(
                                    text = "Free cancellation available for ${cancelSeconds}s",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = BwrRed
                                )
                            }
                            OutlinedButton(
                                onClick = { showCancelConfirm = true },
                                border = BorderStroke(1.dp, BwrRed),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.testTag("cancel_order_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Cancel,
                                    contentDescription = null,
                                    tint = BwrRed,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Cancel (${cancelSeconds}s)", color = BwrRed, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }

            // Delivery Rider Contact Card (Real assigned rider only)
            if (order.status != OrderStatus.CANCELLED) {
                item(key = "rider_card") {
                    val assignedName = liveRider?.riderName?.takeIf { it.isNotBlank() } ?: order.riderName
                    val assignedPhone = liveRider?.riderPhone?.takeIf { it.isNotBlank() } ?: order.riderPhone
                    Surface(
                        color = BwrWhite,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, BwrBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(14.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(CircleShape)
                                    .background(BwrRedSoft)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeliveryDining,
                                    contentDescription = "Delivery rider",
                                    tint = BwrRed,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = assignedName ?: "Finding nearest rider",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = BwrBlack
                                )
                                Text(
                                    text = if (assignedName != null) {
                                        "Assigned BwrCart Delivery Partner"
                                    } else {
                                        "Dispatched automatically to online Barua Sagar riders"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = BwrMuted
                                )
                            }
                            if (!assignedPhone.isNullOrBlank()) {
                                Button(
                                    onClick = {
                                        val dial = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$assignedPhone"))
                                        runCatching { context.startActivity(dial) }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = VegGreen),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                    modifier = Modifier.testTag("call_rider_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Call,
                                        contentDescription = "Call rider",
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text("Call", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }
                }
            }

            // Five-Star Rating & Review Card when Delivered
            if (order.status == OrderStatus.DELIVERED) {
                item(key = "rating_review_card") {
                    Surface(
                        color = BwrWhite,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, StarAmber.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(16.dp)
                        ) {
                            if (order.ratingStars != null) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = VegGreen,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "You rated this order ${order.ratingStars}/5 stars",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = BwrBlack
                                    )
                                }
                                if (!order.reviewComment.isNullOrBlank()) {
                                    Text(
                                        text = "\"${order.reviewComment}\"",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = BwrCharcoal
                                    )
                                }
                            } else {
                                Text(
                                    text = "Rate Your BwrCart Delivery",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = BwrBlack
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    for (star in 1..5) {
                                        IconButton(
                                            onClick = { selectedStars = star },
                                            modifier = Modifier
                                                .size(44.dp)
                                                .testTag("star_$star")
                                        ) {
                                            Icon(
                                                imageVector = if (star <= selectedStars) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                                contentDescription = "$star stars",
                                                tint = StarAmber,
                                                modifier = Modifier.size(32.dp)
                                            )
                                        }
                                    }
                                }
                                OutlinedTextField(
                                    value = reviewComment,
                                    onValueChange = { reviewComment = it },
                                    label = { Text("Share feedback about food or delivery (optional)") },
                                    maxLines = 3,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("review_comment_input")
                                )
                                Button(
                                    onClick = { onSubmitReview(order.id, selectedStars, reviewComment) },
                                    colors = ButtonDefaults.buttonColors(containerColor = BwrRed),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("submit_review_btn")
                                ) {
                                    Text("Submit $selectedStars-Star Review", style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }
                }
            }

            // Order Bill & Reorder Summary
            item(key = "order_details_summary") {
                Surface(
                    color = BwrWhite,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, BwrBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Text(
                            text = "Delivery & Bill Summary",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = BwrBlack
                        )
                        Text(
                            text = "${order.customerName} (${order.customerPhone})\n${order.addressSummary}",
                            style = MaterialTheme.typography.bodySmall,
                            color = BwrCharcoal
                        )
                        HorizontalDivider(color = BwrBorder)
                        order.items.forEach { item ->
                            BillRow(
                                label = "${item.quantity} × ${item.name}",
                                value = "₹${item.unitPriceInr * item.quantity}"
                            )
                        }
                        HorizontalDivider(color = BwrBorder)
                        BillRow(label = "Delivery Charge", value = "₹${order.deliveryChargeInr}")
                        BillRow(label = "Total (${order.paymentMethod})", value = "₹${order.totalInr}")

                        if (order.status == OrderStatus.DELIVERED || order.status == OrderStatus.CANCELLED) {
                            Spacer(modifier = Modifier.height(6.dp))
                            OutlinedButton(
                                onClick = { onReorder(order) },
                                border = BorderStroke(1.dp, BwrRed),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Rounded.Replay, contentDescription = null, tint = BwrRed, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Reorder These Items", color = BwrRed, style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }
        }
    }

    val targetOrder = order
    if (showCancelConfirm && targetOrder != null) {
        AlertDialog(
            onDismissRequest = { showCancelConfirm = false },
            title = { Text("Cancel this order?") },
            text = { Text("You are within the 60-second cancellation window. Are you sure you want to cancel ${targetOrder.id.take(12)}?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showCancelConfirm = false
                        onCancelOrder(targetOrder.id)
                    }
                ) {
                    Text("Yes, Cancel", color = BwrRed, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCancelConfirm = false }) {
                    Text("Keep Order", color = BwrBlack)
                }
            }
        )
    }
}
