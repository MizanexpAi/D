package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.filled.LocalCafe
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PictureAsPdf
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
            // 1. Executive Header with `i` Info Button
            ProfessionalSectionHeader(
                title = "57/3 Cycle",
                infoText = "Choose between Clock Hour mode (unlocks a 3m break at the end of every real clock hour, e.g. XX:57–XX:00) or Continuous Session mode (runs like a 57m stopwatch followed by a 3m break).",
                leadingIcon = Icons.Default.SettingsSuggest,
                accentColor = FreeCyan,
                badgeText = if (isClockAligned) "Clock" else "Session",
                badgeColor = FreeCyan
            )

            // 2. Smooth 60-Minute Cycle Timeline Preview
            Surface(
                color = ObsidianBlack.copy(alpha = 0.65f),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isClockAligned) {
                                "Clock: $clockTimeStr • Break :${String.format(Locale.US, "%02d", config.clockBreakStartMinute)}"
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

                    val totalMins = (config.sessionLockMinutes + config.sessionBreakMinutes).coerceAtLeast(1)
                    val lockRatio = (config.sessionLockMinutes.toFloat() / totalMins.toFloat()).coerceIn(0.60f, 0.96f)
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
                                text = "${config.sessionLockMinutes}m Focus Lock",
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
                                text = "${config.sessionBreakMinutes}m",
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
                    title = "Clock Hour",
                    badge = "XX:00 → XX:${String.format(Locale.US, "%02d", config.clockBreakStartMinute)}",
                    accentColor = FreeCyan,
                    icon = Icons.Default.AccessTime,
                    tag = "card_mode_fixed_clock",
                    onClick = { onSelectCycleMode(CycleMode.CLOCK_ALIGNED) },
                    modifier = Modifier.weight(1f)
                )

                CycleModeArchitectureCard(
                    isSelected = !isClockAligned,
                    title = "Session Timer",
                    badge = "${config.sessionLockMinutes}m → ${config.sessionBreakMinutes}m Break",
                    accentColor = FreeGreen,
                    icon = Icons.Default.Timer,
                    tag = "card_mode_continuous_session",
                    onClick = { onSelectCycleMode(CycleMode.SESSION_57_3) },
                    modifier = Modifier.weight(1f)
                )
            }

            // 4. Full Study & Break Duration Customizer Card
            Surface(
                color = ElevatedBunker.copy(alpha = 0.65f),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (isClockAligned) {
                        Text(
                            text = "Clock Hour Split:",
                            style = MaterialTheme.typography.labelSmall,
                            color = FreeCyan,
                            fontWeight = FontWeight.Bold
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(45, 50, 55, 57).forEach { minStart ->
                                val breakLen = 60 - minStart
                                val active = config.clockBreakStartMinute == minStart
                                Surface(
                                    color = if (active) FreeCyan else ObsidianBlack.copy(alpha = 0.65f),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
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
                                        modifier = Modifier.padding(vertical = 7.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = ":${minStart}–:00",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (active) ObsidianBlack else TerminalWhite,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "${minStart}m/${breakLen}m",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (active) ObsidianBlack else SteelSlate,
                                            fontSize = 10.sp
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Custom Focus Duration (Available in both modes, switches to Session Timer if customized)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.MenuBook,
                                    contentDescription = "Focus",
                                    tint = FreeCyan,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "Focus: ${config.sessionLockMinutes}m",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TerminalWhite,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Surface(
                                    color = ObsidianBlack,
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable {
                                            val next = (config.sessionLockMinutes - 5).coerceIn(10, 180)
                                            onUpdateCycleParameters(
                                                config.clockBreakStartMinute,
                                                next,
                                                config.sessionBreakMinutes,
                                                config.guiltIdleThresholdSeconds,
                                                config.autoForcePdfOnRelock
                                            )
                                        }
                                ) {
                                    Text(
                                        text = "-5m",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = FreeCyan,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                                Surface(
                                    color = ObsidianBlack,
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable {
                                            val next = (config.sessionLockMinutes + 5).coerceIn(10, 180)
                                            onUpdateCycleParameters(
                                                config.clockBreakStartMinute,
                                                next,
                                                config.sessionBreakMinutes,
                                                config.guiltIdleThresholdSeconds,
                                                config.autoForcePdfOnRelock
                                            )
                                        }
                                ) {
                                    Text(
                                        text = "+5m",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = FreeGreen,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(25, 45, 50, 57, 90).forEach { mins ->
                                val selected = config.sessionLockMinutes == mins
                                Surface(
                                    color = if (selected) FreeCyan else ObsidianBlack.copy(alpha = 0.65f),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable {
                                            onUpdateCycleParameters(
                                                mins.coerceIn(30, 59),
                                                mins,
                                                config.sessionBreakMinutes,
                                                config.guiltIdleThresholdSeconds,
                                                config.autoForcePdfOnRelock
                                            )
                                        }
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(vertical = 6.dp)
                                    ) {
                                        Text(
                                            text = "${mins}m",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (selected) ObsidianBlack else TerminalWhite,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Custom Break Duration
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.LocalCafe,
                                    contentDescription = "Break",
                                    tint = FreeGreen,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "Break: ${config.sessionBreakMinutes}m",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TerminalWhite,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Button(
                                onClick = onResetContinuousSession,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = FreeGreen,
                                    contentColor = ObsidianBlack
                                ),
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier.testTag("btn_reset_continuous_session")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.RestartAlt,
                                    contentDescription = "Reset Session",
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Reset ${config.sessionLockMinutes}:00",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(3, 5, 10, 15, 20).forEach { bMins ->
                                val selected = config.sessionBreakMinutes == bMins
                                Surface(
                                    color = if (selected) FreeGreen else ObsidianBlack.copy(alpha = 0.65f),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable {
                                            onUpdateCycleParameters(
                                                (60 - bMins).coerceIn(30, 59),
                                                config.sessionLockMinutes,
                                                bMins,
                                                config.guiltIdleThresholdSeconds,
                                                config.autoForcePdfOnRelock
                                            )
                                        }
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(vertical = 6.dp)
                                    ) {
                                        Text(
                                            text = "${bMins}m",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (selected) ObsidianBlack else TerminalWhite,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.sp,
                                            softWrap = false,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Idle Reminder Timeout Selector
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.NotificationsActive,
                                contentDescription = "Idle Alert",
                                tint = LockdownRed,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "Idle Alert",
                                style = MaterialTheme.typography.labelMedium,
                                color = TerminalWhite
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(120 to "2m", 180 to "3m", 300 to "5m").forEach { (sec, label) ->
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

                    // Auto Return to PDF Reader Toggle (Single line, zero clutter)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.PictureAsPdf,
                                contentDescription = "PDF Return",
                                tint = FreeCyan,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "PDF Return",
                                style = MaterialTheme.typography.labelMedium,
                                color = TerminalWhite,
                                fontWeight = FontWeight.SemiBold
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
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("btn_module_trigger_3m_break")
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = null,
                        tint = FreeGreen,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "3m Break",
                        style = MaterialTheme.typography.labelMedium,
                        color = FreeGreen,
                        fontWeight = FontWeight.Bold
                    )
                }

                Button(
                    onClick = onSlam57mLockNow,
                    colors = ButtonDefaults.buttonColors(containerColor = LockdownRed),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("btn_module_slam_57m_lock")
                ) {
                    Icon(
                        imageVector = Icons.Default.Bolt,
                        contentDescription = null,
                        tint = TerminalWhite,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "57m Focus",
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
    accentColor: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = if (isSelected) accentColor.copy(alpha = 0.12f) else ElevatedBunker.copy(alpha = 0.6f),
        shape = RoundedCornerShape(16.dp),
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .border(
                width = if (isSelected) 1.5.dp else 1.dp,
                color = if (isSelected) accentColor else BorderHairline,
                shape = RoundedCornerShape(16.dp)
            )
            .clickable(onClick = onClick)
            .testTag(tag)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (isSelected) accentColor else SteelSlate,
                    modifier = Modifier.size(18.dp)
                )
                Icon(
                    imageVector = if (isSelected) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                    contentDescription = null,
                    tint = if (isSelected) accentColor else SteelSlate,
                    modifier = Modifier.size(16.dp)
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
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

                Doomscroll357GuardCard()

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
