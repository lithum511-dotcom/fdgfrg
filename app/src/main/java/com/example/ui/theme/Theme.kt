package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val BluePayDarkColorScheme = darkColorScheme(
    primary = ElectricBlue,
    onPrimary = PureWhite,
    primaryContainer = RoyalBlue,
    onPrimaryContainer = PureWhite,
    secondary = NeonBlue,
    onSecondary = MidnightNavy,
    secondaryContainer = ElevatedNavy,
    onSecondaryContainer = PureWhite,
    tertiary = VipGold,
    onTertiary = MidnightNavy,
    background = MidnightNavy,
    onBackground = PureWhite,
    surface = DeepNavy,
    onSurface = PureWhite,
    surfaceVariant = CardNavy,
    onSurfaceVariant = SecondaryGray,
    outline = GlassBorderBlue,
    outlineVariant = SoftDivider,
    error = ErrorRose,
    onError = PureWhite
)

val BluePayShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun BluePayTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = BluePayDarkColorScheme,
        typography = BluePayTypography,
        shapes = BluePayShapes,
        content = content
    )
}
