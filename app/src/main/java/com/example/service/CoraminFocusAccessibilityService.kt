package com.example.service

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityManager
import android.widget.Toast
import com.example.MainActivity
import com.example.audio.SoundEngine
import com.example.data.LockPhase
import java.time.LocalTime

/**
 * Real OS-Level Accessibility Blocker Service (AppBlock / Stay Focused / Regain Premium equivalent).
 * - Surgically blocks YouTube Shorts (`reel_recycler`, `shorts`) while allowing educational YouTube videos.
 * - Blocks Instagram Reels, TikTok feeds, Facebook Watch, and custom blacklisted apps during 57m Focus
 *   or active recurring study schedules (Morning 06:00-08:00, Afternoon 14:00-17:00, Night 20:00-23:00).
 */
class CoraminFocusAccessibilityService : AccessibilityService() {

    private var lastInterceptTimestampMs: Long = 0L

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        val pkg = event.packageName?.toString() ?: return

        // Never block our own app or system settings/permission dialogs/keyboards
        if (pkg == applicationContext.packageName ||
            pkg.startsWith("com.android.systemui") ||
            pkg.startsWith("com.android.settings") ||
            pkg.contains("inputmethod") ||
            pkg.contains("keyboard") ||
            pkg.contains("launcher")
        ) {
            return
        }

        val prefs = applicationContext.getSharedPreferences("coramin_os_prefs", Context.MODE_PRIVATE)
        val blockYoutubeShorts = prefs.getBoolean(KEY_BLOCK_YOUTUBE_SHORTS, true)
        val blockInstagramReels = prefs.getBoolean(KEY_BLOCK_INSTAGRAM_REELS, true)
        val blockTikTok = prefs.getBoolean(KEY_BLOCK_TIKTOK, true)
        val blockFacebook = prefs.getBoolean(KEY_BLOCK_FACEBOOK, true)

        val isEnforcedNow = isFocusLockOrScheduleActive(prefs)
        if (!isEnforcedNow) return

        val nowMs = System.currentTimeMillis()
        if (nowMs - lastInterceptTimestampMs < 1400L) return

        // 1. Surgical YouTube Shorts Blocker (Allows normal educational videos, blocks Shorts player!)
        if (pkg == "com.google.android.youtube" && blockYoutubeShorts) {
            val root = rootInActiveWindow
            if (isYoutubeShortsActive(root, event)) {
                lastInterceptTimestampMs = nowMs
                performGlobalAction(GLOBAL_ACTION_BACK)
                SoundEngine.triggerViolationSiren(2)
                Toast.makeText(
                    applicationContext,
                    "🛡️ Coramin Shield: YouTube Shorts Blocked! Study lectures only.",
                    Toast.LENGTH_SHORT
                ).show()
                incrementBlockedCounter(prefs)
            }
            return
        }

        // 2. Surgical Instagram Reels & Feed Blocker
        if (pkg == "com.instagram.android" && blockInstagramReels) {
            val root = rootInActiveWindow
            if (isInstagramReelsActive(root, event)) {
                lastInterceptTimestampMs = nowMs
                performGlobalAction(GLOBAL_ACTION_BACK)
                SoundEngine.triggerViolationSiren(2)
                Toast.makeText(
                    applicationContext,
                    "🛡️ Coramin Shield: Instagram Reels Blocked!",
                    Toast.LENGTH_SHORT
                ).show()
                incrementBlockedCounter(prefs)
                return
            }
        }

        // 3. Full App Blocker for TikTok, Facebook, Instagram, or user's custom blacklisted packages
        val customBlacklist = (prefs.getString("blacklisted_apps", "") ?: "")
            .split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() && it != "com.google.android.youtube" }

        val shouldBlockWholeApp =
            (blockTikTok && (pkg == "com.zhiliaoapp.musically" || pkg == "com.ss.android.ugc.trill")) ||
                (blockFacebook && (pkg == "com.facebook.katana" || pkg == "com.facebook.lite")) ||
                (blockInstagramReels && pkg == "com.instagram.android") ||
                customBlacklist.any { pkg.equals(it, ignoreCase = true) }

        if (shouldBlockWholeApp) {
            lastInterceptTimestampMs = nowMs
            incrementBlockedCounter(prefs)
            SoundEngine.triggerViolationSiren(2)
            performGlobalAction(GLOBAL_ACTION_BACK)
            val launchIntent = Intent(applicationContext, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                putExtra(EXTRA_INTERCEPTED_PACKAGE, pkg)
            }
            runCatching { applicationContext.startActivity(launchIntent) }
            Toast.makeText(
                applicationContext,
                "🔒 57/3 Strict Lock: $pkg is blocked during Study Hours!",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    private fun isYoutubeShortsActive(
        root: AccessibilityNodeInfo?,
        event: AccessibilityEvent
    ): Boolean {
        val cls = event.className?.toString().orEmpty()
        if (cls.contains("ReelWatchActivity", ignoreCase = true) ||
            cls.contains("Shorts", ignoreCase = true)
        ) {
            return true
        }
        if (root == null) return false

        val shortsViewIds = listOf(
            "com.google.android.youtube:id/reel_recycler",
            "com.google.android.youtube:id/reel_player_page_container",
            "com.google.android.youtube:id/reel_watch_fragment_root",
            "com.google.android.youtube:id/shorts_player_container"
        )
        for (id in shortsViewIds) {
            val nodes = runCatching { root.findAccessibilityNodeInfosByViewId(id) }.getOrNull()
            if (!nodes.isNullOrEmpty()) return true
        }
        return false
    }

    private fun isInstagramReelsActive(
        root: AccessibilityNodeInfo?,
        event: AccessibilityEvent
    ): Boolean {
        val cls = event.className?.toString().orEmpty()
        if (cls.contains("Clips", ignoreCase = true) || cls.contains("Reel", ignoreCase = true)) {
            return true
        }
        if (root == null) return false
        val reelsViewIds = listOf(
            "com.instagram.android:id/clips_viewer_view_pager",
            "com.instagram.android:id/reel_viewer_root"
        )
        for (id in reelsViewIds) {
            val nodes = runCatching { root.findAccessibilityNodeInfosByViewId(id) }.getOrNull()
            if (!nodes.isNullOrEmpty()) return true
        }
        return false
    }

    private fun isFocusLockOrScheduleActive(prefs: android.content.SharedPreferences): Boolean {
        val snapshot = LockdownForegroundService.serviceState.value
        if (snapshot.lockPhase == LockPhase.FREE_WINDOW_3M) {
            // Respect the 3-minute break window
            return false
        }
        if (snapshot.isServiceRunning && snapshot.lockPhase == LockPhase.HARD_LOCK_57M) {
            return true
        }

        val now = LocalTime.now()
        val hour = now.hour
        val morningOn = prefs.getBoolean(KEY_SCHEDULE_MORNING, true)
        val afternoonOn = prefs.getBoolean(KEY_SCHEDULE_AFTERNOON, true)
        val nightOn = prefs.getBoolean(KEY_SCHEDULE_NIGHT, true)

        if (morningOn && hour in 6..7) return true
        if (afternoonOn && hour in 14..16) return true
        if (nightOn && hour in 20..22) return true

        return snapshot.lockPhase == LockPhase.HARD_LOCK_57M
    }

    private fun incrementBlockedCounter(prefs: android.content.SharedPreferences) {
        val current = prefs.getInt(KEY_TOTAL_BLOCKED_INTERCEPTS, 0)
        prefs.edit().putInt(KEY_TOTAL_BLOCKED_INTERCEPTS, current + 1).apply()
    }

    override fun onInterrupt() {
        // No-op
    }

    companion object {
        const val KEY_STRICT_MODE = "strict_mode_enabled"
        const val KEY_BLOCK_YOUTUBE_SHORTS = "block_youtube_shorts"
        const val KEY_BLOCK_INSTAGRAM_REELS = "block_instagram_reels"
        const val KEY_BLOCK_TIKTOK = "block_tiktok_feed"
        const val KEY_BLOCK_FACEBOOK = "block_facebook_watch"
        const val KEY_SCHEDULE_MORNING = "schedule_morning_enabled"
        const val KEY_SCHEDULE_AFTERNOON = "schedule_afternoon_enabled"
        const val KEY_SCHEDULE_NIGHT = "schedule_night_enabled"
        const val KEY_TOTAL_BLOCKED_INTERCEPTS = "total_blocked_intercepts"
        const val EXTRA_INTERCEPTED_PACKAGE = "extra_intercepted_package"

        fun isAccessibilityServiceEnabled(context: Context): Boolean {
            return try {
                val am = context.getSystemService(Context.ACCESSIBILITY_SERVICE) as? AccessibilityManager
                val enabledServices = am?.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
                val pkg = context.packageName
                enabledServices?.any { info ->
                    info.resolveInfo?.serviceInfo?.packageName == pkg
                } == true ||
                    (Settings.Secure.getString(
                        context.contentResolver,
                        Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
                    )?.contains(pkg) == true)
            } catch (_: Throwable) {
                false
            }
        }

        fun openAccessibilitySettings(context: Context) {
            try {
                val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
            } catch (_: Throwable) {
                Toast.makeText(
                    context,
                    "Open Android Settings → Accessibility → Coramin OS to enable blocker",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }
}
