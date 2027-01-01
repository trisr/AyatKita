package com.ayatkita.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

private val LightColors = lightColorScheme(
    primary = Emerald, onPrimary = Color.White,
    primaryContainer = Sage, onPrimaryContainer = Ink,
    secondary = MutedInk, onSecondary = Color.White,
    secondaryContainer = Sage, onSecondaryContainer = Ink,
    tertiary = Color(0xFF795B24), onTertiary = Color.White,
    background = Ivory, onBackground = Ink,
    surface = Color(0xFFFFFDF8), onSurface = Ink,
    surfaceVariant = Sage, onSurfaceVariant = MutedInk,
    outline = Color(0xFF788A7F), outlineVariant = Color(0xFFDEDFD5)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFA6DDBD), onPrimary = Night,
    primaryContainer = Color(0xFF29483A), onPrimaryContainer = Color(0xFFEEF3E9),
    secondary = Color(0xFFADBFAF), onSecondary = Night,
    secondaryContainer = Color(0xFF29483A), onSecondaryContainer = Color(0xFFEEF3E9),
    tertiary = Color(0xFFD6B779), onTertiary = Night,
    background = Night, onBackground = Color(0xFFEEF3E9),
    surface = Color(0xFF1C3028), onSurface = Color(0xFFEEF3E9),
    surfaceVariant = Color(0xFF29483A), onSurfaceVariant = Color(0xFFADBFAF),
    outline = Color(0xFF789080), outlineVariant = Color(0xFF344B40)
)

private val baseTypography = Typography()
private val appTypography = baseTypography.copy(
    headlineLarge = baseTypography.headlineLarge.copy(fontWeight = FontWeight.Bold),
    headlineMedium = baseTypography.headlineMedium.copy(fontWeight = FontWeight.Bold),
    titleLarge = baseTypography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
    titleMedium = baseTypography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
    labelLarge = baseTypography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
)
private val appShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun AyatKitaTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = appTypography,
        shapes = appShapes,
        content = content
    )
}
