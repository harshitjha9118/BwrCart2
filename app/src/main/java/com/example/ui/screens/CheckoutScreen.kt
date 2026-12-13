package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Login
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.RadioButtonChecked
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.model.BusinessHoursStatus
import com.example.data.model.CartItem
import com.example.data.model.Order
import com.example.data.model.SavedAddress
import com.example.data.model.StorefrontConfig
import com.example.data.model.UserSession
import com.example.ui.theme.BwrBlack
import com.example.ui.theme.BwrBorder
import com.example.ui.theme.BwrCanvas
import com.example.ui.theme.BwrCharcoal
import com.example.ui.theme.BwrMuted
import com.example.ui.theme.BwrRed
import com.example.ui.theme.BwrRedSoft
import com.example.ui.theme.BwrWhite
import com.example.ui.theme.NonVegRed
import com.example.ui.theme.StarAmber
import com.example.ui.theme.VegGreen
import com.example.ui.theme.VegGreenSoft
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.launch

@Composable
fun CheckoutScreen(
    cartItems: List<CartItem>,
    activeAddress: SavedAddress?,
    userSession: UserSession,
    businessHours: BusinessHoursStatus,
    storefrontConfig: StorefrontConfig,
    isSubmitting: Boolean,
    onBack: () -> Unit,
    onOpenAuth: () -> Unit,
    onChangeAddress: () -> Unit,
    onSubmitOrder: (SavedAddress, String, String, (Order) -> Unit) -> Unit,
    onTrackOrder: (String) -> Unit,
    onReturnHome: () -> Unit
) {
    var customerName by rememberSaveable(userSession.fullName) {
        mutableStateOf(userSession.fullName.ifBlank { "" })
    }
    var customerPhone by rememberSaveable(userSession.phone) {
        mutableStateOf(userSession.phone.ifBlank { "" })
    }
    var validationError by remember { mutableStateOf<String?>(null) }
    var confirmedOrder by remember { mutableStateOf<Order?>(null) }

    val subtotal = cartItems.sumOf { it.lineTotalInr }
    val deliveryCharge = if (cartItems.isNotEmpty()) storefrontConfig.deliveryFeeInr else 0
    val finalTotal = subtotal + deliveryCharge

    if (confirmedOrder != null) {
        OrderConfirmationView(
            order = confirmedOrder!!,
            onTrackLiveOrder = { onTrackOrder(confirmedOrder!!.id) },
            onBackToHome = onReturnHome
        )
        return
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
                    modifier = Modifier.testTag("checkout_back_btn")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back to cart",
                        tint = BwrBlack
                    )
                }
                Column {
                    Text(
                        text = "Checkout",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = BwrBlack
                    )
                    Text(
                        text = "Cash on Delivery • Barua Sagar, Jhansi",
                        style = MaterialTheme.typography.labelSmall,
                        color = BwrMuted
                    )
                }
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.weight(1f)
        ) {
            // Login requirement banner if signed out
            if (!userSession.isLoggedIn) {
                item(key = "checkout_login_required") {
                    Surface(
                        color = BwrRedSoft,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, BwrRed.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.padding(14.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Sign in required",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = BwrBlack
                                )
                                Text(
                                    text = "Sign in to your BwrCart account to place and track your live Barua Sagar order.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = BwrCharcoal
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Button(
                                onClick = onOpenAuth,
                                colors = ButtonDefaults.buttonColors(containerColor = BwrRed),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.testTag("checkout_signin_btn")
                            ) {
                                Icon(Icons.Rounded.Login, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Sign In", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }

            // Business Hours & Storefront Availability Notice
            item(key = "checkout_hours") {
                val canOrderNow = businessHours.isOpenNow && storefrontConfig.acceptingOrders
                Surface(
                    color = if (canOrderNow) VegGreenSoft else BwrRedSoft,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AccessTime,
                            contentDescription = null,
                            tint = if (canOrderNow) VegGreen else BwrRed,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = when {
                                !storefrontConfig.acceptingOrders -> "BwrCart is temporarily paused by store operations."
                                businessHours.isOpenNow -> "Barua Sagar delivery active • Service hours ${storefrontConfig.openHourIst}:00 AM – ${storefrontConfig.closeHourIst - 12}:00 PM IST"
                                else -> "Currently outside service hours (${businessHours.currentIstFormatted}). Live delivery runs ${storefrontConfig.openHourIst}:00 AM – ${storefrontConfig.closeHourIst - 12}:00 PM IST."
                            },
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = if (canOrderNow) VegGreen else BwrRed
                        )
                    }
                }
            }

            // Delivery Address Selection Card
            item(key = "checkout_address") {
                Surface(
                    color = BwrWhite,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, BwrBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.LocationOn,
                                    contentDescription = null,
                                    tint = BwrRed,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Delivery Address",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = BwrBlack
                                )
                            }
                            TextButton(
                                onClick = onChangeAddress,
                                modifier = Modifier.testTag("checkout_change_address_btn")
                            ) {
                                Text(
                                    text = if (activeAddress == null) "Select" else "Change",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = BwrRed
                                )
                            }
                        }

                        if (activeAddress == null) {
                            Text(
                                text = "No delivery address selected. Tap Select to pick your verified Barua Sagar location.",
                                style = MaterialTheme.typography.bodySmall,
                                color = NonVegRed
                            )
                        } else {
                            Text(
                                text = activeAddress.label.displayName,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = BwrBlack
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = activeAddress.fullAddress,
                                style = MaterialTheme.typography.bodySmall,
                                color = BwrCharcoal
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = if (activeAddress.isWithinBoundary) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                                    contentDescription = null,
                                    tint = if (activeAddress.isWithinBoundary) VegGreen else NonVegRed,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = if (activeAddress.isWithinBoundary) "Barua Sagar boundary verified" else "Outside Barua Sagar delivery boundary",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (activeAddress.isWithinBoundary) VegGreen else NonVegRed
                                )
                            }
                        }
                    }
                }
            }

            // Customer Contact Details
            item(key = "checkout_contact") {
                Surface(
                    color = BwrWhite,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, BwrBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(14.dp)
                    ) {
                        Text(
                            text = "Receiver Details",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = BwrBlack
                        )
                        OutlinedTextField(
                            value = customerName,
                            onValueChange = { customerName = it; validationError = null },
                            label = { Text("Customer Full Name *") },
                            leadingIcon = {
                                Icon(Icons.Rounded.Person, contentDescription = null, tint = BwrMuted)
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("checkout_name_input")
                        )
                        OutlinedTextField(
                            value = customerPhone,
                            onValueChange = { input ->
                                customerPhone = input.filter { it.isDigit() }.take(10)
                                validationError = null
                            },
                            label = { Text("10-Digit Mobile Number *") },
                            prefix = { Text("+91 ") },
                            leadingIcon = {
                                Icon(Icons.Rounded.Phone, contentDescription = null, tint = BwrMuted)
                            },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("checkout_phone_input")
                        )
                    }
                }
            }

            // Payment Method (Strictly Cash on Delivery only)
            item(key = "checkout_payment") {
                Surface(
                    color = BwrWhite,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.4.dp, VegGreen),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(14.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(VegGreenSoft)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Payments,
                                contentDescription = "Cash on Delivery",
                                tint = VegGreen,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Cash on Delivery (COD)",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = BwrBlack
                            )
                            Text(
                                text = "Pay ₹$finalTotal in cash directly to your BwrCart rider on arrival.",
                                style = MaterialTheme.typography.bodySmall,
                                color = BwrMuted
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.RadioButtonChecked,
                            contentDescription = "Selected payment method",
                            tint = VegGreen
                        )
                    }
                }
            }

            // Order Summary
            item(key = "checkout_summary") {
                Surface(
                    color = BwrWhite,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, BwrBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(14.dp)
                    ) {
                        Text(
                            text = "Order Summary (${cartItems.sumOf { it.quantity }} items)",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = BwrBlack
                        )
                        cartItems.forEach { item ->
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "${item.quantity} × ${item.name}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = BwrCharcoal,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "₹${item.lineTotalInr}",
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = BwrBlack
                                )
                            }
                        }
                        HorizontalDivider(color = BwrBorder)
                        BillRow(label = "Item Subtotal", value = "₹$subtotal")
                        BillRow(label = "Delivery Charge", value = "₹$deliveryCharge")
                        HorizontalDivider(color = BwrBorder)
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Final Total (COD)",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = BwrBlack
                            )
                            Text(
                                text = "₹$finalTotal",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = BwrRed
                            )
                        }
                    }
                }
            }

            if (validationError != null) {
                item(key = "checkout_error") {
                    Text(
                        text = validationError!!,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = NonVegRed,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }
            }
        }

        // Bottom Place Order Bar
        Surface(
            color = BwrWhite,
            shadowElevation = 8.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Button(
                    enabled = !isSubmitting && cartItems.isNotEmpty(),
                    onClick = {
                        when {
                            !userSession.isLoggedIn -> {
                                validationError = "Please sign in to place your order."
                                onOpenAuth()
                            }
                            !storefrontConfig.acceptingOrders -> validationError = "BwrCart is temporarily not accepting orders."
                            activeAddress == null -> validationError = "Please select a delivery address in Barua Sagar."
                            !activeAddress.isWithinBoundary -> validationError = "Selected address is outside the Barua Sagar delivery boundary."
                            customerName.trim().length < 2 -> validationError = "Please enter customer name (at least 2 characters)."
                            customerPhone.length != 10 -> validationError = "Please enter a valid 10-digit mobile number."
                            else -> {
                                validationError = null
                                onSubmitOrder(activeAddress, customerName, customerPhone) { order ->
                                    confirmedOrder = order
                                }
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BwrRed),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("place_cod_order_btn")
                ) {
                    if (isSubmitting) {
                        CircularProgressIndicator(
                            color = BwrWhite,
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("Placing Order…", style = MaterialTheme.typography.labelLarge)
                    } else {
                        Text(
                            text = "Place Cash on Delivery Order • ₹$finalTotal",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OrderConfirmationView(
    order: Order,
    onTrackLiveOrder: () -> Unit,
    onBackToHome: () -> Unit
) {
    val badgeScale = remember { Animatable(0.3f) }
    val burstProgress = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        launch {
            badgeScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessLow
                )
            )
        }
        launch {
            burstProgress.animateTo(1f, animationSpec = tween(durationMillis = 750))
        }
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(BwrWhite)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(24.dp)
            .testTag("order_confirmation_view")
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(160.dp)
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val radius = (size.minDimension / 2.2f) * burstProgress.value
                    val colors = listOf(BwrRed, VegGreen, StarAmber, BwrBlack)
                    for (i in 0 until 12) {
                        val angle = Math.toRadians(i * 30.0)
                        val pt = Offset(
                            x = center.x + (radius * cos(angle)).toFloat(),
                            y = center.y + (radius * sin(angle)).toFloat()
                        )
                        drawCircle(
                            color = colors[i % colors.size].copy(alpha = (1f - burstProgress.value * 0.45f)),
                            radius = 7f * (1f - burstProgress.value * 0.25f),
                            center = pt
                        )
                    }
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(92.dp)
                        .scale(badgeScale.value)
                        .clip(CircleShape)
                        .background(VegGreen)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = "Order confirmed",
                        tint = BwrWhite,
                        modifier = Modifier.size(48.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Order Placed!",
                style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.ExtraBold),
                color = BwrBlack
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Order ${order.id} has been sent to ${order.storeName} and dispatched to online Barua Sagar riders.",
                style = MaterialTheme.typography.bodyMedium,
                color = BwrMuted,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(18.dp))

            Surface(
                color = BwrCanvas,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, BwrBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(14.dp)
                ) {
                    BillRow(label = "Payment Mode", value = "Cash on Delivery")
                    BillRow(label = "Amount Payable", value = "₹${order.totalInr}")
                    BillRow(label = "Cancel Window", value = "60 seconds remaining")
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
            Button(
                onClick = onTrackLiveOrder,
                colors = ButtonDefaults.buttonColors(containerColor = BwrRed),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("track_live_order_btn")
            ) {
                Text("Track Live Order", style = MaterialTheme.typography.labelLarge)
            }
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedButton(
                onClick = onBackToHome,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, BwrBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text("Back to Explore", color = BwrBlack, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}
