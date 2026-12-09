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

private val AgroLightColorScheme = lightColorScheme(
    primary = ForestLeafPrimary,
    onPrimary = ForestLeafOnPrimary,
    primaryContainer = ForestLeafContainer,
    onPrimaryContainer = ForestLeafOnContainer,
    secondary = CornGoldSecondary,
    onSecondary = CornGoldOnSecondary,
    secondaryContainer = CornGoldContainer,
    onSecondaryContainer = CornGoldOnContainer,
    tertiary = LoamSoilTertiary,
    onTertiary = LoamSoilOnTertiary,
    tertiaryContainer = LoamSoilContainer,
    onTertiaryContainer = LoamSoilOnContainer,
    background = IvoryBackground,
    onBackground = CharcoalOnBackground,
    surface = IvoryBackground,
    onSurface = CharcoalOnBackground,
    surfaceVariant = SurfaceWarm,
    onSurfaceVariant = OnSurfaceMuted,
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = SurfaceWarmLow,
    surfaceContainer = SurfaceWarm,
    surfaceContainerHigh = SurfaceWarmHigh,
    surfaceContainerHighest = SurfaceWarmHighest,
    outline = OutlineOrganic,
    outlineVariant = OutlineOrganicVariant,
    error = ExpenseTerracotta,
    onError = Color.White,
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002)
)

private val AgroDarkColorScheme = darkColorScheme(
    primary = ForestLeafPrimaryDark,
    onPrimary = ForestLeafOnPrimaryDark,
    primaryContainer = ForestLeafContainerDark,
    onPrimaryContainer = ForestLeafOnContainerDark,
    secondary = CornGoldSecondaryDark,
    onSecondary = CornGoldOnSecondaryDark,
    secondaryContainer = CornGoldContainerDark,
    onSecondaryContainer = CornGoldOnContainerDark,
    tertiary = LoamSoilTertiaryDark,
    onTertiary = LoamSoilOnTertiaryDark,
    tertiaryContainer = LoamSoilContainerDark,
    onTertiaryContainer = LoamSoilOnContainerDark,
    background = DeepForestBackground,
    onBackground = MistOnBackgroundDark,
    surface = DeepForestBackground,
    onSurface = MistOnBackgroundDark,
    surfaceVariant = SurfaceDark,
    onSurfaceVariant = OnSurfaceMutedDark,
    surfaceContainerLowest = Color(0xFF0A100D),
    surfaceContainerLow = SurfaceDarkLow,
    surfaceContainer = SurfaceDark,
    surfaceContainerHigh = SurfaceDarkHigh,
    surfaceContainerHighest = SurfaceDarkHighest,
    outline = OutlineDark,
    outlineVariant = OutlineDarkVariant,
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6)
)

val AgroShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun AgroJagungTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) AgroDarkColorScheme else AgroLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AgroTypography,
        shapes = AgroShapes,
        content = content
    )
}
