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

    val pillSurface = BunkerSurface
    val pillBorder = BorderHairline
    val iconShape = RoundedCornerShape(12.dp)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(ObsidianBlack)
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .testTag("sticky_top_pressure_bar")
    ) {
        // Minimalist Commercial Material 3 Top Header Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Left: Clean Status Chip (Tap to edit Today's Study Goal)
            Surface(
                color = pillSurface,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f, fill = false)
                    .clip(RoundedCornerShape(12.dp))
                    .border(1.dp, pillBorder, RoundedCornerShape(12.dp))
                    .clickable { showEditFocusDialog = true }
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                ) {
                    val dotColor = when (uiState.lockPhase) {
                        LockPhase.HARD_LOCK_57M -> LockdownRed
                        LockPhase.FREE_WINDOW_3M -> FreeGreen
                        LockPhase.OUTSIDE_STUDY_HOURS -> if (!uiState.liveNetworkDetectedWifi) FreeGreen else FreeCyan
                    }
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(dotColor)
                    )
                    Text(
                        text = when (uiState.lockPhase) {
                            LockPhase.HARD_LOCK_57M -> "Focus Lock · $timerFormatted"
                            LockPhase.FREE_WINDOW_3M -> "Break · $timerFormatted"
                            LockPhase.OUTSIDE_STUDY_HOURS -> if (!uiState.liveNetworkDetectedWifi) "Outside · Free" else "Coramin · ${studyMinsToday}m"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = TerminalWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            // Right: 4 Clean Material 3 Tonal Icon Buttons (40dp touch target, 12dp radius)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(
                    onClick = {
                        com.example.audio.SoundEngine.playAnimeTap()
                        onOpenFloatingBoard()
                    },
                    modifier = Modifier
                        .size(40.dp)
                        .clip(iconShape)
                        .background(if (isFloatingBoardActive) FreeCyan.copy(alpha = 0.18f) else pillSurface)
                        .border(1.dp, if (isFloatingBoardActive) FreeCyan.copy(alpha = 0.45f) else pillBorder, iconShape)
                        .testTag("btn_open_floating_board")
                ) {
                    Icon(
                        imageVector = Icons.Default.Layers,
                        contentDescription = "Floating Task & Study Windows",
                        tint = if (isFloatingBoardActive) FreeCyan else SteelSlate,
                        modifier = Modifier.size(19.dp)
                    )
                }

                IconButton(
                    onClick = {
                        com.example.audio.SoundEngine.playAnimeTap()
                        showDeepFocusDialog = true
                    },
                    modifier = Modifier
                        .size(40.dp)
                        .clip(iconShape)
                        .background(if (isFocusAmbiencePlaying) FreeGreen.copy(alpha = 0.18f) else pillSurface)
                        .border(1.dp, if (isFocusAmbiencePlaying) FreeGreen.copy(alpha = 0.45f) else pillBorder, iconShape)
                        .testTag("pill_focus_ambience")
                ) {
                    Icon(
                        imageVector = Icons.Default.Headphones,
                        contentDescription = "Focus Audio",
                        tint = if (isFocusAmbiencePlaying) FreeGreen else SteelSlate,
                        modifier = Modifier.size(19.dp)
                    )
                }

                IconButton(
                    onClick = {
                        com.example.audio.SoundEngine.playAnimeTap()
                        showCycleEngineDialog = true
                    },
                    modifier = Modifier
                        .size(40.dp)
                        .clip(iconShape)
                        .background(pillSurface)
                        .border(1.dp, pillBorder, iconShape)
                        .testTag("btn_open_57_3_cycle_settings")
                ) {
                    Icon(
                        imageVector = Icons.Default.Tune,
                        contentDescription = "Timer Settings",
                        tint = SteelSlate,
                        modifier = Modifier.size(19.dp)
                    )
                }

                IconButton(
                    onClick = {
                        com.example.audio.SoundEngine.playAnimeTap()
                        showQuickLabDrawer = !showQuickLabDrawer
                    },
                    modifier = Modifier
                        .size(40.dp)
                        .clip(iconShape)
                        .background(if (showQuickLabDrawer) FreeCyan.copy(alpha = 0.18f) else pillSurface)
                        .border(1.dp, if (showQuickLabDrawer) FreeCyan.copy(alpha = 0.45f) else pillBorder, iconShape)
                        .testTag("btn_toggle_quick_controls")
                ) {
                    Icon(
                        imageVector = Icons.Default.MoreHoriz,
                        contentDescription = "More Actions",
                        tint = if (showQuickLabDrawer) FreeCyan else SteelSlate,
                        modifier = Modifier.size(19.dp)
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

                    // Clean Accent Color Selector Row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(ElevatedBunker)
                            .border(1.dp, BorderHairline, RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Accent · ${AppThemeController.activeSpectrumLabel()}",
                            style = MaterialTheme.typography.labelMedium,
                            color = TerminalWhite
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            val isDefault = AppThemeController.spectrumMode == 0
                            Surface(
                                color = if (isDefault) FreeCyan else BunkerSurface,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .border(
                                        width = 1.dp,
                                        color = if (isDefault) FreeCyan else BorderHairline,
                                        shape = RoundedCornerShape(8.dp)
                                    )
                                    .clickable {
                                        com.example.audio.SoundEngine.playAnimeTap()
                                        AppThemeController.selectSpectrumMode(context, 0)
                                    }
                            ) {
                                Text(
                                    text = "Auto",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isDefault) Color.White else SteelSlate,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }

                            com.example.ui.theme.Prismatic7Colors.forEachIndexed { idx, tintColor ->
                                val modeIdx = idx + 1
                                val selected = AppThemeController.spectrumMode == modeIdx
                                Box(
                                    modifier = Modifier
                                        .size(18.dp)
                                        .clip(CircleShape)
                                        .background(tintColor)
                                        .border(
                                            width = if (selected) 2.dp else 1.dp,
                                            color = if (selected) TerminalWhite else BorderHairline,
                                            shape = CircleShape
                                        )
                                        .clickable {
                                            com.example.audio.SoundEngine.playAnimeTap()
                                            AppThemeController.selectSpectrumMode(context, modeIdx)
                                        }
                                )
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
