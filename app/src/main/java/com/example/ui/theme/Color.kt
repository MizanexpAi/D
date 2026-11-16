package com.example.ui.theme

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color

/**
 * Reactive Dark / Light Theme Controller.
 * Defaults to Dark Mode (`isLightMode = false`) so the signature Anime Dark UI remains the default,
 * while allowing instant 1-tap switching to a crisp Light Theme anytime.
 */
object AppThemeController {
    private const val PREFS_NAME = "coramin_os_prefs"
    private const val KEY_LIGHT_THEME_ENABLED = "coramin_light_theme_enabled"

    var isLightMode by mutableStateOf(false)
        private set

    fun init(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        isLightMode = prefs.getBoolean(KEY_LIGHT_THEME_ENABLED, false)
    }

    fun toggleTheme(context: Context) {
        val next = !isLightMode
        isLightMode = next
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_LIGHT_THEME_ENABLED, next)
            .apply()
    }
}

// Flagship Anime RPG System Palette (Dark Mode Default + Crisp Alabaster Light Mode)
val ObsidianBlack: Color
    get() = if (AppThemeController.isLightMode) Color(0xFFF3F5FA) else Color(0xFF070612)

val BunkerSurface: Color
    get() = if (AppThemeController.isLightMode) Color(0xFFFFFFFF) else Color(0xFF110E24)

val ElevatedBunker: Color
    get() = if (AppThemeController.isLightMode) Color(0xFFE6ECF5) else Color(0xFF1B1638)

val PanelSurface: Color
    get() = if (AppThemeController.isLightMode) Color(0xFFDCE4F2) else Color(0xFF241E4A)

val BorderHairline: Color
    get() = if (AppThemeController.isLightMode) Color(0xFFCBD5E1) else Color(0xFF352C66)

val GlassBorderLight: Color
    get() = if (AppThemeController.isLightMode) Color(0xFF94A3B8) else Color(0xFF524499)

// Crimson Sakura Burst for Active Seal & Boss HP
val LockdownRed: Color
    get() = if (AppThemeController.isLightMode) Color(0xFFE11D48) else Color(0xFFFF2E93)

val LockdownRedBright: Color
    get() = if (AppThemeController.isLightMode) Color(0xFFF43F5E) else Color(0xFFFF66B2)

val LockdownRedDim: Color
    get() = if (AppThemeController.isLightMode) Color(0xFFFFE4E6) else Color(0xFF330A22)

// Sovereign Mana Cyan & Awakening Jade Accents
val FreeCyan: Color
    get() = if (AppThemeController.isLightMode) Color(0xFF0284C7) else Color(0xFF00E5FF)

val FreeCyanDim: Color
    get() = if (AppThemeController.isLightMode) Color(0xFFE0F2FE) else Color(0xFF062C3D)

val FreeGreen: Color
    get() = if (AppThemeController.isLightMode) Color(0xFF059669) else Color(0xFF00F59B)

val FreeGreenDim: Color
    get() = if (AppThemeController.isLightMode) Color(0xFFD1FAE5) else Color(0xFF053324)

// Imperial S-Rank Gold & Shadow Monarch Violet
val WarningAmber: Color
    get() = if (AppThemeController.isLightMode) Color(0xFFD97706) else Color(0xFFFFC700)

val WarningAmberDim: Color
    get() = if (AppThemeController.isLightMode) Color(0xFFFEF3C7) else Color(0xFF332600)

val RoyalViolet: Color
    get() = if (AppThemeController.isLightMode) Color(0xFF7C3AED) else Color(0xFF9D4EDD)

val RoyalVioletDim: Color
    get() = if (AppThemeController.isLightMode) Color(0xFFEDE9FE) else Color(0xFF240E42)

val TerminalWhite: Color
    get() = if (AppThemeController.isLightMode) Color(0xFF0F172A) else Color(0xFFFDFBFF)

val SteelSlate: Color
    get() = if (AppThemeController.isLightMode) Color(0xFF475569) else Color(0xFFB5A8D9)

val MutedSlate: Color
    get() = if (AppThemeController.isLightMode) Color(0xFF64748B) else Color(0xFF7A6BA3)
