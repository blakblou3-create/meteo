package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.domain.ThemePreference

private val MeteoDarkColorScheme = darkColorScheme(
    primary = CyanWind,
    onPrimary = OceanMidnight,
    primaryContainer = OceanElevated,
    onPrimaryContainer = CyanGlow,
    secondary = SeafoamTeal,
    onSecondary = OceanMidnight,
    secondaryContainer = Color(0xFF0E3744),
    onSecondaryContainer = Color(0xFF99F6E4),
    tertiary = GustAmber,
    onTertiary = OceanMidnight,
    tertiaryContainer = Color(0xFF3E2712),
    onTertiaryContainer = Color(0xFFFDE68A),
    background = OceanMidnight,
    onBackground = FrostWhite,
    surface = OceanDeep,
    onSurface = FrostWhite,
    surfaceVariant = OceanSlate,
    onSurfaceVariant = MistSlate,
    surfaceContainerLow = OceanDeep,
    surfaceContainer = OceanSlate,
    surfaceContainerHigh = OceanElevated,
    outline = OutlineDark,
    outlineVariant = Color(0xFF1A2D47),
    error = GustCoral,
    onError = OceanMidnight,
)

private val MeteoLightColorScheme = lightColorScheme(
    primary = DeepAzure,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD7EEFC),
    onPrimaryContainer = Color(0xFF073B59),
    secondary = CoastalTeal,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFCCFBF1),
    onSecondaryContainer = Color(0xFF134E4A),
    tertiary = WarmAmber,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFEF3C7),
    onTertiaryContainer = Color(0xFF78350F),
    background = SkyMist,
    onBackground = InkNavy,
    surface = CloudWhite,
    onSurface = InkNavy,
    surfaceVariant = SkySurfaceVariant,
    onSurfaceVariant = SlateMuted,
    surfaceContainerLow = Color(0xFFF7FAFD),
    surfaceContainer = CloudWhite,
    surfaceContainerHigh = Color(0xFFE7F1FA),
    outline = OutlineLight,
    outlineVariant = Color(0xFFE2E8F0),
    error = Color(0xFFDC2626),
    onError = Color.White,
)

val MeteoShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp),
)

@Composable
fun isAppInDarkTheme(themePreference: ThemePreference): Boolean = when (themePreference) {
    ThemePreference.SYSTEM -> isSystemInDarkTheme()
    ThemePreference.DARK -> true
    ThemePreference.LIGHT -> false
}

@Composable
fun MeteoVentTheme(
    themePreference: ThemePreference = ThemePreference.DARK,
    content: @Composable () -> Unit,
) {
    val useDark = isAppInDarkTheme(themePreference)
    val view = LocalView.current

    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = !useDark
            insetsController.isAppearanceLightNavigationBars = !useDark
        }
    }

    MaterialTheme(
        colorScheme = if (useDark) MeteoDarkColorScheme else MeteoLightColorScheme,
        typography = MeteoTypography,
        shapes = MeteoShapes,
        content = content,
    )
}
