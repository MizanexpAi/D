package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Router
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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

    // Persisted AppBlock / Stay Focused Strict Mode & Reels/Shorts Blocker States
    var strictPinLockActive by remember {
        mutableStateOf(prefs.getBoolean(CoraminFocusAccessibilityService.KEY_STRICT_MODE, true))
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

    var isOsAccessibilityEnabled by remember {
        mutableStateOf(CoraminFocusAccessibilityService.isAccessibilityServiceEnabled(context))
    }

    // Anti-Cheat Strict Mode Challenge Dialog State
    var pendingProtectedAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    var challengeMathInput by remember { mutableStateOf("") }
    var challengePhraseInput by remember { mutableStateOf("") }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                isOsAccessibilityEnabled = CoraminFocusAccessibilityService.isAccessibilityServiceEnabled(context)
                totalBlockedIntercepts = prefs.getInt(CoraminFocusAccessibilityService.KEY_TOTAL_BLOCKED_INTERCEPTS, 0)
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
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag("router_config_screen"),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // 1. 57/3 Cycle Schedule Settings Card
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

        // 2. AppBlock / Stay Focused / Regain Real OS-Level Strict Mode & Reels/Shorts Shield
        Surface(
            color = BunkerSurface,
            shape = RoundedCornerShape(24.dp),
            shadowElevation = 5.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, LockdownRed.copy(alpha = 0.45f), RoundedCornerShape(24.dp))
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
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
                                .background(LockdownRed.copy(alpha = 0.2f)),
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
                                text = "Strict Mode & Shorts/Reels Blocker",
                                style = MaterialTheme.typography.titleMedium,
                                color = TerminalWhite,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "100% Free Premium Blocker • Intercepted: $totalBlockedIntercepts times",
                                style = MaterialTheme.typography.bodySmall,
                                color = FreeGreen
                            )
                        }
                    }

                    Surface(
                        color = if (strictPinLockActive) LockdownRed.copy(alpha = 0.2f) else ElevatedBunker,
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

                // Real Android Accessibility Service Activation Banner
                Surface(
                    color = if (isOsAccessibilityEnabled) FreeGreen.copy(alpha = 0.14f) else WarningAmber.copy(alpha = 0.15f),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            1.dp,
                            if (isOsAccessibilityEnabled) FreeGreen.copy(alpha = 0.5f) else WarningAmber.copy(alpha = 0.6f),
                            RoundedCornerShape(16.dp)
                        )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = if (isOsAccessibilityEnabled) Icons.Default.CheckCircle else Icons.Default.Security,
                                contentDescription = null,
                                tint = if (isOsAccessibilityEnabled) FreeGreen else WarningAmber,
                                modifier = Modifier.size(20.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isOsAccessibilityEnabled) {
                                        "OS Shorts & App Blocker: ACTIVE ✅"
                                    } else {
                                        "Activate Real OS Shorts & App Blocker"
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (isOsAccessibilityEnabled) FreeGreen else TerminalWhite,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (isOsAccessibilityEnabled) {
                                        "Actively blocking YouTube Shorts, Reels, TikTok & blacklisted apps across your phone."
                                    } else {
                                        "Tap 'Enable' → Installed Apps → Coramin OS → Turn ON to block Shorts & Reels outside this app."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SteelSlate,
                                    fontSize = 11.sp
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        Button(
                            onClick = {
                                CoraminFocusAccessibilityService.openAccessibilitySettings(context)
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isOsAccessibilityEnabled) ElevatedBunker else WarningAmber,
                                contentColor = if (isOsAccessibilityEnabled) FreeGreen else ObsidianBlack
                            ),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                text = if (isOsAccessibilityEnabled) "Settings" else "Enable",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.ExtraBold,
                                softWrap = false,
                                maxLines = 1
                            )
                        }
                    }
                }

                // Strict Mode Lock Row
                Surface(
                    color = ObsidianBlack.copy(alpha = 0.65f),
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
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = null,
                                tint = WarningAmber,
                                modifier = Modifier.size(18.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Hardcore Strict Mode (Anti-Cheat Lock)",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = TerminalWhite,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Locks notification 'Pause' button & requires Anti-Cheat Challenge to disable during 57m focus",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SteelSlate,
                                    fontSize = 11.sp
                                )
                            }
                        }
                        Switch(
                            checked = strictPinLockActive,
                            onCheckedChange = { wantEnabled ->
                                if (!wantEnabled) {
                                    guardWithStrictMode {
                                        strictPinLockActive = false
                                        prefs.edit().putBoolean(CoraminFocusAccessibilityService.KEY_STRICT_MODE, false).apply()
                                    }
                                } else {
                                    strictPinLockActive = true
                                    prefs.edit().putBoolean(CoraminFocusAccessibilityService.KEY_STRICT_MODE, true).apply()
                                }
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = ObsidianBlack,
                                checkedTrackColor = LockdownRed
                            )
                        )
                    }
                }

                // Short-Video Feed Blockers (YouTube Shorts, Instagram Reels, TikTok, Facebook Watch)
                Text(
                    text = "Short-Video & Social Feed Shield (Saved to OS Service)",
                    style = MaterialTheme.typography.labelMedium,
                    color = FreeCyan,
                    fontWeight = FontWeight.Bold
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BlockerChipToggle(
                        title = "YouTube Shorts",
                        enabled = blockYoutubeShorts,
                        onToggle = {
                            if (blockYoutubeShorts) {
                                guardWithStrictMode {
                                    blockYoutubeShorts = false
                                    prefs.edit().putBoolean(CoraminFocusAccessibilityService.KEY_BLOCK_YOUTUBE_SHORTS, false).apply()
                                }
                            } else {
                                blockYoutubeShorts = true
                                prefs.edit().putBoolean(CoraminFocusAccessibilityService.KEY_BLOCK_YOUTUBE_SHORTS, true).apply()
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )
                    BlockerChipToggle(
                        title = "Instagram Reels",
                        enabled = blockInstagramReels,
                        onToggle = {
                            if (blockInstagramReels) {
                                guardWithStrictMode {
                                    blockInstagramReels = false
                                    prefs.edit().putBoolean(CoraminFocusAccessibilityService.KEY_BLOCK_INSTAGRAM_REELS, false).apply()
                                }
                            } else {
                                blockInstagramReels = true
                                prefs.edit().putBoolean(CoraminFocusAccessibilityService.KEY_BLOCK_INSTAGRAM_REELS, true).apply()
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BlockerChipToggle(
                        title = "TikTok Feed",
                        enabled = blockTikTokFeed,
                        onToggle = {
                            if (blockTikTokFeed) {
                                guardWithStrictMode {
                                    blockTikTokFeed = false
                                    prefs.edit().putBoolean(CoraminFocusAccessibilityService.KEY_BLOCK_TIKTOK, false).apply()
                                }
                            } else {
                                blockTikTokFeed = true
                                prefs.edit().putBoolean(CoraminFocusAccessibilityService.KEY_BLOCK_TIKTOK, true).apply()
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )
                    BlockerChipToggle(
                        title = "Facebook Watch",
                        enabled = blockFacebookWatch,
                        onToggle = {
                            if (blockFacebookWatch) {
                                guardWithStrictMode {
                                    blockFacebookWatch = false
                                    prefs.edit().putBoolean(CoraminFocusAccessibilityService.KEY_BLOCK_FACEBOOK, false).apply()
                                }
                            } else {
                                blockFacebookWatch = true
                                prefs.edit().putBoolean(CoraminFocusAccessibilityService.KEY_BLOCK_FACEBOOK, true).apply()
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )
                }

                // AppBlock Style Recurring Study Schedules
                Text(
                    text = "Recurring Study Block Schedules",
                    style = MaterialTheme.typography.labelMedium,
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

        // 3. Study Hours & Home Wi-Fi Settings Card
        Surface(
            color = BunkerSurface,
            shape = RoundedCornerShape(24.dp),
            shadowElevation = 5.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, BorderHairline.copy(alpha = 0.7f), RoundedCornerShape(24.dp))
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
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
                    Column {
                        Text(
                            text = "Study Hours & Home Wi-Fi",
                            style = MaterialTheme.typography.titleMedium,
                            color = TerminalWhite,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Set your active focus hours, Wi-Fi network, and blocked distractions",
                            style = MaterialTheme.typography.bodySmall,
                            color = SteelSlate
                        )
                    }
                }

                // Study Hours Row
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

                // Home Router Wi-Fi Identifier & Gateway IP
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

                // Home Router Connected State Toggle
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

                // Blacklisted Apps & Sites
                OutlinedTextField(
                    value = blacklistedApps,
                    onValueChange = { blacklistedApps = it },
                    label = { Text("Blocked Apps During Focus") },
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
            }
        }

        // 4. Clean Automation & Export Card (Single full-width Copy button — never wraps into 5 cramped lines!)
        Surface(
            color = BunkerSurface,
            shape = RoundedCornerShape(24.dp),
            shadowElevation = 4.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, BorderHairline.copy(alpha = 0.7f), RoundedCornerShape(24.dp))
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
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
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(FreeCyan.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Terminal,
                                contentDescription = null,
                                tint = FreeCyan,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Router & Device Automation",
                                style = MaterialTheme.typography.titleMedium,
                                color = TerminalWhite,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Export firewall rules for Router, MacroDroid, or Tasker",
                                style = MaterialTheme.typography.bodySmall,
                                color = SteelSlate
                            )
                        }
                    }

                    Text(
                        text = if (showExportCodePreview) "Hide Script" else "View Script",
                        style = MaterialTheme.typography.labelMedium,
                        color = FreeCyan,
                        fontWeight = FontWeight.Bold,
                        softWrap = false,
                        maxLines = 1,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { showExportCodePreview = !showExportCodePreview }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }

                // Clean Pill Selector Tabs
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
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) ObsidianBlack else TerminalWhite,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                softWrap = false,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                        }
                    }
                }

                if (showExportCodePreview) {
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
                } else {
                    Box(modifier = Modifier.testTag("generated_script_box"))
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
                        fontWeight = FontWeight.Bold,
                        softWrap = false,
                        maxLines = 1
                    )
                }
            }
        }
    }

    // Strict Mode Anti-Cheat Challenge Modal (prevents bypassing blockers during 57m focus!)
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
private fun BlockerChipToggle(
    title: String,
    enabled: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = if (enabled) LockdownRed.copy(alpha = 0.16f) else ElevatedBunker.copy(alpha = 0.65f),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .border(
                width = 1.dp,
                color = if (enabled) LockdownRed.copy(alpha = 0.65f) else BorderHairline,
                shape = RoundedCornerShape(14.dp)
            )
            .clickable(onClick = onToggle)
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
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Default.Block,
                    contentDescription = null,
                    tint = if (enabled) LockdownRed else SteelSlate,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (enabled) TerminalWhite else SteelSlate,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = if (enabled) "BLOCKED" else "OFF",
                style = MaterialTheme.typography.labelSmall,
                fontSize = 9.sp,
                color = if (enabled) LockdownRed else SteelSlate,
                fontWeight = FontWeight.ExtraBold,
                softWrap = false,
                maxLines = 1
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
