package com.example.service

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

enum class Doomscroll357Phase {
    DISABLED,
    IDLE_READY,
    ALLOWANCE_COUNTING,
    COOLDOWN_LOCKED
}

enum class Doomscroll357Action {
    NONE,
    WARN_ONE_MINUTE_LEFT,
    WARN_FIFTEEN_SECONDS_LEFT,
    SLAM_COOLDOWN_NOW,
    ENFORCE_ACTIVE_COOLDOWN
}

data class Doomscroll357Config(
    val enabled: Boolean = true,
    val wifiOnly: Boolean = true,
    val youtubeSmartClassMode: Boolean = true, // TRUE = YouTube Classes allowed freely, only Shorts/Reels count & lock!
    val allowanceMinutes: Int = 3,
    val cooldownMinutes: Int = 57,
    val monitoredPackages: Set<String> = DEFAULT_MONITORED_PACKAGES
) {
    val allowanceSeconds: Int get() = (allowanceMinutes.coerceIn(1, 30)) * 60
    val cooldownMillis: Long get() = (cooldownMinutes.coerceIn(5, 180)).toLong() * 60_000L

    companion object {
        val YOUTUBE_PACKAGES = setOf(
            "com.google.android.youtube",
            "app.revanced.android.youtube",
            "com.vanced.android.youtube"
        )

        val DEFAULT_MONITORED_PACKAGES = setOf(
            "com.facebook.katana",
            "com.facebook.lite",
            "com.instagram.android",
            "com.zhiliaoapp.musically",
            "com.ss.android.ugc.trill",
            "com.facebook.orca",
            "com.facebook.mlite",
            "com.whatsapp",
            "com.whatsapp.w4b",
            "org.telegram.messenger",
            "com.snapchat.android",
            "com.reddit.frontpage",
            "com.twitter.android",
            "com.twitter.android.lite",
            "com.pinterest"
        )
    }
}

data class Doomscroll357Snapshot(
    val config: Doomscroll357Config = Doomscroll357Config(),
    val phase: Doomscroll357Phase = Doomscroll357Phase.IDLE_READY,
    val usedAllowanceSeconds: Int = 0,
    val cooldownUntilEpochMs: Long = 0L,
    val lastActiveDistractionMs: Long = 0L,
    val lastTriggeredPackage: String = "",
    val warnedOneMinute: Boolean = false,
    val warnedFifteenSeconds: Boolean = false
) {
    fun remainingAllowanceSeconds(): Int {
        return (config.allowanceSeconds - usedAllowanceSeconds).coerceAtLeast(0)
    }

    fun remainingCooldownSeconds(nowMs: Long = System.currentTimeMillis()): Int {
        if (cooldownUntilEpochMs <= nowMs) return 0
        return ((cooldownUntilEpochMs - nowMs + 999L) / 1000L).toInt()
    }

    fun isInCooldown(nowMs: Long = System.currentTimeMillis()): Boolean {
        return cooldownUntilEpochMs > nowMs
    }
}

data class DoomscrollTickResult(
    val snapshot: Doomscroll357Snapshot,
    val action: Doomscroll357Action,
    val isYoutubeShortsOnlyTarget: Boolean = false
)

/**
 * Free-Time 3/57 Anti-Doomscroll Engine:
 * Runs OUTSIDE scheduled Study Hours whenever the device is online (Wi-Fi or Anytime):
 * - Gives a strict 3-minute (customizable) scroll allowance across monitored Social/Chat apps & YouTube Shorts.
 * - Normal YouTube Class/Lecture videos stay 100% exempt when [youtubeSmartClassMode] is ON!
 * - The exact second 3 minutes of distraction scrolling is used up, slams a 57-minute (customizable)
 *   auto-cooldown lock on those distraction apps & YouTube Shorts.
 * - After 57 minutes, the allowance automatically refreshes for the next cycle.
 */
object Doomscroll357Engine {
    private const val PREFS_NAME = "coramin_os_prefs"
    private const val KEY_ENABLED = "doomscroll_357_enabled"
    private const val KEY_WIFI_ONLY = "doomscroll_357_wifi_only"
    private const val KEY_YT_SMART_CLASS = "doomscroll_357_yt_smart_class"
    private const val KEY_ALLOWANCE_MIN = "doomscroll_357_allowance_min"
    private const val KEY_COOLDOWN_MIN = "doomscroll_357_cooldown_min"
    private const val KEY_MONITORED_PKGS = "doomscroll_357_monitored_pkgs"
    private const val KEY_USED_ALLOWANCE_SEC = "doomscroll_357_used_sec"
    private const val KEY_COOLDOWN_UNTIL_MS = "doomscroll_357_cooldown_until_ms"
    private const val KEY_LAST_ACTIVE_DISTRACTION_MS = "doomscroll_357_last_active_ms"
    private const val KEY_LAST_TRIGGERED_PKG = "doomscroll_357_last_pkg"
    private const val KEY_WARNED_1M = "doomscroll_357_warned_1m"
    private const val KEY_WARNED_15S = "doomscroll_357_warned_15s"
    private const val KEY_DEFAULT_WIFI_ONLY_V3 = "doomscroll_357_wifi_only_default_v3"

    // If user stays completely off distraction apps for 15+ minutes without hitting 3m, gently reset their 3m budget
    private const val CLEAN_DECAY_RESET_MS = 15L * 60_000L

    private val _state = MutableStateFlow(Doomscroll357Snapshot())
    val state: StateFlow<Doomscroll357Snapshot> = _state.asStateFlow()

    @Synchronized
    fun loadSnapshot(context: Context, nowMs: Long = System.currentTimeMillis()): Doomscroll357Snapshot {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        var snap = readFromPrefs(prefs, nowMs)
        // Auto-force 3/57 Shield ON whenever Wi-Fi is turned OFF or a Lock System period is active
        if (!snap.config.enabled && shouldAutoForceEnable357(context, prefs, snap, nowMs)) {
            val forcedCfg = snap.config.copy(enabled = true)
            snap = snap.copy(
                config = forcedCfg,
                phase = resolvePhase(true, snap.cooldownUntilEpochMs, snap.usedAllowanceSeconds, false, nowMs)
            )
            persistToPrefs(prefs, snap)
        }
        _state.value = snap
        return snap
    }

    private fun shouldAutoForceEnable357(
        context: Context,
        prefs: SharedPreferences,
        snap: Doomscroll357Snapshot,
        nowMs: Long
    ): Boolean {
        return try {
            val wm = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? android.net.wifi.WifiManager
            val wifiOff = wm == null || !wm.isWifiEnabled
            val hardLockActive = CoraminFocusAccessibilityService.getMaxActiveLockUntilEpochMs(prefs) > nowMs
            val inCooldown = snap.isInCooldown(nowMs)
            wifiOff || hardLockActive || inCooldown
        } catch (_: Throwable) {
            true
        }
    }

    /**
     * Automatically ensures the 3/57 Shield is ENABLED whenever Wi-Fi is turned OFF or the user is at Home.
     * Prevents bypassing the 3/57 Shield by turning off Wi-Fi or disabling the toggle at home.
     */
    @Synchronized
    fun ensureEnabledWhenWifiOffOrAtHome(context: Context): Doomscroll357Snapshot {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val nowMs = System.currentTimeMillis()
        val cur = readFromPrefs(prefs, nowMs)
        if (cur.config.enabled) {
            _state.value = cur
            return cur
        }
        val nextCfg = cur.config.copy(enabled = true)
        val nextSnap = cur.copy(
            config = nextCfg,
            phase = resolvePhase(true, cur.cooldownUntilEpochMs, cur.usedAllowanceSeconds, false, nowMs)
        )
        persistToPrefs(prefs, nextSnap)
        _state.value = nextSnap
        return nextSnap
    }

    /**
     * Ties the 3/57 Shield into the Lock System:
     * - Returns TRUE (Locked — cannot turn off or loosen 3/57 Shield) whenever:
     *   1. Wi-Fi is turned OFF (user might be at home on Mobile Data / offline), OR
     *   2. User is NOT Verified Outside Home (connected to or in range of Home Wi-Fi), OR
     *   3. 3/57 Shield is currently in its 57-minute Cooldown Lock, OR
     *   4. Multi-Day Hard Lock or Study Schedule Lock is active.
     * - Returns FALSE (Unlocked) ONLY when the user is VERIFIED OUTSIDE HOME (Wi-Fi ON + away from Home Router)
     *   and no Multi-Day Hard Lock or active 57m Cooldown is running.
     */
    fun is357ShieldLockedBySystem(context: Context, nowMs: Long = System.currentTimeMillis()): Boolean {
        return try {
            val appCtx = context.applicationContext
            val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val snap = readFromPrefs(prefs, nowMs)
            if (snap.isInCooldown(nowMs)) return true
            if (CoraminFocusAccessibilityService.getMaxActiveLockUntilEpochMs(prefs) > nowMs) return true
            if (CoraminFocusAccessibilityService.isWifiRadioTurnedOff(appCtx)) return true
            if (!CoraminFocusAccessibilityService.isVerifiedOutsideHome(appCtx, prefs)) return true
            false
        } catch (_: Throwable) {
            true
        }
    }

    fun get357ShieldLockStatusLabel(context: Context, nowMs: Long = System.currentTimeMillis()): String {
        return try {
            val appCtx = context.applicationContext
            val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val snap = readFromPrefs(prefs, nowMs)
            when {
                snap.isInCooldown(nowMs) -> "LOCKED • 57M COOLDOWN"
                CoraminFocusAccessibilityService.isWifiRadioTurnedOff(appCtx) -> "WIFI OFF • 3/57 LOCKED ON"
                !CoraminFocusAccessibilityService.isVerifiedOutsideHome(appCtx, prefs) -> "AT HOME • LOCKED ON"
                CoraminFocusAccessibilityService.getMaxActiveLockUntilEpochMs(prefs) > nowMs -> "HARD LOCK • ACTIVE"
                else -> "OUTSIDE • UNLOCKED"
            }
        } catch (_: Throwable) {
            "LOCKED ON"
        }
    }

    @Synchronized
    fun updateConfig(context: Context, transform: (Doomscroll357Config) -> Doomscroll357Config): Doomscroll357Snapshot {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val nowMs = System.currentTimeMillis()
        val cur = readFromPrefs(prefs, nowMs)
        val lockedBySystem = is357ShieldLockedBySystem(context, nowMs)
        val rawNext = transform(cur.config)
        val nextCfg = rawNext.let {
            val safeEnabled = if (lockedBySystem) true else it.enabled
            val safeAllow = if (lockedBySystem) minOf(it.allowanceMinutes, cur.config.allowanceMinutes) else it.allowanceMinutes
            val safeCool = if (lockedBySystem) maxOf(it.cooldownMinutes, cur.config.cooldownMinutes) else it.cooldownMinutes
            val safePkgs = if (lockedBySystem) (cur.config.monitoredPackages + it.monitoredPackages) else it.monitoredPackages
            it.copy(
                enabled = safeEnabled,
                allowanceMinutes = safeAllow.coerceIn(1, 30),
                cooldownMinutes = safeCool.coerceIn(5, 180),
                monitoredPackages = safePkgs
            )
        }
        val nextSnap = cur.copy(
            config = nextCfg,
            phase = resolvePhase(nextCfg.enabled, cur.cooldownUntilEpochMs, cur.usedAllowanceSeconds, false, nowMs)
        )
        persistToPrefs(prefs, nextSnap)
        _state.value = nextSnap
        return nextSnap
    }

    @Synchronized
    fun toggleMonitoredPackage(context: Context, packageName: String, monitored: Boolean): Doomscroll357Snapshot {
        val lockedBySystem = is357ShieldLockedBySystem(context)
        if (!monitored && lockedBySystem) {
            return loadSnapshot(context)
        }
        return updateConfig(context) { cfg ->
            val mutable = cfg.monitoredPackages.toMutableSet()
            if (monitored) mutable.add(packageName) else mutable.remove(packageName)
            cfg.copy(monitoredPackages = mutable)
        }
    }

    @Synchronized
    fun resetAllowanceIfNotLocked(context: Context): Doomscroll357Snapshot {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val nowMs = System.currentTimeMillis()
        val cur = readFromPrefs(prefs, nowMs)
        if (cur.isInCooldown(nowMs)) return cur
        val reset = cur.copy(
            usedAllowanceSeconds = 0,
            warnedOneMinute = false,
            warnedFifteenSeconds = false,
            phase = if (cur.config.enabled) Doomscroll357Phase.IDLE_READY else Doomscroll357Phase.DISABLED
        )
        persistToPrefs(prefs, reset)
        _state.value = reset
        return reset
    }

    /**
     * Checks whether the current foreground [packageName] (plus [isYoutubeShortsVisible] when on YouTube)
     * counts as a distraction target under the Free-Time 3/57 Guard.
     *
     * Returns Pair(isTargetDistraction, isYoutubeShortsOnlyTarget):
     * - YouTube Class / Normal video with youtubeSmartClassMode=true -> (false, false) => SAFE & ALLOWED!
     * - YouTube Shorts with youtubeSmartClassMode=true -> (true, true) => Counts & locks Shorts only!
     * - Facebook / Instagram / TikTok / Chat in monitoredPackages -> (true, false) => Counts & locks full app!
     */
    fun classifyForegroundTarget(
        config: Doomscroll357Config,
        packageName: String,
        isYoutubeShortsVisible: Boolean
    ): Pair<Boolean, Boolean> {
        val cleanPkg = packageName.trim()
        if (cleanPkg.isBlank()) return false to false
        val lower = cleanPkg.lowercase(Locale.US)

        // Never lock self, Android OS, Settings, Launcher, Dialer, or essential Chrome browser under 3/57
        if (lower == "android" ||
            lower == "com.example" ||
            lower.startsWith("com.aistudio.") ||
            lower.contains("systemui") ||
            lower.contains("settings") ||
            lower.contains("launcher") ||
            lower.contains("dialer") ||
            lower.contains("incallui") ||
            lower.contains("telecom") ||
            lower.contains("packageinstaller") ||
            lower == "com.android.chrome" ||
            lower == "com.google.android.apps.chrome"
        ) {
            return false to false
        }

        if (cleanPkg in Doomscroll357Config.YOUTUBE_PACKAGES) {
            return if (config.youtubeSmartClassMode) {
                // Smart Class Mode: ONLY YouTube Shorts/Reels triggers 3/57; normal lecture videos stay 100% free!
                isYoutubeShortsVisible to true
            } else {
                // Full YouTube explicitly added to monitored list
                (cleanPkg in config.monitoredPackages) to false
            }
        }

        return (cleanPkg in config.monitoredPackages) to false
    }

    /**
     * Pure deterministic evaluation step (unit-testable & called by AccessibilityService).
     */
    fun evaluateStep(
        current: Doomscroll357Snapshot,
        foregroundPackage: String,
        isYoutubeShortsVisible: Boolean,
        isOnlineConditionMet: Boolean,
        deltaSeconds: Int,
        nowMs: Long
    ): DoomscrollTickResult {
        val cfg = current.config
        if (!cfg.enabled) {
            return DoomscrollTickResult(
                snapshot = current.copy(phase = Doomscroll357Phase.DISABLED),
                action = Doomscroll357Action.NONE
            )
        }

        // 1. Auto-expire finished 57m cooldown cleanly
        var working = current
        if (working.cooldownUntilEpochMs > 0L && nowMs >= working.cooldownUntilEpochMs) {
            working = working.copy(
                cooldownUntilEpochMs = 0L,
                usedAllowanceSeconds = 0,
                warnedOneMinute = false,
                warnedFifteenSeconds = false,
                phase = Doomscroll357Phase.IDLE_READY
            )
        }

        // 2. If Wi-Fi / Online condition isn't met, pause counting (do not falsely punish offline usage)
        if (!isOnlineConditionMet) {
            val pausedPhase = if (working.isInCooldown(nowMs)) {
                Doomscroll357Phase.COOLDOWN_LOCKED
            } else {
                Doomscroll357Phase.IDLE_READY
            }
            return DoomscrollTickResult(
                snapshot = working.copy(phase = pausedPhase),
                action = Doomscroll357Action.NONE
            )
        }

        val (isDistraction, isYtShortsOnly) = classifyForegroundTarget(
            config = cfg,
            packageName = foregroundPackage,
            isYoutubeShortsVisible = isYoutubeShortsVisible
        )

        // 3. If currently locked in 57m Cooldown -> enforce block immediately on any monitored target!
        if (working.isInCooldown(nowMs)) {
            val lockedSnap = working.copy(
                phase = Doomscroll357Phase.COOLDOWN_LOCKED,
                lastTriggeredPackage = if (isDistraction) foregroundPackage else working.lastTriggeredPackage
            )
            val action = if (isDistraction) {
                Doomscroll357Action.ENFORCE_ACTIVE_COOLDOWN
            } else {
                Doomscroll357Action.NONE
            }
            return DoomscrollTickResult(
                snapshot = lockedSnap,
                action = action,
                isYoutubeShortsOnlyTarget = isYtShortsOnly
            )
        }

        // 4. User is NOT in a distraction app (e.g., on Home Screen, Study PDF, or watching YouTube Class!)
        if (!isDistraction) {
            val elapsedSinceLastClean = (nowMs - working.lastActiveDistractionMs).coerceAtLeast(0L)
            val shouldDecayReset = working.usedAllowanceSeconds > 0 &&
                working.lastActiveDistractionMs > 0L &&
                elapsedSinceLastClean >= CLEAN_DECAY_RESET_MS
            val idleSnap = if (shouldDecayReset) {
                working.copy(
                    usedAllowanceSeconds = 0,
                    warnedOneMinute = false,
                    warnedFifteenSeconds = false,
                    phase = Doomscroll357Phase.IDLE_READY
                )
            } else {
                working.copy(phase = Doomscroll357Phase.IDLE_READY)
            }
            return DoomscrollTickResult(snapshot = idleSnap, action = Doomscroll357Action.NONE)
        }

        // 5. User IS actively inside a monitored Social/Chat app or YouTube Shorts -> burn 3m allowance!
        val safeDelta = deltaSeconds.coerceIn(0, 10)
        val nextUsed = (working.usedAllowanceSeconds + safeDelta).coerceAtMost(cfg.allowanceSeconds)
        val remaining = (cfg.allowanceSeconds - nextUsed).coerceAtLeast(0)

        if (remaining <= 0) {
            // 3-minute scroll allowance exhausted -> SLAM 57-MINUTE COOLDOWN LOCK!
            val lockedSnap = working.copy(
                phase = Doomscroll357Phase.COOLDOWN_LOCKED,
                usedAllowanceSeconds = 0,
                cooldownUntilEpochMs = nowMs + cfg.cooldownMillis,
                lastActiveDistractionMs = nowMs,
                lastTriggeredPackage = foregroundPackage,
                warnedOneMinute = false,
                warnedFifteenSeconds = false
            )
            return DoomscrollTickResult(
                snapshot = lockedSnap,
                action = Doomscroll357Action.SLAM_COOLDOWN_NOW,
                isYoutubeShortsOnlyTarget = isYtShortsOnly
            )
        }

        var nextWarn1m = working.warnedOneMinute
        var nextWarn15s = working.warnedFifteenSeconds
        var action = Doomscroll357Action.NONE

        if (!nextWarn15s && remaining <= 15 && cfg.allowanceSeconds >= 60) {
            nextWarn15s = true
            nextWarn1m = true
            action = Doomscroll357Action.WARN_FIFTEEN_SECONDS_LEFT
        } else if (!nextWarn1m && remaining <= 60 && cfg.allowanceSeconds >= 120) {
            nextWarn1m = true
            action = Doomscroll357Action.WARN_ONE_MINUTE_LEFT
        }

        val countingSnap = working.copy(
            phase = Doomscroll357Phase.ALLOWANCE_COUNTING,
            usedAllowanceSeconds = nextUsed,
            lastActiveDistractionMs = nowMs,
            lastTriggeredPackage = foregroundPackage,
            warnedOneMinute = nextWarn1m,
            warnedFifteenSeconds = nextWarn15s
        )
        return DoomscrollTickResult(
            snapshot = countingSnap,
            action = action,
            isYoutubeShortsOnlyTarget = isYtShortsOnly
        )
    }

    @Synchronized
    fun tickAndPersist(
        context: Context,
        foregroundPackage: String,
        isYoutubeShortsVisible: Boolean,
        isOnlineConditionMet: Boolean,
        deltaSeconds: Int,
        nowMs: Long = System.currentTimeMillis()
    ): DoomscrollTickResult {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val cur = readFromPrefs(prefs, nowMs)
        val result = evaluateStep(
            current = cur,
            foregroundPackage = foregroundPackage,
            isYoutubeShortsVisible = isYoutubeShortsVisible,
            isOnlineConditionMet = isOnlineConditionMet,
            deltaSeconds = deltaSeconds,
            nowMs = nowMs
        )
        if (result.snapshot != cur) {
            persistToPrefs(prefs, result.snapshot)
        }
        _state.value = result.snapshot
        return result
    }

    fun formatMinSec(totalSeconds: Int): String {
        val safe = totalSeconds.coerceAtLeast(0)
        val m = safe / 60
        val s = safe % 60
        return String.format(Locale.US, "%02d:%02d", m, s)
    }

    private fun readFromPrefs(prefs: SharedPreferences, nowMs: Long): Doomscroll357Snapshot {
        val enabled = prefs.getBoolean(KEY_ENABLED, true)
        if (!prefs.getBoolean(KEY_DEFAULT_WIFI_ONLY_V3, false)) {
            prefs.edit()
                .putBoolean(KEY_WIFI_ONLY, true)
                .putBoolean(KEY_DEFAULT_WIFI_ONLY_V3, true)
                .apply()
        }
        val wifiOnly = prefs.getBoolean(KEY_WIFI_ONLY, true)
        val ytSmart = prefs.getBoolean(KEY_YT_SMART_CLASS, true)
        val allowMin = prefs.getInt(KEY_ALLOWANCE_MIN, 3).coerceIn(1, 30)
        val coolMin = prefs.getInt(KEY_COOLDOWN_MIN, 57).coerceIn(5, 180)
        val monitored = prefs.getStringSet(KEY_MONITORED_PKGS, null)
            ?.toSet()
            ?: Doomscroll357Config.DEFAULT_MONITORED_PACKAGES

        val usedSec = prefs.getInt(KEY_USED_ALLOWANCE_SEC, 0).coerceAtLeast(0)
        val rawCooldownUntil = prefs.getLong(KEY_COOLDOWN_UNTIL_MS, 0L)
        val cooldownUntil = if (rawCooldownUntil > nowMs) rawCooldownUntil else 0L
        val lastActiveMs = prefs.getLong(KEY_LAST_ACTIVE_DISTRACTION_MS, 0L)
        val lastPkg = prefs.getString(KEY_LAST_TRIGGERED_PKG, "") ?: ""
        val warned1m = prefs.getBoolean(KEY_WARNED_1M, false)
        val warned15s = prefs.getBoolean(KEY_WARNED_15S, false)

        val cfg = Doomscroll357Config(
            enabled = enabled,
            wifiOnly = wifiOnly,
            youtubeSmartClassMode = ytSmart,
            allowanceMinutes = allowMin,
            cooldownMinutes = coolMin,
            monitoredPackages = monitored
        )
        val isRecentlyDistracted = lastActiveMs > 0L && (nowMs - lastActiveMs) <= 5_000L
        val phase = resolvePhase(enabled, cooldownUntil, usedSec, isRecentlyDistracted, nowMs)
        return Doomscroll357Snapshot(
            config = cfg,
            phase = phase,
            usedAllowanceSeconds = if (cooldownUntil > nowMs) 0 else usedSec,
            cooldownUntilEpochMs = cooldownUntil,
            lastActiveDistractionMs = lastActiveMs,
            lastTriggeredPackage = lastPkg,
            warnedOneMinute = warned1m,
            warnedFifteenSeconds = warned15s
        )
    }

    private fun persistToPrefs(prefs: SharedPreferences, snap: Doomscroll357Snapshot) {
        prefs.edit()
            .putBoolean(KEY_ENABLED, snap.config.enabled)
            .putBoolean(KEY_WIFI_ONLY, snap.config.wifiOnly)
            .putBoolean(KEY_YT_SMART_CLASS, snap.config.youtubeSmartClassMode)
            .putInt(KEY_ALLOWANCE_MIN, snap.config.allowanceMinutes)
            .putInt(KEY_COOLDOWN_MIN, snap.config.cooldownMinutes)
            .putStringSet(KEY_MONITORED_PKGS, snap.config.monitoredPackages.toSet())
            .putInt(KEY_USED_ALLOWANCE_SEC, snap.usedAllowanceSeconds)
            .putLong(KEY_COOLDOWN_UNTIL_MS, snap.cooldownUntilEpochMs)
            .putLong(KEY_LAST_ACTIVE_DISTRACTION_MS, snap.lastActiveDistractionMs)
            .putString(KEY_LAST_TRIGGERED_PKG, snap.lastTriggeredPackage)
            .putBoolean(KEY_WARNED_1M, snap.warnedOneMinute)
            .putBoolean(KEY_WARNED_15S, snap.warnedFifteenSeconds)
            .apply()
    }

    private fun resolvePhase(
        enabled: Boolean,
        cooldownUntilMs: Long,
        usedSec: Int,
        isCurrentlyDistracted: Boolean,
        nowMs: Long
    ): Doomscroll357Phase {
        return when {
            !enabled -> Doomscroll357Phase.DISABLED
            cooldownUntilMs > nowMs -> Doomscroll357Phase.COOLDOWN_LOCKED
            isCurrentlyDistracted && usedSec > 0 -> Doomscroll357Phase.ALLOWANCE_COUNTING
            else -> Doomscroll357Phase.IDLE_READY
        }
    }
}
