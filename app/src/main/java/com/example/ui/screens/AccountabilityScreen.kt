package com.example.ui.screens

import androidx.compose.animation.core.animateFloat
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.Image
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.ProofLogEntity
import com.example.data.ViolationEntity
import com.example.ui.components.AnimeArtActionButton
import com.example.ui.components.AnimeEmblemType
import com.example.ui.theme.BorderHairline
import com.example.ui.theme.BunkerSurface
import com.example.ui.theme.ElevatedBunker
import com.example.ui.theme.FreeCyan
import com.example.ui.theme.FreeGreen
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LockdownRed
import com.example.ui.theme.LockdownRedBright
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.RoyalViolet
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
    val todayMinutes = (todayReadingSeconds / 60L).toInt()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .testTag("accountability_screen"),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Clean Rounded Study & Focus Journal Hero Card
        item {
            val heroShape = RoundedCornerShape(18.dp)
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
                                RoyalViolet,
                                FreeCyan,
                                WarningAmber.copy(alpha = 0.75f)
                            )
                        ),
                        shape = heroShape
                    )
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Image(
                        painter = painterResource(id = R.drawable.anime_grimoire_banner_1794714264098),
                        contentDescription = "Anime Guild Quest Log Banner",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.matchParentSize()
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                androidx.compose.ui.graphics.Brush.verticalGradient(
                                    colors = listOf(
                                        ObsidianBlack.copy(alpha = 0.55f),
                                        ObsidianBlack.copy(alpha = 0.84f),
                                        BunkerSurface.copy(alpha = 0.96f)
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
                        com.example.ui.components.ProfessionalSectionHeader(
                            title = "Daily Study & Focus Journal",
                            infoText = "Log your daily study chapters and review blocked app history. Completing at least 15 minutes of reading or 1 habit/task clears your daily goal.",
                            accentColor = FreeGreen,
                            badgeText = if (isNoZeroDayCleared) "Goal Cleared" else "In Progress",
                            badgeColor = if (isNoZeroDayCleared) FreeGreen else WarningAmber
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            JournalStatBox(
                                label = "Reading",
                                value = "${todayMinutes}m",
                                accent = FreeCyan,
                                modifier = Modifier.weight(1f)
                            )
                            JournalStatBox(
                                label = "Pages",
                                value = "$todayPagesTurned",
                                accent = FreeGreen,
                                modifier = Modifier.weight(1f)
                            )
                            JournalStatBox(
                                label = "Habits/Tasks",
                                value = "$completedHabitsAndTasksToday",
                                accent = WarningAmber,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        // 2. Clean Study Log Input Card
        item {
            com.example.ui.components.AnimeSystemWindowCard(
                accentColor = FreeCyan,
                secondaryColor = RoyalViolet
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    com.example.ui.components.ProfessionalSectionHeader(
                        title = "Log Today's Study Progress",
                        infoText = "Write down chapters, formulas, or exercises completed today to build your permanent study log.",
                        leadingIcon = Icons.Default.FactCheck,
                        accentColor = FreeCyan
                    )

                    OutlinedTextField(
                        value = proofDraft,
                        onValueChange = { proofDraft = it },
                        placeholder = { Text("Example: Read Chapter 4 & solved 15 problems...") },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_daily_proof")
                    )

                    AnimeArtActionButton(
                        title = "Save Study Log Entry",
                        subtitle = "Seal Daily Quest Proof",
                        artRes = R.drawable.img_btn_azure_raid_clean_1795603105025,
                        accentColor = FreeGreen,
                        emblem = AnimeEmblemType.KATANA_RAID,
                        height = 46.dp,
                        onClick = {
                            if (proofDraft.isNotBlank()) {
                                onCommitProofLog(proofDraft)
                                proofDraft = ""
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("btn_submit_daily_proof")
                    )
                }
            }
        }

        // 3. Saved Study Entries
        item {
            Text(
                text = "Saved Study Entries (${proofLogs.size})",
                style = MaterialTheme.typography.titleSmall,
                color = TerminalWhite,
                fontWeight = FontWeight.Bold
            )
        }

        if (proofLogs.isEmpty()) {
            item {
                Surface(
                    color = BunkerSurface,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, BorderHairline, RoundedCornerShape(14.dp))
                ) {
                    Text(
                        text = "No quest logs yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SteelSlate,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        } else {
            items(proofLogs, key = { "proof_${it.id}" }) { log ->
                Surface(
                    color = BunkerSurface,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, BorderHairline, RoundedCornerShape(16.dp))
                        .testTag("proof_log_item_${log.id}")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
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
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = dateFormat.format(Date(log.timestamp)),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = FreeGreen,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Text(
                                text = "${log.activeReadingMinutes}m read • ${log.pagesReadCount}p",
                                style = MaterialTheme.typography.labelSmall,
                                color = FreeCyan
                            )
                        }
                        Text(
                            text = log.statement,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TerminalWhite
                        )
                    }
                }
            }
        }

        // 4. Focus Alert & Blocked App History
        item {
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "Blocked Apps & Alert History (${violations.size})",
                style = MaterialTheme.typography.titleSmall,
                color = TerminalWhite,
                fontWeight = FontWeight.Bold
            )
        }

        if (violations.isEmpty()) {
            item {
                Surface(
                    color = BunkerSurface,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, BorderHairline, RoundedCornerShape(16.dp))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = FreeGreen,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Zero distractions recorded today.",
                            style = MaterialTheme.typography.bodySmall,
                            color = FreeGreen
                        )
                    }
                }
            }
        } else {
            items(violations, key = { "viol_${it.id}" }) { violation ->
                Surface(
                    color = BunkerSurface,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, LockdownRed.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                        .testTag("violation_item_${violation.id}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(LockdownRed.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.GppBad,
                                contentDescription = null,
                                tint = LockdownRedBright,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = dateFormat.format(Date(violation.timestamp)),
                                style = MaterialTheme.typography.labelSmall,
                                color = WarningAmber
                            )
                            Text(
                                text = violation.description,
                                style = MaterialTheme.typography.bodySmall,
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
private fun JournalStatBox(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = BunkerSurface,
        shape = RoundedCornerShape(14.dp),
        modifier = modifier.border(1.dp, BorderHairline, RoundedCornerShape(14.dp))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                color = accent,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = SteelSlate
            )
        }
    }
}

@Composable
private fun JournalProgressBarRow(
    label: String,
    fraction: Float,
    color: Color
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = TerminalWhite,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "${(fraction * 100).toInt().coerceIn(0, 100)}%",
                style = MaterialTheme.typography.labelSmall,
                color = color,
                fontWeight = FontWeight.Bold
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(50))
                .background(ObsidianBlack)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction.coerceIn(0.06f, 1f))
                    .height(8.dp)
                    .clip(RoundedCornerShape(50))
                    .background(color)
            )
        }
    }
}

