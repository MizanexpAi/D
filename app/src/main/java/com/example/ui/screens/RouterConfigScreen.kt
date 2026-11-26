package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloat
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AllInclusive
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Headset
import androidx.compose.material.icons.filled.HourglassEmpty
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Router
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SlowMotionVideo
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.WbTwilight
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.WifiOff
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
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.example.R
import com.example.data.CycleMode
import com.example.data.LockPhase
import com.example.data.SystemConfigState
import com.example.scripts.HardBlockScriptGenerator
import com.example.service.CoraminFocusAccessibilityService
import com.example.service.InstalledAppItem
import com.example.ui.components.AnimeArtActionButton
import com.example.ui.components.AnimeEmblemType
import com.example.ui.components.AnimeVectorSigil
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
    val prefs = remember {
        context.getSharedPreferences("coramin_os_prefs", Context.MODE_PRIVATE).also {
            CoraminFocusAccessibilityService.ensureV5BlockerStateMigrated(it)
        }
    }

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
        mutableStateOf(prefs.getBoolean(CoraminFocusAccessibilityService.KEY_STRICT_MODE, false))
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
    var blockFreeFireGames by remember {
        mutableStateOf(prefs.getBoolean(CoraminFocusAccessibilityService.KEY_BLOCK_FREE_FIRE_GAMES, true))
    }
    var lockDigitalWellbeingApp by remember {
        mutableStateOf(prefs.getBoolean(CoraminFocusAccessibilityService.KEY_LOCK_DIGITAL_WELLBEING_APP, false))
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
    var morningSubject by remember {
        mutableStateOf(prefs.getString(CoraminFocusAccessibilityService.KEY_MORNING_SUBJECT, "").orEmpty())
    }
    var afternoonSubject by remember {
        mutableStateOf(prefs.getString(CoraminFocusAccessibilityService.KEY_AFTERNOON_SUBJECT, "").orEmpty())
    }
    var nightSubject by remember {
        mutableStateOf(prefs.getString(CoraminFocusAccessibilityService.KEY_NIGHT_SUBJECT, "").orEmpty())
    }
    var alwaysEnforceBlocker by remember {
        mutableStateOf(prefs.getBoolean(CoraminFocusAccessibilityService.KEY_ALWAYS_ENFORCE_BLOCKER, false))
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
    var isOsAccessibilityMalfunctioning by remember {
        mutableStateOf(CoraminFocusAccessibilityService.isAccessibilityServiceMalfunctioning(context))
    }
    var isAntiUninstallAdminActive by remember {
        mutableStateOf(com.example.service.CoraminDeviceAdminReceiver.isAntiUninstallActive(context))
    }
    var isDeviceOwnerActive by remember {
        mutableStateOf(com.example.service.CoraminDeviceAdminReceiver.isDeviceOwnerActive(context))
    }
    var pendingHardLockDays by remember { mutableStateOf<Int?>(null) }
    var isBatteryUnrestricted by remember {
        mutableStateOf(com.example.service.CoraminDeviceAdminReceiver.isIgnoringBatteryOptimizations(context))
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

    var previewSpecificVideoPath by remember { mutableStateOf<String?>(null) }
    var preventWifiOffHomeBypass by remember {
        mutableStateOf(prefs.getBoolean(CoraminFocusAccessibilityService.KEY_PREVENT_WIFI_OFF_HOME_BYPASS, true))
    }
    var isLocationWifiScanGranted by remember {
        mutableStateOf(
            androidx.core.content.ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.ACCESS_FINE_LOCATION
            ) == android.content.pm.PackageManager.PERMISSION_GRANTED ||
                androidx.core.content.ContextCompat.checkSelfPermission(
                    context,
                    android.Manifest.permission.ACCESS_COARSE_LOCATION
                ) == android.content.pm.PackageManager.PERMISSION_GRANTED
        )
    }

    val wifiScanPermissionLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[android.Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[android.Manifest.permission.ACCESS_COARSE_LOCATION] == true
        isLocationWifiScanGranted = granted
        if (granted) {
            CoraminFocusAccessibilityService.saveHomeWifiNameAndBindCurrentNetwork(context)
            Toast.makeText(
                context,
                "✅ Home vs. Outside Wi-Fi Scan Permission Activated!",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    val pickMotivationVideoLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            val addedCount = com.example.video.MotivationVideoManager.importMultipleVideosFromUris(context, uris)
            if (addedCount > 0) {
                videoRefreshTick++
                Toast.makeText(
                    context,
                    "✅ $addedCount video(s) added to Motivation Playlist!",
                    Toast.LENGTH_SHORT
                ).show()
            } else {
                Toast.makeText(context, "Could not load video file(s)", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val isBlockerPermissionReady = isUsageAccessGranted || isOsAccessibilityEnabled
    var showPermissionsExpanded by remember { mutableStateOf(false) }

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
        blockFreeFireGames,
        lockDigitalWellbeingApp,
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
                isOsAccessibilityMalfunctioning = CoraminFocusAccessibilityService.isAccessibilityServiceMalfunctioning(context)
                if (isOsAccessibilityMalfunctioning) {
                    showPermissionsExpanded = true
                }
                isAntiUninstallAdminActive = com.example.service.CoraminDeviceAdminReceiver.isAntiUninstallActive(context)
                isDeviceOwnerActive = com.example.service.CoraminDeviceAdminReceiver.isDeviceOwnerActive(context)
                isBatteryUnrestricted = com.example.service.CoraminDeviceAdminReceiver.isIgnoringBatteryOptimizations(context)
                com.example.service.CoraminDeviceAdminReceiver.syncOsLevelProtection(context)
                is30DayHardLockActive = CoraminFocusAccessibilityService.getMaxActiveLockUntilEpochMs(prefs) > System.currentTimeMillis()
                hardLockRemainingLabel = CoraminFocusAccessibilityService.getRemainingHardLockLabel(prefs)
                totalBlockedIntercepts = prefs.getInt(CoraminFocusAccessibilityService.KEY_TOTAL_BLOCKED_INTERCEPTS, 0)
                installedAppsRefreshTick++
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val guardWithStrictMode: (() -> Unit) -> Unit = { action ->
        if (CoraminFocusAccessibilityService.getMaxActiveLockUntilEpochMs(prefs) > System.currentTimeMillis()) {
            val rem = CoraminFocusAccessibilityService.getRemainingHardLockLabel(prefs)
            Toast.makeText(
                context,
                "🔒 Lock Period Active ($rem)! Cannot unlock settings or uninstall before the lock period ends.",
                Toast.LENGTH_LONG
            ).show()
        } else if (strictPinLockActive &&
            CoraminFocusAccessibilityService.isFocusLockOrScheduleActive(prefs, context)
        ) {
            Toast.makeText(
                context,
                "🔒 Study Hours Active at Home! Wait for Non-Study Hours or 3m Break to change settings.",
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
    val liveDetectedWifiSsid = remember(installedAppsRefreshTick) {
        CoraminFocusAccessibilityService.getLiveConnectedWifiSsid(context)
    }
    var homeWifiOnlyMode by remember {
        mutableStateOf(prefs.getBoolean(CoraminFocusAccessibilityService.KEY_HOME_WIFI_ONLY_MODE, true))
    }
    var savedHomeWifiSsid by remember {
        mutableStateOf(
            prefs.getString(CoraminFocusAccessibilityService.KEY_SAVED_HOME_WIFI_SSID, "")
                ?.trim()
                .orEmpty()
        )
    }
    var homeWifiNameInput by remember(savedHomeWifiSsid, liveDetectedWifiSsid) {
        mutableStateOf(
            when {
                savedHomeWifiSsid.isNotBlank() -> savedHomeWifiSsid
                liveDetectedWifiSsid.isNotBlank() -> liveDetectedWifiSsid
                routerSsid.isNotBlank() -> routerSsid
                else -> "Home_WiFi"
            }
        )
    }
    var savedHomeGatewayIp by remember {
        mutableStateOf(prefs.getString(CoraminFocusAccessibilityService.KEY_SAVED_HOME_GATEWAY_IP, "") ?: "")
    }
    val isCurrentlyAtHome = remember(isLiveWifiOnline, detectedGatewayIp, savedHomeWifiSsid, savedHomeGatewayIp, installedAppsRefreshTick) {
        CoraminFocusAccessibilityService.isCurrentlyAtHomeOnWifi(context, prefs)
    }
    var blockBrowserWebsites by remember {
        mutableStateOf(prefs.getBoolean(CoraminFocusAccessibilityService.KEY_BLOCK_BROWSER_WEBSITES, false))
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
        // 1. Flagship Shadow Guardian Shield Hero Card matching Video 1 (00:01 & 00:35)
        val heroAccent = when {
            is30DayHardLockActive -> LockdownRed
            lockPhase == LockPhase.HARD_LOCK_57M -> FreeCyan
            lockPhase == LockPhase.FREE_WINDOW_3M -> FreeGreen
            else -> WarningAmber
        }
        val heroShape = RoundedCornerShape(20.dp)
        Surface(
            color = Color.Transparent,
            shape = heroShape,
            modifier = Modifier
                .fillMaxWidth()
                .clip(heroShape)
                .border(
                    width = 1.4.dp,
                    brush = androidx.compose.ui.graphics.Brush.horizontalGradient(
                        colors = listOf(
                            heroAccent,
                            FreeCyan.copy(alpha = 0.65f),
                            WarningAmber.copy(alpha = 0.65f)
                        )
                    ),
                    shape = heroShape
                )
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                Image(
                    painter = painterResource(id = R.drawable.img_anime_shield_guardian_1794710545722),
                    contentDescription = "Anime Barrier Shield Guardian",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize()
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            androidx.compose.ui.graphics.Brush.verticalGradient(
                                colors = listOf(
                                    ObsidianBlack.copy(alpha = 0.45f),
                                    ObsidianBlack.copy(alpha = 0.80f),
                                    BunkerSurface.copy(alpha = 0.95f)
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_anime_shield_guardian_1794710545722),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .border(1.2.dp, heroAccent, RoundedCornerShape(14.dp))
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "Coramin Shield",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TerminalWhite,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    val statusIcon = when {
                                        !isCurrentlyAtHome && homeWifiOnlyMode -> Icons.Default.WifiOff
                                        lockPhase == LockPhase.OUTSIDE_STUDY_HOURS -> Icons.Default.LockOpen
                                        lockPhase == LockPhase.FREE_WINDOW_3M -> Icons.Default.Timer
                                        else -> Icons.Default.Wifi
                                    }
                                    val statusLabel = when {
                                        !isCurrentlyAtHome && homeWifiOnlyMode -> "Outside"
                                        lockPhase == LockPhase.OUTSIDE_STUDY_HOURS -> "Free"
                                        lockPhase == LockPhase.FREE_WINDOW_3M -> "3m Break"
                                        else -> "Home Lock"
                                    }
                                    Icon(
                                        imageVector = statusIcon,
                                        contentDescription = statusLabel,
                                        tint = heroAccent,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = statusLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SteelSlate,
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        Surface(
                            color = ObsidianBlack.copy(alpha = 0.82f),
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.border(1.dp, heroAccent, RoundedCornerShape(50))
                        ) {
                            Text(
                                text = if (is30DayHardLockActive) hardLockRemainingLabel else if (strictPinLockActive) "PIN" else "ON",
                                fontFamily = JetBrainsMonoFontFamily,
                                color = heroAccent,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.5.sp,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val heroTiles = listOf(
                            Triple(Icons.Default.Block to "Blocked", "$totalBlockedIntercepts", FreeCyan),
                            Triple(Icons.Default.Timer to "Screen", "${totalPhoneScreenTimeMins / 60}h ${totalPhoneScreenTimeMins % 60}m", FreeGreen),
                            Triple(
                                (if (isCurrentlyAtHome) Icons.Default.Wifi else Icons.Default.WifiOff) to "Zone",
                                if (isCurrentlyAtHome) "Home" else "Away",
                                WarningAmber
                            )
                        )
                        heroTiles.forEach { (iconAndLabel, value, color) ->
                            val (tileIcon, tileLabel) = iconAndLabel
                            val tileShape = RoundedCornerShape(12.dp)
                            Surface(
                                color = ObsidianBlack.copy(alpha = 0.80f),
                                shape = tileShape,
                                modifier = Modifier
                                    .weight(1f)
                                    .border(1.dp, color.copy(alpha = 0.45f), tileShape)
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = value,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.5.sp,
                                        color = color,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Icon(
                                            imageVector = tileIcon,
                                            contentDescription = tileLabel,
                                            tint = color,
                                            modifier = Modifier.size(11.dp)
                                        )
                                        Text(
                                            text = tileLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontSize = 10.sp,
                                            color = SteelSlate,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Flagship 3-Tab Segmented Control Dock (Block Apps | Schedules | Strict & Lock)
        val tabBarShape = RoundedCornerShape(16.dp)
        Surface(
            color = ObsidianBlack.copy(alpha = 0.85f),
            shape = tabBarShape,
            shadowElevation = 4.dp,
            modifier = Modifier
                .fillMaxWidth()
                .border(
                    width = 1.dp,
                    brush = androidx.compose.ui.graphics.Brush.horizontalGradient(
                        colors = listOf(
                            FreeCyan.copy(alpha = 0.35f),
                            BorderHairline,
                            WarningAmber.copy(alpha = 0.35f)
                        )
                    ),
                    shape = tabBarShape
                )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(5.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                BlockerSegmentTab(
                    title = "Block Apps",
                    icon = Icons.Default.Shield,
                    accent = FreeCyan,
                    selected = selectedBlockerTab == 0,
                    onClick = { selectedBlockerTab = 0 },
                    modifier = Modifier.weight(1f)
                )
                BlockerSegmentTab(
                    title = "Schedules",
                    icon = Icons.Default.Schedule,
                    accent = FreeGreen,
                    selected = selectedBlockerTab == 1,
                    onClick = { selectedBlockerTab = 1 },
                    modifier = Modifier.weight(1f)
                )
                BlockerSegmentTab(
                    title = "Strict & Lock",
                    icon = Icons.Default.Lock,
                    accent = WarningAmber,
                    selected = selectedBlockerTab == 2,
                    onClick = { selectedBlockerTab = 2 },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (selectedBlockerTab == 0) {
                // TAB 0: OS PERMISSIONS + WELLBEING LIVE BAR + SOCIAL SHIELD + INSTALLED APPS

                val grantedPermCount = listOf(
                    isUsageAccessGranted,
                    isOverlayGranted,
                    isOsAccessibilityEnabled,
                    isAntiUninstallAdminActive
                ).count { it }
                val allPermissionsReady = grantedPermCount == 4

                Surface(
                    color = BunkerSurface,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            1.dp,
                            if (allPermissionsReady) FreeGreen.copy(alpha = 0.4f)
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
                                    imageVector = if (allPermissionsReady) Icons.Default.CheckCircle else Icons.Default.Security,
                                    contentDescription = null,
                                    tint = if (allPermissionsReady) FreeGreen else WarningAmber,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Permissions ($grantedPermCount/4)",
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
                                    color = if (allPermissionsReady) FreeGreen.copy(alpha = 0.16f) else FreeCyan.copy(alpha = 0.16f),
                                    shape = RoundedCornerShape(50)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    ) {
                                        AnimeVectorSigil(
                                            emblem = if (allPermissionsReady) AnimeEmblemType.KATANA_RAID else AnimeEmblemType.AEGIS_SHIELD,
                                            tint = if (allPermissionsReady) FreeGreen else FreeCyan,
                                            modifier = Modifier.size(11.dp)
                                        )
                                        Text(
                                            text = if (allPermissionsReady) "Ready" else "$grantedPermCount/4",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (allPermissionsReady) FreeGreen else FreeCyan,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 10.sp
                                        )
                                    }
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
                                    stepTitle = "Usage",
                                    leadingIcon = Icons.Default.BarChart,
                                    infoDetail = "Enables read-only Digital Wellbeing telemetry (Screen Time, Unlocks) and standard foreground app blocking.",
                                    isGranted = isUsageAccessGranted,
                                    buttonText = if (isUsageAccessGranted) "Done" else "Allow",
                                    onClick = { CoraminFocusAccessibilityService.openUsageAccessSettings(context) }
                                )
                                PermissionStepRow(
                                    stepTitle = "Overlay",
                                    leadingIcon = Icons.Default.Layers,
                                    infoDetail = "Required to display the full-screen motivational video and focus lock shield over blocked apps.",
                                    isGranted = isOverlayGranted,
                                    buttonText = if (isOverlayGranted) "Done" else "Allow",
                                    onClick = { CoraminFocusAccessibilityService.openOverlaySettings(context) }
                                )
                                PermissionStepRow(
                                    stepTitle = if (isOsAccessibilityMalfunctioning) {
                                        "Accessibility"
                                    } else {
                                        "Accessibility"
                                    },
                                    leadingIcon = Icons.Default.AccessibilityNew,
                                    infoDetail = if (isOsAccessibilityMalfunctioning) {
                                        "After an APK update, Android/ColorOS pauses Accessibility ('Not working'). Tap 'Re-Bind', turn Coramin OS OFF then ON once to restore."
                                    } else {
                                        "Event-driven OS hook (0% CPU when idle). Catches Free Fire, Shorts, Reels, and Settings tamper attempts."
                                    },
                                    isGranted = isOsAccessibilityEnabled,
                                    buttonText = when {
                                        isOsAccessibilityEnabled -> "Done"
                                        isOsAccessibilityMalfunctioning -> "Re-Bind"
                                        else -> "Enable"
                                    },
                                    onClick = {
                                        if (isOsAccessibilityMalfunctioning) {
                                            Toast.makeText(
                                                context,
                                                "🔄 Coramin OS একবার OFF করে আবার ON করুন ('Not working' ঠিক হয়ে যাবে)",
                                                Toast.LENGTH_LONG
                                            ).show()
                                        }
                                        CoraminFocusAccessibilityService.openAccessibilitySettings(context)
                                    }
                                )
                                PermissionStepRow(
                                    stepTitle = "Admin",
                                    leadingIcon = Icons.Default.AdminPanelSettings,
                                    infoDetail = "System-level DevicePolicyManager lock: Android OS itself blocks Home Screen uninstall with 0% battery drain.",
                                    isGranted = isAntiUninstallAdminActive,
                                    buttonText = if (isAntiUninstallAdminActive) "Active" else "Enable",
                                    onClick = {
                                        com.example.service.CoraminDeviceAdminReceiver.requestEnableAntiUninstall(context)
                                        isAntiUninstallAdminActive = com.example.service.CoraminDeviceAdminReceiver.isAntiUninstallActive(context)
                                        strictPinLockActive = true
                                    }
                                )
                            }
                        }
                    }
                }

                // UNIFIED APP SHIELD — SINGLE CARD WITH CATEGORY SHORTCUTS + APP LOGO GRID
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
                        val blockedCount = installedApps.count { it.isBlocked } +
                            listOf(blockYoutubeShorts, lockDigitalWellbeingApp).count { it }

                        ProfessionalSectionHeader(
                            title = "App Shield (${installedApps.size})",
                            infoText = "Single unified app blocker grid. Tap any category or app logo to block or unblock it instantly.",
                            leadingIcon = Icons.Default.Shield,
                            accentColor = FreeCyan,
                            badgeText = "$blockedCount Blocked",
                            badgeColor = if (blockedCount > 0) LockdownRed else SteelSlate,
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

                        // Compact 3-chip Special Category Row (Games Pack, YT Shorts, Wellbeing Guard)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            QuickShieldLogoTile(
                                label = "Games",
                                icon = Icons.Default.SportsEsports,
                                brandAccent = WarningAmber,
                                blocked = blockFreeFireGames,
                                onClick = {
                                    val wantOn = !blockFreeFireGames
                                    if (!wantOn) {
                                        guardWithStrictMode {
                                            blockFreeFireGames = false
                                            CoraminFocusAccessibilityService.setCategoryToggleBlocked(
                                                context = context,
                                                prefKey = CoraminFocusAccessibilityService.KEY_BLOCK_FREE_FIRE_GAMES,
                                                packages = CoraminFocusAccessibilityService.FREE_FIRE_AND_GAME_PACKAGES,
                                                blocked = false
                                            )
                                            installedAppsRefreshTick++
                                            Toast.makeText(context, "Games Unblocked", Toast.LENGTH_SHORT).show()
                                        }
                                    } else {
                                        blockFreeFireGames = true
                                        CoraminFocusAccessibilityService.setCategoryToggleBlocked(
                                            context = context,
                                            prefKey = CoraminFocusAccessibilityService.KEY_BLOCK_FREE_FIRE_GAMES,
                                            packages = CoraminFocusAccessibilityService.FREE_FIRE_AND_GAME_PACKAGES,
                                            blocked = true
                                        )
                                        installedAppsRefreshTick++
                                        Toast.makeText(context, "Games Blocked", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            )

                            QuickShieldLogoTile(
                                label = "YT Shorts",
                                icon = Icons.Default.SlowMotionVideo,
                                brandAccent = LockdownRed,
                                blocked = blockYoutubeShorts,
                                onClick = {
                                    val wantOn = !blockYoutubeShorts
                                    if (!wantOn) {
                                        guardWithStrictMode {
                                            blockYoutubeShorts = false
                                            prefs.edit().putBoolean(CoraminFocusAccessibilityService.KEY_BLOCK_YOUTUBE_SHORTS, false).apply()
                                            Toast.makeText(context, "YT Shorts Unblocked", Toast.LENGTH_SHORT).show()
                                        }
                                    } else {
                                        blockYoutubeShorts = true
                                        prefs.edit().putBoolean(CoraminFocusAccessibilityService.KEY_BLOCK_YOUTUBE_SHORTS, true).apply()
                                        Toast.makeText(context, "YT Shorts Blocked", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            )

                            QuickShieldLogoTile(
                                label = "Digital Wellbeing",
                                icon = Icons.Default.HourglassEmpty,
                                brandAccent = FreeGreen,
                                blocked = lockDigitalWellbeingApp,
                                onClick = {
                                    val wantOn = !lockDigitalWellbeingApp
                                    if (!wantOn) {
                                        guardWithStrictMode {
                                            lockDigitalWellbeingApp = false
                                            CoraminFocusAccessibilityService.setCategoryToggleBlocked(
                                                context = context,
                                                prefKey = CoraminFocusAccessibilityService.KEY_LOCK_DIGITAL_WELLBEING_APP,
                                                packages = CoraminFocusAccessibilityService.DIGITAL_WELLBEING_PACKAGES,
                                                blocked = false
                                            )
                                            installedAppsRefreshTick++
                                            Toast.makeText(context, "Digital Wellbeing Unlocked", Toast.LENGTH_SHORT).show()
                                        }
                                    } else {
                                        lockDigitalWellbeingApp = true
                                        CoraminFocusAccessibilityService.setCategoryToggleBlocked(
                                            context = context,
                                            prefKey = CoraminFocusAccessibilityService.KEY_LOCK_DIGITAL_WELLBEING_APP,
                                            packages = CoraminFocusAccessibilityService.DIGITAL_WELLBEING_PACKAGES,
                                            blocked = true
                                        )
                                        installedAppsRefreshTick++
                                        Toast.makeText(context, "Digital Wellbeing Locked", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }

                        OutlinedTextField(
                            value = appSearchQuery,
                            onValueChange = { appSearchQuery = it },
                            placeholder = { Text("Search...") },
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
                            filteredApps.take(20)
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            visibleApps.chunked(5).forEach { rowApps ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    rowApps.forEach { appItem ->
                                        InstalledAppLogoTile(
                                            app = appItem,
                                            onClick = {
                                                val wantBlocked = !appItem.isBlocked
                                                if (!wantBlocked && appItem.isOneWayLocked) {
                                                    Toast.makeText(
                                                        context,
                                                        "🔒 ${appItem.appName} (${appItem.oneWayLockRemainingLabel})",
                                                        Toast.LENGTH_SHORT
                                                    ).show()
                                                    return@InstalledAppLogoTile
                                                }
                                                val applyToggle = {
                                                    CoraminFocusAccessibilityService.setPackageBlocked(
                                                        context = context,
                                                        packageName = appItem.packageName,
                                                        blocked = wantBlocked
                                                    )
                                                    blacklistedApps = CoraminFocusAccessibilityService.getBlockedPackagesSet(prefs).joinToString(", ")
                                                    when (appItem.packageName) {
                                                        "com.google.android.youtube" -> blockYoutubeFullApp = wantBlocked
                                                        "com.instagram.android" -> blockInstagramReels = wantBlocked
                                                        "com.zhiliaoapp.musically", "com.ss.android.ugc.trill" -> blockTikTokFeed = wantBlocked
                                                        "com.facebook.katana", "com.facebook.lite" -> blockFacebookWatch = wantBlocked
                                                        in CoraminFocusAccessibilityService.FREE_FIRE_AND_GAME_PACKAGES -> {
                                                            blockFreeFireGames = if (wantBlocked) {
                                                                true
                                                            } else {
                                                                prefs.getBoolean(
                                                                    CoraminFocusAccessibilityService.KEY_BLOCK_FREE_FIRE_GAMES,
                                                                    false
                                                                )
                                                            }
                                                        }
                                                    }
                                                    installedAppsRefreshTick++
                                                    Toast.makeText(
                                                        context,
                                                        if (wantBlocked) "${appItem.appName} Blocked" else "${appItem.appName} Unblocked",
                                                        Toast.LENGTH_SHORT
                                                    ).show()
                                                }
                                                if (!wantBlocked) {
                                                    guardWithStrictMode { applyToggle() }
                                                } else {
                                                    applyToggle()
                                                }
                                            },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    repeat(5 - rowApps.size) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }

                        if (filteredApps.size > 20 && appSearchQuery.isBlank()) {
                            TextButton(
                                onClick = { showAllInstalledApps = !showAllInstalledApps },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = if (showAllInstalledApps) "Show Less" else "All (${filteredApps.size})",
                                    color = FreeCyan,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
        }

        if (selectedBlockerTab == 1) {
                // TAB 1: COLLAPSIBLE ACCORDION CARDS (Study Window, Study Slots, 3/57 Guard)
                var studyWindowExpanded by remember { mutableStateOf(false) }
                var studySlotsExpanded by remember { mutableStateOf(true) }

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
                            title = "Study Window",
                            infoText = "Customize your daily active study start and end time in 24-hour format (e.g., 06:00 to 23:00) and tap Save.",
                            leadingIcon = Icons.Default.Schedule,
                            accentColor = FreeGreen,
                            badgeText = CoraminFocusAccessibilityService.formatMinuteWindow12h(masterStartMin, masterEndMin),
                            badgeColor = FreeGreen,
                            onHeaderClick = { studyWindowExpanded = !studyWindowExpanded },
                            trailingContent = {
                                Icon(
                                    imageVector = if (studyWindowExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                    contentDescription = if (studyWindowExpanded) "Collapse" else "Expand",
                                    tint = FreeGreen,
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clickable { studyWindowExpanded = !studyWindowExpanded }
                                )
                            }
                        )

                        AnimatedVisibility(visible = studyWindowExpanded) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                FullWidthBlockerToggleRow(
                                    title = if (!alwaysEnforceBlocker) "Schedule Mode" else "24/7 Mode",
                                    leadingIcon = if (!alwaysEnforceBlocker) Icons.Default.Schedule else Icons.Default.AllInclusive,
                                    infoDetail = "Switch freely anytime: OFF = Block only during Study Time schedules below • ON = Block 24/7 All Time.",
                                    enabled = alwaysEnforceBlocker,
                                    isPermissionReady = true,
                                    activeColor = WarningAmber,
                                    onToggle = { wantAlways ->
                                        alwaysEnforceBlocker = wantAlways
                                        prefs.edit()
                                            .putBoolean(CoraminFocusAccessibilityService.KEY_ALWAYS_ENFORCE_BLOCKER, wantAlways)
                                            .commit()
                                        CoraminFocusAccessibilityService.notifyScheduleUpdatedNow(context)
                                        Toast.makeText(
                                            context,
                                            if (wantAlways) "⚡ Switched to All Time (24/7) Mode" else "🕒 Switched to Study Time (Schedule) Mode",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                )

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
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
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

                                AnimeArtActionButton(
                                    title = "Save Window",
                                    subtitle = "Auto Unlock",
                                    artRes = R.drawable.img_btn_azure_raid_clean_1795603105025,
                                    accentColor = FreeGreen,
                                    emblem = AnimeEmblemType.KATANA_RAID,
                                    height = 46.dp,
                                    onClick = {
                                        alwaysEnforceBlocker = false
                                        prefs.edit()
                                            .putBoolean(CoraminFocusAccessibilityService.KEY_USE_MASTER_STUDY_WINDOW, true)
                                            .putBoolean(CoraminFocusAccessibilityService.KEY_ALWAYS_ENFORCE_BLOCKER, false)
                                            .commit()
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
                                        CoraminFocusAccessibilityService.notifyScheduleUpdatedNow(context)
                                        Toast.makeText(context, "Study Time Saved! Apps auto-lock during study hours & unlock after.", Toast.LENGTH_SHORT).show()
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }

                // Customizable Morning, Afternoon & Night Study Slots Card (Collapsible)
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
                        val activeSlotCount = listOf(morningScheduleEnabled, afternoonScheduleEnabled, nightScheduleEnabled).count { it }
                        ProfessionalSectionHeader(
                            title = "Study Slots",
                            infoText = "Tap the time badge on any slot below to customize your Morning, Afternoon, and Night study hours.",
                            leadingIcon = Icons.Default.Schedule,
                            accentColor = FreeCyan,
                            badgeText = "$activeSlotCount/3 Active",
                            badgeColor = if (activeSlotCount > 0) FreeGreen else SteelSlate,
                            onHeaderClick = { studySlotsExpanded = !studySlotsExpanded },
                            trailingContent = {
                                Icon(
                                    imageVector = if (studySlotsExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                    contentDescription = if (studySlotsExpanded) "Collapse" else "Expand",
                                    tint = FreeCyan,
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clickable { studySlotsExpanded = !studySlotsExpanded }
                                )
                            }
                        )

                        AnimatedVisibility(visible = studySlotsExpanded) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                CustomizableScheduleSlotRow(
                                    title = "Morning",
                                    subjectName = morningSubject,
                                    leadingIcon = Icons.Default.WbSunny,
                                    startMinuteOfDay = morningStartMin,
                                    endMinuteOfDay = morningEndMin,
                                    enabled = morningScheduleEnabled,
                                    onToggle = { wantOn ->
                                        morningScheduleEnabled = wantOn
                                        if (wantOn) alwaysEnforceBlocker = false
                                        prefs.edit()
                                            .putBoolean(CoraminFocusAccessibilityService.KEY_SCHEDULE_MORNING, wantOn)
                                            .apply {
                                                if (wantOn) putBoolean(CoraminFocusAccessibilityService.KEY_ALWAYS_ENFORCE_BLOCKER, false)
                                            }
                                            .commit()
                                        CoraminFocusAccessibilityService.notifyScheduleUpdatedNow(context)
                                    },
                                    onSaveCustomWindow = { newStart, newEnd, newSubject ->
                                        morningStartMin = newStart
                                        morningEndMin = newEnd
                                        morningSubject = newSubject.trim()
                                        morningScheduleEnabled = true
                                        alwaysEnforceBlocker = false
                                        prefs.edit()
                                            .putInt(CoraminFocusAccessibilityService.KEY_MORNING_START_MIN, newStart)
                                            .putInt(CoraminFocusAccessibilityService.KEY_MORNING_END_MIN, newEnd)
                                            .putString(CoraminFocusAccessibilityService.KEY_MORNING_SUBJECT, morningSubject)
                                            .putBoolean(CoraminFocusAccessibilityService.KEY_SCHEDULE_MORNING, true)
                                            .putBoolean(CoraminFocusAccessibilityService.KEY_ALWAYS_ENFORCE_BLOCKER, false)
                                            .commit()
                                        com.example.floating.FloatingBoardStore.syncStudySlotRoutine(
                                            context = context,
                                            slotKey = "MORNING",
                                            subjectName = morningSubject,
                                            startMinuteOfDay = newStart,
                                            endMinuteOfDay = newEnd
                                        )
                                        if (com.example.floating.FloatingBoardStore.isBoardActive.value) {
                                            com.example.floating.FloatingTaskBoardService.launchOrSync(context)
                                        }
                                        CoraminFocusAccessibilityService.notifyScheduleUpdatedNow(context)
                                        Toast.makeText(context, "✅ Morning study schedule updated!", Toast.LENGTH_SHORT).show()
                                    }
                                )

                                CustomizableScheduleSlotRow(
                                    title = "Afternoon",
                                    subjectName = afternoonSubject,
                                    leadingIcon = Icons.Default.WbTwilight,
                                    startMinuteOfDay = afternoonStartMin,
                                    endMinuteOfDay = afternoonEndMin,
                                    enabled = afternoonScheduleEnabled,
                                    onToggle = { wantOn ->
                                        afternoonScheduleEnabled = wantOn
                                        if (wantOn) alwaysEnforceBlocker = false
                                        prefs.edit()
                                            .putBoolean(CoraminFocusAccessibilityService.KEY_SCHEDULE_AFTERNOON, wantOn)
                                            .apply {
                                                if (wantOn) putBoolean(CoraminFocusAccessibilityService.KEY_ALWAYS_ENFORCE_BLOCKER, false)
                                            }
                                            .commit()
                                        CoraminFocusAccessibilityService.notifyScheduleUpdatedNow(context)
                                    },
                                    onSaveCustomWindow = { newStart, newEnd, newSubject ->
                                        afternoonStartMin = newStart
                                        afternoonEndMin = newEnd
                                        afternoonSubject = newSubject.trim()
                                        afternoonScheduleEnabled = true
                                        alwaysEnforceBlocker = false
                                        prefs.edit()
                                            .putInt(CoraminFocusAccessibilityService.KEY_AFTERNOON_START_MIN, newStart)
                                            .putInt(CoraminFocusAccessibilityService.KEY_AFTERNOON_END_MIN, newEnd)
                                            .putString(CoraminFocusAccessibilityService.KEY_AFTERNOON_SUBJECT, afternoonSubject)
                                            .putBoolean(CoraminFocusAccessibilityService.KEY_SCHEDULE_AFTERNOON, true)
                                            .putBoolean(CoraminFocusAccessibilityService.KEY_ALWAYS_ENFORCE_BLOCKER, false)
                                            .commit()
                                        com.example.floating.FloatingBoardStore.syncStudySlotRoutine(
                                            context = context,
                                            slotKey = "AFTERNOON",
                                            subjectName = afternoonSubject,
                                            startMinuteOfDay = newStart,
                                            endMinuteOfDay = newEnd
                                        )
                                        if (com.example.floating.FloatingBoardStore.isBoardActive.value) {
                                            com.example.floating.FloatingTaskBoardService.launchOrSync(context)
                                        }
                                        CoraminFocusAccessibilityService.notifyScheduleUpdatedNow(context)
                                        Toast.makeText(context, "✅ Afternoon study schedule updated!", Toast.LENGTH_SHORT).show()
                                    }
                                )

                                CustomizableScheduleSlotRow(
                                    title = "Night",
                                    subjectName = nightSubject,
                                    leadingIcon = Icons.Default.NightsStay,
                                    startMinuteOfDay = nightStartMin,
                                    endMinuteOfDay = nightEndMin,
                                    enabled = nightScheduleEnabled,
                                    onToggle = { wantOn ->
                                        nightScheduleEnabled = wantOn
                                        if (wantOn) alwaysEnforceBlocker = false
                                        prefs.edit()
                                            .putBoolean(CoraminFocusAccessibilityService.KEY_SCHEDULE_NIGHT, wantOn)
                                            .apply {
                                                if (wantOn) putBoolean(CoraminFocusAccessibilityService.KEY_ALWAYS_ENFORCE_BLOCKER, false)
                                            }
                                            .commit()
                                        CoraminFocusAccessibilityService.notifyScheduleUpdatedNow(context)
                                    },
                                    onSaveCustomWindow = { newStart, newEnd, newSubject ->
                                        nightStartMin = newStart
                                        nightEndMin = newEnd
                                        nightSubject = newSubject.trim()
                                        nightScheduleEnabled = true
                                        alwaysEnforceBlocker = false
                                        prefs.edit()
                                            .putInt(CoraminFocusAccessibilityService.KEY_NIGHT_START_MIN, newStart)
                                            .putInt(CoraminFocusAccessibilityService.KEY_NIGHT_END_MIN, newEnd)
                                            .putString(CoraminFocusAccessibilityService.KEY_NIGHT_SUBJECT, nightSubject)
                                            .putBoolean(CoraminFocusAccessibilityService.KEY_SCHEDULE_NIGHT, true)
                                            .putBoolean(CoraminFocusAccessibilityService.KEY_ALWAYS_ENFORCE_BLOCKER, false)
                                            .commit()
                                        com.example.floating.FloatingBoardStore.syncStudySlotRoutine(
                                            context = context,
                                            slotKey = "NIGHT",
                                            subjectName = nightSubject,
                                            startMinuteOfDay = newStart,
                                            endMinuteOfDay = newEnd
                                        )
                                        if (com.example.floating.FloatingBoardStore.isBoardActive.value) {
                                            com.example.floating.FloatingTaskBoardService.launchOrSync(context)
                                        }
                                        CoraminFocusAccessibilityService.notifyScheduleUpdatedNow(context)
                                        Toast.makeText(context, "✅ Night study schedule updated!", Toast.LENGTH_SHORT).show()
                                    }
                                )
                            }
                        }
                    }
                }

                // 3/57 Guard (Collapsible by default so Schedules tab looks clean & professional)
                com.example.ui.components.Doomscroll357GuardCard(initiallyExpanded = false)
        }

        if (selectedBlockerTab == 2) {
                // TAB 2: COLLAPSIBLE ACCORDION CARDS (Hard Lock, Anti-Uninstall, Motivation, Wi-Fi & Web)
                var hardLockExpanded by remember { mutableStateOf(false) }
                var antiUninstallExpanded by remember { mutableStateOf(false) }
                var motivationExpanded by remember { mutableStateOf(false) }
                var wifiWebExpanded by remember { mutableStateOf(true) }

                // 1. CUSTOM HARD LOCK CARD (Only custom days input + Lock button, no redundant 7/15/30 row)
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
                            title = "Hard Lock",
                            infoText = "Enter custom days (1–365) and tap Lock. Once activated, blocked apps cannot be unblocked until the countdown finishes.",
                            leadingIcon = Icons.Default.Lock,
                            accentColor = if (is30DayHardLockActive) LockdownRed else WarningAmber,
                            badgeText = if (is30DayHardLockActive) hardLockRemainingLabel else "Custom",
                            badgeColor = if (is30DayHardLockActive) LockdownRed else SteelSlate,
                            onHeaderClick = { hardLockExpanded = !hardLockExpanded },
                            trailingContent = {
                                Icon(
                                    imageVector = if (hardLockExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                    contentDescription = if (hardLockExpanded) "Collapse" else "Expand",
                                    tint = if (is30DayHardLockActive) LockdownRed else WarningAmber,
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clickable { hardLockExpanded = !hardLockExpanded }
                                )
                            }
                        )

                        AnimatedVisibility(visible = hardLockExpanded) {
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
                                        val days = (customLockDaysInput.toIntOrNull() ?: 7).coerceIn(1, 365)
                                        pendingHardLockDays = days
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = WarningAmber,
                                        contentColor = ObsidianBlack
                                    ),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Lock,
                                        contentDescription = null,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text("Lock", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                // 2. ANTI-UNINSTALL PROTECTION CARD (Collapsible)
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
                            title = "Anti-Uninstall",
                            infoText = "Enables Android Device Admin and Settings Guard so the app cannot be uninstalled or force-stopped during active locks.",
                            leadingIcon = Icons.Default.AdminPanelSettings,
                            accentColor = if (isAntiUninstallAdminActive) FreeGreen else WarningAmber,
                            badgeText = if (isAntiUninstallAdminActive) "Active" else "Off",
                            badgeColor = if (isAntiUninstallAdminActive) FreeGreen else WarningAmber,
                            onHeaderClick = { antiUninstallExpanded = !antiUninstallExpanded },
                            trailingContent = {
                                Icon(
                                    imageVector = if (antiUninstallExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                    contentDescription = if (antiUninstallExpanded) "Collapse" else "Expand",
                                    tint = if (isAntiUninstallAdminActive) FreeGreen else WarningAmber,
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clickable { antiUninstallExpanded = !antiUninstallExpanded }
                                )
                            }
                        )

                        AnimatedVisibility(visible = antiUninstallExpanded) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = {
                                        com.example.service.CoraminDeviceAdminReceiver.requestEnableAntiUninstall(context)
                                        isAntiUninstallAdminActive = com.example.service.CoraminDeviceAdminReceiver.isAntiUninstallActive(context)
                                        strictPinLockActive = true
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
                                    Icon(
                                        imageVector = if (isAntiUninstallAdminActive) Icons.Default.CheckCircle else Icons.Default.AdminPanelSettings,
                                        contentDescription = null,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = if (isAntiUninstallAdminActive) "Active" else "Enable",
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }

                // 3. CUSTOM MOTIVATIONAL VIDEO & VOICE WARNING CARD (Collapsible)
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
                            title = "Motivation",
                            infoText = "Add multiple motivational videos! Choose Every Entry (1st block shows Video #1, 2nd block shows Video #2...) or Hourly Rotation so a fresh video appears over time.",
                            leadingIcon = Icons.Default.Movie,
                            accentColor = FreeCyan,
                            badgeText = if (motivationVideoConfig.playlist.isNotEmpty()) {
                                "${motivationVideoConfig.playlist.size} Clips"
                            } else {
                                "Default"
                            },
                            badgeColor = if (motivationVideoConfig.playlist.isNotEmpty()) FreeGreen else SteelSlate,
                            onHeaderClick = { motivationExpanded = !motivationExpanded },
                            trailingContent = {
                                Icon(
                                    imageVector = if (motivationExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                    contentDescription = if (motivationExpanded) "Collapse" else "Expand",
                                    tint = FreeCyan,
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clickable { motivationExpanded = !motivationExpanded }
                                )
                            }
                        )

                        AnimatedVisibility(visible = motivationExpanded) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                FullWidthBlockerToggleRow(
                                    title = "Video Alert",
                                    leadingIcon = Icons.Default.Movie,
                                    infoDetail = if (motivationVideoConfig.playlist.isNotEmpty()) {
                                        "${motivationVideoConfig.playlist.size} video(s) queued • Next: ${motivationVideoConfig.displayName}"
                                    } else {
                                        "Add one or more motivational videos from your phone below."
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
                                    title = "Voice Alert",
                                    leadingIcon = Icons.Default.RecordVoiceOver,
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

                                // Rotation Schedule Selector: Every Entry (1 -> 2 -> 3) vs Hourly Rotation
                                Surface(
                                    color = ObsidianBlack.copy(alpha = 0.78f),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(1.dp, FreeCyan.copy(alpha = 0.38f), RoundedCornerShape(14.dp))
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "🔄 ভিডিও রোটেশন সিস্টেম (Video Rotation Mode)",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = FreeCyan,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            val isEveryEntry = motivationVideoConfig.rotationMode ==
                                                com.example.video.MotivationRotationMode.EVERY_ENTRY
                                            Surface(
                                                color = if (isEveryEntry) FreeCyan.copy(alpha = 0.22f) else ElevatedBunker,
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .border(
                                                        1.dp,
                                                        if (isEveryEntry) FreeCyan else BorderHairline,
                                                        RoundedCornerShape(10.dp)
                                                    )
                                                    .clickable {
                                                        com.example.video.MotivationVideoManager.setRotationMode(
                                                            context,
                                                            com.example.video.MotivationRotationMode.EVERY_ENTRY
                                                        )
                                                        videoRefreshTick++
                                                    }
                                            ) {
                                                Column(
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
                                                    horizontalAlignment = Alignment.CenterHorizontally
                                                ) {
                                                    Text(
                                                        text = "Every Entry (1→2→3)",
                                                        color = if (isEveryEntry) FreeCyan else TerminalWhite,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        fontSize = 10.5.sp,
                                                        maxLines = 1
                                                    )
                                                    Text(
                                                        text = "১ম বার ১টা, পরের বার আরেকটা",
                                                        color = SteelSlate,
                                                        fontSize = 9.sp,
                                                        maxLines = 1
                                                    )
                                                }
                                            }

                                            val isHourly = motivationVideoConfig.rotationMode ==
                                                com.example.video.MotivationRotationMode.HOURLY
                                            Surface(
                                                color = if (isHourly) FreeGreen.copy(alpha = 0.22f) else ElevatedBunker,
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .border(
                                                        1.dp,
                                                        if (isHourly) FreeGreen else BorderHairline,
                                                        RoundedCornerShape(10.dp)
                                                    )
                                                    .clickable {
                                                        com.example.video.MotivationVideoManager.setRotationMode(
                                                            context,
                                                            com.example.video.MotivationRotationMode.HOURLY
                                                        )
                                                        videoRefreshTick++
                                                    }
                                            ) {
                                                Column(
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
                                                    horizontalAlignment = Alignment.CenterHorizontally
                                                ) {
                                                    Text(
                                                        text = "Hourly (ঘণ্টা অনুযায়ী)",
                                                        color = if (isHourly) FreeGreen else TerminalWhite,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        fontSize = 10.5.sp,
                                                        maxLines = 1
                                                    )
                                                    Text(
                                                        text = "প্রতি ঘণ্টায় পরের ভিডিও আসবে",
                                                        color = SteelSlate,
                                                        fontSize = 9.sp,
                                                        maxLines = 1
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    AnimeArtActionButton(
                                        title = "+ Add Videos",
                                        subtitle = if (motivationVideoConfig.playlist.isEmpty()) "Select Multiple" else "${motivationVideoConfig.playlist.size} in Queue",
                                        artRes = R.drawable.img_btn_azure_raid_clean_1795603105025,
                                        accentColor = FreeCyan,
                                        emblem = AnimeEmblemType.KATANA_RAID,
                                        height = 44.dp,
                                        onClick = {
                                            pickMotivationVideoLauncher.launch(arrayOf("video/*"))
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("btn_pick_motivation_video")
                                    )

                                    AnimeArtActionButton(
                                        title = "Preview Next",
                                        subtitle = "Test Rotation",
                                        artRes = R.drawable.img_btn_sound_sanctuary_1794758718074,
                                        accentColor = WarningAmber,
                                        emblem = AnimeEmblemType.SOUND_WAVE,
                                        height = 44.dp,
                                        onClick = {
                                            previewSpecificVideoPath = null
                                            com.example.audio.VoiceReminderEngine.speakMotivationWarningNow(
                                                context,
                                                motivationWarningText
                                            )
                                            showVideoPreviewDialog = true
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("btn_preview_motivation_video")
                                    )
                                }

                                // Ordered Multi-Video Playlist Queue (Reorder ↑/↓, Preview ▶, Delete ✕)
                                if (motivationVideoConfig.playlist.isNotEmpty()) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "🎬 Video Playlist Queue (${motivationVideoConfig.playlist.size})",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TerminalWhite,
                                            fontWeight = FontWeight.Bold
                                        )
                                        motivationVideoConfig.playlist.forEachIndexed { idx, clip ->
                                            val isNextUp = idx == motivationVideoConfig.nextUpIndex
                                            Surface(
                                                color = if (isNextUp) FreeCyan.copy(alpha = 0.14f) else ObsidianBlack.copy(alpha = 0.72f),
                                                shape = RoundedCornerShape(12.dp),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .border(
                                                        1.dp,
                                                        if (isNextUp) FreeCyan.copy(alpha = 0.65f) else BorderHairline,
                                                        RoundedCornerShape(12.dp)
                                                    )
                                            ) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(horizontal = 10.dp, vertical = 7.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                                                        modifier = Modifier.weight(1f)
                                                    ) {
                                                        Surface(
                                                            color = if (isNextUp) FreeCyan else ElevatedBunker,
                                                            shape = RoundedCornerShape(6.dp)
                                                        ) {
                                                            Text(
                                                                text = "#${idx + 1}",
                                                                fontFamily = JetBrainsMonoFontFamily,
                                                                color = if (isNextUp) ObsidianBlack else FreeCyan,
                                                                fontWeight = FontWeight.ExtraBold,
                                                                fontSize = 10.sp,
                                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                            )
                                                        }
                                                        Column(modifier = Modifier.weight(1f)) {
                                                            Text(
                                                                text = clip.displayName,
                                                                style = MaterialTheme.typography.labelMedium,
                                                                color = TerminalWhite,
                                                                fontWeight = FontWeight.Bold,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                            Text(
                                                                text = if (isNextUp) {
                                                                    "NEXT UP • Hour Slot #${idx + 1}"
                                                                } else {
                                                                    "Queue Slot #${idx + 1}"
                                                                },
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = if (isNextUp) FreeGreen else SteelSlate,
                                                                fontSize = 9.5.sp
                                                            )
                                                        }
                                                    }

                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                    ) {
                                                        if (idx > 0) {
                                                            Surface(
                                                                color = ElevatedBunker,
                                                                shape = RoundedCornerShape(6.dp),
                                                                modifier = Modifier
                                                                    .clip(RoundedCornerShape(6.dp))
                                                                    .clickable {
                                                                        com.example.video.MotivationVideoManager.moveClipOrder(context, clip.id, -1)
                                                                        videoRefreshTick++
                                                                    }
                                                            ) {
                                                                Text(
                                                                    text = "↑",
                                                                    color = FreeCyan,
                                                                    fontWeight = FontWeight.ExtraBold,
                                                                    fontSize = 11.sp,
                                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                                                )
                                                            }
                                                        }
                                                        if (idx < motivationVideoConfig.playlist.lastIndex) {
                                                            Surface(
                                                                color = ElevatedBunker,
                                                                shape = RoundedCornerShape(6.dp),
                                                                modifier = Modifier
                                                                    .clip(RoundedCornerShape(6.dp))
                                                                    .clickable {
                                                                        com.example.video.MotivationVideoManager.moveClipOrder(context, clip.id, 1)
                                                                        videoRefreshTick++
                                                                    }
                                                            ) {
                                                                Text(
                                                                    text = "↓",
                                                                    color = FreeCyan,
                                                                    fontWeight = FontWeight.ExtraBold,
                                                                    fontSize = 11.sp,
                                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                                                )
                                                            }
                                                        }
                                                        Surface(
                                                            color = FreeGreen.copy(alpha = 0.18f),
                                                            shape = RoundedCornerShape(6.dp),
                                                            modifier = Modifier
                                                                .clip(RoundedCornerShape(6.dp))
                                                                .clickable {
                                                                    previewSpecificVideoPath = clip.localFilePath
                                                                    showVideoPreviewDialog = true
                                                                }
                                                        ) {
                                                            Text(
                                                                text = "▶",
                                                                color = FreeGreen,
                                                                fontWeight = FontWeight.ExtraBold,
                                                                fontSize = 10.5.sp,
                                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                                            )
                                                        }
                                                        Surface(
                                                            color = LockdownRed.copy(alpha = 0.2f),
                                                            shape = RoundedCornerShape(6.dp),
                                                            modifier = Modifier
                                                                .clip(RoundedCornerShape(6.dp))
                                                                .clickable {
                                                                    com.example.video.MotivationVideoManager.removeVideoClip(context, clip.id)
                                                                    videoRefreshTick++
                                                                }
                                                        ) {
                                                            Text(
                                                                text = "✕",
                                                                color = LockdownRed,
                                                                fontWeight = FontWeight.ExtraBold,
                                                                fontSize = 10.5.sp,
                                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                TextButton(
                                    onClick = { showWarningTextEditor = !showWarningTextEditor },
                                    contentPadding = PaddingValues(0.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Edit,
                                        contentDescription = null,
                                        tint = SteelSlate,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = if (showWarningTextEditor) "Hide Message" else "Edit Message",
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
                }

                // 4. HOME WI-FI, WEBSITE & STRICT SHIELD (Collapsible + Auto-Detect Wi-Fi without manual typing)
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
                            title = "Wi-Fi & Web",
                            infoText = "Automatically detects your connected Wi-Fi router. When connected to Home Wi-Fi, distracting apps are LOCKED. When you go outside (Mobile Data / Wi-Fi off), apps UNLOCK automatically!",
                            leadingIcon = Icons.Default.Wifi,
                            accentColor = FreeCyan,
                            badgeText = if (isCurrentlyAtHome) {
                                "Home"
                            } else if (homeWifiOnlyMode) {
                                "Outside"
                            } else {
                                "24/7"
                            },
                            badgeColor = if (isCurrentlyAtHome) FreeGreen else WarningAmber,
                            onHeaderClick = { wifiWebExpanded = !wifiWebExpanded },
                            trailingContent = {
                                Icon(
                                    imageVector = if (wifiWebExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                    contentDescription = if (wifiWebExpanded) "Collapse" else "Expand",
                                    tint = FreeCyan,
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clickable { wifiWebExpanded = !wifiWebExpanded }
                                )
                            }
                        )

                        AnimatedVisibility(visible = wifiWebExpanded) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                val autoWifiLabel = when {
                                    liveDetectedWifiSsid.isNotBlank() -> liveDetectedWifiSsid
                                    isLiveWifiOnline && detectedGatewayIp.isNotBlank() -> "Wi-Fi Connected ($detectedGatewayIp)"
                                    isLiveWifiOnline -> "Wi-Fi Connected"
                                    else -> "Wi-Fi Disconnected"
                                }

                                // Auto-Detected Live Home Wi-Fi Status & 1-Tap Bind Card (No manual typing needed!)
                                Surface(
                                    color = ObsidianBlack,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(
                                            1.dp,
                                            if (isCurrentlyAtHome) FreeGreen.copy(alpha = 0.45f) else WarningAmber.copy(alpha = 0.45f),
                                            RoundedCornerShape(12.dp)
                                        )
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(
                                                imageVector = if (isLiveWifiOnline) Icons.Default.Wifi else Icons.Default.WifiOff,
                                                contentDescription = null,
                                                tint = if (isCurrentlyAtHome) FreeGreen else WarningAmber,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                Text(
                                                    text = autoWifiLabel,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = TerminalWhite,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = if (isCurrentlyAtHome) {
                                                        "Auto-Detected • Home Locked"
                                                    } else if (homeWifiOnlyMode) {
                                                        "Outside • Apps Free"
                                                    } else {
                                                        "24/7 Mode Active"
                                                    },
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (isCurrentlyAtHome) FreeGreen else WarningAmber,
                                                    maxLines = 1
                                                )
                                            }
                                        }

                                        Button(
                                            onClick = {
                                                CoraminFocusAccessibilityService.saveHomeWifiNameAndBindCurrentNetwork(
                                                    context = context,
                                                    wifiName = liveDetectedWifiSsid
                                                )
                                                val boundLabel = liveDetectedWifiSsid.ifBlank {
                                                    if (detectedGatewayIp.isNotBlank()) "Home Wi-Fi ($detectedGatewayIp)" else "Home Wi-Fi"
                                                }
                                                savedHomeWifiSsid = boundLabel
                                                routerSsid = boundLabel
                                                homeWifiNameInput = boundLabel
                                                homeWifiOnlyMode = true
                                                isRouterConnected = true
                                                onSaveConfig(
                                                    startHour.toIntOrNull() ?: 6,
                                                    startMin.toIntOrNull() ?: 0,
                                                    endHour.toIntOrNull() ?: 23,
                                                    endMin.toIntOrNull() ?: 59,
                                                    boundLabel,
                                                    routerIp.ifBlank { detectedGatewayIp },
                                                    true,
                                                    config.cycleMode,
                                                    blacklistedApps,
                                                    blacklistedSites
                                                )
                                                installedAppsRefreshTick++
                                                Toast.makeText(
                                                    context,
                                                    "✅ Current Wi-Fi auto-detected & locked as Home Wi-Fi!",
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = FreeCyan,
                                                contentColor = ObsidianBlack
                                            ),
                                            shape = RoundedCornerShape(10.dp),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                            modifier = Modifier.testTag("btn_save_home_wifi_ssid")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Refresh,
                                                contentDescription = null,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = "Auto Bind",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                softWrap = false,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }

                                FullWidthBlockerToggleRow(
                                    title = "Home Wi-Fi Guard (Home vs Outside)",
                                    leadingIcon = Icons.Default.Wifi,
                                    infoDetail = "Verifies in background if you are AT HOME or OUTSIDE. Blocks apps at home (even if you switch to Mobile Data!) and unlocks automatically when verified outside.",
                                    enabled = homeWifiOnlyMode,
                                    isPermissionReady = true,
                                    activeColor = FreeGreen,
                                    onToggle = { wantEnabled ->
                                        val applyChange = {
                                            homeWifiOnlyMode = wantEnabled
                                            isRouterConnected = wantEnabled
                                            prefs.edit().putBoolean(CoraminFocusAccessibilityService.KEY_HOME_WIFI_ONLY_MODE, wantEnabled).apply()
                                            if (wantEnabled) {
                                                CoraminFocusAccessibilityService.saveHomeWifiNameAndBindCurrentNetwork(
                                                    context = context,
                                                    wifiName = liveDetectedWifiSsid
                                                )
                                            }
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
                                        if (!wantEnabled) {
                                            guardWithStrictMode { applyChange() }
                                        } else {
                                            applyChange()
                                        }
                                    }
                                )

                                FullWidthBlockerToggleRow(
                                    title = "Prevent Mobile Data Bypass at Home",
                                    leadingIcon = Icons.Default.Shield,
                                    infoDetail = "If you turn OFF Wi-Fi at home to use Mobile Data, Coramin auto-scans/enables Wi-Fi in background to verify if your Home Router is nearby and keeps blocking active at home!",
                                    enabled = preventWifiOffHomeBypass,
                                    isPermissionReady = true,
                                    activeColor = FreeCyan,
                                    onToggle = { wantEnabled ->
                                        val applyChange = {
                                            preventWifiOffHomeBypass = wantEnabled
                                            prefs.edit()
                                                .putBoolean(CoraminFocusAccessibilityService.KEY_PREVENT_WIFI_OFF_HOME_BYPASS, wantEnabled)
                                                .apply()
                                            installedAppsRefreshTick++
                                        }
                                        if (!wantEnabled) {
                                            guardWithStrictMode { applyChange() }
                                        } else {
                                            applyChange()
                                        }
                                    }
                                )

                                if (!isLocationWifiScanGranted) {
                                    Surface(
                                        color = ObsidianBlack.copy(alpha = 0.85f),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .border(1.dp, WarningAmber.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 9.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "📡 Background Wi-Fi Router Scan Permission",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = WarningAmber,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Text(
                                                    text = "Allow Location/Wi-Fi Scan so Coramin can detect if your Home Router is in range even when Mobile Data is on.",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = SteelSlate,
                                                    fontSize = 10.sp
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Button(
                                                onClick = {
                                                    wifiScanPermissionLauncher.launch(
                                                        arrayOf(
                                                            android.Manifest.permission.ACCESS_FINE_LOCATION,
                                                            android.Manifest.permission.ACCESS_COARSE_LOCATION
                                                        )
                                                    )
                                                },
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = WarningAmber,
                                                    contentColor = ObsidianBlack
                                                ),
                                                shape = RoundedCornerShape(10.dp),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                            ) {
                                                Text(
                                                    text = "Allow Scan",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.ExtraBold
                                                )
                                            }
                                        }
                                    }
                                }

                                FullWidthBlockerToggleRow(
                                    title = "Strict Mode",
                                    leadingIcon = Icons.Default.Security,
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
                                    title = "Websites",
                                    leadingIcon = Icons.Default.Language,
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
                                        Icon(
                                            imageVector = Icons.Default.Wifi,
                                            contentDescription = "Wi-Fi",
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "Wi-Fi",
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
                                        Icon(
                                            imageVector = Icons.Default.Dns,
                                            contentDescription = "DNS",
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "DNS",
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
                                        Icon(
                                            imageVector = Icons.Default.Router,
                                            contentDescription = "Router",
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "Router",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1
                                        )
                                    }
                                }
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
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Tune,
                                    contentDescription = null,
                                    tint = FreeCyan,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "Advanced Rules",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = FreeCyan,
                                    fontWeight = FontWeight.Bold
                                )
                            }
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
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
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

    // Live Custom Motivational Video + Warning Preview Modal (Rotates playlist on each preview!)
    if (showVideoPreviewDialog) {
        val currentCfg = remember(showVideoPreviewDialog, previewSpecificVideoPath) {
            if (previewSpecificVideoPath != null) {
                com.example.video.MotivationVideoManager.loadConfig(context)
            } else {
                com.example.video.MotivationVideoManager.consumeNextVideoForIntercept(context).also {
                    videoRefreshTick++
                }
            }
        }
        val pathToPlay = previewSpecificVideoPath ?: currentCfg.localFilePath
        AlertDialog(
            onDismissRequest = {
                showVideoPreviewDialog = false
                previewSpecificVideoPath = null
            },
            containerColor = BunkerSurface,
            shape = RoundedCornerShape(22.dp),
            title = {
                Text(
                    text = "Focus Distraction Alert",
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
                    if (currentCfg.playlist.size > 1 && !pathToPlay.isNullOrBlank()) {
                        val activeClipIdx = (currentCfg.playlist.indexOfFirst { it.localFilePath == pathToPlay } + 1)
                            .coerceAtLeast(1)
                        Text(
                            text = "🎬 Playing Clip #$activeClipIdx of ${currentCfg.playlist.size} (${if (currentCfg.rotationMode == com.example.video.MotivationRotationMode.HOURLY) "Hourly Rotation" else "Sequential 1→2→3"})",
                            fontFamily = JetBrainsMonoFontFamily,
                            color = FreeCyan,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        )
                    }
                    if (currentCfg.hasCustomVideoFile && !pathToPlay.isNullOrBlank()) {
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
                                        setVideoPath(pathToPlay)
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
                                text = "No custom video selected yet. Tap '+ Add Videos' to pick one or more motivational videos from your phone.",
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
                    onClick = {
                        showVideoPreviewDialog = false
                        previewSpecificVideoPath = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = FreeGreen, contentColor = ObsidianBlack),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Return to Study", fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    pendingHardLockDays?.let { daysToLock ->
        AlertDialog(
            onDismissRequest = { pendingHardLockDays = null },
            containerColor = BunkerSurface,
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = null,
                        tint = LockdownRed,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "$daysToLock-Day Hard Lock",
                        style = MaterialTheme.typography.titleMedium,
                        color = TerminalWhite,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            text = {
                Text(
                    text = "Lock blocked apps & Strict Mode for $daysToLock days? Cannot be cancelled early.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SteelSlate
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        CoraminFocusAccessibilityService.activateMultiDayHardLock(context, daysToLock)
                        strictPinLockActive = true
                        is30DayHardLockActive = true
                        hardLockRemainingLabel = CoraminFocusAccessibilityService.getRemainingHardLockLabel(prefs)
                        if (!com.example.service.CoraminDeviceAdminReceiver.isAntiUninstallActive(context)) {
                            com.example.service.CoraminDeviceAdminReceiver.requestEnableAntiUninstall(context)
                        }
                        Toast.makeText(
                            context,
                            "🔒 $daysToLock-Day Hard Lock active!",
                            Toast.LENGTH_LONG
                        ).show()
                        pendingHardLockDays = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = LockdownRed,
                        contentColor = TerminalWhite
                    ),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Lock", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingHardLockDays = null }) {
                    Text("Cancel", color = SteelSlate)
                }
            }
        )
    }
}

@Composable
private fun QuickShieldLogoTile(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    brandAccent: Color,
    blocked: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeAccent = if (blocked) LockdownRed else brandAccent
    val tileShape = RoundedCornerShape(15.dp)

    Surface(
        color = Color.Transparent,
        shape = tileShape,
        modifier = modifier
            .height(54.dp)
            .clip(tileShape)
            .background(
                brush = androidx.compose.ui.graphics.Brush.verticalGradient(
                    colors = if (blocked) {
                        listOf(
                            LockdownRed.copy(alpha = 0.24f),
                            ObsidianBlack.copy(alpha = 0.92f)
                        )
                    } else {
                        listOf(
                            brandAccent.copy(alpha = 0.14f),
                            ObsidianBlack.copy(alpha = 0.85f)
                        )
                    }
                )
            )
            .border(
                width = if (blocked) 1.4.dp else 1.dp,
                color = if (blocked) LockdownRed.copy(alpha = 0.85f) else brandAccent.copy(alpha = 0.35f),
                shape = tileShape
            )
            .clickable {
                com.example.audio.SoundEngine.playAnimeTap()
                onClick()
            }
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(activeAccent.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = activeAccent,
                    modifier = Modifier.size(20.dp)
                )
            }

            if (blocked) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp)
                        .size(15.dp)
                        .clip(CircleShape)
                        .background(LockdownRed)
                        .border(1.dp, ObsidianBlack, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = "Blocked",
                        tint = TerminalWhite,
                        modifier = Modifier.size(9.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun InstalledAppLogoTile(
    app: InstalledAppItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val greyscaleFilter = remember {
        ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
    }
    val imageBitmap = remember(app.packageName, app.iconBitmap) {
        app.iconBitmap?.asImageBitmap()
    }
    val fallbackLogo = remember(app.packageName) {
        when (app.packageName) {
            "com.google.android.youtube" -> Icons.Default.PlayCircle to LockdownRed
            "com.instagram.android" -> Icons.Default.PhotoCamera to RoyalViolet
            "com.zhiliaoapp.musically", "com.ss.android.ugc.trill" -> Icons.Default.MusicNote to FreeCyan
            "com.facebook.katana", "com.facebook.lite" -> Icons.Default.Public to FreeCyan
            "com.dts.freefireth", "com.dts.freefiremax", "com.tencent.ig" -> Icons.Default.SportsEsports to WarningAmber
            "com.reddit.frontpage", "com.twitter.android" -> Icons.Default.Forum to WarningAmber
            "org.telegram.messenger" -> Icons.Default.Send to FreeCyan
            "com.discord" -> Icons.Default.Headset to RoyalViolet
            "com.brave.browser" -> Icons.Default.Language to WarningAmber
            else -> Icons.Default.Apps to FreeCyan
        }
    }
    val (_, fallbackAccent) = fallbackLogo
    val tileShape = RoundedCornerShape(16.dp)

    Surface(
        color = Color.Transparent,
        shape = tileShape,
        modifier = modifier
            .aspectRatio(1f)
            .clip(tileShape)
            .background(
                brush = androidx.compose.ui.graphics.Brush.radialGradient(
                    colors = if (app.isBlocked) {
                        listOf(
                            LockdownRed.copy(alpha = 0.22f),
                            ObsidianBlack.copy(alpha = 0.92f)
                        )
                    } else {
                        listOf(
                            ElevatedBunker.copy(alpha = 0.95f),
                            ObsidianBlack.copy(alpha = 0.85f)
                        )
                    }
                )
            )
            .border(
                width = if (app.isBlocked) 1.4.dp else 1.dp,
                color = if (app.isOneWayLocked || app.isBlocked) {
                    LockdownRed.copy(alpha = 0.85f)
                } else {
                    fallbackAccent.copy(alpha = 0.28f)
                },
                shape = tileShape
            )
            .clickable {
                com.example.audio.SoundEngine.playAnimeTap()
                onClick()
            }
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (imageBitmap != null) {
                Image(
                    bitmap = imageBitmap,
                    contentDescription = app.appName,
                    colorFilter = if (app.isBlocked) greyscaleFilter else null,
                    alpha = if (app.isBlocked) 0.52f else 1f,
                    modifier = Modifier
                        .size(38.dp)
                        .align(Alignment.Center)
                        .clip(RoundedCornerShape(11.dp))
                )
            } else {
                val (fallbackIcon, fallbackTint) = fallbackLogo
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .align(Alignment.Center)
                        .clip(RoundedCornerShape(11.dp))
                        .background(
                            if (app.isBlocked) SteelSlate.copy(alpha = 0.14f)
                            else fallbackTint.copy(alpha = 0.18f)
                        )
                        .border(
                            width = 1.dp,
                            color = if (app.isBlocked) SteelSlate.copy(alpha = 0.3f)
                            else fallbackTint.copy(alpha = 0.45f),
                            shape = RoundedCornerShape(11.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = fallbackIcon,
                        contentDescription = app.appName,
                        tint = if (app.isBlocked) SteelSlate else fallbackTint,
                        modifier = Modifier.size(21.dp)
                    )
                }
            }

            if (app.isBlocked) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp)
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(LockdownRed)
                        .border(1.dp, ObsidianBlack, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = "Blocked",
                        tint = TerminalWhite,
                        modifier = Modifier.size(9.5.dp)
                    )
                }
            }

            if (app.usageMinutesToday > 0) {
                Surface(
                    color = ObsidianBlack.copy(alpha = 0.90f),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 2.dp)
                        .border(0.7.dp, BorderHairline, RoundedCornerShape(50))
                ) {
                    Text(
                        text = "${app.usageMinutesToday}m",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 8.sp,
                        color = if (app.usageMinutesToday >= 30) WarningAmber else FreeCyan,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun BlockerSegmentTab(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accent: Color = FreeCyan
) {
    val pillShape = RoundedCornerShape(12.dp)
    Surface(
        color = Color.Transparent,
        shape = pillShape,
        modifier = modifier
            .clip(pillShape)
            .then(
                if (selected) {
                    Modifier
                        .background(
                            brush = androidx.compose.ui.graphics.Brush.horizontalGradient(
                                colors = listOf(
                                    accent.copy(alpha = 0.24f),
                                    ElevatedBunker
                                )
                            ),
                            shape = pillShape
                        )
                        .border(1.2.dp, accent.copy(alpha = 0.75f), pillShape)
                } else {
                    Modifier
                }
            )
            .clickable {
                com.example.audio.SoundEngine.playAnimeTap()
                onClick()
            }
    ) {
        Row(
            modifier = Modifier.padding(vertical = 9.dp, horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) accent else SteelSlate,
                modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) TerminalWhite else SteelSlate,
                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun InstalledAppBlockerRow(
    app: InstalledAppItem,
    onToggleBlock: (Boolean) -> Unit,
    onLockOneWayDays: (Int) -> Unit = {}
) {
    val greyscaleFilter = remember {
        ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
    }

    Surface(
        color = if (app.isBlocked) ObsidianBlack.copy(alpha = 0.82f) else ObsidianBlack.copy(alpha = 0.55f),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = if (app.isOneWayLocked) LockdownRed.copy(alpha = 0.65f)
                else if (app.isBlocked) SteelSlate.copy(alpha = 0.45f)
                else BorderHairline,
                shape = RoundedCornerShape(14.dp)
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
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
                            colorFilter = if (app.isBlocked) greyscaleFilter else null,
                            alpha = if (app.isBlocked) 0.55f else 1f,
                            modifier = Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(8.dp))
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(ElevatedBunker),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (app.isBlocked) Icons.Default.Lock else Icons.Default.Apps,
                                contentDescription = null,
                                tint = if (app.isBlocked) SteelSlate else FreeCyan,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = app.appName,
                            style = MaterialTheme.typography.titleSmall,
                            color = if (app.isBlocked) SteelSlate else TerminalWhite,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (app.isOneWayLocked && app.oneWayLockRemainingLabel.isNotBlank()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Lock,
                                    contentDescription = "Locked",
                                    tint = LockdownRed,
                                    modifier = Modifier.size(11.dp)
                                )
                                Text(
                                    text = app.oneWayLockRemainingLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = LockdownRed,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }
                        } else if (app.isBlocked) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Block,
                                    contentDescription = "Blocked",
                                    tint = SteelSlate,
                                    modifier = Modifier.size(11.dp)
                                )
                                Text(
                                    text = "Blocked",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SteelSlate,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    if (app.usageMinutesToday > 0) {
                        Surface(
                            color = ElevatedBunker,
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = "${app.usageMinutesToday}m",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (app.usageMinutesToday >= 30) WarningAmber else SteelSlate,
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
                        checkedTrackColor = if (app.isOneWayLocked) LockdownRed else WarningAmber
                    )
                )
            }

            // One-Way Lock 7d / 15d / 30d chips whenever an app is blocked
            if (app.isBlocked && !app.isOneWayLocked) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = "Lock Duration",
                        tint = SteelSlate,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = "Lock",
                        style = MaterialTheme.typography.labelSmall,
                        color = SteelSlate
                    )
                    listOf(7, 15, 30).forEach { days ->
                        AnimeArtActionButton(
                            title = "${days}D",
                            artRes = R.drawable.img_btn_crimson_lock_clean_1795603221383,
                            accentColor = LockdownRed,
                            emblem = AnimeEmblemType.CRIMSON_SEAL,
                            height = 28.dp,
                            playSealSound = true,
                            onClick = { onLockOneWayDays(days) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PermissionStepRow(
    stepTitle: String,
    leadingIcon: androidx.compose.ui.graphics.vector.ImageVector = Icons.Default.Security,
    infoDetail: String,
    isGranted: Boolean,
    buttonText: String,
    onClick: () -> Unit
) {
    var showDetail by remember { mutableStateOf(false) }
    val rowTint = if (isGranted) FreeGreen else WarningAmber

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
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(RoundedCornerShape(7.dp))
                            .background(rowTint.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = leadingIcon,
                            contentDescription = stepTitle,
                            tint = rowTint,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    Text(
                        text = stepTitle,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isGranted) FreeGreen else TerminalWhite,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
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
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = {
                        com.example.audio.SoundEngine.playAnimeTap()
                        onClick()
                    },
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
                        fontWeight = FontWeight.Bold,
                        softWrap = false,
                        maxLines = 1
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
 * Executive Single-Line Switch Row with crisp per-feature Logo + short label.
 */
@Composable
private fun FullWidthBlockerToggleRow(
    title: String,
    infoDetail: String,
    enabled: Boolean,
    isPermissionReady: Boolean,
    activeColor: Color = LockdownRed,
    leadingIcon: androidx.compose.ui.graphics.vector.ImageVector = Icons.Default.Block,
    onToggle: (Boolean) -> Unit
) {
    var showDetail by remember { mutableStateOf(false) }
    val iconTint = if (enabled) activeColor else SteelSlate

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
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(iconTint.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = leadingIcon,
                            contentDescription = title,
                            tint = iconTint,
                            modifier = Modifier.size(15.dp)
                        )
                    }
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
                            .clickable {
                                com.example.audio.SoundEngine.playAnimeTap()
                                showDetail = !showDetail
                            },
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
                    onCheckedChange = {
                        com.example.audio.SoundEngine.playAnimeTap()
                        onToggle(it)
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = ObsidianBlack,
                        checkedTrackColor = activeColor
                    )
                )
            }

            AnimatedVisibility(visible = showDetail) {
                Text(
                    text = infoDetail,
                    style = MaterialTheme.typography.bodySmall,
                    color = SteelSlate,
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
    subjectName: String = "",
    leadingIcon: androidx.compose.ui.graphics.vector.ImageVector = Icons.Default.Schedule,
    startMinuteOfDay: Int,
    endMinuteOfDay: Int,
    enabled: Boolean,
    onToggle: (Boolean) -> Unit,
    onSaveCustomWindow: (Int, Int, String) -> Unit
) {
    var showTimeEditor by remember { mutableStateOf(false) }
    var subjectInput by remember(subjectName) { mutableStateOf(subjectName) }
    var startHrInput by remember(startMinuteOfDay) { mutableStateOf((startMinuteOfDay / 60).toString()) }
    var startMinInput by remember(startMinuteOfDay) { mutableStateOf(String.format(java.util.Locale.US, "%02d", startMinuteOfDay % 60)) }
    var endHrInput by remember(endMinuteOfDay) { mutableStateOf((endMinuteOfDay / 60).toString()) }
    var endMinInput by remember(endMinuteOfDay) { mutableStateOf(String.format(java.util.Locale.US, "%02d", endMinuteOfDay % 60)) }

    val formattedWindow = CoraminFocusAccessibilityService.formatMinuteWindow12h(startMinuteOfDay, endMinuteOfDay)
    val slotTint = if (enabled) FreeGreen else SteelSlate
    val displayTitle = if (subjectName.isNotBlank()) "$title • ${subjectName.trim()}" else title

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
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { showTimeEditor = !showTimeEditor },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(slotTint.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = leadingIcon,
                            contentDescription = displayTitle,
                            tint = slotTint,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = displayTitle,
                            style = MaterialTheme.typography.titleSmall,
                            color = TerminalWhite,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Surface(
                            color = ElevatedBunker,
                            shape = RoundedCornerShape(50)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = "Edit Routine & Time",
                                    tint = if (enabled) FreeCyan else SteelSlate,
                                    modifier = Modifier.size(10.dp)
                                )
                                Text(
                                    text = formattedWindow,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (enabled) FreeCyan else SteelSlate,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp
                                )
                            }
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
                    OutlinedTextField(
                        value = subjectInput,
                        onValueChange = { subjectInput = it },
                        label = { Text("Routine / Subject Name (e.g. Physics)") },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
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
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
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
                                onSaveCustomWindow(sH * 60 + sM, eH * 60 + eM, subjectInput)
                                showTimeEditor = false
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = FreeCyan,
                                contentColor = ObsidianBlack
                            ),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Save", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
