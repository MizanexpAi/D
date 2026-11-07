package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.SettingsSuggest
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.CycleMode
import com.example.data.LockPhase
import com.example.data.SystemConfigState
import com.example.ui.theme.BorderHairline
import com.example.ui.theme.BunkerSurface
import com.example.ui.theme.ElevatedBunker
import com.example.ui.theme.FreeCyan
import com.example.ui.theme.FreeGreen
import com.example.ui.theme.LockdownRed
import com.example.ui.theme.LockdownRedBright
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.SteelSlate
import com.example.ui.theme.TerminalWhite
import com.example.ui.theme.WarningAmber
import java.time.LocalTime
import java.util.Locale

@Composable
fun CycleEngineSettingsModule(
    config: SystemConfigState,
    lockPhase: LockPhase,
    phaseRemainingSeconds: Int,
    sessionElapsedSeconds: Int,
    onSelectCycleMode: (CycleMode) -> Unit,
    onUpdateCycleParameters: (
        clockBreakStartMin: Int,
        sessionLockMins: Int,
        sessionBreakMins: Int,
        guiltIdleSeconds: Int,
        autoForcePdfOnRelock: Boolean
    ) -> Unit,
    onResetContinuousSession: () -> Unit,
    onTrigger3MinFreeBreakNow: () -> Unit,
    onSlam57mLockNow: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isClockAligned = config.cycleMode == CycleMode.CLOCK_ALIGNED
    val now = LocalTime.now()
    val clockTimeStr = String.format(Locale.US, "%02d:%02d", now.hour, now.minute)
    val remMin = phaseRemainingSeconds / 60
    val remSec = phaseRemainingSeconds % 60
    val accentColor = if (lockPhase == LockPhase.FREE_WINDOW_3M) FreeGreen else FreeCyan

    Surface(
        color = BunkerSurface,
        shape = RoundedCornerShape(24.dp),
        shadowElevation = 6.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("cycle_engine_settings_module")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, accentColor.copy(alpha = 0.35f), RoundedCornerShape(24.dp))
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Clean Header & Active Mode Pill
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
                            .background(FreeCyan.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.SettingsSuggest,
                            contentDescription = null,
                            tint = FreeCyan,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "57/3 Cycle Schedule",
                            style = MaterialTheme.typography.titleMedium,
                            color = TerminalWhite,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Choose how your 57m focus and 3m break cycles run",
                            style = MaterialTheme.typography.bodySmall,
                            color = SteelSlate
                        )
                    }
                }

                Surface(
                    color = FreeCyan.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        text = if (isClockAligned) "Clock Hour" else "Session Timer",
                        style = MaterialTheme.typography.labelSmall,
                        color = FreeCyan,
                        fontWeight = FontWeight.Bold,
                        softWrap = false,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }
            }

            // 2. Smooth 60-Minute Cycle Timeline Preview
            Surface(
                color = ObsidianBlack.copy(alpha = 0.65f),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isClockAligned) {
                                "Time: $clockTimeStr • Break :${String.format(Locale.US, "%02d", config.clockBreakStartMinute)}"
                            } else {
                                "Elapsed: ${sessionElapsedSeconds / 60}m ${sessionElapsedSeconds % 60}s / 60m"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = SteelSlate,
                            maxLines = 1,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = String.format(Locale.US, "%02d:%02d left", remMin, remSec),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (lockPhase == LockPhase.FREE_WINDOW_3M) FreeGreen else LockdownRedBright,
                            fontWeight = FontWeight.Bold,
                            softWrap = false,
                            maxLines = 1
                        )
                    }

                    val lockRatio = (config.sessionLockMinutes / 60f).coerceIn(0.75f, 0.96f)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(22.dp)
                            .clip(RoundedCornerShape(50))
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(lockRatio)
                                .fillMaxHeight()
                                .background(LockdownRed.copy(alpha = 0.85f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${config.sessionLockMinutes}m Deep Focus Lock",
                                style = MaterialTheme.typography.labelSmall,
                                color = TerminalWhite,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 10.sp
                            )
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f - lockRatio)
                                .fillMaxHeight()
                                .background(FreeGreen),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "3m",
                                style = MaterialTheme.typography.labelSmall,
                                color = ObsidianBlack,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // 3. Mode Selection Cards: Fixed Clock Hour vs Continuous Session
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CycleModeArchitectureCard(
                    isSelected = isClockAligned,
                    title = "Fixed Clock Hour",
                    badge = "XX:00 to XX:57",
                    description = "Syncs with the real clock. Unlocks a 3-minute break at the end of every hour (XX:57–XX:00).",
                    accentColor = FreeCyan,
                    icon = Icons.Default.AccessTime,
                    tag = "card_mode_fixed_clock",
                    onClick = { onSelectCycleMode(CycleMode.CLOCK_ALIGNED) },
                    modifier = Modifier.weight(1f)
                )

                CycleModeArchitectureCard(
                    isSelected = !isClockAligned,
                    title = "Continuous Session",
                    badge = "57m Study → 3m Break",
                    description = "Runs like a stopwatch. Unlocks your 3-minute break after 57 full minutes of study.",
                    accentColor = FreeGreen,
                    icon = Icons.Default.Timer,
                    tag = "card_mode_continuous_session",
                    onClick = { onSelectCycleMode(CycleMode.SESSION_57_3) },
                    modifier = Modifier.weight(1f)
                )
            }

            // 4. Fine-Tuning Options Card
            Surface(
                color = ElevatedBunker.copy(alpha = 0.65f),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (isClockAligned) {
                        Text(
                            text = "Hourly Break Timing",
                            style = MaterialTheme.typography.labelMedium,
                            color = TerminalWhite,
                            fontWeight = FontWeight.SemiBold
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(55, 56, 57).forEach { minStart ->
                                val breakLen = 60 - minStart
                                val active = config.clockBreakStartMinute == minStart
                                Surface(
                                    color = if (active) FreeCyan else ObsidianBlack.copy(alpha = 0.65f),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            onUpdateCycleParameters(
                                                minStart,
                                                minStart,
                                                breakLen,
                                                config.guiltIdleThresholdSeconds,
                                                config.autoForcePdfOnRelock
                                            )
                                        }
                                        .testTag("btn_clock_split_$minStart")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(vertical = 8.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = ":${minStart} to :00",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (active) ObsidianBlack else TerminalWhite,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "${minStart}m / ${breakLen}m",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (active) ObsidianBlack else SteelSlate,
                                            fontSize = 10.sp
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Session Stopwatch",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = TerminalWhite,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Restart your 57-minute session timer from 57:00",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SteelSlate
                                )
                            }
                            Button(
                                onClick = onResetContinuousSession,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = FreeGreen,
                                    contentColor = ObsidianBlack
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.testTag("btn_reset_continuous_session")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.RestartAlt,
                                    contentDescription = "Reset 57m Session",
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Reset 57:00",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    // Idle Reminder Timeout Selector
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Idle Study Reminder",
                            style = MaterialTheme.typography.labelMedium,
                            color = TerminalWhite
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(120 to "2 min", 180 to "3 min", 300 to "5 min").forEach { (sec, label) ->
                                val selected = config.guiltIdleThresholdSeconds == sec
                                Surface(
                                    color = if (selected) LockdownRed else ObsidianBlack.copy(alpha = 0.6f),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable {
                                            onUpdateCycleParameters(
                                                config.clockBreakStartMinute,
                                                config.sessionLockMinutes,
                                                config.sessionBreakMinutes,
                                                sec,
                                                config.autoForcePdfOnRelock
                                            )
                                        }
                                        .testTag("btn_guilt_timeout_$sec")
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TerminalWhite,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Auto Return to PDF Reader Toggle
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Auto-Return to PDF Reader",
                                style = MaterialTheme.typography.labelMedium,
                                color = TerminalWhite,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Automatically switches back to your book when the 3m break ends",
                                style = MaterialTheme.typography.bodySmall,
                                color = SteelSlate
                            )
                        }
                        Switch(
                            checked = config.autoForcePdfOnRelock,
                            onCheckedChange = { enabled ->
                                onUpdateCycleParameters(
                                    config.clockBreakStartMinute,
                                    config.sessionLockMinutes,
                                    config.sessionBreakMinutes,
                                    config.guiltIdleThresholdSeconds,
                                    enabled
                                )
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = ObsidianBlack,
                                checkedTrackColor = FreeCyan
                            ),
                            modifier = Modifier.testTag("switch_auto_force_pdf_relock")
                        )
                    }
                }
            }

            // 5. Quick Phase Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onTrigger3MinFreeBreakNow,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("btn_module_trigger_3m_break")
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = null,
                        tint = FreeGreen,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Start 3m Break",
                        style = MaterialTheme.typography.labelMedium,
                        color = FreeGreen,
                        fontWeight = FontWeight.Bold
                    )
                }

                Button(
                    onClick = onSlam57mLockNow,
                    colors = ButtonDefaults.buttonColors(containerColor = LockdownRed),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("btn_module_slam_57m_lock")
                ) {
                    Icon(
                        imageVector = Icons.Default.Bolt,
                        contentDescription = null,
                        tint = TerminalWhite,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Start 57m Focus",
                        style = MaterialTheme.typography.labelMedium,
                        color = TerminalWhite,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun CycleModeArchitectureCard(
    isSelected: Boolean,
    title: String,
    badge: String,
    description: String,
    accentColor: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = if (isSelected) accentColor.copy(alpha = 0.12f) else ElevatedBunker.copy(alpha = 0.6f),
        shape = RoundedCornerShape(18.dp),
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .border(
                width = if (isSelected) 1.5.dp else 1.dp,
                color = if (isSelected) accentColor else BorderHairline,
                shape = RoundedCornerShape(18.dp)
            )
            .clickable(onClick = onClick)
            .testTag(tag)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (isSelected) accentColor else SteelSlate,
                    modifier = Modifier.size(20.dp)
                )
                Icon(
                    imageVector = if (isSelected) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                    contentDescription = null,
                    tint = if (isSelected) accentColor else SteelSlate,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = TerminalWhite,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = badge,
                style = MaterialTheme.typography.labelSmall,
                color = accentColor,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = SteelSlate,
                fontSize = 11.sp,
                lineHeight = 15.sp
            )
        }
    }
}

@Composable
fun CycleEngineSettingsDialog(
    config: SystemConfigState,
    lockPhase: LockPhase,
    phaseRemainingSeconds: Int,
    sessionElapsedSeconds: Int,
    onSelectCycleMode: (CycleMode) -> Unit,
    onUpdateCycleParameters: (Int, Int, Int, Int, Boolean) -> Unit,
    onResetContinuousSession: () -> Unit,
    onTrigger3MinFreeBreakNow: () -> Unit,
    onSlam57mLockNow: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .testTag("cycle_engine_settings_dialog"),
            color = ObsidianBlack,
            shape = RoundedCornerShape(26.dp)
        ) {
            Column(
                modifier = Modifier
                    .border(1.5.dp, FreeCyan.copy(alpha = 0.5f), RoundedCornerShape(26.dp))
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "57/3 Cycle Settings",
                        style = MaterialTheme.typography.titleMedium,
                        color = TerminalWhite,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("btn_close_cycle_settings_dialog")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close Cycle Settings",
                            tint = SteelSlate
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
                    onTrigger3MinFreeBreakNow = onTrigger3MinFreeBreakNow,
                    onSlam57mLockNow = onSlam57mLockNow
                )
            }
        }
    }
}
