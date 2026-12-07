package com.example.finman.presentation.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape

private val LightScheme = lightColorScheme(
    primary = Ledger.Accent,
    onPrimary = Ledger.AccentInk,
    primaryContainer = Ledger.AccentSoft,
    onPrimaryContainer = Ledger.Accent,
    secondary = Ledger.InkMuted,
    onSecondary = Color.White,
    background = Ledger.Paper,
    onBackground = Ledger.Ink,
    surface = Ledger.Surface,
    onSurface = Ledger.Ink,
    surfaceVariant = Ledger.SurfaceSunken,
    onSurfaceVariant = Ledger.InkMuted,
    outline = Ledger.Hairline,
    outlineVariant = Ledger.Hairline,
    error = Ledger.Debit,
    onError = Color.White
)

private val DarkScheme = darkColorScheme(
    primary = Ledger.DarkAccent,
    onPrimary = Ledger.DarkAccentInk,
    primaryContainer = Ledger.DarkAccentSoft,
    onPrimaryContainer = Ledger.DarkAccent,
    secondary = Ledger.DarkInkMuted,
    onSecondary = Ledger.DarkPaper,
    background = Ledger.DarkPaper,
    onBackground = Ledger.DarkInk,
    surface = Ledger.DarkSurface,
    onSurface = Ledger.DarkInk,
    surfaceVariant = Ledger.DarkSurfaceSunken,
    onSurfaceVariant = Ledger.DarkInkMuted,
    outline = Ledger.DarkHairline,
    outlineVariant = Ledger.DarkHairline,
    error = Ledger.DarkDebit,
    onError = Ledger.DarkPaper
)

val FinmanShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun FinmanTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkScheme else LightScheme,
        typography = FinmanTypography,
        shapes = FinmanShapes,
        content = content
    )
}
