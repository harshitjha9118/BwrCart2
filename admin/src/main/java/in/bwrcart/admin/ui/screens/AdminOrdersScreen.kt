package `in`.bwrcart.admin.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import `in`.bwrcart.admin.ui.AdminUiState
import `in`.bwrcart.core.geo.GeoUtils
import `in`.bwrcart.core.model.OrderDto
import `in`.bwrcart.core.model.ProfileDto
import `in`.bwrcart.core.ui.CoreColors
import `in`.bwrcart.core.ui.CoreEmptyState
import `in`.bwrcart.core.ui.CoreStatusBadge
import `in`.bwrcart.core.ui.OsmMapMarker
import `in`.bwrcart.core.ui.OsmMapView
import `in`.bwrcart.core.ui.OsmPinStyle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminOrdersScreen(
    uiState: AdminUiState,
    onToggleOrderSound: (Boolean) -> Unit,
    onAdvance: (String, String) -> Unit,
    onAssignRiderFallback: (String, ProfileDto) -> Unit,
    onCancelOrder: (String) -> Unit,
    bottomContentPadding: Dp
) {
    var statusFilter by remember { mutableStateOf("ALL") }
    var searchQuery by remember { mutableStateOf("") }
    var selectedOrder by remember { mutableStateOf<OrderDto?>(null) }

    val statuses = listOf(
        "ALL" to "All",
        "pending" to "Pending",
        "accepted" to "Accepted",
        "preparing" to "Preparing",
        "ready" to "Ready",
        "assigned" to "Assigned",
        "picked_up" to "Picked Up",
        "delivered" to "Delivered",
        "cancelled" to "Cancelled"
    )

    val filtered = remember(uiState.orders, statusFilter, searchQuery) {
        uiState.orders.filter { o ->
            val matchesStatus = statusFilter == "ALL" || o.status.equals(statusFilter, ignoreCase = true)
            val q = searchQuery.trim()
            val matchesQuery = q.isBlank() ||
                o.id.contains(q, true) ||
                o.customerName.contains(q, true) ||
                o.customerPhone.contains(q, true) ||
                o.shopName.contains(q, true)
            matchesStatus && matchesQuery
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        Text("Live Orders (${filtered.size})", style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold))
                        Text("Orders dispatch automatically to online riders • Manual fallback available", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = { onToggleOrderSound(!uiState.newOrderSoundEnabled) }) {
                        Icon(
                            imageVector = if (uiState.newOrderSoundEnabled) Icons.Rounded.NotificationsActive else Icons.Rounded.NotificationsOff,
                            contentDescription = "Toggle new order chime",
                            tint = if (uiState.newOrderSoundEnabled) CoreColors.Red else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search order ID, customer name, or phone") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("admin_orders_search")
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    statuses.forEach { (key, label) ->
                        FilterChip(selected = statusFilter == key, onClick = { statusFilter = key }, label = { Text(label) })
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.weight(1f).padding(bottom = bottomContentPadding)) {
                CoreEmptyState(
                    icon = Icons.Rounded.ReceiptLong,
                    title = "No orders match this filter",
                    subtitle = "Incoming Barua Sagar customer orders appear here in real time."
                )
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = bottomContentPadding + 20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(filtered, key = { it.id }) { order ->
                    Surface(
                        onClick = { selectedOrder = order },
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth().testTag("admin_order_${order.id}")
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(14.dp)) {
                            Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                Text("#${order.id.take(10)}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold))
                                CoreStatusBadge(
                                    text = order.status.uppercase(),
                                    background = when (order.status.lowercase()) {
                                        "delivered" -> CoreColors.GreenSoft
                                        "cancelled" -> MaterialTheme.colorScheme.surfaceVariant
                                        else -> CoreColors.RedSoft
                                    },
                                    foreground = when (order.status.lowercase()) {
                                        "delivered" -> CoreColors.Green
                                        "cancelled" -> MaterialTheme.colorScheme.onSurfaceVariant
                                        else -> CoreColors.Red
                                    }
                                )
                            }
                            Text("${order.shopName} → ${order.customerName} (${order.customerPhone})", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
                            Text(
                                text = "Total ₹${order.totalInr} COD • Fee ₹${order.deliveryChargeInr} • Rider: ${order.riderName ?: "Unassigned (Auto-Dispatch)"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(GeoUtils.formatLocalTimestamp(order.createdAt), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }

    val activeSheet = uiState.orders.firstOrNull { it.id == selectedOrder?.id }
    if (activeSheet != null) {
        ModalBottomSheet(onDismissRequest = { selectedOrder = null }) {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(horizontal = 18.dp)
                    .padding(bottom = 24.dp)
            ) {
                Text("Order #${activeSheet.id.take(12)}", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold))
                Text("Status: ${activeSheet.status.uppercase()} • ${GeoUtils.formatLocalTimestamp(activeSheet.createdAt)}", style = MaterialTheme.typography.bodySmall, color = CoreColors.Red)

                OsmMapView(
                    centerLat = activeSheet.deliveryLat,
                    centerLng = activeSheet.deliveryLng,
                    zoomLevel = 14.5,
                    markers = listOf(
                        OsmMapMarker("shop", activeSheet.shopLat, activeSheet.shopLng, activeSheet.shopName, "Pickup", OsmPinStyle.SHOP),
                        OsmMapMarker("cust", activeSheet.deliveryLat, activeSheet.deliveryLng, activeSheet.customerName, activeSheet.deliveryAddress, OsmPinStyle.CUSTOMER)
                    ),
                    polygonPoints = uiState.boundaryPolygon,
                    modifier = Modifier.fillMaxWidth().height(170.dp)
                )

                Text("Customer: ${activeSheet.customerName} (+91 ${activeSheet.customerPhone})", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
                Text("Address: ${activeSheet.deliveryAddress}", style = MaterialTheme.typography.bodySmall)
                HorizontalDivider()
                activeSheet.items.forEach { item ->
                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("${item.quantity} × ${item.name}", style = MaterialTheme.typography.bodySmall)
                        Text("₹${item.unitPriceInr * item.quantity}", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold))
                    }
                }
                HorizontalDivider()
                Text("Subtotal ₹${activeSheet.subtotalInr} + Delivery ₹${activeSheet.deliveryChargeInr} = Total ₹${activeSheet.totalInr} COD (Rider Earning ₹${activeSheet.riderEarningInr})", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))

                val next = mapOf("pending" to "accepted", "accepted" to "preparing", "preparing" to "ready")[activeSheet.status]
                if (next != null) {
                    Button(onClick = {
                        onAdvance(activeSheet.id, next)
                        selectedOrder = null
                    }, modifier = Modifier.fillMaxWidth()) { Text("Mark $next") }
                }
                if (activeSheet.status == "ready" && activeSheet.riderId == null) {
                    Text("Assign an available rider", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                    val activeRiders = uiState.riders.filter { rider ->
                        rider.isActive && uiState.riderLive.any {
                            it.riderId == rider.id && it.isOnline && !GeoUtils.isLocationStale(it.updatedAt, 90_000)
                        } && uiState.orders.none { it.riderId == rider.id && (it.inProgress || it.needsResponse) }
                    }
                    if (activeRiders.isEmpty()) {
                        Text("No active riders found.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.horizontalScroll(rememberScrollState())
                        ) {
                            activeRiders.forEach { r ->
                                OutlinedButton(
                                    onClick = {
                                        onAssignRiderFallback(activeSheet.id, r)
                                        selectedOrder = null
                                    },
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text(r.fullName.ifBlank { r.email.orEmpty() })
                                }
                            }
                        }
                    }

                }
                if (activeSheet.status in setOf("pending", "accepted", "preparing", "ready", "assigned")) {
                    Button(
                        onClick = {
                            onCancelOrder(activeSheet.id)
                            selectedOrder = null
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = CoreColors.RedDark),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Cancel Order (Admin Override)")
                    }
                }
            }
        }
    }
}
