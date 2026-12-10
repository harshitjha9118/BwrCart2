package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.BaruaSagarGeo
import com.example.ui.theme.BwrBlack
import com.example.ui.theme.BwrBorder
import com.example.ui.theme.BwrCanvas
import com.example.ui.theme.BwrMuted
import com.example.ui.theme.BwrRed
import com.example.ui.theme.BwrRedBorder
import com.example.ui.theme.BwrRedSoft
import com.example.ui.theme.BwrSurfaceSubtle
import com.example.ui.theme.BwrWhite
import com.example.ui.theme.MapHighwayAmber
import com.example.ui.theme.MapParkGreen
import com.example.ui.theme.MapRoadLight
import com.example.ui.theme.MapWaterBlue
import com.example.ui.theme.NonVegRed
import com.example.ui.theme.VegGreen
import com.example.ui.theme.VegGreenSoft

@Composable
fun VegNonVegIndicator(
    isVeg: Boolean,
    size: Dp = 15.dp,
    modifier: Modifier = Modifier
) {
    Image(
        painter = painterResource(id = if (isVeg) R.drawable.ic_veg_mark else R.drawable.ic_nonveg_mark),
        contentDescription = if (isVeg) "Vegetarian" else "Non-vegetarian",
        modifier = modifier.size(size)
    )
}

@Composable
fun AddOrQuantityStepper(
    quantity: Int,
    onAdd: () -> Unit,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
    modifier: Modifier = Modifier,
    testTagPrefix: String = "qty"
) {
    AnimatedContent(
        targetState = quantity > 0,
        label = "add_stepper_transition",
        modifier = modifier
    ) { hasItems ->
        if (!hasItems) {
            Surface(
                onClick = onAdd,
                shape = RoundedCornerShape(10.dp),
                color = BwrRedSoft,
                border = BorderStroke(1.dp, BwrRed),
                shadowElevation = 2.dp,
                modifier = Modifier
                    .height(36.dp)
                    .width(88.dp)
                    .testTag("${testTagPrefix}_add_btn")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = "ADD",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.5.sp
                            ),
                            color = BwrRed
                        )
                        Spacer(modifier = Modifier.width(2.dp))
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Add item",
                            tint = BwrRed,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        } else {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = BwrRed,
                shadowElevation = 3.dp,
                modifier = Modifier
                    .height(36.dp)
                    .width(92.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxSize()
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                            .clickable(onClick = onDecrement)
                            .testTag("${testTagPrefix}_dec_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Remove,
                            contentDescription = "Decrease quantity",
                            tint = BwrWhite,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Text(
                        text = quantity.toString(),
                        style = MaterialTheme.typography.labelLarge,
                        color = BwrWhite,
                        textAlign = TextAlign.Center
                    )
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                            .clickable(onClick = onIncrement)
                            .testTag("${testTagPrefix}_inc_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Increase quantity",
                            tint = BwrWhite,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun FloatingCartSummaryBar(
    itemCount: Int,
    subtotalInr: Int,
    storeName: String,
    onViewCart: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onViewCart,
        shape = RoundedCornerShape(14.dp),
        color = BwrRed,
        shadowElevation = 8.dp,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 6.dp)
            .testTag("floating_cart_bar")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 11.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(BwrWhite.copy(alpha = 0.18f))
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ShoppingBag,
                        contentDescription = null,
                        tint = BwrWhite,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "$itemCount ${if (itemCount == 1) "item" else "items"}  •  ₹$subtotalInr",
                        style = MaterialTheme.typography.labelLarge,
                        color = BwrWhite
                    )
                    Text(
                        text = storeName.removePrefix("Sample: "),
                        style = MaterialTheme.typography.bodySmall,
                        color = BwrWhite.copy(alpha = 0.88f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(9.dp))
                    .background(BwrWhite.copy(alpha = 0.16f))
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Text(
                    text = "View Cart",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = BwrWhite
                )
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = "Open Cart",
                    tint = BwrWhite,
                    modifier = Modifier.size(15.dp)
                )
            }
        }
    }
}

@Composable
fun OfflineNetworkBanner(
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = BwrBlack,
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Icon(
                    imageVector = Icons.Rounded.WifiOff,
                    contentDescription = "Offline",
                    tint = BwrWhite,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "No internet connection • Showing cached data",
                    style = MaterialTheme.typography.bodySmall,
                    color = BwrWhite
                )
            }
            Text(
                text = "RETRY",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = BwrRed,
                modifier = Modifier
                    .clickable(onClick = onRetry)
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            )
        }
    }
}

@Composable
fun SamplePreviewNoticeBanner(
    isSupabaseConfigured: Boolean,
    modifier: Modifier = Modifier
) {
    if (isSupabaseConfigured) return
    Surface(
        color = BwrSurfaceSubtle,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, BwrBorder),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Info,
                contentDescription = null,
                tint = BwrMuted,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(7.dp))
            Text(
                text = "Sample Preview Mode — illustrative Barua Sagar stores & prices. Connect Supabase Secrets for live catalog.",
                style = MaterialTheme.typography.labelSmall,
                color = BwrMuted
            )
        }
    }
}

@Composable
fun EmptyStateView(
    icon: ImageVector,
    title: String,
    subtitle: String,
    ctaLabel: String? = null,
    onCtaClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 28.dp, vertical = 40.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(BwrRedSoft)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = BwrRed,
                modifier = Modifier.size(34.dp)
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = BwrBlack,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = BwrMuted,
            textAlign = TextAlign.Center
        )
        if (ctaLabel != null && onCtaClick != null) {
            Spacer(modifier = Modifier.height(20.dp))
            Button(
                onClick = onCtaClick,
                colors = ButtonDefaults.buttonColors(containerColor = BwrRed),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp)
            ) {
                Text(text = ctaLabel, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
fun ShimmerSkeletonHome(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "shimmer_transition")
    val shift by transition.animateFloat(
        initialValue = -300f,
        targetValue = 900f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1100, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_shift"
    )
    val brush = Brush.linearGradient(
        colors = listOf(
            Color(0xFFECEEF2),
            Color(0xFFF8F9FB),
            Color(0xFFECEEF2)
        ),
        start = Offset(shift, 0f),
        end = Offset(shift + 280f, 180f)
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(152.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(brush)
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            repeat(4) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(brush)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Box(
                        modifier = Modifier
                            .width(52.dp)
                            .height(10.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(brush)
                    )
                }
            }
        }
        repeat(2) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(brush)
            )
        }
    }
}

/**
 * Interactive vector-rendered Barua Sagar, Jhansi map canvas.
 * Supports:
 * 1) Address Picker Mode: Tap or drag to reposition the red delivery pin with live Barua Sagar boundary check.
 * 2) Live Rider Tracking Mode: Shows Store pin, Customer pin, route line, and animated delivery scooter position.
 */
@Composable
fun BaruaSagarInteractiveMap(
    pinLat: Double,
    pinLng: Double,
    modifier: Modifier = Modifier,
    interactivePinSelection: Boolean = true,
    onPinMoved: ((Double, Double) -> Unit)? = null,
    storeLat: Double? = null,
    storeLng: Double? = null,
    riderProgress: Float? = null,
    onRecenterClick: (() -> Unit)? = null
) {
    val isWithin = BaruaSagarGeo.isWithinBaruaSagar(pinLat, pinLng)

    fun toNormalized(lat: Double, lng: Double): Pair<Float, Float> {
        val x = ((lng - BaruaSagarGeo.MIN_LNG) / (BaruaSagarGeo.MAX_LNG - BaruaSagarGeo.MIN_LNG))
            .toFloat().coerceIn(0.05f, 0.95f)
        val y = (1.0 - (lat - BaruaSagarGeo.MIN_LAT) / (BaruaSagarGeo.MAX_LAT - BaruaSagarGeo.MIN_LAT))
            .toFloat().coerceIn(0.05f, 0.95f)
        return x to y
    }

    fun fromCanvasOffset(offset: Offset, width: Float, height: Float): Pair<Double, Double> {
        val nx = (offset.x / width).coerceIn(0.04f, 0.96f)
        val ny = (offset.y / height).coerceIn(0.04f, 0.96f)
        val lng = BaruaSagarGeo.MIN_LNG + nx * (BaruaSagarGeo.MAX_LNG - BaruaSagarGeo.MIN_LNG)
        val lat = BaruaSagarGeo.MIN_LAT + (1f - ny) * (BaruaSagarGeo.MAX_LAT - BaruaSagarGeo.MIN_LAT)
        return lat to lng
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .border(1.dp, BwrBorder, RoundedCornerShape(16.dp))
            .background(Color(0xFFF3F4F0))
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (interactivePinSelection && onPinMoved != null) {
                        Modifier
                            .pointerInput(Unit) {
                                detectTapGestures { offset ->
                                    val (lat, lng) = fromCanvasOffset(offset, size.width.toFloat(), size.height.toFloat())
                                    onPinMoved(lat, lng)
                                }
                            }
                            .pointerInput(Unit) {
                                detectDragGestures { change, _ ->
                                    change.consume()
                                    val (lat, lng) = fromCanvasOffset(change.position, size.width.toFloat(), size.height.toFloat())
                                    onPinMoved(lat, lng)
                                }
                            }
                    } else {
                        Modifier
                    }
                )
        ) {
            val w = size.width
            val h = size.height

            // Soft greenery patches (Barua Sagar hills & fields)
            drawRoundRect(
                color = MapParkGreen,
                topLeft = Offset(w * 0.04f, h * 0.08f),
                size = Size(w * 0.30f, h * 0.28f),
                cornerRadius = CornerRadius(32f, 32f)
            )
            drawRoundRect(
                color = MapParkGreen.copy(alpha = 0.7f),
                topLeft = Offset(w * 0.66f, h * 0.12f),
                size = Size(w * 0.28f, h * 0.22f),
                cornerRadius = CornerRadius(28f, 28f)
            )

            // Barua Sagar Tal (Historic Lake)
            val lakePath = Path().apply {
                moveTo(w * 0.52f, h * 0.60f)
                cubicTo(w * 0.66f, h * 0.52f, w * 0.88f, h * 0.56f, w * 0.90f, h * 0.74f)
                cubicTo(w * 0.88f, h * 0.90f, w * 0.62f, h * 0.94f, w * 0.48f, h * 0.82f)
                cubicTo(w * 0.42f, h * 0.72f, w * 0.44f, h * 0.64f, w * 0.52f, h * 0.60f)
                close()
            }
            drawPath(path = lakePath, color = MapWaterBlue)

            // NH-39 Jhansi–Khajuraho Highway
            drawLine(
                color = MapHighwayAmber,
                start = Offset(0f, h * 0.26f),
                end = Offset(w, h * 0.44f),
                strokeWidth = 14f,
                cap = StrokeCap.Round
            )
            // Main Bazar & Fort Road local streets
            drawLine(
                color = MapRoadLight,
                start = Offset(w * 0.22f, h * 0.05f),
                end = Offset(w * 0.46f, h * 0.92f),
                strokeWidth = 9f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = MapRoadLight,
                start = Offset(w * 0.10f, h * 0.55f),
                end = Offset(w * 0.78f, h * 0.48f),
                strokeWidth = 8f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = MapRoadLight,
                start = Offset(w * 0.50f, h * 0.22f),
                end = Offset(w * 0.36f, h * 0.68f),
                strokeWidth = 7f,
                cap = StrokeCap.Round
            )

            // Barua Sagar Delivery Boundary Circle (~6.5 km radius around town center)
            val (centerX, centerY) = toNormalized(BaruaSagarGeo.CENTER_LAT, BaruaSagarGeo.CENTER_LNG)
            val centerOffset = Offset(w * centerX, h * centerY)
            val boundaryRadius = minOf(w, h) * 0.39f
            drawCircle(
                color = if (isWithin) VegGreen.copy(alpha = 0.08f) else NonVegRed.copy(alpha = 0.08f),
                radius = boundaryRadius,
                center = centerOffset
            )
            drawCircle(
                color = if (isWithin) VegGreen.copy(alpha = 0.65f) else NonVegRed.copy(alpha = 0.65f),
                radius = boundaryRadius,
                center = centerOffset,
                style = Stroke(
                    width = 3f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f))
                )
            )

            val (pinNx, pinNy) = toNormalized(pinLat, pinLng)
            val customerOffset = Offset(w * pinNx, h * pinNy)

            // If tracking mode with store & rider
            if (storeLat != null && storeLng != null) {
                val (sNx, sNy) = toNormalized(storeLat, storeLng)
                val storeOffset = Offset(w * sNx, h * sNy)

                // Route line between store and delivery location
                drawLine(
                    color = BwrRed,
                    start = storeOffset,
                    end = customerOffset,
                    strokeWidth = 6f,
                    cap = StrokeCap.Round,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(16f, 12f))
                )

                // Store Pin (Black outer ring)
                drawCircle(color = BwrBlack, radius = 15f, center = storeOffset)
                drawCircle(color = BwrWhite, radius = 7f, center = storeOffset)

                // Animated Rider Dot along route
                if (riderProgress != null) {
                    val t = riderProgress.coerceIn(0f, 1f)
                    val riderOffset = Offset(
                        x = storeOffset.x + (customerOffset.x - storeOffset.x) * t,
                        y = storeOffset.y + (customerOffset.y - storeOffset.y) * t
                    )
                    drawCircle(color = BwrRed.copy(alpha = 0.22f), radius = 26f, center = riderOffset)
                    drawCircle(color = BwrRed, radius = 13f, center = riderOffset)
                    drawCircle(color = BwrWhite, radius = 5f, center = riderOffset)
                }
            }

            // Customer Delivery Pin
            drawCircle(
                color = (if (isWithin) BwrRed else NonVegRed).copy(alpha = 0.20f),
                radius = 28f,
                center = customerOffset
            )
            drawCircle(
                color = if (isWithin) BwrRed else NonVegRed,
                radius = 13f,
                center = customerOffset
            )
            drawCircle(color = BwrWhite, radius = 5.5f, center = customerOffset)
        }

        // Top-left Barua Sagar Landmark & Zone Badge
        Surface(
            color = BwrWhite.copy(alpha = 0.94f),
            shape = RoundedCornerShape(10.dp),
            shadowElevation = 2.dp,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
            ) {
                Icon(
                    imageVector = if (isWithin) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                    contentDescription = null,
                    tint = if (isWithin) VegGreen else NonVegRed,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = if (isWithin) "Barua Sagar Zone • 284201" else "Outside Barua Sagar Boundary",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (isWithin) VegGreen else NonVegRed
                )
            }
        }

        // Bottom-left Subtle Watermark for Barua Sagar Tal / Fort
        Surface(
            color = BwrBlack.copy(alpha = 0.72f),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(10.dp)
        ) {
            Text(
                text = if (interactivePinSelection) "Tap or drag pin • Barua Sagar, Jhansi" else "Live Route • Barua Sagar, Jhansi",
                style = MaterialTheme.typography.labelSmall,
                color = BwrWhite,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }

        if (onRecenterClick != null) {
            Surface(
                onClick = onRecenterClick,
                shape = CircleShape,
                color = BwrWhite,
                shadowElevation = 4.dp,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(10.dp)
                    .size(40.dp)
                    .testTag("map_recenter_btn")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.MyLocation,
                        contentDescription = "Detect GPS location",
                        tint = BwrRed,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}
