package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val CoraminDarkColorScheme = darkColorScheme(
    primary = FreeCyan,
    onPrimary = ObsidianBlack,
    primaryContainer = FreeCyanDim,
    onPrimaryContainer = FreeCyan,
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

val BrutalistShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun MyApplicationTheme(
    isFreeWindowActive: Boolean = false,
    content: @Composable () -> Unit
) {
    val activeScheme = if (isFreeWindowActive) {
        CoraminDarkColorScheme.copy(
            primary = FreeGreen,
            onPrimary = ObsidianBlack,
            primaryContainer = FreeGreenDim,
            onPrimaryContainer = FreeGreen
        )
    } else {
        CoraminDarkColorScheme
    }

    MaterialTheme(
        colorScheme = activeScheme,
        typography = Typography,
        shapes = BrutalistShapes,
        content = content
    )
}
