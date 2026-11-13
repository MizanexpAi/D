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
import android.os.PowerManager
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
import com.example.data.CoraminDatabase
import com.example.data.LockPhase
import com.example.video.MotivationVideoManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.io.File
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

data class InstalledAppItem(
    val packageName: String,
    val appName: String,
    val iconBitmap: Bitmap?,
    val usageMinutesToday: Int,
    val isBlocked: Boolean,
    val isOneWayLocked: Boolean = false,
    val oneWayLockRemainingLabel: String = ""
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
 * 1. Built-in 450ms Accessibility Watchdog + WindowManager TYPE_APPLICATION_OVERLAY Shield.
 * 2. Instant Home-Screen Kick (GLOBAL_ACTION_HOME + CATEGORY_HOME Intent) so blocked apps never stay open underneath.
 * 3. Zero-Delay Anti-Uninstall Guard across Launcher, PackageInstaller, ColorOS AppDetail & Settings.
 */
class CoraminFocusAccessibilityService : AccessibilityService() {

    private val watchdogHandler = Handler(Looper.getMainLooper())
    private val bgScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var watchdogTickCount = 0
    private var burstTicksRemaining = 0

    /**
     * Event-Driven 0% Idle Battery Burst Engine:
     * Instead of polling 24/7, this only wakes up for 5 short checks (~2.25s total) right after a
     * window/app transition or touch event (to catch full-screen OpenGL games like Free Fire),
     * then goes into 100% Deep Sleep (0% CPU & 0% Battery Drain).
     */
    private val watchdogRunnable = object : Runnable {
        override fun run() {
            try {
                val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager
                val screenOn = pm?.isInteractive != false
                if (!screenOn) {
                    burstTicksRemaining = 0
                    return
                }
                watchdogTickCount++
                runLiveAccessibilityWatchdog()

                // Check OS-level suspension & habit reminders occasionally during active screen transitions
                if (watchdogTickCount % 8 == 1) {
                    CoraminDeviceAdminReceiver.syncOsLevelProtection(applicationContext)
                    bgScope.launch {
                        runCatching {
                            val db = CoraminDatabase.getInstance(applicationContext)
                            val habits = db.coraminDao().getAllHabitsOnce()
                            VoiceReminderEngine.checkAndTriggerDueHabitVoiceReminders(
                                applicationContext,
                                habits
                            )
                        }
                    }
                }
            } catch (_: Throwable) {
            } finally {
                burstTicksRemaining--
                if (burstTicksRemaining > 0) {
                    watchdogHandler.postDelayed(this, 450L)
                }
            }
        }
    }

    private fun triggerEventDrivenWatchdogBurst(ticks: Int = 14) {
        if (burstTicksRemaining <= 0) {
            burstTicksRemaining = ticks
            watchdogHandler.removeCallbacks(watchdogRunnable)
            watchdogHandler.postDelayed(watchdogRunnable, 300L)
        } else {
            burstTicksRemaining = maxOf(burstTicksRemaining, ticks)
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        activeServiceInstance = this
        serviceConnectedTimestampMs = System.currentTimeMillis()
        CoraminDeviceAdminReceiver.syncOsLevelProtection(applicationContext)
        triggerEventDrivenWatchdogBurst(14)
    }

    override fun onDestroy() {
        if (activeServiceInstance === this) {
            activeServiceInstance = null
        }
        burstTicksRemaining = 0
        watchdogHandler.removeCallbacks(watchdogRunnable)
        super.onDestroy()
    }

    /**
     * Runs every 450ms while the screen is ON, inspecting the active window AND UsageStats foreground
     * package even if rootInActiveWindow is null (such as in full-screen OpenGL/Unity games like Free Fire!).
     */
    private fun runLiveAccessibilityWatchdog() {
        val prefs = applicationContext.getSharedPreferences("coramin_os_prefs", Context.MODE_PRIVATE)
        val root = rootInActiveWindow
        val rootPkg = root?.packageName?.toString()

        // Collect all visible window packages (catches games running underneath ColorOS Game Space / floating bars)
        val candidatePackages = linkedSetOf<String>()
        if (!rootPkg.isNullOrBlank()) {
            candidatePackages.add(rootPkg)
        }
        runCatching {
            windows?.forEach { win ->
                val wPkg = win.root?.packageName?.toString()
                if (!wPkg.isNullOrBlank()) {
                    candidatePackages.add(wPkg)
                }
            }
        }
        // Fallback / supplement with UsageStats foreground package (essential for Free Fire & full-screen games where rootInActiveWindow is null!)
        if (isUsageStatsPermissionGranted(applicationContext)) {
            detectForegroundPackageViaUsageStats(applicationContext)?.let { usagePkg ->
                if (usagePkg.isNotBlank()) {
                    candidatePackages.add(usagePkg)
                }
            }
        }

        if (candidatePackages.isEmpty()) return
        val pkg = rootPkg ?: candidatePackages.first()

        val isSettingsOrInstallerPkg = isSettingsOrInstallerPackage(pkg) ||
            candidatePackages.any { isSettingsOrInstallerPackage(it) }
        val isLauncherPkg = isLauncherPackage(pkg)

        if (isSettingsOrInstallerPkg || isLauncherPkg || pkg == "android" || pkg.contains("systemui", ignoreCase = true)) {
            if (shouldBlockUninstallAndTamper(applicationContext, prefs)) {
                if (isAttemptingToUninstallOrDeactivateCoramin(root, null, isLauncherPkg && !isSettingsOrInstallerPkg)) {
                    executeImmediateAntiUninstallBlock(prefs)
                    return
                }
            }
            if (isSettingsOrInstallerPkg) return
        }

        if (!isFocusLockOrScheduleActive(prefs, applicationContext)) return

        // Check every active candidate package (so full-screen Free Fire or newly blocked apps never slip past overlays)
        for (activePkg in candidatePackages) {
            if (isIgnoredSystemPackage(applicationContext, activePkg)) continue
            if (shouldBlockPackageCompletely(prefs, activePkg)) {
                executeImmediateAppBlock(prefs, activePkg)
                return
            }
        }

        if (isIgnoredSystemPackage(applicationContext, pkg)) return

        // Surgical YouTube Shorts check
        val blockYoutubeFull = prefs.getBoolean(KEY_BLOCK_YOUTUBE_FULL_APP, true)
        val blockYoutubeShorts = prefs.getBoolean(KEY_BLOCK_YOUTUBE_SHORTS, true)
        if (pkg == "com.google.android.youtube" && !blockYoutubeFull && blockYoutubeShorts) {
            if (isYoutubeShortsActive(root, null)) {
                val nowMs = System.currentTimeMillis()
                performGlobalAction(GLOBAL_ACTION_BACK)
                if (nowMs - lastInterceptTimestampMs >= 1200L) {
                    lastInterceptTimestampMs = nowMs
                    SoundEngine.triggerViolationSiren(1)
                    showToastOnMain(
                        applicationContext,
                        "🛡️ YouTube Shorts Blocked! Only normal study videos allowed."
                    )
                    incrementBlockedCounter(prefs, "YouTube Shorts")
                }
                return
            }
        }

        // Surgical Instagram Reels check
        val blockInstagramReels = prefs.getBoolean(KEY_BLOCK_INSTAGRAM_REELS, true)
        if (pkg == "com.instagram.android" && blockInstagramReels) {
            if (isInstagramReelsActive(root, null)) {
                executeImmediateAppBlock(prefs, pkg)
                return
            }
        }

        // Browser Website Blocker check
        val blockBrowserWebsites = prefs.getBoolean(KEY_BLOCK_BROWSER_WEBSITES, true)
        if (blockBrowserWebsites && isBrowserPackage(pkg)) {
            val matchedSite = detectBlockedWebsiteInBrowser(root, prefs)
            if (matchedSite != null) {
                executeImmediateAppBlock(prefs, "Website: $matchedSite")
            }
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        activeServiceInstance = this
        if (event == null) return
        if (event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED ||
            event.eventType == AccessibilityEvent.TYPE_WINDOWS_CHANGED ||
            event.eventType == AccessibilityEvent.TYPE_VIEW_CLICKED ||
            event.eventType == AccessibilityEvent.TYPE_VIEW_LONG_CLICKED
        ) {
            triggerEventDrivenWatchdogBurst(14)
        } else if (burstTicksRemaining <= 0) {
            triggerEventDrivenWatchdogBurst(4)
        }
        val pkg = event.packageName?.toString() ?: return

        val prefs = applicationContext.getSharedPreferences("coramin_os_prefs", Context.MODE_PRIVATE)
        val isSettingsOrInstallerPkg = isSettingsOrInstallerPackage(pkg)
        val isLauncherPkg = isLauncherPackage(pkg)

        // Track which app icon the user touched or long-pressed on the Home Screen Launcher
        if (isLauncherPkg) {
            captureTouchedLauncherIconLabel(event)
        }

        if (isSettingsOrInstallerPkg || isLauncherPkg || pkg == "android" || pkg.contains("systemui", ignoreCase = true)) {
            if (shouldBlockUninstallAndTamper(applicationContext, prefs)) {
                val root = rootInActiveWindow
                if (isAttemptingToUninstallOrDeactivateCoramin(root, event, isLauncherPkg && !isSettingsOrInstallerPkg)) {
                    executeImmediateAntiUninstallBlock(prefs)
                    return
                }
            }
            if (isSettingsOrInstallerPkg) return
        }

        if (isIgnoredSystemPackage(applicationContext, pkg)) return
        if (!isFocusLockOrScheduleActive(prefs, applicationContext)) return

        val blockYoutubeFull = prefs.getBoolean(KEY_BLOCK_YOUTUBE_FULL_APP, true)
        val blockYoutubeShorts = prefs.getBoolean(KEY_BLOCK_YOUTUBE_SHORTS, true)
        val blockInstagramReels = prefs.getBoolean(KEY_BLOCK_INSTAGRAM_REELS, true)

        // 1. Full App Block check (YouTube full app, TikTok, Instagram, Facebook, or any app toggled by user)
        if (shouldBlockPackageCompletely(prefs, pkg)) {
            executeImmediateAppBlock(prefs, pkg)
            return
        }

        // 2. Surgical YouTube Shorts Blocker (when full YouTube app is allowed, blocks Shorts player)
        if (pkg == "com.google.android.youtube" && !blockYoutubeFull && blockYoutubeShorts) {
            val root = rootInActiveWindow
            if (isYoutubeShortsActive(root, event)) {
                val nowMs = System.currentTimeMillis()
                performGlobalAction(GLOBAL_ACTION_BACK)
                if (nowMs - lastInterceptTimestampMs >= 1200L) {
                    lastInterceptTimestampMs = nowMs
                    SoundEngine.triggerViolationSiren(1)
                    showToastOnMain(
                        applicationContext,
                        "🛡️ YouTube Shorts Blocked! Only normal study videos allowed."
                    )
                    incrementBlockedCounter(prefs, "YouTube Shorts")
                }
            }
            return
        }

        // 3. Surgical Instagram Reels Blocker
        if (pkg == "com.instagram.android" && blockInstagramReels) {
            val root = rootInActiveWindow
            if (isInstagramReelsActive(root, event)) {
                executeImmediateAppBlock(prefs, pkg)
                return
            }
        }

        // 4. Real Browser Website Blocker over Wi-Fi / Mobile Data
        val blockBrowserWebsites = prefs.getBoolean(KEY_BLOCK_BROWSER_WEBSITES, true)
        if (blockBrowserWebsites && isBrowserPackage(pkg)) {
            val root = rootInActiveWindow
            val matchedSite = detectBlockedWebsiteInBrowser(root, prefs)
            if (matchedSite != null) {
                executeImmediateAppBlock(prefs, "Website: $matchedSite")
            }
        }
    }

    private fun executeImmediateAntiUninstallBlock(prefs: android.content.SharedPreferences) {
        // 0ms cooldown on cancelling and kicking back to Home Screen so rapid taps can NEVER slip through!
        clickCancelButtonAcrossAllWindows()
        performGlobalAction(GLOBAL_ACTION_BACK)
        performGlobalAction(GLOBAL_ACTION_HOME)
        sendUserToHomeScreen(applicationContext)

        // Follow-up rapid pulses to destroy any secondary confirmation or OEM bottom-sheet dialog
        watchdogHandler.postDelayed({
            clickCancelButtonAcrossAllWindows()
            performGlobalAction(GLOBAL_ACTION_BACK)
            performGlobalAction(GLOBAL_ACTION_HOME)
            sendUserToHomeScreen(applicationContext)
        }, 140L)
        watchdogHandler.postDelayed({
            clickCancelButtonAcrossAllWindows()
            performGlobalAction(GLOBAL_ACTION_HOME)
        }, 320L)

        val nowAntiMs = System.currentTimeMillis()
        if (nowAntiMs - lastAntiUninstallBlockMs >= 1500L) {
            lastAntiUninstallBlockMs = nowAntiMs
            interceptAndShowRealBlockShield(
                applicationContext,
                prefs,
                "Anti-Uninstall Shield"
            )
            showToastOnMain(
                applicationContext,
                "🔒 Protected by Focus Guard • Uninstall Blocked"
            )
        }
    }

    private fun executeImmediateAppBlock(
        prefs: android.content.SharedPreferences,
        pkgOrLabel: String
    ) {
        // Always kick the blocked app out of the foreground immediately (0ms cooldown)
        performGlobalAction(GLOBAL_ACTION_BACK)
        performGlobalAction(GLOBAL_ACTION_HOME)
        sendUserToHomeScreen(applicationContext)

        val nowMs = System.currentTimeMillis()
        if (nowMs - lastInterceptTimestampMs >= 1000L) {
            lastInterceptTimestampMs = nowMs
            interceptAndShowRealBlockShield(applicationContext, prefs, pkgOrLabel)
        }
    }

    private fun isSettingsOrInstallerPackage(pkg: String): Boolean {
        return pkg.contains("settings", ignoreCase = true) ||
            pkg.contains("packageinstaller", ignoreCase = true) ||
            pkg.contains("appdetail", ignoreCase = true) ||
            pkg.contains("appmanager", ignoreCase = true) ||
            pkg.contains("securitycenter", ignoreCase = true) ||
            pkg.contains("safecenter", ignoreCase = true) ||
            pkg.contains("permissioncontroller", ignoreCase = true) ||
            pkg.contains("uninstaller", ignoreCase = true) ||
            pkg.contains("deviceadmin", ignoreCase = true)
    }

    private fun isLauncherPackage(pkg: String): Boolean {
        return pkg.contains("launcher", ignoreCase = true) ||
            pkg.contains("miui.home", ignoreCase = true) ||
            pkg.contains("trebuchet", ignoreCase = true) ||
            pkg.contains("oppo.launcher", ignoreCase = true) ||
            pkg.contains("oplus.launcher", ignoreCase = true) ||
            pkg.contains("sec.android.app.launcher", ignoreCase = true) ||
            pkg.contains("transsion", ignoreCase = true) ||
            pkg.contains("bbk.launcher", ignoreCase = true)
    }

    private fun captureTouchedLauncherIconLabel(event: AccessibilityEvent) {
        val candidates = mutableListOf<String>()
        event.contentDescription?.toString()?.trim()?.let { if (it.isNotEmpty()) candidates.add(it) }
        event.text?.forEach { t ->
            t?.toString()?.trim()?.let { if (it.isNotEmpty()) candidates.add(it) }
        }
        runCatching {
            val src = event.source
            src?.text?.toString()?.trim()?.let { if (it.isNotEmpty()) candidates.add(it) }
            src?.contentDescription?.toString()?.trim()?.let { if (it.isNotEmpty()) candidates.add(it) }
            src?.parent?.text?.toString()?.trim()?.let { if (it.isNotEmpty()) candidates.add(it) }
            src?.parent?.contentDescription?.toString()?.trim()?.let { if (it.isNotEmpty()) candidates.add(it) }
            if (src != null) {
                collectVisibleNodeTexts(src, candidates, depth = 10)
            }
        }

        // If any touched/focused node mentions Coramin, lock in lastCoraminTouchedTimestampMs so popup focus never overwrites it!
        if (candidates.any { it.contains("Coramin", ignoreCase = true) }) {
            lastCoraminTouchedTimestampMs = System.currentTimeMillis()
            lastLauncherTouchedIconLabel = "Coramin OS"
            lastLauncherTouchTimestampMs = System.currentTimeMillis()
            return
        }

        val type = event.eventType
        if (type != AccessibilityEvent.TYPE_VIEW_LONG_CLICKED &&
            type != AccessibilityEvent.TYPE_VIEW_CLICKED
        ) {
            return
        }

        val ignoreMenuWords = listOf(
            "uninstall", "app info", "remove", "share", "select", "edit", "widgets",
            "আনইনস্টল", "অ্যাপ তথ্য", "মুছে ফেলুন", "বাতিল"
        )
        for (c in candidates) {
            val isMenuAction = ignoreMenuWords.any { w -> c.contains(w, ignoreCase = true) }
            if (!isMenuAction) {
                // Only update to a non-Coramin label if Coramin wasn't just long-pressed in the last 4 seconds
                if ((System.currentTimeMillis() - lastCoraminTouchedTimestampMs) > 4000L) {
                    lastLauncherTouchedIconLabel = c
                    lastLauncherTouchTimestampMs = System.currentTimeMillis()
                }
                break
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
        if (node == null || depth > 18) return
        if (node.isVisibleToUser) {
            node.text?.toString()?.trim()?.let { txt ->
                if (txt.isNotEmpty() && !isOurOwnShieldText(txt)) {
                    outList.add(txt)
                }
            }
            node.contentDescription?.toString()?.trim()?.let { desc ->
                if (desc.isNotEmpty() && !isOurOwnShieldText(desc)) {
                    outList.add(desc)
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

    private fun isOurOwnShieldText(text: String): Boolean {
        return text.contains("Focus Guard", ignoreCase = true) ||
            text.contains("Anti-Uninstall Shield", ignoreCase = true) ||
            text.contains("FOCUS SHIELD ACTIVE", ignoreCase = true) ||
            text.contains("Back to Study", ignoreCase = true)
    }

    private fun clickCancelButtonAcrossAllWindows() {
        val roots = mutableListOf<AccessibilityNodeInfo>()
        rootInActiveWindow?.let { roots.add(it) }
        runCatching {
            windows?.forEach { win ->
                win.root?.let { r -> roots.add(r) }
            }
        }
        val cancelWords = listOf("Cancel", "CANCEL", "বাতিল", "Don't allow", "No", "না")
        for (r in roots) {
            for (word in cancelWords) {
                val nodes = runCatching { r.findAccessibilityNodeInfosByText(word) }.getOrNull()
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
    }

    private fun isAttemptingToUninstallOrDeactivateCoramin(
        root: AccessibilityNodeInfo?,
        event: AccessibilityEvent?,
        isLauncherPkg: Boolean
    ): Boolean {
        val rootPkg = root?.packageName?.toString().orEmpty()
        // Never inspect our own app window
        if (rootPkg == applicationContext.packageName) return false

        val visibleTexts = mutableListOf<String>()
        val perWindowTexts = mutableListOf<List<String>>()

        if (root != null) {
            val rootList = mutableListOf<String>()
            collectVisibleNodeTexts(root, rootList)
            if (rootList.isNotEmpty()) {
                visibleTexts.addAll(rootList)
                perWindowTexts.add(rootList)
            }
        }
        // Also collect from any dialog / floating windows (e.g. ColorOS bottom-sheet or AlertDialog)
        runCatching {
            windows?.forEach { win ->
                val winRoot = win.root
                if (winRoot != null && winRoot.packageName?.toString() != applicationContext.packageName) {
                    val wList = mutableListOf<String>()
                    collectVisibleNodeTexts(winRoot, wList)
                    if (wList.isNotEmpty()) {
                        visibleTexts.addAll(wList)
                        perWindowTexts.add(wList)
                    }
                }
            }
        }
        // Also include event text if present
        event?.text?.forEach { t ->
            val s = t?.toString()?.trim().orEmpty()
            if (s.isNotEmpty() && !isOurOwnShieldText(s)) {
                visibleTexts.add(s)
            }
        }
        event?.contentDescription?.toString()?.trim()?.let { s ->
            if (s.isNotEmpty() && !isOurOwnShieldText(s)) {
                visibleTexts.add(s)
            }
        }

        val cls = event?.className?.toString().orEmpty()
        if (cls.contains("UninstallerActivity", ignoreCase = true) ||
            cls.contains("UninstallAppProgress", ignoreCase = true)
        ) {
            return true
        }

        if (visibleTexts.isEmpty()) return false

        // CRITICAL FIX 1: Always allow APK Updates ("Do you want to update this app?" / "Update" / "Install")
        val hasUninstallOrDeactivateWord = visibleTexts.any { line ->
            line.contains("uninstall", ignoreCase = true) ||
                line.contains("আনইনস্টল") ||
                line.contains("deactivate", ignoreCase = true) ||
                line.contains("নিষ্ক্রিয়")
        }
        val isUpdatingOrInstallingApk = !hasUninstallOrDeactivateWord && visibleTexts.any { line ->
            line.contains("update this app", ignoreCase = true) ||
                line.contains("Do you want to update", ignoreCase = true) ||
                line.contains("Do you want to install", ignoreCase = true) ||
                line.equals("Update", ignoreCase = true) ||
                line.equals("Install", ignoreCase = true) ||
                line.contains("আপডেট", ignoreCase = true)
        }
        if (isUpdatingOrInstallingApk) {
            return false
        }

        // CRITICAL FIX 2: Never block the user while they are granting a permission that is NOT yet granted!
        if (!CoraminDeviceAdminReceiver.isAntiUninstallActive(applicationContext)) {
            val isActivatingDeviceAdmin = visibleTexts.any { line ->
                line.contains("Activate", ignoreCase = true) ||
                    line.contains("সক্রিয়", ignoreCase = true)
            } && !visibleTexts.any { line ->
                line.contains("Deactivate", ignoreCase = true) ||
                    line.contains("নিষ্ক্রিয়", ignoreCase = true)
            }
            if (isActivatingDeviceAdmin) return false
        }
        if (!isUsageStatsPermissionGranted(applicationContext)) {
            val isGrantingUsageAccess = visibleTexts.any { line ->
                line.contains("Usage access", ignoreCase = true) ||
                    line.contains("usage data", ignoreCase = true) ||
                    line.contains("ব্যবহারের অ্যাক্সেস", ignoreCase = true)
            }
            if (isGrantingUsageAccess) return false
        }
        if (!Settings.canDrawOverlays(applicationContext)) {
            val isGrantingOverlay = visibleTexts.any { line ->
                line.contains("Display over other apps", ignoreCase = true) ||
                    line.contains("Appear on top", ignoreCase = true) ||
                    line.contains("অন্যান্য অ্যাপের উপর", ignoreCase = true)
            }
            if (isGrantingOverlay) return false
        }
        if (!CoraminDeviceAdminReceiver.isIgnoringBatteryOptimizations(applicationContext)) {
            val isGrantingBattery = visibleTexts.any { line ->
                line.contains("battery optimization", ignoreCase = true) ||
                    line.contains("always run in background", ignoreCase = true) ||
                    line.contains("ব্যাটারি অপ্টিমাইজেশন", ignoreCase = true)
            }
            if (isGrantingBattery) return false
        }

        // CRITICAL FIX 3: Unconditionally block any explicit Uninstall Confirmation Dialog or Device Admin Deactivation Dialog
        // even if the OEM dialog only shows the App Icon without repeating the text "Coramin"!
        val hasExplicitUninstallDialogPhrase = visibleTexts.any { line ->
            line.contains("Do you want to uninstall", ignoreCase = true) ||
                line.contains("will be uninstalled", ignoreCase = true) ||
                line.contains("Uninstall this app", ignoreCase = true) ||
                line.contains("delete all its data", ignoreCase = true) ||
                line.contains("delete app data", ignoreCase = true) ||
                line.contains("Deactivate and uninstall", ignoreCase = true) ||
                line.contains("active device admin", ignoreCase = true) ||
                line.contains("Deactivate this device admin", ignoreCase = true) ||
                line.contains("আনইনস্টল করতে চান") ||
                line.contains("এই অ্যাপটি আনইনস্টল") ||
                line.contains("ডেটা মুছে")
        }
        if (hasExplicitUninstallDialogPhrase) {
            return true
        }

        // If Device Admin is ALREADY active, block any visit to Device Admin settings/deactivation screen unconditionally
        if (CoraminDeviceAdminReceiver.isAntiUninstallActive(applicationContext)) {
            if (cls.contains("DeviceAdminAdd", ignoreCase = true) ||
                cls.contains("DeviceAdminSettings", ignoreCase = true) ||
                visibleTexts.any {
                    it.contains("Deactivate", ignoreCase = true) ||
                        it.contains("Device admin apps", ignoreCase = true) ||
                        it.contains("Device administrators", ignoreCase = true) ||
                        it.contains("ডিভাইস অ্যাডমিন", ignoreCase = true) ||
                        it.contains("নিষ্ক্রিয়", ignoreCase = true)
                }
            ) {
                return true
            }
        }

        val hasCoraminText = visibleTexts.any { line ->
            line.contains("Coramin", ignoreCase = true)
        }

        // 1. On Home Screen Launcher:
        if (isLauncherPkg) {
            val hasPopupMenuOption = visibleTexts.any { line ->
                line.equals("Uninstall", ignoreCase = true) ||
                    line.equals("App info", ignoreCase = true) ||
                    line.equals("Remove", ignoreCase = true) ||
                    line.equals("Delete", ignoreCase = true) ||
                    line.contains("আনইনস্টল") ||
                    line.contains("অ্যাপ তথ্য") ||
                    line.contains("মুছে ফেলুন")
            }

            if (hasCoraminText && !hasPopupMenuOption) {
                lastCoraminSeenOnLauncherMs = System.currentTimeMillis()
            }

            // (a) Any single node contains both "Coramin" AND ("uninstall" / "delete" / "remove" / "আনইনস্টল")
            val singleNodeUninstallCoramin = visibleTexts.any { line ->
                line.contains("Coramin", ignoreCase = true) &&
                    (line.contains("uninstall", ignoreCase = true) ||
                        line.contains("delete", ignoreCase = true) ||
                        line.contains("remove", ignoreCase = true) ||
                        line.contains("আনইনস্টল") ||
                        line.contains("মুছে"))
            }
            if (singleNodeUninstallCoramin) return true

            val touchedCoraminRecently =
                (System.currentTimeMillis() - lastCoraminTouchedTimestampMs) <= 25_000L ||
                    ((System.currentTimeMillis() - lastLauncherTouchTimestampMs) <= 20_000L &&
                        lastLauncherTouchedIconLabel.contains("Coramin", ignoreCase = true))

            // (b) Any compact popup / dialog / bottom-sheet window (<= 14 text items) with "Coramin" + Uninstall/App info
            val compactDialogHasCoraminUninstall = perWindowTexts.any { winTexts ->
                winTexts.size in 1..14 &&
                    winTexts.any { it.contains("Coramin", ignoreCase = true) } &&
                    winTexts.any { line ->
                        line.equals("Uninstall", ignoreCase = true) ||
                            line.equals("App info", ignoreCase = true) ||
                            line.contains("Uninstall", ignoreCase = true) ||
                            line.contains("আনইনস্টল") ||
                            line.contains("অ্যাপ তথ্য") ||
                            line.contains("মুছে ফেলুন")
                    }
            }
            if (compactDialogHasCoraminUninstall) {
                return true
            }

            // (c) Dialog with Cancel + Uninstall/OK/Delete (even if Home Screen blurred out Coramin text!)
            val hasCancelButton = visibleTexts.any { line ->
                line.equals("Cancel", ignoreCase = true) ||
                    line.contains("বাতিল") ||
                    line.equals("No", ignoreCase = true) ||
                    line.equals("Keep", ignoreCase = true)
            }
            val hasUninstallAction = visibleTexts.any { line ->
                line.contains("Uninstall", ignoreCase = true) ||
                    line.contains("আনইনস্টল") ||
                    line.equals("Delete", ignoreCase = true) ||
                    line.equals("OK", ignoreCase = true) ||
                    line.contains("মুছে ফেলুন")
            }
            val seenCoraminRecentlyOnPage = (System.currentTimeMillis() - lastCoraminSeenOnLauncherMs) <= 15_000L
            if (hasCancelButton && hasUninstallAction && (hasCoraminText || touchedCoraminRecently || seenCoraminRecentlyOnPage)) {
                return true
            }

            // (d) User touched/long-pressed "Coramin OS" icon and popup menu is visible
            if (touchedCoraminRecently && hasPopupMenuOption) {
                return true
            }

            return false
        }

        // 2. Inside PackageInstaller / Settings / AppDetail / AppManager / AccessibilitySettings:
        if (!hasCoraminText) return false

        if (cls.contains("InstalledAppDetails", ignoreCase = true) ||
            cls.contains("AppInfoDashboard", ignoreCase = true) ||
            cls.contains("SpaActivity", ignoreCase = true)
        ) {
            return true
        }

        // Since Accessibility Service is ALREADY running, block any Accessibility settings screen showing Coramin OS
        if ((System.currentTimeMillis() - serviceConnectedTimestampMs) > 2000L) {
            if (cls.contains("InstalledAccessibilityService", ignoreCase = true) ||
                cls.contains("ToggleAccessibilityServicePreferenceFragment", ignoreCase = true) ||
                cls.contains("AccessibilitySettings", ignoreCase = true) ||
                visibleTexts.any {
                    it.contains("Use Coramin", ignoreCase = true) ||
                        it.contains("Use service", ignoreCase = true) ||
                        it.contains("Coramin OS shortcut", ignoreCase = true) ||
                        it.contains("Stop Coramin", ignoreCase = true) ||
                        it.contains("Turn off Coramin", ignoreCase = true) ||
                        it.contains("Accessibility", ignoreCase = true) ||
                        it.contains("Downloaded apps", ignoreCase = true) ||
                        it.contains("Installed apps", ignoreCase = true) ||
                        it.contains("অ্যাক্সেসিবিলিটি", ignoreCase = true)
                }
            ) {
                return true
            }
        }

        val dangerKeywords = listOf(
            "Uninstall",
            "Do you want to uninstall",
            "will be uninstalled",
            "Deactivate",
            "Force stop",
            "Clear data",
            "Clear storage",
            "Storage usage",
            "Stop Coramin",
            "Turn off",
            "Disable",
            "Delete app",
            "App info",
            "আনইনস্টল",
            "বন্ধ করুন",
            "নিষ্ক্রিয়",
            "জোরপূর্বক বন্ধ",
            "মুছে ফেলুন",
            "অ্যাপ তথ্য"
        )
        val hasDangerAction = visibleTexts.any { line ->
            dangerKeywords.any { kw -> line.contains(kw, ignoreCase = true) }
        }
        return hasDangerAction
    }

    private fun isYoutubeShortsActive(
        root: AccessibilityNodeInfo?,
        event: AccessibilityEvent?
    ): Boolean {
        val cls = event?.className?.toString().orEmpty()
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
        event: AccessibilityEvent?
    ): Boolean {
        val cls = event?.className?.toString().orEmpty()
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
        const val KEY_UNINSTALL_ALLOWED_UNTIL_MS = "uninstall_allowed_until_epoch_ms"
        const val KEY_HARD_LOCK_UNTIL_EPOCH_MS = "hard_lock_until_epoch_ms"
        const val KEY_HARD_LOCK_TOTAL_DAYS = "hard_lock_total_days"
        const val KEY_ONE_WAY_APP_LOCK_PREFIX = "one_way_lock_until_"
        const val KEY_USER_BLOCKED_PACKAGES_SET = "user_blocked_packages_set"
        const val KEY_USER_UNBLOCKED_PACKAGES_SET = "user_unblocked_packages_set"
        const val KEY_ALWAYS_ENFORCE_BLOCKER = "always_enforce_blocker"
        const val KEY_HOME_WIFI_ONLY_MODE = "home_wifi_only_mode"
        const val KEY_SAVED_HOME_WIFI_SSID = "saved_home_wifi_ssid"
        const val KEY_SAVED_HOME_GATEWAY_IP = "saved_home_gateway_ip"
        const val KEY_BLOCK_BROWSER_WEBSITES = "block_browser_websites"
        const val KEY_BLOCK_YOUTUBE_FULL_APP = "block_youtube_full_app"
        const val KEY_BLOCK_YOUTUBE_SHORTS = "block_youtube_shorts"
        const val KEY_BLOCK_INSTAGRAM_REELS = "block_instagram_reels"
        const val KEY_BLOCK_TIKTOK = "block_tiktok_feed"
        const val KEY_BLOCK_FACEBOOK = "block_facebook_watch"
        const val KEY_BLOCK_REDDIT_SOCIAL = "block_reddit_social"
        const val KEY_BLOCK_FREE_FIRE_GAMES = "block_free_fire_games"
        const val KEY_LOCK_DIGITAL_WELLBEING_APP = "lock_digital_wellbeing_app"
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
        var activeServiceInstance: CoraminFocusAccessibilityService? = null

        @Volatile
        private var serviceConnectedTimestampMs: Long = 0L

        @Volatile
        private var lastInterceptTimestampMs: Long = 0L

        @Volatile
        private var lastAntiUninstallBlockMs: Long = 0L

        @Volatile
        private var lastLauncherTouchedIconLabel: String = ""

        @Volatile
        private var lastLauncherTouchTimestampMs: Long = 0L

        @Volatile
        private var lastCoraminTouchedTimestampMs: Long = 0L

        @Volatile
        private var lastCoraminSeenOnLauncherMs: Long = 0L

        @Volatile
        private var lastKnownForegroundPkg: String? = null

        @Volatile
        private var activeOverlayView: LinearLayout? = null

        /**
         * Returns the maximum active expiration timestamp across both the global Multi-Day Hard Lock
         * (`KEY_HARD_LOCK_UNTIL_EPOCH_MS`) AND any per-app One-Way Lock (`KEY_ONE_WAY_APP_LOCK_PREFIX*`).
         * Automatically cleans up any expired timestamps!
         */
        fun getMaxActiveLockUntilEpochMs(prefs: android.content.SharedPreferences): Long {
            val now = System.currentTimeMillis()
            var maxUntil = 0L
            val globalUntil = prefs.getLong(KEY_HARD_LOCK_UNTIL_EPOCH_MS, 0L)
            if (globalUntil > now) {
                maxUntil = globalUntil
            } else if (globalUntil > 0L) {
                prefs.edit()
                    .putLong(KEY_HARD_LOCK_UNTIL_EPOCH_MS, 0L)
                    .putBoolean(KEY_STRICT_MODE, false)
                    .apply()
            }

            val expiredKeys = mutableListOf<String>()
            for ((k, v) in prefs.all) {
                if (k.startsWith(KEY_ONE_WAY_APP_LOCK_PREFIX)) {
                    val ts = (v as? Long) ?: 0L
                    if (ts > now) {
                        if (ts > maxUntil) maxUntil = ts
                    } else if (ts > 0L) {
                        expiredKeys.add(k)
                    }
                }
            }
            if (expiredKeys.isNotEmpty()) {
                val ed = prefs.edit()
                expiredKeys.forEach { ed.remove(it) }
                if (maxUntil == 0L) {
                    ed.putBoolean(KEY_STRICT_MODE, false)
                }
                ed.apply()
            }
            return maxUntil
        }

        /**
         * Returns true whenever ANY lock period is currently active:
         * - Global 7/15/30-day Hard Lock timer, OR
         * - Any per-app 7/15/30-day One-Way Lock timer, OR
         * - Active Study Schedule / Master Study Window with Strict Mode enabled.
         * Before this lock period ends, Coramin OS CANNOT be unlocked or uninstalled!
         */
        fun isAnyLockPeriodActive(
            prefs: android.content.SharedPreferences,
            context: Context? = null
        ): Boolean {
            if (getMaxActiveLockUntilEpochMs(prefs) > System.currentTimeMillis()) {
                return true
            }
            if (prefs.getBoolean(KEY_STRICT_MODE, true) && isFocusLockOrScheduleActive(prefs, context)) {
                return true
            }
            return false
        }

        /**
         * Returns true whenever Anti-Uninstall & Settings Tamper Protection should block
         * uninstalling Coramin OS or disabling its permissions from outside the app.
         */
        fun shouldBlockUninstallAndTamper(
            context: Context,
            prefs: android.content.SharedPreferences
        ): Boolean {
            // 1. If ANY Lock Period is active (Multi-Day Hard Lock, Per-App Lock, or Active Study Period),
            // NEVER allow uninstalling under any circumstances!
            if (isAnyLockPeriodActive(prefs, context)) {
                return true
            }
            // 2. Only when NO Lock Period is active (Free Time), if user clicked "🔓 Uninstall (Free Time)"
            // inside the app, allow a 60-second grace window for the OS uninstall dialog to complete
            val allowedUntil = prefs.getLong(KEY_UNINSTALL_ALLOWED_UNTIL_MS, 0L)
            if (allowedUntil > 0L && System.currentTimeMillis() < allowedUntil) {
                return false
            }
            // 3. Whenever Device Admin or Anti-Uninstall Shield is active, ALWAYS block outside uninstall!
            if (CoraminDeviceAdminReceiver.isAntiUninstallActive(context)) {
                return true
            }
            if (prefs.getBoolean(KEY_ANTI_UNINSTALL_SHIELD, true)) {
                return true
            }
            return false
        }

        /**
         * Triggered immediately when Android OS calls CoraminDeviceAdminReceiver.onDisableRequested()
         * or onDisabled() — works even if Accessibility Service is delayed by drawing the full-screen
         * overlay shield and launching Home + MainActivity across 5 rapid pulses.
         */
        fun triggerEmergencyAntiUninstallIntervention(context: Context) {
            val appCtx = context.applicationContext
            val prefs = appCtx.getSharedPreferences("coramin_os_prefs", Context.MODE_PRIVATE)
            val mainHandler = Handler(Looper.getMainLooper())

            val pulseAction = {
                runCatching {
                    activeServiceInstance?.clickCancelButtonAcrossAllWindows()
                    activeServiceInstance?.performGlobalAction(GLOBAL_ACTION_BACK)
                    activeServiceInstance?.performGlobalAction(GLOBAL_ACTION_HOME)
                }
                sendUserToHomeScreen(appCtx)
                runCatching {
                    val bringToFront = Intent(appCtx, MainActivity::class.java).apply {
                        addFlags(
                            Intent.FLAG_ACTIVITY_NEW_TASK or
                                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                                Intent.FLAG_ACTIVITY_SINGLE_TOP
                        )
                    }
                    appCtx.startActivity(bringToFront)
                }
            }

            pulseAction()
            interceptAndShowRealBlockShield(appCtx, prefs, "Anti-Uninstall Shield")
            showToastOnMain(appCtx, "🔒 Protected by Focus Guard • Uninstall Blocked")

            listOf(120L, 280L, 500L, 850L).forEach { delayMs ->
                mainHandler.postDelayed({ pulseAction() }, delayMs)
            }
        }

        fun sendUserToHomeScreen(context: Context) {
            runCatching {
                activeServiceInstance?.performGlobalAction(GLOBAL_ACTION_HOME)
            }
            runCatching {
                val homeIntent = Intent(Intent.ACTION_MAIN).apply {
                    addCategory(Intent.CATEGORY_HOME)
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                context.applicationContext.startActivity(homeIntent)
            }
        }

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

        @Volatile
        private var lastDetectedRealWifiGateway: String = ""

        @Suppress("DEPRECATION")
        fun getLiveConnectedWifiSsid(context: Context): String {
            return try {
                val wm = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? android.net.wifi.WifiManager
                val raw = wm?.connectionInfo?.ssid?.trim()?.removeSurrounding("\"").orEmpty()
                if (raw.isNotBlank() && !raw.equals("<unknown ssid>", ignoreCase = true) && raw != "0x") {
                    raw
                } else {
                    ""
                }
            } catch (_: Throwable) {
                ""
            }
        }

        fun saveHomeWifiNameAndBindCurrentNetwork(context: Context, wifiName: String) {
            val prefs = context.getSharedPreferences("coramin_os_prefs", Context.MODE_PRIVATE)
            val cleanName = wifiName.trim().ifBlank { "Home Wi-Fi" }
            val (_, detectedGw) = queryRawWifiConnectionAndGateway(context)
            prefs.edit()
                .putString(KEY_SAVED_HOME_WIFI_SSID, cleanName)
                .putString("router_ssid", cleanName)
                .putString(KEY_SAVED_HOME_GATEWAY_IP, detectedGw)
                .putBoolean(KEY_HOME_WIFI_ONLY_MODE, true)
                .commit()
            CoraminDeviceAdminReceiver.syncOsLevelProtection(context)
        }

        /**
         * Returns true when the phone is connected to the user's Home Wi-Fi.
         * Automatically unlocks apps when the user steps outside (Mobile Data or Wi-Fi disconnected).
         */
        fun isCurrentlyAtHomeOnWifi(
            context: Context,
            prefs: android.content.SharedPreferences
        ): Boolean {
            return try {
                val (isWifiConnected, detectedGw) = queryRawWifiConnectionAndGateway(context)
                if (!isWifiConnected) return false

                // 1. Check Wi-Fi Name (SSID) only if user saved a custom SSID (ignore default placeholders)
                val savedHomeSsid = prefs.getString(KEY_SAVED_HOME_WIFI_SSID, "")?.trim().orEmpty()
                val isPlaceholderSsid = savedHomeSsid.isBlank() ||
                    savedHomeSsid.equals("Home_WiFi", ignoreCase = true) ||
                    savedHomeSsid.equals("Home Wi-Fi", ignoreCase = true)
                val liveSsid = getLiveConnectedWifiSsid(context)
                if (!isPlaceholderSsid && liveSsid.isNotBlank()) {
                    return liveSsid.equals(savedHomeSsid, ignoreCase = true)
                }

                // 2. If OS masks live SSID (<unknown ssid>), verify subnet prefix only when both are non-blank
                val savedHomeGateway = prefs.getString(KEY_SAVED_HOME_GATEWAY_IP, "")?.trim().orEmpty()
                if (!isPlaceholderSsid && savedHomeGateway.isNotBlank() && detectedGw.isNotBlank()) {
                    val savedPrefix = savedHomeGateway.substringBeforeLast('.', savedHomeGateway)
                    val livePrefix = detectedGw.substringBeforeLast('.', detectedGw)
                    if (detectedGw != savedHomeGateway && livePrefix != savedPrefix) {
                        return false
                    }
                }
                true
            } catch (_: Throwable) {
                true
            }
        }

        /**
         * Activates a One-Way Multi-Day (7 / 15 / 30 Days) unbreakable Hard Lock timer.
         * One-Way Rule: Users CAN always add new apps to the blocklist, but CANNOT unblock any
         * blocked app or disable Strict Mode until the countdown finishes.
         */
        fun activateMultiDayHardLock(context: Context, days: Int) {
            val safeDays = days.coerceIn(1, 365)
            val prefs = context.getSharedPreferences("coramin_os_prefs", Context.MODE_PRIVATE)
            val requestedUntilMs = System.currentTimeMillis() + (safeDays.toLong() * 24L * 60L * 60L * 1000L)
            val existingUntilMs = prefs.getLong(KEY_HARD_LOCK_UNTIL_EPOCH_MS, 0L)
            // One-Way: only allow extending the lock duration, never shortening an active lock!
            val finalUntilMs = maxOf(existingUntilMs, requestedUntilMs)

            val editor = prefs.edit()
                .putLong(KEY_HARD_LOCK_UNTIL_EPOCH_MS, finalUntilMs)
                .putInt(KEY_HARD_LOCK_TOTAL_DAYS, safeDays)
                .putBoolean(KEY_STRICT_MODE, true)
                .putBoolean(KEY_ANTI_UNINSTALL_SHIELD, true)
                .putLong(KEY_UNINSTALL_ALLOWED_UNTIL_MS, 0L)
            editor.commit()
            CoraminDeviceAdminReceiver.syncOsLevelProtection(context)
        }

        /**
         * Locks a specific app package One-Way for 7, 15, or 30 days so it cannot be unblocked.
         */
        fun lockSinglePackageForDays(context: Context, packageName: String, days: Int) {
            val safeDays = days.coerceIn(1, 365)
            setPackageBlocked(context, packageName, true)
            val prefs = context.getSharedPreferences("coramin_os_prefs", Context.MODE_PRIVATE)
            val requestedUntilMs = System.currentTimeMillis() + (safeDays.toLong() * 24L * 60L * 60L * 1000L)
            val existingUntilMs = prefs.getLong(KEY_ONE_WAY_APP_LOCK_PREFIX + packageName, 0L)
            prefs.edit()
                .putLong(KEY_ONE_WAY_APP_LOCK_PREFIX + packageName, maxOf(existingUntilMs, requestedUntilMs))
                .putBoolean(KEY_STRICT_MODE, true)
                .putBoolean(KEY_ANTI_UNINSTALL_SHIELD, true)
                .putLong(KEY_UNINSTALL_ALLOWED_UNTIL_MS, 0L)
                .commit()
            CoraminDeviceAdminReceiver.syncOsLevelProtection(context)
        }

        fun isPackageOneWayLocked(prefs: android.content.SharedPreferences, packageName: String): Boolean {
            if (isMultiDayHardLockActive(prefs)) return true
            val pkgUntil = prefs.getLong(KEY_ONE_WAY_APP_LOCK_PREFIX + packageName, 0L)
            if (pkgUntil <= 0L) return false
            val now = System.currentTimeMillis()
            if (now >= pkgUntil) {
                prefs.edit().remove(KEY_ONE_WAY_APP_LOCK_PREFIX + packageName).apply()
                return false
            }
            return true
        }

        fun getPackageRemainingLockLabel(prefs: android.content.SharedPreferences, packageName: String): String {
            val globalUntil = prefs.getLong(KEY_HARD_LOCK_UNTIL_EPOCH_MS, 0L)
            val pkgUntil = prefs.getLong(KEY_ONE_WAY_APP_LOCK_PREFIX + packageName, 0L)
            val effectiveUntil = maxOf(globalUntil, pkgUntil)
            val remMs = (effectiveUntil - System.currentTimeMillis()).coerceAtLeast(0L)
            if (remMs <= 0L) return ""
            val totalHours = remMs / (1000L * 60L * 60L)
            val days = totalHours / 24L
            val hours = totalHours % 24L
            return if (days > 0L) "🔒 ${days}d ${hours}h left" else "🔒 ${hours}h left"
        }

        fun isMultiDayHardLockActive(prefs: android.content.SharedPreferences): Boolean {
            val untilMs = prefs.getLong(KEY_HARD_LOCK_UNTIL_EPOCH_MS, 0L)
            if (untilMs <= 0L) return false
            val now = System.currentTimeMillis()
            if (now >= untilMs) {
                // Timer has finished! Automatically clear the expired lock & strict mode so it unlocks immediately!
                prefs.edit()
                    .putLong(KEY_HARD_LOCK_UNTIL_EPOCH_MS, 0L)
                    .putBoolean(KEY_STRICT_MODE, false)
                    .apply()
                return false
            }
            return true
        }

        fun getRemainingHardLockLabel(prefs: android.content.SharedPreferences): String {
            val untilMs = getMaxActiveLockUntilEpochMs(prefs)
            if (untilMs <= 0L) return "Not Locked"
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
            // 1. Home Wi-Fi Geofence Mode: when enabled, unlock automatically when user steps outside Home Wi-Fi
            val homeWifiOnlyMode = prefs.getBoolean(KEY_HOME_WIFI_ONLY_MODE, true)
            if (homeWifiOnlyMode && context != null) {
                if (!isCurrentlyAtHomeOnWifi(context, prefs)) {
                    return false
                }
            }

            // 2. If an active 7/15/30-day Hard Lock timer (global or per-app) is still counting down, enforce lock
            if (isMultiDayHardLockActive(prefs) || getMaxActiveLockUntilEpochMs(prefs) > System.currentTimeMillis()) {
                return true
            }

            // 3. Check Master Daily Study Window & Daily Study Schedule Slots!
            // Once the study time ends, return false so the lock opens automatically!
            val now = LocalTime.now()
            val nowMin = now.hour * 60 + now.minute

            val masterStartMin = prefs.getInt("study_start_hour", 6) * 60 + prefs.getInt("study_start_min", 0)
            val masterEndMin = prefs.getInt("study_end_hour", 23) * 60 + prefs.getInt("study_end_min", 59)

            // If current time is outside the Master Daily Study Window, ALWAYS unlock immediately!
            if (!isNowInMinuteWindow(nowMin, masterStartMin, masterEndMin)) {
                return false
            }

            val alwaysEnforce = prefs.getBoolean(KEY_ALWAYS_ENFORCE_BLOCKER, true)
            if (alwaysEnforce) {
                return true
            }

            val morningOn = prefs.getBoolean(KEY_SCHEDULE_MORNING, true)
            val afternoonOn = prefs.getBoolean(KEY_SCHEDULE_AFTERNOON, true)
            val nightOn = prefs.getBoolean(KEY_SCHEDULE_NIGHT, true)

            // If all individual slots are turned off, enforce based on the Master Daily Study Window above
            if (!morningOn && !afternoonOn && !nightOn) {
                return true
            }

            val morningStart = prefs.getInt(KEY_MORNING_START_MIN, 6 * 60)
            val morningEnd = prefs.getInt(KEY_MORNING_END_MIN, 8 * 60)
            val afternoonStart = prefs.getInt(KEY_AFTERNOON_START_MIN, 14 * 60)
            val afternoonEnd = prefs.getInt(KEY_AFTERNOON_END_MIN, 17 * 60)
            val nightStart = prefs.getInt(KEY_NIGHT_START_MIN, 20 * 60)
            val nightEnd = prefs.getInt(KEY_NIGHT_END_MIN, 23 * 60)

            if (morningOn && isNowInMinuteWindow(nowMin, morningStart, morningEnd)) return true
            if (afternoonOn && isNowInMinuteWindow(nowMin, afternoonStart, afternoonEnd)) return true
            if (nightOn && isNowInMinuteWindow(nowMin, nightStart, nightEnd)) return true

            return false
        }

        val FREE_FIRE_AND_GAME_PACKAGES = listOf(
            "com.dts.freefireth",
            "com.dts.freefiremax",
            "com.tencent.ig",
            "com.pubg.imobile",
            "com.pubg.krmobile",
            "com.mobile.legends",
            "com.supercell.clashofclans",
            "com.supercell.clashroyale",
            "com.activision.callofduty.shooter",
            "com.roblox.client",
            "com.ea.gp.fifamobile"
        )

        val DIGITAL_WELLBEING_PACKAGES = listOf(
            "com.google.android.apps.wellbeing",
            "com.coloros.digitalwellbeing",
            "com.oplus.digitalwellbeing",
            "com.samsung.android.forest",
            "com.xiaomi.misettings"
        )

        fun getBlockedPackagesSet(prefs: android.content.SharedPreferences): Set<String> {
            val raw = prefs.getString("blacklisted_apps", null)
                ?: "com.zhiliaoapp.musically,com.ss.android.ugc.trill,com.instagram.android,com.google.android.youtube,com.facebook.katana,com.reddit.frontpage,com.dts.freefireth,com.dts.freefiremax"
            val set = raw.split(",")
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .toMutableSet()

            // Permanent user-blocked set (never overwritten by background timers)
            val userSavedSet = prefs.getStringSet(KEY_USER_BLOCKED_PACKAGES_SET, emptySet()).orEmpty()
            set.addAll(userSavedSet)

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
            if (prefs.getBoolean(KEY_BLOCK_FREE_FIRE_GAMES, true)) {
                set.addAll(FREE_FIRE_AND_GAME_PACKAGES)
            }
            if (prefs.getBoolean(KEY_LOCK_DIGITAL_WELLBEING_APP, false)) {
                set.addAll(DIGITAL_WELLBEING_PACKAGES)
            }

            // Explicitly unblocked apps (when unlocked/expired) must always be respected
            val userUnblockedSet = prefs.getStringSet(KEY_USER_UNBLOCKED_PACKAGES_SET, emptySet()).orEmpty()
            set.removeAll(userUnblockedSet)

            return set
        }

        fun setPackageBlocked(
            context: Context,
            packageName: String,
            blocked: Boolean
        ) {
            val prefs = context.getSharedPreferences("coramin_os_prefs", Context.MODE_PRIVATE)
            // Enforce One-Way Lock: never allow unblocking if locked by 7/15/30-day One-Way Lock!
            if (!blocked && isPackageOneWayLocked(prefs, packageName)) {
                val remLabel = getPackageRemainingLockLabel(prefs, packageName)
                showToastOnMain(
                    context,
                    "🔒 One-Way Lock active ($remLabel)! Cannot unblock until timer expires."
                )
                return
            }

            val currentCsvSet = (prefs.getString("blacklisted_apps", "") ?: "")
                .split(",")
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .toMutableSet()

            val userBlockedSet = prefs.getStringSet(KEY_USER_BLOCKED_PACKAGES_SET, emptySet())
                .orEmpty()
                .toMutableSet()
            val userUnblockedSet = prefs.getStringSet(KEY_USER_UNBLOCKED_PACKAGES_SET, emptySet())
                .orEmpty()
                .toMutableSet()

            if (blocked) {
                currentCsvSet.add(packageName)
                userBlockedSet.add(packageName)
                userUnblockedSet.remove(packageName)
            } else {
                currentCsvSet.remove(packageName)
                userBlockedSet.remove(packageName)
                userUnblockedSet.add(packageName)
            }

            val editor = prefs.edit()
                .putString("blacklisted_apps", currentCsvSet.joinToString(", "))
                .putStringSet(KEY_USER_BLOCKED_PACKAGES_SET, userBlockedSet)
                .putStringSet(KEY_USER_UNBLOCKED_PACKAGES_SET, userUnblockedSet)

            // If global One-Way Lock is currently active and user just blocked a new app, lock it too!
            if (blocked && isMultiDayHardLockActive(prefs)) {
                val globalUntil = prefs.getLong(KEY_HARD_LOCK_UNTIL_EPOCH_MS, 0L)
                editor.putLong(KEY_ONE_WAY_APP_LOCK_PREFIX + packageName, globalUntil)
            }

            if (packageName == "com.google.android.youtube") {
                editor.putBoolean(KEY_BLOCK_YOUTUBE_FULL_APP, blocked)
            } else if (packageName == "com.instagram.android") {
                editor.putBoolean(KEY_BLOCK_INSTAGRAM_REELS, blocked)
            } else if (packageName == "com.zhiliaoapp.musically" || packageName == "com.ss.android.ugc.trill") {
                editor.putBoolean(KEY_BLOCK_TIKTOK, blocked)
            } else if (packageName == "com.facebook.katana" || packageName == "com.facebook.lite") {
                editor.putBoolean(KEY_BLOCK_FACEBOOK, blocked)
            } else if (packageName in FREE_FIRE_AND_GAME_PACKAGES) {
                if (blocked) {
                    editor.putBoolean(KEY_BLOCK_FREE_FIRE_GAMES, true)
                }
            }
            editor.commit()
            CoraminDeviceAdminReceiver.syncOsLevelProtection(context)
        }

        fun shouldBlockPackageCompletely(
            prefs: android.content.SharedPreferences,
            pkg: String
        ): Boolean {
            val userUnblockedSet = prefs.getStringSet(KEY_USER_UNBLOCKED_PACKAGES_SET, emptySet()).orEmpty()
            if (userUnblockedSet.any { it.equals(pkg, ignoreCase = true) }) {
                return false
            }
            val blockedSet = getBlockedPackagesSet(prefs)
            if (blockedSet.any { it.equals(pkg, ignoreCase = true) }) {
                return true
            }
            val blockTikTok = prefs.getBoolean(KEY_BLOCK_TIKTOK, true)
            if (blockTikTok && pkg.contains("tiktok", ignoreCase = true)) {
                return true
            }
            val blockGames = prefs.getBoolean(KEY_BLOCK_FREE_FIRE_GAMES, true)
            if (blockGames && (pkg.contains("freefire", ignoreCase = true) || pkg.contains("dts.freefire", ignoreCase = true))) {
                return true
            }
            val lockWellbeing = prefs.getBoolean(KEY_LOCK_DIGITAL_WELLBEING_APP, false)
            if (lockWellbeing && DIGITAL_WELLBEING_PACKAGES.any { it.equals(pkg, ignoreCase = true) }) {
                return true
            }
            return false
        }

        fun checkAndInterceptForegroundApp(context: Context) {
            val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
            if (pm != null && !pm.isInteractive) {
                return
            }

            val prefs = context.getSharedPreferences("coramin_os_prefs", Context.MODE_PRIVATE)
            if (!isFocusLockOrScheduleActive(prefs, context)) {
                dismissSystemOverlayWindow(context)
                return
            }

            // Prefer live Accessibility window package if service is active, fallback to UsageStatsManager
            val liveRootPkg = runCatching { activeServiceInstance?.rootInActiveWindow?.packageName?.toString() }.getOrNull()
            val currentPkg = if (!liveRootPkg.isNullOrBlank()) {
                liveRootPkg
            } else if (isUsageStatsPermissionGranted(context)) {
                detectForegroundPackageViaUsageStats(context)
            } else {
                null
            } ?: return

            if (isIgnoredSystemPackage(context, currentPkg)) {
                return
            }

            val blockYoutubeShorts = prefs.getBoolean(KEY_BLOCK_YOUTUBE_SHORTS, true)
            val shouldBlock = shouldBlockPackageCompletely(prefs, currentPkg) ||
                (currentPkg == "com.google.android.youtube" && blockYoutubeShorts && !isAccessibilityServiceEnabled(context))

            if (shouldBlock) {
                // Always kick the blocked app to Home Screen immediately so it never stays open underneath
                sendUserToHomeScreen(context)
                val nowMs = System.currentTimeMillis()
                if (nowMs - lastInterceptTimestampMs < 1100L) return
                lastInterceptTimestampMs = nowMs
                interceptAndShowRealBlockShield(context, prefs, currentPkg)
            }
        }

        fun detectForegroundPackageViaUsageStats(context: Context): String? {
            return try {
                val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
                    ?: return null
                val end = System.currentTimeMillis()
                val begin = end - 60_000L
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
         * Kicks the blocked app to the Android Home Screen AND shows the WindowManager overlay shield
         * without forcing the user inside Coramin OS!
         */
        fun interceptAndShowRealBlockShield(
            context: Context,
            prefs: android.content.SharedPreferences,
            pkg: String
        ) {
            val label = friendlyAppName(context, pkg)
            val pkgTimer = getPackageRemainingLockLabel(prefs, pkg)
            val globalTimer = if (isMultiDayHardLockActive(prefs)) getRemainingHardLockLabel(prefs) else ""
            val timerDisplay = when {
                pkgTimer.isNotBlank() -> pkgTimer.removePrefix("🔒 ").trim()
                globalTimer.isNotBlank() && globalTimer != "Not Locked" -> globalTimer
                else -> "Active Focus Lock"
            }

            incrementBlockedCounter(prefs, label)
            SoundEngine.triggerViolationSiren(1)
            sendUserToHomeScreen(context)

            Handler(Looper.getMainLooper()).post {
                if (isOverlayPermissionGranted(context)) {
                    showSystemOverlayBlockWindow(context.applicationContext, label, timerDisplay)
                } else {
                    showToastOnMain(
                        context,
                        "🔒 $label Locked ($timerDisplay)"
                    )
                }
            }
        }

        private fun showSystemOverlayBlockWindow(
            appContext: Context,
            blockedAppLabel: String,
            remainingTimerText: String
        ) {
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
                    setBackgroundColor(Color.parseColor("#F50B0F17"))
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
                    text = "🔒 APP LOCKED"
                    setTextColor(Color.parseColor("#EF4444"))
                    textSize = 13f
                    typeface = Typeface.DEFAULT_BOLD
                    gravity = Gravity.CENTER
                }

                val titleView = TextView(appContext).apply {
                    text = blockedAppLabel
                    setTextColor(Color.WHITE)
                    textSize = 24f
                    typeface = Typeface.DEFAULT_BOLD
                    gravity = Gravity.CENTER
                    setPadding(0, dp(8), 0, dp(12))
                }

                // Prominent Timer Box (Replaces PIN pad of normal App Lock with exact Remaining Lock Time!)
                val timerBox = TextView(appContext).apply {
                    text = "⏳ $remainingTimerText"
                    setTextColor(Color.parseColor("#F59E0B"))
                    textSize = 18f
                    typeface = Typeface.MONOSPACE
                    gravity = Gravity.CENTER
                    background = GradientDrawable().apply {
                        setColor(Color.parseColor("#0B0F17"))
                        cornerRadius = dp(14).toFloat()
                        setStroke(dp(1), Color.parseColor("#F59E0B"))
                    }
                    setPadding(dp(18), dp(14), dp(18), dp(14))
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply {
                        bottomMargin = dp(14)
                    }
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
                card.addView(timerBox)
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
                    text = "🏠 Back to Home Screen"
                    setTextColor(Color.parseColor("#0B0F17"))
                    textSize = 15f
                    typeface = Typeface.DEFAULT_BOLD
                    background = GradientDrawable().apply {
                        setColor(Color.parseColor("#10B981"))
                        cornerRadius = dp(14).toFloat()
                    }
                    setPadding(dp(20), dp(12), dp(20), dp(12))
                    setOnClickListener {
                        sendUserToHomeScreen(appContext)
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
                    val isLockedOneWay = isBlocked && isPackageOneWayLocked(prefs, pkg)
                    val remLabel = if (isLockedOneWay) getPackageRemainingLockLabel(prefs, pkg) else ""

                    items.add(
                        InstalledAppItem(
                            packageName = pkg,
                            appName = label,
                            iconBitmap = iconBmp,
                            usageMinutesToday = mins,
                            isBlocked = isBlocked,
                            isOneWayLocked = isLockedOneWay,
                            oneWayLockRemainingLabel = remLabel
                        )
                    )
                }

                // Also include any app that has usage today (catches games hidden inside ColorOS Game Space!)
                for ((pkg, mins) in usageMap) {
                    if (pkg != context.packageName && !isIgnoredSystemPackage(context, pkg) && seenPackages.add(pkg)) {
                        val isBlocked = blockedSet.any { it.equals(pkg, ignoreCase = true) }
                        val isLockedOneWay = isBlocked && isPackageOneWayLocked(prefs, pkg)
                        val remLabel = if (isLockedOneWay) getPackageRemainingLockLabel(prefs, pkg) else ""
                        val drawable = runCatching { pm.getApplicationIcon(pkg) }.getOrNull()
                        items.add(
                            InstalledAppItem(
                                packageName = pkg,
                                appName = friendlyAppName(context, pkg),
                                iconBitmap = drawable?.let { drawableToBitmap(it, 72) },
                                usageMinutesToday = mins,
                                isBlocked = isBlocked,
                                isOneWayLocked = isLockedOneWay,
                                oneWayLockRemainingLabel = remLabel
                            )
                        )
                    }
                }

                val wellKnownApps = listOf(
                    "com.dts.freefireth" to "Free Fire",
                    "com.dts.freefiremax" to "Free Fire MAX",
                    "com.tencent.ig" to "PUBG Mobile",
                    "com.google.android.youtube" to "YouTube",
                    "com.instagram.android" to "Instagram",
                    "com.zhiliaoapp.musically" to "TikTok",
                    "com.facebook.katana" to "Facebook",
                    "com.facebook.lite" to "Facebook Lite",
                    "com.reddit.frontpage" to "Reddit",
                    "com.twitter.android" to "X (Twitter)",
                    "org.telegram.messenger" to "Telegram",
                    "com.discord" to "Discord",
                    "com.brave.browser" to "Brave Browser",
                    "com.android.chrome" to "Chrome Browser"
                )
                for ((pkg, title) in wellKnownApps) {
                    if (seenPackages.add(pkg)) {
                        val isBlocked = blockedSet.any { it.equals(pkg, ignoreCase = true) }
                        val isLockedOneWay = isBlocked && isPackageOneWayLocked(prefs, pkg)
                        val remLabel = if (isLockedOneWay) getPackageRemainingLockLabel(prefs, pkg) else ""
                        items.add(
                            InstalledAppItem(
                                packageName = pkg,
                                appName = title,
                                iconBitmap = null,
                                usageMinutesToday = usageMap[pkg] ?: 0,
                                isBlocked = isBlocked,
                                isOneWayLocked = isLockedOneWay,
                                oneWayLockRemainingLabel = remLabel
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

                for ((pkg, startTs) in foregroundStartByPkg) {
                    if (now > startTs) {
                        val delta = (now - startTs).coerceAtMost(30 * 60_000L)
                        totalMsByPkg[pkg] = (totalMsByPkg[pkg] ?: 0L) + delta
                    }
                }

                if (totalMsByPkg.isNotEmpty()) {
                    return totalMsByPkg.mapValues { (_, ms) -> (ms / 60_000L).toInt() }
                }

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
                pkg.contains("freefiremax", ignoreCase = true) -> "Free Fire MAX"
                pkg.contains("freefire", ignoreCase = true) -> "Free Fire"
                pkg.contains("tencent.ig", ignoreCase = true) || pkg.contains("pubg", ignoreCase = true) -> "PUBG Mobile"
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

        private fun intToIpv4String(ip: Int): String {
            if (ip == 0) return ""
            val b1 = ip and 0xFF
            val b2 = (ip shr 8) and 0xFF
            val b3 = (ip shr 16) and 0xFF
            val b4 = (ip shr 24) and 0xFF
            return "$b1.$b2.$b3.$b4"
        }

        @Suppress("DEPRECATION")
        private fun queryRawWifiConnectionAndGateway(context: Context): Pair<Boolean, String> {
            var isWifi = false
            var gatewayIp = ""

            runCatching {
                val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? android.net.ConnectivityManager
                if (cm != null) {
                    val candidateNetworks = buildList {
                        cm.activeNetwork?.let { add(it) }
                        runCatching { cm.allNetworks.forEach { n -> if (!contains(n)) add(n) } }
                    }
                    for (net in candidateNetworks) {
                        val caps = cm.getNetworkCapabilities(net) ?: continue
                        val hasWifi = caps.hasTransport(android.net.NetworkCapabilities.TRANSPORT_WIFI) ||
                            caps.hasTransport(android.net.NetworkCapabilities.TRANSPORT_ETHERNET)
                        if (hasWifi) {
                            isWifi = true
                            val linkProps = cm.getLinkProperties(net)
                            if (linkProps != null) {
                                for (route in linkProps.routes) {
                                    val gw = route.gateway?.hostAddress
                                    if (!gw.isNullOrBlank() && gw != "0.0.0.0" && !gw.contains(":")) {
                                        gatewayIp = gw
                                        break
                                    }
                                }
                                if (gatewayIp.isBlank()) {
                                    for (addr in linkProps.linkAddresses) {
                                        val host = addr.address?.hostAddress.orEmpty()
                                        if (host.isNotBlank() && !host.contains(":") && !host.startsWith("127.")) {
                                            val prefix = host.substringBeforeLast('.', "")
                                            if (prefix.isNotBlank()) {
                                                gatewayIp = "$prefix.1"
                                                break
                                            }
                                        }
                                    }
                                }
                            }
                            break
                        }
                    }
                }
            }

            // Fallback / supplement via WifiManager (works even when VPN is active or activeNetwork is restricted in background)
            runCatching {
                val wm = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? android.net.wifi.WifiManager
                if (wm != null && wm.isWifiEnabled) {
                    val dhcpGw = intToIpv4String(wm.dhcpInfo?.gateway ?: 0)
                    val info = wm.connectionInfo
                    val hasValidWifiConn = (info != null && info.networkId != -1) || dhcpGw.isNotBlank()
                    if (hasValidWifiConn) {
                        isWifi = true
                        if (gatewayIp.isBlank() && dhcpGw.isNotBlank() && dhcpGw != "0.0.0.0") {
                            gatewayIp = dhcpGw
                        }
                    }
                }
            }

            if (isWifi) {
                if (gatewayIp.isNotBlank()) {
                    lastDetectedRealWifiGateway = gatewayIp
                } else if (lastDetectedRealWifiGateway.isNotBlank()) {
                    gatewayIp = lastDetectedRealWifiGateway
                }
            } else {
                lastDetectedRealWifiGateway = ""
            }

            return Pair(isWifi, gatewayIp)
        }

        fun getLiveWifiStatusAndGateway(context: Context): Pair<Boolean, String> {
            val (isWifi, gw) = queryRawWifiConnectionAndGateway(context)
            return Pair(isWifi, gw.ifBlank { "192.168.1.1" })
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
