package com.example.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

@Immutable
data class PulseExtendedColors(
    val cardBorder: Color,
    val surfaceElevated: Color,
    val textMuted: Color,
    val success: Color,
    val warning: Color,
    val danger: Color,
    val wifiColor: Color,
    val mobileColor: Color,
    val gameTag: Color,
    val appTag: Color,
    val trackBackground: Color
)

private val DarkExtended = PulseExtendedColors(
    cardBorder = DarkBorder,
    surfaceElevated = DarkSurfaceElevated,
    textMuted = DarkTextSecondary,
    success = EmeraldSuccess,
    warning = AmberWarning,
    danger = CrimsonDanger,
    wifiColor = WifiTeal,
    mobileColor = MobileViolet,
    gameTag = GamePink,
    appTag = AppBlue,
    trackBackground = Color(0xFF1E293B)
)

private val LightExtended = PulseExtendedColors(
    cardBorder = LightBorder,
    surfaceElevated = LightSurfaceElevated,
    textMuted = LightTextSecondary,
    success = EmeraldSuccess,
    warning = AmberWarning,
    danger = CrimsonDanger,
    wifiColor = WifiTeal,
    mobileColor = MobileViolet,
    gameTag = GamePink,
    appTag = AppBlue,
    trackBackground = Color(0xFFE2E8F0)
)

val LocalPulseColors = staticCompositionLocalOf { DarkExtended }

private val DarkColorScheme = darkColorScheme(
    primary = CyanPrimaryDark,
    onPrimary = Color(0xFF042F3B),
    primaryContainer = Color(0xFF0E3A4D),
    onPrimaryContainer = Color(0xFFA5F3FC),
    secondary = IndigoSecondaryDark,
    onSecondary = Color(0xFF1E1B4B),
    secondaryContainer = Color(0xFF282B5C),
    onSecondaryContainer = Color(0xFFE0E7FF),
    background = DarkBackground,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceElevated,
    onSurfaceVariant = DarkTextSecondary,
    outline = DarkBorder,
    error = CrimsonDanger,
    onError = Color.White
)

private val LightColorScheme = lightColorScheme(
    primary = CyanPrimaryLight,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE0F2FE),
    onPrimaryContainer = Color(0xFF075985),
    secondary = IndigoSecondaryLight,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE0E7FF),
    onSecondaryContainer = Color(0xFF312E81),
    background = LightBackground,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceElevated,
    onSurfaceVariant = LightTextSecondary,
    outline = LightBorder,
    error = CrimsonDanger,
    onError = Color.White
)

private val PulseShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun PulseGuardTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val extendedColors = if (darkTheme) DarkExtended else LightExtended

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !darkTheme
                    isAppearanceLightNavigationBars = !darkTheme
                }
            }
        }
    }

    CompositionLocalProvider(LocalPulseColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = PulseShapes,
            content = content
        )
    }
}
