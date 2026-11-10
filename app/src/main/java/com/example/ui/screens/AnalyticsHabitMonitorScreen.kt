package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoGraph
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.DailyTelemetryEntity
import com.example.data.HabitEntity
import com.example.ui.theme.BorderHairline
import com.example.ui.theme.BunkerSurface
import com.example.ui.theme.ElevatedBunker
import com.example.ui.theme.FreeCyan
import com.example.ui.theme.FreeGreen
import com.example.ui.theme.LockdownRedBright
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.SteelSlate
import com.example.ui.theme.TerminalWhite
import com.example.ui.theme.WarningAmber
import java.time.LocalDate
import kotlin.math.roundToInt

@Composable
fun AnalyticsHabitMonitorScreen(
    weeklyTelemetry: List<DailyTelemetryEntity>,
    habits: List<HabitEntity>,
    todayActiveReadingSeconds: Long,
    is57mLockActive: Boolean = true,
    remainingCycleSeconds: Int = 3420,
    onQuickStart57_3Timer: () -> Unit = {},
    isForegroundServiceRunning: Boolean,
    backgroundProtectedSeconds: Long,
    isFocusAmbiencePlaying: Boolean,
    onToggleForegroundService: () -> Unit,
    onToggleFocusAmbience: () -> Unit,
    onLogCompleted57MinStudyBlock: () -> Unit = {},
    onLogCompleted57mBlock: () -> Unit = onLogCompleted57MinStudyBlock,
    onCalibrateDayTelemetry: (DailyTelemetryEntity, Int, Int) -> Unit,
    onCheckInHabitToday: (HabitEntity) -> Unit,
    onSimulateMissedDayReset: (HabitEntity) -> Unit,
    onNavigateToHabitBuilder: () -> Unit
) {
    val todayEpoch = remember { LocalDate.now().toEpochDay() }
    val sortedDays = remember(weeklyTelemetry) {
        weeklyTelemetry.sortedBy { it.epochDay }
    }

    var selectedDayIndex by remember(sortedDays.size) {
        mutableIntStateOf((sortedDays.size - 1).coerceAtLeast(0))
    }
    // 0 = Study & Habit Overview, 1 = 40Hz Audio & Peer Rank
    var selectedSubTab by remember { mutableIntStateOf(0) }

    val totalWeekMinutes = sortedDays.sumOf { it.studyDurationMinutes }
    val totalWeekHours = totalWeekMinutes / 60f
    val totalWeekViolations = sortedDays.sumOf { it.focusViolationCount }
    val goalMetDays = sortedDays.count { it.studyDurationMinutes >= 60 || it.habitsCompletedCount > 0 }
    val avgHabitStreak = if (habits.isNotEmpty()) {
        habits.map { it.currentStreakDay }.average()
    } else 0.0

    val focusIntegrityScore = remember(totalWeekMinutes, totalWeekViolations, goalMetDays, avgHabitStreak) {
        val studyFactor = (totalWeekMinutes / 420f).coerceIn(0f, 1f) * 45f
        val consistencyFactor = (goalMetDays / 7f).coerceIn(0f, 1f) * 30f
        val habitFactor = (avgHabitStreak.toFloat() / 20f).coerceIn(0f, 1f) * 25f
        val penalty = totalWeekViolations * 3.0f
        (studyFactor + consistencyFactor + habitFactor - penalty).coerceIn(0f, 100f).roundToInt()
    }

    val scoreColor = when {
        focusIntegrityScore >= 80 -> FreeGreen
        focusIntegrityScore >= 50 -> FreeCyan
        focusIntegrityScore > 0 -> WarningAmber
        else -> SteelSlate
    }

    var chartVisible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { chartVisible = true }
    val animProgress by animateFloatAsState(
        targetValue = if (chartVisible) 1f else 0f,
        animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
        label = "statsProgress"
    )

    if (selectedSubTab != 0) {
        androidx.activity.compose.BackHandler {
            selectedSubTab = 0
        }
    }

    val context = androidx.compose.ui.platform.LocalContext.current
    val wellbeingSnapshot = remember(todayActiveReadingSeconds, selectedSubTab) {
        com.example.service.CoraminFocusAccessibilityService.collectTodayWellbeingTelemetry(context)
    }
    val studyMinsToday = ((todayActiveReadingSeconds / 60L).toInt()).coerceAtLeast(
        sortedDays.lastOrNull()?.studyDurationMinutes ?: 0
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .testTag("analytics_habit_monitor_screen"),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Clean Top Header + Back to Options Bar when inside a Sub-Tab
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                com.example.ui.components.ProfessionalSectionHeader(
                    title = "Analytics & Audio",
                    infoText = "Tap any option below to open its full dedicated dashboard.",
                    accentColor = FreeCyan,
                    badgeText = "$focusIntegrityScore% Score",
                    badgeColor = scoreColor
                )

                if (selectedSubTab != 0) {
                    val activeTabTitle = when (selectedSubTab) {
                        1 -> "📊 Wellbeing & 7-Day Study Graph"
                        2 -> "✅ Daily Habit Progress & Check-In"
                        3 -> "🎧 40Hz Focus Audio & Background Guard"
                        else -> "🏆 Global Rank & Peer Comparison"
                    }
                    Surface(
                        color = BunkerSurface,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, FreeCyan.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                            .clickable { selectedSubTab = 0 }
                            .testTag("btn_back_to_analytics_options")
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
                                Surface(
                                    color = FreeCyan.copy(alpha = 0.18f),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = "← Back",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = FreeCyan,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                                Text(
                                    text = activeTabTitle,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TerminalWhite,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = "All Options ☰",
                                style = MaterialTheme.typography.labelSmall,
                                color = SteelSlate,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }

        // =========================================================================
        // OPTION HUB MENU (selectedSubTab == 0) — Compact Summary + Option Cards
        // =========================================================================
        if (selectedSubTab == 0) {
            item {
                Surface(
                    color = BunkerSurface,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, BorderHairline, RoundedCornerShape(20.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        com.example.ui.components.ProfessionalSectionHeader(
                            title = "7-Day Overview",
                            infoText = "Combines weekly study hours (45%), daily consistency (30%), and 20-day habit streaks (25%) minus distraction penalties.",
                            accentColor = FreeGreen,
                            trailingContent = {
                                Box(
                                    modifier = Modifier.size(46.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Canvas(modifier = Modifier.fillMaxSize()) {
                                        val strokeWidth = 5.dp.toPx()
                                        drawArc(
                                            color = ElevatedBunker,
                                            startAngle = -90f,
                                            sweepAngle = 360f,
                                            useCenter = false,
                                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                                        )
                                        drawArc(
                                            brush = Brush.sweepGradient(
                                                listOf(FreeCyan, FreeGreen, FreeCyan)
                                            ),
                                            startAngle = -90f,
                                            sweepAngle = 360f * (focusIntegrityScore / 100f).coerceAtLeast(0.04f) * animProgress,
                                            useCenter = false,
                                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                                        )
                                    }
                                    Text(
                                        text = "$focusIntegrityScore%",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TerminalWhite,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        )

                        com.example.ui.components.CyberRadialStatsRow(
                            totalWeekHours = totalWeekHours,
                            focusIntegrityScore = focusIntegrityScore,
                            avgHabitStreak = avgHabitStreak.toFloat(),
                            totalWeekViolations = totalWeekViolations,
                            animProgress = animProgress
                        )
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    AnalyticsOptionMenuCard(
                        optionNumber = "1",
                        title = "Wellbeing Telemetry & 7-Day Graph",
                        subtitle = "📱 Screen: ${wellbeingSnapshot.totalScreenTimeMinutes / 60}h ${wellbeingSnapshot.totalScreenTimeMinutes % 60}m • 🔓 ${wellbeingSnapshot.phoneUnlockCount} Unlocks • Study ${studyMinsToday}m",
                        badgeText = "Graph & Data 📊",
                        badgeColor = FreeCyan,
                        icon = Icons.Default.AutoGraph,
                        accentColor = FreeCyan,
                        onClick = { selectedSubTab = 1 }
                    )

                    AnalyticsOptionMenuCard(
                        optionNumber = "2",
                        title = "Daily Habit Progress & Check-In",
                        subtitle = "20-day habit streaks & today's task check-ins (${habits.size} habits)",
                        badgeText = "${habits.count { it.lastCompletedEpochDay == todayEpoch }}/${habits.size} Done",
                        badgeColor = FreeGreen,
                        icon = Icons.Default.CheckCircle,
                        accentColor = FreeGreen,
                        onClick = { selectedSubTab = 2 }
                    )

                    AnalyticsOptionMenuCard(
                        optionNumber = "3",
                        title = "40Hz Deep Focus Audio & Background Guard",
                        subtitle = "40Hz Gamma Binaural focus sound & background blocker service",
                        badgeText = if (isForegroundServiceRunning) "Guard ON" else "Audio Studio",
                        badgeColor = if (isForegroundServiceRunning) FreeGreen else FreeCyan,
                        icon = Icons.Default.Headphones,
                        accentColor = FreeCyan,
                        onClick = { selectedSubTab = 3 }
                    )

                    AnalyticsOptionMenuCard(
                        optionNumber = "4",
                        title = "Global Rank & Peer Comparison",
                        subtitle = "Compare your study hours & streaks with Top 1% scholars",
                        badgeText = "Rank 🏆",
                        badgeColor = WarningAmber,
                        icon = Icons.Default.AutoGraph,
                        accentColor = WarningAmber,
                        onClick = { selectedSubTab = 4 }
                    )
                }
            }
        }

        if (selectedSubTab == 1) {
            // TAB 1: Read-Only Digital Wellbeing Telemetry Card + 7-Day Study Trend Chart
            item {
                Surface(
                    color = BunkerSurface,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, BorderHairline, RoundedCornerShape(20.dp))
                        .testTag("wellbeing_telemetry_card")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        com.example.ui.components.ProfessionalSectionHeader(
                            title = "Wellbeing Telemetry",
                            infoText = "Reads today's Screen Time, Phone Unlocks (>10s), App Launches, and Study vs Distraction ratio from Android UsageEvents in read-only mode with 0% background battery drain.",
                            accentColor = FreeCyan,
                            badgeText = if (wellbeingSnapshot.isPermissionGranted) "Live OS Data" else "Permission Needed",
                            badgeColor = if (wellbeingSnapshot.isPermissionGranted) FreeGreen else WarningAmber
                        )

                        if (!wellbeingSnapshot.isPermissionGranted) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(ObsidianBlack)
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Allow Usage Access to read phone unlocks & screen time",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SteelSlate,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Button(
                                    onClick = {
                                        com.example.service.CoraminFocusAccessibilityService.openUsageAccessSettings(context)
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = FreeCyan,
                                        contentColor = ObsidianBlack
                                    ),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = "Allow",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            WellbeingMetricTile(
                                label = "Unlocks",
                                value = "${wellbeingSnapshot.phoneUnlockCount}",
                                sub = "Today (>10s)",
                                accent = FreeCyan,
                                modifier = Modifier.weight(1f)
                            )
                            WellbeingMetricTile(
                                label = "Screen Time",
                                value = "${wellbeingSnapshot.totalScreenTimeMinutes / 60}h ${wellbeingSnapshot.totalScreenTimeMinutes % 60}m",
                                sub = "${wellbeingSnapshot.appLaunchesToday} Launches",
                                accent = TerminalWhite,
                                modifier = Modifier.weight(1f)
                            )
                            WellbeingMetricTile(
                                label = "Study vs Waste",
                                value = "${studyMinsToday}m / ${wellbeingSnapshot.distractingMinutesToday}m",
                                sub = "Focus vs Social",
                                accent = if (studyMinsToday >= wellbeingSnapshot.distractingMinutesToday) FreeGreen else WarningAmber,
                                modifier = Modifier.weight(1.25f)
                            )
                        }

                        if (wellbeingSnapshot.topUsedApps.isNotEmpty()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(ObsidianBlack)
                                    .padding(horizontal = 10.dp, vertical = 7.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Top Used Today:",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SteelSlate
                                )
                                Text(
                                    text = wellbeingSnapshot.topUsedApps.joinToString(" • ") { "${it.first} (${it.second}m)" },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = FreeCyan,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            item {
                com.example.ui.components.RechartsProductivityTrendCard(
                    days = sortedDays,
                    selectedIndex = selectedDayIndex,
                    onSelectDay = { selectedDayIndex = it },
                    onLogCompleted57mBlock = onLogCompleted57mBlock
                )
            }
        }

        if (selectedSubTab == 2) {
            // TAB 2: Habit Progress & Check-In
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("habit_monitor_matrix_header"),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Habit Progress (${habits.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = TerminalWhite,
                        fontWeight = FontWeight.Bold
                    )
                    Button(
                        onClick = onNavigateToHabitBuilder,
                        modifier = Modifier.testTag("open_habit_builder_from_monitor_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ElevatedBunker,
                            contentColor = FreeCyan
                        ),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "Open Grid",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            items(habits, key = { it.id }) { habit ->
                HabitMonitorTelemetryCard(
                    habit = habit,
                    todayEpoch = todayEpoch,
                    onCheckIn = { onCheckInHabitToday(habit) }
                )
            }
        }

        if (selectedSubTab == 3) {
            // TAB 3: 40Hz Binaural Focus Audio + Background Service
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { onToggleForegroundService() }
                        .testTag("analytics_foreground_service_switch"),
                    color = BunkerSurface,
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, BorderHairline, RoundedCornerShape(18.dp))
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.NotificationsActive,
                                contentDescription = null,
                                tint = if (isForegroundServiceRunning) FreeGreen else SteelSlate,
                                modifier = Modifier.size(20.dp)
                            )
                            Column {
                                Text(
                                    text = "Background Blocker & Timer Service",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TerminalWhite,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (isForegroundServiceRunning) "Running in notification bar" else "Tap to start background guard",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isForegroundServiceRunning) FreeGreen else SteelSlate
                                )
                            }
                        }
                        Switch(
                            checked = isForegroundServiceRunning,
                            onCheckedChange = { onToggleForegroundService() },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = ObsidianBlack,
                                checkedTrackColor = FreeGreen
                            )
                        )
                    }
                }
            }

            item {
                com.example.ui.components.DeepFocusAudioPlayerCard(
                    is57mLockActive = true
                )
            }
        }

        if (selectedSubTab == 4) {
            // TAB 4: Peer Leaderboard & Head-to-Head Comparison
            item {
                com.example.ui.components.ComparativeMotivationCard(
                    userWeeklyMinutes = totalWeekMinutes,
                    userTodayMinutes = studyMinsToday,
                    userBestStreakDays = habits.maxOfOrNull { it.currentStreakDay } ?: 0,
                    userViolationCount = totalWeekViolations,
                    onQuickAddStudySession = onLogCompleted57mBlock
                )
            }
        }
    }
}

@Composable
private fun AnalyticsOptionMenuCard(
    optionNumber: String,
    title: String,
    subtitle: String,
    badgeText: String,
    badgeColor: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accentColor: Color,
    onClick: () -> Unit
) {
    Surface(
        color = BunkerSurface,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .border(1.dp, accentColor.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(accentColor.copy(alpha = 0.14f))
                        .border(1.dp, accentColor.copy(alpha = 0.4f), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = accentColor,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "$optionNumber. $title",
                        style = MaterialTheme.typography.titleSmall,
                        color = TerminalWhite,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = SteelSlate,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    color = badgeColor.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall,
                        color = badgeColor,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Text(
                    text = "➔",
                    style = MaterialTheme.typography.titleSmall,
                    color = accentColor,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun StatsSubTabButton(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = if (selected) ElevatedBunker else Color.Transparent,
        shape = RoundedCornerShape(10.dp),
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) FreeCyan else SteelSlate,
                modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) TerminalWhite else SteelSlate,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun WellbeingMetricTile(
    label: String,
    value: String,
    sub: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = ObsidianBlack,
        shape = RoundedCornerShape(14.dp),
        modifier = modifier.border(1.dp, BorderHairline, RoundedCornerShape(14.dp))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = SteelSlate,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                color = accent,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = sub,
                style = MaterialTheme.typography.labelSmall,
                color = SteelSlate,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun HabitMonitorTelemetryCard(
    habit: HabitEntity,
    todayEpoch: Long,
    onCheckIn: () -> Unit
) {
    val checkedInToday = habit.lastCompletedEpochDay == todayEpoch
    val progressFraction = (habit.currentStreakDay / 20f).coerceIn(0f, 1f)
    val activePhase = habit.activePhaseForNextDay()
    val statusColor = if (checkedInToday) FreeGreen else FreeCyan

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, BorderHairline, RoundedCornerShape(18.dp))
            .testTag("habit_monitor_card_${habit.id}"),
        color = BunkerSurface,
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = habit.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = TerminalWhite,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${activePhase.phaseName} • ${activePhase.dailyActionPlan}",
                        style = MaterialTheme.typography.bodySmall,
                        color = SteelSlate,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                Button(
                    onClick = onCheckIn,
                    modifier = Modifier.testTag("habit_monitor_checkin_${habit.id}"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (checkedInToday) FreeGreen else ElevatedBunker,
                        contentColor = if (checkedInToday) ObsidianBlack else TerminalWhite
                    ),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = if (checkedInToday) ObsidianBlack else FreeGreen,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "${habit.currentStreakDay}/20d",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        softWrap = false,
                        maxLines = 1
                    )
                }
            }

            LinearProgressIndicator(
                progress = { progressFraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(50)),
                color = statusColor,
                trackColor = ElevatedBunker
            )
        }
    }
}
