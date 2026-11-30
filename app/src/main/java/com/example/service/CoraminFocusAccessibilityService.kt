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
    private var lastSeenCoraminSettingsMs = 0L
    private var lastDoomscrollTickMs = 0L

    private val scheduleTimeTickReceiver = object : android.content.BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            try {
                CoraminDeviceAdminReceiver.syncOsLevelProtection(applicationContext)
                runLiveAccessibilityWatchdog()
                checkAndInterceptForegroundApp(applicationContext)
                triggerEventDrivenWatchdogBurst(4)
                val action = intent?.action
                if (action == Intent.ACTION_SCREEN_ON || action == Intent.ACTION_USER_PRESENT) {
                    // Wake heartbeat immediately from 30s screen-off standby with 0 lag
                    watchdogHandler.removeCallbacks(scheduleHeartbeatRunnable)
                    watchdogHandler.postDelayed(scheduleHeartbeatRunnable, 250L)
                }
            } catch (_: Throwable) {
            }
        }
    }

    /**
     * OS-Cooperative Schedule Transition & Free-Time 3/57 Anti-Doomscroll Heartbeat:
     * - Screen OFF: sleeps 30s (0% rapid polling drain) and wakes instantly on ACTION_SCREEN_ON.
     * - Inside Study Schedule: 3s safety-net heartbeat (app switches still caught at 0ms by onAccessibilityEvent).
     * - Free Time 3/57 counting: 1s precision; Free Time idle: 5s/10s low-power cadence.
     */
    private val scheduleHeartbeatRunnable = object : Runnable {
        override fun run() {
            var nextDelayMs = BatteryPowerPolicy.SCREEN_OFF_DEEP_SLEEP_MS
            try {
                val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager
                val screenOn = pm?.isInteractive != false
                if (screenOn) {
                    val prefs = applicationContext.getSharedPreferences("coramin_os_prefs", Context.MODE_PRIVATE)
                    val scheduleActive = isFocusLockOrScheduleActive(prefs, applicationContext)
                    val root = runCatching { rootInActiveWindow }.getOrNull()
                    if (scheduleActive) {
                        runLiveAccessibilityWatchdog()
                    }
                    val snapBefore = Doomscroll357Engine.loadSnapshot(applicationContext)
                    val isCountingFast = if (snapBefore.config.enabled) {
                        evaluateFreeTimeDoomscroll357(
                            prefs = prefs,
                            root = root,
                            event = null,
                            explicitPkg = null,
                            isHeartbeatTick = true
                        )
                    } else {
                        lastDoomscrollTickMs = 0L
                        false
                    }
                    val snapAfter = Doomscroll357Engine.state.value
                    nextDelayMs = BatteryPowerPolicy.computeAccessibilityHeartbeatDelayMs(
                        screenOn = true,
                        isStudyScheduleActive = scheduleActive,
                        isDoomscroll357Enabled = snapAfter.config.enabled,
                        isDoomscrollCountingFast = isCountingFast,
                        isDoomscrollInCooldown = snapAfter.isInCooldown()
                    )
                } else {
                    lastDoomscrollTickMs = 0L
                    nextDelayMs = BatteryPowerPolicy.SCREEN_OFF_DEEP_SLEEP_MS
                }
            } catch (_: Throwable) {
                nextDelayMs = 5_000L
            } finally {
                watchdogHandler.postDelayed(this, nextDelayMs)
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
        try {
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
        } catch (_: Throwable) {
        }
    }

    override fun onUnbind(intent: Intent?): Boolean {
        if (activeServiceInstance === this) {
            activeServiceInstance = null
        }
        burstTicksRemaining = 0
        watchdogHandler.removeCallbacks(watchdogRunnable)
        watchdogHandler.removeCallbacks(scheduleHeartbeatRunnable)
        runCatching {
            val prefs = applicationContext.getSharedPreferences("coramin_os_prefs", Context.MODE_PRIVATE)
            if (shouldBlockUninstallAndTamper(applicationContext, prefs) ||
                isAnyLockPeriodActive(prefs, applicationContext)
            ) {
                LockdownForegroundService.startService(applicationContext)
            }
        }
        return super.onUnbind(intent)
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
        runCatching {
            val prefs = applicationContext.getSharedPreferences("coramin_os_prefs", Context.MODE_PRIVATE)
            if (shouldBlockUninstallAndTamper(applicationContext, prefs) ||
                isAnyLockPeriodActive(prefs, applicationContext)
            ) {
                LockdownForegroundService.startService(applicationContext)
            }
        }
        super.onDestroy()
    }

    /**
     * Event-driven check inspecting the active window (and UsageStats fallback only when
     * rootInActiveWindow is null, such as in full-screen OpenGL/Unity games like Free Fire).
     */
    private fun runLiveAccessibilityWatchdog() {
        try {
            val prefs = applicationContext.getSharedPreferences("coramin_os_prefs", Context.MODE_PRIVATE)
            ensureV5BlockerStateMigrated(prefs)

            val root = runCatching { rootInActiveWindow }.getOrNull()
            val rootPkg = runCatching { root?.packageName?.toString() }.getOrNull()?.takeIf { it.isNotBlank() }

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
                evaluateFreeTimeDoomscroll357(
                    prefs = prefs,
                    root = root,
                    event = null,
                    explicitPkg = pkg,
                    isHeartbeatTick = false
                )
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
                    val shortsWarning = BlockWarningPolicy.resolve(
                        category = BlockWarningCategory.YOUTUBE_SHORTS_BLOCK,
                        targetLabel = "YouTube Shorts",
                        remainingTimerText = "Study Schedule"
                    )
                    showToastOnMain(applicationContext, shortsWarning.toastText)
                    if (MotivationVideoManager.loadConfig(applicationContext).voiceWarningEnabled) {
                        VoiceReminderEngine.speakContextWarningNow(applicationContext, shortsWarning.voiceSpeechText)
                    }
                    incrementBlockedCounter(prefs, "YouTube Shorts")
                }
                return
            }
        }

        // Surgical Instagram Reels check
        val blockInstagramReels = prefs.getBoolean(KEY_BLOCK_INSTAGRAM_REELS, true)
        if (pkg == "com.instagram.android" && blockInstagramReels) {
            if (isInstagramReelsActive(root, null)) {
                executeImmediateAppBlock(prefs, pkg, BlockWarningCategory.STUDY_HOUR_APP_BLOCK)
                return
            }
        }

            // Browser Website Blocker check
            val blockBrowserWebsites = prefs.getBoolean(KEY_BLOCK_BROWSER_WEBSITES, false)
            if (blockBrowserWebsites && isBrowserPackage(pkg) && !isEssentialUnblockableBrowser(pkg)) {
                val matchedSite = detectBlockedWebsiteInBrowser(root, prefs)
                if (matchedSite != null) {
                    executeImmediateAppBlock(prefs, matchedSite, BlockWarningCategory.WEBSITE_BLOCK)
                    return
                }
            }

            // If current foreground app was NOT full-blocked by Study Shield, evaluate 3/57 Guard cleanly
            evaluateFreeTimeDoomscroll357(
                prefs = prefs,
                root = root,
                event = null,
                explicitPkg = pkg,
                isHeartbeatTick = false
            )
        } catch (_: Throwable) {
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        try {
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
            val root = runCatching { rootInActiveWindow }.getOrNull()
            val rootPkg = runCatching { root?.packageName?.toString() }.getOrNull()?.takeIf { it.isNotBlank() }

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
                val startedFastCounting = evaluateFreeTimeDoomscroll357(
                    prefs = prefs,
                    root = root,
                    event = event,
                    explicitPkg = pkg,
                    isHeartbeatTick = false
                )
                if (startedFastCounting) {
                    // Immediately shift heartbeat from 5s idle standby to 1s precision when user enters a distraction app
                    watchdogHandler.removeCallbacks(scheduleHeartbeatRunnable)
                    watchdogHandler.postDelayed(scheduleHeartbeatRunnable, 1000L)
                }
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
                if (isYoutubeShortsActive(root, event)) {
                    val nowMs = System.currentTimeMillis()
                    performGlobalAction(GLOBAL_ACTION_BACK)
                    if (nowMs - lastInterceptTimestampMs >= 1200L) {
                        lastInterceptTimestampMs = nowMs
                        SoundEngine.triggerViolationSiren(1)
                        val shortsWarning = BlockWarningPolicy.resolve(
                            category = BlockWarningCategory.YOUTUBE_SHORTS_BLOCK,
                            targetLabel = "YouTube Shorts",
                            remainingTimerText = "Study Schedule"
                        )
                        showToastOnMain(applicationContext, shortsWarning.toastText)
                        if (MotivationVideoManager.loadConfig(applicationContext).voiceWarningEnabled) {
                            VoiceReminderEngine.speakContextWarningNow(applicationContext, shortsWarning.voiceSpeechText)
                        }
                        incrementBlockedCounter(prefs, "YouTube Shorts")
                    }
                }
                return
            }

            // 3. Surgical Instagram Reels Blocker
            if (pkg == "com.instagram.android" && blockInstagramReels) {
                if (isInstagramReelsActive(root, event)) {
                    executeImmediateAppBlock(prefs, pkg, BlockWarningCategory.STUDY_HOUR_APP_BLOCK)
                    return
                }
            }

            // 4. Real Browser Website Blocker over Wi-Fi / Mobile Data
            val blockBrowserWebsites = prefs.getBoolean(KEY_BLOCK_BROWSER_WEBSITES, false)
            if (blockBrowserWebsites && isBrowserPackage(pkg) && !isEssentialUnblockableBrowser(pkg)) {
                val matchedSite = detectBlockedWebsiteInBrowser(root, prefs)
                if (matchedSite != null) {
                    executeImmediateAppBlock(prefs, matchedSite, BlockWarningCategory.WEBSITE_BLOCK)
                    return
                }
            }

            // 5. Evaluate 3/57 Guard if current foreground app was not full-blocked by Study Shield
            val startedFastCounting = evaluateFreeTimeDoomscroll357(
                prefs = prefs,
                root = root,
                event = event,
                explicitPkg = pkg,
                isHeartbeatTick = false
            )
            if (startedFastCounting) {
                watchdogHandler.removeCallbacks(scheduleHeartbeatRunnable)
                watchdogHandler.postDelayed(scheduleHeartbeatRunnable, 1000L)
            }
        } catch (_: Throwable) {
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
            val antiWarning = BlockWarningPolicy.resolve(
                category = BlockWarningCategory.ANTI_UNINSTALL_TAMPER,
                targetLabel = "Coramin OS",
                remainingTimerText = "Anti-Uninstall Guard"
            )
            interceptAndShowRealBlockShield(
                context = applicationContext,
                prefs = prefs,
                pkg = "Coramin OS",
                category = BlockWarningCategory.ANTI_UNINSTALL_TAMPER
            )
            showToastOnMain(applicationContext, antiWarning.toastText)
        }
    }

    private fun executeImmediateAppBlock(
        prefs: android.content.SharedPreferences,
        pkgOrLabel: String,
        category: BlockWarningCategory = BlockWarningCategory.STUDY_HOUR_APP_BLOCK,
        customTimerLabel: String? = null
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
            interceptAndShowRealBlockShield(
                context = applicationContext,
                prefs = prefs,
                pkg = pkgOrLabel,
                category = category,
                customTimerLabel = customTimerLabel
            )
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

                    val isPotentialColorOsConfirmSheet = (nowMs - lastSeenCoraminSettingsMs) < 5000L &&
                        list.any {
                            it.equals("Stop", ignoreCase = true) ||
                                it.equals("Turn off", ignoreCase = true) ||
                                it.equals("Cancel", ignoreCase = true) ||
                                it.equals("বাতিল")
                        }
                    if (isSettingsOrInstallerPackage(rPkg) &&
                        list.none { it.contains("Coramin", ignoreCase = true) } &&
                        !isPotentialColorOsConfirmSheet
                    ) {
                        // Fast-path skip only if not a ColorOS confirmation dialog right after Coramin Settings
                        val otherWinHasCoramin = runCatching {
                            windows?.any { w ->
                                val wRoot = w.root ?: return@any false
                                val wPkg = wRoot.packageName?.toString().orEmpty()
                                if (!isSettingsOrInstallerPackage(wPkg)) return@any false
                                val t = mutableListOf<String>()
                                collectVisibleNodeTexts(wRoot, t)
                                t.any { it.contains("Coramin", ignoreCase = true) }
                            } == true
                        }.getOrDefault(false)
                        if (!otherWinHasCoramin) {
                            return false
                        }
                    }
                    snapshots.add(WindowSnapshot(rPkg, false, list))
                }
            }
        }

        // Also inspect interactive overlay/bottom-sheet windows (e.g. ColorOS Stop/Turn off dialog)
        runCatching {
            windows?.forEach { win ->
                val wRoot = win.root ?: return@forEach
                val wPkg = wRoot.packageName?.toString().orEmpty()
                if (wPkg.isBlank() ||
                    wPkg == applicationContext.packageName ||
                    wPkg.contains("systemui", ignoreCase = true) ||
                    isLauncherPackage(wPkg)
                ) {
                    return@forEach
                }
                if (root != null && wRoot == root) return@forEach
                val wList = mutableListOf<String>()
                collectVisibleNodeTexts(wRoot, wList)
                if (wList.isNotEmpty()) {
                    snapshots.add(WindowSnapshot(wPkg, false, wList))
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

        val anySnapshotMentionsCoramin = snapshots.any { snap ->
            snap.texts.any { it.contains("Coramin", ignoreCase = true) }
        }
        if (anySnapshotMentionsCoramin) {
            lastSeenCoraminSettingsMs = nowMs
        }

        for (snap in snapshots) {
            val winTexts = snap.texts
            // Catch ColorOS/Android bottom-sheet "Stop"/"Turn off" dialogs shown immediately on top of Coramin OS Settings
            val isColorOsStopBottomSheet = activeServiceInstance != null &&
                (nowMs - serviceConnectedTimestampMs) > 4000L &&
                (anySnapshotMentionsCoramin || (nowMs - lastSeenCoraminSettingsMs) < 5000L) &&
                isSettingsOrInstallerPackage(snap.pkg) &&
                winTexts.any {
                    it.equals("Stop", ignoreCase = true) ||
                        it.equals("Turn off", ignoreCase = true) ||
                        it.contains("Stop Coramin", ignoreCase = true) ||
                        it.contains("Turn off Coramin", ignoreCase = true) ||
                        it.equals("বন্ধ করুন") ||
                        it.equals("থামান")
                } &&
                winTexts.any { it.equals("Cancel", ignoreCase = true) || it.equals("বাতিল", ignoreCase = true) }
            if (isColorOsStopBottomSheet) {
                return true
            }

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

            // 5. Accessibility Service Toggle Page & Deactivation Dialog specifically for Coramin OS:
            // Because this code ONLY executes while activeServiceInstance != null (the service is genuinely alive & healthy!),
            // blocking the Coramin OS Accessibility detail/toggle screen prevents turning OFF Accessibility at all.
            // If ColorOS ever breaks the service ("Not working. Tap for info."), activeServiceInstance is null and this
            // callback is not running anyway, so the user can always open Accessibility Settings to repair it (OFF -> ON).
            if (activeServiceInstance != null && (nowMs - serviceConnectedTimestampMs) > 4000L) {
                val isDownloadedAppsMultiList = winTexts.any {
                    it.equals("Downloaded apps", ignoreCase = true) ||
                        it.equals("Installed apps", ignoreCase = true) ||
                        it.equals("Installed services", ignoreCase = true) ||
                        it.equals("ডাউনলোড করা অ্যাপ", ignoreCase = true)
                } && winTexts.none {
                    it.contains("Use Coramin", ignoreCase = true) ||
                        it.contains("Coramin OS shortcut", ignoreCase = true) ||
                        it.contains("Stop Coramin", ignoreCase = true) ||
                        it.contains("Turn off Coramin", ignoreCase = true)
                }

                val isCoraminAccessibilityTogglePage = !isDownloadedAppsMultiList && (
                    cls.contains("ToggleAccessibilityService", ignoreCase = true) ||
                        cls.contains("AccessibilityServiceDetail", ignoreCase = true) ||
                        winTexts.any {
                            it.contains("Use Coramin", ignoreCase = true) ||
                                it.contains("Coramin OS shortcut", ignoreCase = true) ||
                                it.contains("Stop Coramin", ignoreCase = true) ||
                                it.contains("Turn off Coramin", ignoreCase = true) ||
                                it.contains("Tap Stop to turn off", ignoreCase = true) ||
                                it.contains("Tap Turn off", ignoreCase = true) ||
                                it.contains("Full control of your device", ignoreCase = true) ||
                                it.contains("Control your device", ignoreCase = true) ||
                                it.contains("View and control screen", ignoreCase = true) ||
                                it.contains("View and perform actions", ignoreCase = true) ||
                                it.contains("Observe your actions", ignoreCase = true) ||
                                it.contains("Accessibility shortcut", ignoreCase = true) ||
                                it.equals("Shortcut", ignoreCase = true) ||
                                it.contains("শর্টকাট") ||
                                it.contains("থামাতে চান") ||
                                it.contains("বন্ধ করতে চান")
                        } || (
                        isSettingsOrInstallerPackage(snap.pkg) &&
                            winTexts.size <= 30 &&
                            winTexts.any { it.contains("Accessibility", ignoreCase = true) || it.contains("অ্যাক্সেসিবিলিটি") } &&
                            winTexts.any {
                                it.equals("On", ignoreCase = true) ||
                                    it.equals("Off", ignoreCase = true) ||
                                    it.equals("Stop", ignoreCase = true) ||
                                    it.equals("Turn off", ignoreCase = true) ||
                                    it.contains("Service", ignoreCase = true)
                            }
                        )
                    )
                if (isCoraminAccessibilityTogglePage) {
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

    /**
     * Free-Time 3/57 Anti-Doomscroll Guard evaluator (runs outside scheduled Study Hours):
     * - Checks background Wi-Fi / Online status.
     * - Distinguishes YouTube Shorts/Reels from normal YouTube Class/Study videos.
     * - Tracks 3-minute scroll allowance -> slams 57-minute auto-cooldown lock!
     * Returns true when actively counting down inside a monitored distraction app so heartbeat runs at 1s precision.
     */
    private fun evaluateFreeTimeDoomscroll357(
        prefs: android.content.SharedPreferences,
        root: AccessibilityNodeInfo?,
        event: AccessibilityEvent?,
        explicitPkg: String?,
        isHeartbeatTick: Boolean
    ): Boolean {
        val nowMs = System.currentTimeMillis()
        val snap = Doomscroll357Engine.loadSnapshot(applicationContext, nowMs)
        if (!snap.config.enabled) {
            dismissSystemOverlayIfNotProtected(
                context = applicationContext,
                protectedCategories = setOf(BlockWarningCategory.ANTI_UNINSTALL_TAMPER)
            )
            lastDoomscrollTickMs = 0L
            return false
        }

        val rootPkg = runCatching { root?.packageName?.toString() }.getOrNull()?.takeIf { it.isNotBlank() }
        val pkg = when {
            !explicitPkg.isNullOrBlank() -> explicitPkg
            rootPkg != null && !rootPkg.contains("systemui", ignoreCase = true) -> rootPkg
            isUsageStatsPermissionGranted(applicationContext) ->
                detectForegroundPackageViaUsageStats(applicationContext) ?: rootPkg.orEmpty()
            else -> rootPkg.orEmpty()
        }

        val isOnline = isOnlineForDoomscroll357(applicationContext, prefs, snap.config.wifiOnly)
        val isYoutubePkg = pkg in Doomscroll357Config.YOUTUBE_PACKAGES
        val isYtShorts = if (isYoutubePkg) isYoutubeShortsActive(root, event) else false

        // Do not charge 3/57 budget while Study Shield is already full-blocking this package
        if (isFocusLockOrScheduleActive(prefs, applicationContext) && shouldBlockPackageCompletely(prefs, pkg)) {
            lastDoomscrollTickMs = 0L
            return false
        }

        val (isTargetDistraction, _) = Doomscroll357Engine.classifyForegroundTarget(
            config = snap.config,
            packageName = pkg,
            isYoutubeShortsVisible = isYtShorts
        )

        val deltaSec = if (!isOnline || snap.isInCooldown(nowMs) || !isTargetDistraction) {
            if (!isTargetDistraction) {
                lastDoomscrollTickMs = 0L
            }
            0
        } else if (lastDoomscrollTickMs <= 0L) {
            lastDoomscrollTickMs = nowMs
            1
        } else if (nowMs - lastDoomscrollTickMs >= 950L || isHeartbeatTick) {
            val elapsedMs = (nowMs - lastDoomscrollTickMs).coerceAtLeast(0L)
            lastDoomscrollTickMs = nowMs
            if (elapsedMs < 950L) 1 else ((elapsedMs + 300L) / 1000L).toInt().coerceIn(1, 5)
        } else {
            0
        }

        val result = Doomscroll357Engine.tickAndPersist(
            context = applicationContext,
            foregroundPackage = pkg,
            isYoutubeShortsVisible = isYtShorts,
            isOnlineConditionMet = isOnline,
            deltaSeconds = deltaSec,
            nowMs = nowMs
        )

        val coolMinsLeft = ((result.snapshot.remainingCooldownSeconds(nowMs) + 59) / 60).coerceAtLeast(1)

        when (result.action) {
            Doomscroll357Action.WARN_ONE_MINUTE_LEFT -> {
                showToastOnMain(
                    applicationContext,
                    "⏳ 3/57 Guard: 1m remaining before ${result.snapshot.config.cooldownMinutes}m lock!"
                )
            }
            Doomscroll357Action.WARN_FIFTEEN_SECONDS_LEFT -> {
                SoundEngine.playQuizUrgentTick()
                showToastOnMain(
                    applicationContext,
                    "⚠️ 15s left before ${result.snapshot.config.cooldownMinutes}m cooldown lock!"
                )
            }
            Doomscroll357Action.SLAM_COOLDOWN_NOW,
            Doomscroll357Action.ENFORCE_ACTIVE_COOLDOWN -> {
                if (result.isYoutubeShortsOnlyTarget) {
                    // Kick out of Shorts ONLY so the user can still watch normal YouTube Classes!
                    performGlobalAction(GLOBAL_ACTION_BACK)
                    if (nowMs - lastInterceptTimestampMs >= 1400L) {
                        lastInterceptTimestampMs = nowMs
                        SoundEngine.playAnimeSealEngage()
                        val shortsWarning = BlockWarningPolicy.resolve(
                            category = BlockWarningCategory.YOUTUBE_SHORTS_BLOCK,
                            targetLabel = "YouTube Shorts",
                            remainingTimerText = "${coolMinsLeft}m Cooldown"
                        )
                        showToastOnMain(applicationContext, shortsWarning.toastText)
                        if (MotivationVideoManager.loadConfig(applicationContext).voiceWarningEnabled) {
                            VoiceReminderEngine.speakContextWarningNow(applicationContext, shortsWarning.voiceSpeechText)
                        }
                        incrementBlockedCounter(prefs, "YouTube Shorts (3/57)")
                    }
                } else {
                    val cooldownWarning = BlockWarningPolicy.resolve(
                        category = BlockWarningCategory.DOOMSCROLL_357_COOLDOWN,
                        targetLabel = friendlyAppName(applicationContext, pkg),
                        remainingTimerText = "${coolMinsLeft}m"
                    )
                    if (nowMs - lastInterceptTimestampMs >= 1200L) {
                        showToastOnMain(applicationContext, cooldownWarning.toastText)
                    }
                    executeImmediateAppBlock(
                        prefs = prefs,
                        pkgOrLabel = pkg,
                        category = BlockWarningCategory.DOOMSCROLL_357_COOLDOWN,
                        customTimerLabel = "${coolMinsLeft}m"
                    )
                }
                return false
            }
            Doomscroll357Action.NONE -> {
                if (!result.snapshot.isInCooldown(nowMs)) {
                    dismissSystemOverlayIfNotProtected(
                        context = applicationContext,
                        protectedCategories = setOf(BlockWarningCategory.ANTI_UNINSTALL_TAMPER)
                    )
                }
            }
        }

        return result.snapshot.phase == Doomscroll357Phase.ALLOWANCE_COUNTING
    }

    private fun isYoutubeShortsActive(
        root: AccessibilityNodeInfo?,
        event: AccessibilityEvent?
    ): Boolean {
        val cls = event?.className?.toString().orEmpty()
        if (cls.contains("ReelWatchActivity", ignoreCase = true) ||
            cls.contains("ShortsWatch", ignoreCase = true) ||
            cls.contains("ReelWatchFragment", ignoreCase = true)
        ) {
            return true
        }
        if (root == null) return false

        val pkgPrefix = root.packageName?.toString()?.takeIf { it.isNotBlank() } ?: "com.google.android.youtube"
        val shortsViewIds = listOf(
            "$pkgPrefix:id/reel_recycler",
            "$pkgPrefix:id/reel_player_page_container",
            "$pkgPrefix:id/reel_watch_fragment_root",
            "$pkgPrefix:id/shorts_player_container",
            "$pkgPrefix:id/shorts_reel_recycler",
            "$pkgPrefix:id/reel_watch_layout",
            "$pkgPrefix:id/shorts_video_player",
            "$pkgPrefix:id/reel_pivot_button",
            "$pkgPrefix:id/shorts_comment_button",
            "$pkgPrefix:id/reel_multi_format_link_view",
            "$pkgPrefix:id/reel_rhs_container",
            "$pkgPrefix:id/reel_dyn_remix",
            "$pkgPrefix:id/reel_dyn_like",
            "$pkgPrefix:id/reel_dyn_comment",
            "$pkgPrefix:id/reel_dyn_share",
            "$pkgPrefix:id/reel_player_overlay",
            "$pkgPrefix:id/reel_progress_bar"
        )
        for (id in shortsViewIds) {
            val nodes = runCatching { root.findAccessibilityNodeInfosByViewId(id) }.getOrNull()
            if (!nodes.isNullOrEmpty()) return true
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
        const val KEY_SAVED_HOME_WIFI_BSSID = "saved_home_wifi_bssid"
        const val KEY_SAVED_HOME_NEARBY_BSSIDS = "saved_home_nearby_bssids"
        const val KEY_PREVENT_WIFI_OFF_HOME_BYPASS = "prevent_wifi_off_home_bypass"
        const val KEY_LAST_VERIFIED_AT_HOME_STATE = "last_verified_at_home_state"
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
        const val KEY_MORNING_SUBJECT = "schedule_morning_subject"
        const val KEY_AFTERNOON_SUBJECT = "schedule_afternoon_subject"
        const val KEY_NIGHT_SUBJECT = "schedule_night_subject"
        const val KEY_TOTAL_BLOCKED_INTERCEPTS = "total_blocked_intercepts"
        const val KEY_LAST_BLOCKED_APP_NAME = "last_blocked_app_name"
        const val KEY_USE_MASTER_STUDY_WINDOW = "use_master_study_window_priority"
        const val EXTRA_INTERCEPTED_PACKAGE = "extra_intercepted_package"
        const val EXTRA_INTERCEPTED_LABEL = "extra_intercepted_label"

        @Volatile
        private var lastServiceDoomscrollTickMs: Long = 0L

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
        private var lastWifiScanRequestMs: Long = 0L

        @Volatile
        private var lastWifiAtHomeCached: Boolean = false

        @Volatile
        private var activeOverlayView: LinearLayout? = null

        @Volatile
        private var activeOverlayCategory: BlockWarningCategory? = null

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
            if (context != null && Doomscroll357Engine.loadSnapshot(context).isInCooldown()) {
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
            val antiWarning = BlockWarningPolicy.resolve(
                category = BlockWarningCategory.ANTI_UNINSTALL_TAMPER,
                targetLabel = "Coramin OS",
                remainingTimerText = "Anti-Uninstall Guard"
            )
            interceptAndShowRealBlockShield(
                context = appCtx,
                prefs = prefs,
                pkg = "Coramin OS",
                category = BlockWarningCategory.ANTI_UNINSTALL_TAMPER
            )
            showToastOnMain(appCtx, antiWarning.toastText)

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
            val n = Math.floorMod(nowMin, 1440)
            val s = startMin.coerceIn(0, 1439)
            val e = endMin.coerceIn(0, 1439)
            return if (s <= e) {
                n in s..e
            } else {
                n >= s || n <= e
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
        private fun getActiveWifiInfoCompat(context: Context): android.net.wifi.WifiInfo? {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                runCatching {
                    val cm = context.applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? android.net.ConnectivityManager
                    val net = cm?.activeNetwork
                    val caps = if (net != null) cm.getNetworkCapabilities(net) else null
                    val ti = caps?.transportInfo as? android.net.wifi.WifiInfo
                    if (ti != null) return ti
                }
            }
            return runCatching {
                val wm = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? android.net.wifi.WifiManager
                wm?.connectionInfo
            }.getOrNull()
        }

        @Suppress("DEPRECATION")
        fun getLiveConnectedWifiSsid(context: Context): String {
            return try {
                val info = getActiveWifiInfoCompat(context)
                val raw = info?.ssid?.trim()?.removeSurrounding("\"").orEmpty()
                if (raw.isNotBlank() && !raw.equals("<unknown ssid>", ignoreCase = true) && raw != "0x") {
                    raw
                } else {
                    ""
                }
            } catch (_: Throwable) {
                ""
            }
        }

        @Suppress("DEPRECATION")
        fun getLiveConnectedWifiBssid(context: Context): String {
            return try {
                val info = getActiveWifiInfoCompat(context)
                val raw = info?.bssid?.trim()?.lowercase(java.util.Locale.US).orEmpty()
                if (raw.isNotBlank() && raw != "02:00:00:00:00:00" && raw != "00:00:00:00:00:00") {
                    raw
                } else {
                    ""
                }
            } catch (_: Throwable) {
                ""
            }
        }

        @Suppress("DEPRECATION", "MissingPermission")
        private fun captureNearbyWifiBssids(context: Context): Set<String> {
            return try {
                val wm = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? android.net.wifi.WifiManager
                val results = wm?.scanResults.orEmpty()
                results
                    .sortedByDescending { it.level }
                    .take(12)
                    .mapNotNull { res ->
                        val b = res.BSSID?.trim()?.lowercase(java.util.Locale.US).orEmpty()
                        if (b.isNotBlank() && b != "02:00:00:00:00:00" && b != "00:00:00:00:00:00") b else null
                    }
                    .toSet()
            } catch (_: Throwable) {
                emptySet()
            }
        }

        fun saveHomeWifiNameAndBindCurrentNetwork(context: Context, wifiName: String = "") {
            val prefs = context.getSharedPreferences("coramin_os_prefs", Context.MODE_PRIVATE)
            val (_, detectedGw) = queryRawWifiConnectionAndGateway(context)
            val liveSsid = getLiveConnectedWifiSsid(context)
            val liveBssid = getLiveConnectedWifiBssid(context)
            val nearbyBssids = captureNearbyWifiBssids(context)
            val cleanName = when {
                wifiName.trim().isNotBlank() &&
                    !wifiName.trim().equals("Home_WiFi", ignoreCase = true) &&
                    !wifiName.trim().equals("Home_Study_WiFi_5G", ignoreCase = true) -> wifiName.trim()
                liveSsid.isNotBlank() -> liveSsid
                detectedGw.isNotBlank() -> "Home Wi-Fi ($detectedGw)"
                else -> "Home Wi-Fi"
            }
            lastWifiCheckTimestampMs = 0L
            val editor = prefs.edit()
                .putString(KEY_SAVED_HOME_WIFI_SSID, cleanName)
                .putString("router_ssid", cleanName)
                .putString(KEY_SAVED_HOME_GATEWAY_IP, detectedGw)
                .putBoolean(KEY_HOME_WIFI_ONLY_MODE, true)
                .putBoolean(KEY_LAST_VERIFIED_AT_HOME_STATE, true)
            if (liveBssid.isNotBlank()) {
                editor.putString(KEY_SAVED_HOME_WIFI_BSSID, liveBssid)
            }
            if (nearbyBssids.isNotEmpty()) {
                editor.putStringSet(KEY_SAVED_HOME_NEARBY_BSSIDS, nearbyBssids)
            }
            editor.commit()
            CoraminDeviceAdminReceiver.syncOsLevelProtection(context)
        }

        @Suppress("DEPRECATION", "MissingPermission")
        private fun isHomeRouterDetectedInFreshWifiScan(
            context: Context,
            prefs: android.content.SharedPreferences
        ): Boolean {
            return try {
                val wm = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? android.net.wifi.WifiManager
                    ?: return false
                if (!wm.isWifiEnabled) return false

                val nowMs = System.currentTimeMillis()
                if (nowMs - lastWifiScanRequestMs > 15_000L) {
                    lastWifiScanRequestMs = nowMs
                    runCatching { wm.startScan() }
                }

                val savedHomeSsid = prefs.getString(KEY_SAVED_HOME_WIFI_SSID, "")?.trim().orEmpty()
                val savedHomeBssid = prefs.getString(KEY_SAVED_HOME_WIFI_BSSID, "")?.trim()?.lowercase(java.util.Locale.US).orEmpty()
                val isPlaceholderSsid = savedHomeSsid.isBlank() ||
                    savedHomeSsid.equals("Home_WiFi", ignoreCase = true) ||
                    savedHomeSsid.equals("Home Wi-Fi", ignoreCase = true) ||
                    savedHomeSsid.startsWith("Home Wi-Fi (", ignoreCase = true) ||
                    savedHomeSsid.equals("Home_Study_WiFi_5G", ignoreCase = true) ||
                    savedHomeSsid.equals("CORAMIN_BUNKER_5G", ignoreCase = true)

                if (isPlaceholderSsid && savedHomeBssid.isBlank()) return false

                // ONLY accept genuinely FRESH Wi-Fi scans (<= 60 seconds old) — NEVER stale hours-old cache!
                val scanList = runCatching { wm.scanResults.orEmpty() }.getOrDefault(emptyList())
                val nowElapsedMs = android.os.SystemClock.elapsedRealtime()
                val freshScans = scanList.filter { sr ->
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN_MR1 && sr.timestamp > 0L) {
                        val ageMs = (nowElapsedMs - (sr.timestamp / 1000L)).coerceAtLeast(0L)
                        ageMs <= 60_000L
                    } else {
                        false
                    }
                }
                if (freshScans.isEmpty()) return false

                freshScans.any { sr ->
                    val scanSsid = sr.SSID?.trim()?.removeSurrounding("\"").orEmpty()
                    val scanBssid = sr.BSSID?.trim()?.lowercase(java.util.Locale.US).orEmpty()
                    val ssidMatch = !isPlaceholderSsid && scanSsid.isNotBlank() && scanSsid.equals(savedHomeSsid, ignoreCase = true)
                    val bssidMatch = savedHomeBssid.isNotBlank() && scanBssid.isNotBlank() && scanBssid == savedHomeBssid
                    ssidMatch || bssidMatch
                }
            } catch (_: Throwable) {
                false
            }
        }

        /**
         * Pure Wi-Fi Range Home vs. Outside Detection (NO GPS needed):
         * 1. Connected to Home Wi-Fi (matching saved SSID or BSSID) -> TRUE (At Home).
         * 2. Connected to ANY OTHER Wi-Fi -> FALSE (Outside Home -> UNBLOCK!).
         *    NEVER falsely matches two different routers just because both share 192.168.0.1 / 192.168.1.1!
         * 3. Wi-Fi ON, not connected, fresh (< 60s) scan sees Home Wi-Fi in range -> TRUE (At Home on Mobile Data).
         * 4. Wi-Fi ON, not connected, Home Wi-Fi NOT in range -> FALSE (Outside Home -> UNBLOCK!).
         * 5. Wi-Fi OFF -> FALSE (Not in Wi-Fi range -> UNBLOCK!).
         */
        @Suppress("DEPRECATION", "MissingPermission")
        fun isCurrentlyAtHomeOnWifi(
            context: Context,
            prefs: android.content.SharedPreferences
        ): Boolean {
            val nowMs = System.currentTimeMillis()
            if (nowMs - lastWifiCheckTimestampMs < 3_000L) {
                return lastWifiAtHomeCached
            }
            val prevCached = lastWifiAtHomeCached
            val result = try {
                val (isWifiConnected, detectedGw) = queryRawWifiConnectionAndGateway(context)
                val savedHomeSsid = prefs.getString(KEY_SAVED_HOME_WIFI_SSID, "")?.trim().orEmpty()
                val savedGatewayIp = prefs.getString(KEY_SAVED_HOME_GATEWAY_IP, "")?.trim().orEmpty()
                val savedHomeBssid = prefs.getString(KEY_SAVED_HOME_WIFI_BSSID, "")?.trim()?.lowercase(java.util.Locale.US).orEmpty()
                val isPlaceholderSsid = savedHomeSsid.isBlank() ||
                    savedHomeSsid.equals("Home_WiFi", ignoreCase = true) ||
                    savedHomeSsid.equals("Home Wi-Fi", ignoreCase = true) ||
                    savedHomeSsid.startsWith("Home Wi-Fi (", ignoreCase = true) ||
                    savedHomeSsid.equals("Home_Study_WiFi_5G", ignoreCase = true) ||
                    savedHomeSsid.equals("CORAMIN_BUNKER_5G", ignoreCase = true)
                val hasBoundHomeIdentity = !isPlaceholderSsid || savedHomeBssid.isNotBlank()

                if (isWifiConnected) {
                    val liveSsid = getLiveConnectedWifiSsid(context)
                    val liveBssid = getLiveConnectedWifiBssid(context)
                    val matchedHome = when {
                        // Best case: compare real SSID / BSSID directly
                        !isPlaceholderSsid && liveSsid.isNotBlank() ->
                            liveSsid.equals(savedHomeSsid, ignoreCase = true) ||
                                (savedHomeBssid.isNotBlank() && liveBssid == savedHomeBssid)
                        savedHomeBssid.isNotBlank() && liveBssid.isNotBlank() ->
                            liveBssid == savedHomeBssid
                        // If a Home Wi-Fi was bound, also check fresh scan list (works even if connectionInfo masked SSID)
                        hasBoundHomeIdentity ->
                            isHomeRouterDetectedInFreshWifiScan(context, prefs)
                        // Only if user has NEVER bound any Home Wi-Fi yet, treat connected Wi-Fi as home
                        else -> true
                    }
                    if (matchedHome) {
                        val editor = prefs.edit().putBoolean(KEY_LAST_VERIFIED_AT_HOME_STATE, true)
                        if (liveSsid.isNotBlank() && isPlaceholderSsid) {
                            editor.putString(KEY_SAVED_HOME_WIFI_SSID, liveSsid)
                            editor.putString("router_ssid", liveSsid)
                        }
                        if (liveBssid.isNotBlank() && savedHomeBssid.isBlank()) {
                            editor.putString(KEY_SAVED_HOME_WIFI_BSSID, liveBssid)
                        }
                        if (detectedGw.isNotBlank() && savedGatewayIp.isBlank()) {
                            editor.putString(KEY_SAVED_HOME_GATEWAY_IP, detectedGw)
                        }
                        editor.apply()
                        true
                    } else {
                        prefs.edit().putBoolean(KEY_LAST_VERIFIED_AT_HOME_STATE, false).apply()
                        false
                    }
                } else {
                    if (isHomeRouterDetectedInFreshWifiScan(context, prefs)) {
                        prefs.edit().putBoolean(KEY_LAST_VERIFIED_AT_HOME_STATE, true).apply()
                        true
                    } else {
                        prefs.edit().putBoolean(KEY_LAST_VERIFIED_AT_HOME_STATE, false).apply()
                        false
                    }
                }
            } catch (_: Throwable) {
                false
            }
            if (!result) {
                if (prevCached) {
                    CoraminDeviceAdminReceiver.syncOsLevelProtection(context.applicationContext)
                }
                dismissSystemOverlayIfNotProtected(
                    context = context.applicationContext,
                    protectedCategories = setOf(BlockWarningCategory.ANTI_UNINSTALL_TAMPER)
                )
            }
            lastWifiAtHomeCached = result
            lastWifiCheckTimestampMs = nowMs
            return result
        }

        /**
         * Pure Wi-Fi Range Outside-Home Check (NO GPS):
         * - Whenever Home Wi-Fi is NOT connected and NOT detected in fresh Wi-Fi scan range -> TRUE (OUTSIDE -> UNBLOCK EVERYTHING!).
         * - When Wi-Fi is OFF: returns TRUE (OUTSIDE -> UNBLOCK!) unless user explicitly enabled the optional
         *   "Keep 3/57 Active When Wi-Fi OFF" switch (`KEY_PREVENT_WIFI_OFF_HOME_BYPASS`, default FALSE).
         */
        @Suppress("DEPRECATION")
        fun isVerifiedOutsideHome(
            context: Context,
            prefs: android.content.SharedPreferences = context.applicationContext.getSharedPreferences("coramin_os_prefs", Context.MODE_PRIVATE)
        ): Boolean {
            return try {
                ensureV5BlockerStateMigrated(prefs)
                val keep357WhenWifiOff = prefs.getBoolean(KEY_PREVENT_WIFI_OFF_HOME_BYPASS, false)
                val wm = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? android.net.wifi.WifiManager
                if (wm == null || !wm.isWifiEnabled) {
                    if (keep357WhenWifiOff) {
                        false
                    } else {
                        true
                    }
                } else {
                    !isCurrentlyAtHomeOnWifi(context, prefs)
                }
            } catch (_: Throwable) {
                false
            }
        }

        /**
         * Returns TRUE if the device Wi-Fi radio is currently turned OFF.
         */
        @Suppress("DEPRECATION")
        fun isWifiRadioTurnedOff(context: Context): Boolean {
            return try {
                val wm = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? android.net.wifi.WifiManager
                wm == null || !wm.isWifiEnabled
            } catch (_: Throwable) {
                true
            }
        }

        /**
         * Pure Wi-Fi Range check for Free-Time 3/57 Anti-Doomscroll Guard:
         * - When `wifiOnly` (Home Wi-Fi Guard) is ON:
         *   - Not in Home Wi-Fi range (including Wi-Fi OFF outside home, unless optional override is enabled) -> FALSE (100% UNBLOCKED!).
         *   - Inside Home Wi-Fi range -> TRUE (3/57 Shield ACTIVE!).
         * - When `wifiOnly` is OFF (24/7 Everywhere mode): TRUE.
         */
        fun isOnlineForDoomscroll357(
            context: Context,
            prefs: android.content.SharedPreferences,
            wifiOnly: Boolean
        ): Boolean {
            return try {
                ensureV5BlockerStateMigrated(prefs)
                if (!wifiOnly) return true
                if (isVerifiedOutsideHome(context, prefs)) {
                    return false
                }
                val keep357WhenWifiOff = prefs.getBoolean(KEY_PREVENT_WIFI_OFF_HOME_BYPASS, false)
                if (isWifiRadioTurnedOff(context)) {
                    return keep357WhenWifiOff
                }
                isCurrentlyAtHomeOnWifi(context, prefs)
            } catch (_: Throwable) {
                false
            }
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
        private const val KEY_V8_WIFI_RANGE_MIGRATED = "blocker_state_v8_wifi_range_migrated"

        fun ensureV5BlockerStateMigrated(prefs: android.content.SharedPreferences) {
            if (!prefs.getBoolean(KEY_V8_WIFI_RANGE_MIGRATED, false)) {
                prefs.edit()
                    .putBoolean(KEY_V8_WIFI_RANGE_MIGRATED, true)
                    .putBoolean(KEY_PREVENT_WIFI_OFF_HOME_BYPASS, false)
                    .putBoolean(KEY_HOME_WIFI_ONLY_MODE, true)
                    .apply()
            }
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
                pkg.contains("accessibility", ignoreCase = true) ||
                pkg.contains("packageinstaller", ignoreCase = true) ||
                pkg.contains("appdetail", ignoreCase = true) ||
                pkg.contains("appmanager", ignoreCase = true) ||
                pkg.contains("phonemanager", ignoreCase = true) ||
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

            // Fallback Anti-Tamper Guard even if Accessibility is OFF:
            // Block opening DeviceAdminAdd so Coramin OS Device Admin cannot be deactivated to uninstall the app!
            val fgPair = if (activeServiceInstance == null && isUsageStatsPermissionGranted(context)) {
                detectForegroundPackageAndClassViaUsageStats(context)
            } else {
                null
            }
            if (fgPair != null &&
                shouldBlockUninstallAndTamper(context, prefs) &&
                CoraminDeviceAdminReceiver.isAntiUninstallActive(context)
            ) {
                val fgCls = fgPair.second.orEmpty()
                if (fgCls.contains("DeviceAdminAdd", ignoreCase = true)) {
                    val nowMs = System.currentTimeMillis()
                    if (nowMs - lastInterceptTimestampMs >= 900L) {
                        lastInterceptTimestampMs = nowMs
                        triggerEmergencyAntiUninstallIntervention(context)
                    }
                    return
                }
            }

            val scheduleActive = isFocusLockOrScheduleActive(prefs, context)
            if (!scheduleActive) {
                val preserve = mutableSetOf(BlockWarningCategory.ANTI_UNINSTALL_TAMPER)
                val snapNow = Doomscroll357Engine.loadSnapshot(context)
                val is357OnlineNow = snapNow.config.enabled && isOnlineForDoomscroll357(context, prefs, snapNow.config.wifiOnly)
                if (is357OnlineNow && snapNow.isInCooldown()) {
                    preserve.add(BlockWarningCategory.DOOMSCROLL_357_COOLDOWN)
                }
                dismissSystemOverlayIfNotProtected(context, preserve)
            }

            // Prefer live Accessibility window package if service is active, fallback to UsageStatsManager
            val liveRootPkg = runCatching { activeServiceInstance?.rootInActiveWindow?.packageName?.toString() }.getOrNull()
            val currentPkg = if (!liveRootPkg.isNullOrBlank()) {
                liveRootPkg
            } else if (fgPair != null) {
                fgPair.first
            } else if (isUsageStatsPermissionGranted(context)) {
                detectForegroundPackageViaUsageStats(context)
            } else {
                null
            } ?: return

            if (isIgnoredSystemPackage(context, currentPkg) ||
                isSettingsOrInstallerPackage(currentPkg) ||
                isLauncherPackage(currentPkg)
            ) {
                lastServiceDoomscrollTickMs = 0L
                return
            }

            val blockYoutubeShorts = prefs.getBoolean(KEY_BLOCK_YOUTUBE_SHORTS, true)
            val blockFullPkg = scheduleActive && shouldBlockPackageCompletely(prefs, currentPkg)
            val isYoutubeShortsFallback = scheduleActive &&
                !blockFullPkg &&
                currentPkg == "com.google.android.youtube" &&
                blockYoutubeShorts &&
                !isAccessibilityServiceEnabled(context)

            if (blockFullPkg || isYoutubeShortsFallback) {
                lastKnownForegroundPkg = null
                lastUsageStatsQueryMs = 0L
                sendUserToHomeScreen(context)
                val nowMs = System.currentTimeMillis()
                if (nowMs - lastInterceptTimestampMs < 1100L) return
                lastInterceptTimestampMs = nowMs
                val fallbackCategory = if (isYoutubeShortsFallback) {
                    BlockWarningCategory.YOUTUBE_SHORTS_BLOCK
                } else {
                    BlockWarningCategory.STUDY_HOUR_APP_BLOCK
                }
                interceptAndShowRealBlockShield(context, prefs, currentPkg, fallbackCategory)
                return
            }

            // Fallback / Foreground-Service 3/57 Guard enforcement & counting when Accessibility is asleep or during Cooldown
            val nowMs = System.currentTimeMillis()
            val snap = Doomscroll357Engine.loadSnapshot(context, nowMs)
            if (snap.config.enabled) {
                val isOnline = isOnlineForDoomscroll357(context, prefs, snap.config.wifiOnly)
                val (isDistraction, isYtShortsOnly) = Doomscroll357Engine.classifyForegroundTarget(
                    config = snap.config,
                    packageName = currentPkg,
                    isYoutubeShortsVisible = false
                )
                if (isOnline && snap.isInCooldown(nowMs) && isDistraction && !isYtShortsOnly) {
                    val coolMinsLeft = ((snap.remainingCooldownSeconds(nowMs) + 59) / 60).coerceAtLeast(1)
                    sendUserToHomeScreen(context)
                    if (nowMs - lastInterceptTimestampMs >= 1100L) {
                        lastInterceptTimestampMs = nowMs
                        interceptAndShowRealBlockShield(
                            context = context,
                            prefs = prefs,
                            pkg = currentPkg,
                            category = BlockWarningCategory.DOOMSCROLL_357_COOLDOWN,
                            customTimerLabel = "${coolMinsLeft}m"
                        )
                    }
                    return
                }
                // If AccessibilityService instance is null, track allowance via UsageStats every ~1s
                if (activeServiceInstance == null && isOnline && isDistraction) {
                    val deltaSec = if (lastServiceDoomscrollTickMs <= 0L) {
                        lastServiceDoomscrollTickMs = nowMs
                        1
                    } else if (nowMs - lastServiceDoomscrollTickMs >= 950L) {
                        val elapsed = (nowMs - lastServiceDoomscrollTickMs).coerceAtLeast(0L)
                        lastServiceDoomscrollTickMs = nowMs
                        ((elapsed + 300L) / 1000L).toInt().coerceIn(1, 5)
                    } else {
                        0
                    }
                    if (deltaSec > 0) {
                        val res = Doomscroll357Engine.tickAndPersist(
                            context = context,
                            foregroundPackage = currentPkg,
                            isYoutubeShortsVisible = false,
                            isOnlineConditionMet = true,
                            deltaSeconds = deltaSec,
                            nowMs = nowMs
                        )
                        if (res.action == Doomscroll357Action.SLAM_COOLDOWN_NOW ||
                            res.action == Doomscroll357Action.ENFORCE_ACTIVE_COOLDOWN
                        ) {
                            val coolMinsLeft = ((res.snapshot.remainingCooldownSeconds(nowMs) + 59) / 60).coerceAtLeast(1)
                            sendUserToHomeScreen(context)
                            lastInterceptTimestampMs = nowMs
                            interceptAndShowRealBlockShield(
                                context = context,
                                prefs = prefs,
                                pkg = currentPkg,
                                category = BlockWarningCategory.DOOMSCROLL_357_COOLDOWN,
                                customTimerLabel = "${coolMinsLeft}m"
                            )
                        }
                    }
                } else if (!isDistraction) {
                    lastServiceDoomscrollTickMs = 0L
                }
            }
        }

        fun detectForegroundPackageViaUsageStats(context: Context): String? {
            return detectForegroundPackageAndClassViaUsageStats(context)?.first
        }

        fun detectForegroundPackageAndClassViaUsageStats(context: Context): Pair<String, String?>? {
            return try {
                val end = System.currentTimeMillis()
                val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
                    ?: return null
                // Look back 15 minutes (not just 10s!) so apps opened earlier are still detected cleanly
                val begin = end - 15 * 60_000L
                val events = usm.queryEvents(begin, end)
                val event = UsageEvents.Event()

                // Track whether each package's MOST RECENT state is foreground (resumed) vs background (paused)
                data class PkgState(val isResumed: Boolean, val ts: Long, val cls: String?)
                val packageStateMap = mutableMapOf<String, PkgState>()

                while (events.hasNextEvent()) {
                    events.getNextEvent(event)
                    val ePkg = event.packageName ?: continue
                    val ts = event.timeStamp
                    val cls = event.className
                    when (event.eventType) {
                        UsageEvents.Event.ACTIVITY_RESUMED,
                        UsageEvents.Event.MOVE_TO_FOREGROUND -> {
                            val prev = packageStateMap[ePkg]
                            if (prev == null || ts >= prev.ts) {
                                packageStateMap[ePkg] = PkgState(true, ts, cls)
                            }
                        }
                        UsageEvents.Event.ACTIVITY_PAUSED,
                        UsageEvents.Event.MOVE_TO_BACKGROUND,
                        UsageEvents.Event.ACTIVITY_STOPPED -> {
                            val prev = packageStateMap[ePkg]
                            if (prev == null || ts >= prev.ts) {
                                packageStateMap[ePkg] = PkgState(false, ts, prev?.cls ?: cls)
                            }
                        }
                    }
                }

                // Pick the package that is STILL in the foreground (isResumed == true) with the latest timestamp
                val activeEntry = packageStateMap.entries
                    .filter { it.value.isResumed }
                    .maxByOrNull { it.value.ts }

                val latestPkg = activeEntry?.key
                lastKnownForegroundPkg = latestPkg
                lastUsageStatsQueryMs = end
                if (latestPkg != null) Pair(latestPkg, activeEntry.value.cls) else null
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
            pkg: String,
            category: BlockWarningCategory = BlockWarningCategory.STUDY_HOUR_APP_BLOCK,
            customTimerLabel: String? = null
        ) {
            val label = when (category) {
                BlockWarningCategory.ANTI_UNINSTALL_TAMPER -> "Coramin OS"
                BlockWarningCategory.WEBSITE_BLOCK -> pkg.removePrefix("Website:").trim().ifBlank { "Blocked Website" }
                else -> friendlyAppName(context, pkg)
            }
            val pkgTimer = if (category == BlockWarningCategory.STUDY_HOUR_APP_BLOCK) {
                getPackageRemainingLockLabel(prefs, pkg)
            } else {
                ""
            }
            val globalTimer = if (isMultiDayHardLockActive(prefs)) getRemainingHardLockLabel(prefs) else ""
            val timerDisplay = when {
                !customTimerLabel.isNullOrBlank() -> customTimerLabel
                pkgTimer.isNotBlank() -> pkgTimer.removePrefix("🔒 ").trim()
                globalTimer.isNotBlank() && globalTimer != "Not Locked" -> globalTimer
                category == BlockWarningCategory.ANTI_UNINSTALL_TAMPER -> "Anti-Uninstall Shield Active"
                else -> "Active Focus Lock"
            }

            incrementBlockedCounter(prefs, label)
            SoundEngine.triggerViolationSiren(1)
            sendUserToHomeScreen(context)

            Handler(Looper.getMainLooper()).post {
                if (isOverlayPermissionGranted(context)) {
                    showSystemOverlayBlockWindow(
                        appContext = context.applicationContext,
                        blockedAppLabel = label,
                        remainingTimerText = timerDisplay,
                        category = category
                    )
                } else {
                    val videoCfg = MotivationVideoManager.loadConfig(context.applicationContext)
                    val warning = BlockWarningPolicy.resolve(
                        category = category,
                        targetLabel = label,
                        remainingTimerText = timerDisplay,
                        customStudyMessage = videoCfg.warningMessage
                    )
                    if (videoCfg.voiceWarningEnabled) {
                        VoiceReminderEngine.speakContextWarningNow(
                            context.applicationContext,
                            warning.voiceSpeechText
                        )
                    }
                    showToastOnMain(context, warning.toastText)
                }
            }
        }

        private fun showSystemOverlayBlockWindow(
            appContext: Context,
            blockedAppLabel: String,
            remainingTimerText: String,
            category: BlockWarningCategory = BlockWarningCategory.STUDY_HOUR_APP_BLOCK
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

                val videoCfg = if (category != BlockWarningCategory.ANTI_UNINSTALL_TAMPER) {
                    MotivationVideoManager.consumeNextVideoForIntercept(appContext)
                } else {
                    MotivationVideoManager.loadConfig(appContext)
                }
                val warning = BlockWarningPolicy.resolve(
                    category = category,
                    targetLabel = blockedAppLabel,
                    remainingTimerText = remainingTimerText,
                    customStudyMessage = videoCfg.warningMessage
                )
                val accentColor = warning.accentHex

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
                        setStroke(dp(1), accentColor)
                    }
                    setPadding(dp(26), dp(30), dp(26), dp(28))
                }

                if (videoCfg.voiceWarningEnabled) {
                    VoiceReminderEngine.speakContextWarningNow(appContext, warning.voiceSpeechText)
                }

                val shieldEmblem = ImageView(appContext).apply {
                    setImageResource(R.drawable.img_anime_shield_guardian_1794710545722)
                    scaleType = ImageView.ScaleType.CENTER_CROP
                    clipToOutline = true
                    background = GradientDrawable().apply {
                        cornerRadius = dp(20).toFloat()
                        setColor(Color.parseColor("#1E293B"))
                        setStroke(dp(2), accentColor)
                    }
                    layoutParams = LinearLayout.LayoutParams(dp(92), dp(92)).apply {
                        bottomMargin = dp(12)
                    }
                }

                val badgeView = TextView(appContext).apply {
                    text = warning.badgeText
                    setTextColor(accentColor)
                    textSize = 11f
                    typeface = Typeface.MONOSPACE
                    gravity = Gravity.CENTER
                    letterSpacing = 0.08f
                    background = GradientDrawable().apply {
                        setColor(Color.parseColor("#0F1E33"))
                        cornerRadius = dp(50).toFloat()
                        setStroke(dp(1), accentColor)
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
                    text = warning.titleText
                    setTextColor(Color.parseColor("#F8FAFC"))
                    textSize = 22f
                    typeface = Typeface.DEFAULT_BOLD
                    gravity = Gravity.CENTER
                    setPadding(0, dp(2), 0, dp(14))
                }

                // Prominent Glassmorphic Timer Box
                val timerBox = TextView(appContext).apply {
                    text = warning.timerDisplayText
                    setTextColor(accentColor)
                    textSize = 16.5f
                    typeface = Typeface.MONOSPACE
                    gravity = Gravity.CENTER
                    background = GradientDrawable().apply {
                        setColor(Color.parseColor("#070A10"))
                        cornerRadius = dp(16).toFloat()
                        setStroke(dp(1), accentColor)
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
                    text = warning.bodyMessage
                    setTextColor(Color.parseColor("#CBD5E1"))
                    textSize = 14.5f
                    gravity = Gravity.CENTER
                    setPadding(dp(4), 0, dp(4), dp(18))
                }

                card.addView(shieldEmblem)
                card.addView(badgeView)
                card.addView(titleView)
                card.addView(timerBox)
                card.addView(bodyView)

                // Display the rotating Study Motivation Video playlist across distraction blocks (not on Anti-Uninstall security screens!)
                val localPath = videoCfg.localFilePath
                if (category != BlockWarningCategory.ANTI_UNINSTALL_TAMPER &&
                    videoCfg.enabled &&
                    videoCfg.hasCustomVideoFile &&
                    !localPath.isNullOrBlank()
                ) {
                    val videoFile = File(localPath)
                    if (videoFile.exists()) {
                        if (videoCfg.playlist.size > 1) {
                            val activePos = (videoCfg.playlist.indexOfFirst { it.localFilePath == localPath } + 1)
                                .coerceAtLeast(1)
                            val rotTag = if (videoCfg.rotationMode == com.example.video.MotivationRotationMode.HOURLY) {
                                "Hourly Rotation"
                            } else {
                                "Next clip on next entry"
                            }
                            val playlistBadge = TextView(appContext).apply {
                                text = "🎬 Clip #$activePos/${videoCfg.playlist.size} • $rotTag"
                                setTextColor(Color.parseColor("#38BDF8"))
                                textSize = 11f
                                typeface = Typeface.MONOSPACE
                                gravity = Gravity.CENTER
                                setPadding(dp(8), dp(2), dp(8), dp(6))
                            }
                            card.addView(playlistBadge)
                        }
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
                    text = warning.returnButtonText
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
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                    PixelFormat.TRANSLUCENT
                )

                wm.addView(root, params)
                activeOverlayView = root
                activeOverlayCategory = category
            } catch (_: Throwable) {
            }
        }

        fun dismissSystemOverlayIfNotProtected(
            context: Context,
            protectedCategories: Set<BlockWarningCategory>
        ) {
            val currentCat = activeOverlayCategory
            if (currentCat != null && currentCat in protectedCategories) {
                return
            }
            dismissSystemOverlayWindow(context)
        }

        fun dismissSystemOverlayWindow(context: Context) {
            val view = activeOverlayView ?: return
            activeOverlayView = null
            activeOverlayCategory = null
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

        /**
         * Returns true ONLY when the Accessibility Service is genuinely bound and running in the OS.
         * If ColorOS/Android shows "Not working. Tap for info." (where Settings.Secure still lists the package
         * in ENABLED_ACCESSIBILITY_SERVICES, but the OS is not actually running or binding the service),
         * this returns FALSE so the user and fallback engine know immediately!
         */
        fun isAccessibilityServiceEnabled(context: Context): Boolean {
            if (activeServiceInstance != null) return true
            return try {
                val am = context.getSystemService(Context.ACCESSIBILITY_SERVICE) as? AccessibilityManager
                val enabledServices = am?.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
                val pkg = context.packageName
                enabledServices?.any { info ->
                    info.resolveInfo?.serviceInfo?.packageName == pkg
                } == true
            } catch (_: Throwable) {
                false
            }
        }

        /**
         * Detects the Android / Realme ColorOS "Not working. Tap for info." zombie state:
         * The toggle in Settings.Secure is still ON (`ENABLED_ACCESSIBILITY_SERVICES` contains our package),
         * but the OS killed or unbound the service after an APK update (`activeServiceInstance == null` and not in running list).
         */
        fun isAccessibilityServiceMalfunctioning(context: Context): Boolean {
            if (activeServiceInstance != null) return false
            return try {
                val pkg = context.packageName
                val inSecureSetting = Settings.Secure.getString(
                    context.contentResolver,
                    Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
                )?.contains(pkg) == true
                inSecureSetting && !isAccessibilityServiceEnabled(context)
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

            // Strict WifiManager fallback: ONLY count as connected when supplicantState == COMPLETED and valid IPv4 is assigned.
            // NEVER treat stale dhcpInfo.gateway as an active Wi-Fi connection!
            runCatching {
                val wm = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? android.net.wifi.WifiManager
                if (wm != null && wm.isWifiEnabled) {
                    val info = wm.connectionInfo
                    val isStrictlyConnected = info != null &&
                        info.supplicantState == android.net.wifi.SupplicantState.COMPLETED &&
                        info.ipAddress != 0
                    if (isStrictlyConnected) {
                        isWifi = true
                        val dhcpGw = intToIpv4String(wm.dhcpInfo?.gateway ?: 0)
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
