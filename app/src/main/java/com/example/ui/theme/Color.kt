package com.example.ui.theme

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/**
 * Strict Teenage Engineering / Nothing OS hardware palette.
 * Theme toggles and legacy spectrum selectors remain API-compatible, but never
 * change the fixed chassis palette or introduce additional accent colors.
 */
object AppThemeController {
    private const val PREFS_NAME = "coramin_os_prefs"
    private const val KEY_LIGHT_THEME_ENABLED = "coramin_m3_dark_v17_light_mode"
    private const val KEY_SPECTRUM_MODE = "coramin_m3_dark_v17_spectrum_mode"

    var isLightMode by mutableStateOf(false)
        private set

    // Kept for compatibility with existing settings UI; the hardware palette is fixed.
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

    fun activeSpectrumLabel(): String = "Hardware palette"
}

// Fixed chassis and hardware tokens.
val TeChassisBlack = Color(0xFF0B0B0C)
val TeWireframeGrid = Color(0xFF262628)
val TeModuleTop = Color(0xFF151517)
val TeModuleBottom = Color(0xFF151517)
val TeModuleRim = Color(0xFF2F2F32)
val TeCreamKeycap = Color(0xFFEAE5D9)
val TeCreamKeycapMuted = Color(0xFFEAE5D9)
val TeKeycapInk = Color(0xFF0E0E10)
val TeUnlitPad = Color(0xFF151517)
val TeRecessedTrack = Color(0xFF0B0B0C)
val TeSignalRed = Color(0xFFE03127)

// Legacy spectrum symbols intentionally resolve to the fixed hardware palette.
val Spectrum1Crimson = TeSignalRed
val Spectrum2SolarAmber = TeSignalRed
val Spectrum3SovereignGold = TeSignalRed
val Spectrum4BioEmerald = TeSignalRed
val Spectrum5CyberCyan = TeSignalRed
val Spectrum6AstralIndigo = TeSignalRed
val Spectrum7MonarchViolet = TeSignalRed
val Prismatic7Colors: List<Color>
    get() = listOf(TeSignalRed, TeSignalRed, TeSignalRed, TeSignalRed, TeSignalRed, TeSignalRed, TeSignalRed)
val Prismatic7HexInts: List<Int>
    get() = List(7) { 0xFFE03127.toInt() }
val Prismatic7HorizontalBrush: Brush
    get() = Brush.horizontalGradient(listOf(TeSignalRed, TeSignalRed))
val Prismatic7LoopSweepBrush: Brush
    get() = Brush.sweepGradient(listOf(TeCreamKeycap, TeSignalRed, TeCreamKeycap))

fun prismaticColorForIndex(index: Int): Color = TeSignalRed
fun prismaticColorForDay20(dayNumber: Int): Color = TeSignalRed

// Core semantic aliases used throughout the existing UI.
val ObsidianBlack = TeChassisBlack
val BunkerSurface = TeModuleTop
val ElevatedBunker = TeModuleTop
val PanelSurface = TeModuleTop
val BorderHairline = TeModuleRim
val GlassBorderLight = TeModuleRim
val LockdownRed = TeSignalRed
val LockdownRedBright = TeSignalRed
val LockdownRedDim = TeModuleTop
val FreeCyan = TeCreamKeycap
val FreeCyanDim = TeModuleTop
val FreeGreen = TeCreamKeycap
val FreeGreenDim = TeModuleTop
val WarningAmber = TeSignalRed
val WarningAmberDim = TeModuleTop
val RoyalViolet = TeCreamKeycap
val RoyalVioletDim = TeModuleTop
val TerminalWhite = TeCreamKeycap
val SteelSlate = TeCreamKeycap
val MutedSlate = TeWireframeGrid
