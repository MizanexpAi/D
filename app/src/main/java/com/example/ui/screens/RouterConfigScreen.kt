package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Router
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.example.data.CycleMode
import com.example.data.LockPhase
import com.example.data.SystemConfigState
import com.example.scripts.HardBlockScriptGenerator
import com.example.service.CoraminFocusAccessibilityService
import com.example.service.InstalledAppItem
import com.example.ui.components.CycleEngineSettingsModule
import com.example.ui.theme.BorderHairline
import com.example.ui.theme.BunkerSurface
import com.example.ui.theme.ElevatedBunker
import com.example.ui.theme.FreeCyan
import com.example.ui.theme.FreeGreen
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LockdownRed
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.RoyalViolet
import com.example.ui.theme.SteelSlate
import com.example.ui.theme.TerminalWhite
import com.example.ui.theme.WarningAmber
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun RouterConfigScreen(
    config: SystemConfigState,
    lockPhase: LockPhase,
    phaseRemainingSeconds: Int,
    sessionElapsedSeconds: Int,
    onSelectCycleMode: (CycleMode) -> Unit,
    onUpdateCycleParameters: (Int, Int, Int, Int, Boolean) -> Unit,
    onResetContinuousSession: () -> Unit,
    onTrigger3MinFreeBreakNow: () -> Unit,
    onSlam57mLockNow: () -> Unit,
    onSaveConfig: (
        startHour: Int,
        startMin: Int,
        endHour: Int,
        endMin: Int,
        routerSsid: String,
        routerIp: String,
        isRouterConnected: Boolean,
        cycleMode: CycleMode,
        blacklistedApps: String,
        blacklistedSites: String
    ) -> Unit
) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("coramin_os_prefs", Context.MODE_PRIVATE) }

    var startHour by remember(config.studyStartHour) { mutableStateOf(config.studyStartHour.toString()) }
    var startMin by remember(config.studyStartMinute) { mutableStateOf(config.studyStartMinute.toString()) }
    var endHour by remember(config.studyEndHour) { mutableStateOf(config.studyEndHour.toString()) }
    var endMin by remember(config.studyEndMinute) { mutableStateOf(config.studyEndMinute.toString()) }
    var routerSsid by remember(config.homeRouterSsid) { mutableStateOf(config.homeRouterSsid) }
    var routerIp by remember(config.homeRouterIp) { mutableStateOf(config.homeRouterIp) }
    var isRouterConnected by remember(config.isHomeRouterConnected) { mutableStateOf(config.isHomeRouterConnected) }
    var blacklistedApps by remember(config.blacklistedAppsCsv) { mutableStateOf(config.blacklistedAppsCsv) }
    var blacklistedSites by remember(config.blacklistedSitesCsv) { mutableStateOf(config.blacklistedSitesCsv) }

    // Persisted AppBlock / Stay Focused Strict Mode & App Blocker States
    var strictPinLockActive by remember {
        mutableStateOf(prefs.getBoolean(CoraminFocusAccessibilityService.KEY_STRICT_MODE, true))
    }
    var blockYoutubeFullApp by remember {
        mutableStateOf(prefs.getBoolean(CoraminFocusAccessibilityService.KEY_BLOCK_YOUTUBE_FULL_APP, true))
    }
    var blockYoutubeShorts by remember {
        mutableStateOf(prefs.getBoolean(CoraminFocusAccessibilityService.KEY_BLOCK_YOUTUBE_SHORTS, true))
    }
    var blockInstagramReels by remember {
        mutableStateOf(prefs.getBoolean(CoraminFocusAccessibilityService.KEY_BLOCK_INSTAGRAM_REELS, true))
    }
    var blockTikTokFeed by remember {
        mutableStateOf(prefs.getBoolean(CoraminFocusAccessibilityService.KEY_BLOCK_TIKTOK, true))
    }
    var blockFacebookWatch by remember {
        mutableStateOf(prefs.getBoolean(CoraminFocusAccessibilityService.KEY_BLOCK_FACEBOOK, true))
    }
    var blockRedditSocial by remember {
        mutableStateOf(prefs.getBoolean(CoraminFocusAccessibilityService.KEY_BLOCK_REDDIT_SOCIAL, true))
    }
    var morningScheduleEnabled by remember {
        mutableStateOf(prefs.getBoolean(CoraminFocusAccessibilityService.KEY_SCHEDULE_MORNING, true))
    }
    var afternoonScheduleEnabled by remember {
        mutableStateOf(prefs.getBoolean(CoraminFocusAccessibilityService.KEY_SCHEDULE_AFTERNOON, true))
    }
    var nightScheduleEnabled by remember {
        mutableStateOf(prefs.getBoolean(CoraminFocusAccessibilityService.KEY_SCHEDULE_NIGHT, true))
    }
    var totalBlockedIntercepts by remember {
        mutableIntStateOf(prefs.getInt(CoraminFocusAccessibilityService.KEY_TOTAL_BLOCKED_INTERCEPTS, 0))
    }

    var isUsageAccessGranted by remember {
        mutableStateOf(CoraminFocusAccessibilityService.isUsageStatsPermissionGranted(context))
    }
    var isOverlayGranted by remember {
        mutableStateOf(CoraminFocusAccessibilityService.isOverlayPermissionGranted(context))
    }
    var isOsAccessibilityEnabled by remember {
        mutableStateOf(CoraminFocusAccessibilityService.isAccessibilityServiceEnabled(context))
    }

    val isBlockerPermissionReady = isUsageAccessGranted || isOsAccessibilityEnabled

    // Real Installed Apps from User's Phone (loaded via PackageManager + UsageStatsManager)
    var installedApps by remember { mutableStateOf<List<InstalledAppItem>>(emptyList()) }
    var totalPhoneScreenTimeMins by remember { mutableIntStateOf(0) }
    var appSearchQuery by remember { mutableStateOf("") }
    var selectedAppFilterTab by remember { mutableIntStateOf(0) } // 0 = All, 1 = Blocked, 2 = Used Today
    var installedAppsRefreshTick by remember { mutableIntStateOf(0) }
    var showAllInstalledApps by remember { mutableStateOf(false) }

    LaunchedEffect(
        installedAppsRefreshTick,
        blockYoutubeFullApp,
        blockInstagramReels,
        blockTikTokFeed,
        blockFacebookWatch,
        blockRedditSocial,
        isUsageAccessGranted
    ) {
        val loadedApps = withContext(Dispatchers.IO) {
            CoraminFocusAccessibilityService.loadInstalledUserApps(context)
        }
        val todayScreenMins = withContext(Dispatchers.IO) {
            CoraminFocusAccessibilityService.getTodayTotalPhoneScreenTimeMinutes(context)
        }
        installedApps = loadedApps
        totalPhoneScreenTimeMins = todayScreenMins
    }

    // Anti-Cheat Strict Mode Challenge Dialog State
    var pendingProtectedAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    var challengeMathInput by remember { mutableStateOf("") }
    var challengePhraseInput by remember { mutableStateOf("") }

    // Keep advanced Wi-Fi / Router section collapsed by default so screen is 100% clean
    var showAdvancedRouterSection by remember { mutableStateOf(false) }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                isUsageAccessGranted = CoraminFocusAccessibilityService.isUsageStatsPermissionGranted(context)
                isOverlayGranted = CoraminFocusAccessibilityService.isOverlayPermissionGranted(context)
                isOsAccessibilityEnabled = CoraminFocusAccessibilityService.isAccessibilityServiceEnabled(context)
                totalBlockedIntercepts = prefs.getInt(CoraminFocusAccessibilityService.KEY_TOTAL_BLOCKED_INTERCEPTS, 0)
                installedAppsRefreshTick++
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val guardWithStrictMode: (() -> Unit) -> Unit = { action ->
        if (strictPinLockActive && lockPhase == LockPhase.HARD_LOCK_57M) {
            challengeMathInput = ""
            challengePhraseInput = ""
            pendingProtectedAction = action
        } else {
            action()
        }
    }

    var selectedScriptTab by remember { mutableIntStateOf(0) }
    var showExportCodePreview by remember { mutableStateOf(false) }

    val scriptTabs = listOf(
        "Router Firewall",
        "MacroDroid JSON",
        "Tasker XML"
    )

    val livePreviewConfig = config.copy(
        studyStartHour = startHour.toIntOrNull()?.coerceIn(0, 23) ?: config.studyStartHour,
        studyStartMinute = startMin.toIntOrNull()?.coerceIn(0, 59) ?: config.studyStartMinute,
        studyEndHour = endHour.toIntOrNull()?.coerceIn(0, 23) ?: config.studyEndHour,
        studyEndMinute = endMin.toIntOrNull()?.coerceIn(0, 59) ?: config.studyEndMinute,
        homeRouterSsid = routerSsid,
        homeRouterIp = routerIp,
        isHomeRouterConnected = isRouterConnected,
        blacklistedAppsCsv = blacklistedApps,
        blacklistedSitesCsv = blacklistedSites
    )

    val generatedScript = when (selectedScriptTab) {
        0 -> HardBlockScriptGenerator.generateRouterFirewallScript(livePreviewConfig)
        1 -> HardBlockScriptGenerator.generateMacroDroidBlueprint(livePreviewConfig)
        else -> HardBlockScriptGenerator.generateTaskerXmlProfile(livePreviewConfig)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag("router_config_screen"),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. REAL OS BLOCKER PERMISSION SETUP CARD (Works on Android 13/14/15 Sideloaded APKs!)
        Surface(
            color = BunkerSurface,
            shape = RoundedCornerShape(22.dp),
            shadowElevation = 4.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        1.5.dp,
                        if (isBlockerPermissionReady && isOverlayGranted) FreeGreen.copy(alpha = 0.6f)
                        else WarningAmber.copy(alpha = 0.7f),
                        RoundedCornerShape(22.dp)
                    )
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (isBlockerPermissionReady) FreeGreen.copy(alpha = 0.18f)
                                    else WarningAmber.copy(alpha = 0.2f)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isBlockerPermissionReady) Icons.Default.CheckCircle else Icons.Default.Security,
                                contentDescription = null,
                                tint = if (isBlockerPermissionReady) FreeGreen else WarningAmber,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isBlockerPermissionReady && isOverlayGranted) {
                                    "OS App Blocker Shield: ACTIVE ✅"
                                } else {
                                    "⚠️ Turn ON App Blocker Permissions"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                color = if (isBlockerPermissionReady && isOverlayGranted) FreeGreen else WarningAmber,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (isBlockerPermissionReady) {
                                    "Blocked $totalBlockedIntercepts attempts • Today's Phone Usage: ${totalPhoneScreenTimeMins / 60}h ${totalPhoneScreenTimeMins % 60}m"
                                } else {
                                    "YouTube ও TikTok রিয়েল-টাইমে ব্লক করতে নিচের ২টি পারমিশন Allow করুন"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = TerminalWhite
                            )
                        }
                    }
                }

                // Step 1: Usage Access Permission (Never blocked by Android 13/14 Restricted Setting!)
                PermissionStepRow(
                    stepTitle = "1. Usage Access (অ্যাপ ডিটেক্টর ও ইউসেজ ট্র্যাকার)",
                    stepSubtitle = if (isUsageAccessGranted) {
                        "Granted ✅ — Real-time app detection & screen time tracking active"
                    } else {
                        "Tap 'Allow' → Coramin OS সিলেক্ট করে Usage Access অন করুন"
                    },
                    isGranted = isUsageAccessGranted,
                    buttonText = if (isUsageAccessGranted) "Done" else "Allow",
                    onClick = { CoraminFocusAccessibilityService.openUsageAccessSettings(context) }
                )

                // Step 2: Display Over Other Apps Permission (Draws instant Full-Screen Block Shield over YouTube)
                PermissionStepRow(
                    stepTitle = "2. Display Over Apps (ফুল-স্ক্রিন ব্লক শিল্ড)",
                    stepSubtitle = if (isOverlayGranted) {
                        "Granted ✅ — Instant 0ms full-screen block shield over blocked apps"
                    } else {
                        "Tap 'Allow' → Coramin OS সিলেক্ট করে Display over other apps অন করুন"
                    },
                    isGranted = isOverlayGranted,
                    buttonText = if (isOverlayGranted) "Done" else "Allow",
                    onClick = { CoraminFocusAccessibilityService.openOverlaySettings(context) }
                )

                // Step 3: Accessibility Service (For surgical Shorts & Reels detection inside apps)
                PermissionStepRow(
                    stepTitle = "3. Shorts & Reels Detector (Accessibility)",
                    stepSubtitle = if (isOsAccessibilityEnabled) {
                        "Granted ✅ — Surgically detects YouTube Shorts & Instagram Reels"
                    } else {
                        "Optional: Installed Apps → Coramin OS → Turn ON"
                    },
                    isGranted = isOsAccessibilityEnabled,
                    buttonText = if (isOsAccessibilityEnabled) "Done" else "Enable",
                    onClick = { CoraminFocusAccessibilityService.openAccessibilitySettings(context) }
                )
            }
        }

        // 2. QUICK SHORT-VIDEO & SOCIAL BLOCKER + STRICT MODE CARD
        Surface(
            color = BunkerSurface,
            shape = RoundedCornerShape(22.dp),
            shadowElevation = 4.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, BorderHairline, RoundedCornerShape(22.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(LockdownRed.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Shield,
                                contentDescription = null,
                                tint = LockdownRed,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Quick App & Short-Video Blocker",
                                style = MaterialTheme.typography.titleMedium,
                                color = TerminalWhite,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Instant block switches for YouTube, Shorts, Reels, TikTok & Facebook",
                                style = MaterialTheme.typography.bodySmall,
                                color = SteelSlate
                            )
                        }
                    }

                    Surface(
                        color = if (strictPinLockActive) LockdownRed.copy(alpha = 0.18f) else ElevatedBunker,
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            text = if (strictPinLockActive) "STRICT ON" else "NORMAL",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (strictPinLockActive) LockdownRed else SteelSlate,
                            fontWeight = FontWeight.ExtraBold,
                            softWrap = false,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }

                // Strict Mode Lock Row
                FullWidthBlockerToggleRow(
                    title = "Hardcore Strict Mode (Anti-Cheat Lock)",
                    subtitle = "Locks notification Pause button & requires math/phrase check to unlock early",
                    enabled = strictPinLockActive,
                    isPermissionReady = true,
                    activeColor = WarningAmber,
                    onToggle = { wantEnabled ->
                        if (!wantEnabled) {
                            guardWithStrictMode {
                                strictPinLockActive = false
                                prefs.edit().putBoolean(CoraminFocusAccessibilityService.KEY_STRICT_MODE, false).apply()
                            }
                        } else {
                            strictPinLockActive = true
                            prefs.edit().putBoolean(CoraminFocusAccessibilityService.KEY_STRICT_MODE, true).apply()
                        }
                    }
                )

                // 1. Block Full YouTube App
                FullWidthBlockerToggleRow(
                    title = "YouTube (Block Entire App)",
                    subtitle = "Blocks opening YouTube completely with an instant full-screen shield",
                    enabled = blockYoutubeFullApp,
                    isPermissionReady = isBlockerPermissionReady,
                    onToggle = { wantOn ->
                        if (!wantOn) {
                            guardWithStrictMode {
                                blockYoutubeFullApp = false
                                prefs.edit().putBoolean(CoraminFocusAccessibilityService.KEY_BLOCK_YOUTUBE_FULL_APP, false).apply()
                                installedAppsRefreshTick++
                            }
                        } else {
                            blockYoutubeFullApp = true
                            prefs.edit().putBoolean(CoraminFocusAccessibilityService.KEY_BLOCK_YOUTUBE_FULL_APP, true).apply()
                            installedAppsRefreshTick++
                            if (!isBlockerPermissionReady) {
                                CoraminFocusAccessibilityService.openUsageAccessSettings(context)
                            }
                        }
                    }
                )

                // 2. Block YouTube Shorts Only
                FullWidthBlockerToggleRow(
                    title = "YouTube Shorts (Shorts Feed Blocker)",
                    subtitle = "Blocks YouTube Shorts scrolling when full YouTube app is allowed",
                    enabled = blockYoutubeShorts,
                    isPermissionReady = isBlockerPermissionReady,
                    onToggle = { wantOn ->
                        if (!wantOn) {
                            guardWithStrictMode {
                                blockYoutubeShorts = false
                                prefs.edit().putBoolean(CoraminFocusAccessibilityService.KEY_BLOCK_YOUTUBE_SHORTS, false).apply()
                            }
                        } else {
                            blockYoutubeShorts = true
                            prefs.edit().putBoolean(CoraminFocusAccessibilityService.KEY_BLOCK_YOUTUBE_SHORTS, true).apply()
                        }
                    }
                )

                // 3. Block Instagram & Reels
                FullWidthBlockerToggleRow(
                    title = "Instagram & Reels",
                    subtitle = "Blocks Instagram app and Reels scrolling",
                    enabled = blockInstagramReels,
                    isPermissionReady = isBlockerPermissionReady,
                    onToggle = { wantOn ->
                        if (!wantOn) {
                            guardWithStrictMode {
                                blockInstagramReels = false
                                prefs.edit().putBoolean(CoraminFocusAccessibilityService.KEY_BLOCK_INSTAGRAM_REELS, false).apply()
                                installedAppsRefreshTick++
                            }
                        } else {
                            blockInstagramReels = true
                            prefs.edit().putBoolean(CoraminFocusAccessibilityService.KEY_BLOCK_INSTAGRAM_REELS, true).apply()
                            installedAppsRefreshTick++
                        }
                    }
                )

                // 4. Block TikTok
                FullWidthBlockerToggleRow(
                    title = "TikTok (Full App & Feed)",
                    subtitle = "Blocks TikTok completely during focus",
                    enabled = blockTikTokFeed,
                    isPermissionReady = isBlockerPermissionReady,
                    onToggle = { wantOn ->
                        if (!wantOn) {
                            guardWithStrictMode {
                                blockTikTokFeed = false
                                prefs.edit().putBoolean(CoraminFocusAccessibilityService.KEY_BLOCK_TIKTOK, false).apply()
                                installedAppsRefreshTick++
                            }
                        } else {
                            blockTikTokFeed = true
                            prefs.edit().putBoolean(CoraminFocusAccessibilityService.KEY_BLOCK_TIKTOK, true).apply()
                            installedAppsRefreshTick++
                        }
                    }
                )

                // 5. Block Facebook & Watch
                FullWidthBlockerToggleRow(
                    title = "Facebook & Messenger Watch",
                    subtitle = "Blocks Facebook feed, Reels, and Watch videos",
                    enabled = blockFacebookWatch,
                    isPermissionReady = isBlockerPermissionReady,
                    onToggle = { wantOn ->
                        if (!wantOn) {
                            guardWithStrictMode {
                                blockFacebookWatch = false
                                prefs.edit().putBoolean(CoraminFocusAccessibilityService.KEY_BLOCK_FACEBOOK, false).apply()
                                installedAppsRefreshTick++
                            }
                        } else {
                            blockFacebookWatch = true
                            prefs.edit().putBoolean(CoraminFocusAccessibilityService.KEY_BLOCK_FACEBOOK, true).apply()
                            installedAppsRefreshTick++
                        }
                    }
                )

                // 6. Block Reddit, X (Twitter) & Snapchat
                FullWidthBlockerToggleRow(
                    title = "Reddit, X (Twitter) & Snapchat",
                    subtitle = "Blocks social feeds and messaging distractions",
                    enabled = blockRedditSocial,
                    isPermissionReady = isBlockerPermissionReady,
                    onToggle = { wantOn ->
                        if (!wantOn) {
                            guardWithStrictMode {
                                blockRedditSocial = false
                                prefs.edit().putBoolean(CoraminFocusAccessibilityService.KEY_BLOCK_REDDIT_SOCIAL, false).apply()
                                installedAppsRefreshTick++
                            }
                        } else {
                            blockRedditSocial = true
                            prefs.edit().putBoolean(CoraminFocusAccessibilityService.KEY_BLOCK_REDDIT_SOCIAL, true).apply()
                            installedAppsRefreshTick++
                        }
                    }
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = "Recurring Study Block Schedules",
                    style = MaterialTheme.typography.titleSmall,
                    color = FreeCyan,
                    fontWeight = FontWeight.Bold
                )

                SchedulePresetRow(
                    title = "Morning Deep Study",
                    timeWindow = "06:00 AM – 08:00 AM • Every Day",
                    enabled = morningScheduleEnabled,
                    onToggle = { wantOn ->
                        if (!wantOn) {
                            guardWithStrictMode {
                                morningScheduleEnabled = false
                                prefs.edit().putBoolean(CoraminFocusAccessibilityService.KEY_SCHEDULE_MORNING, false).apply()
                            }
                        } else {
                            morningScheduleEnabled = true
                            prefs.edit().putBoolean(CoraminFocusAccessibilityService.KEY_SCHEDULE_MORNING, true).apply()
                        }
                    }
                )

                SchedulePresetRow(
                    title = "Afternoon Focus Block",
                    timeWindow = "02:00 PM – 05:00 PM • Every Day",
                    enabled = afternoonScheduleEnabled,
                    onToggle = { wantOn ->
                        if (!wantOn) {
                            guardWithStrictMode {
                                afternoonScheduleEnabled = false
                                prefs.edit().putBoolean(CoraminFocusAccessibilityService.KEY_SCHEDULE_AFTERNOON, false).apply()
                            }
                        } else {
                            afternoonScheduleEnabled = true
                            prefs.edit().putBoolean(CoraminFocusAccessibilityService.KEY_SCHEDULE_AFTERNOON, true).apply()
                        }
                    }
                )

                SchedulePresetRow(
                    title = "Night Revision Lock",
                    timeWindow = "08:00 PM – 11:00 PM • Every Day",
                    enabled = nightScheduleEnabled,
                    onToggle = { wantOn ->
                        if (!wantOn) {
                            guardWithStrictMode {
                                nightScheduleEnabled = false
                                prefs.edit().putBoolean(CoraminFocusAccessibilityService.KEY_SCHEDULE_NIGHT, false).apply()
                            }
                        } else {
                            nightScheduleEnabled = true
                            prefs.edit().putBoolean(CoraminFocusAccessibilityService.KEY_SCHEDULE_NIGHT, true).apply()
                        }
                    }
                )
            }
        }

        // 2B. REAL INSTALLED APPS ON YOUR PHONE (AppBlock / Stay Focused / Regain Picker)
        Surface(
            color = BunkerSurface,
            shape = RoundedCornerShape(22.dp),
            shadowElevation = 4.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, FreeCyan.copy(alpha = 0.35f), RoundedCornerShape(22.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(FreeCyan.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Apps,
                                contentDescription = null,
                                tint = FreeCyan,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Installed Apps on Your Phone (${installedApps.size})",
                                style = MaterialTheme.typography.titleMedium,
                                color = TerminalWhite,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Real apps detected on your device • Block any app with 1 tap",
                                style = MaterialTheme.typography.bodySmall,
                                color = SteelSlate
                            )
                        }
                    }

                    IconButton(
                        onClick = { installedAppsRefreshTick++ },
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(ElevatedBunker)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Refresh Installed Apps",
                            tint = FreeCyan,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                OutlinedTextField(
                    value = appSearchQuery,
                    onValueChange = { appSearchQuery = it },
                    placeholder = { Text("Search installed apps (e.g., Chrome, Free Fire, WhatsApp)...") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = null,
                            tint = FreeCyan
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_search_installed_apps")
                )

                val filterLabels = listOf(
                    "All Apps (${installedApps.size})",
                    "Blocked (${installedApps.count { it.isBlocked }})",
                    "Used Today (${installedApps.count { it.usageMinutesToday > 0 }})"
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    filterLabels.forEachIndexed { idx, label ->
                        val selected = selectedAppFilterTab == idx
                        Surface(
                            color = if (selected) FreeCyan else ElevatedBunker,
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(50))
                                .clickable { selectedAppFilterTab = idx }
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp)
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) ObsidianBlack else TerminalWhite,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                val filteredApps = remember(installedApps, appSearchQuery, selectedAppFilterTab) {
                    installedApps.filter { app ->
                        val matchesQuery = appSearchQuery.isBlank() ||
                            app.appName.contains(appSearchQuery, ignoreCase = true) ||
                            app.packageName.contains(appSearchQuery, ignoreCase = true)
                        val matchesTab = when (selectedAppFilterTab) {
                            1 -> app.isBlocked
                            2 -> app.usageMinutesToday > 0
                            else -> true
                        }
                        matchesQuery && matchesTab
                    }
                }

                val visibleApps = if (showAllInstalledApps || appSearchQuery.isNotBlank()) {
                    filteredApps
                } else {
                    filteredApps.take(12)
                }

                if (visibleApps.isEmpty()) {
                    Surface(
                        color = ObsidianBlack.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "No matching apps found.",
                            style = MaterialTheme.typography.bodySmall,
                            color = SteelSlate,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        visibleApps.forEach { appItem ->
                            InstalledAppBlockerRow(
                                app = appItem,
                                onToggleBlock = { wantBlocked ->
                                    val applyToggle = {
                                        CoraminFocusAccessibilityService.setPackageBlocked(
                                            context = context,
                                            packageName = appItem.packageName,
                                            blocked = wantBlocked
                                        )
                                        // Keep top quick toggles in sync if it's one of the main apps
                                        when (appItem.packageName) {
                                            "com.google.android.youtube" -> blockYoutubeFullApp = wantBlocked
                                            "com.instagram.android" -> blockInstagramReels = wantBlocked
                                            "com.zhiliaoapp.musically", "com.ss.android.ugc.trill" -> blockTikTokFeed = wantBlocked
                                            "com.facebook.katana", "com.facebook.lite" -> blockFacebookWatch = wantBlocked
                                        }
                                        installedAppsRefreshTick++
                                    }
                                    if (!wantBlocked) {
                                        guardWithStrictMode { applyToggle() }
                                    } else {
                                        applyToggle()
                                    }
                                }
                            )
                        }
                    }

                    if (filteredApps.size > 12 && appSearchQuery.isBlank()) {
                        TextButton(
                            onClick = { showAllInstalledApps = !showAllInstalledApps },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = if (showAllInstalledApps) {
                                    "Show Fewer Apps"
                                } else {
                                    "Show All ${filteredApps.size} Installed Apps"
                                },
                                color = FreeCyan,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // 3. 57/3 Cycle Schedule Settings Card
        CycleEngineSettingsModule(
            config = config,
            lockPhase = lockPhase,
            phaseRemainingSeconds = phaseRemainingSeconds,
            sessionElapsedSeconds = sessionElapsedSeconds,
            onSelectCycleMode = onSelectCycleMode,
            onUpdateCycleParameters = onUpdateCycleParameters,
            onResetContinuousSession = onResetContinuousSession,
            onTrigger3MinFreeBreakNow = {
                guardWithStrictMode { onTrigger3MinFreeBreakNow() }
            },
            onSlam57mLockNow = onSlam57mLockNow
        )

        // 4. Study Hours, Wi-Fi & Custom Rules Card (Collapsed by default for clean UI)
        Surface(
            color = BunkerSurface,
            shape = RoundedCornerShape(22.dp),
            shadowElevation = 4.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, BorderHairline.copy(alpha = 0.7f), RoundedCornerShape(22.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showAdvancedRouterSection = !showAdvancedRouterSection },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(RoyalViolet.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Router,
                                contentDescription = null,
                                tint = FreeCyan,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Advanced Study Hours & Wi-Fi Trigger",
                                style = MaterialTheme.typography.titleMedium,
                                color = TerminalWhite,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Active window: ${config.studyStartHour}:00 – ${config.studyEndHour}:${String.format("%02d", config.studyEndMinute)} (Tap to edit)",
                                style = MaterialTheme.typography.bodySmall,
                                color = SteelSlate
                            )
                        }
                    }
                    Icon(
                        imageVector = if (showAdvancedRouterSection) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = "Toggle Advanced Settings",
                        tint = FreeCyan
                    )
                }

                AnimatedVisibility(visible = showAdvancedRouterSection) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = startHour,
                                onValueChange = { startHour = it.filter { ch -> ch.isDigit() }.take(2) },
                                label = { Text("Start Hr") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = startMin,
                                onValueChange = { startMin = it.filter { ch -> ch.isDigit() }.take(2) },
                                label = { Text("Start Min") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = endHour,
                                onValueChange = { endHour = it.filter { ch -> ch.isDigit() }.take(2) },
                                label = { Text("End Hr") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = endMin,
                                onValueChange = { endMin = it.filter { ch -> ch.isDigit() }.take(2) },
                                label = { Text("End Min") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = routerSsid,
                                onValueChange = { routerSsid = it },
                                label = { Text("Home Wi-Fi Name (SSID)") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("input_router_ssid")
                            )
                            OutlinedTextField(
                                value = routerIp,
                                onValueChange = { routerIp = it },
                                label = { Text("Router IP") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("input_router_ip")
                            )
                        }

                        Surface(
                            color = ElevatedBunker.copy(alpha = 0.65f),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Connected to Home Study Wi-Fi",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (isRouterConnected) FreeGreen else TerminalWhite,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "Activates your 57/3 focus timer automatically during study hours",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SteelSlate
                                    )
                                }
                                Switch(
                                    checked = isRouterConnected,
                                    onCheckedChange = { isRouterConnected = it },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = ObsidianBlack,
                                        checkedTrackColor = FreeGreen
                                    ),
                                    modifier = Modifier.testTag("switch_router_connected")
                                )
                            }
                        }

                        OutlinedTextField(
                            value = blacklistedApps,
                            onValueChange = { blacklistedApps = it },
                            label = { Text("Custom Blocked Package Names (Optional)") },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("input_blacklisted_apps")
                        )

                        OutlinedTextField(
                            value = blacklistedSites,
                            onValueChange = { blacklistedSites = it },
                            label = { Text("Blocked Websites During Focus") },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("input_blacklisted_sites")
                        )

                        Button(
                            onClick = {
                                onSaveConfig(
                                    startHour.toIntOrNull() ?: 6,
                                    startMin.toIntOrNull() ?: 0,
                                    endHour.toIntOrNull() ?: 23,
                                    endMin.toIntOrNull() ?: 59,
                                    routerSsid,
                                    routerIp,
                                    isRouterConnected,
                                    config.cycleMode,
                                    blacklistedApps,
                                    blacklistedSites
                                )
                                Toast.makeText(
                                    context,
                                    "Study & Wi-Fi settings saved",
                                    Toast.LENGTH_SHORT
                                ).show()
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = FreeCyan,
                                contentColor = ObsidianBlack
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("btn_save_router_config")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Save,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Save Study Settings",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                softWrap = false,
                                maxLines = 1
                            )
                        }

                        // Optional Script Export inside Advanced Section
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Terminal,
                                    contentDescription = null,
                                    tint = FreeCyan,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Router / MacroDroid Script Export",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = SteelSlate
                                )
                            }
                            Text(
                                text = if (showExportCodePreview) "Hide Script" else "View Script",
                                style = MaterialTheme.typography.labelSmall,
                                color = FreeCyan,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.clickable { showExportCodePreview = !showExportCodePreview }
                            )
                        }

                        if (showExportCodePreview) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                scriptTabs.forEachIndexed { idx, tabTitle ->
                                    val active = selectedScriptTab == idx
                                    Surface(
                                        color = if (active) FreeCyan else ElevatedBunker,
                                        shape = RoundedCornerShape(50),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .clickable { selectedScriptTab = idx }
                                            .testTag("script_tab_$idx")
                                    ) {
                                        Text(
                                            text = tabTitle,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (active) ObsidianBlack else TerminalWhite,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                            Surface(
                                color = ObsidianBlack.copy(alpha = 0.7f),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("generated_script_box")
                            ) {
                                Text(
                                    text = generatedScript.take(1200),
                                    fontFamily = JetBrainsMonoFontFamily,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SteelSlate,
                                    modifier = Modifier
                                        .padding(12.dp)
                                        .horizontalScroll(rememberScrollState())
                                )
                            }
                            Button(
                                onClick = {
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                    clipboard?.setPrimaryClip(
                                        ClipData.newPlainText("Coramin_HardBlock_Script", generatedScript)
                                    )
                                    Toast.makeText(
                                        context,
                                        "${scriptTabs[selectedScriptTab]} copied to clipboard",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ElevatedBunker,
                                    contentColor = FreeCyan
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("btn_copy_generated_script")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ContentCopy,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Copy ${scriptTabs[selectedScriptTab]} Script",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        } else {
                            Box(modifier = Modifier.testTag("generated_script_box"))
                        }
                    }
                }
            }
        }
    }

    // Strict Mode Anti-Cheat Challenge Modal
    if (pendingProtectedAction != null) {
        AlertDialog(
            onDismissRequest = { pendingProtectedAction = null },
            containerColor = BunkerSurface,
            shape = RoundedCornerShape(24.dp),
            title = {
                Text(
                    text = "🔒 Strict Mode Anti-Cheat Lock",
                    style = MaterialTheme.typography.titleMedium,
                    color = LockdownRed,
                    fontWeight = FontWeight.ExtraBold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Your 57-minute Focus Lock is currently active! To disable a blocker or unlock early, solve both anti-cheat checks below:",
                        style = MaterialTheme.typography.bodySmall,
                        color = TerminalWhite
                    )
                    OutlinedTextField(
                        value = challengeMathInput,
                        onValueChange = { challengeMathInput = it.filter { ch -> ch.isDigit() } },
                        label = { Text("1. Solve: (19 × 3) + 28 = ?") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = challengePhraseInput,
                        onValueChange = { challengePhraseInput = it },
                        label = { Text("2. Type: UNLOCK STRICT MODE") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (challengeMathInput.trim() == "85" &&
                            challengePhraseInput.trim().equals("UNLOCK STRICT MODE", ignoreCase = true)
                        ) {
                            val action = pendingProtectedAction
                            pendingProtectedAction = null
                            action?.invoke()
                            Toast.makeText(context, "Strict Mode challenge passed", Toast.LENGTH_SHORT).show()
                        } else {
                            Toast.makeText(
                                context,
                                "Incorrect answer! Stay focused on your 57m study block.",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = LockdownRed, contentColor = TerminalWhite),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Verify & Unlock", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingProtectedAction = null }) {
                    Text("Keep Studying", color = FreeGreen, fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

@Composable
private fun InstalledAppBlockerRow(
    app: InstalledAppItem,
    onToggleBlock: (Boolean) -> Unit
) {
    Surface(
        color = if (app.isBlocked) LockdownRed.copy(alpha = 0.12f) else ObsidianBlack.copy(alpha = 0.6f),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = if (app.isBlocked) LockdownRed.copy(alpha = 0.45f) else BorderHairline,
                shape = RoundedCornerShape(16.dp)
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                val imageBitmap = remember(app.packageName, app.iconBitmap) {
                    app.iconBitmap?.asImageBitmap()
                }
                if (imageBitmap != null) {
                    Image(
                        bitmap = imageBitmap,
                        contentDescription = app.appName,
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(10.dp))
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(ElevatedBunker),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Apps,
                            contentDescription = null,
                            tint = FreeCyan,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = app.appName,
                        style = MaterialTheme.typography.titleSmall,
                        color = TerminalWhite,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val usageLabel = if (app.usageMinutesToday > 0) {
                        "Used ${app.usageMinutesToday}m today • ${app.packageName}"
                    } else {
                        "0m today • ${app.packageName}"
                    }
                    Text(
                        text = usageLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (app.usageMinutesToday >= 30) WarningAmber else SteelSlate,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Switch(
                checked = app.isBlocked,
                onCheckedChange = onToggleBlock,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = ObsidianBlack,
                    checkedTrackColor = LockdownRed
                )
            )
        }
    }
}

@Composable
private fun PermissionStepRow(
    stepTitle: String,
    stepSubtitle: String,
    isGranted: Boolean,
    buttonText: String,
    onClick: () -> Unit
) {
    Surface(
        color = if (isGranted) FreeGreen.copy(alpha = 0.12f) else ObsidianBlack.copy(alpha = 0.65f),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                1.dp,
                if (isGranted) FreeGreen.copy(alpha = 0.45f) else WarningAmber.copy(alpha = 0.45f),
                RoundedCornerShape(14.dp)
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stepTitle,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (isGranted) FreeGreen else TerminalWhite,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = stepSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = SteelSlate,
                    fontSize = 11.sp
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Button(
                onClick = onClick,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isGranted) ElevatedBunker else WarningAmber,
                    contentColor = if (isGranted) FreeGreen else ObsidianBlack
                ),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(
                    text = buttonText,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.ExtraBold,
                    softWrap = false,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun FullWidthBlockerToggleRow(
    title: String,
    subtitle: String,
    enabled: Boolean,
    isPermissionReady: Boolean,
    activeColor: Color = LockdownRed,
    onToggle: (Boolean) -> Unit
) {
    Surface(
        color = if (enabled) activeColor.copy(alpha = 0.12f) else ObsidianBlack.copy(alpha = 0.55f),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = if (enabled) activeColor.copy(alpha = 0.45f) else BorderHairline,
                shape = RoundedCornerShape(16.dp)
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Default.Block,
                    contentDescription = null,
                    tint = if (enabled) activeColor else SteelSlate,
                    modifier = Modifier.size(18.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleSmall,
                            color = TerminalWhite,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = if (enabled && !isPermissionReady) {
                            "⚠️ Turn ON Usage Access above to activate blocking"
                        } else {
                            subtitle
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (enabled && !isPermissionReady) WarningAmber else SteelSlate,
                        fontSize = 11.sp
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Switch(
                checked = enabled,
                onCheckedChange = onToggle,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = ObsidianBlack,
                    checkedTrackColor = activeColor
                )
            )
        }
    }
}

@Composable
private fun SchedulePresetRow(
    title: String,
    timeWindow: String,
    enabled: Boolean,
    onToggle: (Boolean) -> Unit
) {
    Surface(
        color = ElevatedBunker.copy(alpha = 0.65f),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Default.Schedule,
                    contentDescription = null,
                    tint = if (enabled) FreeGreen else SteelSlate,
                    modifier = Modifier.size(18.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelLarge,
                        color = TerminalWhite,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = timeWindow,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (enabled) FreeGreen else SteelSlate,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Switch(
                checked = enabled,
                onCheckedChange = onToggle,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = ObsidianBlack,
                    checkedTrackColor = FreeGreen
                )
            )
        }
    }
}
