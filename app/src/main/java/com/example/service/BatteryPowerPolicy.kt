package com.example.service

import kotlin.math.abs

/**
 * Pure, deterministic OS-cooperative battery & wakeup scheduling policy.
 * Coordinates Accessibility heartbeat, Foreground Service cadence, and Floating Quiz ticks
 * with Android screen state, active study schedules, and 3/57 doomscroll state
 * to eliminate idle wakeups and screen-off battery drain with zero loss of blocking speed.
 */
object BatteryPowerPolicy {

    const val SCREEN_OFF_DEEP_SLEEP_MS = 30_000L

    /**
     * Determines the next delay for [CoraminFocusAccessibilityService]'s background heartbeat.
     * Note: App-switch events still arrive at 0ms via AccessibilityEvent regardless of this interval.
     */
    fun computeAccessibilityHeartbeatDelayMs(
        screenOn: Boolean,
        isStudyScheduleActive: Boolean,
        isDoomscroll357Enabled: Boolean,
        isDoomscrollCountingFast: Boolean,
        isDoomscrollInCooldown: Boolean
    ): Long {
        if (!screenOn) return SCREEN_OFF_DEEP_SLEEP_MS
        return when {
            isStudyScheduleActive -> 3_000L
            isDoomscroll357Enabled && isDoomscrollCountingFast -> 1_000L
            isDoomscroll357Enabled && isDoomscrollInCooldown -> 2_500L
            isDoomscroll357Enabled -> 5_000L
            else -> 10_000L
        }
    }

    /**
     * Determines the loop delay for [LockdownForegroundService].
     * - Screen OFF: sleeps 30s (AlarmManager handles exact habit wakeups).
     * - Study Schedule ON + Accessibility ON: exact 1s precision for 57/3 timer & study tracking.
     * - Study Schedule ON + Accessibility OFF: 500ms fallback polling via UsageStats.
     * - Outside Study Schedule + Accessibility ON: 5s low-power cadence (5x fewer wakeups).
     * - Outside Study Schedule + Accessibility OFF: 2s anti-tamper fallback cadence.
     */
    fun computeForegroundServiceDelayMs(
        screenOn: Boolean,
        isAccessibilityActive: Boolean,
        isStudyScheduleEngaged: Boolean
    ): Long {
        if (!screenOn) return SCREEN_OFF_DEEP_SLEEP_MS
        return when {
            isStudyScheduleEngaged && isAccessibilityActive -> 1_000L
            isStudyScheduleEngaged && !isAccessibilityActive -> 500L
            !isStudyScheduleEngaged && isAccessibilityActive -> 5_000L
            else -> 2_000L
        }
    }

    /**
     * Determines the tick delay for [com.example.floating.FloatingQuizPacerController].
     * Returns `-1L` when the runnable should STOP completely (0 wakeups while paused/finished/hidden).
     * Returns `200L` (5fps) while actively running on an interactive display (2x lower CPU/GPU vs 100ms).
     * Returns `2_000L` while screen is off so time stays synced without burning GPU redraws.
     */
    fun computeQuizPacerTickDelayMs(
        screenOn: Boolean,
        isFloatingVisible: Boolean,
        isRunning: Boolean,
        isFinished: Boolean
    ): Long {
        if (!isFloatingVisible || !isRunning || isFinished) return -1L
        if (!screenOn) return 2_000L
        return 200L
    }

    /**
     * Pure check to skip redundant Canvas redraws when floating ring state hasn't visibly changed.
     */
    fun shouldInvalidateClockRing(
        prevFraction: Float,
        newFraction: Float,
        prevText: String,
        newText: String,
        prevStatusOrdinal: Int,
        newStatusOrdinal: Int,
        prevAccent: Int,
        newAccent: Int,
        prevAlpha: Int,
        newAlpha: Int
    ): Boolean {
        return prevText != newText ||
            prevStatusOrdinal != newStatusOrdinal ||
            prevAccent != newAccent ||
            prevAlpha != newAlpha ||
            abs(prevFraction - newFraction) >= 0.002f
    }
}
