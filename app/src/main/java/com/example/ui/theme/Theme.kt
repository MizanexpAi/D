package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val HardwareModuleShape = RoundedCornerShape(6.dp)

/** All Material components inherit the same restrained 6dp hardware geometry. */
val BrutalistShapes = Shapes(
    extraSmall = HardwareModuleShape,
    small = HardwareModuleShape,
    medium = HardwareModuleShape,
    large = HardwareModuleShape,
    extraLarge = HardwareModuleShape
)

@Composable
fun MyApplicationTheme(
    isFreeWindowActive: Boolean = false,
    content: @Composable () -> Unit
) {
    val hardwareScheme = darkColorScheme(
        primary = TeSignalRed,
        onPrimary = TeKeycapInk,
        primaryContainer = TeSignalRed,
        onPrimaryContainer = TeKeycapInk,
        secondary = TeCreamKeycap,
        onSecondary = TeKeycapInk,
        secondaryContainer = TeModuleTop,
        onSecondaryContainer = TeCreamKeycap,
        tertiary = TeCreamKeycap,
        onTertiary = TeKeycapInk,
        tertiaryContainer = TeModuleTop,
        onTertiaryContainer = TeCreamKeycap,
        background = TeChassisBlack,
        onBackground = TeCreamKeycap,
        surface = TeModuleTop,
        onSurface = TeCreamKeycap,
        surfaceVariant = TeModuleTop,
        onSurfaceVariant = TeCreamKeycap,
        error = TeSignalRed,
        onError = TeKeycapInk,
        outline = TeModuleRim,
        outlineVariant = TeWireframeGrid
    )

    MaterialTheme(
        colorScheme = hardwareScheme,
        typography = Typography,
        shapes = BrutalistShapes,
        content = content
    )
}
