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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.outlined.Info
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
import com.example.ui.components.ProfessionalSectionHeader
import com.example.ui.theme.BorderHairline
import com.example.ui.theme.BunkerSurface
import com.example.ui.theme.ElevatedBunker
import com.example.ui.theme.FreeCyan
import com.example.ui.theme.FreeGreen
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LockdownRed
import com.example.ui.theme.ObsidianBlack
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

    // 0 = Block Apps, 1 = Schedules, 2 = Strict & Lock
    var selectedBlockerTab by remember { mutableIntStateOf(0) }

    var startHour by remember(config.studyStartHour) { mutableStateOf(config.studyStartHour.toString()) }
    var startMin by remember(config.studyStartMinute) { mutableStateOf(config.studyStartMinute.toString()) }
    var endHour by remember(config.studyEndHour) { mutableStateOf(config.studyEndHour.toString()) }
    var endMin by remember(config.studyEndMinute) { mutableStateOf(config.studyEndMinute.toString()) }
    var routerSsid by remember(config.homeRouterSsid) { mutableStateOf(config.homeRouterSsid) }
    var routerIp by remember(config.homeRouterIp) { mutableStateOf(config.homeRouterIp) }
    var isRouterConnected by remember(config.isHomeRouterConnected) { mutableStateOf(config.isHomeRouterConnected) }
    var blacklistedApps by remember(config.blacklistedAppsCsv) { mutableStateOf(config.blacklistedAppsCsv) }
    var blacklistedSites by remember(config.blacklistedSitesCsv) { mutableStateOf(config.blacklistedSitesCsv) }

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
    var morningStartMin by remember {
        mutableIntStateOf(prefs.getInt(CoraminFocusAccessibilityService.KEY_MORNING_START_MIN, 6 * 60))
    }
    var morningEndMin by remember {
        mutableIntStateOf(prefs.getInt(CoraminFocusAccessibilityService.KEY_MORNING_END_MIN, 8 * 60))
    }
    var afternoonStartMin by remember {
        mutableIntStateOf(prefs.getInt(CoraminFocusAccessibilityService.KEY_AFTERNOON_START_MIN, 14 * 60))
    }
    var afternoonEndMin by remember {
        mutableIntStateOf(prefs.getInt(CoraminFocusAccessibilityService.KEY_AFTERNOON_END_MIN, 17 * 60))
    }
    var nightStartMin by remember {
        mutableIntStateOf(prefs.getInt(CoraminFocusAccessibilityService.KEY_NIGHT_START_MIN, 20 * 60))
    }
    var nightEndMin by remember {
        mutableIntStateOf(prefs.getInt(CoraminFocusAccessibilityService.KEY_NIGHT_END_MIN, 23 * 60))
    }
    var alwaysEnforceBlocker by remember {
        mutableStateOf(prefs.getBoolean(CoraminFocusAccessibilityService.KEY_ALWAYS_ENFORCE_BLOCKER, true))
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
    var isAntiUninstallAdminActive by remember {
        mutableStateOf(com.example.service.CoraminDeviceAdminReceiver.isAntiUninstallActive(context))
    }
    var is30DayHardLockActive by remember {
        mutableStateOf(CoraminFocusAccessibilityService.isMultiDayHardLockActive(prefs))
    }
    var hardLockRemainingLabel by remember {
        mutableStateOf(CoraminFocusAccessibilityService.getRemainingHardLockLabel(prefs))
    }
    var customLockDaysInput by remember { mutableStateOf("30") }

    // Custom Motivational Video state
    var videoRefreshTick by remember { mutableIntStateOf(0) }
    val motivationVideoConfig = remember(videoRefreshTick) {
        com.example.video.MotivationVideoManager.loadConfig(context)
    }
    var videoMotivationEnabled by remember(motivationVideoConfig.enabled) {
        mutableStateOf(motivationVideoConfig.enabled)
    }
    var voiceMotivationEnabled by remember(motivationVideoConfig.voiceWarningEnabled) {
        mutableStateOf(motivationVideoConfig.voiceWarningEnabled)
    }
    var motivationWarningText by remember(motivationVideoConfig.warningMessage) {
        mutableStateOf(motivationVideoConfig.warningMessage)
    }
    var showVideoPreviewDialog by remember { mutableStateOf(false) }
    var showWarningTextEditor by remember { mutableStateOf(false) }
    var showAdvancedNetworkConfig by remember { mutableStateOf(false) }

    val pickMotivationVideoLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val ok = com.example.video.MotivationVideoManager.importCustomVideoFromUri(context, uri)
            if (ok) {
                videoRefreshTick++
                Toast.makeText(context, "✅ Motivation video saved!", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, "Could not load video file", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val isBlockerPermissionReady = isUsageAccessGranted || isOsAccessibilityEnabled
    var showPermissionsExpanded by remember {
        mutableStateOf(!(isUsageAccessGranted && isOverlayGranted && isOsAccessibilityEnabled))
    }

    // Real Installed Apps from User's Phone
    var installedApps by remember { mutableStateOf<List<InstalledAppItem>>(emptyList()) }
    var totalPhoneScreenTimeMins by remember { mutableIntStateOf(0) }
    var appSearchQuery by remember { mutableStateOf("") }
    var selectedAppFilterTab by remember { mutableIntStateOf(0) }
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

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                isUsageAccessGranted = CoraminFocusAccessibilityService.isUsageStatsPermissionGranted(context)
                isOverlayGranted = CoraminFocusAccessibilityService.isOverlayPermissionGranted(context)
                isOsAccessibilityEnabled = CoraminFocusAccessibilityService.isAccessibilityServiceEnabled(context)
                isAntiUninstallAdminActive = com.example.service.CoraminDeviceAdminReceiver.isAntiUninstallActive(context)
                is30DayHardLockActive = CoraminFocusAccessibilityService.isMultiDayHardLockActive(prefs)
                hardLockRemainingLabel = CoraminFocusAccessibilityService.getRemainingHardLockLabel(prefs)
                totalBlockedIntercepts = prefs.getInt(CoraminFocusAccessibilityService.KEY_TOTAL_BLOCKED_INTERCEPTS, 0)
                installedAppsRefreshTick++
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val guardWithStrictMode: (() -> Unit) -> Unit = { action ->
        if (CoraminFocusAccessibilityService.isMultiDayHardLockActive(prefs)) {
            val rem = CoraminFocusAccessibilityService.getRemainingHardLockLabel(prefs)
            Toast.makeText(
                context,
                "🔒 Hard Lock active ($rem)! Cannot unlock until timer expires.",
                Toast.LENGTH_LONG
            ).show()
        } else if (strictPinLockActive && lockPhase == LockPhase.HARD_LOCK_57M) {
            Toast.makeText(
                context,
                "🔒 Strict Mode is active! Cannot disable blocker during an active focus session.",
                Toast.LENGTH_SHORT
            ).show()
        } else {
            action()
        }
    }

    var selectedScriptTab by remember { mutableIntStateOf(0) }
    var showExportCodePreview by remember { mutableStateOf(false) }
    val scriptTabs = listOf("Router Firewall", "MacroDroid JSON", "Tasker XML")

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

    // Handle system Back press when inside an opened Option Tab -> return to Option Hub (0)
    if (selectedBlockerTab != 0) {
        androidx.activity.compose.BackHandler {
            selectedBlockerTab = 0
        }
    }

    val liveWifiInfo = remember(installedAppsRefreshTick) {
        CoraminFocusAccessibilityService.getLiveWifiStatusAndGateway(context)
    }
    val isLiveWifiOnline = liveWifiInfo.first
    val detectedGatewayIp = liveWifiInfo.second
    var homeWifiOnlyMode by remember {
        mutableStateOf(prefs.getBoolean(CoraminFocusAccessibilityService.KEY_HOME_WIFI_ONLY_MODE, true))
    }
    var savedHomeGatewayIp by remember {
        mutableStateOf(prefs.getString(CoraminFocusAccessibilityService.KEY_SAVED_HOME_GATEWAY_IP, "") ?: "")
    }
    val isCurrentlyAtHome = remember(isLiveWifiOnline, detectedGatewayIp, savedHomeGatewayIp, installedAppsRefreshTick) {
        CoraminFocusAccessibilityService.isCurrentlyAtHomeOnWifi(context, prefs)
    }
    var blockBrowserWebsites by remember {
        mutableStateOf(prefs.getBoolean(CoraminFocusAccessibilityService.KEY_BLOCK_BROWSER_WEBSITES, true))
    }
    val wellbeingSnapshot = remember(installedAppsRefreshTick, isUsageAccessGranted) {
        CoraminFocusAccessibilityService.collectTodayWellbeingTelemetry(context)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .testTag("router_config_screen"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Executive Header + ⓘ Info Button
        ProfessionalSectionHeader(
            title = "Focus Blocker v4.0",
            infoText = "Blocked $totalBlockedIntercepts distractions • Phone screen time today: ${totalPhoneScreenTimeMins / 60}h ${totalPhoneScreenTimeMins % 60}m. Tap any option below to open its full dedicated settings tab.",
            accentColor = FreeCyan,
            badgeText = if (is30DayHardLockActive) "🔒 $hardLockRemainingLabel" else if (strictPinLockActive) "🔒 Strict ON" else "v4.0 Ready",
            badgeColor = if (is30DayHardLockActive) LockdownRed else if (strictPinLockActive) WarningAmber else FreeGreen
        )

        // If inside a dedicated Option Tab (1..7), show prominent Back to Option Menu bar!
        if (selectedBlockerTab != 0) {
            val activeOptionTitle = when (selectedBlockerTab) {
                1 -> "⏰ Study Time & Schedule"
                2 -> "🛡️ Social & Short-Video Shield"
                3 -> "📱 Installed Apps Blocker"
                4 -> "🏠 Home Wi-Fi & Website Shield"
                5 -> "🔒 Hard Lock & Anti-Uninstall"
                6 -> "🎬 Video & Voice Motivation"
                else -> "⚙️ OS Permissions & Wellbeing"
            }
            Surface(
                color = BunkerSurface,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, FreeCyan.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                    .clickable { selectedBlockerTab = 0 }
                    .testTag("btn_back_to_blocker_options")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            color = FreeCyan.copy(alpha = 0.18f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = "← Back",
                                style = MaterialTheme.typography.labelSmall,
                                color = FreeCyan,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                        Text(
                            text = activeOptionTitle,
                            style = MaterialTheme.typography.titleSmall,
                            color = TerminalWhite,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = "All Options ☰",
                        style = MaterialTheme.typography.labelSmall,
                        color = SteelSlate,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        // =========================================================================
        // OPTION HUB MENU (selectedBlockerTab == 0) — Clean Option Cards, No Long List!
        // =========================================================================
        if (selectedBlockerTab == 0) {
            val masterStartFormatted = CoraminFocusAccessibilityService.formatMinuteOfDay12h(
                (startHour.toIntOrNull()?.coerceIn(0, 23) ?: config.studyStartHour) * 60 +
                    (startMin.toIntOrNull()?.coerceIn(0, 59) ?: config.studyStartMinute)
            )
            val masterEndFormatted = CoraminFocusAccessibilityService.formatMinuteOfDay12h(
                (endHour.toIntOrNull()?.coerceIn(0, 23) ?: config.studyEndHour) * 60 +
                    (endMin.toIntOrNull()?.coerceIn(0, 59) ?: config.studyEndMinute)
            )
            val activeSocialCount = listOf(
                blockYoutubeFullApp,
                blockYoutubeShorts,
                blockInstagramReels,
                blockTikTokFeed,
                blockFacebookWatch,
                blockRedditSocial
            ).count { it }
            val blockedAppCount = installedApps.count { it.isBlocked }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                BlockerOptionMenuCard(
                    optionNumber = "1",
                    title = "Study Time & Schedule Customizer",
                    subtitle = "Window: $masterStartFormatted – $masterEndFormatted • ${config.sessionLockMinutes}m Focus / ${config.sessionBreakMinutes}m Break",
                    badgeText = "Customize ⏰",
                    badgeColor = FreeGreen,
                    icon = Icons.Default.Schedule,
                    accentColor = FreeGreen,
                    testTag = "option_card_study_schedule",
                    onClick = { selectedBlockerTab = 1 }
                )

                BlockerOptionMenuCard(
                    optionNumber = "2",
                    title = "Social & Short-Video Shield",
                    subtitle = "Block YouTube, Shorts, Instagram Reels, TikTok, Facebook & Reddit",
                    badgeText = "$activeSocialCount/6 Active",
                    badgeColor = if (activeSocialCount > 0) LockdownRed else SteelSlate,
                    icon = Icons.Default.Shield,
                    accentColor = LockdownRed,
                    testTag = "option_card_social_shield",
                    onClick = { selectedBlockerTab = 2 }
                )

                BlockerOptionMenuCard(
                    optionNumber = "3",
                    title = "Installed Phone Apps Blocker",
                    subtitle = "Search and block any installed app on your phone",
                    badgeText = "$blockedAppCount Blocked",
                    badgeColor = FreeCyan,
                    icon = Icons.Default.Apps,
                    accentColor = FreeCyan,
                    testTag = "option_card_installed_apps",
                    onClick = { selectedBlockerTab = 3 }
                )

                BlockerOptionMenuCard(
                    optionNumber = "4",
                    title = "Home Wi-Fi & Website Shield",
                    subtitle = if (isCurrentlyAtHome) {
                        "🏠 Home Wi-Fi Connected ($detectedGatewayIp) • Auto-Block Active"
                    } else if (homeWifiOnlyMode) {
                        "🚶 Outside Home Wi-Fi • Apps Auto-Unlocked Outside"
                    } else {
                        "🔒 24/7 Everywhere Block Mode Active"
                    },
                    badgeText = if (isCurrentlyAtHome) "🏠 At Home" else if (homeWifiOnlyMode) "🚶 Outside" else "24/7 Mode",
                    badgeColor = if (isCurrentlyAtHome) FreeGreen else WarningAmber,
                    icon = Icons.Default.Terminal,
                    accentColor = FreeCyan,
                    testTag = "option_card_wifi_shield",
                    onClick = { selectedBlockerTab = 4 }
                )

                BlockerOptionMenuCard(
                    optionNumber = "5",
                    title = "Hard Lock & Anti-Uninstall",
                    subtitle = "7/15/30-Day Hard Lock timer, Device Admin & Strict Anti-Cheat",
                    badgeText = if (is30DayHardLockActive) "🔒 $hardLockRemainingLabel" else if (isAntiUninstallAdminActive) "Protected" else "Configure",
                    badgeColor = if (is30DayHardLockActive) LockdownRed else if (isAntiUninstallAdminActive) FreeGreen else WarningAmber,
                    icon = Icons.Default.Lock,
                    accentColor = WarningAmber,
                    testTag = "option_card_hard_lock",
                    onClick = { selectedBlockerTab = 5 }
                )

                BlockerOptionMenuCard(
                    optionNumber = "6",
                    title = "Video & Voice Motivation Alert",
                    subtitle = "Auto-play custom motivational video & voice alert on distraction",
                    badgeText = if (motivationVideoConfig.hasCustomVideoFile) "Video Ready" else "Default",
                    badgeColor = if (motivationVideoConfig.hasCustomVideoFile) FreeGreen else FreeCyan,
                    icon = Icons.Default.Movie,
                    accentColor = FreeCyan,
                    testTag = "option_card_video_motivation",
                    onClick = { selectedBlockerTab = 6 }
                )

                BlockerOptionMenuCard(
                    optionNumber = "7",
                    title = "OS Permissions & Wellbeing Data",
                    subtitle = "📱 Screen Time Today: ${wellbeingSnapshot.totalScreenTimeMinutes / 60}h ${wellbeingSnapshot.totalScreenTimeMinutes % 60}m • 🔓 ${wellbeingSnapshot.phoneUnlockCount} Unlocks",
                    badgeText = if (isUsageAccessGranted && isOverlayGranted) "✓ Ready" else "Setup Needed",
                    badgeColor = if (isUsageAccessGranted && isOverlayGranted) FreeGreen else WarningAmber,
                    icon = Icons.Default.Security,
                    accentColor = if (isUsageAccessGranted && isOverlayGranted) FreeGreen else WarningAmber,
                    testTag = "option_card_permissions_wellbeing",
                    onClick = { selectedBlockerTab = 7 }
                )
            }
        }

        if (selectedBlockerTab == 7) {
                // TAB 7: OS PERMISSIONS + WELLBEING LIVE BAR

                Surface(
                    color = BunkerSurface,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            1.dp,
                            if (isUsageAccessGranted && isOverlayGranted) FreeGreen.copy(alpha = 0.4f)
                            else WarningAmber.copy(alpha = 0.6f),
                            RoundedCornerShape(18.dp)
                        )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showPermissionsExpanded = !showPermissionsExpanded },
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = if (isUsageAccessGranted && isOverlayGranted) Icons.Default.CheckCircle else Icons.Default.Security,
                                    contentDescription = null,
                                    tint = if (isUsageAccessGranted && isOverlayGranted) FreeGreen else WarningAmber,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "OS Blocker Permissions",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TerminalWhite,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(
                                    color = if (isUsageAccessGranted && isOverlayGranted) FreeGreen.copy(alpha = 0.16f) else WarningAmber.copy(alpha = 0.16f),
                                    shape = RoundedCornerShape(50)
                                ) {
                                    Text(
                                        text = if (isUsageAccessGranted && isOverlayGranted) "Ready" else "Tap to Setup",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isUsageAccessGranted && isOverlayGranted) FreeGreen else WarningAmber,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                                Icon(
                                    imageVector = if (showPermissionsExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                    contentDescription = null,
                                    tint = SteelSlate,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        AnimatedVisibility(visible = showPermissionsExpanded) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                PermissionStepRow(
                                    stepTitle = "1. Usage Access (Wellbeing Data + App Detect)",
                                    infoDetail = "Enables read-only Digital Wellbeing telemetry (Screen Time, Unlocks) and standard foreground app blocking.",
                                    isGranted = isUsageAccessGranted,
                                    buttonText = if (isUsageAccessGranted) "Done" else "Allow",
                                    onClick = { CoraminFocusAccessibilityService.openUsageAccessSettings(context) }
                                )
                                PermissionStepRow(
                                    stepTitle = "2. Display Over Apps (Video & Lock Shield)",
                                    infoDetail = "Required to display the full-screen motivational video and focus lock shield over blocked apps.",
                                    isGranted = isOverlayGranted,
                                    buttonText = if (isOverlayGranted) "Done" else "Allow",
                                    onClick = { CoraminFocusAccessibilityService.openOverlaySettings(context) }
                                )
                                PermissionStepRow(
                                    stepTitle = "3. Accessibility (Shorts, Web & Anti-Delete)",
                                    infoDetail = "Required for surgical YouTube Shorts/Reels blocking, browser website blocking, and Settings anti-uninstall guard.",
                                    isGranted = isOsAccessibilityEnabled,
                                    buttonText = if (isOsAccessibilityEnabled) "Done" else "Enable",
                                    onClick = { CoraminFocusAccessibilityService.openAccessibilitySettings(context) }
                                )
                            }
                        }

                        // Live Digital Wellbeing Data Strip right inside Blocker Screen!
                        Surface(
                            color = ObsidianBlack,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, BorderHairline, RoundedCornerShape(12.dp))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "📊 Wellbeing Live: 📱 ${wellbeingSnapshot.totalScreenTimeMinutes / 60}h ${wellbeingSnapshot.totalScreenTimeMinutes % 60}m • 🔓 ${wellbeingSnapshot.phoneUnlockCount} Unlocks • 🚀 ${wellbeingSnapshot.appLaunchesToday} Opens",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = FreeCyan,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (wellbeingSnapshot.topUsedApps.isNotEmpty()) {
                                            "Top: " + wellbeingSnapshot.topUsedApps.joinToString(", ") { "${it.first} (${it.second}m)" }
                                        } else {
                                            "Distracting apps today: ${wellbeingSnapshot.distractingMinutesToday}m"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SteelSlate,
                                        fontSize = 10.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                TextButton(
                                    onClick = { CoraminFocusAccessibilityService.openDigitalWellbeingSettings(context) },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = "Wellbeing ↗",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = FreeGreen,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
        }

        if (selectedBlockerTab == 2) {
                // TAB 2: SOCIAL & SHORT-VIDEO SHIELD
                Surface(
                    color = BunkerSurface,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, BorderHairline, RoundedCornerShape(18.dp))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ProfessionalSectionHeader(
                            title = "Social & Short-Video Shield",
                            infoText = "Instantly blocks distracting social apps or surgical short-form feeds (YouTube Shorts & Instagram Reels) during focus sessions.",
                            leadingIcon = Icons.Default.Shield,
                            accentColor = LockdownRed
                        )

                        FullWidthBlockerToggleRow(
                            title = "YouTube (Full App)",
                            infoDetail = "Blocks opening the entire YouTube app during study sessions.",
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
                                }
                            }
                        )

                        FullWidthBlockerToggleRow(
                            title = "YouTube Shorts Only",
                            infoDetail = "Allows educational YouTube videos while blocking the Shorts player.",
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

                        FullWidthBlockerToggleRow(
                            title = "Instagram & Reels",
                            infoDetail = "Blocks Instagram app and Reels scrolling.",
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

                        FullWidthBlockerToggleRow(
                            title = "TikTok",
                            infoDetail = "Blocks TikTok app completely.",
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

                        FullWidthBlockerToggleRow(
                            title = "Facebook & Watch",
                            infoDetail = "Blocks Facebook app, Reels, and Watch video feed.",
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

                        FullWidthBlockerToggleRow(
                            title = "Reddit & X (Twitter)",
                            infoDetail = "Blocks Reddit and X social feeds during focus hours.",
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
                    }
                }
        }

        if (selectedBlockerTab == 3) {
                // TAB 3: INSTALLED APPS PICKER CARD
                Surface(
                    color = BunkerSurface,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, BorderHairline, RoundedCornerShape(18.dp))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ProfessionalSectionHeader(
                            title = "Installed Apps (${installedApps.size})",
                            infoText = "All launchable apps installed on your phone, sorted by blocked status and today's screen time usage.",
                            leadingIcon = Icons.Default.Apps,
                            accentColor = FreeCyan,
                            trailingContent = {
                                IconButton(
                                    onClick = { installedAppsRefreshTick++ },
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(ElevatedBunker)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Refresh,
                                        contentDescription = "Refresh Apps",
                                        tint = FreeCyan,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                        )

                        OutlinedTextField(
                            value = appSearchQuery,
                            onValueChange = { appSearchQuery = it },
                            placeholder = { Text("Search apps...") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Search,
                                    contentDescription = null,
                                    tint = FreeCyan
                                )
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("input_search_installed_apps")
                        )

                        val filterLabels = listOf(
                            "All (${installedApps.size})",
                            "Blocked (${installedApps.count { it.isBlocked }})",
                            "Used (${installedApps.count { it.usageMinutesToday > 0 }})"
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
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
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp)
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
                            filteredApps.take(10)
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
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

                        if (filteredApps.size > 10 && appSearchQuery.isBlank()) {
                            TextButton(
                                onClick = { showAllInstalledApps = !showAllInstalledApps },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = if (showAllInstalledApps) "Show Less" else "View All ${filteredApps.size} Apps",
                                    color = FreeCyan,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
        }

        if (selectedBlockerTab == 1) {
                // TAB 1: FULL STUDY TIME, DAILY SCHEDULE & FOCUS/BREAK CYCLE CUSTOMIZER
                Surface(
                    color = BunkerSurface,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, FreeGreen.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val masterStartMin = (startHour.toIntOrNull()?.coerceIn(0, 23) ?: config.studyStartHour) * 60 +
                            (startMin.toIntOrNull()?.coerceIn(0, 59) ?: config.studyStartMinute)
                        val masterEndMin = (endHour.toIntOrNull()?.coerceIn(0, 23) ?: config.studyEndHour) * 60 +
                            (endMin.toIntOrNull()?.coerceIn(0, 59) ?: config.studyEndMinute)

                        ProfessionalSectionHeader(
                            title = "Master Daily Study Window",
                            infoText = "Customize your daily active study start and end time in 24-hour format (e.g., 06:00 to 23:00) and tap Save.",
                            leadingIcon = Icons.Default.Schedule,
                            accentColor = FreeGreen,
                            badgeText = CoraminFocusAccessibilityService.formatMinuteWindow12h(masterStartMin, masterEndMin),
                            badgeColor = FreeGreen
                        )

                        // Schedule Mode vs 24/7 Always Block Toggle
                        FullWidthBlockerToggleRow(
                            title = if (!alwaysEnforceBlocker) "Schedule Mode Only (Block During Study Hours)" else "24/7 Always Block Mode",
                            infoDetail = "Turn OFF to block distracting apps strictly during your scheduled study windows below. Turn ON to block 24/7 all day.",
                            enabled = alwaysEnforceBlocker,
                            isPermissionReady = true,
                            activeColor = WarningAmber,
                            onToggle = { wantAlways ->
                                if (!wantAlways) {
                                    guardWithStrictMode {
                                        alwaysEnforceBlocker = false
                                        prefs.edit().putBoolean(CoraminFocusAccessibilityService.KEY_ALWAYS_ENFORCE_BLOCKER, false).apply()
                                    }
                                } else {
                                    alwaysEnforceBlocker = true
                                    prefs.edit().putBoolean(CoraminFocusAccessibilityService.KEY_ALWAYS_ENFORCE_BLOCKER, true).apply()
                                }
                            }
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = startHour,
                                onValueChange = { startHour = it.filter { ch -> ch.isDigit() }.take(2) },
                                label = { Text("Start Hr (0-23)") },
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
                                label = { Text("End Hr (0-23)") },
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

                        // Quick Preset Study Windows
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(
                                Triple("6AM–11PM", "6", "23"),
                                Triple("8AM–10PM", "8", "22"),
                                Triple("5AM–12AM", "5", "23")
                            ).forEach { (label, sHr, eHr) ->
                                Surface(
                                    color = ElevatedBunker,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable {
                                            startHour = sHr
                                            startMin = "00"
                                            endHour = eHr
                                            endMin = if (eHr == "23") "59" else "00"
                                        }
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(vertical = 6.dp)
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = FreeCyan,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }

                        Button(
                            onClick = {
                                onSaveConfig(
                                    startHour.toIntOrNull()?.coerceIn(0, 23) ?: 6,
                                    startMin.toIntOrNull()?.coerceIn(0, 59) ?: 0,
                                    endHour.toIntOrNull()?.coerceIn(0, 23) ?: 23,
                                    endMin.toIntOrNull()?.coerceIn(0, 59) ?: 59,
                                    routerSsid,
                                    routerIp,
                                    isRouterConnected,
                                    config.cycleMode,
                                    blacklistedApps,
                                    blacklistedSites
                                )
                                Toast.makeText(context, "✅ Study Time Saved!", Toast.LENGTH_SHORT).show()
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = FreeGreen,
                                contentColor = ObsidianBlack
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(imageVector = Icons.Default.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(text = "Save Master Study Time", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // Customizable Morning, Afternoon & Night Study Slots Card
                Surface(
                    color = BunkerSurface,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, BorderHairline, RoundedCornerShape(18.dp))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ProfessionalSectionHeader(
                            title = "Daily Study Schedule Slots",
                            infoText = "Tap '⏰ Edit' on any slot below to customize your Morning, Afternoon, and Night study hours.",
                            leadingIcon = Icons.Default.Schedule,
                            accentColor = FreeCyan
                        )

                        CustomizableScheduleSlotRow(
                            title = "Morning Deep Study",
                            startMinuteOfDay = morningStartMin,
                            endMinuteOfDay = morningEndMin,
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
                            },
                            onSaveCustomWindow = { newStart, newEnd ->
                                morningStartMin = newStart
                                morningEndMin = newEnd
                                prefs.edit()
                                    .putInt(CoraminFocusAccessibilityService.KEY_MORNING_START_MIN, newStart)
                                    .putInt(CoraminFocusAccessibilityService.KEY_MORNING_END_MIN, newEnd)
                                    .apply()
                                Toast.makeText(context, "✅ Morning study schedule updated!", Toast.LENGTH_SHORT).show()
                            }
                        )

                        CustomizableScheduleSlotRow(
                            title = "Afternoon Focus",
                            startMinuteOfDay = afternoonStartMin,
                            endMinuteOfDay = afternoonEndMin,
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
                            },
                            onSaveCustomWindow = { newStart, newEnd ->
                                afternoonStartMin = newStart
                                afternoonEndMin = newEnd
                                prefs.edit()
                                    .putInt(CoraminFocusAccessibilityService.KEY_AFTERNOON_START_MIN, newStart)
                                    .putInt(CoraminFocusAccessibilityService.KEY_AFTERNOON_END_MIN, newEnd)
                                    .apply()
                                Toast.makeText(context, "✅ Afternoon study schedule updated!", Toast.LENGTH_SHORT).show()
                            }
                        )

                        CustomizableScheduleSlotRow(
                            title = "Night Revision",
                            startMinuteOfDay = nightStartMin,
                            endMinuteOfDay = nightEndMin,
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
                            },
                            onSaveCustomWindow = { newStart, newEnd ->
                                nightStartMin = newStart
                                nightEndMin = newEnd
                                prefs.edit()
                                    .putInt(CoraminFocusAccessibilityService.KEY_NIGHT_START_MIN, newStart)
                                    .putInt(CoraminFocusAccessibilityService.KEY_NIGHT_END_MIN, newEnd)
                                    .apply()
                                Toast.makeText(context, "✅ Night study schedule updated!", Toast.LENGTH_SHORT).show()
                            }
                        )
                    }
                }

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
        }

        if (selectedBlockerTab == 5) {
                // TAB 5: 30-DAY HARD LOCK + ANTI-UNINSTALL + STRICT MODE
                // 1. 30-DAY HARD LOCK TIMER CARD
                Surface(
                    color = BunkerSurface,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            1.dp,
                            if (is30DayHardLockActive) LockdownRed.copy(alpha = 0.7f) else BorderHairline,
                            RoundedCornerShape(18.dp)
                        )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ProfessionalSectionHeader(
                            title = "Multi-Day Hard Lock",
                            infoText = "Once activated (e.g., 7, 15, or 30 days), blocked apps cannot be unblocked and Strict Mode cannot be disabled until the countdown finishes.",
                            leadingIcon = Icons.Default.Lock,
                            accentColor = if (is30DayHardLockActive) LockdownRed else WarningAmber,
                            badgeText = if (is30DayHardLockActive) hardLockRemainingLabel else "Unlocked",
                            badgeColor = if (is30DayHardLockActive) LockdownRed else SteelSlate
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                "7 Days" to 7,
                                "15 Days" to 15,
                                "30 Days (1M)" to 30
                            ).forEach { (label, days) ->
                                Button(
                                    onClick = {
                                        CoraminFocusAccessibilityService.activateMultiDayHardLock(context, days)
                                        strictPinLockActive = true
                                        is30DayHardLockActive = true
                                        hardLockRemainingLabel = CoraminFocusAccessibilityService.getRemainingHardLockLabel(prefs)
                                        Toast.makeText(
                                            context,
                                            "🔒 $days-Day Hard Lock activated!",
                                            Toast.LENGTH_LONG
                                        ).show()
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (days == 30) LockdownRed else ElevatedBunker,
                                        contentColor = TerminalWhite
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = customLockDaysInput,
                                onValueChange = { customLockDaysInput = it.filter { ch -> ch.isDigit() }.take(3) },
                                label = { Text("Days (1–365)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = {
                                    val days = (customLockDaysInput.toIntOrNull() ?: 30).coerceIn(1, 365)
                                    CoraminFocusAccessibilityService.activateMultiDayHardLock(context, days)
                                    strictPinLockActive = true
                                    is30DayHardLockActive = true
                                    hardLockRemainingLabel = CoraminFocusAccessibilityService.getRemainingHardLockLabel(prefs)
                                    Toast.makeText(
                                        context,
                                        "🔒 $days-Day Hard Lock activated!",
                                        Toast.LENGTH_LONG
                                    ).show()
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = WarningAmber,
                                    contentColor = ObsidianBlack
                                ),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Lock", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // 2. ANTI-UNINSTALL PROTECTION CARD (Clean title + `i` button)
                Surface(
                    color = BunkerSurface,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            1.dp,
                            if (isAntiUninstallAdminActive) FreeGreen.copy(alpha = 0.45f) else BorderHairline,
                            RoundedCornerShape(18.dp)
                        )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ProfessionalSectionHeader(
                            title = "Anti-Uninstall Shield",
                            infoText = "Enables Android Device Admin and Settings Guard so the app cannot be uninstalled or force-stopped during active locks.",
                            leadingIcon = Icons.Default.Security,
                            accentColor = if (isAntiUninstallAdminActive) FreeGreen else WarningAmber,
                            badgeText = if (isAntiUninstallAdminActive) "Protected" else "Inactive",
                            badgeColor = if (isAntiUninstallAdminActive) FreeGreen else WarningAmber
                        )

                        Button(
                            onClick = {
                                com.example.service.CoraminDeviceAdminReceiver.requestEnableAntiUninstall(context)
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isAntiUninstallAdminActive) ElevatedBunker else FreeGreen,
                                contentColor = if (isAntiUninstallAdminActive) FreeGreen else ObsidianBlack
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("btn_enable_anti_uninstall")
                        ) {
                            Text(
                                text = if (isAntiUninstallAdminActive) {
                                    "✓ Device Admin Active"
                                } else {
                                    "Enable Anti-Uninstall Shield"
                                },
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
        }

        if (selectedBlockerTab == 6) {
                // TAB 6: CUSTOM MOTIVATIONAL VIDEO & VOICE WARNING CARD
                Surface(
                    color = BunkerSurface,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, BorderHairline, RoundedCornerShape(18.dp))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ProfessionalSectionHeader(
                            title = "Video Motivation Alert",
                            infoText = "Automatically plays your selected motivational video and speaks a warning message whenever a blocked app is opened or idle time is detected.",
                            leadingIcon = Icons.Default.Movie,
                            accentColor = FreeCyan,
                            badgeText = if (motivationVideoConfig.hasCustomVideoFile) "Video Ready" else "Default",
                            badgeColor = if (motivationVideoConfig.hasCustomVideoFile) FreeGreen else SteelSlate
                        )

                        FullWidthBlockerToggleRow(
                            title = "Auto-Play Motivation Video",
                            infoDetail = if (motivationVideoConfig.hasCustomVideoFile) {
                                "Active file: ${motivationVideoConfig.displayName}"
                            } else {
                                "Select a video file from your phone below."
                            },
                            enabled = videoMotivationEnabled,
                            isPermissionReady = true,
                            activeColor = FreeCyan,
                            onToggle = { wantOn ->
                                videoMotivationEnabled = wantOn
                                com.example.video.MotivationVideoManager.saveSettings(
                                    context = context,
                                    enabled = wantOn,
                                    voiceWarningEnabled = voiceMotivationEnabled,
                                    warningMessage = motivationWarningText
                                )
                                videoRefreshTick++
                            }
                        )

                        FullWidthBlockerToggleRow(
                            title = "Voice Warning Speech",
                            infoDetail = "Speaks your custom warning message out loud when triggered.",
                            enabled = voiceMotivationEnabled,
                            isPermissionReady = true,
                            activeColor = FreeGreen,
                            onToggle = { wantOn ->
                                voiceMotivationEnabled = wantOn
                                com.example.video.MotivationVideoManager.saveSettings(
                                    context = context,
                                    enabled = videoMotivationEnabled,
                                    voiceWarningEnabled = wantOn,
                                    warningMessage = motivationWarningText
                                )
                                videoRefreshTick++
                            }
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    pickMotivationVideoLauncher.launch(arrayOf("video/*"))
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = FreeCyan,
                                    contentColor = ObsidianBlack
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("btn_pick_motivation_video")
                            ) {
                                Text(
                                    text = if (motivationVideoConfig.hasCustomVideoFile) "Change Video" else "Select Video",
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Button(
                                onClick = {
                                    com.example.audio.VoiceReminderEngine.speakMotivationWarningNow(
                                        context,
                                        motivationWarningText
                                    )
                                    showVideoPreviewDialog = true
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ElevatedBunker,
                                    contentColor = WarningAmber
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("btn_preview_motivation_video")
                            ) {
                                Text(
                                    text = "Preview",
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }
                        }

                        TextButton(
                            onClick = { showWarningTextEditor = !showWarningTextEditor },
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Text(
                                text = if (showWarningTextEditor) "Hide Warning Message Editor" else "Edit Custom Warning Message",
                                style = MaterialTheme.typography.labelSmall,
                                color = SteelSlate
                            )
                        }

                        AnimatedVisibility(visible = showWarningTextEditor) {
                            OutlinedTextField(
                                value = motivationWarningText,
                                onValueChange = {
                                    motivationWarningText = it
                                    com.example.video.MotivationVideoManager.saveSettings(
                                        context = context,
                                        enabled = videoMotivationEnabled,
                                        voiceWarningEnabled = voiceMotivationEnabled,
                                        warningMessage = it
                                    )
                                },
                                label = { Text("Warning Message") },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
        }

        if (selectedBlockerTab == 4) {
                // TAB 4: HOME WI-FI, WEBSITE & STRICT SHIELD
                Surface(
                    color = BunkerSurface,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, BorderHairline, RoundedCornerShape(18.dp))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ProfessionalSectionHeader(
                            title = "Home Wi-Fi, Website & Strict Shield",
                            infoText = "Automatically activates blocking when connected to your Home Wi-Fi router, and unlocks apps when you step outside (mobile data / Wi-Fi disconnected). Toggle off below for 24/7 blocking everywhere.",
                            leadingIcon = Icons.Default.Terminal,
                            accentColor = FreeCyan,
                            badgeText = if (isCurrentlyAtHome) "🏠 At Home ($detectedGatewayIp)" else if (homeWifiOnlyMode) "🚶 Outside (Unlocked)" else "🔒 24/7 Block",
                            badgeColor = if (isCurrentlyAtHome) FreeGreen else WarningAmber
                        )

                        // Live Home Presence Status Banner + Bind Home Wi-Fi Button
                        Surface(
                            color = ObsidianBlack,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(
                                    1.dp,
                                    if (isCurrentlyAtHome) FreeGreen.copy(alpha = 0.4f) else WarningAmber.copy(alpha = 0.4f),
                                    RoundedCornerShape(12.dp)
                                )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (isCurrentlyAtHome) {
                                            "🏠 Home Wi-Fi Connected • Block Active"
                                        } else if (homeWifiOnlyMode) {
                                            "🚶 Outside Home Wi-Fi • Apps Unlocked Outside"
                                        } else {
                                            "🔒 Everywhere Mode • Blocked Inside & Outside"
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (isCurrentlyAtHome) FreeGreen else WarningAmber,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (savedHomeGatewayIp.isNotBlank()) {
                                            "Home Router IP: $savedHomeGatewayIp (Live: $detectedGatewayIp)"
                                        } else {
                                            "Any Wi-Fi = Home (Live Gateway: $detectedGatewayIp)"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SteelSlate,
                                        fontSize = 10.sp
                                    )
                                }

                                Spacer(modifier = Modifier.width(8.dp))

                                Button(
                                    onClick = {
                                        if (savedHomeGatewayIp.isNotBlank()) {
                                            savedHomeGatewayIp = ""
                                            prefs.edit().remove(CoraminFocusAccessibilityService.KEY_SAVED_HOME_GATEWAY_IP).apply()
                                            Toast.makeText(context, "Any Wi-Fi will now act as Home Wi-Fi", Toast.LENGTH_SHORT).show()
                                        } else {
                                            savedHomeGatewayIp = detectedGatewayIp
                                            routerIp = detectedGatewayIp
                                            prefs.edit().putString(CoraminFocusAccessibilityService.KEY_SAVED_HOME_GATEWAY_IP, detectedGatewayIp).apply()
                                            Toast.makeText(context, "✅ Current router ($detectedGatewayIp) bound as Home Wi-Fi!", Toast.LENGTH_SHORT).show()
                                        }
                                        installedAppsRefreshTick++
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (savedHomeGatewayIp.isNotBlank()) ElevatedBunker else FreeCyan,
                                        contentColor = if (savedHomeGatewayIp.isNotBlank()) FreeCyan else ObsidianBlack
                                    ),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = if (savedHomeGatewayIp.isNotBlank()) "Reset IP" else "Set Home Wi-Fi",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        softWrap = false,
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        FullWidthBlockerToggleRow(
                            title = "Home Wi-Fi Only (Block at Home, Free Outside)",
                            infoDetail = "When enabled, distracting apps are blocked only while connected to your Home Wi-Fi and automatically unlock when you go outside.",
                            enabled = homeWifiOnlyMode,
                            isPermissionReady = true,
                            activeColor = FreeGreen,
                            onToggle = { wantEnabled ->
                                val applyChange = {
                                    homeWifiOnlyMode = wantEnabled
                                    isRouterConnected = wantEnabled
                                    prefs.edit().putBoolean(CoraminFocusAccessibilityService.KEY_HOME_WIFI_ONLY_MODE, wantEnabled).apply()
                                    onSaveConfig(
                                        startHour.toIntOrNull() ?: 6,
                                        startMin.toIntOrNull() ?: 0,
                                        endHour.toIntOrNull() ?: 23,
                                        endMin.toIntOrNull() ?: 59,
                                        routerSsid,
                                        routerIp.ifBlank { detectedGatewayIp },
                                         true,
                                        config.cycleMode,
                                        blacklistedApps,
                                        blacklistedSites
                                    )
                                    installedAppsRefreshTick++
                                }
                                if (wantEnabled) {
                                    guardWithStrictMode { applyChange() }
                                } else {
                                    applyChange()
                                }
                            }
                        )

                        FullWidthBlockerToggleRow(
                            title = "Strict Mode (Anti-Cheat)",
                            infoDetail = "Prevents disabling app blockers or unlocking settings during an active focus session.",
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

                        FullWidthBlockerToggleRow(
                            title = "Block Websites in Browsers",
                            infoDetail = "Blocks distracting domains ($blacklistedSites) inside Chrome, Brave, Firefox, Samsung Browser, and Edge.",
                            enabled = blockBrowserWebsites,
                            isPermissionReady = isOsAccessibilityEnabled,
                            activeColor = FreeCyan,
                            onToggle = { wantEnabled ->
                                if (!wantEnabled) {
                                    guardWithStrictMode {
                                        blockBrowserWebsites = false
                                        prefs.edit().putBoolean(CoraminFocusAccessibilityService.KEY_BLOCK_BROWSER_WEBSITES, false).apply()
                                    }
                                } else {
                                    blockBrowserWebsites = true
                                    prefs.edit().putBoolean(CoraminFocusAccessibilityService.KEY_BLOCK_BROWSER_WEBSITES, true).apply()
                                }
                            }
                        )

                        // 1-Tap Real Wi-Fi, Private DNS & Router Admin Action Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    CoraminFocusAccessibilityService.openSystemWifiPanel(context)
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ElevatedBunker,
                                    contentColor = FreeCyan
                                ),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = "Wi-Fi Panel",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }

                            Button(
                                onClick = {
                                    CoraminFocusAccessibilityService.openPrivateDnsSettings(context, "family.adguard-dns.com")
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ElevatedBunker,
                                    contentColor = FreeGreen
                                ),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = "Private DNS",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }

                            Button(
                                onClick = {
                                    val targetIp = routerIp.ifBlank { detectedGatewayIp }
                                    CoraminFocusAccessibilityService.openRouterAdminPage(context, targetIp)
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ElevatedBunker,
                                    contentColor = WarningAmber
                                ),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = "Router Admin",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showAdvancedNetworkConfig = !showAdvancedNetworkConfig }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Advanced Study Hours & Router Rules",
                                style = MaterialTheme.typography.labelMedium,
                                color = FreeCyan,
                                fontWeight = FontWeight.Bold
                            )
                            Icon(
                                imageVector = if (showAdvancedNetworkConfig) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = null,
                                tint = FreeCyan,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        if (showAdvancedNetworkConfig) {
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
                                    label = { Text("Wi-Fi SSID") },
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

                            OutlinedTextField(
                                value = blacklistedApps,
                                onValueChange = { blacklistedApps = it },
                                label = { Text("Blocked Packages") },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("input_blacklisted_apps")
                            )

                            OutlinedTextField(
                                value = blacklistedSites,
                                onValueChange = { blacklistedSites = it },
                                label = { Text("Blocked Websites") },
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
                                    Toast.makeText(context, "Settings saved", Toast.LENGTH_SHORT).show()
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = FreeCyan,
                                    contentColor = ObsidianBlack
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("btn_save_router_config")
                            ) {
                                Icon(imageVector = Icons.Default.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(text = "Save Settings", fontWeight = FontWeight.Bold)
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Automation Script Export",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = SteelSlate
                                )
                                Text(
                                    text = if (showExportCodePreview) "Hide" else "Show",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = FreeCyan,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.clickable { showExportCodePreview = !showExportCodePreview }
                                )
                            }

                            if (showExportCodePreview) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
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
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth().testTag("generated_script_box")
                                ) {
                                    Text(
                                        text = generatedScript.take(1200),
                                        fontFamily = JetBrainsMonoFontFamily,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SteelSlate,
                                        modifier = Modifier.padding(12.dp).horizontalScroll(rememberScrollState())
                                    )
                                }
                                Button(
                                    onClick = {
                                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                        clipboard?.setPrimaryClip(ClipData.newPlainText("Coramin_Script", generatedScript))
                                        Toast.makeText(context, "Copied to clipboard", Toast.LENGTH_SHORT).show()
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = ElevatedBunker, contentColor = FreeCyan),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth().testTag("btn_copy_generated_script")
                                ) {
                                    Icon(imageVector = Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(text = "Copy Script", fontWeight = FontWeight.Bold)
                                }
                            } else {
                                Box(modifier = Modifier.testTag("generated_script_box"))
                            }
                        } else {
                            Box(modifier = Modifier.testTag("generated_script_box"))
                        }
                    }
                }
        }
    }

    // Live Custom Motivational Video + Warning Preview Modal
    if (showVideoPreviewDialog) {
        val currentCfg = com.example.video.MotivationVideoManager.loadConfig(context)
        AlertDialog(
            onDismissRequest = { showVideoPreviewDialog = false },
            containerColor = BunkerSurface,
            shape = RoundedCornerShape(22.dp),
            title = {
                Text(
                    text = "⚠️ Focus Distraction Alert",
                    style = MaterialTheme.typography.titleMedium,
                    color = LockdownRed,
                    fontWeight = FontWeight.ExtraBold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = motivationWarningText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TerminalWhite
                    )
                    if (currentCfg.hasCustomVideoFile && !currentCfg.localFilePath.isNullOrBlank()) {
                        Surface(
                            color = ObsidianBlack,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .size(width = 300.dp, height = 200.dp)
                                .border(1.5.dp, WarningAmber, RoundedCornerShape(14.dp))
                        ) {
                            androidx.compose.ui.viewinterop.AndroidView(
                                factory = { ctx ->
                                    android.widget.VideoView(ctx).apply {
                                        setVideoPath(currentCfg.localFilePath)
                                        setOnPreparedListener { mp ->
                                            mp.isLooping = true
                                            start()
                                        }
                                        start()
                                    }
                                },
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    } else {
                        Surface(
                            color = ObsidianBlack.copy(alpha = 0.7f),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, WarningAmber, RoundedCornerShape(14.dp))
                        ) {
                            Text(
                                text = "🎬 No custom video selected yet. Tap 'Select Video' to pick a motivational video from your phone.",
                                style = MaterialTheme.typography.bodySmall,
                                color = WarningAmber,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { showVideoPreviewDialog = false },
                    colors = ButtonDefaults.buttonColors(containerColor = FreeGreen, contentColor = ObsidianBlack),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Return to Study", fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

@Composable
private fun BlockerSegmentTab(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = if (selected) ElevatedBunker else Color.Transparent,
        shape = RoundedCornerShape(10.dp),
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) FreeCyan else SteelSlate,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) TerminalWhite else SteelSlate,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun InstalledAppBlockerRow(
    app: InstalledAppItem,
    onToggleBlock: (Boolean) -> Unit
) {
    Surface(
        color = if (app.isBlocked) LockdownRed.copy(alpha = 0.08f) else ObsidianBlack.copy(alpha = 0.55f),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = if (app.isBlocked) LockdownRed.copy(alpha = 0.35f) else BorderHairline,
                shape = RoundedCornerShape(14.dp)
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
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
                            .size(30.dp)
                            .clip(RoundedCornerShape(8.dp))
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(ElevatedBunker),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Apps,
                            contentDescription = null,
                            tint = FreeCyan,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Text(
                    text = app.appName,
                    style = MaterialTheme.typography.titleSmall,
                    color = TerminalWhite,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                if (app.usageMinutesToday > 0) {
                    Surface(
                        color = ElevatedBunker,
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            text = "${app.usageMinutesToday}m",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (app.usageMinutesToday >= 30) WarningAmber else SteelSlate,
                            fontSize = 10.sp,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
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
    infoDetail: String,
    isGranted: Boolean,
    buttonText: String,
    onClick: () -> Unit
) {
    var showDetail by remember { mutableStateOf(false) }

    Surface(
        color = if (isGranted) FreeGreen.copy(alpha = 0.08f) else ObsidianBlack.copy(alpha = 0.6f),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                1.dp,
                if (isGranted) FreeGreen.copy(alpha = 0.35f) else WarningAmber.copy(alpha = 0.35f),
                RoundedCornerShape(12.dp)
            )
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = stepTitle,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isGranted) FreeGreen else TerminalWhite,
                        fontWeight = FontWeight.Bold
                    )
                    Icon(
                        imageVector = Icons.Outlined.Info,
                        contentDescription = "Info",
                        tint = SteelSlate,
                        modifier = Modifier
                            .size(14.dp)
                            .clickable { showDetail = !showDetail }
                    )
                }
                Button(
                    onClick = onClick,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isGranted) ElevatedBunker else WarningAmber,
                        contentColor = if (isGranted) FreeGreen else ObsidianBlack
                    ),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = buttonText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            AnimatedVisibility(visible = showDetail) {
                Text(
                    text = infoDetail,
                    style = MaterialTheme.typography.bodySmall,
                    color = SteelSlate,
                    fontSize = 11.sp,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }
    }
}

/**
 * Executive Single-Line Switch Row:
 * Hides all subtitle clutter behind a tiny `ⓘ` icon!
 */
@Composable
private fun FullWidthBlockerToggleRow(
    title: String,
    infoDetail: String,
    enabled: Boolean,
    isPermissionReady: Boolean,
    activeColor: Color = LockdownRed,
    onToggle: (Boolean) -> Unit
) {
    var showDetail by remember { mutableStateOf(false) }

    Surface(
        color = if (enabled) activeColor.copy(alpha = 0.08f) else ObsidianBlack.copy(alpha = 0.5f),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = if (enabled) activeColor.copy(alpha = 0.35f) else BorderHairline,
                shape = RoundedCornerShape(14.dp)
            )
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.Block,
                        contentDescription = null,
                        tint = if (enabled) activeColor else SteelSlate,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        color = TerminalWhite,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .clip(CircleShape)
                            .clickable { showDetail = !showDetail },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = "Details",
                            tint = if (showDetail) activeColor else SteelSlate.copy(alpha = 0.7f),
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
                Switch(
                    checked = enabled,
                    onCheckedChange = onToggle,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = ObsidianBlack,
                        checkedTrackColor = activeColor
                    )
                )
            }

            AnimatedVisibility(visible = showDetail || (enabled && !isPermissionReady)) {
                Text(
                    text = if (enabled && !isPermissionReady) {
                        "⚠️ Tap OS Blocker Permissions above to activate blocking."
                    } else {
                        infoDetail
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (enabled && !isPermissionReady) WarningAmber else SteelSlate,
                    fontSize = 11.sp,
                    modifier = Modifier.padding(top = 4.dp, bottom = 2.dp)
                )
            }
        }
    }
}

@Composable
private fun BlockerOptionMenuCard(
    optionNumber: String,
    title: String,
    subtitle: String,
    badgeText: String,
    badgeColor: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accentColor: Color,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        color = BunkerSurface,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .border(1.dp, accentColor.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(accentColor.copy(alpha = 0.14f))
                        .border(1.dp, accentColor.copy(alpha = 0.4f), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = accentColor,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "$optionNumber. $title",
                        style = MaterialTheme.typography.titleSmall,
                        color = TerminalWhite,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = SteelSlate,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    color = badgeColor.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall,
                        color = badgeColor,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Text(
                    text = "➔",
                    style = MaterialTheme.typography.titleSmall,
                    color = accentColor,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun CustomizableScheduleSlotRow(
    title: String,
    startMinuteOfDay: Int,
    endMinuteOfDay: Int,
    enabled: Boolean,
    onToggle: (Boolean) -> Unit,
    onSaveCustomWindow: (Int, Int) -> Unit
) {
    var showTimeEditor by remember { mutableStateOf(false) }
    var startHrInput by remember(startMinuteOfDay) { mutableStateOf((startMinuteOfDay / 60).toString()) }
    var startMinInput by remember(startMinuteOfDay) { mutableStateOf(String.format(java.util.Locale.US, "%02d", startMinuteOfDay % 60)) }
    var endHrInput by remember(endMinuteOfDay) { mutableStateOf((endMinuteOfDay / 60).toString()) }
    var endMinInput by remember(endMinuteOfDay) { mutableStateOf(String.format(java.util.Locale.US, "%02d", endMinuteOfDay % 60)) }

    val formattedWindow = CoraminFocusAccessibilityService.formatMinuteWindow12h(startMinuteOfDay, endMinuteOfDay)

    Surface(
        color = ObsidianBlack.copy(alpha = 0.55f),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, if (showTimeEditor) FreeCyan.copy(alpha = 0.5f) else BorderHairline, RoundedCornerShape(14.dp))
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { showTimeEditor = !showTimeEditor },
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Schedule,
                            contentDescription = null,
                            tint = if (enabled) FreeGreen else SteelSlate,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleSmall,
                            color = TerminalWhite,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            color = ElevatedBunker,
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = "⏰ $formattedWindow (Edit)",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (enabled) FreeCyan else SteelSlate,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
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

            AnimatedVisibility(visible = showTimeEditor) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Enter start and end time in 24-hour format (e.g., 2 PM = 14, 8 PM = 20):",
                        style = MaterialTheme.typography.labelSmall,
                        color = SteelSlate,
                        fontSize = 10.sp
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedTextField(
                            value = startHrInput,
                            onValueChange = { startHrInput = it.filter { ch -> ch.isDigit() }.take(2) },
                            label = { Text("Start Hr") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = startMinInput,
                            onValueChange = { startMinInput = it.filter { ch -> ch.isDigit() }.take(2) },
                            label = { Text("Start Min") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = endHrInput,
                            onValueChange = { endHrInput = it.filter { ch -> ch.isDigit() }.take(2) },
                            label = { Text("End Hr") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = endMinInput,
                            onValueChange = { endMinInput = it.filter { ch -> ch.isDigit() }.take(2) },
                            label = { Text("End Min") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = { showTimeEditor = false }) {
                            Text("Cancel", color = SteelSlate)
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Button(
                            onClick = {
                                val sH = (startHrInput.toIntOrNull() ?: 6).coerceIn(0, 23)
                                val sM = (startMinInput.toIntOrNull() ?: 0).coerceIn(0, 59)
                                val eH = (endHrInput.toIntOrNull() ?: 8).coerceIn(0, 23)
                                val eM = (endMinInput.toIntOrNull() ?: 0).coerceIn(0, 59)
                                onSaveCustomWindow(sH * 60 + sM, eH * 60 + eM)
                                showTimeEditor = false
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = FreeCyan,
                                contentColor = ObsidianBlack
                            ),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Save Time", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
