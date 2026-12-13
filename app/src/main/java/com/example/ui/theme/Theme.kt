package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.core.AppThemePalette

// 1. Botanical Emerald (Signature Padhai Hub)
private val EmeraldLightScheme = lightColorScheme(
    primary = ForestPrimary,
    onPrimary = ForestOnPrimary,
    primaryContainer = ForestPrimaryContainer,
    onPrimaryContainer = ForestOnPrimaryContainer,
    secondary = SaffronSecondary,
    onSecondary = SaffronOnSecondary,
    secondaryContainer = SaffronSecondaryContainer,
    onSecondaryContainer = SaffronOnSecondaryContainer,
    tertiary = TerracottaTertiary,
    onTertiary = TerracottaOnTertiary,
    tertiaryContainer = TerracottaTertiaryContainer,
    onTertiaryContainer = TerracottaOnTertiaryContainer,
    background = ParchmentBackground,
    onBackground = InkOnSurface,
    surface = WarmSurface,
    onSurface = InkOnSurface,
    surfaceVariant = WarmSurfaceVariant,
    onSurfaceVariant = InkOnSurfaceVariant,
    surfaceContainerLowest = WarmSurface,
    surfaceContainerLow = Color(0xFFF6F2E9),
    surfaceContainer = Color(0xFFF1ECE1),
    surfaceContainerHigh = WarmSurfaceVariant,
    outline = SubtleOutline,
    outlineVariant = SubtleOutlineVariant,
    error = ErrorCrimson
)

private val EmeraldDarkScheme = darkColorScheme(
    primary = MintPrimaryDark,
    onPrimary = MintOnPrimaryDark,
    primaryContainer = MintPrimaryContainerDark,
    onPrimaryContainer = MintOnPrimaryContainerDark,
    secondary = AmberSecondaryDark,
    onSecondary = AmberOnSecondaryDark,
    secondaryContainer = AmberSecondaryContainerDark,
    onSecondaryContainer = AmberOnSecondaryContainerDark,
    tertiary = CoralTertiaryDark,
    onTertiary = CoralOnTertiaryDark,
    tertiaryContainer = CoralTertiaryContainerDark,
    onTertiaryContainer = CoralOnTertiaryContainerDark,
    background = ObsidianBackgroundDark,
    onBackground = CreamOnSurfaceDark,
    surface = DeepPineSurfaceDark,
    onSurface = CreamOnSurfaceDark,
    surfaceVariant = ElevatedPineVariantDark,
    onSurfaceVariant = MutedSageOnSurfaceDark,
    surfaceContainerLowest = ObsidianBackgroundDark,
    surfaceContainerLow = DeepPineSurfaceDark,
    surfaceContainer = Color(0xFF192B23),
    surfaceContainerHigh = ElevatedPineVariantDark,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant,
    error = ErrorCrimsonDark
)

// 2. Midnight Indigo (Late-Night Exam Prep)
private val MidnightLightScheme = lightColorScheme(
    primary = Color(0xFF312E81),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE0E7FF),
    onPrimaryContainer = Color(0xFF1E1B4B),
    secondary = Color(0xFF0284C7),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE0F2FE),
    onSecondaryContainer = Color(0xFF0C4A6E),
    tertiary = Color(0xFF7C3AED),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFEDE9FE),
    onTertiaryContainer = Color(0xFF4C1D95),
    background = Color(0xFFF5F7FF),
    onBackground = Color(0xFF111827),
    surface = Color.White,
    onSurface = Color(0xFF111827),
    surfaceVariant = Color(0xFFE5E9F6),
    onSurfaceVariant = Color(0xFF4B5563),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF0F3FC),
    surfaceContainer = Color(0xFFE9EEF9),
    surfaceContainerHigh = Color(0xFFE1E7F5),
    outline = Color(0xFFC5CCE0),
    error = ErrorCrimson
)

private val MidnightDarkScheme = darkColorScheme(
    primary = Color(0xFFA5B4FC),
    onPrimary = Color(0xFF1E1B4B),
    primaryContainer = Color(0xFF312E81),
    onPrimaryContainer = Color(0xFFE0E7FF),
    secondary = Color(0xFF38BDF8),
    onSecondary = Color(0xFF082F49),
    secondaryContainer = Color(0xFF0C4A6E),
    onSecondaryContainer = Color(0xFFE0F2FE),
    tertiary = Color(0xFFC4B5FD),
    onTertiary = Color(0xFF2E1065),
    tertiaryContainer = Color(0xFF4C1D95),
    onTertiaryContainer = Color(0xFFEDE9FE),
    background = Color(0xFF0B1020),
    onBackground = Color(0xFFF1F5F9),
    surface = Color(0xFF131B31),
    onSurface = Color(0xFFF1F5F9),
    surfaceVariant = Color(0xFF1E2945),
    onSurfaceVariant = Color(0xFFB3C0DC),
    surfaceContainerLowest = Color(0xFF0B1020),
    surfaceContainerLow = Color(0xFF131B31),
    surfaceContainer = Color(0xFF18223D),
    surfaceContainerHigh = Color(0xFF1E2945),
    outline = Color(0xFF38476B),
    error = ErrorCrimsonDark
)

// 3. Sakura Dusk (Calm Aesthetic Focus)
private val SakuraLightScheme = lightColorScheme(
    primary = Color(0xFF831843),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFCE7F3),
    onPrimaryContainer = Color(0xFF500724),
    secondary = Color(0xFFD97706),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFEF3C7),
    onSecondaryContainer = Color(0xFF451A03),
    tertiary = Color(0xFFE11D48),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFE4E6),
    onTertiaryContainer = Color(0xFF4C0519),
    background = Color(0xFFFFF7F9),
    onBackground = Color(0xFF25141C),
    surface = Color.White,
    onSurface = Color(0xFF25141C),
    surfaceVariant = Color(0xFFF5E6EC),
    onSurfaceVariant = Color(0xFF6B4857),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFFCF0F4),
    surfaceContainer = Color(0xFFF8E8EE),
    surfaceContainerHigh = Color(0xFFF3DFE7),
    outline = Color(0xFFDCC3CE),
    error = ErrorCrimson
)

private val SakuraDarkScheme = darkColorScheme(
    primary = Color(0xFFF9A8D4),
    onPrimary = Color(0xFF500724),
    primaryContainer = Color(0xFF831843),
    onPrimaryContainer = Color(0xFFFCE7F3),
    secondary = Color(0xFFFBBF24),
    onSecondary = Color(0xFF451A03),
    secondaryContainer = Color(0xFF693307),
    onSecondaryContainer = Color(0xFFFEF3C7),
    tertiary = Color(0xFFFDA4AF),
    onTertiary = Color(0xFF4C0519),
    tertiaryContainer = Color(0xFF881337),
    onTertiaryContainer = Color(0xFFFFE4E6),
    background = Color(0xFF190E14),
    onBackground = Color(0xFFFDF2F8),
    surface = Color(0xFF25151E),
    onSurface = Color(0xFFFDF2F8),
    surfaceVariant = Color(0xFF38202D),
    onSurfaceVariant = Color(0xFFD9B6C6),
    surfaceContainerLowest = Color(0xFF190E14),
    surfaceContainerLow = Color(0xFF25151E),
    surfaceContainer = Color(0xFF2E1A25),
    surfaceContainerHigh = Color(0xFF38202D),
    outline = Color(0xFF5A3749),
    error = ErrorCrimsonDark
)

// 4. Amber Parchment / Espresso (Classic Library)
private val EspressoLightScheme = lightColorScheme(
    primary = Color(0xFF78350F),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFEF3C7),
    onPrimaryContainer = Color(0xFF451A03),
    secondary = Color(0xFFB45309),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFEDD5),
    onSecondaryContainer = Color(0xFF431407),
    tertiary = Color(0xFF15803D),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFDCFCE7),
    onTertiaryContainer = Color(0xFF052E16),
    background = Color(0xFFFAF5EC),
    onBackground = Color(0xFF23180E),
    surface = Color.White,
    onSurface = Color(0xFF23180E),
    surfaceVariant = Color(0xFFEEE5D6),
    onSurfaceVariant = Color(0xFF635240),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF5EFE4),
    surfaceContainer = Color(0xFFEFE7D9),
    surfaceContainerHigh = Color(0xFFE9DFCE),
    outline = Color(0xFFD2C4AE),
    error = ErrorCrimson
)

private val EspressoDarkScheme = darkColorScheme(
    primary = Color(0xFFFCD34D),
    onPrimary = Color(0xFF451A03),
    primaryContainer = Color(0xFF78350F),
    onPrimaryContainer = Color(0xFFFEF3C7),
    secondary = Color(0xFFFDBA74),
    onSecondary = Color(0xFF431407),
    secondaryContainer = Color(0xFF7C2D12),
    onSecondaryContainer = Color(0xFFFFEDD5),
    tertiary = Color(0xFF86EFAC),
    onTertiary = Color(0xFF052E16),
    tertiaryContainer = Color(0xFF14532D),
    onTertiaryContainer = Color(0xFFDCFCE7),
    background = Color(0xFF16110C),
    onBackground = Color(0xFFFAF3E8),
    surface = Color(0xFF221A12),
    onSurface = Color(0xFFFAF3E8),
    surfaceVariant = Color(0xFF33271B),
    onSurfaceVariant = Color(0xFFCBBBA7),
    surfaceContainerLowest = Color(0xFF16110C),
    surfaceContainerLow = Color(0xFF221A12),
    surfaceContainer = Color(0xFF2A2016),
    surfaceContainerHigh = Color(0xFF33271B),
    outline = Color(0xFF524030),
    error = ErrorCrimsonDark
)

// 5. Oceanic Slate (Clean Deep Teal)
private val OceanLightScheme = lightColorScheme(
    primary = Color(0xFF0F766E),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFCCFBF1),
    onPrimaryContainer = Color(0xFF042F2E),
    secondary = Color(0xFF0284C7),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE0F2FE),
    onSecondaryContainer = Color(0xFF0C4A6E),
    tertiary = Color(0xFF0D9488),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFF99F6E4),
    onTertiaryContainer = Color(0xFF134E4A),
    background = Color(0xFFF3FAFA),
    onBackground = Color(0xFF0F2426),
    surface = Color.White,
    onSurface = Color(0xFF0F2426),
    surfaceVariant = Color(0xFFE0EEEE),
    onSurfaceVariant = Color(0xFF435E61),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFECF6F6),
    surfaceContainer = Color(0xFFE5F1F1),
    surfaceContainerHigh = Color(0xFFDCEBEB),
    outline = Color(0xFFBBD3D3),
    error = ErrorCrimson
)

private val OceanDarkScheme = darkColorScheme(
    primary = Color(0xFF5EEAD4),
    onPrimary = Color(0xFF042F2E),
    primaryContainer = Color(0xFF115E59),
    onPrimaryContainer = Color(0xFFCCFBF1),
    secondary = Color(0xFF38BDF8),
    onSecondary = Color(0xFF082F49),
    secondaryContainer = Color(0xFF075985),
    onSecondaryContainer = Color(0xFFE0F2FE),
    tertiary = Color(0xFF2DD4BF),
    onTertiary = Color(0xFF042F2E),
    tertiaryContainer = Color(0xFF134E4A),
    onTertiaryContainer = Color(0xFF99F6E4),
    background = Color(0xFF0A1618),
    onBackground = Color(0xFFECFEFF),
    surface = Color(0xFF112226),
    onSurface = Color(0xFFECFEFF),
    surfaceVariant = Color(0xFF1A3339),
    onSurfaceVariant = Color(0xFFA7C7CC),
    surfaceContainerLowest = Color(0xFF0A1618),
    surfaceContainerLow = Color(0xFF112226),
    surfaceContainer = Color(0xFF162A2F),
    surfaceContainerHigh = Color(0xFF1A3339),
    outline = Color(0xFF315058),
    error = ErrorCrimsonDark
)

private fun colorSchemeFor(palette: AppThemePalette, darkTheme: Boolean): ColorScheme = when (palette) {
    AppThemePalette.EMERALD -> if (darkTheme) EmeraldDarkScheme else EmeraldLightScheme
    AppThemePalette.MIDNIGHT_INDIGO -> if (darkTheme) MidnightDarkScheme else MidnightLightScheme
    AppThemePalette.SAKURA_DUSK -> if (darkTheme) SakuraDarkScheme else SakuraLightScheme
    AppThemePalette.AMBER_PARCHMENT -> if (darkTheme) EspressoDarkScheme else EspressoLightScheme
    AppThemePalette.OCEAN_SLATE -> if (darkTheme) OceanDarkScheme else OceanLightScheme
}

val PadhaiShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun PadhaiHubTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    palette: AppThemePalette = AppThemePalette.EMERALD,
    content: @Composable () -> Unit
) {
    val colorScheme = colorSchemeFor(palette, darkTheme)

    MaterialTheme(
        colorScheme = colorScheme,
        typography = PadhaiTypography,
        shapes = PadhaiShapes,
        content = content
    )
}
