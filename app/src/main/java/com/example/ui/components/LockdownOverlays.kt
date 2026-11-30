package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.GppBad
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.ViolationEntity
import com.example.ui.theme.BunkerSurface
import com.example.ui.theme.FreeCyan
import com.example.ui.theme.FreeCyanDim
import com.example.ui.theme.FreeGreen
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LockdownRed
import com.example.ui.theme.LockdownRedDim
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.SteelSlate
import com.example.ui.theme.TerminalWhite
import com.example.ui.theme.WarningAmber

/**
 * Human-friendly 3-Minute Micro-Break Banner with guided recovery rituals
 * (20-20-20 Eye Relief, Box Breathing Cue, Hydration Check) + live 180s timer.
 */
@Composable
fun FreeWindowCountdownBanner(
    remainingSeconds: Int,
    onSlamLockEarly: () -> Unit,
    onFastForwardToLast5Seconds: () -> Unit
) {
    val breathPhase = when ((remainingSeconds % 12)) {
        in 8..11 -> "Breathe In (4s)"
        in 4..7 -> "Hold Gently (4s)"
        else -> "Exhale Slowly (4s)"
    }

    Surface(
        color = BunkerSurface,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .border(1.dp, FreeCyan.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
            .testTag("free_window_banner")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.LockOpen,
                        contentDescription = "Free Window Unlocked",
                        tint = FreeCyan,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Column {
                        Text(
                            text = "3-Minute Micro-Break Unlocked",
                            style = MaterialTheme.typography.titleMedium,
                            color = FreeCyan,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Auto re-locks to PDF Reader when timer reaches 00:00",
                            style = MaterialTheme.typography.labelSmall,
                            color = TerminalWhite.copy(alpha = 0.85f)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Text(
                    text = "${remainingSeconds}s",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 24.sp,
                    color = FreeGreen,
                    modifier = Modifier.testTag("free_window_180s_timer")
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Human-Friendly 3-Minute Recovery Coach Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ObsidianBlack.copy(alpha = 0.7f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Air,
                        contentDescription = null,
                        tint = FreeGreen,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = breathPhase,
                        style = MaterialTheme.typography.labelSmall,
                        color = FreeGreen
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Visibility,
                        contentDescription = null,
                        tint = FreeCyan,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "20-20-20 Eye Rest",
                        style = MaterialTheme.typography.labelSmall,
                        color = TerminalWhite
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.WaterDrop,
                        contentDescription = null,
                        tint = FreeCyan,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Hydrate",
                        style = MaterialTheme.typography.labelSmall,
                        color = TerminalWhite
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onFastForwardToLast5Seconds,
                    border = ButtonDefaults.outlinedButtonBorder(enabled = true).copy(
                        brush = SolidColor(FreeCyan)
                    ),
                    modifier = Modifier.testTag("btn_fast_forward_5s")
                ) {
                    Text("Jump to 00:05", color = FreeCyan, style = MaterialTheme.typography.labelSmall)
                }
                Button(
                    onClick = onSlamLockEarly,
                    colors = ButtonDefaults.buttonColors(containerColor = LockdownRed),
                    modifier = Modifier.testTag("btn_slam_lock_now")
                ) {
                    Text("Resume Study Lock Now", color = TerminalWhite, style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

@Composable
fun StatusBannersBar(
    lockSlamMessage: String?,
    blockedNavWarning: String?,
    onDismissNotifications: () -> Unit,
    onUnlockStrictNav: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        AnimatedVisibility(visible = lockSlamMessage != null) {
            Surface(
                color = LockdownRedDim,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .border(1.dp, LockdownRed.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                    .testTag("auto_relock_slam_banner")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = "Lock Slam",
                            tint = LockdownRed,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = lockSlamMessage ?: "",
                            style = MaterialTheme.typography.labelMedium,
                            color = TerminalWhite,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    OutlinedButton(
                        onClick = onDismissNotifications,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.padding(start = 8.dp)
                    ) {
                        Text("Got It", color = LockdownRed, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }

        AnimatedVisibility(visible = blockedNavWarning != null) {
            Surface(
                color = BunkerSurface,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .border(1.dp, WarningAmber.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                    .testTag("blocked_nav_warning_banner")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = blockedNavWarning ?: "",
                        style = MaterialTheme.typography.labelMedium,
                        color = WarningAmber,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = onUnlockStrictNav,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = WarningAmber),
                        modifier = Modifier.testTag("btn_override_nav_lock")
                    ) {
                        Text("Unlock Tabs", color = ObsidianBlack, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}

@Composable
fun ScreenTimeGuiltOverlay(
    idleSeconds: Int,
    onResumeActiveStudy: () -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val videoConfig = androidx.compose.runtime.remember {
        com.example.video.MotivationVideoManager.loadConfig(context)
    }

    androidx.compose.runtime.LaunchedEffect(Unit) {
        if (videoConfig.voiceWarningEnabled) {
            com.example.audio.VoiceReminderEngine.speakMotivationWarningNow(
                context,
                videoConfig.warningMessage
            )
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "GuiltPulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.78f,
        animationSpec = infiniteRepeatable(
            animation = tween(420),
            repeatMode = RepeatMode.Reverse
        ),
        label = "GuiltAlpha"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(LockdownRed.copy(alpha = pulseAlpha * 0.45f))
            .border(width = 6.dp, color = LockdownRed.copy(alpha = pulseAlpha))
            .padding(20.dp)
            .testTag("screen_time_guilt_overlay"),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = BunkerSurface,
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, LockdownRed.copy(alpha = 0.55f), RoundedCornerShape(20.dp))
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Default.WarningAmber,
                    contentDescription = "Idle Study Alert",
                    tint = LockdownRed,
                    modifier = Modifier.size(40.dp)
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Idle Study Alert (${idleSeconds}s)",
                    style = MaterialTheme.typography.titleLarge,
                    color = LockdownRed,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = videoConfig.warningMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TerminalWhite,
                    textAlign = TextAlign.Center
                )

                if (videoConfig.enabled && videoConfig.hasCustomVideoFile && !videoConfig.localFilePath.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Surface(
                        color = BunkerSurface,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(210.dp)
                            .border(1.5.dp, WarningAmber, RoundedCornerShape(14.dp))
                    ) {
                        androidx.compose.ui.viewinterop.AndroidView(
                            factory = { ctx ->
                                android.widget.VideoView(ctx).apply {
                                    setVideoPath(videoConfig.localFilePath)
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
                }

                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = onResumeActiveStudy,
                    colors = ButtonDefaults.buttonColors(containerColor = LockdownRed),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("btn_clear_guilt_overlay")
                ) {
                    Text(
                        text = "Turn Next Page & Resume Focus",
                        color = TerminalWhite,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
fun FocusViolationSirenDialog(
    violation: ViolationEntity,
    onAcknowledgeAndReturnToPdf: () -> Unit
) {
    Dialog(onDismissRequest = onAcknowledgeAndReturnToPdf) {
        Surface(
            color = BunkerSurface,
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, LockdownRed.copy(alpha = 0.55f), RoundedCornerShape(20.dp))
                .testTag("focus_violation_dialog")
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Default.GppBad,
                    contentDescription = "Focus Violation Siren",
                    tint = LockdownRed,
                    modifier = Modifier.size(48.dp)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Focus Breach Detected",
                    style = MaterialTheme.typography.titleLarge,
                    color = LockdownRed,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Focus Violation Logged • Alarm Active",
                    style = MaterialTheme.typography.labelLarge,
                    color = WarningAmber
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = violation.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TerminalWhite,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Time remaining in lock cycle: ${violation.lockSecondsRemaining / 60}m ${violation.lockSecondsRemaining % 60}s",
                    style = MaterialTheme.typography.labelSmall,
                    color = SteelSlate
                )
                Spacer(modifier = Modifier.height(18.dp))
                Button(
                    onClick = onAcknowledgeAndReturnToPdf,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = LockdownRed),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("btn_dismiss_violation_siren")
                ) {
                    Text(
                        text = "Silence Alarm & Return to PDF",
                        color = TerminalWhite,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
fun BrutalResetAlertDialog(
    resetHabitTitles: List<String>,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            color = BunkerSurface,
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, LockdownRed.copy(alpha = 0.55f), RoundedCornerShape(20.dp))
                .testTag("brutal_reset_dialog")
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Default.Restore,
                    contentDescription = "Brutal Reset to Day 0",
                    tint = LockdownRed,
                    modifier = Modifier.size(44.dp)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Streak Reset to Day 0",
                    style = MaterialTheme.typography.headlineMedium,
                    color = LockdownRed,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Under the 20-Day Brutal Reset Rule, missing a single day resets the habit streak back to Day 0:",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TerminalWhite,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(8.dp))
                resetHabitTitles.forEach { title ->
                    Text(
                        text = "• $title -> Reset to Day 0 / 20",
                        style = MaterialTheme.typography.labelLarge,
                        color = WarningAmber,
                        textAlign = TextAlign.Center
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = LockdownRed),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("btn_ack_brutal_reset")
                ) {
                    Text("Accept & Rebuild From Day 0", color = TerminalWhite)
                }
            }
        }
    }
}
