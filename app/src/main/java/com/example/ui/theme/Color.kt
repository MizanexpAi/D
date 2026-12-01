package com.example.ui.theme

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/**
 * Coramin OS Commercial Material 3 Dark Design System
 * (Inspired by Loop Habit Tracker, HabitKit, and AppBlock).
 *
 * Surface Hierarchy:
 * - Background: #121212 (Light: #F6F7F9)
 * - Elevated Card: #1E1E1E (Light: #FFFFFF)
 * - Tonal Surface / Well / Chip: #262626 (Light: #EEF0F4)
 * - Subtle 1dp Hairline Border: #2E2E2E (Light: #E2E5EC)
 * - Single Muted Primary Accent: Calm Slate Indigo #6E94E8 (Light: #3B62B8)
 */
object AppThemeController {
    private const val PREFS_NAME = "coramin_os_prefs"
    private const val KEY_LIGHT_THEME_ENABLED = "coramin_m3_dark_v17_light_mode"
    private const val KEY_SPECTRUM_MODE = "coramin_m3_dark_v17_spectrum_mode"

    var isLightMode by mutableStateOf(false)
        private set

    // 0 = Default Muted Sky Blue (#63B3ED), 1..7 = Muted Material Accent Variants
    var spectrumMode by mutableIntStateOf(0)
        private set

    fun init(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        isLightMode = prefs.getBoolean(KEY_LIGHT_THEME_ENABLED, false)
        spectrumMode = prefs.getInt(KEY_SPECTRUM_MODE, 0).coerceIn(0, 7)
    }

    fun toggleTheme(context: Context) {
        val next = !isLightMode
        isLightMode = next
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_LIGHT_THEME_ENABLED, next)
            .apply()
    }

    fun selectSpectrumMode(context: Context, mode: Int) {
        val clamped = mode.coerceIn(0, 7)
        spectrumMode = clamped
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_SPECTRUM_MODE, clamped)
            .apply()
    }

    fun cycleSpectrumMode(context: Context) {
        selectSpectrumMode(context, (spectrumMode + 1) % 8)
    }

    fun activeSpectrumLabel(): String = when (spectrumMode) {
        1 -> "Muted Coral"
        2 -> "Warm Terracotta"
        3 -> "Sand Amber"
        4 -> "Sage Green"
        5 -> "Slate Teal"
        6 -> "Calm Indigo"
        7 -> "Soft Lavender"
        else -> "Material Slate"
    }
}

// ============================================================================
// MATERIAL 3 DARK / LIGHT SURFACE HIERARCHY (#121212 / #1E1E1E / #262626)
// ============================================================================
val TeChassisBlack: Color
    get() = if (AppThemeController.isLightMode) Color(0xFFF6F7F9) else Color(0xFF121212)

val TeWireframeGrid: Color
    get() = if (AppThemeController.isLightMode) Color(0xFFE2E5EC) else Color(0xFF2E2E2E)

val TeModuleTop: Color
    get() = if (AppThemeController.isLightMode) Color(0xFFFFFFFF) else Color(0xFF1E1E1E)

val TeModuleBottom: Color
    get() = if (AppThemeController.isLightMode) Color(0xFFFFFFFF) else Color(0xFF1E1E1E)

val TeModuleRim: Color
    get() = if (AppThemeController.isLightMode) Color(0xFFE2E5EC) else Color(0xFF2E2E2E)

val TeCreamKeycap: Color
    get() = if (AppThemeController.isLightMode) Color(0xFF3B62B8) else Color(0xFF6E94E8)

val TeCreamKeycapMuted: Color
    get() = if (AppThemeController.isLightMode) Color(0xFF525866) else Color(0xFFB5B8C0)

val TeKeycapInk: Color
    get() = if (AppThemeController.isLightMode) Color(0xFFFFFFFF) else Color(0xFF0E1117)

val TeUnlitPad: Color
    get() = if (AppThemeController.isLightMode) Color(0xFFECEFF4) else Color(0xFF262626)

val TeRecessedTrack: Color
    get() = if (AppThemeController.isLightMode) Color(0xFFF0F2F6) else Color(0xFF171717)

val TeSignalRed: Color
    get() = Color(0xFFCF6679)

// ============================================================================
// MUTED COMMERCIAL ACCENT PALETTE (NO NEON SATURATION)
// ============================================================================
val Spectrum1Crimson: Color
    get() = Color(0xFFCF6679) // Material Dark Error Coral

val Spectrum2SolarAmber: Color
    get() = Color(0xFFD08C60) // Muted Terracotta

val Spectrum3SovereignGold: Color
    get() = Color(0xFFD4A359) // Muted Sand Amber

val Spectrum4BioEmerald: Color
    get() = Color(0xFF5FA885) // Muted Sage Green

val Spectrum5CyberCyan: Color
    get() = Color(0xFF5A9AA8) // Muted Slate Teal

val Spectrum6AstralIndigo: Color
    get() = Color(0xFF6E94E8) // Primary Calm Slate Indigo

val Spectrum7MonarchViolet: Color
    get() = Color(0xFF9382C8) // Soft Muted Lavender

val Prismatic7Colors: List<Color>
    get() = listOf(
        Spectrum1Crimson,
        Spectrum2SolarAmber,
        Spectrum3SovereignGold,
        Spectrum4BioEmerald,
        Spectrum5CyberCyan,
        Spectrum6AstralIndigo,
        Spectrum7MonarchViolet
    )

val Prismatic7HexInts: List<Int> = listOf(
    0xFF5FA885.toInt(),
    0xFF6E94E8.toInt(),
    0xFF5A9AA8.toInt(),
    0xFF9382C8.toInt(),
    0xFFD4A359.toInt(),
    0xFFD08C60.toInt(),
    0xFFCF6679.toInt()
)

val Prismatic7HorizontalBrush: Brush
    get() = Brush.horizontalGradient(
        listOf(FreeCyan, FreeCyan.copy(alpha = 0.8f))
    )

val Prismatic7LoopSweepBrush: Brush
    get() = Brush.sweepGradient(listOf(FreeCyan, FreeGreen, FreeCyan))

fun prismaticColorForIndex(index: Int): Color {
    val mode = AppThemeController.spectrumMode
    if (mode in 1..7) return Prismatic7Colors[mode - 1]
    return FreeCyan
}

fun prismaticColorForDay20(dayNumber: Int): Color {
    val mode = AppThemeController.spectrumMode
    if (mode in 1..7) return Prismatic7Colors[mode - 1]
    return when {
        dayNumber <= 6 -> FreeGreen.copy(alpha = 0.65f)
        dayNumber <= 13 -> FreeGreen.copy(alpha = 0.82f)
        else -> FreeGreen
    }
}

// ============================================================================
// CORE SEMANTIC TOKENS
// ============================================================================
val ObsidianBlack: Color
    get() = TeChassisBlack

val BunkerSurface: Color
    get() = TeModuleTop

val ElevatedBunker: Color
    get() = TeUnlitPad

val PanelSurface: Color
    get() = TeModuleTop

val BorderHairline: Color
    get() = TeModuleRim

val GlassBorderLight: Color
    get() = if (AppThemeController.isLightMode) Color(0xFFD5DAE3) else Color(0xFF383838)

val LockdownRed: Color
    get() = if (AppThemeController.isLightMode) Color(0xFFC53B52) else Color(0xFFCF6679)

val LockdownRedBright: Color
    get() = if (AppThemeController.isLightMode) Color(0xFFD64B61) else Color(0xFFDF8594)

val LockdownRedDim: Color
    get() = if (AppThemeController.isLightMode) Color(0xFFFBE9EC) else Color(0xFF2B1D20)

val FreeCyan: Color
    get() = when (AppThemeController.spectrumMode) {
        1 -> Spectrum1Crimson
        2 -> Spectrum2SolarAmber
        3 -> Spectrum3SovereignGold
        4 -> Spectrum4BioEmerald
        5 -> Spectrum5CyberCyan
        6 -> Spectrum6AstralIndigo
        7 -> Spectrum7MonarchViolet
        else -> if (AppThemeController.isLightMode) Color(0xFF3B62B8) else Color(0xFF6E94E8)
    }

val FreeCyanDim: Color
    get() = if (AppThemeController.isLightMode) Color(0xFFE7EEF9) else Color(0xFF1F2738)

val FreeGreen: Color
    get() = if (AppThemeController.isLightMode) Color(0xFF2E7D5B) else Color(0xFF5FA885)

val FreeGreenDim: Color
    get() = if (AppThemeController.isLightMode) Color(0xFFE4F3EC) else Color(0xFF1B2B24)

val WarningAmber: Color
    get() = if (AppThemeController.isLightMode) Color(0xFFB37C2A) else Color(0xFFD4A359)

val WarningAmberDim: Color
    get() = if (AppThemeController.isLightMode) Color(0xFFFAF0DE) else Color(0xFF2C251A)

val RoyalViolet: Color
    get() = if (AppThemeController.isLightMode) Color(0xFF6959A8) else Color(0xFF9382C8)

val RoyalVioletDim: Color
    get() = if (AppThemeController.isLightMode) Color(0xFFEEEAF9) else Color(0xFF262235)

val TerminalWhite: Color
    get() = if (AppThemeController.isLightMode) Color(0xFF14171F) else Color(0xFFECECEC)

val SteelSlate: Color
    get() = if (AppThemeController.isLightMode) Color(0xFF5C6473) else Color(0xFF9E9E9E)

val MutedSlate: Color
    get() = if (AppThemeController.isLightMode) Color(0xFF8C93A1) else Color(0xFF6F6F6F)
