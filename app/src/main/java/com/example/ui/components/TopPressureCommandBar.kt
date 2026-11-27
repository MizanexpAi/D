package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.Image
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.CycleMode
import com.example.data.LockPhase
import androidx.compose.ui.platform.LocalContext
import com.example.ui.theme.AppThemeController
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
import com.example.viewmodel.RuntimeUiState
import java.util.Locale

@Composable
fun TopPressureCommandBar(
    uiState: RuntimeUiState,
    isNoZeroDayCleared: Boolean,
    isForegroundServiceRunning: Boolean,
    isFocusAmbiencePlaying: Boolean,
    isFloatingBoardActive: Boolean = false,
    peerMessage: String,
    onUpdateMainFocus: (String) -> Unit,
    onOpenFloatingBoard: () -> Unit = {},
    onOpenQuizTimer: () -> Unit = {},
    onToggleCycleMode: () -> Unit,
    onSelectCycleMode: (CycleMode) -> Unit,
    onUpdateCycleParameters: (Int, Int, Int, Int, Boolean) -> Unit,
    onResetContinuousSession: () -> Unit,
    onToggleForegroundService: () -> Unit,
    onToggleFocusAmbience: () -> Unit,
    onToggleRouterConnected: () -> Unit,
    onToggleStrictNavBlock: () -> Unit,
    onToggleAudioSiren: () -> Unit,
    onTest3MinFreeWindow: (Int) -> Unit,
    onTestAutoReLockSlam: () -> Unit,
    onTestTabSwitchSiren: () -> Unit,
    onTestGuiltOverlay: () -> Unit
) {
    val context = LocalContext.current
    var showEditFocusDialog by remember { mutableStateOf(false) }
    var showCycleEngineDialog by remember { mutableStateOf(false) }
    var showDeepFocusDialog by remember { mutableStateOf(false) }
    var showQuickLabDrawer by remember { mutableStateOf(false) }

    val primaryAccent by animateColorAsState(
        targetValue = when (uiState.lockPhase) {
            LockPhase.HARD_LOCK_57M -> FreeCyan
            LockPhase.FREE_WINDOW_3M -> FreeGreen
            LockPhase.OUTSIDE_STUDY_HOURS -> WarningAmber
        },
        label = "PrimaryAccent"
    )

    val minutesLeft = uiState.phaseRemainingSeconds / 60
    val secondsLeft = uiState.phaseRemainingSeconds % 60
    val timerFormatted = String.format(Locale.US, "%02d:%02d", minutesLeft, secondsLeft)
    val studyMinsToday = (uiState.config.todayActiveReadingSeconds / 60L).toInt()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.Transparent)
            .padding(start = 10.dp, end = 10.dp, top = 2.dp, bottom = 2.dp)
            .testTag("sticky_top_pressure_bar")
    ) {
        // Teenage Engineering OP-M1 Top Hardware Status Rail
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Left: Red LED Pinpoint + Dot-Matrix OP-M1 Status + Live Countdown
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(6.dp))
                    .clickable { showEditFocusDialog = true }
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(if (uiState.lockPhase == LockPhase.HARD_LOCK_57M) com.example.ui.theme.TeSignalRed else com.example.ui.theme.TeCreamKeycap)
                )

                Spacer(modifier = Modifier.width(8.dp))

                Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = when (uiState.lockPhase) {
                                LockPhase.HARD_LOCK_57M -> "OP-M1"
                                LockPhase.FREE_WINDOW_3M -> "BREAK"
                                LockPhase.OUTSIDE_STUDY_HOURS -> if (!uiState.liveNetworkDetectedWifi) "AWAY" else "OP-FREE"
                            },
                            fontFamily = com.example.ui.theme.DotMatrixFontFamily,
                            fontSize = 15.sp,
                            color = com.example.ui.theme.TeCreamKeycap,
                            softWrap = false,
                            maxLines = 1
                        )

                        Text(
                            text = if (uiState.lockPhase == LockPhase.OUTSIDE_STUDY_HOURS) {
                                "${studyMinsToday}M"
                            } else {
                                timerFormatted
                            },
                            fontFamily = com.example.ui.theme.DotMatrixFontFamily,
                            color = if (uiState.lockPhase == LockPhase.HARD_LOCK_57M) com.example.ui.theme.TeCreamKeycap else SteelSlate,
                            fontSize = 15.sp,
                            softWrap = false,
                            maxLines = 1
                        )
                    }

                    Text(
                        text = uiState.config.mainFocus.uppercase(),
                        fontFamily = com.example.ui.theme.TechMonoFontFamily,
                        fontSize = 9.5.sp,
                        color = SteelSlate,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.width(6.dp))

            // Right: Industrial Matte Hardware Keycaps (Zero Neon Glow)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Surface(
                    color = if (isNoZeroDayCleared) com.example.ui.theme.TeCreamKeycap else com.example.ui.theme.TeModuleTop,
                    shape = RoundedCornerShape(4.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .border(
                            1.dp,
                            com.example.ui.theme.TeModuleRim,
                            RoundedCornerShape(4.dp)
                        )
                        .clickable { onToggleForegroundService() }
                        .testTag("no_zero_day_badge")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(if (isNoZeroDayCleared) com.example.ui.theme.TeKeycapInk else com.example.ui.theme.TeSignalRed)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (isNoZeroDayCleared) "OK" else "SYS",
                            fontFamily = com.example.ui.theme.TechMonoFontFamily,
                            color = if (isNoZeroDayCleared) com.example.ui.theme.TeKeycapInk else com.example.ui.theme.TeCreamKeycap,
                            fontWeight = FontWeight.Bold,
                            fontSize = 9.5.sp,
                            softWrap = false,
                            maxLines = 1
                        )
                    }
                }

                IconButton(
                    onClick = {
                        com.example.audio.SoundEngine.playAnimeTap()
                        onOpenFloatingBoard()
                    },
                    modifier = Modifier
                        .size(31.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (isFloatingBoardActive) com.example.ui.theme.TeCreamKeycap else com.example.ui.theme.TeModuleTop)
                        .border(1.dp, com.example.ui.theme.TeModuleRim, RoundedCornerShape(4.dp))
                        .testTag("btn_open_floating_board")
                ) {
                    Icon(
                        imageVector = Icons.Default.Layers,
                        contentDescription = "Floating Task & Study Windows",
                        tint = if (isFloatingBoardActive) com.example.ui.theme.TeKeycapInk else com.example.ui.theme.TeCreamKeycap,
                        modifier = Modifier.size(15.dp)
                    )
                }

                IconButton(
                    onClick = {
                        com.example.audio.SoundEngine.playAnimeTap()
                        showDeepFocusDialog = true
                    },
                    modifier = Modifier
                        .size(31.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (isFocusAmbiencePlaying) com.example.ui.theme.TeCreamKeycap else com.example.ui.theme.TeModuleTop)
                        .border(1.dp, com.example.ui.theme.TeModuleRim, RoundedCornerShape(4.dp))
                        .testTag("pill_focus_ambience")
                ) {
                    Icon(
                        imageVector = Icons.Default.Headphones,
                        contentDescription = "Focus Audio",
                        tint = if (isFocusAmbiencePlaying) com.example.ui.theme.TeKeycapInk else SteelSlate,
                        modifier = Modifier.size(15.dp)
                    )
                }

                IconButton(
                    onClick = {
                        com.example.audio.SoundEngine.playAnimeTap()
                        showCycleEngineDialog = true
                    },
                    modifier = Modifier
                        .size(31.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(com.example.ui.theme.TeModuleTop)
                        .border(1.dp, com.example.ui.theme.TeModuleRim, RoundedCornerShape(4.dp))
                        .testTag("btn_open_57_3_cycle_settings")
                ) {
                    Icon(
                        imageVector = Icons.Default.Tune,
                        contentDescription = "Timer Settings",
                        tint = com.example.ui.theme.TeCreamKeycap,
                        modifier = Modifier.size(15.dp)
                    )
                }

                IconButton(
                    onClick = {
                        com.example.audio.SoundEngine.playAnimeTap()
                        AppThemeController.toggleTheme(context)
                    },
                    modifier = Modifier
                        .size(31.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(com.example.ui.theme.TeModuleTop)
                        .border(1.dp, com.example.ui.theme.TeModuleRim, RoundedCornerShape(4.dp))
                        .testTag("btn_toggle_dark_light_theme")
                ) {
                    Icon(
                        imageVector = if (AppThemeController.isLightMode) Icons.Default.DarkMode else Icons.Default.LightMode,
                        contentDescription = if (AppThemeController.isLightMode) "Switch to Dark Theme" else "Switch to Light Theme",
                        tint = SteelSlate,
                        modifier = Modifier.size(15.dp)
                    )
                }

                IconButton(
                    onClick = {
                        com.example.audio.SoundEngine.playAnimeTap()
                        showQuickLabDrawer = !showQuickLabDrawer
                    },
                    modifier = Modifier
                        .size(31.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (showQuickLabDrawer) com.example.ui.theme.TeCreamKeycap else com.example.ui.theme.TeModuleTop)
                        .border(1.dp, com.example.ui.theme.TeModuleRim, RoundedCornerShape(4.dp))
                        .testTag("btn_toggle_quick_controls")
                ) {
                    Icon(
                        imageVector = Icons.Default.MoreHoriz,
                        contentDescription = "More Actions",
                        tint = if (showQuickLabDrawer) com.example.ui.theme.TeKeycapInk else SteelSlate,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        // Expandable Quick Studio Drawer (Only shown when tapping `⋯`)
        AnimatedVisibility(visible = showQuickLabDrawer) {
            Surface(
                color = BunkerSurface,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
                    .border(1.dp, BorderHairline, RoundedCornerShape(16.dp))
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(ElevatedBunker.copy(alpha = 0.7f))
                            .clickable { showEditFocusDialog = true }
                            .padding(horizontal = 10.dp, vertical = 7.dp)
                            .testTag("main_focus_row"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Goal: ${uiState.config.mainFocus}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TerminalWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Edit Goal",
                            tint = FreeCyan,
                            modifier = Modifier.size(13.dp)
                        )
                    }

                    // Teenage Engineering 7-Channel Hardware LED Selector Row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(ObsidianBlack)
                            .border(1.dp, BorderHairline, RoundedCornerShape(8.dp))
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = AppThemeController.activeSpectrumLabel(),
                            fontFamily = JetBrainsMonoFontFamily,
                            color = TerminalWhite,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 9.5.sp
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            // Mode 0: TE-07 All Channels Matrix Key
                            val isMatrix = AppThemeController.spectrumMode == 0
                            Box(
                                modifier = Modifier
                                    .height(18.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(if (isMatrix) TerminalWhite else ElevatedBunker)
                                    .border(
                                        width = 1.dp,
                                        color = if (isMatrix) TerminalWhite else BorderHairline,
                                        shape = RoundedCornerShape(4.dp)
                                    )
                                    .clickable {
                                        com.example.audio.SoundEngine.playAnimeTap()
                                        AppThemeController.selectSpectrumMode(context, 0)
                                    }
                                    .padding(horizontal = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "ALL",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    color = if (isMatrix) ObsidianBlack else SteelSlate,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 8.5.sp
                                )
                            }

                            com.example.ui.theme.Prismatic7Colors.forEachIndexed { idx, ledColor ->
                                val modeIdx = idx + 1
                                val selected = AppThemeController.spectrumMode == modeIdx
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(if (selected) ledColor else ObsidianBlack)
                                        .border(
                                            width = 1.dp,
                                            color = if (selected) TerminalWhite else BorderHairline,
                                            shape = RoundedCornerShape(3.dp)
                                        )
                                        .clickable {
                                            com.example.audio.SoundEngine.playAnimeTap()
                                            AppThemeController.selectSpectrumMode(context, modeIdx)
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(if (selected) 7.dp else 5.dp)
                                            .clip(CircleShape)
                                            .background(if (selected) ObsidianBlack else ledColor)
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SoftActionPill(
                            text = if (AppThemeController.isLightMode) "Light" else "Dark",
                            icon = if (AppThemeController.isLightMode) Icons.Default.LightMode else Icons.Default.DarkMode,
                            accentColor = WarningAmber,
                            tag = "chip_toggle_theme"
                        ) {
                            com.example.audio.SoundEngine.playAnimeTap()
                            AppThemeController.toggleTheme(context)
                        }
                        SoftActionPill("Quiz", Icons.Default.Timer, FreeGreen, "chip_open_quiz_timer") {
                            showQuickLabDrawer = false
                            onOpenQuizTimer()
                        }
                        SoftActionPill("Cycle", Icons.Default.Tune, FreeCyan, "chip_open_cycle_engine_modal") {
                            showCycleEngineDialog = true
                        }
                        SoftActionPill("57m", Icons.Default.Lock, FreeGreen, "btn_slam_57m_lock", onTestAutoReLockSlam)
                        SoftActionPill("3m", Icons.Default.LockOpen, FreeCyan, "btn_test_3m_break") {
                            onTest3MinFreeWindow(180)
                        }
                        SoftActionPill("Preview", Icons.Default.PlayArrow, WarningAmber, "btn_test_guilt_overlay", onTestGuiltOverlay)
                        SoftActionPill("Siren", Icons.Default.NotificationsActive, FreeCyan, "btn_test_tab_siren", onTestTabSwitchSiren)
                        SoftActionPill(
                            text = "Nav",
                            icon = if (uiState.config.strictNavHardBlock) Icons.Default.Lock else Icons.Default.LockOpen,
                            accentColor = if (uiState.config.strictNavHardBlock) FreeGreen else SteelSlate,
                            tag = "toggle_strict_nav_button",
                            onClick = onToggleStrictNavBlock
                        )
                        SoftActionPill(
                            text = "Wi-Fi",
                            icon = if (uiState.config.isHomeRouterConnected) Icons.Default.Wifi else Icons.Default.WifiOff,
                            accentColor = if (uiState.config.isHomeRouterConnected) FreeGreen else SteelSlate,
                            tag = "toggle_router_connected_button",
                            onClick = onToggleRouterConnected
                        )
                        SoftActionPill("Reset", Icons.Default.Refresh, SteelSlate, "chip_cycle_mode", onResetContinuousSession)
                        SoftActionPill(
                            text = if (uiState.isAudioSirenEnabled) "Sound" else "Mute",
                            icon = if (uiState.isAudioSirenEnabled) Icons.Default.VolumeUp else Icons.Default.VolumeOff,
                            accentColor = if (uiState.isAudioSirenEnabled) FreeCyan else SteelSlate,
                            tag = "toggle_audio_siren_button",
                            onClick = onToggleAudioSiren
                        )
                    }
                }
            }
        }

        // Clean 1px Swiss Technical Grid Divider under Top Command Bar
        Spacer(modifier = Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(BorderHairline)
        )
    }

    if (showCycleEngineDialog) {
        CycleEngineSettingsDialog(
            config = uiState.config,
            lockPhase = uiState.lockPhase,
            phaseRemainingSeconds = uiState.phaseRemainingSeconds,
            sessionElapsedSeconds = uiState.sessionElapsedSeconds,
            onSelectCycleMode = onSelectCycleMode,
            onUpdateCycleParameters = onUpdateCycleParameters,
            onResetContinuousSession = onResetContinuousSession,
            onTrigger3MinFreeBreakNow = { onTest3MinFreeWindow(180) },
            onSlam57mLockNow = onTestAutoReLockSlam,
            onDismiss = { showCycleEngineDialog = false }
        )
    }

    if (showDeepFocusDialog) {
        DeepFocusAudioDialog(
            is57mLockActive = uiState.is57mHardLockActive,
            onDismiss = { showDeepFocusDialog = false }
        )
    }

    if (showEditFocusDialog) {
        var draftFocus by remember(uiState.config.mainFocus) {
            mutableStateOf(uiState.config.mainFocus)
        }
        AlertDialog(
            onDismissRequest = { showEditFocusDialog = false },
            containerColor = BunkerSurface,
            title = {
                Text(
                    text = "Today's Study Goal",
                    style = MaterialTheme.typography.titleLarge,
                    color = TerminalWhite
                )
            },
            text = {
                OutlinedTextField(
                    value = draftFocus,
                    onValueChange = { draftFocus = it },
                    label = { Text("What are you focusing on today?") },
                    singleLine = false,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_main_focus")
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateMainFocus(draftFocus)
                        showEditFocusDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = FreeCyan),
                    modifier = Modifier.testTag("save_main_focus_button")
                ) {
                    Text("Save Goal", color = ObsidianBlack, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditFocusDialog = false }) {
                    Text("Cancel", color = SteelSlate)
                }
            }
        )
    }
}

@Composable
private fun SoftActionPill(
    text: String,
    icon: ImageVector,
    accentColor: Color,
    tag: String,
    onClick: () -> Unit
) {
    Surface(
        color = ElevatedBunker,
        shape = RoundedCornerShape(50),
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .border(1.dp, BorderHairline, RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .testTag(tag)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = text,
                tint = accentColor,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                color = accentColor,
                fontWeight = FontWeight.SemiBold,
                softWrap = false,
                maxLines = 1
            )
        }
    }
}
