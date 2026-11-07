package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DailyTelemetryEntity
import com.example.data.HabitEntity
import com.example.ui.theme.BorderHairline
import com.example.ui.theme.BunkerSurface
import com.example.ui.theme.ElevatedBunker
import com.example.ui.theme.FreeCyan
import com.example.ui.theme.FreeGreen
import com.example.ui.theme.LockdownRed
import com.example.ui.theme.LockdownRedBright
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.RoyalViolet
import com.example.ui.theme.SteelSlate
import com.example.ui.theme.TerminalWhite
import com.example.ui.theme.WarningAmber
import java.time.LocalDate
import java.util.Locale
import kotlin.math.max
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
    val selectedDay = sortedDays.getOrNull(selectedDayIndex)

    // Executive KPI calculations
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
        (studyFactor + consistencyFactor + habitFactor - penalty).coerceIn(18f, 100f).roundToInt()
    }

    val scoreColor = when {
        focusIntegrityScore >= 85 -> FreeGreen
        focusIntegrityScore >= 70 -> FreeCyan
        focusIntegrityScore >= 50 -> WarningAmber
        else -> LockdownRedBright
    }

    val scoreRankLabel = when {
        focusIntegrityScore >= 90 -> "Elite Focus"
        focusIntegrityScore >= 80 -> "Strong Momentum"
        focusIntegrityScore >= 65 -> "Steady Progress"
        else -> "Building Rhythm"
    }

    var chartVisible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        chartVisible = true
    }
    val animProgress by animateFloatAsState(
        targetValue = if (chartVisible) 1f else 0f,
        animationSpec = tween(durationMillis = 900, easing = FastOutSlowInEasing),
        label = "rechartsProgress"
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .testTag("analytics_habit_monitor_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // 1. EYE-CATCHING HERO FOCUS SCORE CARD
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = Color.Transparent,
                shape = RoundedCornerShape(24.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    RoyalViolet.copy(alpha = 0.25f),
                                    FreeCyan.copy(alpha = 0.14f),
                                    BunkerSurface
                                )
                            )
                        )
                        .border(1.dp, scoreColor.copy(alpha = 0.35f), RoundedCornerShape(24.dp))
                        .padding(20.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Surface(
                                    color = scoreColor.copy(alpha = 0.16f),
                                    shape = RoundedCornerShape(50)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.AutoGraph,
                                            contentDescription = null,
                                            tint = scoreColor,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Text(
                                            text = scoreRankLabel,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = scoreColor,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = "Weekly Study Insights",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = TerminalWhite,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Your 7-day study duration, focus consistency, and 20-day habit momentum.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SteelSlate
                                )
                            }

                            Spacer(modifier = Modifier.width(16.dp))

                            // Circular Score Ring
                            Box(
                                modifier = Modifier.size(92.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val strokeWidth = 9.dp.toPx()
                                    drawArc(
                                        color = ElevatedBunker,
                                        startAngle = -90f,
                                        sweepAngle = 360f,
                                        useCenter = false,
                                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                                    )
                                    drawArc(
                                        brush = Brush.sweepGradient(
                                            listOf(FreeCyan, scoreColor, FreeGreen, FreeCyan)
                                        ),
                                        startAngle = -90f,
                                        sweepAngle = 360f * (focusIntegrityScore / 100f) * animProgress,
                                        useCenter = false,
                                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                                    )
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = "$focusIntegrityScore",
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = TerminalWhite,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Text(
                                        text = "Score",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SteelSlate
                                    )
                                }
                            }
                        }

                        // 3 Radial Cyber Gauges (Replaces Raw Text Stats with Sleek Cyber Visuals)
                        com.example.ui.components.CyberRadialStatsRow(
                            totalWeekHours = totalWeekHours,
                            focusIntegrityScore = focusIntegrityScore,
                            avgHabitStreak = avgHabitStreak.toFloat(),
                            totalWeekViolations = totalWeekViolations,
                            animProgress = animProgress
                        )

                        // Background Guard & 40Hz Focus Sound Quick Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { onToggleForegroundService() }
                                    .testTag("analytics_foreground_service_switch"),
                                color = ObsidianBlack.copy(alpha = 0.55f),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.NotificationsActive,
                                            contentDescription = null,
                                            tint = if (isForegroundServiceRunning) FreeGreen else SteelSlate,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Column {
                                            Text(
                                                text = "Background Guard",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = TerminalWhite,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Text(
                                                text = if (isForegroundServiceRunning) "Active in notification" else "Tap to enable",
                                                style = MaterialTheme.typography.labelSmall,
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

                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { onToggleFocusAmbience() }
                                    .testTag("btn_analytics_toggle_ambience"),
                                color = if (isFocusAmbiencePlaying) FreeCyan.copy(alpha = 0.18f) else ObsidianBlack.copy(alpha = 0.55f),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.GraphicEq,
                                        contentDescription = "40Hz Focus Audio",
                                        tint = if (isFocusAmbiencePlaying) FreeCyan else SteelSlate,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = if (isFocusAmbiencePlaying) "Audio On" else "Focus Audio",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isFocusAmbiencePlaying) FreeCyan else SteelSlate,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 1B. MINIMALIST HIGH-CONTRAST DEEP FOCUS AUDIO PLAYER CARD
        item {
            com.example.ui.components.DeepFocusAudioPlayerCard(
                is57mLockActive = true
            )
        }

        // 2. RECHARTS DAILY PRODUCTIVITY TREND CHART (FOCUS SCORE OVERLAID ON STUDY DURATION)
        item {
            com.example.ui.components.RechartsProductivityTrendCard(
                days = sortedDays,
                selectedIndex = selectedDayIndex,
                onSelectDay = { selectedDayIndex = it },
                onLogCompleted57mBlock = onLogCompleted57mBlock
            )
        }

        // 2B. COMPARATIVE MOTIVATION & LIVE PEER LEADERBOARD CARD
        item {
            com.example.ui.components.ComparativeMotivationCard(
                userWeeklyMinutes = totalWeekMinutes,
                userTodayMinutes = (todayActiveReadingSeconds / 60L).toInt().coerceAtLeast(
                    sortedDays.lastOrNull()?.studyDurationMinutes ?: 0
                ),
                userBestStreakDays = habits.maxOfOrNull { it.currentStreakDay } ?: 0,
                userViolationCount = totalWeekViolations,
                onQuickAddStudySession = onLogCompleted57mBlock
            )
        }

        // 3. 20-DAY HABIT MONITOR HEADER
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("habit_monitor_matrix_header"),
                color = BunkerSurface,
                shape = RoundedCornerShape(22.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(WarningAmber.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.LocalFireDepartment,
                                contentDescription = null,
                                tint = WarningAmber,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Daily Habits & Streak",
                                style = MaterialTheme.typography.titleMedium,
                                color = TerminalWhite,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Tap ✓ to toggle today's completion",
                                style = MaterialTheme.typography.bodySmall,
                                color = SteelSlate,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Button(
                        onClick = onNavigateToHabitBuilder,
                        modifier = Modifier.testTag("open_habit_builder_from_monitor_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ElevatedBunker,
                            contentColor = FreeCyan
                        ),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = "All Habits",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            softWrap = false,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // 4. INDIVIDUAL HABIT PROGRESS CARDS
        items(habits, key = { it.id }) { habit ->
            HabitMonitorTelemetryCard(
                habit = habit,
                todayEpoch = todayEpoch,
                onCheckIn = { onCheckInHabitToday(habit) },
                onSimulateMissedDayReset = { onSimulateMissedDayReset(habit) }
            )
        }
    }
}

@Composable
private fun ExecutiveKpiBox(
    modifier: Modifier = Modifier,
    label: String,
    value: String,
    subtext: String,
    accentColor: Color
) {
    Surface(
        modifier = modifier,
        color = ObsidianBlack.copy(alpha = 0.55f),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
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
                style = MaterialTheme.typography.titleMedium,
                color = accentColor,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtext,
                style = MaterialTheme.typography.labelSmall,
                color = MutedSlate,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ChartLegendItem(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = SteelSlate
        )
    }
}

@Composable
private fun RechartsDualAxisCanvas(
    days: List<DailyTelemetryEntity>,
    selectedIndex: Int,
    animProgress: Float,
    onSelectDay: (Int) -> Unit
) {
    val maxStudyMin = remember(days) {
        max(120f, (days.maxOfOrNull { it.studyDurationMinutes } ?: 120).toFloat() * 1.15f)
    }
    val maxViolations = remember(days) {
        max(5, (days.maxOfOrNull { it.focusViolationCount } ?: 5) + 1)
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(210.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(ObsidianBlack.copy(alpha = 0.65f))
            .padding(horizontal = 14.dp, vertical = 16.dp)
            .pointerInput(days.size) {
                detectTapGestures { tapOffset ->
                    if (days.isNotEmpty() && size.width > 0) {
                        val slotWidth = size.width.toFloat() / days.size
                        val tappedIdx = (tapOffset.x / slotWidth).toInt().coerceIn(0, days.lastIndex)
                        onSelectDay(tappedIdx)
                    }
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val chartWidth = size.width
            val chartHeight = size.height
            if (days.isEmpty() || chartWidth <= 0f || chartHeight <= 0f) return@Canvas

            val dashEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
            val horizontalLines = 4
            for (i in 0..horizontalLines) {
                val y = chartHeight * (i.toFloat() / horizontalLines)
                drawLine(
                    color = BorderHairline.copy(alpha = 0.5f),
                    start = Offset(0f, y),
                    end = Offset(chartWidth, y),
                    strokeWidth = 1.dp.toPx(),
                    pathEffect = if (i < horizontalLines) dashEffect else null
                )
            }

            val slotWidth = chartWidth / days.size
            val barWidth = (slotWidth * 0.42f).coerceAtMost(32.dp.toPx())

            if (selectedIndex in days.indices) {
                val highlightCenterX = slotWidth * selectedIndex + slotWidth / 2f
                drawRoundRect(
                    color = FreeCyan.copy(alpha = 0.08f),
                    topLeft = Offset(highlightCenterX - slotWidth * 0.44f, 0f),
                    size = Size(slotWidth * 0.88f, chartHeight),
                    cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx())
                )
            }

            // 1. Draw Rounded Study Duration Bars
            days.forEachIndexed { idx, day ->
                val centerX = slotWidth * idx + slotWidth / 2f
                val normalizedHeight = (day.studyDurationMinutes.toFloat() / maxStudyMin).coerceIn(0.04f, 1f) * animProgress
                val barHeight = chartHeight * normalizedHeight
                val topY = chartHeight - barHeight
                val isSelected = idx == selectedIndex

                val barBrush = Brush.verticalGradient(
                    colors = if (isSelected) {
                        listOf(FreeGreen, FreeCyan)
                    } else {
                        listOf(FreeCyan.copy(alpha = 0.85f), RoyalViolet.copy(alpha = 0.45f))
                    },
                    startY = topY,
                    endY = chartHeight
                )

                drawRoundRect(
                    brush = barBrush,
                    topLeft = Offset(centerX - barWidth / 2f, topY),
                    size = Size(barWidth, barHeight),
                    cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                )
            }

            // 2. Smooth Spline Curve for Focus Violations
            val violationCoords = days.mapIndexed { idx, day ->
                val centerX = slotWidth * idx + slotWidth / 2f
                val normViolation = (day.focusViolationCount.toFloat() / maxViolations.toFloat()).coerceIn(0f, 1f) * animProgress
                val y = chartHeight - (chartHeight * 0.82f * normViolation) - chartHeight * 0.08f
                Offset(centerX, y)
            }

            if (violationCoords.size >= 2) {
                val linePath = Path().apply {
                    moveTo(violationCoords.first().x, violationCoords.first().y)
                    for (i in 0 until violationCoords.size - 1) {
                        val curr = violationCoords[i]
                        val next = violationCoords[i + 1]
                        val controlX1 = (curr.x + next.x) / 2f
                        val controlY1 = curr.y
                        val controlX2 = (curr.x + next.x) / 2f
                        val controlY2 = next.y
                        cubicTo(controlX1, controlY1, controlX2, controlY2, next.x, next.y)
                    }
                }

                val fillPath = Path().apply {
                    addPath(linePath)
                    lineTo(violationCoords.last().x, chartHeight)
                    lineTo(violationCoords.first().x, chartHeight)
                    close()
                }
                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            LockdownRedBright.copy(alpha = 0.22f),
                            Color.Transparent
                        ),
                        startY = 0f,
                        endY = chartHeight
                    )
                )

                drawPath(
                    path = linePath,
                    color = LockdownRedBright,
                    style = Stroke(width = 2.8.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            violationCoords.forEachIndexed { idx, offset ->
                val isSelected = idx == selectedIndex
                drawCircle(
                    color = ObsidianBlack,
                    radius = if (isSelected) 6.dp.toPx() else 4.5.dp.toPx(),
                    center = offset
                )
                drawCircle(
                    color = if (days[idx].focusViolationCount == 0) FreeGreen else LockdownRedBright,
                    radius = if (isSelected) 4.5.dp.toPx() else 3.dp.toPx(),
                    center = offset
                )
            }
        }
    }
}

@Composable
private fun HabitMonitorTelemetryCard(
    habit: HabitEntity,
    todayEpoch: Long,
    onCheckIn: () -> Unit,
    onSimulateMissedDayReset: () -> Unit
) {
    val checkedInToday = habit.lastCompletedEpochDay == todayEpoch
    val progressFraction = (habit.currentStreakDay / 20f).coerceIn(0f, 1f)
    val activePhase = habit.activePhaseForNextDay()

    val statusColor = when {
        checkedInToday -> FreeGreen
        habit.currentStreakDay >= 10 -> FreeCyan
        else -> WarningAmber
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("habit_monitor_card_${habit.id}"),
        color = BunkerSurface,
        shape = RoundedCornerShape(20.dp),
        shadowElevation = 3.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, statusColor.copy(alpha = 0.28f), RoundedCornerShape(20.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = habit.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = TerminalWhite,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Surface(
                            color = statusColor.copy(alpha = 0.15f),
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = if (checkedInToday) "✓ Done" else "Pending",
                                style = MaterialTheme.typography.labelSmall,
                                color = statusColor,
                                fontWeight = FontWeight.Bold,
                                softWrap = false,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = "${activePhase.phaseName} • ${activePhase.dailyActionPlan}",
                        style = MaterialTheme.typography.bodySmall,
                        color = SteelSlate,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                // 1-Tap Check-In / Toggle Button (HabitKit style!)
                Button(
                    onClick = onCheckIn,
                    modifier = Modifier.testTag("habit_monitor_checkin_${habit.id}"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (checkedInToday) FreeGreen else ElevatedBunker,
                        contentColor = if (checkedInToday) ObsidianBlack else TerminalWhite
                    ),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = if (checkedInToday) ObsidianBlack else FreeGreen,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "${habit.currentStreakDay}/20d",
                        style = MaterialTheme.typography.labelMedium,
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
                    .height(6.dp)
                    .clip(RoundedCornerShape(50)),
                color = statusColor,
                trackColor = ElevatedBunker
            )
        }
    }
}
