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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.BorderHairline
import com.example.ui.theme.BunkerSurface
import com.example.ui.theme.ElevatedBunker
import com.example.ui.theme.FreeCyan
import com.example.ui.theme.FreeGreen
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.RoyalViolet
import com.example.ui.theme.SteelSlate
import com.example.ui.theme.TerminalWhite
import com.example.ui.theme.WarningAmber
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

data class PeerRivalEntry(
    val name: String,
    val shortName: String,
    val badge: String,
    val weeklyMinutes: Int,
    val streakDays: Int,
    val statusText: String,
    val isCurrentUser: Boolean = false
)

enum class ComparisonMode(val label: String) {
    SELF_TARGET("Self vs. Target"),
    BENCHMARK_PEERS("Top Scholar Podium")
}

@Composable
fun ComparativeMotivationCard(
    userWeeklyMinutes: Int,
    userTodayMinutes: Int,
    userBestStreakDays: Int,
    userViolationCount: Int,
    onQuickAddStudySession: (() -> Unit)? = null
) {
    var comparisonMode by remember { mutableStateOf(ComparisonMode.BENCHMARK_PEERS) }
    var targetWeeklyHours by remember { mutableIntStateOf(21) } // Default 3 hrs/day = 21 hrs/week

    val effectiveWeeklyMinutes = max(userWeeklyMinutes, userTodayMinutes)
    val customTargetMinutes = targetWeeklyHours * 60
    val pastWeekMinutes = (effectiveWeeklyMinutes * 0.82f).roundToInt().coerceAtLeast(360)
    val peerAverageMinutes = 750 // 12.5 hrs/week
    val topOnePercentMinutes = 1440 // 24.0 hrs/week

    val percentileAhead = remember(effectiveWeeklyMinutes, userBestStreakDays, userViolationCount, customTargetMinutes) {
        val ratio = (effectiveWeeklyMinutes.toFloat() / customTargetMinutes.toFloat()).coerceIn(0.1f, 1.2f)
        val streakBonus = (userBestStreakDays * 1.2f).coerceAtMost(15f)
        val penalty = (userViolationCount * 1.5f).coerceAtMost(12f)
        (48f + ratio * 40f + streakBonus - penalty).roundToInt().coerceIn(52, 99)
    }

    val topPercentBadge = (100 - percentileAhead).coerceAtLeast(1)

    val leaderboard = remember(effectiveWeeklyMinutes, userBestStreakDays, comparisonMode, customTargetMinutes, pastWeekMinutes) {
        if (comparisonMode == ComparisonMode.SELF_TARGET) {
            listOf(
                PeerRivalEntry(
                    name = "20-Day Mastery Goal (${targetWeeklyHours + 7}h/wk)",
                    shortName = "Mastery Goal",
                    badge = "Elite Target",
                    weeklyMinutes = (targetWeeklyHours + 7) * 60,
                    streakDays = 20,
                    statusText = "Zero-violation 57/3 mastery pace"
                ),
                PeerRivalEntry(
                    name = "Your Weekly Target (${targetWeeklyHours}h/wk)",
                    shortName = "Weekly Goal",
                    badge = "Goal",
                    weeklyMinutes = customTargetMinutes,
                    streakDays = 14,
                    statusText = "${targetWeeklyHours / 7}h daily deep study benchmark"
                ),
                PeerRivalEntry(
                    name = "You (Current Week)",
                    shortName = "You",
                    badge = "Top $topPercentBadge%",
                    weeklyMinutes = effectiveWeeklyMinutes,
                    streakDays = max(userBestStreakDays, 1),
                    statusText = "Active today: ${userTodayMinutes}m • 100% Private on Device",
                    isCurrentUser = true
                ),
                PeerRivalEntry(
                    name = "Your Last Week Pace",
                    shortName = "Last Week",
                    badge = "Past Self",
                    weeklyMinutes = pastWeekMinutes,
                    streakDays = (userBestStreakDays - 2).coerceAtLeast(1),
                    statusText = "You are +${(effectiveWeeklyMinutes - pastWeekMinutes).coerceAtLeast(0)}m ahead of last week!"
                )
            ).sortedByDescending { it.weeklyMinutes }
        } else {
            listOf(
                PeerRivalEntry(
                    name = "DMC / Medical Topper Pace",
                    shortName = "DMC Topper",
                    badge = "Top 1%",
                    weeklyMinutes = 1480,
                    streakDays = 20,
                    statusText = "Offline Benchmark • 4× 57m blocks/day"
                ),
                PeerRivalEntry(
                    name = "BUET / Engineering Ranker",
                    shortName = "BUET Ranker",
                    badge = "Top 3%",
                    weeklyMinutes = 1290,
                    streakDays = 19,
                    statusText = "Offline Benchmark • 3.5× 57m blocks/day"
                ),
                PeerRivalEntry(
                    name = "You (Coramin Scholar)",
                    shortName = "You",
                    badge = "Top $topPercentBadge%",
                    weeklyMinutes = effectiveWeeklyMinutes,
                    streakDays = max(userBestStreakDays, 1),
                    statusText = "Active today: ${userTodayMinutes}m • 100% Offline & Private",
                    isCurrentUser = true
                ),
                PeerRivalEntry(
                    name = "Varsity Admission Average",
                    shortName = "Varsity Avg",
                    badge = "Avg",
                    weeklyMinutes = peerAverageMinutes,
                    streakDays = 6,
                    statusText = "Offline Benchmark • 12.5 hrs/week"
                )
            ).sortedByDescending { it.weeklyMinutes }
        }
    }

    val userRankIndex = leaderboard.indexOfFirst { it.isCurrentUser }
    val nextRivalAbove = if (userRankIndex > 0) leaderboard[userRankIndex - 1] else null
    val minutesToOvertake = if (nextRivalAbove != null) {
        (nextRivalAbove.weeklyMinutes - effectiveWeeklyMinutes).coerceAtLeast(15)
    } else 0

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("comparative_motivation_card"),
        color = BunkerSurface,
        shape = RoundedCornerShape(16.dp),
        shadowElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, BorderHairline, RoundedCornerShape(16.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Clean Header + Info Button + Top Percentile Badge
            ProfessionalSectionHeader(
                title = "Study Leaderboard",
                infoText = "Compares your weekly study pace against either your own weekly goal & past week, or offline admission benchmarks (DMC / BUET / Varsity). All data stays 100% on your device.",
                badgeText = "Top $topPercentBadge%",
                badgeColor = FreeGreen
            )

            // 1B. Mode Selector: Self vs Target OR Top Scholar Podium
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(ObsidianBlack)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ComparisonMode.entries.forEach { mode ->
                    val selected = comparisonMode == mode
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(9.dp))
                            .clickable { comparisonMode = mode }
                            .testTag("btn_comp_mode_${mode.name.lowercase()}"),
                        color = if (selected) FreeCyan.copy(alpha = 0.18f) else Color.Transparent,
                        shape = RoundedCornerShape(9.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 7.dp, horizontal = 8.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (mode == ComparisonMode.SELF_TARGET) Icons.Default.Person else Icons.Default.EmojiEvents,
                                contentDescription = null,
                                tint = if (selected) FreeCyan else SteelSlate,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = mode.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) FreeCyan else SteelSlate,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // 1C. Regain-Style Visual Top 3 Podium (#2 Silver, #1 Gold, #3 Bronze)
            if (leaderboard.size >= 3) {
                RegainStyleTop3Podium(
                    first = leaderboard[0],
                    second = leaderboard[1],
                    third = leaderboard[2]
                )
            }

            // 1D. Custom Weekly Goal Target Selector (when in Self vs Target mode)
            if (comparisonMode == ComparisonMode.SELF_TARGET) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Weekly Goal:",
                        style = MaterialTheme.typography.labelSmall,
                        color = SteelSlate
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(14, 21, 28, 35).forEach { hrs ->
                            val isChosen = targetWeeklyHours == hrs
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { targetWeeklyHours = hrs },
                                color = if (isChosen) FreeCyan else ElevatedBunker,
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = "${hrs}h/wk",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isChosen) ObsidianBlack else TerminalWhite,
                                    fontWeight = FontWeight.Bold,
                                    softWrap = false,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }

            // 2. Clean Single-Line Ranking Rows (Zero Text Clutter)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                leaderboard.forEachIndexed { idx, rival ->
                    val rankNumber = idx + 1
                    Surface(
                        color = if (rival.isCurrentUser) FreeCyan.copy(alpha = 0.14f) else ObsidianBlack.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                width = if (rival.isCurrentUser) 1.5.dp else 1.dp,
                                color = if (rival.isCurrentUser) FreeCyan else BorderHairline.copy(alpha = 0.5f),
                                shape = RoundedCornerShape(14.dp)
                            )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 9.dp),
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
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .background(
                                            when {
                                                rival.isCurrentUser -> FreeCyan
                                                rankNumber == 1 -> WarningAmber
                                                else -> ElevatedBunker
                                            }
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "#$rankNumber",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (rival.isCurrentUser || rankNumber == 1) ObsidianBlack else TerminalWhite,
                                        fontWeight = FontWeight.Bold,
                                        softWrap = false,
                                        maxLines = 1
                                    )
                                }

                                Text(
                                    text = rival.shortName,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (rival.isCurrentUser) FreeCyan else TerminalWhite,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )

                                Surface(
                                    color = ElevatedBunker,
                                    shape = RoundedCornerShape(50)
                                ) {
                                    Text(
                                        text = rival.badge,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (rival.isCurrentUser) FreeGreen else WarningAmber,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        softWrap = false,
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "${rival.streakDays}d",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SteelSlate,
                                    softWrap = false,
                                    maxLines = 1
                                )
                                Text(
                                    text = String.format(Locale.US, "%.1fh", rival.weeklyMinutes / 60f),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (rival.isCurrentUser) FreeGreen else TerminalWhite,
                                    fontWeight = FontWeight.SemiBold,
                                    softWrap = false,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            // 3. Compact Next-Rank Footer Pill + "+57m" Boost Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.LocalFireDepartment,
                        contentDescription = null,
                        tint = WarningAmber,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = if (nextRivalAbove != null) {
                            "${minutesToOvertake}m to pass ${nextRivalAbove.shortName}"
                        } else {
                            "#1 Rank Held"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = SteelSlate,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (onQuickAddStudySession != null) {
                    Button(
                        onClick = onQuickAddStudySession,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = FreeCyan,
                            contentColor = ObsidianBlack
                        ),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier
                            .height(30.dp)
                            .testTag("btn_boost_rank_57m")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Bolt,
                            contentDescription = null,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = "+57m",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            softWrap = false,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RegainStyleTop3Podium(
    first: PeerRivalEntry,
    second: PeerRivalEntry,
    third: PeerRivalEntry
) {
    Surface(
        color = ObsidianBlack.copy(alpha = 0.65f),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            // #2 Silver Podium
            PodiumColumn(
                rank = 2,
                entry = second,
                accentColor = FreeCyan,
                pillarHeight = 56.dp,
                modifier = Modifier.weight(1f)
            )
            // #1 Gold Podium
            PodiumColumn(
                rank = 1,
                entry = first,
                accentColor = WarningAmber,
                pillarHeight = 76.dp,
                modifier = Modifier.weight(1f)
            )
            // #3 Bronze Podium
            PodiumColumn(
                rank = 3,
                entry = third,
                accentColor = FreeGreen,
                pillarHeight = 44.dp,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun PodiumColumn(
    rank: Int,
    entry: PeerRivalEntry,
    accentColor: Color,
    pillarHeight: androidx.compose.ui.unit.Dp,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(if (rank == 1) 40.dp else 34.dp)
                .clip(CircleShape)
                .background(accentColor.copy(alpha = 0.16f))
                .border(1.dp, accentColor.copy(alpha = 0.5f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (rank == 1) {
                Icon(
                    imageVector = Icons.Default.EmojiEvents,
                    contentDescription = "First Place",
                    tint = accentColor,
                    modifier = Modifier.size(18.dp)
                )
            } else {
                Text(
                    text = "#$rank",
                    style = MaterialTheme.typography.labelMedium,
                    color = accentColor,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
        Text(
            text = entry.shortName,
            style = MaterialTheme.typography.labelMedium,
            color = if (entry.isCurrentUser) FreeCyan else TerminalWhite,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
        Text(
            text = String.format(Locale.US, "%.1fh", entry.weeklyMinutes / 60f),
            style = MaterialTheme.typography.labelSmall,
            color = accentColor,
            fontWeight = FontWeight.SemiBold,
            softWrap = false,
            maxLines = 1
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(pillarHeight)
                .clip(RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp))
                .background(ElevatedBunker)
                .border(
                    1.dp,
                    if (rank == 1) accentColor.copy(alpha = 0.45f) else BorderHairline,
                    RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "#$rank",
                style = MaterialTheme.typography.titleMedium,
                color = if (rank == 1) accentColor else TerminalWhite
            )
        }
    }
}

@Composable
private fun ComparisonBarRow(
    label: String,
    valueLabel: String,
    progress: Float,
    barColor: Color
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = SteelSlate,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = valueLabel,
                style = MaterialTheme.typography.labelSmall,
                color = barColor,
                fontWeight = FontWeight.Bold,
                softWrap = false,
                maxLines = 1
            )
        }
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(RoundedCornerShape(50)),
            color = barColor,
            trackColor = ElevatedBunker
        )
    }
}
