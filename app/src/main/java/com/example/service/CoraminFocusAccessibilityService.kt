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
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import android.widget.VideoView
import com.example.MainActivity
import com.example.R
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
    private var burstTicksRemaining = 0
    private var isTimeTickReceiverRegistered = false

    private val scheduleTimeTickReceiver = object : android.content.BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            try {
                CoraminDeviceAdminReceiver.syncOsLevelProtection(applicationContext)
                runLiveAccessibilityWatchdog()
                checkAndInterceptForegroundApp(applicationContext)
                triggerEventDrivenWatchdogBurst(4)
            } catch (_: Throwable) {
            }
        }
    }

    /**
     * Lightweight Schedule Transition Heartbeat (runs every 2.5s only while screen is ON):
     * Ensures that if the user is already inside Facebook/YouTube/Free Fire when the clock reaches
     * 10:00 AM (or any scheduled start time), it automatically kicks & blocks the app immediately
     * even if the user is not touching the screen!
     */
    private val scheduleHeartbeatRunnable = object : Runnable {
        override fun run() {
            try {
                val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager
                val screenOn = pm?.isInteractive != false
                if (screenOn) {
                    val prefs = applicationContext.getSharedPreferences("coramin_os_prefs", Context.MODE_PRIVATE)
                    if (isFocusLockOrScheduleActive(prefs, applicationContext)) {
                        runLiveAccessibilityWatchdog()
                    } else {
                        dismissSystemOverlayWindow(applicationContext)
                    }
                }
            } catch (_: Throwable) {
            } finally {
                watchdogHandler.postDelayed(this, 2500L)
            }
        }
    }

    /**
     * Event-Driven 0% Idle Battery Burst Engine:
     * Wakes up for rapid 450ms checks right after a window switch or click
     * (to catch full-screen OpenGL games like Free Fire).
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
                runLiveAccessibilityWatchdog()
            } catch (_: Throwable) {
            } finally {
                burstTicksRemaining--
                if (burstTicksRemaining > 0) {
                    watchdogHandler.postDelayed(this, 450L)
                }
            }
        }
    }

    private fun triggerEventDrivenWatchdogBurst(ticks: Int = 3) {
        if (burstTicksRemaining <= 0) {
            burstTicksRemaining = ticks
            watchdogHandler.removeCallbacks(watchdogRunnable)
            watchdogHandler.postDelayed(watchdogRunnable, 250L)
        } else {
            burstTicksRemaining = maxOf(burstTicksRemaining, ticks)
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        activeServiceInstance = this
        serviceConnectedTimestampMs = System.currentTimeMillis()
        if (!isTimeTickReceiverRegistered) {
            runCatching {
                val filter = android.content.IntentFilter().apply {
                    addAction(Intent.ACTION_TIME_TICK)
                    addAction(Intent.ACTION_TIME_CHANGED)
                    addAction(Intent.ACTION_TIMEZONE_CHANGED)
                    addAction(Intent.ACTION_SCREEN_ON)
                    addAction(Intent.ACTION_USER_PRESENT)
                }
                androidx.core.content.ContextCompat.registerReceiver(
                    this,
                    scheduleTimeTickReceiver,
                    filter,
                    androidx.core.content.ContextCompat.RECEIVER_NOT_EXPORTED
                )
                isTimeTickReceiverRegistered = true
            }
        }
        CoraminDeviceAdminReceiver.syncOsLevelProtection(applicationContext)
        triggerEventDrivenWatchdogBurst(5)
        watchdogHandler.removeCallbacks(scheduleHeartbeatRunnable)
        watchdogHandler.postDelayed(scheduleHeartbeatRunnable, 1000L)
    }

    override fun onDestroy() {
        if (activeServiceInstance === this) {
            activeServiceInstance = null
        }
        if (isTimeTickReceiverRegistered) {
            runCatching { unregisterReceiver(scheduleTimeTickReceiver) }
            isTimeTickReceiverRegistered = false
        }
        burstTicksRemaining = 0
        watchdogHandler.removeCallbacks(watchdogRunnable)
        watchdogHandler.removeCallbacks(scheduleHeartbeatRunnable)
        super.onDestroy()
    }

    /**
     * Event-driven check inspecting the active window (and UsageStats fallback only when
     * rootInActiveWindow is null, such as in full-screen OpenGL/Unity games like Free Fire).
     */
    private fun runLiveAccessibilityWatchdog() {
        val prefs = applicationContext.getSharedPreferences("coramin_os_prefs", Context.MODE_PRIVATE)
        ensureV5BlockerStateMigrated(prefs)

        val root = rootInActiveWindow
        val rootPkg = root?.packageName?.toString()?.takeIf { it.isNotBlank() }

        // Only fall back to UsageStats when rootInActiveWindow is null or SystemUI (e.g. full-screen OpenGL games)
        val pkg = if (rootPkg != null && !rootPkg.contains("systemui", ignoreCase = true)) {
            rootPkg
        } else if (isUsageStatsPermissionGranted(applicationContext)) {
            detectForegroundPackageViaUsageStats(applicationContext) ?: rootPkg
        } else {
            rootPkg
        } ?: return

        val isSettingsOrInstallerPkg = isSettingsOrInstallerPackage(pkg)
        val isLauncherPkg = isLauncherPackage(pkg)

        if (isLauncherPkg) {
            return
        }

        if (isSettingsOrInstallerPkg || pkg == "android") {
            if (shouldBlockUninstallAndTamper(applicationContext, prefs)) {
                if (isAttemptingToUninstallOrDeactivateCoramin(root, null)) {
                    executeImmediateAntiUninstallBlock(prefs)
                    return
                }
            }
            return
        }

        if (isIgnoredSystemPackage(applicationContext, pkg)) return
        if (!isFocusLockOrScheduleActive(prefs, applicationContext)) {
            dismissSystemOverlayWindow(applicationContext)
            return
        }

        if (shouldBlockPackageCompletely(prefs, pkg)) {
            executeImmediateAppBlock(prefs, pkg)
            return
        }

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
        val blockBrowserWebsites = prefs.getBoolean(KEY_BLOCK_BROWSER_WEBSITES, false)
        if (blockBrowserWebsites && isBrowserPackage(pkg) && !isEssentialUnblockableBrowser(pkg)) {
            val matchedSite = detectBlockedWebsiteInBrowser(root, prefs)
            if (matchedSite != null) {
                executeImmediateAppBlock(prefs, "Website: $matchedSite")
            }
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        activeServiceInstance = this
        if (event == null) return
        if (event.eventType == AccessibilityEvent.TYPE_NOTIFICATION_STATE_CHANGED) {
            return
        }
        if (event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED ||
            event.eventType == AccessibilityEvent.TYPE_WINDOWS_CHANGED ||
            event.eventType == AccessibilityEvent.TYPE_VIEW_CLICKED ||
            event.eventType == AccessibilityEvent.TYPE_VIEW_LONG_CLICKED
        ) {
            triggerEventDrivenWatchdogBurst(3)
        }
        val eventPkg = event.packageName?.toString() ?: return
        val root = rootInActiveWindow
        val rootPkg = root?.packageName?.toString()?.takeIf { it.isNotBlank() }

        // If rootInActiveWindow is a known foreground app different from eventPkg, and this is not a window state transition,
        // do not let background content events from another package falsely trigger a block on the active app.
        val pkg = if (
            rootPkg != null &&
            !rootPkg.contains("systemui", ignoreCase = true) &&
            rootPkg != eventPkg &&
            event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED &&
            !isSettingsOrInstallerPackage(eventPkg)
        ) {
            rootPkg
        } else {
            eventPkg
        }

        val prefs = applicationContext.getSharedPreferences("coramin_os_prefs", Context.MODE_PRIVATE)
        ensureV5BlockerStateMigrated(prefs)

        val isSettingsOrInstallerPkg = isSettingsOrInstallerPackage(pkg)
        val isLauncherPkg = isLauncherPackage(pkg)

        if (isLauncherPkg) {
            return
        }

        if (isSettingsOrInstallerPkg || pkg == "android") {
            if (shouldBlockUninstallAndTamper(applicationContext, prefs)) {
                if (isAttemptingToUninstallOrDeactivateCoramin(root, event)) {
                    executeImmediateAntiUninstallBlock(prefs)
                    return
                }
            }
            return
        }

        if (isIgnoredSystemPackage(applicationContext, pkg)) return
        if (!isFocusLockOrScheduleActive(prefs, applicationContext)) {
            dismissSystemOverlayWindow(applicationContext)
            return
        }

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
        val blockBrowserWebsites = prefs.getBoolean(KEY_BLOCK_BROWSER_WEBSITES, false)
        if (blockBrowserWebsites && isBrowserPackage(pkg) && !isEssentialUnblockableBrowser(pkg)) {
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
        lastKnownForegroundPkg = null
        lastUsageStatsQueryMs = 0L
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

    private fun isUrlMatchingDomain(rawUrlText: String, domain: String): Boolean {
        val cleanUrl = rawUrlText.trim().lowercase()
            .removePrefix("https://")
            .removePrefix("http://")
            .removePrefix("www.")
            .removePrefix("m.")
        val hostPart = cleanUrl.substringBefore('/').substringBefore('?').substringBefore(' ')
        return hostPart == domain || hostPart.endsWith(".$domain")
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
                    if (node.isFocused) continue // Do not block while user is typing a search query
                    val urlText = node.text?.toString()?.lowercase().orEmpty()
                    if (urlText.isNotBlank() && !urlText.contains(" ")) {
                        val hit = blockedDomains.firstOrNull { domain -> isUrlMatchingDomain(urlText, domain) }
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
            text.contains("FOCUS SHIELD", ignoreCase = true) ||
            text.contains("CORAMIN FOCUS SHIELD", ignoreCase = true) ||
            text.contains("Return to Focus", ignoreCase = true) ||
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

    /**
     * Strictly checks each window independently so the Home Screen Launcher icon grid ("Coramin OS")
     * NEVER pollutes Settings or PackageInstaller dialogs for OTHER apps!
     */
    private fun isAttemptingToUninstallOrDeactivateCoramin(
        root: AccessibilityNodeInfo?,
        event: AccessibilityEvent?
    ): Boolean {
        val cls = event?.className?.toString().orEmpty()
        val nowMs = System.currentTimeMillis()

        // Build per-window candidate lists: NEVER mix texts from the Launcher icon grid with Settings/PackageInstaller!
        data class WindowSnapshot(val pkg: String, val isLauncher: Boolean, val texts: List<String>)
        val snapshots = mutableListOf<WindowSnapshot>()

        if (root != null) {
            val rPkg = root.packageName?.toString().orEmpty()
            if (rPkg != applicationContext.packageName &&
                !rPkg.contains("systemui", ignoreCase = true) &&
                !isLauncherPackage(rPkg)
            ) {
                val list = mutableListOf<String>()
                collectVisibleNodeTexts(root, list)
                if (list.isNotEmpty()) {
                    // Block Date & Time tampering in Settings while a lock period is active so users cannot fast-forward the clock!
                    val prefs = applicationContext.getSharedPreferences("coramin_os_prefs", Context.MODE_PRIVATE)
                    if (rPkg.contains("settings", ignoreCase = true) && isAnyLockPeriodActive(prefs, applicationContext)) {
                        val isDateTimeTamperScreen = cls.contains("DateTimeSettings", ignoreCase = true) ||
                            (list.any {
                                it.contains("Set time automatically", ignoreCase = true) ||
                                    it.contains("Automatic date", ignoreCase = true) ||
                                    it.contains("Use network-provided time", ignoreCase = true) ||
                                    it.contains("স্বয়ংক্রিয়ভাবে তারিখ", ignoreCase = true)
                            } && list.any {
                                it.contains("Set date", ignoreCase = true) ||
                                    it.contains("Set time", ignoreCase = true) ||
                                    it.contains("Time zone", ignoreCase = true) ||
                                    it.contains("তারিখ নির্ধারণ", ignoreCase = true)
                            })
                        if (isDateTimeTamperScreen) {
                            return true
                        }
                    }

                    // If the active foreground window is Settings or PackageInstaller and does NOT mention Coramin,
                    // the user is managing or uninstalling ANOTHER app — return false immediately!
                    if (isSettingsOrInstallerPackage(rPkg) &&
                        list.none { it.contains("Coramin", ignoreCase = true) }
                    ) {
                        return false
                    }
                    snapshots.add(WindowSnapshot(rPkg, false, list))
                }
            }
        }

        val eventPkg = event?.packageName?.toString().orEmpty()
        if (eventPkg.isNotBlank() &&
            eventPkg != applicationContext.packageName &&
            !eventPkg.contains("systemui", ignoreCase = true) &&
            !isLauncherPackage(eventPkg) &&
            snapshots.isEmpty()
        ) {
            val evList = mutableListOf<String>()
            event?.text?.forEach { t ->
                val s = t?.toString()?.trim().orEmpty()
                if (s.isNotEmpty() && !isOurOwnShieldText(s)) evList.add(s)
            }
            event?.contentDescription?.toString()?.trim()?.let { s ->
                if (s.isNotEmpty() && !isOurOwnShieldText(s)) evList.add(s)
            }
            if (evList.isNotEmpty()) {
                snapshots.add(WindowSnapshot(eventPkg, false, evList))
            }
        }

        for (snap in snapshots) {
            val winTexts = snap.texts
            // Must explicitly mention "Coramin" inside THIS specific Settings/PackageInstaller window!
            val hasCoraminInThisWindow = winTexts.any { it.contains("Coramin", ignoreCase = true) }
            if (!hasCoraminInThisWindow) continue

            // Inside non-Launcher window (Settings / PackageInstaller / DeviceAdmin / PermissionController):
            // 1. Always allow APK Updates & Play Protect Scans in PackageInstaller / AppDetail whenever "uninstall" is NOT present
            val hasUninstallOrDeactivateWord = winTexts.any { line ->
                line.contains("uninstall", ignoreCase = true) ||
                    line.contains("আনইনস্টল") ||
                    line.contains("deactivate", ignoreCase = true) ||
                    line.contains("নিষ্ক্রিয়")
            }
            val isInstallerOrPlayProtectPkg = snap.pkg.contains("packageinstaller", ignoreCase = true) ||
                snap.pkg.contains("appdetail", ignoreCase = true) ||
                snap.pkg.contains("vending", ignoreCase = true)
            if (isInstallerOrPlayProtectPkg && !hasUninstallOrDeactivateWord) {
                continue
            }
            val isUpdatingOrInstallingApk = !hasUninstallOrDeactivateWord && winTexts.any { line ->
                line.contains("update this app", ignoreCase = true) ||
                    line.contains("Do you want to update", ignoreCase = true) ||
                    line.contains("Do you want to install", ignoreCase = true) ||
                    line.contains("Installing", ignoreCase = true) ||
                    line.contains("Scanning", ignoreCase = true) ||
                    line.contains("looks safe", ignoreCase = true) ||
                    line.equals("Update", ignoreCase = true) ||
                    line.equals("Install", ignoreCase = true) ||
                    line.contains("আপডেট", ignoreCase = true) ||
                    line.contains("ইনস্টল", ignoreCase = true)
            }
            if (isUpdatingOrInstallingApk) continue

            // 2. Never block granting permissions that are not yet granted
            if (!CoraminDeviceAdminReceiver.isAntiUninstallActive(applicationContext)) {
                val isActivatingAdmin = winTexts.any {
                    it.contains("Activate", ignoreCase = true) || it.contains("সক্রিয়", ignoreCase = true)
                } && !winTexts.any {
                    it.contains("Deactivate", ignoreCase = true) || it.contains("নিষ্ক্রিয়", ignoreCase = true)
                }
                if (isActivatingAdmin) continue
            }
            if (!isUsageStatsPermissionGranted(applicationContext)) {
                val isGrantingUsage = winTexts.any {
                    it.contains("Usage access", ignoreCase = true) ||
                        it.contains("usage data", ignoreCase = true) ||
                        it.contains("ব্যবহারের অ্যাক্সেস", ignoreCase = true)
                }
                if (isGrantingUsage) continue
            }
            if (!Settings.canDrawOverlays(applicationContext)) {
                val isGrantingOverlay = winTexts.any {
                    it.contains("Display over other apps", ignoreCase = true) ||
                        it.contains("Appear on top", ignoreCase = true) ||
                        it.contains("অন্যান্য অ্যাপের উপর", ignoreCase = true)
                }
                if (isGrantingOverlay) continue
            }

            // 3. Explicit Uninstall Confirmation Dialog specifically for Coramin OS
            val isUninstallConfirmation = cls.contains("UninstallerActivity", ignoreCase = true) ||
                cls.contains("UninstallAppProgress", ignoreCase = true) ||
                winTexts.any { line ->
                    line.contains("Do you want to uninstall", ignoreCase = true) ||
                        line.contains("will be uninstalled", ignoreCase = true) ||
                        line.contains("Uninstall this app", ignoreCase = true) ||
                        line.contains("delete all its data", ignoreCase = true) ||
                        line.contains("Deactivate and uninstall", ignoreCase = true) ||
                        line.contains("আনইনস্টল করতে চান") ||
                        line.contains("এই অ্যাপটি আনইনস্টল")
                }
            if (isUninstallConfirmation) return true

            // 4. Device Admin Deactivation screen specifically for Coramin OS
            if (CoraminDeviceAdminReceiver.isAntiUninstallActive(applicationContext)) {
                if (cls.contains("DeviceAdminAdd", ignoreCase = true) ||
                    winTexts.any {
                        it.contains("Deactivate this device admin", ignoreCase = true) ||
                            it.contains("Deactivate and uninstall", ignoreCase = true) ||
                            it.equals("Deactivate", ignoreCase = true) ||
                            it.contains("নিষ্ক্রিয় করুন", ignoreCase = true)
                    }
                ) {
                    return true
                }
            }

            // 5. Accessibility Service Toggle screen specifically for Coramin OS
            if ((nowMs - serviceConnectedTimestampMs) > 2000L) {
                if (cls.contains("InstalledAccessibilityService", ignoreCase = true) ||
                    cls.contains("ToggleAccessibilityServicePreferenceFragment", ignoreCase = true) ||
                    winTexts.any {
                        it.contains("Use Coramin", ignoreCase = true) ||
                            it.contains("Use service", ignoreCase = true) ||
                            it.contains("Coramin OS shortcut", ignoreCase = true) ||
                            it.contains("Stop Coramin", ignoreCase = true) ||
                            it.contains("Turn off Coramin", ignoreCase = true)
                    }
                ) {
                    return true
                }
            }

            // 6. Specific App Info screen for Coramin OS (must have action buttons and <= 24 nodes so alphabetical app list is never blocked)
            val appInfoActionButtons = listOf(
                "Force stop",
                "Uninstall",
                "Deactivate",
                "Clear data",
                "Clear storage",
                "Stop Coramin",
                "Delete app",
                "আনইনস্টল",
                "নিষ্ক্রিয়",
                "জোরপূর্বক বন্ধ"
            )
            val hasActionButtons = winTexts.any { line ->
                appInfoActionButtons.any { kw -> line.equals(kw, ignoreCase = true) || line.contains(kw, ignoreCase = true) }
            }
            val isSpecificAppInfoScreen = cls.contains("InstalledAppDetails", ignoreCase = true) ||
                cls.contains("AppInfoDashboard", ignoreCase = true) ||
                winTexts.size <= 24
            if (hasActionButtons && isSpecificAppInfoScreen) {
                return true
            }
        }

        return false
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
        const val KEY_IS_IN_FREE_BREAK_WINDOW = "is_in_free_break_window"
        const val KEY_FREE_BREAK_UNTIL_EPOCH_MS = "free_break_until_epoch_ms"
        const val KEY_HARD_LOCK_UNTIL_EPOCH_MS = "hard_lock_until_epoch_ms"
        const val KEY_HARD_LOCK_TOTAL_DAYS = "hard_lock_total_days"
        const val KEY_LAST_VERIFIED_WALL_MS = "last_verified_wall_ms"
        const val KEY_LAST_VERIFIED_ELAPSED_MS = "last_verified_elapsed_ms"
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
        const val KEY_USE_MASTER_STUDY_WINDOW = "use_master_study_window_priority"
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
        private var lastUsageStatsQueryMs: Long = 0L

        @Volatile
        private var lastWifiCheckTimestampMs: Long = 0L

        @Volatile
        private var lastWifiAtHomeCached: Boolean = true

        @Volatile
        private var activeOverlayView: LinearLayout? = null

        /**
         * Commercial Anti-Clock-Tamper Engine:
         * Compares wall-clock delta (`System.currentTimeMillis()`) against monotonic hardware uptime
         * (`SystemClock.elapsedRealtime()`). If a user jumps the phone's Date & Time forward to cheat
         * the 7/15/30-day timer, the fake jump delta is automatically added to the lock expiration!
         */
        fun verifyAndRepairClockTampering(prefs: android.content.SharedPreferences) {
            val nowElapsed = android.os.SystemClock.elapsedRealtime()
            if (nowElapsed <= 0L) return
            val nowWall = System.currentTimeMillis()
            val lastWall = prefs.getLong(KEY_LAST_VERIFIED_WALL_MS, 0L)
            val lastElapsed = prefs.getLong(KEY_LAST_VERIFIED_ELAPSED_MS, 0L)

            if (lastWall > 0L && lastElapsed > 0L && nowElapsed >= lastElapsed) {
                val wallDelta = nowWall - lastWall
                val elapsedDelta = nowElapsed - lastElapsed
                if (wallDelta > elapsedDelta + 15 * 60_000L) {
                    val fakeJumpMs = wallDelta - elapsedDelta
                    val editor = prefs.edit()
                    val globalUntil = prefs.getLong(KEY_HARD_LOCK_UNTIL_EPOCH_MS, 0L)
                    if (globalUntil > lastWall) {
                        editor.putLong(KEY_HARD_LOCK_UNTIL_EPOCH_MS, globalUntil + fakeJumpMs)
                    }
                    for ((k, v) in prefs.all) {
                        if (k.startsWith(KEY_ONE_WAY_APP_LOCK_PREFIX)) {
                            val ts = (v as? Long) ?: 0L
                            if (ts > lastWall) {
                                editor.putLong(k, ts + fakeJumpMs)
                            }
                        }
                    }
                    editor.putLong(KEY_LAST_VERIFIED_WALL_MS, nowWall)
                        .putLong(KEY_LAST_VERIFIED_ELAPSED_MS, nowElapsed)
                        .commit()
                    return
                }
            }

            prefs.edit()
                .putLong(KEY_LAST_VERIFIED_WALL_MS, nowWall)
                .putLong(KEY_LAST_VERIFIED_ELAPSED_MS, nowElapsed)
                .apply()
        }

        /**
         * Returns the maximum active expiration timestamp across both the global Multi-Day Hard Lock
         * (`KEY_HARD_LOCK_UNTIL_EPOCH_MS`) AND any per-app One-Way Lock (`KEY_ONE_WAY_APP_LOCK_PREFIX*`).
         * Automatically cleans up any expired timestamps!
         */
        fun getMaxActiveLockUntilEpochMs(prefs: android.content.SharedPreferences): Long {
            verifyAndRepairClockTampering(prefs)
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
            // 1. If user clicked "Uninstall (Free Time)" inside the app, allow a 60-second grace window
            val allowedUntil = prefs.getLong(KEY_UNINSTALL_ALLOWED_UNTIL_MS, 0L)
            if (allowedUntil > 0L && System.currentTimeMillis() < allowedUntil) {
                return false
            }
            // 2. Block uninstall/tamper while any active Lock Period is running OR while Anti-Uninstall Shield is enabled
            return isAnyLockPeriodActive(prefs, context) ||
                prefs.getBoolean(KEY_ANTI_UNINSTALL_SHIELD, false)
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
            lastWifiCheckTimestampMs = 0L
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
            val nowMs = System.currentTimeMillis()
            if (nowMs - lastWifiCheckTimestampMs < 6_000L) {
                return lastWifiAtHomeCached
            }
            val result = try {
                val (isWifiConnected, detectedGw) = queryRawWifiConnectionAndGateway(context)
                if (!isWifiConnected) {
                    false
                } else {
                    // Check Wi-Fi Name (SSID) only if Android provides a non-blank SSID AND user saved a custom SSID.
                    // When Android 10+ masks SSID as "<unknown ssid>" (liveSsid == ""), treat any active Wi-Fi connection as Home Wi-Fi!
                    val savedHomeSsid = prefs.getString(KEY_SAVED_HOME_WIFI_SSID, "")?.trim().orEmpty()
                    val savedGatewayIp = prefs.getString(KEY_SAVED_HOME_GATEWAY_IP, "")?.trim().orEmpty()
                    val isPlaceholderSsid = savedHomeSsid.isBlank() ||
                        savedHomeSsid.equals("Home_WiFi", ignoreCase = true) ||
                        savedHomeSsid.equals("Home Wi-Fi", ignoreCase = true) ||
                        savedHomeSsid.equals("Home_Study_WiFi_5G", ignoreCase = true) ||
                        savedHomeSsid.equals("CORAMIN_BUNKER_5G", ignoreCase = true)
                    val liveSsid = getLiveConnectedWifiSsid(context)
                    if (!isPlaceholderSsid && liveSsid.isNotBlank()) {
                        liveSsid.equals(savedHomeSsid, ignoreCase = true) ||
                            (savedGatewayIp.isNotBlank() && detectedGw.isNotBlank() && detectedGw == savedGatewayIp)
                    } else {
                        true
                    }
                }
            } catch (_: Throwable) {
                true
            }
            lastWifiAtHomeCached = result
            lastWifiCheckTimestampMs = nowMs
            return result
        }

        /**
         * Activates a One-Way Multi-Day (7 / 15 / 30 Days) unbreakable Hard Lock timer.
         * Immediately cancels any active 3-minute free break so blocking takes effect right away!
         */
        fun activateMultiDayHardLock(context: Context, days: Int) {
            val safeDays = days.coerceIn(1, 365)
            val prefs = context.getSharedPreferences("coramin_os_prefs", Context.MODE_PRIVATE)
            val requestedUntilMs = System.currentTimeMillis() + (safeDays.toLong() * 24L * 60L * 60L * 1000L)
            val existingUntilMs = prefs.getLong(KEY_HARD_LOCK_UNTIL_EPOCH_MS, 0L)
            val finalUntilMs = maxOf(existingUntilMs, requestedUntilMs)

            val editor = prefs.edit()
                .putLong(KEY_HARD_LOCK_UNTIL_EPOCH_MS, finalUntilMs)
                .putInt(KEY_HARD_LOCK_TOTAL_DAYS, safeDays)
                .putLong(KEY_LAST_VERIFIED_WALL_MS, System.currentTimeMillis())
                .putLong(KEY_LAST_VERIFIED_ELAPSED_MS, android.os.SystemClock.elapsedRealtime())
                .putBoolean(KEY_STRICT_MODE, true)
                .putBoolean(KEY_ANTI_UNINSTALL_SHIELD, true)
                .putBoolean(KEY_IS_IN_FREE_BREAK_WINDOW, false)
                .putLong(KEY_FREE_BREAK_UNTIL_EPOCH_MS, 0L)
                .putLong(KEY_UNINSTALL_ALLOWED_UNTIL_MS, 0L)
            editor.commit()
            CoraminDeviceAdminReceiver.syncOsLevelProtection(context)
        }

        /**
         * Locks a specific app package One-Way for 7, 15, or 30 days so it cannot be unblocked.
         */
        fun lockSinglePackageForDays(context: Context, packageName: String, days: Int) {
            if (isEssentialUnblockableBrowser(packageName)) return
            val safeDays = days.coerceIn(1, 365)
            setPackageBlocked(context, packageName, true)
            val prefs = context.getSharedPreferences("coramin_os_prefs", Context.MODE_PRIVATE)
            val requestedUntilMs = System.currentTimeMillis() + (safeDays.toLong() * 24L * 60L * 60L * 1000L)
            val existingUntilMs = prefs.getLong(KEY_ONE_WAY_APP_LOCK_PREFIX + packageName, 0L)
            prefs.edit()
                .putLong(KEY_ONE_WAY_APP_LOCK_PREFIX + packageName, maxOf(existingUntilMs, requestedUntilMs))
                .putLong(KEY_LAST_VERIFIED_WALL_MS, System.currentTimeMillis())
                .putLong(KEY_LAST_VERIFIED_ELAPSED_MS, android.os.SystemClock.elapsedRealtime())
                .putBoolean(KEY_STRICT_MODE, true)
                .putBoolean(KEY_ANTI_UNINSTALL_SHIELD, true)
                .putBoolean(KEY_IS_IN_FREE_BREAK_WINDOW, false)
                .putLong(KEY_FREE_BREAK_UNTIL_EPOCH_MS, 0L)
                .putLong(KEY_UNINSTALL_ALLOWED_UNTIL_MS, 0L)
                .commit()
            CoraminDeviceAdminReceiver.syncOsLevelProtection(context)
        }

        fun isPackageOneWayLocked(prefs: android.content.SharedPreferences, packageName: String): Boolean {
            if (isEssentialUnblockableBrowser(packageName)) return false
            verifyAndRepairClockTampering(prefs)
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
            verifyAndRepairClockTampering(prefs)
            val untilMs = prefs.getLong(KEY_HARD_LOCK_UNTIL_EPOCH_MS, 0L)
            if (untilMs <= 0L) return false
            val now = System.currentTimeMillis()
            if (now >= untilMs) {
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

        fun isEssentialUnblockableBrowser(pkg: String): Boolean {
            val lower = pkg.lowercase()
            return lower == "com.android.chrome" ||
                lower == "com.chrome.beta" ||
                lower == "com.chrome.dev" ||
                lower == "com.chrome.canary" ||
                lower == "com.google.android.apps.chrome"
        }

        fun isIgnoredSystemPackage(context: Context, pkg: String): Boolean {
            return pkg == context.packageName ||
                pkg == "android" ||
                isEssentialUnblockableBrowser(pkg) ||
                pkg.startsWith("com.android.systemui") ||
                pkg.startsWith("com.android.settings") ||
                pkg.startsWith("com.coloros.securitypermission") ||
                pkg.startsWith("com.oplus.securitypermission") ||
                pkg.startsWith("com.google.android.permissioncontroller") ||
                pkg.startsWith("com.google.android.packageinstaller") ||
                pkg.contains("packageinstaller", ignoreCase = true) ||
                pkg.contains("permissioncontroller", ignoreCase = true) ||
                pkg.contains("inputmethod", ignoreCase = true) ||
                pkg.contains("keyboard", ignoreCase = true) ||
                pkg.contains("launcher", ignoreCase = true) ||
                pkg.contains("nexuslauncher", ignoreCase = true) ||
                pkg.contains("trebuchet", ignoreCase = true) ||
                pkg.contains("incallui", ignoreCase = true) ||
                pkg.contains("dialer", ignoreCase = true) ||
                pkg.contains("telecom", ignoreCase = true)
        }

        private const val KEY_V7_MIGRATED = "blocker_state_v7_migrated"

        fun ensureV5BlockerStateMigrated(prefs: android.content.SharedPreferences) {
            if (prefs.getBoolean(KEY_V7_MIGRATED, false)) return

            val activeHardLock = getMaxActiveLockUntilEpochMs(prefs) > System.currentTimeMillis()
            val blockedSet = prefs.getStringSet(KEY_USER_BLOCKED_PACKAGES_SET, emptySet()).orEmpty().toMutableSet()
            val unblockedSet = prefs.getStringSet(KEY_USER_UNBLOCKED_PACKAGES_SET, emptySet()).orEmpty().toMutableSet()

            // Remove Chrome from any blocked sets so Chrome is NEVER blocked!
            val chromePackages = listOf(
                "com.android.chrome",
                "com.chrome.beta",
                "com.chrome.dev",
                "com.chrome.canary",
                "com.google.android.apps.chrome"
            )
            blockedSet.removeAll(chromePackages.toSet())
            unblockedSet.addAll(chromePackages)

            // Ensure distracting categories that are ON are in blockedSet
            if (prefs.getBoolean(KEY_BLOCK_YOUTUBE_FULL_APP, true)) {
                unblockedSet.remove("com.google.android.youtube")
                blockedSet.add("com.google.android.youtube")
            }
            if (prefs.getBoolean(KEY_BLOCK_INSTAGRAM_REELS, true)) {
                unblockedSet.remove("com.instagram.android")
                blockedSet.add("com.instagram.android")
            }
            if (prefs.getBoolean(KEY_BLOCK_TIKTOK, true)) {
                unblockedSet.remove("com.zhiliaoapp.musically")
                unblockedSet.remove("com.ss.android.ugc.trill")
                blockedSet.add("com.zhiliaoapp.musically")
                blockedSet.add("com.ss.android.ugc.trill")
            }
            if (prefs.getBoolean(KEY_BLOCK_FACEBOOK, true)) {
                unblockedSet.remove("com.facebook.katana")
                unblockedSet.remove("com.facebook.lite")
                blockedSet.add("com.facebook.katana")
                blockedSet.add("com.facebook.lite")
            }
            if (prefs.getBoolean(KEY_BLOCK_REDDIT_SOCIAL, true)) {
                unblockedSet.remove("com.reddit.frontpage")
                unblockedSet.remove("com.twitter.android")
                blockedSet.add("com.reddit.frontpage")
                blockedSet.add("com.twitter.android")
            }
            if (prefs.getBoolean(KEY_BLOCK_FREE_FIRE_GAMES, true)) {
                unblockedSet.removeAll(FREE_FIRE_AND_GAME_PACKAGES.toSet())
                blockedSet.addAll(FREE_FIRE_AND_GAME_PACKAGES)
            }

            val editor = prefs.edit()
                .putBoolean(KEY_V7_MIGRATED, true)
                .putBoolean(KEY_BLOCK_BROWSER_WEBSITES, false)
                .putBoolean(KEY_IS_IN_FREE_BREAK_WINDOW, false)
                .putLong(KEY_FREE_BREAK_UNTIL_EPOCH_MS, 0L)
                .putBoolean(KEY_STRICT_MODE, activeHardLock || prefs.getBoolean(KEY_STRICT_MODE, true))
                .putStringSet(KEY_USER_BLOCKED_PACKAGES_SET, blockedSet)
                .putStringSet(KEY_USER_UNBLOCKED_PACKAGES_SET, unblockedSet)
            chromePackages.forEach { pkg ->
                editor.remove(KEY_ONE_WAY_APP_LOCK_PREFIX + pkg)
            }
            editor.commit()
        }

        /**
         * Determines whether distracting apps should be blocked RIGHT NOW:
         * - When outside the house (Wi-Fi disconnected / not on Home Wi-Fi while Home Wi-Fi Mode is ON): returns FALSE (Apps Unlocked!).
         * - When in the 3-minute Free Break window: returns FALSE (Apps Unlocked!).
         * - When at Home on Wi-Fi AND inside ANY enabled Study Schedule slot (Morning, Afternoon, or Night): returns TRUE (Blocked Apps Locked!).
         * - Outside Study Hours (when no schedule slot is active and 24/7 mode is OFF): returns FALSE (Apps Unlocked!).
         */
        fun isFocusLockOrScheduleActive(
            prefs: android.content.SharedPreferences,
            context: Context? = null,
            ignoreFreeBreakWindow: Boolean = false
        ): Boolean {
            ensureV5BlockerStateMigrated(prefs)

            // 1. Home Wi-Fi Geofence Mode (Default ON): When outside the house (Wi-Fi disconnected), UNLOCK apps!
            val homeWifiOnlyMode = prefs.getBoolean(KEY_HOME_WIFI_ONLY_MODE, true)
            if (homeWifiOnlyMode && context != null) {
                if (!isCurrentlyAtHomeOnWifi(context, prefs)) {
                    return false
                }
            }

            // 2. 3-Minute Free Break Window (57m Lock / 3m Break cycle): Allow using apps during the 3m break,
            // and auto-expire in the background if MainActivity was closed during the break!
            if (!ignoreFreeBreakWindow) {
                val breakUntilMs = prefs.getLong(KEY_FREE_BREAK_UNTIL_EPOCH_MS, 0L)
                val nowWallMs = System.currentTimeMillis()
                if (breakUntilMs > 0L) {
                    if (nowWallMs < breakUntilMs) {
                        return false
                    } else {
                        prefs.edit()
                            .putBoolean(KEY_IS_IN_FREE_BREAK_WINDOW, false)
                            .putLong(KEY_FREE_BREAK_UNTIL_EPOCH_MS, 0L)
                            .apply()
                    }
                } else if (prefs.getBoolean(KEY_IS_IN_FREE_BREAK_WINDOW, false)) {
                    prefs.edit().putBoolean(KEY_IS_IN_FREE_BREAK_WINDOW, false).apply()
                }
            }

            // 3. Optional 24/7 Always Block Override
            val alwaysEnforce = prefs.getBoolean(KEY_ALWAYS_ENFORCE_BLOCKER, false)
            if (alwaysEnforce) {
                return true
            }

            // 4. Study Hours vs Non-Study Hours:
            // Automatically activates whenever current time falls inside ANY enabled Study Schedule slot
            // (Morning Deep Study, Afternoon Focus, Night Revision) OR an explicitly saved Master Study Window,
            // and automatically unlocks as soon as the scheduled time ends!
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

            val masterStartMin = prefs.getInt("study_start_hour", 6) * 60 + prefs.getInt("study_start_min", 0)
            val masterEndMin = prefs.getInt("study_end_hour", 23) * 60 + prefs.getInt("study_end_min", 59)
            val isDefaultFullDayMaster = (masterStartMin == 0 && masterEndMin >= 23 * 60 + 59) ||
                (masterStartMin == 6 * 60 && masterEndMin >= 23 * 60 + 59)

            if (prefs.getBoolean(KEY_USE_MASTER_STUDY_WINDOW, false) &&
                (!isDefaultFullDayMaster || (!morningOn && !afternoonOn && !nightOn)) &&
                isNowInMinuteWindow(nowMin, masterStartMin, masterEndMin)
            ) {
                return true
            }

            // If none of the 3 individual slots are enabled, fall back to Master Study Window
            if (!morningOn && !afternoonOn && !nightOn) {
                return isNowInMinuteWindow(nowMin, masterStartMin, masterEndMin)
            }

            return false
        }

        fun notifyScheduleUpdatedNow(context: Context) {
            runCatching {
                lastWifiCheckTimestampMs = 0L
                val prefs = context.applicationContext.getSharedPreferences("coramin_os_prefs", Context.MODE_PRIVATE)
                prefs.edit()
                    .putBoolean(KEY_IS_IN_FREE_BREAK_WINDOW, false)
                    .putLong(KEY_FREE_BREAK_UNTIL_EPOCH_MS, 0L)
                    .commit()
                CoraminDeviceAdminReceiver.syncOsLevelProtection(context.applicationContext)
                checkAndInterceptForegroundApp(context.applicationContext)
                activeServiceInstance?.let { service ->
                    service.runLiveAccessibilityWatchdog()
                    service.triggerEventDrivenWatchdogBurst(6)
                }
            }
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
            ensureV5BlockerStateMigrated(prefs)
            val set = mutableSetOf<String>()

            // 1. User's explicitly blocked packages from Installed Apps
            val userSavedSet = prefs.getStringSet(KEY_USER_BLOCKED_PACKAGES_SET, emptySet()).orEmpty()
            set.addAll(userSavedSet)

            // 2. Category toggles from Games, Social & Short-Video Shield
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

            // 3. Explicitly unblocked apps (when unlocked/expired) must always be respected
            val userUnblockedSet = prefs.getStringSet(KEY_USER_UNBLOCKED_PACKAGES_SET, emptySet()).orEmpty()
            set.removeAll(userUnblockedSet)

            // 4. Any package with an active per-app One-Way Lock timer is ALWAYS blocked until its timer expires
            val now = System.currentTimeMillis()
            for ((k, v) in prefs.all) {
                if (k.startsWith(KEY_ONE_WAY_APP_LOCK_PREFIX)) {
                    val until = (v as? Long) ?: 0L
                    if (until > now) {
                        val lockedPkg = k.removePrefix(KEY_ONE_WAY_APP_LOCK_PREFIX)
                        if (lockedPkg.isNotBlank() && !isEssentialUnblockableBrowser(lockedPkg)) {
                            set.add(lockedPkg)
                        }
                    }
                }
            }

            // Never include Chrome in the blocked package set
            set.removeAll { isEssentialUnblockableBrowser(it) }

            return set
        }

        fun setCategoryToggleBlocked(
            context: Context,
            prefKey: String,
            packages: List<String>,
            blocked: Boolean
        ) {
            val prefs = context.getSharedPreferences("coramin_os_prefs", Context.MODE_PRIVATE)
            ensureV5BlockerStateMigrated(prefs)
            val userBlockedSet = prefs.getStringSet(KEY_USER_BLOCKED_PACKAGES_SET, emptySet())
                .orEmpty()
                .toMutableSet()
            val userUnblockedSet = prefs.getStringSet(KEY_USER_UNBLOCKED_PACKAGES_SET, emptySet())
                .orEmpty()
                .toMutableSet()

            if (blocked) {
                userBlockedSet.addAll(packages)
                userUnblockedSet.removeAll(packages.toSet())
            } else {
                userBlockedSet.removeAll(packages.toSet())
                userUnblockedSet.addAll(packages)
            }

            prefs.edit()
                .putBoolean(prefKey, blocked)
                .putStringSet(KEY_USER_BLOCKED_PACKAGES_SET, userBlockedSet)
                .putStringSet(KEY_USER_UNBLOCKED_PACKAGES_SET, userUnblockedSet)
                .commit()
            CoraminDeviceAdminReceiver.syncOsLevelProtection(context)
        }

        fun setPackageBlocked(
            context: Context,
            packageName: String,
            blocked: Boolean
        ) {
            if (isEssentialUnblockableBrowser(packageName)) return
            val prefs = context.getSharedPreferences("coramin_os_prefs", Context.MODE_PRIVATE)
            ensureV5BlockerStateMigrated(prefs)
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
            } else if (packageName == "com.reddit.frontpage" || packageName == "com.twitter.android") {
                editor.putBoolean(KEY_BLOCK_REDDIT_SOCIAL, blocked)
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
            ensureV5BlockerStateMigrated(prefs)
            if (pkg == "android" ||
                isEssentialUnblockableBrowser(pkg) ||
                pkg.startsWith("com.android.settings") ||
                pkg.startsWith("com.android.systemui")
            ) {
                return false
            }
            // If this specific package has an active per-app One-Way Lock timer, ALWAYS block it
            val pkgLockUntil = prefs.getLong(KEY_ONE_WAY_APP_LOCK_PREFIX + pkg, 0L)
            if (pkgLockUntil > System.currentTimeMillis()) {
                return true
            }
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

        fun isSettingsOrInstallerPackage(pkg: String): Boolean {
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

        fun isLauncherPackage(pkg: String): Boolean {
            return pkg.contains("launcher", ignoreCase = true) ||
                pkg.contains("miui.home", ignoreCase = true) ||
                pkg.contains("trebuchet", ignoreCase = true) ||
                pkg.contains("oppo.launcher", ignoreCase = true) ||
                pkg.contains("oplus.launcher", ignoreCase = true) ||
                pkg.contains("sec.android.app.launcher", ignoreCase = true) ||
                pkg.contains("transsion", ignoreCase = true) ||
                pkg.contains("bbk.launcher", ignoreCase = true)
        }

        fun checkAndInterceptForegroundApp(context: Context) {
            val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
            if (pm != null && !pm.isInteractive) {
                return
            }

            val prefs = context.getSharedPreferences("coramin_os_prefs", Context.MODE_PRIVATE)
            ensureV5BlockerStateMigrated(prefs)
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

            if (isIgnoredSystemPackage(context, currentPkg) ||
                isSettingsOrInstallerPackage(currentPkg) ||
                isLauncherPackage(currentPkg)
            ) {
                return
            }

            val blockYoutubeShorts = prefs.getBoolean(KEY_BLOCK_YOUTUBE_SHORTS, true)
            val shouldBlock = shouldBlockPackageCompletely(prefs, currentPkg) ||
                (currentPkg == "com.google.android.youtube" && blockYoutubeShorts && !isAccessibilityServiceEnabled(context))

            if (shouldBlock) {
                lastKnownForegroundPkg = null
                lastUsageStatsQueryMs = 0L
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
                val end = System.currentTimeMillis()
                if (end - lastUsageStatsQueryMs < 800L && lastKnownForegroundPkg != null) {
                    return lastKnownForegroundPkg
                }
                lastUsageStatsQueryMs = end
                val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
                    ?: return null
                val begin = end - 10_000L
                val events = usm.queryEvents(begin, end)
                val event = UsageEvents.Event()

                // Track whether each package's MOST RECENT state is foreground (resumed) vs background (paused)
                val packageStateMap = mutableMapOf<String, Pair<Boolean, Long>>()

                while (events.hasNextEvent()) {
                    events.getNextEvent(event)
                    val ePkg = event.packageName ?: continue
                    val ts = event.timeStamp
                    when (event.eventType) {
                        UsageEvents.Event.ACTIVITY_RESUMED,
                        UsageEvents.Event.MOVE_TO_FOREGROUND -> {
                            val prev = packageStateMap[ePkg]
                            if (prev == null || ts >= prev.second) {
                                packageStateMap[ePkg] = Pair(true, ts)
                            }
                        }
                        UsageEvents.Event.ACTIVITY_PAUSED,
                        UsageEvents.Event.MOVE_TO_BACKGROUND,
                        UsageEvents.Event.ACTIVITY_STOPPED -> {
                            val prev = packageStateMap[ePkg]
                            if (prev == null || ts >= prev.second) {
                                packageStateMap[ePkg] = Pair(false, ts)
                            }
                        }
                    }
                }

                // Pick the package that is STILL in the foreground (isResumed == true) with the latest timestamp
                val activeEntry = packageStateMap.entries
                    .filter { it.value.first }
                    .maxByOrNull { it.value.second }

                val latestPkg = activeEntry?.key
                lastKnownForegroundPkg = latestPkg
                latestPkg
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
                    background = GradientDrawable(
                        GradientDrawable.Orientation.TOP_BOTTOM,
                        intArrayOf(
                            Color.parseColor("#FA070A10"),
                            Color.parseColor("#FA0F172A"),
                            Color.parseColor("#FA070A10")
                        )
                    )
                    setPadding(dp(24), dp(32), dp(24), dp(32))
                }

                val card = LinearLayout(appContext).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER
                    background = GradientDrawable(
                        GradientDrawable.Orientation.TL_BR,
                        intArrayOf(
                            Color.parseColor("#131B2E"),
                            Color.parseColor("#0F1522"),
                            Color.parseColor("#172033")
                        )
                    ).apply {
                        cornerRadius = dp(28).toFloat()
                        setStroke(dp(1), Color.parseColor("#38BDF8"))
                    }
                    setPadding(dp(26), dp(30), dp(26), dp(28))
                }

                val videoCfg = MotivationVideoManager.loadConfig(appContext)
                if (videoCfg.voiceWarningEnabled) {
                    VoiceReminderEngine.speakMotivationWarningNow(appContext, videoCfg.warningMessage)
                }

                val shieldEmblem = ImageView(appContext).apply {
                    setImageResource(R.drawable.img_anime_shield_guardian_1794710545722)
                    scaleType = ImageView.ScaleType.CENTER_CROP
                    clipToOutline = true
                    background = GradientDrawable().apply {
                        cornerRadius = dp(20).toFloat()
                        setColor(Color.parseColor("#1E293B"))
                        setStroke(dp(2), Color.parseColor("#38BDF8"))
                    }
                    layoutParams = LinearLayout.LayoutParams(dp(92), dp(92)).apply {
                        bottomMargin = dp(12)
                    }
                }

                val badgeView = TextView(appContext).apply {
                    text = "⚡ [ SYSTEM // CORAMIN FOCUS SHIELD ]"
                    setTextColor(Color.parseColor("#38BDF8"))
                    textSize = 11f
                    typeface = Typeface.MONOSPACE
                    gravity = Gravity.CENTER
                    letterSpacing = 0.08f
                    background = GradientDrawable().apply {
                        setColor(Color.parseColor("#0F2942"))
                        cornerRadius = dp(50).toFloat()
                        setStroke(dp(1), Color.parseColor("#38BDF8"))
                    }
                    setPadding(dp(14), dp(5), dp(14), dp(5))
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply {
                        bottomMargin = dp(10)
                    }
                }

                val titleView = TextView(appContext).apply {
                    text = "⚔️ $blockedAppLabel is Sealed"
                    setTextColor(Color.parseColor("#F8FAFC"))
                    textSize = 22f
                    typeface = Typeface.DEFAULT_BOLD
                    gravity = Gravity.CENTER
                    setPadding(0, dp(2), 0, dp(14))
                }

                // Prominent Glassmorphic Timer Box
                val timerBox = TextView(appContext).apply {
                    text = "⏳ $remainingTimerText"
                    setTextColor(Color.parseColor("#F59E0B"))
                    textSize = 16.5f
                    typeface = Typeface.MONOSPACE
                    gravity = Gravity.CENTER
                    background = GradientDrawable().apply {
                        setColor(Color.parseColor("#070A10"))
                        cornerRadius = dp(16).toFloat()
                        setStroke(dp(1), Color.parseColor("#473310"))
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
                    textSize = 14.5f
                    gravity = Gravity.CENTER
                    setPadding(dp(4), 0, dp(4), dp(18))
                }

                card.addView(shieldEmblem)
                card.addView(badgeView)
                card.addView(titleView)
                card.addView(timerBox)
                card.addView(bodyView)

                val localPath = videoCfg.localFilePath
                if (videoCfg.enabled && videoCfg.hasCustomVideoFile && !localPath.isNullOrBlank()) {
                    val videoFile = File(localPath)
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
                    text = "🏠 Return to Focus"
                    isAllCaps = false
                    setTextColor(Color.parseColor("#070A10"))
                    textSize = 15.5f
                    typeface = Typeface.DEFAULT_BOLD
                    background = GradientDrawable(
                        GradientDrawable.Orientation.LEFT_RIGHT,
                        intArrayOf(
                            Color.parseColor("#10B981"),
                            Color.parseColor("#34D399")
                        )
                    ).apply {
                        cornerRadius = dp(16).toFloat()
                    }
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    )
                    setPadding(dp(20), dp(14), dp(20), dp(14))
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
                    "com.brave.browser" to "Brave Browser"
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

            // Fallback / supplement via WifiManager (works even when VPN is active or networkId is -1 without location permission)
            runCatching {
                val wm = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? android.net.wifi.WifiManager
                if (wm != null && wm.isWifiEnabled) {
                    val dhcpGw = intToIpv4String(wm.dhcpInfo?.gateway ?: 0)
                    val info = wm.connectionInfo
                    val hasValidWifiConn = (info != null && (
                        info.networkId != -1 ||
                            info.ipAddress != 0 ||
                            info.supplicantState == android.net.wifi.SupplicantState.COMPLETED
                        )) || dhcpGw.isNotBlank()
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
