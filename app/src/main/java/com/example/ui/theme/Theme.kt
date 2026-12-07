package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val OutsyLightColorScheme = lightColorScheme(
    primary = OutsyNavy,
    onPrimary = Color.White,
    primaryContainer = OutsyLime,
    onPrimaryContainer = OutsyNavyDeep,
    secondary = OutsyLimeDark,
    onSecondary = Color.White,
    secondaryContainer = OutsyLimeContainer,
    onSecondaryContainer = OutsyNavy,
    tertiary = OutsyTeal,
    onTertiary = Color.White,
    background = OutsyOffWhite,
    onBackground = OutsyNavyDeep,
    surface = OutsyCardWhite,
    onSurface = OutsyNavyDeep,
    surfaceVariant = OutsySoftGrey,
    onSurfaceVariant = OutsySoftGreyText,
    outline = OutsyBorder,
    outlineVariant = OutsySoftGrey,
    error = OutsyCoral,
    onError = Color.White
)

private val OutsyDarkColorScheme = darkColorScheme(
    primary = OutsyLime,
    onPrimary = OutsyNavyDeep,
    primaryContainer = OutsyNavyLight,
    onPrimaryContainer = OutsyLime,
    secondary = OutsyLimeDark,
    onSecondary = OutsyNavyDeep,
    secondaryContainer = OutsyDarkSurfaceHigh,
    onSecondaryContainer = OutsyLime,
    tertiary = OutsyTeal,
    onTertiary = Color.White,
    background = OutsyDarkBg,
    onBackground = OutsyDarkText,
    surface = OutsyDarkSurface,
    onSurface = OutsyDarkText,
    surfaceVariant = OutsyDarkSurfaceHigh,
    onSurfaceVariant = OutsyDarkMuted,
    outline = Color(0xFF284160),
    outlineVariant = OutsyDarkSurfaceHigh,
    error = OutsyCoral,
    onError = Color.White
)

val OutsyShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun OutsyTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) OutsyDarkColorScheme else OutsyLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = OutsyTypography,
        shapes = OutsyShapes,
        content = content
    )
}
