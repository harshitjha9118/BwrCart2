package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val BwrCartLightColorScheme = lightColorScheme(
    primary = BwrRed,
    onPrimary = BwrWhite,
    primaryContainer = BwrRedSoft,
    onPrimaryContainer = BwrRedDark,
    secondary = BwrBlack,
    onSecondary = BwrWhite,
    secondaryContainer = BwrSurfaceSubtle,
    onSecondaryContainer = BwrBlack,
    tertiary = GroceryEmerald,
    onTertiary = BwrWhite,
    tertiaryContainer = GroceryEmeraldSoft,
    onTertiaryContainer = GroceryEmerald,
    background = BwrCanvas,
    onBackground = BwrBlack,
    surface = BwrWhite,
    onSurface = BwrBlack,
    surfaceVariant = BwrSurfaceSubtle,
    onSurfaceVariant = BwrMuted,
    outline = BwrBorder,
    outlineVariant = BwrBorder,
    error = NonVegRed,
    onError = BwrWhite
)

private val BwrCartShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun BwrCartTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = BwrCartLightColorScheme,
        typography = BwrCartTypography,
        shapes = BwrCartShapes,
        content = content
    )
}
