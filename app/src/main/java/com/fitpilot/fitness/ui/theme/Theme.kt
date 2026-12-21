package com.fitpilot.fitness.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

private val FitPilotLightScheme = lightColorScheme(
    primary = PrimaryBlue,
    onPrimary = Color.White,
    primaryContainer = PrimaryBlueSoft,
    onPrimaryContainer = DarkNavyText,
    secondary = SecondaryPurple,
    onSecondary = Color.White,
    secondaryContainer = SecondaryPurpleSoft,
    onSecondaryContainer = DarkNavyText,
    tertiary = GreenSuccess,
    onTertiary = Color.White,
    tertiaryContainer = GreenSuccessSoft,
    onTertiaryContainer = DarkNavyText,
    background = BackgroundLight,
    onBackground = DarkNavyText,
    surface = SurfaceWhite,
    onSurface = DarkNavyText,
    surfaceVariant = SurfaceBlueTint,
    onSurfaceVariant = MutedNavyText,
    outline = BorderBlueTint,
    error = RedDanger,
    onError = Color.White,
    errorContainer = RedDangerSoft,
    onErrorContainer = RedDanger
)

private val FitPilotDarkScheme = darkColorScheme(
    primary = PrimaryBlueGlow,
    onPrimary = DarkBackground,
    primaryContainer = Color(0xFF14386E),
    onPrimaryContainer = DarkTextPrimary,
    secondary = Color(0xFF9C85FF),
    onSecondary = DarkBackground,
    secondaryContainer = Color(0xFF2D235C),
    onSecondaryContainer = DarkTextPrimary,
    tertiary = Color(0xFF4CD68C),
    onTertiary = DarkBackground,
    tertiaryContainer = Color(0xFF123E29),
    onTertiaryContainer = DarkTextPrimary,
    background = DarkBackground,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkTextSecondary,
    outline = Color(0xFF2B436E),
    error = Color(0xFFFF7A7A),
    onError = DarkBackground,
    errorContainer = Color(0xFF4D1A1A),
    onErrorContainer = Color(0xFFFFDADA)
)

val FitPilotShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun FitPilotTheme(
    isRtl: Boolean = true,
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) FitPilotDarkScheme else FitPilotLightScheme
    val layoutDirection = if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr

    CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = FitPilotTypography,
            shapes = FitPilotShapes,
            content = content
        )
    }
}
