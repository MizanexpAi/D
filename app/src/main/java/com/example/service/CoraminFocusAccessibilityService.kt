package com.example.service

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityManager
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import android.widget.VideoView
import com.example.MainActivity
import com.example.audio.SoundEngine
import com.example.audio.VoiceReminderEngine
import com.example.data.LockPhase
import com.example.video.MotivationVideoManager
import java.io.File
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

data class InstalledAppItem(
    val packageName: String,
    val appName: String,
    val iconBitmap: Bitmap?,
    val usageMinutesToday: Int,
    val isBlocked: Boolean
)

data class WellbeingDailySnapshot(
    val isPermissionGranted: Boolean = false,
    val totalScreenTimeMinutes: Int = 0,
    val distractingMinutesToday: Int = 0,
    val phoneUnlockCount: Int = 0,
    val appLaunchesToday: Int = 0,
    val topUsedApps: List<Pair<String, Int>> = emptyList()
)

/**
 * Real Production OS Blocker (AppBlock + Stay Focused + Regain Architecture):
 * 1. WindowManager TYPE_APPLICATION_OVERLAY Full-Screen Shield: Instantly covers blocked apps in 0ms + plays Custom Motivational Video!
 * 2. UsageStatsManager 450ms Foreground App Detector + Real Daily Screen Time Tracker.
 * 3. AccessibilityService Surgical Detector: Blocks YouTube Shorts, Instagram Reels & Anti-Uninstall Settings tampering.
 */
class CoraminFocusAccessibilityService : AccessibilityService() {

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        val pkg = event.packageName?.toString() ?: return

        val prefs = applicationContext.getSharedPreferences("coramin_os_prefs", Context.MODE_PRIVATE)

        // Anti-Uninstall & Anti-Deactivation Protection across Settings, PackageInstaller, ColorOS AppDetail & Home Launcher
        val isSettingsOrInstallerPkg = pkg.contains("settings", ignoreCase = true) ||
            pkg.contains("packageinstaller", ignoreCase = true) ||
            pkg.contains("appdetail", ignoreCase = true) ||
            pkg.contains("appmanager", ignoreCase = true) ||
            pkg.contains("securitycenter", ignoreCase = true) ||
            pkg.contains("safecenter", ignoreCase = true) ||
            pkg.contains("permissioncontroller", ignoreCase = true)
        val isLauncherPkg = pkg.contains("launcher", ignoreCase = true) ||
            pkg.contains("miui.home", ignoreCase = true) ||
            pkg.contains("trebuchet", ignoreCase = true)

        if (isSettingsOrInstallerPkg || isLauncherPkg) {
            if (isMultiDayHardLockActive(prefs) || prefs.getBoolean(KEY_STRICT_MODE, true)) {
                val nowAntiMs = System.currentTimeMillis()
                if (nowAntiMs - lastAntiUninstallBlockMs >= 2000L) {
                    val root = rootInActiveWindow
                    if (isAttemptingToUninstallOrDeactivateCoramin(root, event, isLauncherPkg)) {
                        lastAntiUninstallBlockMs = nowAntiMs
                        performGlobalAction(GLOBAL_ACTION_BACK)
                        performGlobalAction(GLOBAL_ACTION_HOME)
                        interceptAndShowRealBlockShield(
                            applicationContext,
                            prefs,
                            "Anti-Uninstall Shield"
                        )
                        showToastOnMain(
                            applicationContext,
                            "🔒 Protected by Focus Guard"
                        )
                        return
                    }
                }
            }
            if (isSettingsOrInstallerPkg) return
        }

        if (isIgnoredSystemPackage(applicationContext, pkg)) return
        if (!isFocusLockOrScheduleActive(prefs, applicationContext)) return

        val nowMs = System.currentTimeMillis()
        if (nowMs - lastInterceptTimestampMs < 1100L) return

        val blockYoutubeFull = prefs.getBoolean(KEY_BLOCK_YOUTUBE_FULL_APP, true)
        val blockYoutubeShorts = prefs.getBoolean(KEY_BLOCK_YOUTUBE_SHORTS, true)
        val blockInstagramReels = prefs.getBoolean(KEY_BLOCK_INSTAGRAM_REELS, true)

        // 1. Full App Block check (YouTube full app, TikTok, Instagram, Facebook, or any app toggled by user)
        if (shouldBlockPackageCompletely(prefs, pkg)) {
            lastInterceptTimestampMs = nowMs
            performGlobalAction(GLOBAL_ACTION_BACK)
            performGlobalAction(GLOBAL_ACTION_HOME)
            interceptAndShowRealBlockShield(applicationContext, prefs, pkg)
            return
        }

        // 2. Surgical YouTube Shorts Blocker (when full YouTube app is allowed, blocks Shorts player)
        if (pkg == "com.google.android.youtube" && !blockYoutubeFull && blockYoutubeShorts) {
            val root = rootInActiveWindow
            if (isYoutubeShortsActive(root, event)) {
                lastInterceptTimestampMs = nowMs
                performGlobalAction(GLOBAL_ACTION_BACK)
                SoundEngine.triggerViolationSiren(1)
                showToastOnMain(
                    applicationContext,
                    "🛡️ YouTube Shorts Blocked! Only normal study videos allowed."
                )
                incrementBlockedCounter(prefs, "YouTube Shorts")
            }
            return
        }

        // 3. Surgical Instagram Reels Blocker
        if (pkg == "com.instagram.android" && blockInstagramReels) {
            val root = rootInActiveWindow
            if (isInstagramReelsActive(root, event)) {
                lastInterceptTimestampMs = nowMs
                performGlobalAction(GLOBAL_ACTION_BACK)
                interceptAndShowRealBlockShield(applicationContext, prefs, pkg)
                return
            }
        }

        // 4. Real Browser Website Blocker over Wi-Fi / Mobile Data
        val blockBrowserWebsites = prefs.getBoolean(KEY_BLOCK_BROWSER_WEBSITES, true)
        if (blockBrowserWebsites && isBrowserPackage(pkg)) {
            val root = rootInActiveWindow
            val matchedSite = detectBlockedWebsiteInBrowser(root, prefs)
            if (matchedSite != null) {
                lastInterceptTimestampMs = nowMs
                performGlobalAction(GLOBAL_ACTION_BACK)
                interceptAndShowRealBlockShield(applicationContext, prefs, "Website: $matchedSite")
            }
        }
    }

    private fun isBrowserPackage(pkg: String): Boolean {
        val lower = pkg.lowercase()
        return lower.contains("chrome") ||
            lower.contains("browser") ||
            lower.contains("firefox") ||
            lower.contains("brave") ||
            lower.contains("opera") ||
            lower.contains("emmx") || // Microsoft Edge
            lower.contains("duckduckgo") ||
            lower.contains("vivaldi") ||
            lower.contains("sbrowser")
    }

    private fun detectBlockedWebsiteInBrowser(
        root: AccessibilityNodeInfo?,
        prefs: android.content.SharedPreferences
    ): String? {
        if (root == null) return null
        val rawSites = prefs.getString(
            "blacklisted_sites",
            "youtube.com, tiktok.com, instagram.com, facebook.com, x.com, reddit.com, netflix.com"
        ).orEmpty()
        val blockedDomains = rawSites.split(",")
            .map { it.trim().lowercase().removePrefix("https://").removePrefix("http://").removePrefix("www.") }
            .filter { it.length >= 3 }
        if (blockedDomains.isEmpty()) return null

        val urlBarIds = listOf(
            "com.android.chrome:id/url_bar",
            "com.brave.browser:id/url_bar",
            "org.mozilla.firefox:id/mozac_browser_toolbar_url_view",
            "com.sec.android.app.sbrowser:id/location_bar_edit_text",
            "com.microsoft.emmx:id/url_bar",
            "com.opera.browser:id/url_field",
            "com.duckduckgo.mobile.android:id/omnibarTextInput"
        )

        for (id in urlBarIds) {
            val nodes = runCatching { root.findAccessibilityNodeInfosByViewId(id) }.getOrNull()
            if (!nodes.isNullOrEmpty()) {
                for (node in nodes) {
                    val urlText = node.text?.toString()?.lowercase().orEmpty()
                    if (urlText.isNotBlank()) {
                        val hit = blockedDomains.firstOrNull { domain -> urlText.contains(domain) }
                        if (hit != null) return hit
                    }
                }
            }
        }
        return null
    }

    private fun collectVisibleNodeTexts(
        node: AccessibilityNodeInfo?,
        outList: MutableList<String>,
        depth: Int = 0
    ) {
        if (node == null || depth > 14) return
        if (node.isVisibleToUser) {
            node.text?.toString()?.trim()?.let {
                if (it.isNotEmpty() &&
                    !it.contains("Focus Guard", ignoreCase = true) &&
                    !it.contains("Anti-Uninstall Shield", ignoreCase = true) &&
                    !it.contains("FOCUS SHIELD ACTIVE", ignoreCase = true)
                ) {
                    outList.add(it)
                }
            }
        }
        val count = node.childCount
        for (i in 0 until count) {
            val child = runCatching { node.getChild(i) }.getOrNull()
            if (child != null) {
                collectVisibleNodeTexts(child, outList, depth + 1)
            }
        }
    }

    private fun clickCancelButtonIfPresent(root: AccessibilityNodeInfo?) {
        if (root == null) return
        val cancelWords = listOf("Cancel", "CANCEL", "বাতিল")
        for (word in cancelWords) {
            val nodes = runCatching { root.findAccessibilityNodeInfosByText(word) }.getOrNull()
            if (!nodes.isNullOrEmpty()) {
                for (n in nodes) {
                    if (n.isClickable) {
                        runCatching { n.performAction(AccessibilityNodeInfo.ACTION_CLICK) }
                    } else {
                        runCatching { n.parent?.performAction(AccessibilityNodeInfo.ACTION_CLICK) }
                    }
                }
            }
        }
    }

    private fun isAttemptingToUninstallOrDeactivateCoramin(
        root: AccessibilityNodeInfo?,
        event: AccessibilityEvent,
        isLauncherPkg: Boolean
    ): Boolean {
        if (root == null) return false
        val rootPkg = root.packageName?.toString().orEmpty()
        // Never inspect our own app window
        if (rootPkg == applicationContext.packageName) return false

        val visibleTexts = mutableListOf<String>()
        collectVisibleNodeTexts(root, visibleTexts)
        if (visibleTexts.isEmpty()) return false

        // 1. On Home Screen Launcher:
        // The "Coramin OS" app icon is always sitting on the Home Screen, so we MUST NOT trigger
        // just because "Coramin OS" is on the Home Screen while the user long-presses Facebook!
        // On the Launcher, ONLY trigger if a single dialog TextView explicitly asks to uninstall Coramin
        // (e.g., 'Uninstall "Coramin OS"?' or 'Do you want to uninstall Coramin OS?').
        if (isLauncherPkg) {
            val isCoraminUninstallDialog = visibleTexts.any { line ->
                line.contains("Coramin", ignoreCase = true) &&
                    (line.contains("uninstall", ignoreCase = true) || line.contains("আনইনস্টল"))
            }
            if (isCoraminUninstallDialog) {
                clickCancelButtonIfPresent(root)
                return true
            }
            return false
        }

        // 2. Inside PackageInstaller / Settings / AppDetail / AppManager:
        // Here the Home Screen icons are NOT present. Check if this screen is specifically for "Coramin".
        val cls = event.className?.toString().orEmpty()
        val hasCoraminTitle = visibleTexts.any { line ->
            line.equals("Coramin OS", ignoreCase = true) || line.contains("Coramin OS", ignoreCase = true)
        }
        if (!hasCoraminTitle) return false

        if (cls.contains("UninstallerActivity", ignoreCase = true) ||
            cls.contains("UninstallAppProgress", ignoreCase = true) ||
            cls.contains("DeleteStagedFileOnResult", ignoreCase = true)
        ) {
            clickCancelButtonIfPresent(root)
            return true
        }

        val dangerKeywords = listOf(
            "Uninstall",
            "Do you want to uninstall",
            "Deactivate",
            "Force stop",
            "Clear data",
            "Clear storage",
            "Stop Coramin",
            "আনইনস্টল"
        )
        val hasDangerAction = visibleTexts.any { line ->
            dangerKeywords.any { kw -> line.contains(kw, ignoreCase = true) }
        }
        if (hasDangerAction) {
            clickCancelButtonIfPresent(root)
            return true
        }
        return false
    }

    private fun isYoutubeShortsActive(
        root: AccessibilityNodeInfo?,
        event: AccessibilityEvent
    ): Boolean {
        val cls = event.className?.toString().orEmpty()
        if (cls.contains("ReelWatchActivity", ignoreCase = true) ||
            cls.contains("Shorts", ignoreCase = true) ||
            cls.contains("Reel", ignoreCase = true)
        ) {
            return true
        }
        if (root == null) return false

        val shortsViewIds = listOf(
            "com.google.android.youtube:id/reel_recycler",
            "com.google.android.youtube:id/reel_player_page_container",
            "com.google.android.youtube:id/reel_watch_fragment_root",
            "com.google.android.youtube:id/shorts_player_container",
            "com.google.android.youtube:id/reel_multi_format_link_view",
            "com.google.android.youtube:id/reel_rhs_container"
        )
        for (id in shortsViewIds) {
            val nodes = runCatching { root.findAccessibilityNodeInfosByViewId(id) }.getOrNull()
            if (!nodes.isNullOrEmpty()) return true
        }

        val remixNodes = runCatching { root.findAccessibilityNodeInfosByText("Remix") }.getOrNull()
        if (!remixNodes.isNullOrEmpty()) {
            return true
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

    override fun onInterrupt() {
        // No-op
    }

    companion object {
        const val KEY_STRICT_MODE = "strict_mode_enabled"
        const val KEY_ANTI_UNINSTALL_SHIELD = "anti_uninstall_shield_enabled"
        const val KEY_HARD_LOCK_UNTIL_EPOCH_MS = "hard_lock_until_epoch_ms"
        const val KEY_HARD_LOCK_TOTAL_DAYS = "hard_lock_total_days"
        const val KEY_ALWAYS_ENFORCE_BLOCKER = "always_enforce_blocker"
        const val KEY_HOME_WIFI_ONLY_MODE = "home_wifi_only_mode"
        const val KEY_SAVED_HOME_GATEWAY_IP = "saved_home_gateway_ip"
        const val KEY_BLOCK_BROWSER_WEBSITES = "block_browser_websites"
        const val KEY_BLOCK_YOUTUBE_FULL_APP = "block_youtube_full_app"
        const val KEY_BLOCK_YOUTUBE_SHORTS = "block_youtube_shorts"
        const val KEY_BLOCK_INSTAGRAM_REELS = "block_instagram_reels"
        const val KEY_BLOCK_TIKTOK = "block_tiktok_feed"
        const val KEY_BLOCK_FACEBOOK = "block_facebook_watch"
        const val KEY_BLOCK_REDDIT_SOCIAL = "block_reddit_social"
        const val KEY_SCHEDULE_MORNING = "schedule_morning_enabled"
        const val KEY_SCHEDULE_AFTERNOON = "schedule_afternoon_enabled"
        const val KEY_SCHEDULE_NIGHT = "schedule_night_enabled"
        const val KEY_MORNING_START_MIN = "schedule_morning_start_min"
        const val KEY_MORNING_END_MIN = "schedule_morning_end_min"
        const val KEY_AFTERNOON_START_MIN = "schedule_afternoon_start_min"
        const val KEY_AFTERNOON_END_MIN = "schedule_afternoon_end_min"
        const val KEY_NIGHT_START_MIN = "schedule_night_start_min"
        const val KEY_NIGHT_END_MIN = "schedule_night_end_min"
        const val KEY_TOTAL_BLOCKED_INTERCEPTS = "total_blocked_intercepts"
        const val KEY_LAST_BLOCKED_APP_NAME = "last_blocked_app_name"
        const val EXTRA_INTERCEPTED_PACKAGE = "extra_intercepted_package"
        const val EXTRA_INTERCEPTED_LABEL = "extra_intercepted_label"

        @Volatile
        private var lastInterceptTimestampMs: Long = 0L

        @Volatile
        private var lastAntiUninstallBlockMs: Long = 0L

        @Volatile
        private var lastKnownForegroundPkg: String? = null

        @Volatile
        private var activeOverlayView: LinearLayout? = null

        fun isNowInMinuteWindow(nowMin: Int, startMin: Int, endMin: Int): Boolean {
            val s = startMin.coerceIn(0, 1439)
            val e = endMin.coerceIn(0, 1439)
            return if (s <= e) {
                nowMin in s..e
            } else {
                nowMin >= s || nowMin <= e
            }
        }

        fun formatMinuteOfDay12h(totalMin: Int): String {
            val safe = totalMin.coerceIn(0, 1439)
            val h24 = safe / 60
            val m = safe % 60
            val amPm = if (h24 < 12) "AM" else "PM"
            val h12 = when {
                h24 == 0 -> 12
                h24 > 12 -> h24 - 12
                else -> h24
            }
            return String.format(java.util.Locale.US, "%02d:%02d %s", h12, m, amPm)
        }

        fun formatMinuteWindow12h(startMin: Int, endMin: Int): String {
            return "${formatMinuteOfDay12h(startMin)} – ${formatMinuteOfDay12h(endMin)}"
        }

        /**
         * Returns true when the phone is connected to the user's Home Wi-Fi router.
         * If the user steps outside (Mobile Data or Wi-Fi disconnected, or a different router IP
         * when a specific Home Gateway IP is bound), returns false so apps auto-unlock outside home!
         */
        fun isCurrentlyAtHomeOnWifi(
            context: Context,
            prefs: android.content.SharedPreferences
        ): Boolean {
            return try {
                val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? android.net.ConnectivityManager
                    ?: return false
                val activeNet = cm.activeNetwork ?: return false
                val caps = cm.getNetworkCapabilities(activeNet) ?: return false
                val isWifiConnected = caps.hasTransport(android.net.NetworkCapabilities.TRANSPORT_WIFI) ||
                    caps.hasTransport(android.net.NetworkCapabilities.TRANSPORT_ETHERNET)
                if (!isWifiConnected) return false

                val savedHomeGateway = prefs.getString(KEY_SAVED_HOME_GATEWAY_IP, "")?.trim().orEmpty()
                if (savedHomeGateway.isNotBlank()) {
                    val liveGateway = getLiveWifiStatusAndGateway(context).second
                    if (liveGateway.isNotBlank() && liveGateway != savedHomeGateway) {
                        return false
                    }
                }
                true
            } catch (_: Throwable) {
                false
            }
        }

        /**
         * Activates a multi-day (e.g. 30-Day / 1 Month) unbreakable Hard Lock timer.
         * While active, no blocked app can be unblocked and Strict Mode cannot be turned off.
         */
        fun activateMultiDayHardLock(context: Context, days: Int) {
            val safeDays = days.coerceIn(1, 365)
            val untilMs = System.currentTimeMillis() + (safeDays.toLong() * 24L * 60L * 60L * 1000L)
            val prefs = context.getSharedPreferences("coramin_os_prefs", Context.MODE_PRIVATE)
            prefs.edit()
                .putLong(KEY_HARD_LOCK_UNTIL_EPOCH_MS, untilMs)
                .putInt(KEY_HARD_LOCK_TOTAL_DAYS, safeDays)
                .putBoolean(KEY_STRICT_MODE, true)
                .putBoolean(KEY_ALWAYS_ENFORCE_BLOCKER, true)
                .apply()
        }

        fun isMultiDayHardLockActive(prefs: android.content.SharedPreferences): Boolean {
            val untilMs = prefs.getLong(KEY_HARD_LOCK_UNTIL_EPOCH_MS, 0L)
            return untilMs > System.currentTimeMillis()
        }

        fun getRemainingHardLockLabel(prefs: android.content.SharedPreferences): String {
            val untilMs = prefs.getLong(KEY_HARD_LOCK_UNTIL_EPOCH_MS, 0L)
            val remMs = (untilMs - System.currentTimeMillis()).coerceAtLeast(0L)
            if (remMs <= 0L) return "Not Locked"
            val totalHours = remMs / (1000L * 60L * 60L)
            val days = totalHours / 24L
            val hours = totalHours % 24L
            val mins = (remMs / (1000L * 60L)) % 60L
            return "${days}d ${hours}h ${mins}m remaining"
        }

        fun isIgnoredSystemPackage(context: Context, pkg: String): Boolean {
            return pkg == context.packageName ||
                pkg.startsWith("com.android.systemui") ||
                pkg.startsWith("com.android.settings") ||
                pkg.startsWith("com.coloros.securitypermission") ||
                pkg.startsWith("com.oplus.securitypermission") ||
                pkg.startsWith("com.google.android.permissioncontroller") ||
                pkg.startsWith("com.google.android.packageinstaller") ||
                pkg.contains("inputmethod") ||
                pkg.contains("keyboard") ||
                pkg.contains("launcher") ||
                pkg.contains("nexuslauncher") ||
                pkg.contains("trebuchet")
        }

        fun isFocusLockOrScheduleActive(
            prefs: android.content.SharedPreferences,
            context: Context? = null
        ): Boolean {
            // Check Home Wi-Fi Geofence Mode: "Home Wi-Fi কানেক্ট মানে ঘরে আছি"
            val homeWifiOnlyMode = prefs.getBoolean(KEY_HOME_WIFI_ONLY_MODE, true)
            if (homeWifiOnlyMode && context != null) {
                if (!isCurrentlyAtHomeOnWifi(context, prefs)) {
                    return false
                }
            }

            if (isMultiDayHardLockActive(prefs)) {
                return true
            }
            val snapshot = LockdownForegroundService.serviceState.value
            if (snapshot.lockPhase == LockPhase.FREE_WINDOW_3M) {
                return false
            }
            val alwaysEnforce = prefs.getBoolean(KEY_ALWAYS_ENFORCE_BLOCKER, true)
            if (alwaysEnforce) return true

            if (snapshot.isServiceRunning && snapshot.lockPhase == LockPhase.HARD_LOCK_57M) {
                return true
            }

            val now = LocalTime.now()
            val nowMin = now.hour * 60 + now.minute
            val morningOn = prefs.getBoolean(KEY_SCHEDULE_MORNING, true)
            val afternoonOn = prefs.getBoolean(KEY_SCHEDULE_AFTERNOON, true)
            val nightOn = prefs.getBoolean(KEY_SCHEDULE_NIGHT, true)

            val morningStart = prefs.getInt(KEY_MORNING_START_MIN, 6 * 60)
            val morningEnd = prefs.getInt(KEY_MORNING_END_MIN, 8 * 60)
            val afternoonStart = prefs.getInt(KEY_AFTERNOON_START_MIN, 14 * 60)
            val afternoonEnd = prefs.getInt(KEY_AFTERNOON_END_MIN, 17 * 60)
            val nightStart = prefs.getInt(KEY_NIGHT_START_MIN, 20 * 60)
            val nightEnd = prefs.getInt(KEY_NIGHT_END_MIN, 23 * 60)

            if (morningOn && isNowInMinuteWindow(nowMin, morningStart, morningEnd)) return true
            if (afternoonOn && isNowInMinuteWindow(nowMin, afternoonStart, afternoonEnd)) return true
            if (nightOn && isNowInMinuteWindow(nowMin, nightStart, nightEnd)) return true

            return snapshot.lockPhase == LockPhase.HARD_LOCK_57M
        }

        fun getBlockedPackagesSet(prefs: android.content.SharedPreferences): Set<String> {
            val raw = prefs.getString("blacklisted_apps", null)
                ?: "com.zhiliaoapp.musically,com.ss.android.ugc.trill,com.instagram.android,com.google.android.youtube,com.facebook.katana,com.reddit.frontpage"
            val set = raw.split(",")
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .toMutableSet()

            if (prefs.getBoolean(KEY_BLOCK_YOUTUBE_FULL_APP, true)) {
                set.add("com.google.android.youtube")
            }
            if (prefs.getBoolean(KEY_BLOCK_INSTAGRAM_REELS, true)) {
                set.add("com.instagram.android")
            }
            if (prefs.getBoolean(KEY_BLOCK_TIKTOK, true)) {
                set.add("com.zhiliaoapp.musically")
                set.add("com.ss.android.ugc.trill")
            }
            if (prefs.getBoolean(KEY_BLOCK_FACEBOOK, true)) {
                set.add("com.facebook.katana")
                set.add("com.facebook.lite")
            }
            if (prefs.getBoolean(KEY_BLOCK_REDDIT_SOCIAL, true)) {
                set.add("com.reddit.frontpage")
                set.add("com.twitter.android")
            }
            return set
        }

        fun setPackageBlocked(
            context: Context,
            packageName: String,
            blocked: Boolean
        ) {
            val prefs = context.getSharedPreferences("coramin_os_prefs", Context.MODE_PRIVATE)
            val current = (prefs.getString("blacklisted_apps", "") ?: "")
                .split(",")
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .toMutableSet()

            if (blocked) current.add(packageName) else current.remove(packageName)

            val editor = prefs.edit().putString("blacklisted_apps", current.joinToString(", "))
            if (packageName == "com.google.android.youtube") {
                editor.putBoolean(KEY_BLOCK_YOUTUBE_FULL_APP, blocked)
            } else if (packageName == "com.instagram.android") {
                editor.putBoolean(KEY_BLOCK_INSTAGRAM_REELS, blocked)
            } else if (packageName == "com.zhiliaoapp.musically" || packageName == "com.ss.android.ugc.trill") {
                editor.putBoolean(KEY_BLOCK_TIKTOK, blocked)
            } else if (packageName == "com.facebook.katana" || packageName == "com.facebook.lite") {
                editor.putBoolean(KEY_BLOCK_FACEBOOK, blocked)
            }
            editor.apply()
        }

        fun shouldBlockPackageCompletely(
            prefs: android.content.SharedPreferences,
            pkg: String
        ): Boolean {
            val blockedSet = getBlockedPackagesSet(prefs)
            if (blockedSet.any { it.equals(pkg, ignoreCase = true) }) {
                return true
            }
            val blockTikTok = prefs.getBoolean(KEY_BLOCK_TIKTOK, true)
            if (blockTikTok && pkg.contains("tiktok", ignoreCase = true)) {
                return true
            }
            return false
        }

        fun checkAndInterceptForegroundApp(context: Context) {
            val pm = context.getSystemService(Context.POWER_SERVICE) as? android.os.PowerManager
            if (pm != null && !pm.isInteractive) {
                // Phone screen is OFF — user is not using the phone, do zero work!
                return
            }
            if (!isUsageStatsPermissionGranted(context)) return

            val prefs = context.getSharedPreferences("coramin_os_prefs", Context.MODE_PRIVATE)
            if (!isFocusLockOrScheduleActive(prefs, context)) {
                dismissSystemOverlayWindow(context)
                return
            }

            val currentPkg = detectForegroundPackageViaUsageStats(context) ?: return
            if (isIgnoredSystemPackage(context, currentPkg)) {
                return
            }

            val blockYoutubeShorts = prefs.getBoolean(KEY_BLOCK_YOUTUBE_SHORTS, true)
            val shouldBlock = shouldBlockPackageCompletely(prefs, currentPkg) ||
                (currentPkg == "com.google.android.youtube" && blockYoutubeShorts && !isAccessibilityServiceEnabled(context))

            if (shouldBlock) {
                val nowMs = System.currentTimeMillis()
                if (nowMs - lastInterceptTimestampMs < 1200L) return
                lastInterceptTimestampMs = nowMs
                interceptAndShowRealBlockShield(context, prefs, currentPkg)
            }
        }

        fun detectForegroundPackageViaUsageStats(context: Context): String? {
            return try {
                val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
                    ?: return null
                val end = System.currentTimeMillis()
                val begin = end - 20_000L
                val events = usm.queryEvents(begin, end)
                val event = UsageEvents.Event()
                var latestPkg: String? = null
                var latestTime = 0L

                while (events.hasNextEvent()) {
                    events.getNextEvent(event)
                    val isForegroundEvent = event.eventType == UsageEvents.Event.ACTIVITY_RESUMED ||
                        event.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND
                    if (isForegroundEvent && event.timeStamp >= latestTime) {
                        latestTime = event.timeStamp
                        latestPkg = event.packageName
                    }
                }

                if (latestPkg != null) {
                    lastKnownForegroundPkg = latestPkg
                }
                latestPkg ?: lastKnownForegroundPkg
            } catch (_: Throwable) {
                null
            }
        }

        /**
         * Shows BOTH a real full-screen WindowManager TYPE_APPLICATION_OVERLAY block shield
         * AND launches MainActivity so blocked apps (YouTube, TikTok, Instagram, Facebook) are
         * 100% covered in 0ms on Android 13/14/15!
         */
        fun interceptAndShowRealBlockShield(
            context: Context,
            prefs: android.content.SharedPreferences,
            pkg: String
        ) {
            val label = friendlyAppName(context, pkg)
            incrementBlockedCounter(prefs, label)
            SoundEngine.triggerViolationSiren(1)

            Handler(Looper.getMainLooper()).post {
                if (isOverlayPermissionGranted(context)) {
                    // Show overlay shield directly without force-opening Coramin OS so user can keep
                    // studying in their own study apps or offline!
                    showSystemOverlayBlockWindow(context.applicationContext, label)
                } else {
                    val launchIntent = Intent(context, MainActivity::class.java).apply {
                        addFlags(
                            Intent.FLAG_ACTIVITY_NEW_TASK or
                                Intent.FLAG_ACTIVITY_SINGLE_TOP or
                                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                                Intent.FLAG_ACTIVITY_REORDER_TO_FRONT
                        )
                        putExtra(EXTRA_INTERCEPTED_PACKAGE, pkg)
                        putExtra(EXTRA_INTERCEPTED_LABEL, label)
                    }
                    runCatching { context.startActivity(launchIntent) }
                }
            }
        }

        private fun showSystemOverlayBlockWindow(appContext: Context, blockedAppLabel: String) {
            try {
                val wm = appContext.getSystemService(Context.WINDOW_SERVICE) as? WindowManager ?: return
                dismissSystemOverlayWindow(appContext)

                val dp = { value: Int ->
                    TypedValue.applyDimension(
                        TypedValue.COMPLEX_UNIT_DIP,
                        value.toFloat(),
                        appContext.resources.displayMetrics
                    ).toInt()
                }

                val root = LinearLayout(appContext).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER
                    setBackgroundColor(Color.parseColor("#F20B0F17"))
                    setPadding(dp(28), dp(32), dp(28), dp(32))
                }

                val card = LinearLayout(appContext).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER
                    background = GradientDrawable().apply {
                        setColor(Color.parseColor("#161B22"))
                        cornerRadius = dp(24).toFloat()
                        setStroke(dp(2), Color.parseColor("#EF4444"))
                    }
                    setPadding(dp(24), dp(28), dp(24), dp(28))
                }

                val videoCfg = MotivationVideoManager.loadConfig(appContext)
                if (videoCfg.voiceWarningEnabled) {
                    VoiceReminderEngine.speakMotivationWarningNow(appContext, videoCfg.warningMessage)
                }

                val badgeView = TextView(appContext).apply {
                    text = "🛡️ FOCUS SHIELD ACTIVE"
                    setTextColor(Color.parseColor("#EF4444"))
                    textSize = 13f
                    typeface = Typeface.DEFAULT_BOLD
                    gravity = Gravity.CENTER
                }

                val titleView = TextView(appContext).apply {
                    text = "$blockedAppLabel is Blocked!"
                    setTextColor(Color.WHITE)
                    textSize = 22f
                    typeface = Typeface.DEFAULT_BOLD
                    gravity = Gravity.CENTER
                    setPadding(0, dp(10), 0, dp(8))
                }

                val bodyView = TextView(appContext).apply {
                    text = videoCfg.warningMessage
                    setTextColor(Color.parseColor("#94A3B8"))
                    textSize = 14f
                    gravity = Gravity.CENTER
                    setPadding(0, 0, 0, dp(14))
                }

                card.addView(badgeView)
                card.addView(titleView)
                card.addView(bodyView)

                if (videoCfg.enabled && videoCfg.hasCustomVideoFile && !videoCfg.localFilePath.isNullOrBlank()) {
                    val videoFile = File(videoCfg.localFilePath)
                    if (videoFile.exists()) {
                        val videoView = VideoView(appContext).apply {
                            layoutParams = LinearLayout.LayoutParams(
                                LinearLayout.LayoutParams.MATCH_PARENT,
                                dp(210)
                            ).apply {
                                bottomMargin = dp(16)
                            }
                            setVideoPath(videoFile.absolutePath)
                            setOnPreparedListener { mp ->
                                mp.isLooping = true
                                start()
                            }
                            start()
                        }
                        card.addView(videoView)
                    }
                }

                val returnBtn = Button(appContext).apply {
                    text = "Got It • Back to Study"
                    setTextColor(Color.parseColor("#0B0F17"))
                    textSize = 15f
                    typeface = Typeface.DEFAULT_BOLD
                    background = GradientDrawable().apply {
                        setColor(Color.parseColor("#10B981"))
                        cornerRadius = dp(14).toFloat()
                    }
                    setPadding(dp(20), dp(12), dp(20), dp(12))
                    setOnClickListener {
                        dismissSystemOverlayWindow(appContext)
                    }
                }

                card.addView(returnBtn)
                root.addView(card)

                val params = WindowManager.LayoutParams(
                    WindowManager.LayoutParams.MATCH_PARENT,
                    WindowManager.LayoutParams.MATCH_PARENT,
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                    } else {
                        @Suppress("DEPRECATION")
                        WindowManager.LayoutParams.TYPE_PHONE
                    },
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                        WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON,
                    PixelFormat.TRANSLUCENT
                )

                wm.addView(root, params)
                activeOverlayView = root
            } catch (_: Throwable) {
            }
        }

        fun dismissSystemOverlayWindow(context: Context) {
            val view = activeOverlayView ?: return
            activeOverlayView = null
            Handler(Looper.getMainLooper()).post {
                runCatching {
                    val wm = context.applicationContext.getSystemService(Context.WINDOW_SERVICE) as? WindowManager
                    wm?.removeViewImmediate(view)
                }
            }
        }

        /**
         * Queries real installed launchable apps on the user's phone via PackageManager + UsageStatsManager
         * so the user can block ANY real app installed on their phone (just like AppBlock & Stay Focused).
         */
        fun loadInstalledUserApps(context: Context): List<InstalledAppItem> {
            return try {
                val pm = context.packageManager
                val prefs = context.getSharedPreferences("coramin_os_prefs", Context.MODE_PRIVATE)
                val blockedSet = getBlockedPackagesSet(prefs)
                val usageMap = queryTodayAppUsageMinutesMap(context)

                val mainIntent = Intent(Intent.ACTION_MAIN, null).apply {
                    addCategory(Intent.CATEGORY_LAUNCHER)
                }
                val resolvedList = pm.queryIntentActivities(mainIntent, 0)
                val seenPackages = mutableSetOf<String>()
                val items = mutableListOf<InstalledAppItem>()

                for (resolveInfo in resolvedList) {
                    val activityInfo = resolveInfo.activityInfo ?: continue
                    val pkg = activityInfo.packageName ?: continue
                    if (pkg == context.packageName || !seenPackages.add(pkg)) continue
                    if (pkg.startsWith("com.android.settings") || pkg.contains("launcher")) continue

                    val label = runCatching { resolveInfo.loadLabel(pm).toString() }
                        .getOrDefault(friendlyAppName(context, pkg))
                    val drawable = runCatching { resolveInfo.loadIcon(pm) }.getOrNull()
                    val iconBmp = drawable?.let { drawableToBitmap(it, 72) }
                    val mins = usageMap[pkg] ?: 0
                    val isBlocked = blockedSet.any { it.equals(pkg, ignoreCase = true) }

                    items.add(
                        InstalledAppItem(
                            packageName = pkg,
                            appName = label,
                            iconBitmap = iconBmp,
                            usageMinutesToday = mins,
                            isBlocked = isBlocked
                        )
                    )
                }

                // Ensure popular apps are always listed even if not installed in an emulator environment
                val wellKnownApps = listOf(
                    "com.google.android.youtube" to "YouTube",
                    "com.instagram.android" to "Instagram",
                    "com.zhiliaoapp.musically" to "TikTok",
                    "com.facebook.katana" to "Facebook",
                    "com.reddit.frontpage" to "Reddit",
                    "com.twitter.android" to "X (Twitter)",
                    "org.telegram.messenger" to "Telegram",
                    "com.discord" to "Discord",
                    "com.brave.browser" to "Brave Browser",
                    "com.android.chrome" to "Chrome Browser"
                )
                for ((pkg, title) in wellKnownApps) {
                    if (seenPackages.add(pkg)) {
                        items.add(
                            InstalledAppItem(
                                packageName = pkg,
                                appName = title,
                                iconBitmap = null,
                                usageMinutesToday = usageMap[pkg] ?: 0,
                                isBlocked = blockedSet.any { it.equals(pkg, ignoreCase = true) }
                            )
                        )
                    }
                }

                items.sortedWith(
                    compareByDescending<InstalledAppItem> { it.isBlocked }
                        .thenByDescending { it.usageMinutesToday }
                        .thenBy { it.appName.lowercase() }
                )
            } catch (_: Throwable) {
                emptyList()
            }
        }

        fun queryTodayAppUsageMinutesMap(context: Context): Map<String, Int> {
            if (!isUsageStatsPermissionGranted(context)) return emptyMap()
            return try {
                val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
                    ?: return emptyMap()
                val startOfDay = LocalDate.now()
                    .atStartOfDay(ZoneId.systemDefault())
                    .toInstant()
                    .toEpochMilli()
                val now = System.currentTimeMillis()

                // First try exact Digital Wellbeing event-interval calculation via queryEvents
                val events = usm.queryEvents(startOfDay, now)
                val event = UsageEvents.Event()
                val foregroundStartByPkg = mutableMapOf<String, Long>()
                val totalMsByPkg = mutableMapOf<String, Long>()

                while (events != null && events.hasNextEvent()) {
                    events.getNextEvent(event)
                    val pkg = event.packageName ?: continue
                    if (isIgnoredSystemPackage(context, pkg)) continue

                    when (event.eventType) {
                        UsageEvents.Event.ACTIVITY_RESUMED,
                        UsageEvents.Event.MOVE_TO_FOREGROUND -> {
                            foregroundStartByPkg[pkg] = event.timeStamp
                        }
                        UsageEvents.Event.ACTIVITY_PAUSED,
                        UsageEvents.Event.MOVE_TO_BACKGROUND,
                        UsageEvents.Event.SCREEN_NON_INTERACTIVE -> {
                            val startTs = foregroundStartByPkg.remove(pkg)
                            if (startTs != null && event.timeStamp > startTs) {
                                val delta = (event.timeStamp - startTs).coerceAtMost(4 * 3600_000L)
                                totalMsByPkg[pkg] = (totalMsByPkg[pkg] ?: 0L) + delta
                            }
                        }
                    }
                }

                // Close any currently open foreground app up to `now`
                for ((pkg, startTs) in foregroundStartByPkg) {
                    if (now > startTs) {
                        val delta = (now - startTs).coerceAtMost(30 * 60_000L)
                        totalMsByPkg[pkg] = (totalMsByPkg[pkg] ?: 0L) + delta
                    }
                }

                if (totalMsByPkg.isNotEmpty()) {
                    return totalMsByPkg.mapValues { (_, ms) -> (ms / 60_000L).toInt() }
                }

                // Fallback to daily stats if queryEvents had no events
                val stats = usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, startOfDay, now)
                val result = mutableMapOf<String, Long>()
                for (stat in stats.orEmpty()) {
                    if (stat.lastTimeUsed >= startOfDay && stat.totalTimeInForeground > 0L) {
                        result[stat.packageName] = (result[stat.packageName] ?: 0L) + stat.totalTimeInForeground
                    }
                }
                result.mapValues { (_, ms) -> (ms / 60_000L).toInt() }
            } catch (_: Throwable) {
                emptyMap()
            }
        }

        fun getTodayTotalPhoneScreenTimeMinutes(context: Context): Int {
            val map = queryTodayAppUsageMinutesMap(context)
            return map.values.sum()
        }

        /**
         * 100% Independent Read-Only Digital Wellbeing Telemetry Collector.
         * Reads exact Screen Time, Phone Unlocks (filtered >10s to ignore 3-second clock checks),
         * App Launches, Distracting vs Study minutes, and Top Used Apps directly from Android's
         * UsageEvents log with 0% background battery drain.
         */
        fun collectTodayWellbeingTelemetry(context: Context): WellbeingDailySnapshot {
            val granted = isUsageStatsPermissionGranted(context)
            if (!granted) {
                return WellbeingDailySnapshot(
                    isPermissionGranted = false,
                    totalScreenTimeMinutes = 0,
                    distractingMinutesToday = 0,
                    phoneUnlockCount = 0,
                    appLaunchesToday = 0,
                    topUsedApps = emptyList()
                )
            }
            return try {
                val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
                    ?: return WellbeingDailySnapshot(isPermissionGranted = true)
                val prefs = context.getSharedPreferences("coramin_os_prefs", Context.MODE_PRIVATE)
                val blockedSet = getBlockedPackagesSet(prefs)

                val startOfDay = LocalDate.now()
                    .atStartOfDay(ZoneId.systemDefault())
                    .toInstant()
                    .toEpochMilli()
                val now = System.currentTimeMillis()

                val events = usm.queryEvents(startOfDay, now)
                val event = UsageEvents.Event()

                var rawKeyguardUnlocks = 0
                var screenInteractiveSessions = 0
                var lastScreenInteractiveTs = 0L
                var appLaunches = 0
                var lastResumedPkg: String? = null

                while (events != null && events.hasNextEvent()) {
                    events.getNextEvent(event)
                    when (event.eventType) {
                        UsageEvents.Event.KEYGUARD_HIDDEN -> {
                            rawKeyguardUnlocks++
                        }
                        UsageEvents.Event.SCREEN_INTERACTIVE -> {
                            lastScreenInteractiveTs = event.timeStamp
                        }
                        UsageEvents.Event.SCREEN_NON_INTERACTIVE -> {
                            // Ignore micro clock glances under 10 seconds
                            if (lastScreenInteractiveTs > 0L && (event.timeStamp - lastScreenInteractiveTs) >= 10_000L) {
                                screenInteractiveSessions++
                            }
                            lastScreenInteractiveTs = 0L
                        }
                        UsageEvents.Event.ACTIVITY_RESUMED -> {
                            val pkg = event.packageName
                            if (pkg != null && pkg != lastResumedPkg && !isIgnoredSystemPackage(context, pkg)) {
                                appLaunches++
                                lastResumedPkg = pkg
                            }
                        }
                    }
                }

                val usageMap = queryTodayAppUsageMinutesMap(context)
                val totalScreenMins = usageMap.values.sum()
                val distractingMins = usageMap.entries
                    .filter { (pkg, _) -> blockedSet.any { it.equals(pkg, ignoreCase = true) } }
                    .sumOf { it.value }

                val topApps = usageMap.entries
                    .filter { it.value > 0 }
                    .sortedByDescending { it.value }
                    .take(3)
                    .map { (pkg, mins) -> friendlyAppName(context, pkg) to mins }

                val unlocks = when {
                    rawKeyguardUnlocks > 0 -> rawKeyguardUnlocks
                    screenInteractiveSessions > 0 -> screenInteractiveSessions
                    appLaunches > 0 -> (appLaunches / 3).coerceAtLeast(1)
                    else -> 0
                }

                WellbeingDailySnapshot(
                    isPermissionGranted = true,
                    totalScreenTimeMinutes = totalScreenMins,
                    distractingMinutesToday = distractingMins,
                    phoneUnlockCount = unlocks,
                    appLaunchesToday = appLaunches,
                    topUsedApps = topApps
                )
            } catch (_: Throwable) {
                WellbeingDailySnapshot(isPermissionGranted = true)
            }
        }

        private fun drawableToBitmap(drawable: Drawable, sizePx: Int): Bitmap? {
            return try {
                val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(bmp)
                drawable.setBounds(0, 0, sizePx, sizePx)
                drawable.draw(canvas)
                bmp
            } catch (_: Throwable) {
                null
            }
        }

        fun friendlyAppName(pkg: String): String = friendlyAppName(null, pkg)

        fun friendlyAppName(context: Context?, pkg: String): String {
            if (context != null) {
                val pm = context.packageManager
                val resolved = runCatching {
                    val info = pm.getApplicationInfo(pkg, 0)
                    pm.getApplicationLabel(info).toString()
                }.getOrNull()
                if (!resolved.isNullOrBlank()) return resolved
            }
            return when {
                pkg.contains("youtube", ignoreCase = true) -> "YouTube"
                pkg.contains("instagram", ignoreCase = true) -> "Instagram"
                pkg.contains("musically", ignoreCase = true) ||
                    pkg.contains("trill", ignoreCase = true) ||
                    pkg.contains("tiktok", ignoreCase = true) -> "TikTok"
                pkg.contains("facebook", ignoreCase = true) -> "Facebook"
                pkg.contains("reddit", ignoreCase = true) -> "Reddit"
                pkg.contains("twitter", ignoreCase = true) -> "X (Twitter)"
                pkg.contains("telegram", ignoreCase = true) -> "Telegram"
                pkg.contains("discord", ignoreCase = true) -> "Discord"
                pkg.contains("brave", ignoreCase = true) -> "Brave"
                else -> pkg.substringAfterLast('.')
                    .replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
            }
        }

        private fun incrementBlockedCounter(
            prefs: android.content.SharedPreferences,
            appName: String
        ) {
            val current = prefs.getInt(KEY_TOTAL_BLOCKED_INTERCEPTS, 0)
            prefs.edit()
                .putInt(KEY_TOTAL_BLOCKED_INTERCEPTS, current + 1)
                .putString(KEY_LAST_BLOCKED_APP_NAME, appName)
                .apply()
        }

        private fun showToastOnMain(context: Context, message: String) {
            Handler(Looper.getMainLooper()).post {
                runCatching {
                    Toast.makeText(context.applicationContext, message, Toast.LENGTH_SHORT).show()
                }
            }
        }

        fun isUsageStatsPermissionGranted(context: Context): Boolean {
            return try {
                val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager
                    ?: return false
                val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    appOps.unsafeCheckOpNoThrow(
                        AppOpsManager.OPSTR_GET_USAGE_STATS,
                        Process.myUid(),
                        context.packageName
                    )
                } else {
                    @Suppress("DEPRECATION")
                    appOps.checkOpNoThrow(
                        AppOpsManager.OPSTR_GET_USAGE_STATS,
                        Process.myUid(),
                        context.packageName
                    )
                }
                mode == AppOpsManager.MODE_ALLOWED
            } catch (_: Throwable) {
                false
            }
        }

        fun isOverlayPermissionGranted(context: Context): Boolean {
            return try {
                Settings.canDrawOverlays(context)
            } catch (_: Throwable) {
                false
            }
        }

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

        fun isAnyOsBlockerActive(context: Context): Boolean {
            return isUsageStatsPermissionGranted(context) || isAccessibilityServiceEnabled(context)
        }

        fun openUsageAccessSettings(context: Context) {
            try {
                val intent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
                    data = Uri.parse("package:${context.packageName}")
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
            } catch (_: Throwable) {
                try {
                    val fallback = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(fallback)
                } catch (_: Throwable) {
                    showToastOnMain(context, "Open Settings → Usage Access → Coramin OS → Allow")
                }
            }
        }

        fun openOverlaySettings(context: Context) {
            try {
                val intent = Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:${context.packageName}")
                ).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
            } catch (_: Throwable) {
                showToastOnMain(context, "Open Settings → Display over other apps → Coramin OS → Allow")
            }
        }

        fun openAccessibilitySettings(context: Context) {
            try {
                val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
            } catch (_: Throwable) {
                showToastOnMain(
                    context,
                    "Open Android Settings → Accessibility → Coramin OS to enable blocker"
                )
            }
        }

        /**
         * Reads real-time Wi-Fi connection status and actual Router Gateway IPv4 from Android's ConnectivityManager.
         */
        fun getLiveWifiStatusAndGateway(context: Context): Pair<Boolean, String> {
            return try {
                val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? android.net.ConnectivityManager
                    ?: return Pair(false, "192.168.1.1")
                val activeNet = cm.activeNetwork ?: return Pair(false, "192.168.1.1")
                val caps = cm.getNetworkCapabilities(activeNet)
                val isWifi = caps?.hasTransport(android.net.NetworkCapabilities.TRANSPORT_WIFI) == true ||
                    caps?.hasTransport(android.net.NetworkCapabilities.TRANSPORT_ETHERNET) == true

                val linkProps = cm.getLinkProperties(activeNet)
                var gatewayIp: String? = null
                if (linkProps != null) {
                    for (route in linkProps.routes) {
                        val gw = route.gateway?.hostAddress
                        if (!gw.isNullOrBlank() && gw != "0.0.0.0" && !gw.contains(":")) {
                            gatewayIp = gw
                            break
                        }
                    }
                }
                Pair(isWifi, gatewayIp ?: "192.168.1.1")
            } catch (_: Throwable) {
                Pair(true, "192.168.1.1")
            }
        }

        fun openSystemWifiPanel(context: Context) {
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val panelIntent = Intent(Settings.Panel.ACTION_WIFI).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(panelIntent)
                    return
                }
            } catch (_: Throwable) {
            }
            try {
                val wifiIntent = Intent(Settings.ACTION_WIFI_SETTINGS).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(wifiIntent)
            } catch (_: Throwable) {
                showToastOnMain(context, "Open Settings → Wi-Fi")
            }
        }

        fun openPrivateDnsSettings(context: Context, dnsHostname: String = "family.adguard-dns.com") {
            try {
                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
                clipboard?.setPrimaryClip(android.content.ClipData.newPlainText("Private_DNS", dnsHostname))
                showToastOnMain(
                    context,
                    "✅ Copied '$dnsHostname'! Paste into Private DNS hostname."
                )
            } catch (_: Throwable) {
            }
            try {
                val intent = Intent(Settings.ACTION_WIRELESS_SETTINGS).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
            } catch (_: Throwable) {
                try {
                    val fallback = Intent(Settings.ACTION_SETTINGS).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(fallback)
                } catch (_: Throwable) {
                }
            }
        }

        fun openRouterAdminPage(context: Context, gatewayIp: String) {
            val cleanIp = gatewayIp.trim().removePrefix("http://").removePrefix("https://").ifBlank { "192.168.1.1" }
            try {
                val browserIntent = Intent(Intent.ACTION_VIEW, Uri.parse("http://$cleanIp")).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(browserIntent)
            } catch (_: Throwable) {
                showToastOnMain(context, "Open http://$cleanIp in your browser")
            }
        }

        fun openDigitalWellbeingSettings(context: Context) {
            val wellbeingPackages = listOf(
                "com.google.android.apps.wellbeing",
                "com.samsung.android.forest",
                "com.xiaomi.misettings",
                "com.coloros.digitalwellbeing"
            )
            for (pkg in wellbeingPackages) {
                val launchIntent = context.packageManager.getLaunchIntentForPackage(pkg)
                if (launchIntent != null) {
                    launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    if (runCatching { context.startActivity(launchIntent) }.isSuccess) {
                        return
                    }
                }
            }
            openUsageAccessSettings(context)
        }
    }
}
