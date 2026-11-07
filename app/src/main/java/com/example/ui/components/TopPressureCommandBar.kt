package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Tune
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CycleMode
import com.example.data.LockPhase
import com.example.ui.theme.BorderHairline
import com.example.ui.theme.BunkerSurface
import com.example.ui.theme.ElevatedBunker
import com.example.ui.theme.FreeCyan
import com.example.ui.theme.FreeGreen
import com.example.ui.theme.FreeGreenDim
import com.example.ui.theme.LockdownRed
import com.example.ui.theme.LockdownRedBright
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
    peerMessage: String,
    onUpdateMainFocus: (String) -> Unit,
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
    var showEditFocusDialog by remember { mutableStateOf(false) }
    var showCycleEngineDialog by remember { mutableStateOf(false) }
    var showDeepFocusDialog by remember { mutableStateOf(false) }
    var showQuickLabDrawer by remember { mutableStateOf(false) }

    val primaryAccent by animateColorAsState(
        targetValue = when (uiState.lockPhase) {
            LockPhase.HARD_LOCK_57M -> LockdownRed
            LockPhase.FREE_WINDOW_3M -> FreeCyan
            LockPhase.OUTSIDE_STUDY_HOURS -> WarningAmber
        },
        label = "PrimaryAccent"
    )

    val secondaryAccent by animateColorAsState(
        targetValue = when (uiState.lockPhase) {
            LockPhase.HARD_LOCK_57M -> RoyalViolet
            LockPhase.FREE_WINDOW_3M -> FreeGreen
            LockPhase.OUTSIDE_STUDY_HOURS -> FreeCyan
        },
        label = "SecondaryAccent"
    )

    val minutesLeft = uiState.phaseRemainingSeconds / 60
    val secondsLeft = uiState.phaseRemainingSeconds % 60
    val timerFormatted = String.format(Locale.US, "%02d:%02d", minutesLeft, secondsLeft)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(ObsidianBlack)
            .padding(horizontal = 10.dp, vertical = 4.dp)
            .testTag("sticky_top_pressure_bar")
    ) {
        // Ultra-Sleek Compact 1-Row Top Bar (frees 35% vertical screen space for PDF & Habits)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            primaryAccent.copy(alpha = 0.20f),
                            BunkerSurface,
                            secondaryAccent.copy(alpha = 0.16f)
                        )
                    )
                )
                .border(
                    width = 1.dp,
                    brush = Brush.horizontalGradient(
                        colors = listOf(primaryAccent.copy(alpha = 0.55f), secondaryAccent.copy(alpha = 0.35f))
                    ),
                    shape = RoundedCornerShape(18.dp)
                )
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // Left: Compact Circular Ring + Countdown Timer + Mode Pill
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .weight(1f)
                            .clickable { showCycleEngineDialog = true }
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.size(38.dp)
                        ) {
                            Canvas(modifier = Modifier.size(38.dp)) {
                                drawArc(
                                    color = BorderHairline,
                                    startAngle = -90f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
                                )
                                drawArc(
                                    brush = Brush.sweepGradient(
                                        listOf(primaryAccent, secondaryAccent, primaryAccent)
                                    ),
                                    startAngle = -90f,
                                    sweepAngle = 360f * uiState.cycleProgressFraction.coerceIn(0.06f, 1f),
                                    useCenter = false,
                                    style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
                                )
                            }
                            Icon(
                                imageVector = if (uiState.is3mFreeWindowActive) Icons.Default.LockOpen else Icons.Default.Lock,
                                contentDescription = null,
                                tint = primaryAccent,
                                modifier = Modifier.size(16.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(10.dp))

                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = timerFormatted,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = TerminalWhite,
                                    fontWeight = FontWeight.ExtraBold,
                                    softWrap = false,
                                    maxLines = 1
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Surface(
                                    color = primaryAccent.copy(alpha = 0.2f),
                                    shape = RoundedCornerShape(50)
                                ) {
                                    Text(
                                        text = when (uiState.lockPhase) {
                                            LockPhase.HARD_LOCK_57M -> "Strict 57m"
                                            LockPhase.FREE_WINDOW_3M -> "3m Break"
                                            LockPhase.OUTSIDE_STUDY_HOURS -> "Standby"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = primaryAccent,
                                        fontWeight = FontWeight.Bold,
                                        softWrap = false,
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                text = uiState.config.mainFocus,
                                style = MaterialTheme.typography.labelSmall,
                                color = SteelSlate,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .clickable { showEditFocusDialog = true }
                                    .testTag("main_focus_row")
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(6.dp))

                    // Right: Compact Action Icons (Goal Badge, Audio, Cycle Settings, More)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Surface(
                            color = if (isNoZeroDayCleared) FreeGreenDim else ObsidianBlack.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .border(
                                    1.dp,
                                    if (isNoZeroDayCleared) FreeGreen.copy(alpha = 0.65f) else BorderHairline,
                                    RoundedCornerShape(50)
                                )
                                .clickable(onClick = onToggleForegroundService)
                                .testTag("no_zero_day_badge")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                            ) {
                                Icon(
                                    imageVector = if (isNoZeroDayCleared) Icons.Default.CheckCircle else Icons.Default.Shield,
                                    contentDescription = "Goal Status",
                                    tint = if (isNoZeroDayCleared) FreeGreen else SteelSlate,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (isNoZeroDayCleared) "Goal Met" else "Guard",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isNoZeroDayCleared) FreeGreen else TerminalWhite,
                                    fontWeight = FontWeight.Bold,
                                    softWrap = false,
                                    maxLines = 1
                                )
                            }
                        }

                        IconButton(
                            onClick = { showDeepFocusDialog = true },
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(if (isFocusAmbiencePlaying) FreeCyan.copy(alpha = 0.24f) else ElevatedBunker)
                                .testTag("pill_focus_ambience")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Headphones,
                                contentDescription = "Deep Focus Audio",
                                tint = if (isFocusAmbiencePlaying) FreeCyan else TerminalWhite,
                                modifier = Modifier.size(16.dp)
                            )
                        }

                        IconButton(
                            onClick = { showCycleEngineDialog = true },
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(ElevatedBunker)
                                .testTag("btn_open_57_3_cycle_settings")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Tune,
                                contentDescription = "57/3 Cycle Settings",
                                tint = FreeCyan,
                                modifier = Modifier.size(16.dp)
                            )
                        }

                        IconButton(
                            onClick = { showQuickLabDrawer = !showQuickLabDrawer },
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(if (showQuickLabDrawer) FreeCyan.copy(alpha = 0.25f) else ElevatedBunker)
                                .testTag("btn_toggle_quick_controls")
                        ) {
                            Icon(
                                imageVector = Icons.Default.MoreVert,
                                contentDescription = "Quick Tools",
                                tint = if (showQuickLabDrawer) FreeCyan else TerminalWhite,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                // Expandable Drawer (Hidden by default so screen stays clean & spacious)
                AnimatedVisibility(visible = showQuickLabDrawer) {
                    Column(
                        modifier = Modifier.padding(top = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(ObsidianBlack.copy(alpha = 0.6f))
                                .clickable { showEditFocusDialog = true }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Daily Goal: ${uiState.config.mainFocus}",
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

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            SoftActionPill("Cycle Settings", FreeCyan, "chip_open_cycle_engine_modal") {
                                showCycleEngineDialog = true
                            }
                            SoftActionPill("Switch Mode", FreeGreen, "chip_cycle_mode", onToggleCycleMode)
                            SoftActionPill("3m Break", FreeCyan, "btn_test_3m_break") {
                                onTest3MinFreeWindow(180)
                            }
                            SoftActionPill("5s Re-Lock", FreeGreen, "btn_test_5s_relock") {
                                onTest3MinFreeWindow(5)
                            }
                            SoftActionPill("Focus Lock", LockdownRedBright, "btn_slam_57m_lock", onTestAutoReLockSlam)
                            SoftActionPill("Test Alarm", WarningAmber, "btn_test_tab_siren", onTestTabSwitchSiren)
                            SoftActionPill("Idle Alert", LockdownRedBright, "btn_test_guilt_flash", onTestGuiltOverlay)
                            SoftActionPill(
                                if (uiState.config.isHomeRouterConnected) "Wi-Fi Bound" else "Wi-Fi Unbound",
                                FreeCyan,
                                "chip_router_toggle",
                                onToggleRouterConnected
                            )
                            SoftActionPill(
                                if (uiState.isAudioSirenEnabled) "Sound On" else "Muted",
                                SteelSlate,
                                "toggle_audio_siren_button",
                                onToggleAudioSiren
                            )
                            SoftActionPill(
                                if (uiState.config.strictNavHardBlock) "Tab Lock On" else "Tab Lock Off",
                                SteelSlate,
                                "btn_toggle_strict_nav",
                                onToggleStrictNavBlock
                            )
                        }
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
                    text = "Today's Main Focus Goal",
                    style = MaterialTheme.typography.titleLarge,
                    color = TerminalWhite
                )
            },
            text = {
                OutlinedTextField(
                    value = draftFocus,
                    onValueChange = { draftFocus = it },
                    label = { Text("What do you want to accomplish today?") },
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
    accentColor: Color,
    tag: String,
    onClick: () -> Unit
) {
    Surface(
        color = ElevatedBunker,
        shape = RoundedCornerShape(50),
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .testTag(tag)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = accentColor,
            fontWeight = FontWeight.Bold,
            softWrap = false,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}
