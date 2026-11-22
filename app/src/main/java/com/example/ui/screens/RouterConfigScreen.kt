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
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "BARRIER SHIELD ENGINE",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    color = WarningAmber,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp
                                )
                                Text(
                                    text = "Shadow Guardian Shield",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TerminalWhite,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = when {
                                        !isCurrentlyAtHome && homeWifiOnlyMode -> "Outside Home • Apps Unlocked"
                                        lockPhase == LockPhase.OUTSIDE_STUDY_HOURS -> "Outside Study Hours • Free Roam"
                                        lockPhase == LockPhase.FREE_WINDOW_3M -> "3-Minute Recovery Break Active"
                                        else -> "Home Wi-Fi • Apps Locked"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SteelSlate,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Surface(
                            color = ObsidianBlack.copy(alpha = 0.82f),
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.border(1.dp, heroAccent, RoundedCornerShape(50))
                        ) {
                            Text(
                                text = if (is30DayHardLockActive) hardLockRemainingLabel else if (strictPinLockActive) "PIN LOCKED" else "ACTIVE",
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
                        listOf(
                            Triple("Intercepts", "$totalBlockedIntercepts", FreeCyan),
                            Triple("Screen Time", "${totalPhoneScreenTimeMins / 60}h ${totalPhoneScreenTimeMins % 60}m", FreeGreen),
                            Triple("Network Zone", if (isCurrentlyAtHome) "At Home" else "Outside", WarningAmber)
                        ).forEach { (label, value, color) ->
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
                                    horizontalAlignment = Alignment.CenterHorizontally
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
                                    Text(
                                        text = label,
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

        // 3-Tab Segmented Switcher (Block Apps | Schedules | Strict & Lock) matching Video 1
        val tabBarShape = RoundedCornerShape(14.dp)
        Surface(
            color = BunkerSurface,
            shape = tabBarShape,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, BorderHairline, tabBarShape)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                BlockerSegmentTab(
                    title = "Block Apps",
                    icon = Icons.Default.Shield,
                    selected = selectedBlockerTab == 0,
                    onClick = { selectedBlockerTab = 0 },
                    modifier = Modifier.weight(1f)
                )
                BlockerSegmentTab(
                    title = "Schedules",
                    icon = Icons.Default.Schedule,
                    selected = selectedBlockerTab == 1,
                    onClick = { selectedBlockerTab = 1 },
                    modifier = Modifier.weight(1f)
                )
                BlockerSegmentTab(
                    title = "Strict & Lock",
                    icon = Icons.Default.Lock,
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
                                    text = "OS Blocker Permissions ($grantedPermCount/4)",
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
                                            text = if (allPermissionsReady) "Ready • 0% Battery" else "Setup ($grantedPermCount/4)",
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
                                    stepTitle = "1. Usage Access",
                                    infoDetail = "Enables read-only Digital Wellbeing telemetry (Screen Time, Unlocks) and standard foreground app blocking.",
                                    isGranted = isUsageAccessGranted,
                                    buttonText = if (isUsageAccessGranted) "Done" else "Allow",
                                    onClick = { CoraminFocusAccessibilityService.openUsageAccessSettings(context) }
                                )
                                PermissionStepRow(
                                    stepTitle = "2. Display Over Apps",
                                    infoDetail = "Required to display the full-screen motivational video and focus lock shield over blocked apps.",
                                    isGranted = isOverlayGranted,
                                    buttonText = if (isOverlayGranted) "Done" else "Allow",
                                    onClick = { CoraminFocusAccessibilityService.openOverlaySettings(context) }
                                )
                                PermissionStepRow(
                                    stepTitle = if (isOsAccessibilityMalfunctioning) {
                                        "3. Accessibility Shield (Re-Bind)"
                                    } else {
                                        "3. Accessibility Shield"
                                    },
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
                                    stepTitle = "4. Anti-Uninstall Admin",
                                    infoDetail = "System-level DevicePolicyManager lock: Android OS itself blocks Home Screen uninstall with 0% battery drain.",
                                    isGranted = isAntiUninstallAdminActive,
                                    buttonText = if (isAntiUninstallAdminActive) "Active" else "Activate",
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

                // CLEAN APP LOCK TIMER (7 / 15 / 30 DAYS) + GREYSCALE + 1-TAP UNINSTALL
                Surface(
                    color = BunkerSurface,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            1.dp,
                            if (is30DayHardLockActive) LockdownRed.copy(alpha = 0.65f) else WarningAmber.copy(alpha = 0.45f),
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
                            title = "App Lock Timer (7 / 15 / 30 Days)",
                            infoText = "Lock apps for 7, 15, or 30 days. While the timer is running, locked apps show the remaining time when opened and cannot be unlocked or uninstalled until the timer finishes.",
                            leadingIcon = Icons.Default.Lock,
                            accentColor = if (is30DayHardLockActive) LockdownRed else WarningAmber,
                            badgeText = if (is30DayHardLockActive) "SEALED • $hardLockRemainingLabel" else "Ready",
                            badgeColor = if (is30DayHardLockActive) LockdownRed else FreeGreen
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                Triple("7 Days", "Iron Seal", 7),
                                Triple("15 Days", "Blood Seal", 15),
                                Triple("30 Days", "Abyss Seal", 30)
                            ).forEach { (label, subLabel, days) ->
                                AnimeArtActionButton(
                                    title = label,
                                    subtitle = subLabel,
                                    artRes = R.drawable.img_btn_crimson_seal_1794758716734,
                                    accentColor = if (days == 30) LockdownRed else WarningAmber,
                                    emblem = AnimeEmblemType.CRIMSON_SEAL,
                                    height = 46.dp,
                                    playSealSound = true,
                                    onClick = {
                                        CoraminFocusAccessibilityService.activateMultiDayHardLock(context, days)
                                        onSlam57mLockNow()
                                        strictPinLockActive = true
                                        is30DayHardLockActive = true
                                        hardLockRemainingLabel = CoraminFocusAccessibilityService.getRemainingHardLockLabel(prefs)
                                        installedAppsRefreshTick++
                                        if (!com.example.service.CoraminDeviceAdminReceiver.isAntiUninstallActive(context)) {
                                            com.example.service.CoraminDeviceAdminReceiver.requestEnableAntiUninstall(context)
                                        }
                                        Toast.makeText(
                                            context,
                                            "$days-Day Arcane Lock Active!",
                                            Toast.LENGTH_LONG
                                        ).show()
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        FullWidthBlockerToggleRow(
                            title = "Lock Digital Wellbeing (Keep Icons Grey)",
                            infoDetail = "Set a 0m timer in Digital Wellbeing to turn app icons grey on your Home Screen, then turn this ON so the timer cannot be removed.",
                            enabled = lockDigitalWellbeingApp,
                            isPermissionReady = isBlockerPermissionReady,
                            activeColor = WarningAmber,
                            onToggle = { wantOn ->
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
                                    Toast.makeText(
                                        context,
                                        "🔒 Digital Wellbeing locked!",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            }
                        )
                    }
                }

                // SOCIAL, GAMES & SHORT-VIDEO SHIELD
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
                            title = "Games, Social & Short-Video Shield",
                            infoText = "Instantly blocks Free Fire (FF / MAX), PUBG, social apps, and surgical short-form feeds (YouTube Shorts & Instagram Reels).",
                            leadingIcon = Icons.Default.Shield,
                            accentColor = LockdownRed
                        )

                        FullWidthBlockerToggleRow(
                            title = "Free Fire & Mobile Games (FF / PUBG)",
                            infoDetail = "Blocks Free Fire, Free Fire MAX, PUBG Mobile, Mobile Legends, Clash of Clans, Call of Duty, and Roblox.",
                            enabled = blockFreeFireGames,
                            isPermissionReady = isBlockerPermissionReady,
                            onToggle = { wantOn ->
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
                                }
                            }
                        )

                        FullWidthBlockerToggleRow(
                            title = "YouTube App",
                            infoDetail = "Blocks opening the entire YouTube app during study sessions.",
                            enabled = blockYoutubeFullApp,
                            isPermissionReady = isBlockerPermissionReady,
                            onToggle = { wantOn ->
                                if (!wantOn) {
                                    guardWithStrictMode {
                                        blockYoutubeFullApp = false
                                        CoraminFocusAccessibilityService.setCategoryToggleBlocked(
                                            context = context,
                                            prefKey = CoraminFocusAccessibilityService.KEY_BLOCK_YOUTUBE_FULL_APP,
                                            packages = listOf("com.google.android.youtube"),
                                            blocked = false
                                        )
                                        installedAppsRefreshTick++
                                    }
                                } else {
                                    blockYoutubeFullApp = true
                                    CoraminFocusAccessibilityService.setCategoryToggleBlocked(
                                        context = context,
                                        prefKey = CoraminFocusAccessibilityService.KEY_BLOCK_YOUTUBE_FULL_APP,
                                        packages = listOf("com.google.android.youtube"),
                                        blocked = true
                                    )
                                    installedAppsRefreshTick++
                                }
                            }
                        )

                        FullWidthBlockerToggleRow(
                            title = "YouTube Shorts",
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
                                        CoraminFocusAccessibilityService.setCategoryToggleBlocked(
                                            context = context,
                                            prefKey = CoraminFocusAccessibilityService.KEY_BLOCK_INSTAGRAM_REELS,
                                            packages = listOf("com.instagram.android"),
                                            blocked = false
                                        )
                                        installedAppsRefreshTick++
                                    }
                                } else {
                                    blockInstagramReels = true
                                    CoraminFocusAccessibilityService.setCategoryToggleBlocked(
                                        context = context,
                                        prefKey = CoraminFocusAccessibilityService.KEY_BLOCK_INSTAGRAM_REELS,
                                        packages = listOf("com.instagram.android"),
                                        blocked = true
                                    )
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
                                        CoraminFocusAccessibilityService.setCategoryToggleBlocked(
                                            context = context,
                                            prefKey = CoraminFocusAccessibilityService.KEY_BLOCK_TIKTOK,
                                            packages = listOf("com.zhiliaoapp.musically", "com.ss.android.ugc.trill"),
                                            blocked = false
                                        )
                                        installedAppsRefreshTick++
                                    }
                                } else {
                                    blockTikTokFeed = true
                                    CoraminFocusAccessibilityService.setCategoryToggleBlocked(
                                        context = context,
                                        prefKey = CoraminFocusAccessibilityService.KEY_BLOCK_TIKTOK,
                                        packages = listOf("com.zhiliaoapp.musically", "com.ss.android.ugc.trill"),
                                        blocked = true
                                    )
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
                                        CoraminFocusAccessibilityService.setCategoryToggleBlocked(
                                            context = context,
                                            prefKey = CoraminFocusAccessibilityService.KEY_BLOCK_FACEBOOK,
                                            packages = listOf("com.facebook.katana", "com.facebook.lite"),
                                            blocked = false
                                        )
                                        installedAppsRefreshTick++
                                    }
                                } else {
                                    blockFacebookWatch = true
                                    CoraminFocusAccessibilityService.setCategoryToggleBlocked(
                                        context = context,
                                        prefKey = CoraminFocusAccessibilityService.KEY_BLOCK_FACEBOOK,
                                        packages = listOf("com.facebook.katana", "com.facebook.lite"),
                                        blocked = true
                                    )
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
                                        CoraminFocusAccessibilityService.setCategoryToggleBlocked(
                                            context = context,
                                            prefKey = CoraminFocusAccessibilityService.KEY_BLOCK_REDDIT_SOCIAL,
                                            packages = listOf("com.reddit.frontpage", "com.twitter.android"),
                                            blocked = false
                                        )
                                        installedAppsRefreshTick++
                                    }
                                } else {
                                    blockRedditSocial = true
                                    CoraminFocusAccessibilityService.setCategoryToggleBlocked(
                                        context = context,
                                        prefKey = CoraminFocusAccessibilityService.KEY_BLOCK_REDDIT_SOCIAL,
                                        packages = listOf("com.reddit.frontpage", "com.twitter.android"),
                                        blocked = true
                                    )
                                    installedAppsRefreshTick++
                                }
                            }
                        )
                    }
                }

                // INSTALLED APPS PICKER CARD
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
                                        if (!wantBlocked && appItem.isOneWayLocked) {
                                            Toast.makeText(
                                                context,
                                                "🔒 One-Way Lock active (${appItem.oneWayLockRemainingLabel})! Cannot unlock until timer expires.",
                                                Toast.LENGTH_LONG
                                            ).show()
                                            return@InstalledAppBlockerRow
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
                                                    if (wantBlocked) {
                                                        blockFreeFireGames = true
                                                    } else {
                                                        blockFreeFireGames = prefs.getBoolean(
                                                            CoraminFocusAccessibilityService.KEY_BLOCK_FREE_FIRE_GAMES,
                                                            false
                                                        )
                                                    }
                                                }
                                            }
                                            installedAppsRefreshTick++
                                        }
                                        if (!wantBlocked) {
                                            guardWithStrictMode { applyToggle() }
                                        } else {
                                            applyToggle()
                                        }
                                    },
                                    onLockOneWayDays = { days ->
                                        CoraminFocusAccessibilityService.lockSinglePackageForDays(
                                            context = context,
                                            packageName = appItem.packageName,
                                            days = days
                                        )
                                        blacklistedApps = CoraminFocusAccessibilityService.getBlockedPackagesSet(prefs).joinToString(", ")
                                        strictPinLockActive = true
                                        is30DayHardLockActive = true
                                        hardLockRemainingLabel = CoraminFocusAccessibilityService.getRemainingHardLockLabel(prefs)
                                        installedAppsRefreshTick++
                                        if (!com.example.service.CoraminDeviceAdminReceiver.isAntiUninstallActive(context)) {
                                            com.example.service.CoraminDeviceAdminReceiver.requestEnableAntiUninstall(context)
                                        }
                                        Toast.makeText(
                                            context,
                                            "🔒 ${appItem.appName} Locked for $days Days! Cannot unlock or uninstall until period ends.",
                                            Toast.LENGTH_SHORT
                                        ).show()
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

                        // Schedule Mode vs 24/7 Always Block Toggle (Always Unlocked so user can freely switch Study Time <-> All Time 24/7)
                        FullWidthBlockerToggleRow(
                            title = if (!alwaysEnforceBlocker) "Study Time Mode (Schedule Only)" else "All Time Mode (24/7 Active)",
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
                                label = { Text("Start Hour (0–23)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = startMin,
                                onValueChange = { startMin = it.filter { ch -> ch.isDigit() }.take(2) },
                                label = { Text("Start Minute") },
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
                                label = { Text("End Hour (0–23)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = endMin,
                                onValueChange = { endMin = it.filter { ch -> ch.isDigit() }.take(2) },
                                label = { Text("End Minute") },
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

                        AnimeArtActionButton(
                            title = "Save Master Study Time",
                            subtitle = "Auto-Unlock After End Time",
                            artRes = R.drawable.img_btn_azure_raid_1794758718052,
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
                            onSaveCustomWindow = { newStart, newEnd ->
                                morningStartMin = newStart
                                morningEndMin = newEnd
                                morningScheduleEnabled = true
                                alwaysEnforceBlocker = false
                                prefs.edit()
                                    .putInt(CoraminFocusAccessibilityService.KEY_MORNING_START_MIN, newStart)
                                    .putInt(CoraminFocusAccessibilityService.KEY_MORNING_END_MIN, newEnd)
                                    .putBoolean(CoraminFocusAccessibilityService.KEY_SCHEDULE_MORNING, true)
                                    .putBoolean(CoraminFocusAccessibilityService.KEY_ALWAYS_ENFORCE_BLOCKER, false)
                                    .commit()
                                CoraminFocusAccessibilityService.notifyScheduleUpdatedNow(context)
                                Toast.makeText(context, "✅ Morning study schedule updated!", Toast.LENGTH_SHORT).show()
                            }
                        )

                        CustomizableScheduleSlotRow(
                            title = "Afternoon Focus",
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
                            onSaveCustomWindow = { newStart, newEnd ->
                                afternoonStartMin = newStart
                                afternoonEndMin = newEnd
                                afternoonScheduleEnabled = true
                                alwaysEnforceBlocker = false
                                prefs.edit()
                                    .putInt(CoraminFocusAccessibilityService.KEY_AFTERNOON_START_MIN, newStart)
                                    .putInt(CoraminFocusAccessibilityService.KEY_AFTERNOON_END_MIN, newEnd)
                                    .putBoolean(CoraminFocusAccessibilityService.KEY_SCHEDULE_AFTERNOON, true)
                                    .putBoolean(CoraminFocusAccessibilityService.KEY_ALWAYS_ENFORCE_BLOCKER, false)
                                    .commit()
                                CoraminFocusAccessibilityService.notifyScheduleUpdatedNow(context)
                                Toast.makeText(context, "✅ Afternoon study schedule updated!", Toast.LENGTH_SHORT).show()
                            }
                        )

                        CustomizableScheduleSlotRow(
                            title = "Night Revision",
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
                            onSaveCustomWindow = { newStart, newEnd ->
                                nightStartMin = newStart
                                nightEndMin = newEnd
                                nightScheduleEnabled = true
                                alwaysEnforceBlocker = false
                                prefs.edit()
                                    .putInt(CoraminFocusAccessibilityService.KEY_NIGHT_START_MIN, newStart)
                                    .putInt(CoraminFocusAccessibilityService.KEY_NIGHT_END_MIN, newEnd)
                                    .putBoolean(CoraminFocusAccessibilityService.KEY_SCHEDULE_NIGHT, true)
                                    .putBoolean(CoraminFocusAccessibilityService.KEY_ALWAYS_ENFORCE_BLOCKER, false)
                                    .commit()
                                CoraminFocusAccessibilityService.notifyScheduleUpdatedNow(context)
                                Toast.makeText(context, "✅ Night study schedule updated!", Toast.LENGTH_SHORT).show()
                            }
                        )
                    }
                }

                com.example.ui.components.Doomscroll357GuardCard()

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

        if (selectedBlockerTab == 2) {
                // TAB 2: 30-DAY HARD LOCK + ANTI-UNINSTALL + VIDEO MOTIVATION + HOME WI-FI & WEBSITE SHIELD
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
                                Triple("7 Days", "Iron Seal", 7),
                                Triple("15 Days", "Blood Seal", 15),
                                Triple("30 Days", "Abyss Seal", 30)
                            ).forEach { (label, subLabel, days) ->
                                AnimeArtActionButton(
                                    title = label,
                                    subtitle = subLabel,
                                    artRes = R.drawable.img_btn_crimson_seal_1794758716734,
                                    accentColor = if (days == 30) LockdownRed else WarningAmber,
                                    emblem = AnimeEmblemType.CRIMSON_SEAL,
                                    height = 44.dp,
                                    playSealSound = true,
                                    onClick = {
                                        CoraminFocusAccessibilityService.activateMultiDayHardLock(context, days)
                                        strictPinLockActive = true
                                        is30DayHardLockActive = true
                                        hardLockRemainingLabel = CoraminFocusAccessibilityService.getRemainingHardLockLabel(prefs)
                                        if (!com.example.service.CoraminDeviceAdminReceiver.isAntiUninstallActive(context)) {
                                            com.example.service.CoraminDeviceAdminReceiver.requestEnableAntiUninstall(context)
                                        }
                                        Toast.makeText(
                                            context,
                                            "$days-Day Hard Lock activated!",
                                            Toast.LENGTH_LONG
                                        ).show()
                                    },
                                    modifier = Modifier.weight(1f)
                                )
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
                                    if (!com.example.service.CoraminDeviceAdminReceiver.isAntiUninstallActive(context)) {
                                        com.example.service.CoraminDeviceAdminReceiver.requestEnableAntiUninstall(context)
                                    }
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
                                    .weight(1f)
                                    .testTag("btn_enable_anti_uninstall")
                            ) {
                                Text(
                                    text = if (isAntiUninstallAdminActive) "✓ Admin Active" else "Enable Admin",
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }

                            val isAnyLockPeriodRunning = is30DayHardLockActive ||
                                CoraminFocusAccessibilityService.isAnyLockPeriodActive(prefs, context)
                            Button(
                                onClick = {
                                    guardWithStrictMode {
                                        com.example.service.CoraminDeviceAdminReceiver.forceUnlockAndUninstall(context)
                                        isAntiUninstallAdminActive = false
                                        is30DayHardLockActive = false
                                        strictPinLockActive = false
                                    }
                                },
                                enabled = !isAnyLockPeriodRunning,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ElevatedBunker,
                                    contentColor = if (isAnyLockPeriodRunning) SteelSlate else LockdownRed,
                                    disabledContainerColor = ElevatedBunker.copy(alpha = 0.5f),
                                    disabledContentColor = SteelSlate
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    AnimeVectorSigil(
                                        emblem = if (isAnyLockPeriodRunning) AnimeEmblemType.CRIMSON_SEAL else AnimeEmblemType.AEGIS_SHIELD,
                                        tint = if (isAnyLockPeriodRunning) SteelSlate else LockdownRed,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = if (isAnyLockPeriodRunning) "Locked (Active Period)" else "Uninstall (Free Time)",
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }

                // 3. CUSTOM MOTIVATIONAL VIDEO & VOICE WARNING CARD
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
                            AnimeArtActionButton(
                                title = if (motivationVideoConfig.hasCustomVideoFile) "Change Video" else "Select Video",
                                subtitle = "Pick Guardian Clip",
                                artRes = R.drawable.img_btn_azure_raid_1794758718052,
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
                                title = "Preview",
                                subtitle = "Test Voice & Clip",
                                artRes = R.drawable.img_btn_sound_sanctuary_1794758718074,
                                accentColor = WarningAmber,
                                emblem = AnimeEmblemType.SOUND_WAVE,
                                height = 44.dp,
                                onClick = {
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

                // 4. HOME WI-FI, WEBSITE & STRICT SHIELD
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
                            infoText = "Save your Home Wi-Fi Name below. When connected to your Home Wi-Fi, distracting apps are automatically LOCKED. When you go outside (Wi-Fi disconnected / mobile data), apps UNLOCK automatically!",
                            leadingIcon = Icons.Default.Terminal,
                            accentColor = FreeCyan,
                            badgeText = if (isCurrentlyAtHome) {
                                "HOME (${savedHomeWifiSsid.ifBlank { "Wi-Fi" }})"
                            } else if (homeWifiOnlyMode) {
                                "OUTSIDE (Unlocked)"
                            } else {
                                "24/7 SHIELD"
                            },
                            badgeColor = if (isCurrentlyAtHome) FreeGreen else WarningAmber
                        )

                        // Live Home Wi-Fi Name (SSID) Memory & Status Card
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
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (isCurrentlyAtHome) {
                                                "Connected to Home Wi-Fi • Apps Locked"
                                            } else if (homeWifiOnlyMode) {
                                                "Outside Home Wi-Fi • Apps Unlocked Outside"
                                            } else {
                                                "Everywhere Mode • Blocked Inside & Outside"
                                            },
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (isCurrentlyAtHome) FreeGreen else WarningAmber,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = if (savedHomeWifiSsid.isNotBlank()) {
                                                "Remembered Wi-Fi Name: \"$savedHomeWifiSsid\" • ${if (isLiveWifiOnline) "Wi-Fi Connected" else "Wi-Fi Off / Mobile Data"}"
                                            } else {
                                                "No specific Wi-Fi name saved yet (Any Wi-Fi = Home)"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = SteelSlate
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedTextField(
                                        value = homeWifiNameInput,
                                        onValueChange = { homeWifiNameInput = it },
                                        label = { Text("Home Wi-Fi Name (SSID)") },
                                        placeholder = { Text("Enter your Home Wi-Fi Name") },
                                        singleLine = true,
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("input_home_wifi_ssid")
                                    )

                                    Button(
                                        onClick = {
                                            val cleanName = homeWifiNameInput.trim().ifBlank { "Home_WiFi" }
                                            CoraminFocusAccessibilityService.saveHomeWifiNameAndBindCurrentNetwork(
                                                context = context,
                                                wifiName = cleanName
                                            )
                                            savedHomeWifiSsid = cleanName
                                            routerSsid = cleanName
                                            homeWifiOnlyMode = true
                                            isRouterConnected = true
                                            onSaveConfig(
                                                startHour.toIntOrNull() ?: 6,
                                                startMin.toIntOrNull() ?: 0,
                                                endHour.toIntOrNull() ?: 23,
                                                endMin.toIntOrNull() ?: 59,
                                                cleanName,
                                                routerIp.ifBlank { detectedGatewayIp },
                                                true,
                                                config.cycleMode,
                                                blacklistedApps,
                                                blacklistedSites
                                            )
                                            installedAppsRefreshTick++
                                            Toast.makeText(
                                                context,
                                                "✅ Home Wi-Fi \"$cleanName\" remembered! Blocking active on Home Wi-Fi.",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = FreeCyan,
                                            contentColor = ObsidianBlack
                                        ),
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                        modifier = Modifier.testTag("btn_save_home_wifi_ssid")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Save,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "Save Wi-Fi",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            softWrap = false,
                                            maxLines = 1
                                        )
                                    }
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
                                if (!wantEnabled) {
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
                                    label = { Text("Start Hour (0–23)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = startMin,
                                    onValueChange = { startMin = it.filter { ch -> ch.isDigit() }.take(2) },
                                    label = { Text("Start Minute") },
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
                                    label = { Text("End Hour (0–23)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = endMin,
                                    onValueChange = { endMin = it.filter { ch -> ch.isDigit() }.take(2) },
                                    label = { Text("End Minute") },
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
                                text = "No custom video selected yet. Tap 'Select Video' to pick a motivational video from your phone.",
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
                            Text(
                                text = "${app.oneWayLockRemainingLabel} • One-Way Greyscale Locked",
                                style = MaterialTheme.typography.labelSmall,
                                color = LockdownRed,
                                fontWeight = FontWeight.Bold
                            )
                        } else if (app.isBlocked) {
                            Text(
                                text = "Paused & Blocked (Tap 7d/15d/30d below for One-Way Seal)",
                                style = MaterialTheme.typography.labelSmall,
                                color = SteelSlate
                            )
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

            // One-Way Lock 7d / 15d / 30d Anime Art Seal chips whenever an app is blocked
            if (app.isBlocked && !app.isOneWayLocked) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "One-Way Seal:",
                        style = MaterialTheme.typography.labelSmall,
                        color = SteelSlate
                    )
                    listOf(7, 15, 30).forEach { days ->
                        AnimeArtActionButton(
                            title = "${days}D SEAL",
                            artRes = R.drawable.img_btn_crimson_seal_1794758716734,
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
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                AnimeVectorSigil(
                                    emblem = AnimeEmblemType.GRIMOIRE_RUNE,
                                    tint = if (enabled) FreeCyan else SteelSlate,
                                    modifier = Modifier.size(11.dp)
                                )
                                Text(
                                    text = "$formattedWindow (Edit)",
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
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = startHrInput,
                            onValueChange = { startHrInput = it.filter { ch -> ch.isDigit() }.take(2) },
                            label = { Text("Start Hour (0–23)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = startMinInput,
                            onValueChange = { startMinInput = it.filter { ch -> ch.isDigit() }.take(2) },
                            label = { Text("Start Minute") },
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
                            label = { Text("End Hour (0–23)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = endMinInput,
                            onValueChange = { endMinInput = it.filter { ch -> ch.isDigit() }.take(2) },
                            label = { Text("End Minute") },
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
