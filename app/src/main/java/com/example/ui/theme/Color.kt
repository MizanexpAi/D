package com.example.ui.theme

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/**
 * Coramin OS Flagship Theme Controller — Luxury Obsidian & Alabaster Design System.
 *
 * Inspired by flagship focus & wellness instruments (Opal, Whoop, Linear):
 * - Deep Obsidian Void (`#07080C`) with elevated matte surfaces (`#11131A`, `#181B24`)
 * - Crisp Alabaster Light Mode (`#F5F7FA`) with pure white elevated cards (`#FFFFFF`)
 * - Luminous Semantic Accents: Electric Indigo (`#6366F1`), Emerald (`#10B981`), Signal Coral (`#F43F5E`), Warm Amber (`#F59E0B`)
 */
object AppThemeController {
    private const val PREFS_NAME = "coramin_os_prefs"
    private const val KEY_LIGHT_THEME_ENABLED = "coramin_light_theme_enabled"
    private const val KEY_SPECTRUM_MODE = "coramin_prismatic_spectrum_mode"

    var isLightMode by mutableStateOf(false)
        private set

    // 0 = Flagship Adaptive Accent, 1..7 = Custom Accent Signature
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
        1 -> "Coral Rose"
        2 -> "Solar Amber"
        3 -> "Warm Gold"
        4 -> "Emerald"
        5 -> "Sky Cyan"
        6 -> "Electric Indigo"
        7 -> "Royal Violet"
        else -> "Obsidian Signature"
    }
}

// ============================================================================
// LUXURY SURFACE & ELEVATION TOKENS
// ============================================================================
val TeChassisBlack: Color
    get() = if (AppThemeController.isLightMode) Color(0xFFF3F5F9) else Color(0xFF07080C)

val TeWireframeGrid: Color
    get() = if (AppThemeController.isLightMode) Color(0xFFE2E6EE) else Color(0xFF1F2330)

val TeModuleTop: Color
    get() = if (AppThemeController.isLightMode) Color(0xFFFFFFFF) else Color(0xFF13161F)

val TeModuleBottom: Color
    get() = if (AppThemeController.isLightMode) Color(0xFFFAFBFD) else Color(0xFF0E1017)

val TeModuleRim: Color
    get() = if (AppThemeController.isLightMode) Color(0xFFE3E7F0) else Color(0xFF232736)

val TeCreamKeycap: Color
    get() = if (AppThemeController.isLightMode) Color(0xFF0F172A) else Color(0xFFF8FAFC)

val TeCreamKeycapMuted: Color
    get() = if (AppThemeController.isLightMode) Color(0xFF475569) else Color(0xFFCBD5E1)

val TeKeycapInk: Color
    get() = if (AppThemeController.isLightMode) Color(0xFFFFFFFF) else Color(0xFF090B10)

val TeUnlitPad: Color
    get() = if (AppThemeController.isLightMode) Color(0xFFE8ECF4) else Color(0xFF1A1E2A)

val TeRecessedTrack: Color
    get() = if (AppThemeController.isLightMode) Color(0xFFEEF1F7) else Color(0xFF0B0D13)

val TeSignalRed: Color
    get() = Color(0xFFF43F5E)

// ============================================================================
// LUMINOUS ACCENT SPECTRUM
// ============================================================================
val Spectrum1Crimson: Color
    get() = Color(0xFFF43F5E)

val Spectrum2SolarAmber: Color
    get() = Color(0xFFF97316)

val Spectrum3SovereignGold: Color
    get() = Color(0xFFF59E0B)

val Spectrum4BioEmerald: Color
    get() = Color(0xFF10B981)

val Spectrum5CyberCyan: Color
    get() = Color(0xFF06B6D4)

val Spectrum6AstralIndigo: Color
    get() = Color(0xFF6366F1)

val Spectrum7MonarchViolet: Color
    get() = Color(0xFF8B5CF6)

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
    0xFF10B981.toInt(),
    0xFF6366F1.toInt(),
    0xFF06B6D4.toInt(),
    0xFF8B5CF6.toInt(),
    0xFFF59E0B.toInt(),
    0xFFF97316.toInt(),
    0xFFF43F5E.toInt()
)

val Prismatic7HorizontalBrush: Brush
    get() = Brush.horizontalGradient(
        listOf(Spectrum6AstralIndigo, Spectrum4BioEmerald, Spectrum5CyberCyan)
    )

val Prismatic7LoopSweepBrush: Brush
    get() = Brush.sweepGradient(listOf(Spectrum4BioEmerald, Spectrum6AstralIndigo, Spectrum5CyberCyan, Spectrum4BioEmerald))

fun prismaticColorForIndex(index: Int): Color {
    val mode = AppThemeController.spectrumMode
    if (mode in 1..7) return Prismatic7Colors[mode - 1]
    return Prismatic7Colors[index % Prismatic7Colors.size]
}

fun prismaticColorForDay20(dayNumber: Int): Color {
    val mode = AppThemeController.spectrumMode
    if (mode in 1..7) return Prismatic7Colors[mode - 1]
    return when {
        dayNumber <= 6 -> Spectrum5CyberCyan
        dayNumber <= 13 -> Spectrum6AstralIndigo
        dayNumber <= 19 -> Spectrum4BioEmerald
        else -> Spectrum3SovereignGold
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
    get() = if (AppThemeController.isLightMode) Color(0xFFD5DCE8) else Color(0xFF2E3446)

val LockdownRed: Color
    get() = Color(0xFFF43F5E)

val LockdownRedBright: Color
    get() = Color(0xFFFB7185)

val LockdownRedDim: Color
    get() = if (AppThemeController.isLightMode) Color(0xFFFFE4E6) else Color(0xFF2B1219)

val FreeCyan: Color
    get() = when (AppThemeController.spectrumMode) {
        1 -> Spectrum1Crimson
        2 -> Spectrum2SolarAmber
        3 -> Spectrum3SovereignGold
        4 -> Spectrum4BioEmerald
        5 -> Spectrum5CyberCyan
        6 -> Spectrum6AstralIndigo
        7 -> Spectrum7MonarchViolet
        else -> Color(0xFF6366F1) // Signature Electric Indigo
    }

val FreeCyanDim: Color
    get() = if (AppThemeController.isLightMode) Color(0xFFE0E7FF) else Color(0xFF1A1D33)

val FreeGreen: Color
    get() = Color(0xFF10B981) // Signature Luminous Emerald

val FreeGreenDim: Color
    get() = if (AppThemeController.isLightMode) Color(0xFFD1FAE5) else Color(0xFF0F2620)

val WarningAmber: Color
    get() = Color(0xFFF59E0B)

val WarningAmberDim: Color
    get() = if (AppThemeController.isLightMode) Color(0xFFFEF3C7) else Color(0xFF292011)

val RoyalViolet: Color
    get() = Color(0xFF8B5CF6)

val RoyalVioletDim: Color
    get() = if (AppThemeController.isLightMode) Color(0xFFEDE9FE) else Color(0xFF1E1833)

val TerminalWhite: Color
    get() = if (AppThemeController.isLightMode) Color(0xFF0F172A) else Color(0xFFF8FAFC)

val SteelSlate: Color
    get() = if (AppThemeController.isLightMode) Color(0xFF64748B) else Color(0xFF94A3B8)

val MutedSlate: Color
    get() = if (AppThemeController.isLightMode) Color(0xFF94A3B8) else Color(0xFF64748B)
