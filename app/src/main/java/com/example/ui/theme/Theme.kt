package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

val BrutalistShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(20.dp)
)

@Composable
fun MyApplicationTheme(
    isFreeWindowActive: Boolean = false,
    content: @Composable () -> Unit
) {
    val isLight = AppThemeController.isLightMode
    val primaryColor = if (isFreeWindowActive) FreeGreen else FreeCyan
    val primaryContainerColor = if (isFreeWindowActive) FreeGreenDim else FreeCyanDim

    val activeScheme = if (isLight) {
        lightColorScheme(
            primary = primaryColor,
            onPrimary = BunkerSurface,
            primaryContainer = primaryContainerColor,
            onPrimaryContainer = primaryColor,
            secondary = FreeGreen,
            onSecondary = BunkerSurface,
            secondaryContainer = FreeGreenDim,
            onSecondaryContainer = FreeGreen,
            tertiary = RoyalViolet,
            onTertiary = BunkerSurface,
            tertiaryContainer = ElevatedBunker,
            onTertiaryContainer = RoyalViolet,
            background = ObsidianBlack,
            onBackground = TerminalWhite,
            surface = BunkerSurface,
            onSurface = TerminalWhite,
            surfaceVariant = ElevatedBunker,
            onSurfaceVariant = SteelSlate,
            error = LockdownRed,
            onError = BunkerSurface,
            outline = BorderHairline
        )
    } else {
        darkColorScheme(
            primary = primaryColor,
            onPrimary = ObsidianBlack,
            primaryContainer = primaryContainerColor,
            onPrimaryContainer = primaryColor,
            secondary = FreeGreen,
            onSecondary = ObsidianBlack,
            secondaryContainer = FreeGreenDim,
            onSecondaryContainer = FreeGreen,
            tertiary = RoyalViolet,
            onTertiary = ObsidianBlack,
            tertiaryContainer = ElevatedBunker,
            onTertiaryContainer = RoyalViolet,
            background = ObsidianBlack,
            onBackground = TerminalWhite,
            surface = BunkerSurface,
            onSurface = TerminalWhite,
            surfaceVariant = ElevatedBunker,
            onSurfaceVariant = SteelSlate,
            error = LockdownRed,
            onError = TerminalWhite,
            outline = BorderHairline
        )
    }

    MaterialTheme(
        colorScheme = activeScheme,
        typography = Typography,
        shapes = BrutalistShapes,
        content = content
    )
}
