package com.example.ui.theme

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/**
 * Teenage Engineering OP-M1 / Nothing OS Industrial Hardware Theme Controller.
 *
 * Authentic physical hardware surface system:
 * - Matte Obsidian Chassis (`#070809`) with Architectural Swiss Blueprint Wireframe Grid (`#3B3E44`)
 * - Beveled Anodized Aluminum Modules (`#191B1E` -> `#101114`)
 * - Tactile Warm Cream Physical Keycaps & Lit Matrix Pads (`#EAE8E0`)
 * - Pinpoint Hardware Signal Red LED (`#D71921`) + 7 Optional Hardware Channel LEDs
 */
object AppThemeController {
    private const val PREFS_NAME = "coramin_os_prefs"
    private const val KEY_LIGHT_THEME_ENABLED = "coramin_light_theme_enabled"
    private const val KEY_SPECTRUM_MODE = "coramin_prismatic_spectrum_mode"

    var isLightMode by mutableStateOf(false)
        private set

    // 0 = Classic TE-01 Monochrome + Signal Red LED, 1..7 = Locked Single Hardware Channel LED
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
        1 -> "LED-01 // SIGNAL RED"
        2 -> "LED-02 // TE ORANGE"
        3 -> "LED-03 // AMBER PEAK"
        4 -> "LED-04 // MATRIX GRN"
        5 -> "LED-05 // TELEMETRY"
        6 -> "LED-06 // SYNTH BLUE"
        7 -> "LED-07 // BUS VIOLET"
        else -> "OP-M1 // MONOCHROME"
    }
}

// ============================================================================
// TEENAGE ENGINEERING OP-M1 HARDWARE SURFACE TOKENS
// ============================================================================
val TeChassisBlack: Color
    get() = if (AppThemeController.isLightMode) Color(0xFFE5E4DE) else Color(0xFF070809)

val TeWireframeGrid: Color
    get() = if (AppThemeController.isLightMode) Color(0xFFB5B4AD) else Color(0xFF3E4148)

val TeModuleTop: Color
    get() = if (AppThemeController.isLightMode) Color(0xFFF6F5F0) else Color(0xFF1B1C20)

val TeModuleBottom: Color
    get() = if (AppThemeController.isLightMode) Color(0xFFEBEAE4) else Color(0xFF101114)

val TeModuleRim: Color
    get() = if (AppThemeController.isLightMode) Color(0xFFC2C1B9) else Color(0xFF363940)

val TeCreamKeycap: Color
    get() = if (AppThemeController.isLightMode) Color(0xFF141517) else Color(0xFFEAE8E0)

val TeCreamKeycapMuted: Color
    get() = if (AppThemeController.isLightMode) Color(0xFF3A3C40) else Color(0xFFC8C5BB)

val TeKeycapInk: Color
    get() = if (AppThemeController.isLightMode) Color(0xFFF5F4EF) else Color(0xFF111214)

val TeUnlitPad: Color
    get() = if (AppThemeController.isLightMode) Color(0xFFD6D5CE) else Color(0xFF2A2C31)

val TeRecessedTrack: Color
    get() = if (AppThemeController.isLightMode) Color(0xFFCECDC5) else Color(0xFF090A0C)

val TeSignalRed: Color
    get() = Color(0xFFD71921)

// ============================================================================
// 7 HARDWARE LED CHANNELS (USED SPARINGLY FOR STATUS PINPOINTS & METERS)
// ============================================================================
val Spectrum1Crimson: Color
    get() = Color(0xFFD71921)

val Spectrum2SolarAmber: Color
    get() = Color(0xFFFF5500)

val Spectrum3SovereignGold: Color
    get() = Color(0xFFEAB308)

val Spectrum4BioEmerald: Color
    get() = Color(0xFF22C55E)

val Spectrum5CyberCyan: Color
    get() = Color(0xFF38BDF8)

val Spectrum6AstralIndigo: Color
    get() = Color(0xFF60A5FA)

val Spectrum7MonarchViolet: Color
    get() = Color(0xFFA78BFA)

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
    0xFFEAE8E0.toInt(),
    0xFFD71921.toInt(),
    0xFFFF5500.toInt(),
    0xFFEAB308.toInt(),
    0xFF22C55E.toInt(),
    0xFF38BDF8.toInt(),
    0xFFA78BFA.toInt()
)

val Prismatic7HorizontalBrush: Brush
    get() = Brush.horizontalGradient(
        listOf(BorderHairline, GlassBorderLight, BorderHairline)
    )

val Prismatic7LoopSweepBrush: Brush
    get() = Brush.sweepGradient(listOf(TeCreamKeycap, TeSignalRed, TeCreamKeycap))

fun prismaticColorForIndex(index: Int): Color {
    val mode = AppThemeController.spectrumMode
    if (mode in 1..7) return Prismatic7Colors[mode - 1]
    return if (index % 7 == 0) TeSignalRed else TeCreamKeycap
}

fun prismaticColorForDay20(dayNumber: Int): Color {
    val mode = AppThemeController.spectrumMode
    if (mode in 1..7) return Prismatic7Colors[mode - 1]
    return if (dayNumber == 20) TeSignalRed else TeCreamKeycap
}

// ============================================================================
// CORE SEMANTIC TOKENS MAPPED TO OP-M1 HARDWARE SYSTEM
// ============================================================================
val ObsidianBlack: Color
    get() = TeChassisBlack

val BunkerSurface: Color
    get() = TeModuleBottom

val ElevatedBunker: Color
    get() = TeUnlitPad

val PanelSurface: Color
    get() = TeModuleTop

val BorderHairline: Color
    get() = TeModuleRim

val GlassBorderLight: Color
    get() = TeWireframeGrid

val LockdownRed: Color
    get() = TeSignalRed

val LockdownRedBright: Color
    get() = Color(0xFFEF232B)

val LockdownRedDim: Color
    get() = if (AppThemeController.isLightMode) Color(0xFFFDE8E8) else Color(0xFF240B0C)

val FreeCyan: Color
    get() = when (AppThemeController.spectrumMode) {
        1 -> Spectrum1Crimson
        2 -> Spectrum2SolarAmber
        3 -> Spectrum3SovereignGold
        4 -> Spectrum4BioEmerald
        5 -> Spectrum5CyberCyan
        6 -> Spectrum6AstralIndigo
        7 -> Spectrum7MonarchViolet
        else -> TeCreamKeycap // Clean off-white cream hardware accent matching OP-M1
    }

val FreeCyanDim: Color
    get() = if (AppThemeController.isLightMode) Color(0xFFDDDCD5) else Color(0xFF1F2024)

val FreeGreen: Color
    get() = if (AppThemeController.spectrumMode == 0) TeCreamKeycap else Spectrum4BioEmerald

val FreeGreenDim: Color
    get() = if (AppThemeController.isLightMode) Color(0xFFDFEEE6) else Color(0xFF17221B)

val WarningAmber: Color
    get() = if (AppThemeController.spectrumMode == 0) TeCreamKeycapMuted else Spectrum2SolarAmber

val WarningAmberDim: Color
    get() = if (AppThemeController.isLightMode) Color(0xFFF5ECD2) else Color(0xFF241D11)

val RoyalViolet: Color
    get() = if (AppThemeController.spectrumMode == 0) TeCreamKeycapMuted else Spectrum5CyberCyan

val RoyalVioletDim: Color
    get() = if (AppThemeController.isLightMode) Color(0xFFE2E6EC) else Color(0xFF181B22)

val TerminalWhite: Color
    get() = if (AppThemeController.isLightMode) Color(0xFF0E0F11) else Color(0xFFECEAE3)

val SteelSlate: Color
    get() = if (AppThemeController.isLightMode) Color(0xFF56585E) else Color(0xFF8B8E95)

val MutedSlate: Color
    get() = if (AppThemeController.isLightMode) Color(0xFF7C7F86) else Color(0xFF595D65)
