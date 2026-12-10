package `in`.bwrcart.core.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.bwrcart.core.R
import kotlin.math.roundToInt

object CoreColors {
    val Red = Color(0xFFE23744)
    val RedDark = Color(0xFFB91C1C)
    val RedSoft = Color(0xFFFFF1F2)
    val Green = Color(0xFF16A34A)
    val GreenSoft = Color(0xFFECFDF3)
    val Amber = Color(0xFFF59E0B)
    val AmberSoft = Color(0xFFFEF7E6)
    val Blue = Color(0xFF2563EB)
    val BlueSoft = Color(0xFFEFF6FF)

    val White = Color(0xFFFFFFFF)
    val CanvasLight = Color(0xFFF5F6F8)
    val Border = Color(0xFFE5E7EB)
    val Ink = Color(0xFF18181B)
    val Charcoal = Color(0xFF3F3F46)
    val Muted = Color(0xFF6B7280)

    val DarkBg = Color(0xFF0F1013)
    val DarkSurface = Color(0xFF18191E)
    val DarkSurfaceAlt = Color(0xFF22242C)
    val DarkBorder = Color(0xFF2D303A)
    val DarkText = Color(0xFFF9FAFB)
    val DarkMuted = Color(0xFF9CA3AF)
}

val CorePlusJakarta = FontFamily(
    Font(R.font.plus_jakarta_sans, FontWeight.Normal),
    Font(R.font.plus_jakarta_sans, FontWeight.Medium),
    Font(R.font.plus_jakarta_sans, FontWeight.SemiBold),
    Font(R.font.plus_jakarta_sans, FontWeight.Bold),
    Font(R.font.plus_jakarta_sans, FontWeight.ExtraBold)
)

val CoreInter = FontFamily(
    Font(R.font.inter, FontWeight.Normal),
    Font(R.font.inter, FontWeight.Medium),
    Font(R.font.inter, FontWeight.SemiBold),
    Font(R.font.inter, FontWeight.Bold)
)

val CoreTypography = Typography(
    displaySmall = TextStyle(fontFamily = CorePlusJakarta, fontWeight = FontWeight.ExtraBold, fontSize = 26.sp, lineHeight = 32.sp),
    headlineMedium = TextStyle(fontFamily = CorePlusJakarta, fontWeight = FontWeight.Bold, fontSize = 21.sp, lineHeight = 27.sp),
    headlineSmall = TextStyle(fontFamily = CorePlusJakarta, fontWeight = FontWeight.Bold, fontSize = 18.sp, lineHeight = 24.sp),
    titleLarge = TextStyle(fontFamily = CorePlusJakarta, fontWeight = FontWeight.Bold, fontSize = 16.sp, lineHeight = 22.sp),
    titleMedium = TextStyle(fontFamily = CorePlusJakarta, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, lineHeight = 20.sp),
    titleSmall = TextStyle(fontFamily = CorePlusJakarta, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, lineHeight = 18.sp),
    bodyLarge = TextStyle(fontFamily = CoreInter, fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 22.sp),
    bodyMedium = TextStyle(fontFamily = CoreInter, fontWeight = FontWeight.Normal, fontSize = 13.sp, lineHeight = 19.sp),
    bodySmall = TextStyle(fontFamily = CoreInter, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 16.sp),
    labelLarge = TextStyle(fontFamily = CorePlusJakarta, fontWeight = FontWeight.Bold, fontSize = 14.sp, lineHeight = 18.sp),
    labelMedium = TextStyle(fontFamily = CoreInter, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, lineHeight = 16.sp),
    labelSmall = TextStyle(fontFamily = CoreInter, fontWeight = FontWeight.Medium, fontSize = 10.sp, lineHeight = 14.sp)
)

val CoreShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

private val LightScheme = lightColorScheme(
    primary = CoreColors.Red,
    onPrimary = CoreColors.White,
    primaryContainer = CoreColors.RedSoft,
    onPrimaryContainer = CoreColors.RedDark,
    secondary = CoreColors.Ink,
    onSecondary = CoreColors.White,
    tertiary = CoreColors.Green,
    onTertiary = CoreColors.White,
    background = CoreColors.CanvasLight,
    onBackground = CoreColors.Ink,
    surface = CoreColors.White,
    onSurface = CoreColors.Ink,
    surfaceVariant = CoreColors.CanvasLight,
    onSurfaceVariant = CoreColors.Muted,
    outline = CoreColors.Border
)

private val DarkScheme = darkColorScheme(
    primary = CoreColors.Red,
    onPrimary = CoreColors.White,
    primaryContainer = Color(0xFF3A1519),
    onPrimaryContainer = Color(0xFFFFB4BA),
    secondary = CoreColors.White,
    onSecondary = CoreColors.Ink,
    tertiary = CoreColors.Green,
    onTertiary = CoreColors.White,
    background = CoreColors.DarkBg,
    onBackground = CoreColors.DarkText,
    surface = CoreColors.DarkSurface,
    onSurface = CoreColors.DarkText,
    surfaceVariant = CoreColors.DarkSurfaceAlt,
    onSurfaceVariant = CoreColors.DarkMuted,
    outline = CoreColors.DarkBorder
)

@Composable
fun BwrEcosystemTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkScheme else LightScheme,
        typography = CoreTypography,
        shapes = CoreShapes,
        content = content
    )
}

/**
 * Tactile horizontal swipe-to-confirm control for Partner arrival, pickup, and delivery confirmation.
 * Includes built-in anti-double-trigger guard while busy.
 */
@Composable
fun SwipeConfirmSlider(
    label: String,
    trackColor: Color,
    isLoading: Boolean,
    enabled: Boolean = true,
    onConfirmed: () -> Unit,
    modifier: Modifier = Modifier,
    testTagName: String = "swipe_confirm"
) {
    val density = LocalDensity.current
    val thumbSize = 48.dp
    var dragOffsetPx by remember(label) { mutableFloatStateOf(0f) }
    var triggered by remember(label) { mutableStateOf(false) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(if (enabled) trackColor else CoreColors.Muted.copy(alpha = 0.4f))
            .padding(4.dp)
            .testTag(testTagName)
    ) {
        val maxDragPx = with(density) { (maxWidth - thumbSize).toPx().coerceAtLeast(1f) }

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.fillMaxSize()
        ) {
            if (isLoading) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(
                        color = CoreColors.White,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Updating status…", color = CoreColors.White, style = MaterialTheme.typography.labelLarge)
                }
            } else {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    color = CoreColors.White
                )
            }
        }

        if (!isLoading) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = CoreColors.White,
                shadowElevation = 3.dp,
                modifier = Modifier
                    .offset { IntOffset(dragOffsetPx.roundToInt(), 0) }
                    .size(thumbSize)
                    .draggable(
                        enabled = enabled && !triggered,
                        orientation = Orientation.Horizontal,
                        state = rememberDraggableState { delta ->
                            dragOffsetPx = (dragOffsetPx + delta).coerceIn(0f, maxDragPx)
                        },
                        onDragStopped = {
                            if (dragOffsetPx >= maxDragPx * 0.78f && !triggered) {
                                triggered = true
                                dragOffsetPx = maxDragPx
                                onConfirmed()
                            } else {
                                dragOffsetPx = 0f
                            }
                        }
                    )
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = label,
                        tint = trackColor,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}

data class BarChartEntry(val label: String, val value: Float)

@Composable
fun CoreBarChartCard(
    title: String,
    subtitle: String,
    entries: List<BarChartEntry>,
    barColor: Color = CoreColors.Red,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(14.dp))

            if (entries.isEmpty() || entries.all { it.value <= 0f }) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp)
                ) {
                    Text(
                        text = "No recorded data for this period yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                val maxVal = entries.maxOf { it.value }.coerceAtLeast(1f)
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(126.dp)
                ) {
                    val count = entries.size
                    val slotW = size.width / count
                    val barW = (slotW * 0.52f).coerceAtMost(42f)
                    entries.forEachIndexed { idx, item ->
                        val ratio = (item.value / maxVal).coerceIn(0.04f, 1f)
                        val barH = size.height * ratio
                        val x = idx * slotW + (slotW - barW) / 2f
                        drawRoundRect(
                            color = barColor.copy(alpha = 0.14f),
                            topLeft = Offset(x, 0f),
                            size = Size(barW, size.height),
                            cornerRadius = CornerRadius(10f, 10f)
                        )
                        drawRoundRect(
                            color = barColor,
                            topLeft = Offset(x, size.height - barH),
                            size = Size(barW, barH),
                            cornerRadius = CornerRadius(10f, 10f)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    horizontalArrangement = Arrangement.SpaceAround,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    entries.forEach { entry ->
                        Text(
                            text = entry.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CoreShimmerCard(height: Dp = 110.dp, modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "core_shimmer")
    val shift by transition.animateFloat(
        initialValue = -250f,
        targetValue = 750f,
        animationSpec = infiniteRepeatable(tween(1050, easing = LinearEasing), RepeatMode.Restart),
        label = "core_shimmer_shift"
    )
    val base = MaterialTheme.colorScheme.surfaceVariant
    val highlight = MaterialTheme.colorScheme.surface
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(16.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(base, highlight, base),
                    start = Offset(shift, 0f),
                    end = Offset(shift + 240f, 120f)
                )
            )
    )
}

@Composable
fun CoreEmptyState(
    icon: ImageVector,
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 32.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(CoreColors.RedSoft)
        ) {
            Icon(icon, contentDescription = null, tint = CoreColors.Red, modifier = Modifier.size(30.dp))
        }
        Spacer(modifier = Modifier.height(14.dp))
        Text(title, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        if (actionLabel != null && onAction != null) {
            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = onAction,
                colors = ButtonDefaults.buttonColors(containerColor = CoreColors.Red),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp)
            ) {
                Text(actionLabel, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
fun CoreErrorBanner(message: String, onRetry: (() -> Unit)? = null, modifier: Modifier = Modifier) {
    Surface(
        color = CoreColors.RedSoft,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, CoreColors.Red.copy(alpha = 0.35f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(12.dp)
        ) {
            Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = CoreColors.Red, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = CoreColors.RedDark,
                modifier = Modifier.weight(1f)
            )
            if (onRetry != null) {
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = onRetry,
                    colors = ButtonDefaults.buttonColors(containerColor = CoreColors.Red),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("Retry", style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

@Composable
fun CoreStatusBadge(text: String, background: Color, foreground: Color, modifier: Modifier = Modifier) {
    Surface(
        color = background,
        shape = RoundedCornerShape(8.dp),
        modifier = modifier
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = foreground,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}
