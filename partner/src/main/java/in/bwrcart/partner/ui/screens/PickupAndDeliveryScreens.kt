package `in`.bwrcart.partner.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import `in`.bwrcart.core.model.OrderDto
import `in`.bwrcart.core.ui.CoreColors
import `in`.bwrcart.core.ui.CoreStatusBadge
import `in`.bwrcart.core.ui.OsmMapMarker
import `in`.bwrcart.core.ui.OsmMapView
import `in`.bwrcart.core.ui.OsmPinStyle
import `in`.bwrcart.core.ui.SwipeConfirmSlider

@Composable
fun ActiveDeliveryFlowScreen(
    order: OrderDto?,
    riderLat: Double?,
    riderLng: Double?,
    isAdvancing: Boolean,
    completedOrder: OrderDto?,
    onBack: () -> Unit,
    onAdvanceStatus: (String, String, String) -> Unit,
    onDoneAfterCompletion: () -> Unit
) {
    if (completedOrder != null) {
        DeliveryCompletedSuccessScreen(
            order = completedOrder,
            onBackToDashboard = onDoneAfterCompletion
        )
        return
    }

    if (order == null) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("No active delivery selected.")
                Spacer(modifier = Modifier.height(10.dp))
                Button(onClick = onBack, colors = ButtonDefaults.buttonColors(containerColor = CoreColors.Red)) {
                    Text("Back to Home")
                }
            }
        }
        return
    }

    val isDeliveryStage = order.status.equals("picked_up", ignoreCase = true)
    if (!isDeliveryStage) {
        PickupStageScreen(
            order = order,
            riderLat = riderLat,
            riderLng = riderLng,
            isAdvancing = isAdvancing,
            onBack = onBack,
            onConfirmPickup = { onAdvanceStatus(order.id, "picked_up", "") }
        )
    } else {
        DeliveryStageScreen(
            order = order,
            riderLat = riderLat,
            riderLng = riderLng,
            isAdvancing = isAdvancing,
            onBack = onBack,
            onConfirmDelivered = { onAdvanceStatus(order.id, "delivered", it) }
        )
    }
}

@Composable
private fun PickupStageScreen(
    order: OrderDto,
    riderLat: Double?,
    riderLng: Double?,
    isAdvancing: Boolean,
    onBack: () -> Unit,
    onConfirmPickup: () -> Unit
) {
    val context = LocalContext.current

    val markers = remember(order, riderLat, riderLng) {
        buildList {
            add(
                OsmMapMarker(
                    id = "shop",
                    lat = order.shopLat,
                    lng = order.shopLng,
                    title = order.shopName,
                    snippet = order.shopAddress,
                    style = OsmPinStyle.SHOP
                )
            )
            if (riderLat != null && riderLng != null) {
                add(
                    OsmMapMarker(
                        id = "rider",
                        lat = riderLat,
                        lng = riderLng,
                        title = "You",
                        style = OsmPinStyle.RIDER_LIVE
                    )
                )
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 2.dp) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 8.dp)
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("Pickup from Shop", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold))
                    Text("Order #${order.id.take(10)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                CoreStatusBadge(
                    text = if (hasArrived) "ARRIVED" else "HEAD TO SHOP",
                    background = CoreColors.RedSoft,
                    foreground = CoreColors.Red
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f)
        ) {
            if (order.hasPickup) item(key = "pickup_map") {
                OsmMapView(
                    centerLat = order.shopLat,
                    centerLng = order.shopLng,
                    zoomLevel = 15.5,
                    markers = markers,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                )
            }

            item(key = "shop_info") {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Storefront, contentDescription = null, tint = CoreColors.Red)
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(order.shopName, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold))
                                Text(order.shopAddress.ifBlank { "Barua Sagar" }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = {
                                    val destination = if (order.hasPickup) "${order.shopLat},${order.shopLng}"
                                        else Uri.encode(order.shopName + ", " + order.shopAddress)
                                    val uri = Uri.parse("https://www.google.com/maps/dir/?api=1&destination=$destination")
                                    val intent = Intent(Intent.ACTION_VIEW, uri)
                                    runCatching { context.startActivity(intent) }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = CoreColors.Blue),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Navigation, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Navigate")
                            }
                            if (!order.shopPhone.isNullOrBlank()) {
                                OutlinedButton(
                                    onClick = {
                                        val dial = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${order.shopPhone}"))
                                        runCatching { context.startActivity(dial) }
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Rounded.Call, contentDescription = null, tint = CoreColors.Green, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Call Shop", color = CoreColors.Green)
                                }
                            }
                        }
                    }
                }
            }

            item(key = "pickup_items") {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(14.dp)) {
                        Text("Items to Verify (${order.items.sumOf { it.quantity }})", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                        order.items.forEach { item ->
                            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                Text("${item.quantity} × ${item.name}", style = MaterialTheme.typography.bodyMedium)
                                Text("₹${item.unitPriceInr * item.quantity}", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
                            }
                        }
                        if (order.pickupInstructions.isNotBlank()) {
                            HorizontalDivider()
                            Text("Pickup Notes: ${order.pickupInstructions}", style = MaterialTheme.typography.bodySmall, color = CoreColors.Red)
                        }
                    }
                }
            }
        }

        Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 8.dp) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(16.dp)
            ) {
                SwipeConfirmSlider(
                    label = "Swipe to confirm pickup",
                    trackColor = CoreColors.Green,
                    isLoading = isAdvancing,
                    onConfirmed = onConfirmPickup,
                    testTagName = "swipe_confirm_pickup"
                )
            }
        }
    }
}

@Composable
private fun DeliveryStageScreen(
    order: OrderDto,
    riderLat: Double?,
    riderLng: Double?,
    isAdvancing: Boolean,
    onBack: () -> Unit,
    onConfirmDelivered: (String) -> Unit
) {
    val code = remember(order.id) { androidx.compose.runtime.mutableStateOf("") }
    val context = LocalContext.current

    val markers = remember(order, riderLat, riderLng) {
        buildList {
            add(
                OsmMapMarker(
                    id = "customer",
                    lat = order.deliveryLat,
                    lng = order.deliveryLng,
                    title = order.customerName,
                    snippet = order.deliveryAddress,
                    style = OsmPinStyle.CUSTOMER
                )
            )
            if (riderLat != null && riderLng != null) {
                add(
                    OsmMapMarker(
                        id = "rider",
                        lat = riderLat,
                        lng = riderLng,
                        title = "You",
                        style = OsmPinStyle.RIDER_LIVE
                    )
                )
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 2.dp) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 8.dp)
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("Deliver to Customer", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold))
                    Text("Order #${order.id.take(10)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                CoreStatusBadge("OUT FOR DELIVERY", CoreColors.GreenSoft, CoreColors.Green)
                Spacer(modifier = Modifier.width(8.dp))
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f)
        ) {
            item(key = "delivery_map") {
                OsmMapView(
                    centerLat = order.deliveryLat,
                    centerLng = order.deliveryLng,
                    zoomLevel = 15.5,
                    markers = markers,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                )
            }

            // Prominent COD Cash Collection Card (No OTP required)
            item(key = "cod_collect_card") {
                Surface(
                    color = CoreColors.AmberSoft,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.2.dp, CoreColors.Amber),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Payments, contentDescription = null, tint = CoreColors.Amber, modifier = Modifier.size(28.dp))
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text("COLLECT CASH (COD)", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = CoreColors.Ink)
                                Text("Collect exact cash before handover", style = MaterialTheme.typography.bodySmall, color = CoreColors.Charcoal)
                            }
                        }
                        Text(
                            text = "₹${order.totalInr}",
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = CoreColors.Ink
                        )
                    }
                }
            }

            // Full Customer Details & Address Card
            item(key = "customer_info") {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Person, contentDescription = null, tint = CoreColors.Red)
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(order.customerName, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold))
                                Text("+91 ${order.customerPhone}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        HorizontalDivider()
                        val addressLines = listOfNotNull(
                            order.houseNumber.takeIf { it.isNotBlank() }?.let { "House/Flat: $it" },
                            order.street.takeIf { it.isNotBlank() }?.let { "Street/Area: $it" },
                            order.landmark.takeIf { it.isNotBlank() }?.let { "Landmark: $it" },
                            order.pinCode.takeIf { it.isNotBlank() }?.let { "PIN: $it" }
                        ).ifEmpty { listOf(order.deliveryAddress) }
                        addressLines.forEach { line ->
                            Text(line, style = MaterialTheme.typography.bodyMedium)
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = {
                                    val destination = if (order.hasDrop) "${order.deliveryLat},${order.deliveryLng}"
                                        else Uri.encode(order.deliveryAddress)
                                    val uri = Uri.parse("https://www.google.com/maps/dir/?api=1&destination=$destination")
                                    val intent = Intent(Intent.ACTION_VIEW, uri)
                                    runCatching { context.startActivity(intent) }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = CoreColors.Blue),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Navigation, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Navigate")
                            }
                            Button(
                                onClick = {
                                    val dial = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${order.customerPhone}"))
                                    runCatching { context.startActivity(dial) }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = CoreColors.Green),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Call Customer")
                            }
                        }
                    }
                }
            }
        }


        Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 8.dp) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(16.dp)
            ) {
                androidx.compose.material3.OutlinedTextField(
                    value = code.value,
                    onValueChange = { code.value = it.filter(Char::isDigit).take(6) },
                    label = { Text("Delivery code, if shown to customer") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
                )
                SwipeConfirmSlider(
                    label = "Swipe to Confirm Delivery (₹${order.totalInr} COD)",
                    trackColor = CoreColors.Green,
                    isLoading = isAdvancing,
                    onConfirmed = { onConfirmDelivered(code.value) },
                    testTagName = "swipe_confirm_delivered"
                )
            }
        }
    }
}

@Composable
private fun DeliveryCompletedSuccessScreen(
    order: OrderDto,
    onBackToDashboard: () -> Unit
) {
    val badgeScale = remember { Animatable(0.3f) }
    LaunchedEffect(Unit) {
        badgeScale.animateTo(
            targetValue = 1f,
            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow)
        )
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(CoreColors.Green)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(24.dp)
            .testTag("delivery_completed_screen")
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(104.dp)
                    .scale(badgeScale.value)
                    .clip(CircleShape)
                    .background(CoreColors.White)
            ) {
                Icon(Icons.Rounded.Check, contentDescription = "Delivery Completed", tint = CoreColors.Green, modifier = Modifier.size(56.dp))
            }
            Spacer(modifier = Modifier.height(20.dp))
            Text(
                text = "Delivery Completed!",
                style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.ExtraBold),
                color = CoreColors.White
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Order #${order.id.take(10)} delivered to ${order.customerName}.",
                style = MaterialTheme.typography.bodyMedium,
                color = CoreColors.White.copy(alpha = 0.92f),
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(22.dp))
            Surface(
                color = CoreColors.White.copy(alpha = 0.16f),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(16.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("Rider Earning Credited", color = CoreColors.White.copy(alpha = 0.9f))
                        Text("₹${order.riderEarningInr}", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), color = CoreColors.White)
                    }
                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("COD Cash Collected", color = CoreColors.White.copy(alpha = 0.9f))
                        Text("₹${order.totalInr}", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), color = CoreColors.White)
                    }
                }
            }
            Spacer(modifier = Modifier.height(28.dp))
            Button(
                onClick = onBackToDashboard,
                colors = ButtonDefaults.buttonColors(containerColor = CoreColors.White, contentColor = CoreColors.Green),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("done_after_delivery_btn")
            ) {
                Text("Back to Dispatch Dashboard", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}
