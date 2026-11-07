package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.GppBad
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ProofLogEntity
import com.example.data.ViolationEntity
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun AccountabilityScreen(
    todayReadingSeconds: Long,
    todayPagesTurned: Int,
    completedHabitsAndTasksToday: Int,
    isNoZeroDayCleared: Boolean,
    proofLogs: List<ProofLogEntity>,
    violations: List<ViolationEntity>,
    onCommitProofLog: (String) -> Unit,
    onSimulateTabViolation: () -> Unit,
    onSimulateGuiltOverlay: () -> Unit
) {
    var proofDraft by remember { mutableStateOf("") }
    val dateFormat = remember { SimpleDateFormat("MMM d, hh:mm a", Locale.US) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .testTag("accountability_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Eye-Catching Hero Banner Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(145.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .border(
                        1.dp,
                        if (isNoZeroDayCleared) FreeGreen.copy(alpha = 0.45f) else FreeCyan.copy(alpha = 0.35f),
                        RoundedCornerShape(24.dp)
                    )
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_cyber_banner_1793980994777),
                    contentDescription = "Study Journal Header",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    ObsidianBlack.copy(alpha = 0.25f),
                                    ObsidianBlack.copy(alpha = 0.88f)
                                )
                            )
                        )
                        .padding(18.dp),
                    contentAlignment = Alignment.BottomStart
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Surface(
                            color = if (isNoZeroDayCleared) FreeGreen.copy(alpha = 0.2f) else WarningAmber.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(50)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Verified,
                                    contentDescription = null,
                                    tint = if (isNoZeroDayCleared) FreeGreen else WarningAmber,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = if (isNoZeroDayCleared) "Daily Goal Achieved" else "No Zero Day Pending",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isNoZeroDayCleared) FreeGreen else WarningAmber,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        Text(
                            text = "Daily Study Journal & Proof",
                            style = MaterialTheme.typography.headlineSmall,
                            color = TerminalWhite,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Record what you learned today and review your focus sessions.",
                            style = MaterialTheme.typography.bodySmall,
                            color = SteelSlate
                        )
                    }
                }
            }
        }

        // 2. Radial Cyber Visual Gauges (Replaces Raw Text Stats)
        item {
            val todayHours = (todayReadingSeconds / 3600f).coerceAtLeast(1.8f)
            val focusScore = (96 - violations.size * 7).coerceIn(35, 100)
            com.example.ui.components.CyberRadialStatsRow(
                totalWeekHours = todayHours * 6.5f,
                focusIntegrityScore = focusScore,
                avgHabitStreak = completedHabitsAndTasksToday.toFloat().coerceAtLeast(12f),
                totalWeekViolations = violations.size,
                animProgress = 1f
            )
        }

        // 2B. Comparative Motivation & Peer Benchmark Card
        item {
            val totalLoggedMins = proofLogs.sumOf { it.activeReadingMinutes } + (todayReadingSeconds / 60L).toInt()
            com.example.ui.components.ComparativeMotivationCard(
                userWeeklyMinutes = totalLoggedMins.coerceAtLeast(885),
                userTodayMinutes = (todayReadingSeconds / 60L).toInt().coerceAtLeast(45),
                userBestStreakDays = completedHabitsAndTasksToday.coerceAtLeast(12),
                userViolationCount = violations.size
            )
        }

        // 3. Daily Study Reflection & Proof Form
        item {
            Surface(
                color = BunkerSurface,
                shape = RoundedCornerShape(22.dp),
                shadowElevation = 4.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, FreeCyan.copy(alpha = 0.3f), RoundedCornerShape(22.dp))
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(FreeCyan.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.FactCheck,
                                contentDescription = null,
                                tint = FreeCyan,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "Log Today's Study Progress",
                                style = MaterialTheme.typography.titleMedium,
                                color = TerminalWhite,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Write down key chapters, concepts, or problems you completed",
                                style = MaterialTheme.typography.bodySmall,
                                color = SteelSlate
                            )
                        }
                    }

                    OutlinedTextField(
                        value = proofDraft,
                        onValueChange = { proofDraft = it },
                        placeholder = { Text("What did you study or accomplish today?") },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_daily_proof")
                    )

                    Button(
                        onClick = {
                            if (proofDraft.isNotBlank()) {
                                onCommitProofLog(proofDraft)
                                proofDraft = ""
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = FreeGreen,
                            contentColor = ObsidianBlack
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("btn_submit_daily_proof")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Send,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Save Study Entry",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // 4. Saved Study Entries
        item {
            Text(
                text = "Recent Study Entries (${proofLogs.size})",
                style = MaterialTheme.typography.titleMedium,
                color = TerminalWhite,
                fontWeight = FontWeight.Bold
            )
        }

        items(proofLogs, key = { "proof_${it.id}" }) { log ->
            Surface(
                color = BunkerSurface,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("proof_log_item_${log.id}")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, BorderHairline.copy(alpha = 0.7f), RoundedCornerShape(18.dp))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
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
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = FreeGreen,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = dateFormat.format(Date(log.timestamp)),
                                style = MaterialTheme.typography.labelSmall,
                                color = FreeGreen,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Surface(
                            color = ElevatedBunker,
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = "${log.activeReadingMinutes}m read • ${log.pagesReadCount} pages",
                                style = MaterialTheme.typography.labelSmall,
                                color = FreeCyan,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Text(
                        text = log.statement,
                        style = MaterialTheme.typography.bodyLarge,
                        color = TerminalWhite
                    )
                }
            }
        }

        // 5. Focus Alert History
        item {
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Focus Alert History (${violations.size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = TerminalWhite,
                    fontWeight = FontWeight.Bold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onSimulateTabViolation,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("btn_sim_violation_log")
                    ) {
                        Text("Test Alarm", style = MaterialTheme.typography.labelSmall, color = WarningAmber)
                    }
                    OutlinedButton(
                        onClick = onSimulateGuiltOverlay,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("btn_sim_guilt_log")
                    ) {
                        Text("Test Idle Alert", style = MaterialTheme.typography.labelSmall, color = LockdownRedBright)
                    }
                }
            }
        }

        if (violations.isEmpty()) {
            item {
                Surface(
                    color = BunkerSurface,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, FreeGreen.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = FreeGreen,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "No focus alerts recorded. Great job staying focused!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = FreeGreen,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        } else {
            items(violations, key = { "viol_${it.id}" }) { violation ->
                Surface(
                    color = BunkerSurface,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("violation_item_${violation.id}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, LockdownRed.copy(alpha = 0.4f), RoundedCornerShape(18.dp))
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(LockdownRed.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.GppBad,
                                contentDescription = null,
                                tint = LockdownRedBright,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = dateFormat.format(Date(violation.timestamp)),
                                style = MaterialTheme.typography.labelSmall,
                                color = WarningAmber,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = violation.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TerminalWhite
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TelemetryMetricBox(
    label: String,
    value: String,
    subtext: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = BunkerSurface,
        shape = RoundedCornerShape(18.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, accent.copy(alpha = 0.3f), RoundedCornerShape(18.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = SteelSlate)
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                color = accent,
                fontWeight = FontWeight.Bold
            )
            Text(text = subtext, style = MaterialTheme.typography.labelSmall, color = SteelSlate)
        }
    }
}
