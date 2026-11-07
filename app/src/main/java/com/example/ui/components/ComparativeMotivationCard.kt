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
        shape = RoundedCornerShape(24.dp),
        shadowElevation = 6.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            RoyalViolet.copy(alpha = 0.16f),
                            BunkerSurface,
                            BunkerSurface
                        )
                    )
                )
                .border(1.dp, FreeCyan.copy(alpha = 0.35f), RoundedCornerShape(24.dp))
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Header + Top Percentile Badge (Never wraps vertically)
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
                            .size(42.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(WarningAmber.copy(alpha = 0.28f), FreeCyan.copy(alpha = 0.2f))
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.EmojiEvents,
                            contentDescription = null,
                            tint = WarningAmber,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Comparative Motivation",
                            style = MaterialTheme.typography.titleMedium,
                            color = TerminalWhite,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = null,
                                tint = FreeGreen,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = "100% Offline & Private Leaderboard",
                                style = MaterialTheme.typography.labelSmall,
                                color = FreeGreen,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Surface(
                    color = FreeGreen.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(50)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.TrendingUp,
                            contentDescription = null,
                            tint = FreeGreen,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Top $topPercentBadge%",
                            style = MaterialTheme.typography.labelMedium,
                            color = FreeGreen,
                            fontWeight = FontWeight.ExtraBold,
                            softWrap = false,
                            maxLines = 1
                        )
                    }
                }
            }

            // 1B. Mode Selector: Self vs Target OR Top Scholar Podium
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(ObsidianBlack.copy(alpha = 0.65f))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ComparisonMode.entries.forEach { mode ->
                    val selected = comparisonMode == mode
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { comparisonMode = mode }
                            .testTag("btn_comp_mode_${mode.name.lowercase()}"),
                        color = if (selected) FreeCyan.copy(alpha = 0.2f) else Color.Transparent,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 8.dp, horizontal = 8.dp),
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
                        text = "Weekly Study Goal:",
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

            // 2. Head-to-Head Comparison Bars
            Surface(
                color = ObsidianBlack.copy(alpha = 0.6f),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = if (comparisonMode == ComparisonMode.SELF_TARGET) {
                            "Self-Comparison (You vs. Past Week vs. Goal)"
                        } else {
                            "Weekly Study Pace vs. Top Scholar Benchmarks"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = TerminalWhite,
                        fontWeight = FontWeight.Bold
                    )

                    ComparisonBarRow(
                        label = "You This Week",
                        valueLabel = String.format(Locale.US, "%.1f hrs (%dm)", effectiveWeeklyMinutes / 60f, effectiveWeeklyMinutes),
                        progress = (effectiveWeeklyMinutes / 1680f).coerceIn(0.08f, 1f),
                        barColor = FreeCyan
                    )

                    if (comparisonMode == ComparisonMode.SELF_TARGET) {
                        ComparisonBarRow(
                            label = "Your Last Week",
                            valueLabel = String.format(Locale.US, "%.1f hrs (%dm)", pastWeekMinutes / 60f, pastWeekMinutes),
                            progress = (pastWeekMinutes / 1680f).coerceIn(0.08f, 1f),
                            barColor = SteelSlate
                        )

                        ComparisonBarRow(
                            label = "Your Weekly Target (${targetWeeklyHours}h)",
                            valueLabel = String.format(Locale.US, "%.1f hrs (%dm)", customTargetMinutes / 60f, customTargetMinutes),
                            progress = (customTargetMinutes / 1680f).coerceIn(0.08f, 1f),
                            barColor = FreeGreen
                        )
                    } else {
                        ComparisonBarRow(
                            label = "Average Student Pace",
                            valueLabel = String.format(Locale.US, "%.1f hrs (%dm)", peerAverageMinutes / 60f, peerAverageMinutes),
                            progress = (peerAverageMinutes / 1680f).coerceIn(0.08f, 1f),
                            barColor = SteelSlate
                        )

                        ComparisonBarRow(
                            label = "Top 1% Benchmark",
                            valueLabel = String.format(Locale.US, "%.1f hrs (%dm)", topOnePercentMinutes / 60f, topOnePercentMinutes),
                            progress = (topOnePercentMinutes / 1680f).coerceIn(0.08f, 1f),
                            barColor = WarningAmber
                        )
                    }
                }
            }

            // 3. Motivational Next-Rank Challenge Banner
            Surface(
                color = if (nextRivalAbove != null) FreeCyan.copy(alpha = 0.12f) else FreeGreen.copy(alpha = 0.14f),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocalFireDepartment,
                            contentDescription = null,
                            tint = WarningAmber,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = if (nextRivalAbove != null) {
                                "Complete ${(minutesToOvertake / 57) + 1} more 57m focus block (${minutesToOvertake}m) to overtake ${nextRivalAbove.shortName}!"
                            } else {
                                "You beat all weekly targets! Keep defending your #1 streak."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = TerminalWhite,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    if (onQuickAddStudySession != null) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = onQuickAddStudySession,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = FreeCyan,
                                contentColor = ObsidianBlack
                            ),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("btn_boost_rank_57m")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Bolt,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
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

            // 4. Comparison Table (Zero vertical badge wrapping!)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = if (comparisonMode == ComparisonMode.SELF_TARGET) {
                        "Personal Milestone Ladder (Offline)"
                    } else {
                        "Study Benchmark Rankings (Offline)"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = TerminalWhite,
                    fontWeight = FontWeight.Bold
                )

                leaderboard.forEachIndexed { idx, rival ->
                    val rankNumber = idx + 1
                    Surface(
                        color = if (rival.isCurrentUser) FreeCyan.copy(alpha = 0.15f) else ElevatedBunker.copy(alpha = 0.6f),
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
                                .padding(horizontal = 12.dp, vertical = 10.dp),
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
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(
                                            when {
                                                rival.isCurrentUser -> FreeCyan
                                                rankNumber == 1 -> WarningAmber
                                                else -> ObsidianBlack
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

                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = rival.name,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (rival.isCurrentUser) FreeCyan else TerminalWhite,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        Surface(
                                            color = ObsidianBlack.copy(alpha = 0.65f),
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
                                    Text(
                                        text = rival.statusText,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SteelSlate,
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(8.dp))

                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = String.format(Locale.US, "%.1f hrs", rival.weeklyMinutes / 60f),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (rival.isCurrentUser) FreeGreen else TerminalWhite,
                                    fontWeight = FontWeight.Bold,
                                    softWrap = false,
                                    maxLines = 1
                                )
                                Text(
                                    text = "🔥 ${rival.streakDays}/20d",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = WarningAmber,
                                    softWrap = false,
                                    maxLines = 1
                                )
                            }
                        }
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
                .size(if (rank == 1) 42.dp else 36.dp)
                .clip(CircleShape)
                .background(accentColor.copy(alpha = 0.2f))
                .border(2.dp, accentColor, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = if (rank == 1) "👑" else "#$rank",
                fontSize = if (rank == 1) 16.sp else 12.sp,
                color = accentColor,
                fontWeight = FontWeight.ExtraBold
            )
        }
        Text(
            text = entry.shortName,
            style = MaterialTheme.typography.labelMedium,
            color = if (entry.isCurrentUser) FreeCyan else TerminalWhite,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
        Text(
            text = String.format(Locale.US, "%.1fh", entry.weeklyMinutes / 60f),
            style = MaterialTheme.typography.labelSmall,
            color = accentColor,
            fontWeight = FontWeight.ExtraBold,
            softWrap = false,
            maxLines = 1
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(pillarHeight)
                .clip(RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(
                            accentColor.copy(alpha = 0.38f),
                            accentColor.copy(alpha = 0.12f)
                        )
                    )
                )
                .border(
                    1.dp,
                    accentColor.copy(alpha = 0.5f),
                    RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "#$rank",
                style = MaterialTheme.typography.titleMedium,
                color = TerminalWhite,
                fontWeight = FontWeight.ExtraBold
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
