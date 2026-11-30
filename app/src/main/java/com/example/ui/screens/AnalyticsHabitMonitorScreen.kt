package com.example.ui.screens

import android.content.Context
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoGraph
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DailyTelemetryEntity
import com.example.data.HabitEntity
import com.example.service.CoraminFocusAccessibilityService
import com.example.ui.components.TeDotProgressBar
import com.example.ui.components.TeHardwareChassisPanel
import com.example.ui.components.TeHardwarePillSwitch
import com.example.ui.components.TeStepSequencerPadMatrix
import com.example.ui.components.TeTactileKeycap
import com.example.ui.theme.BorderHairline
import com.example.ui.theme.BunkerSurface
import com.example.ui.theme.ElevatedBunker
import com.example.ui.theme.FreeCyan
import com.example.ui.theme.FreeGreen
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LockdownRed
import com.example.ui.theme.SteelSlate
import com.example.ui.theme.TeRecessedTrack
import com.example.ui.theme.TerminalWhite
import java.time.LocalDate
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun AnalyticsHabitMonitorScreen(
    weeklyTelemetry: List<DailyTelemetryEntity>,
    habits: List<HabitEntity>,
    todayActiveReadingSeconds: Long,
    is57mLockActive: Boolean = true,
    remainingCycleSeconds: Int = 3420,
    onQuickStart57_3Timer: () -> Unit = {},
    onNavigateToBlocker: () -> Unit = {},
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
    onDeleteHabit: (Long) -> Unit = {},
    onNavigateToHabitBuilder: () -> Unit
) {
    val todayEpoch = remember { LocalDate.now().toEpochDay() }
    val sortedDays = remember(weeklyTelemetry) {
        weeklyTelemetry.sortedBy { it.epochDay }
    }

    var selectedDayIndex by remember(sortedDays.size) {
        mutableIntStateOf((sortedDays.size - 1).coerceAtLeast(0))
    }
    var selectedSubTab by remember { mutableIntStateOf(0) }
    var habitLockRefreshTick by remember { mutableIntStateOf(0) }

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

    var chartVisible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { chartVisible = true }
    val animProgress by animateFloatAsState(
        targetValue = if (chartVisible) 1f else 0f,
        animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
        label = "statsProgress"
    )

    if (selectedSubTab != 0) {
        androidx.activity.compose.BackHandler {
            selectedSubTab = 0
        }
    }

    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("coramin_os_prefs", Context.MODE_PRIVATE) }
    var selectedPresetMins by remember {
        mutableIntStateOf(prefs.getInt("focus_preset_mins", 57))
    }

    val blockedAppsCount = remember(todayActiveReadingSeconds, selectedSubTab) {
        CoraminFocusAccessibilityService.getBlockedPackagesSet(prefs).size
    }
    val totalBlockedIntercepts = remember(todayActiveReadingSeconds, selectedSubTab) {
        prefs.getInt(CoraminFocusAccessibilityService.KEY_TOTAL_BLOCKED_INTERCEPTS, 0)
    }
    val isHardLockActive = remember(todayActiveReadingSeconds, selectedSubTab) {
        CoraminFocusAccessibilityService.getMaxActiveLockUntilEpochMs(prefs) > System.currentTimeMillis()
    }
    val hardLockLabel = remember(todayActiveReadingSeconds, selectedSubTab) {
        CoraminFocusAccessibilityService.getRemainingHardLockLabel(prefs)
    }
    val studyMinsToday = ((todayActiveReadingSeconds / 60L).toInt()).coerceAtLeast(
        sortedDays.lastOrNull()?.studyDurationMinutes ?: 0
    )

    val remMins = (remainingCycleSeconds / 60).coerceAtLeast(0)
    val remSecs = (remainingCycleSeconds % 60).coerceAtLeast(0)
    val cycleTimerText = String.format(Locale.US, "%02d:%02d", remMins, remSecs)
    val cycleFraction = (remainingCycleSeconds / (selectedPresetMins * 60f)).coerceIn(0.04f, 1f)

    val primaryHabit = habits.firstOrNull()
    val completedHabitsToday = habits.count { it.lastCompletedEpochDay == todayEpoch }

    val timerAccent by animateColorAsState(
        targetValue = when {
            isHardLockActive -> LockdownRed
            is57mLockActive -> FreeCyan
            else -> FreeGreen
        },
        label = "timerAccent"
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .testTag("analytics_habit_monitor_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // =========================================================================
        // 1. MINIMALIST FOCUS TIMER HERO CARD (MATERIAL 3 DARK)
        // =========================================================================
        item {
            TeHardwareChassisPanel(showRedLed = false) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    // Clean Header Row + Subtle Shield Status Chip
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Focus Timer",
                                style = MaterialTheme.typography.titleLarge,
                                color = TerminalWhite
                            )
                            Text(
                                text = if (isHardLockActive) {
                                    "Hard Lock · $hardLockLabel"
                                } else {
                                    "$blockedAppsCount apps shielded · $totalBlockedIntercepts blocked"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = SteelSlate,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Surface(
                            color = ElevatedBunker,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .border(1.dp, BorderHairline, RoundedCornerShape(10.dp))
                                .clickable {
                                    com.example.audio.SoundEngine.playAnimeTap()
                                    onNavigateToBlocker()
                                }
                                .testTag("btn_home_shield_pill")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Shield,
                                    contentDescription = "Focus Shield",
                                    tint = timerAccent,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = if (isHardLockActive) "Locked" else "Shield",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TerminalWhite
                                )
                            }
                        }
                    }

                    // Crisp Minimalist Circular Progress Ring with High-Contrast Tabular Numerals
                    MinimalFocusTimerRing(
                        progress = cycleFraction * animProgress,
                        timerText = cycleTimerText,
                        phaseLabel = when {
                            isHardLockActive -> "Hard Lock"
                            is57mLockActive -> "Deep Focus"
                            else -> "Break Window"
                        },
                        subLabel = "$completedHabitsToday of ${habits.size} habits done",
                        accentColor = timerAccent,
                        onTapRing = {
                            com.example.audio.SoundEngine.playAnimeTap()
                            onQuickStart57_3Timer()
                        }
                    )

                    // Preset Duration Selector (25 min · 57 min · 90 min)
                    Surface(
                        color = TeRecessedTrack,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, BorderHairline, RoundedCornerShape(12.dp))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            listOf(25, 57, 90).forEach { mins ->
                                val selected = selectedPresetMins == mins
                                Surface(
                                    color = if (selected) ElevatedBunker else Color.Transparent,
                                    shape = RoundedCornerShape(9.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(9.dp))
                                        .then(
                                            if (selected) Modifier.border(1.dp, BorderHairline, RoundedCornerShape(9.dp))
                                            else Modifier
                                        )
                                        .clickable {
                                            com.example.audio.SoundEngine.playAnimeTap()
                                            selectedPresetMins = mins
                                            prefs.edit().putInt("focus_preset_mins", mins).apply()
                                        }
                                        .testTag("focus_preset_${mins}m")
                                ) {
                                    Text(
                                        text = "$mins min",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (selected) TerminalWhite else SteelSlate,
                                        modifier = Modifier.padding(vertical = 9.dp),
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }

                    // Clean Distraction-Free Start Button + Quiet Audio Toggle
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TeTactileKeycap(
                            label = if (is57mLockActive) "Start ${selectedPresetMins}m Focus" else "Resume Focus",
                            leadingIcon = Icons.Default.PlayArrow,
                            isPrimary = true,
                            height = 50.dp,
                            onClick = {
                                com.example.audio.SoundEngine.playAnimeTap()
                                onQuickStart57_3Timer()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("btn_home_start_focus")
                        )

                        Surface(
                            color = if (isFocusAmbiencePlaying) FreeGreen.copy(alpha = 0.16f) else ElevatedBunker,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .size(50.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .border(
                                    1.dp,
                                    if (isFocusAmbiencePlaying) FreeGreen.copy(alpha = 0.5f) else BorderHairline,
                                    RoundedCornerShape(12.dp)
                                )
                                .clickable {
                                    com.example.audio.SoundEngine.playAnimeTap()
                                    onToggleFocusAmbience()
                                }
                                .testTag("btn_home_audio_toggle")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (isFocusAmbiencePlaying) Icons.Default.Pause else Icons.Default.Headphones,
                                    contentDescription = if (isFocusAmbiencePlaying) "Pause Focus Audio" else "Play Focus Audio",
                                    tint = if (isFocusAmbiencePlaying) FreeGreen else TerminalWhite,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // =========================================================================
        // 2. SECONDARY METRICS ROW (FOCUS SCORE · TODAY · BLOCKED)
        // =========================================================================
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MinimalMetricCard(
                    label = "Focus Score",
                    value = "$focusIntegrityScore%",
                    valueColor = FreeCyan,
                    modifier = Modifier.weight(1f)
                )
                MinimalMetricCard(
                    label = "Today",
                    value = if (studyMinsToday >= 60) "${studyMinsToday / 60}h ${studyMinsToday % 60}m" else "${studyMinsToday}m",
                    valueColor = TerminalWhite,
                    modifier = Modifier.weight(1f)
                )
                MinimalMetricCard(
                    label = "Blocked",
                    value = "$totalBlockedIntercepts",
                    valueColor = if (totalBlockedIntercepts > 0) LockdownRed else SteelSlate,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // =========================================================================
        // 3. CLEAN SEGMENTED SUB-TABS (Overview | Audio & Guard)
        // =========================================================================
        item {
            Surface(
                color = BunkerSurface,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, BorderHairline, RoundedCornerShape(12.dp))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    StatsSubTabButton(
                        title = "Overview",
                        icon = Icons.Default.AutoGraph,
                        selected = selectedSubTab == 0,
                        onClick = { selectedSubTab = 0 },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_subtab_overview")
                    )
                    StatsSubTabButton(
                        title = "Audio & Guard",
                        icon = Icons.Default.Tune,
                        selected = selectedSubTab == 1,
                        onClick = { selectedSubTab = 1 },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_subtab_audio")
                    )
                }
            }
        }

        if (selectedSubTab == 0) {
            // =========================================================================
            // 4. FEATURED HABIT CARD (HABITKIT MINIMALIST CELLS)
            // =========================================================================
            if (primaryHabit != null) {
                item {
                    val primaryCheckedToday = primaryHabit.lastCompletedEpochDay == todayEpoch
                    TeHardwareChassisPanel(showRedLed = false) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = primaryHabit.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TerminalWhite,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "Day ${primaryHabit.currentStreakDay} of 20 · ${primaryHabit.category}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SteelSlate
                                    )
                                }

                                Surface(
                                    color = if (primaryCheckedToday) FreeGreen else ElevatedBunker,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .border(
                                            1.dp,
                                            if (primaryCheckedToday) FreeGreen else BorderHairline,
                                            RoundedCornerShape(10.dp)
                                        )
                                        .clickable {
                                            com.example.audio.SoundEngine.playAnimeTap()
                                            onCheckInHabitToday(primaryHabit)
                                        }
                                        .testTag("btn_home_primary_habit_checkin")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = "Check in habit",
                                            tint = if (primaryCheckedToday) Color.White else SteelSlate,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                }
                            }

                            TeStepSequencerPadMatrix(
                                totalPads = 20,
                                litCount = primaryHabit.currentStreakDay,
                                columns = 10,
                                padHeight = 18.dp,
                                onPadTap = { onCheckInHabitToday(primaryHabit) }
                            )
                        }
                    }
                }
            }

            // =========================================================================
            // 5. 7-DAY PRODUCTIVITY TREND CHART
            // =========================================================================
            item {
                com.example.ui.components.RechartsProductivityTrendCard(
                    days = sortedDays,
                    selectedIndex = selectedDayIndex,
                    onSelectDay = { selectedDayIndex = it },
                    onLogCompleted57mBlock = onLogCompleted57mBlock
                )
            }

            // =========================================================================
            // 6. WEEKLY PERFORMANCE RADAR & TELEMETRY (ZERO LABEL OVERLAP)
            // =========================================================================
            item {
                val intStat = ((totalWeekMinutes / 420f).coerceIn(0f, 1f) * 100f)
                val wilStat = (100f - (totalWeekViolations * 12f)).coerceIn(15f, 100f)
                val strStat = ((avgHabitStreak.toFloat() / 20f).coerceIn(0f, 1f) * 100f)
                val vitStat = ((goalMetDays / 7f).coerceIn(0f, 1f) * 100f)
                val agiStat = ((studyMinsToday / 120f).coerceIn(0f, 1f) * 100f)

                TeHardwareChassisPanel(showRedLed = false) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Weekly Performance",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TerminalWhite
                                )
                                Text(
                                    text = String.format(Locale.US, "%.1f hrs across %d active days", totalWeekHours, goalMetDays),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SteelSlate
                                )
                            }
                            Surface(
                                color = ElevatedBunker,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.border(1.dp, BorderHairline, RoundedCornerShape(8.dp))
                            ) {
                                Text(
                                    text = "$focusIntegrityScore / 100",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    color = FreeCyan,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.sp,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(20.dp)
                        ) {
                            FocusDisciplineRadar(
                                stats = listOf(
                                    intStat / 100f,
                                    wilStat / 100f,
                                    strStat / 100f,
                                    vitStat / 100f,
                                    agiStat / 100f
                                ),
                                animProgress = animProgress,
                                accentColor = FreeCyan,
                                modifier = Modifier.size(120.dp)
                            )

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                listOf(
                                    Triple("Study Depth", "${intStat.roundToInt()}%", FreeCyan),
                                    Triple("Purity", "${wilStat.roundToInt()}%", FreeGreen),
                                    Triple("Streak", "${strStat.roundToInt()}%", FreeCyan),
                                    Triple("Consistency", "${vitStat.roundToInt()}%", FreeGreen),
                                    Triple("Today Pace", "${agiStat.roundToInt()}%", FreeCyan)
                                ).forEach { (label, valText, color) ->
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
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = valText,
                                                fontFamily = JetBrainsMonoFontFamily,
                                                color = TerminalWhite,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Medium,
                                                softWrap = false
                                            )
                                        }
                                        LinearProgressIndicator(
                                            progress = { (valText.removeSuffix("%").toFloat() / 100f) * animProgress },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(4.dp)
                                                .clip(RoundedCornerShape(50)),
                                            color = color,
                                            trackColor = TeRecessedTrack
                                        )
                                    }
                                }
                            }
                        }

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

            // =========================================================================
            // 7. ACTIVE HABITS SECTION
            // =========================================================================
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp)
                        .testTag("habit_monitor_matrix_header"),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Active Habits (${habits.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = TerminalWhite
                    )
                    Surface(
                        color = ElevatedBunker,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .border(1.dp, BorderHairline, RoundedCornerShape(10.dp))
                            .clickable { onNavigateToHabitBuilder() }
                            .testTag("open_habit_builder_from_monitor_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = null,
                                tint = FreeCyan,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "Manage",
                                style = MaterialTheme.typography.labelMedium,
                                color = TerminalWhite
                            )
                        }
                    }
                }
            }

            items(habits, key = { it.id }) { habit ->
                val isHabitLocked = remember(habit.id, habitLockRefreshTick) {
                    com.example.audio.VoiceReminderEngine.isHabitLocked(context, habit.id)
                }
                val habitLockLabel = remember(habit.id, habitLockRefreshTick) {
                    com.example.audio.VoiceReminderEngine.getHabitLockRemainingLabel(context, habit.id)
                }
                HabitMonitorTelemetryCard(
                    habit = habit,
                    todayEpoch = todayEpoch,
                    isLocked = isHabitLocked,
                    lockLabel = habitLockLabel,
                    onCheckIn = { onCheckInHabitToday(habit) },
                    onToggleLock = {
                        com.example.audio.SoundEngine.playAnimeTap()
                        if (com.example.audio.VoiceReminderEngine.isHabitTimerLocked(context, habit.id)) {
                            android.widget.Toast.makeText(
                                context,
                                "Timer Lock active ($habitLockLabel)",
                                android.widget.Toast.LENGTH_SHORT
                            ).show()
                        } else {
                            val nowLocked = com.example.audio.VoiceReminderEngine.toggleHabitSimpleLock(context, habit.id)
                            habitLockRefreshTick++
                            android.widget.Toast.makeText(
                                context,
                                if (nowLocked) "\"${habit.title}\" Locked" else "\"${habit.title}\" Unlocked",
                                android.widget.Toast.LENGTH_SHORT
                            ).show()
                        }
                    },
                    onDelete = {
                        com.example.audio.SoundEngine.playAnimeTap()
                        onDeleteHabit(habit.id)
                    }
                )
            }
        } else {
            // =========================================================================
            // SUB-TAB 1: BACKGROUND GUARD + SOUND MIXER + BENCHMARK
            // =========================================================================
            item {
                TeHardwareChassisPanel(
                    showRedLed = false,
                    modifier = Modifier
                        .clickable { onToggleForegroundService() }
                        .testTag("analytics_foreground_service_switch")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 16.dp),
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
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isForegroundServiceRunning) FreeGreen.copy(alpha = 0.14f) else ElevatedBunker)
                                    .border(1.dp, BorderHairline, RoundedCornerShape(10.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.NotificationsActive,
                                    contentDescription = null,
                                    tint = if (isForegroundServiceRunning) FreeGreen else SteelSlate,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = "Background Guard",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TerminalWhite,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (isForegroundServiceRunning) "Active protection running" else "Standby · Accessibility primary",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SteelSlate
                                )
                            }
                        }
                        TeHardwarePillSwitch(
                            checked = isForegroundServiceRunning,
                            onCheckedChange = { onToggleForegroundService() },
                            width = 46.dp,
                            height = 24.dp,
                            activeLedColor = FreeGreen
                        )
                    }
                }
            }

            item {
                com.example.ui.components.DeepFocusAudioPlayerCard(
                    is57mLockActive = true
                )
            }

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
private fun MinimalFocusTimerRing(
    progress: Float,
    timerText: String,
    phaseLabel: String,
    subLabel: String,
    accentColor: Color,
    onTapRing: () -> Unit
) {
    val trackColor = ElevatedBunker

    Box(
        modifier = Modifier
            .size(216.dp)
            .clip(CircleShape)
            .clickable(onClick = onTapRing)
            .testTag("hero_focus_ring"),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = 10.dp.toPx()
            val inset = strokePx / 2f + 4.dp.toPx()
            val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
            val topLeft = Offset(inset, inset)

            // Clean flat Material 3 track ring
            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )

            // Single cohesive muted primary arc
            val sweep = (progress.coerceIn(0.03f, 1f)) * 360f
            drawArc(
                color = accentColor,
                startAngle = -90f,
                sweepAngle = sweep,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = phaseLabel,
                style = MaterialTheme.typography.labelMedium,
                color = accentColor
            )
            Text(
                text = timerText,
                style = MaterialTheme.typography.displayLarge,
                color = TerminalWhite
            )
            Text(
                text = subLabel,
                style = MaterialTheme.typography.bodySmall,
                color = SteelSlate,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun MinimalMetricCard(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = BunkerSurface,
        shape = RoundedCornerShape(14.dp),
        modifier = modifier.border(1.dp, BorderHairline, RoundedCornerShape(14.dp))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = value,
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = valueColor,
                softWrap = false,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = SteelSlate,
                softWrap = false,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun FocusDisciplineRadar(
    stats: List<Float>,
    animProgress: Float,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val maxRadius = (size.minDimension / 2f) * 0.88f
        val sides = 5

        listOf(0.35f, 0.68f, 1.0f).forEach { ringScale ->
            val ringPath = Path()
            for (i in 0 until sides) {
                val angleRad = (-PI / 2.0) + (2.0 * PI * i / sides)
                val r = maxRadius * ringScale
                val x = center.x + (r * cos(angleRad)).toFloat()
                val y = center.y + (r * sin(angleRad)).toFloat()
                if (i == 0) ringPath.moveTo(x, y) else ringPath.lineTo(x, y)
            }
            ringPath.close()
            drawPath(
                path = ringPath,
                color = BorderHairline,
                style = Stroke(width = 1.dp.toPx())
            )
        }

        for (i in 0 until sides) {
            val angleRad = (-PI / 2.0) + (2.0 * PI * i / sides)
            val x = center.x + (maxRadius * cos(angleRad)).toFloat()
            val y = center.y + (maxRadius * sin(angleRad)).toFloat()
            drawLine(
                color = BorderHairline,
                start = center,
                end = Offset(x, y),
                strokeWidth = 1.dp.toPx()
            )
        }

        val statPath = Path()
        val vertices = mutableListOf<Offset>()
        for (i in 0 until sides) {
            val value = (stats.getOrElse(i) { 0.5f } * animProgress).coerceIn(0.15f, 1f)
            val angleRad = (-PI / 2.0) + (2.0 * PI * i / sides)
            val r = maxRadius * value
            val pt = Offset(
                center.x + (r * cos(angleRad)).toFloat(),
                center.y + (r * sin(angleRad)).toFloat()
            )
            vertices.add(pt)
            if (i == 0) statPath.moveTo(pt.x, pt.y) else statPath.lineTo(pt.x, pt.y)
        }
        statPath.close()

        drawPath(
            path = statPath,
            color = accentColor.copy(alpha = 0.20f)
        )
        drawPath(
            path = statPath,
            color = accentColor,
            style = Stroke(width = 2.dp.toPx())
        )

        vertices.forEach { pt ->
            drawCircle(
                color = accentColor,
                radius = 3.dp.toPx(),
                center = pt
            )
        }
    }
}

@Composable
private fun StatsSubTabButton(
    title: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tabShape = RoundedCornerShape(9.dp)

    Surface(
        color = if (selected) ElevatedBunker else Color.Transparent,
        shape = tabShape,
        modifier = modifier
            .height(38.dp)
            .clip(tabShape)
            .then(
                if (selected) Modifier.border(1.dp, BorderHairline, tabShape) else Modifier
            )
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) FreeCyan else SteelSlate,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) TerminalWhite else SteelSlate,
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
    isLocked: Boolean = false,
    lockLabel: String = "",
    onCheckIn: () -> Unit,
    onToggleLock: () -> Unit = {},
    onDelete: () -> Unit = {}
) {
    val checkedInToday = habit.lastCompletedEpochDay == todayEpoch
    val progressFraction = (habit.currentStreakDay / 20f).coerceIn(0f, 1f)

    TeHardwareChassisPanel(
        showRedLed = false,
        modifier = Modifier.testTag("habit_monitor_card_${habit.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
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
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(if (checkedInToday) FreeGreen else FreeCyan)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = habit.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = TerminalWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${(progressFraction * 100).toInt()}% · ${habit.category}",
                            style = MaterialTheme.typography.bodySmall,
                            color = SteelSlate,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Surface(
                    color = if (checkedInToday) FreeGreen.copy(alpha = 0.16f) else ElevatedBunker,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .border(
                            1.dp,
                            if (checkedInToday) FreeGreen.copy(alpha = 0.45f) else BorderHairline,
                            RoundedCornerShape(10.dp)
                        )
                        .clickable(onClick = onCheckIn)
                        .testTag("habit_monitor_checkin_${habit.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = "Check in habit",
                            tint = if (checkedInToday) FreeGreen else SteelSlate,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "${habit.currentStreakDay}/20d",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (checkedInToday) FreeGreen else TerminalWhite
                        )
                    }
                }
            }

            TeDotProgressBar(
                progress = progressFraction,
                segments = 20,
                activeColor = if (checkedInToday) FreeGreen else FreeCyan
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        color = if (isLocked) LockdownRed.copy(alpha = 0.14f) else TeRecessedTrack,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .border(
                                1.dp,
                                if (isLocked) LockdownRed.copy(alpha = 0.45f) else BorderHairline,
                                RoundedCornerShape(8.dp)
                            )
                            .clickable(onClick = onToggleLock)
                            .testTag("habit_monitor_lock_${habit.id}")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Icon(
                                imageVector = if (isLocked) Icons.Default.Lock else Icons.Default.LockOpen,
                                contentDescription = if (isLocked) "Habit Locked" else "Lock Habit",
                                tint = if (isLocked) LockdownRed else SteelSlate,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = if (isLocked) lockLabel.ifBlank { "Locked" } else "Lock",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isLocked) LockdownRed else SteelSlate,
                                softWrap = false,
                                maxLines = 1
                            )
                        }
                    }

                    Surface(
                        color = TeRecessedTrack,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .border(1.dp, BorderHairline, RoundedCornerShape(8.dp))
                            .clickable(onClick = onDelete)
                            .testTag("habit_monitor_delete_${habit.id}")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.DeleteOutline,
                                contentDescription = "Delete Habit",
                                tint = if (isLocked) SteelSlate.copy(alpha = 0.4f) else LockdownRed,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
