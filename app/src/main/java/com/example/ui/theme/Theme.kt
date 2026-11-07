package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val CoraminDarkColorScheme = darkColorScheme(
    primary = LockdownRed,
    onPrimary = TerminalWhite,
    primaryContainer = LockdownRedDim,
    onPrimaryContainer = TerminalWhite,
    secondary = FreeCyan,
    onSecondary = ObsidianBlack,
    secondaryContainer = FreeCyanDim,
    onSecondaryContainer = FreeCyan,
    tertiary = FreeGreen,
    onTertiary = ObsidianBlack,
    tertiaryContainer = FreeGreenDim,
    onTertiaryContainer = FreeGreen,
    background = ObsidianBlack,
    onBackground = TerminalWhite,
    surface = BunkerSurface,
    onSurface = TerminalWhite,
    surfaceVariant = ElevatedBunker,
    onSurfaceVariant = SteelSlate,
    error = WarningAmber,
    onError = ObsidianBlack,
    outline = BorderHairline
)

val BrutalistShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun MyApplicationTheme(
    isFreeWindowActive: Boolean = false,
    content: @Composable () -> Unit
) {
    val activeScheme = if (isFreeWindowActive) {
        CoraminDarkColorScheme.copy(
            primary = FreeCyan,
            onPrimary = ObsidianBlack,
            primaryContainer = FreeCyanDim,
            onPrimaryContainer = FreeCyan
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
