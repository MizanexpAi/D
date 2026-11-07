package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoGraph
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import com.example.ui.theme.BorderHairline
import com.example.ui.theme.BunkerSurface
import com.example.ui.theme.ElevatedBunker
import com.example.ui.theme.FreeCyan
import com.example.ui.theme.FreeGreen
import com.example.ui.theme.LockdownRedBright
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.RoyalViolet
import com.example.ui.theme.SteelSlate
import com.example.ui.theme.TerminalWhite
import com.example.ui.theme.WarningAmber
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Computes a daily Focus Score (0..100) from study duration, target duration,
 * completed 57m cycles, habits, and focus violations.
 */
fun computeDailyFocusScore(day: DailyTelemetryEntity): Int {
    val durationRatio = (day.studyDurationMinutes.toFloat() / day.targetDurationMinutes.coerceAtLeast(60).toFloat())
        .coerceIn(0f, 1.15f)
    val baseScore = durationRatio * 68f
    val cycleBonus = (day.deepWorkCyclesCompleted * 6f).coerceAtMost(20f)
    val habitBonus = (day.habitsCompletedCount * 5f).coerceAtMost(12f)
    val violationPenalty = day.focusViolationCount * 8f
    return (baseScore + cycleBonus + habitBonus - violationPenalty).roundToInt().coerceIn(15, 100)
}

/**
 * Replaces raw text stats with 3 high-contrast Radial Cyber Arc Gauges
 * (Study Volume, Focus Purity %, and 20-Day Streak Velocity).
 */
@Composable
fun CyberRadialStatsRow(
    totalWeekHours: Float,
    focusIntegrityScore: Int,
    avgHabitStreak: Float,
    totalWeekViolations: Int,
    animProgress: Float,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .testTag("cyber_radial_stats_row"),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        RadialCyberGaugeCard(
            modifier = Modifier.weight(1f),
            label = "Study Volume",
            centerValue = String.format(Locale.US, "%.1fh", totalWeekHours),
            subLabel = "Target 21h",
            fraction = (totalWeekHours / 21f).coerceIn(0.08f, 1f) * animProgress,
            primaryColor = FreeCyan,
            secondaryColor = RoyalViolet
        )
        RadialCyberGaugeCard(
            modifier = Modifier.weight(1f),
            label = "Focus Purity",
            centerValue = "$focusIntegrityScore%",
            subLabel = if (totalWeekViolations == 0) "Zero Alerts" else "$totalWeekViolations Alerts",
            fraction = (focusIntegrityScore / 100f).coerceIn(0.08f, 1f) * animProgress,
            primaryColor = if (totalWeekViolations == 0) FreeGreen else WarningAmber,
            secondaryColor = FreeCyan
        )
        RadialCyberGaugeCard(
            modifier = Modifier.weight(1f),
            label = "Streak Pace",
            centerValue = String.format(Locale.US, "%.1fd", avgHabitStreak),
            subLabel = "20d Target",
            fraction = (avgHabitStreak / 20f).coerceIn(0.08f, 1f) * animProgress,
            primaryColor = FreeGreen,
            secondaryColor = WarningAmber
        )
    }
}

@Composable
private fun RadialCyberGaugeCard(
    modifier: Modifier = Modifier,
    label: String,
    centerValue: String,
    subLabel: String,
    fraction: Float,
    primaryColor: Color,
    secondaryColor: Color
) {
    Surface(
        modifier = modifier,
        color = ObsidianBlack.copy(alpha = 0.65f),
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, primaryColor.copy(alpha = 0.3f), RoundedCornerShape(18.dp))
                .padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier.size(64.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val stroke = 6.dp.toPx()
                    // 240-degree open gauge arc
                    drawArc(
                        color = ElevatedBunker,
                        startAngle = 150f,
                        sweepAngle = 240f,
                        useCenter = false,
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                    drawArc(
                        brush = Brush.sweepGradient(
                            listOf(primaryColor, secondaryColor, primaryColor)
                        ),
                        startAngle = 150f,
                        sweepAngle = 240f * fraction.coerceIn(0f, 1f),
                        useCenter = false,
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                }
                Text(
                    text = centerValue,
                    style = MaterialTheme.typography.titleSmall,
                    color = TerminalWhite,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = primaryColor,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subLabel,
                style = MaterialTheme.typography.labelSmall,
                color = SteelSlate,
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Recharts-inspired Daily Productivity Trend Chart that overlays Focus Score (0-100% spline area curve)
 * against Study Duration (minutes gradient bars + target reference line), replacing raw text stats
 * with an interactive cyber data visual and floating HUD tooltip.
 */
@Composable
fun RechartsProductivityTrendCard(
    days: List<DailyTelemetryEntity>,
    selectedIndex: Int,
    onSelectDay: (Int) -> Unit,
    onLogCompleted57mBlock: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var chartVisible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        chartVisible = true
    }
    val animProgress by animateFloatAsState(
        targetValue = if (chartVisible) 1f else 0f,
        animationSpec = tween(durationMillis = 900, easing = FastOutSlowInEasing),
        label = "rechartsOverlayAnim"
    )

    val selectedDay = days.getOrNull(selectedIndex) ?: days.lastOrNull()
    val selectedFocusScore = selectedDay?.let { computeDailyFocusScore(it) } ?: 85

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("recharts_weekly_chart_card"),
        color = BunkerSurface,
        shape = RoundedCornerShape(24.dp),
        shadowElevation = 8.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            FreeCyan.copy(alpha = 0.08f),
                            BunkerSurface,
                            ObsidianBlack.copy(alpha = 0.9f)
                        )
                    )
                )
                .border(1.dp, FreeCyan.copy(alpha = 0.38f), RoundedCornerShape(24.dp))
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Header + "+57m Session" Action Pill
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
                            imageVector = Icons.Default.AutoGraph,
                            contentDescription = null,
                            tint = FreeCyan,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Daily Productivity Trend",
                            style = MaterialTheme.typography.titleMedium,
                            color = TerminalWhite,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Focus Score % overlaid on Study Duration (mins)",
                            style = MaterialTheme.typography.bodySmall,
                            color = SteelSlate
                        )
                    }
                }

                if (onLogCompleted57mBlock != null) {
                    Button(
                        onClick = onLogCompleted57mBlock,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = FreeCyan.copy(alpha = 0.18f),
                            contentColor = FreeCyan
                        ),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("btn_log_57m_study_block")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "+57m Session",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // 2. Recharts Legend Pills (Study Duration Bars + Focus Score Spline + 180m Goal Line)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LegendPill(color = FreeCyan, label = "Study Duration (m)")
                    LegendPill(color = FreeGreen, label = "Focus Score (%)")
                    LegendPill(color = WarningAmber, label = "180m Goal")
                }
            }

            // 3. Interactive Recharts Dual-Overlay Canvas (Study Duration Bars + Focus Score Area Spline + Crosshair)
            RechartsFocusOverlayCanvas(
                days = days,
                selectedIndex = selectedIndex,
                animProgress = animProgress,
                onSelectDay = onSelectDay
            )

            // 4. Interactive Day Selector Pills with Mini Focus Score Ring Indicator
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                days.forEachIndexed { idx, day ->
                    val isSelected = idx == selectedIndex
                    val dayScore = computeDailyFocusScore(day)
                    val cleanLabel = day.dayShortLabel.lowercase()
                        .replaceFirstChar { it.titlecase(Locale.US) }
                    val dotColor = when {
                        dayScore >= 85 -> FreeGreen
                        dayScore >= 65 -> FreeCyan
                        else -> WarningAmber
                    }

                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSelectDay(idx) }
                            .testTag("chart_day_selector_$idx"),
                        color = if (isSelected) FreeCyan.copy(alpha = 0.2f) else Color.Transparent,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = cleanLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isSelected) FreeCyan else SteelSlate,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "$dayScore%",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isSelected) FreeGreen else dotColor.copy(alpha = 0.8f),
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // 5. Sleek Cyber HUD Tooltip Visual (Replaces Raw Text Summary with Visual Progress Bars & Score Ring)
            if (selectedDay != null) {
                val durationTargetProgress = (selectedDay.studyDurationMinutes.toFloat() /
                    selectedDay.targetDurationMinutes.coerceAtLeast(60).toFloat()).coerceIn(0f, 1f)
                val focusScoreProgress = (selectedFocusScore / 100f).coerceIn(0f, 1f)

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = ObsidianBlack.copy(alpha = 0.78f),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, FreeCyan.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Mini Focus Score Radial Ring for Selected Day
                        Box(
                            modifier = Modifier.size(58.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val sw = 5.5.dp.toPx()
                                drawArc(
                                    color = ElevatedBunker,
                                    startAngle = -90f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    style = Stroke(width = sw, cap = StrokeCap.Round)
                                )
                                drawArc(
                                    brush = Brush.sweepGradient(listOf(FreeGreen, FreeCyan, FreeGreen)),
                                    startAngle = -90f,
                                    sweepAngle = 360f * focusScoreProgress,
                                    useCenter = false,
                                    style = Stroke(width = sw, cap = StrokeCap.Round)
                                )
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "$selectedFocusScore%",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = FreeGreen,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = "Focus",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SteelSlate,
                                    fontSize = 8.sp
                                )
                            }
                        }

                        // Visual Dual Overlay Bars for the Selected Day
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${selectedDay.dayShortLabel} • ${selectedDay.dateIso}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TerminalWhite,
                                    fontWeight = FontWeight.Bold
                                )
                                Surface(
                                    color = if (selectedDay.focusViolationCount == 0)
                                        FreeGreen.copy(alpha = 0.16f)
                                    else
                                        LockdownRedBright.copy(alpha = 0.16f),
                                    shape = RoundedCornerShape(50)
                                ) {
                                    Text(
                                        text = "${selectedDay.deepWorkCyclesCompleted}× 57m • ${selectedDay.focusViolationCount} Alerts",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selectedDay.focusViolationCount == 0) FreeGreen else LockdownRedBright,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }

                            // Visual Bar 1: Study Duration vs Target
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Study Duration",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SteelSlate,
                                        fontSize = 10.sp
                                    )
                                    Text(
                                        text = "${selectedDay.studyDurationMinutes}m / ${selectedDay.targetDurationMinutes}m",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = FreeCyan,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { durationTargetProgress },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(50)),
                                    color = FreeCyan,
                                    trackColor = ElevatedBunker
                                )
                            }

                            // Visual Bar 2: Focus Score Overlay
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Focus Score Overlay",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SteelSlate,
                                        fontSize = 10.sp
                                    )
                                    Text(
                                        text = "$selectedFocusScore / 100 pts • ${selectedDay.pagesReadCount}p read",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = FreeGreen,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { focusScoreProgress },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(50)),
                                    color = FreeGreen,
                                    trackColor = ElevatedBunker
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
private fun LegendPill(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(9.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = SteelSlate,
            fontSize = 10.sp
        )
    }
}

@Composable
private fun RechartsFocusOverlayCanvas(
    days: List<DailyTelemetryEntity>,
    selectedIndex: Int,
    animProgress: Float,
    onSelectDay: (Int) -> Unit
) {
    val maxStudyMin = remember(days) {
        max(220f, (days.maxOfOrNull { it.studyDurationMinutes } ?: 180).toFloat() * 1.18f)
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(220.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(ObsidianBlack.copy(alpha = 0.8f))
            .border(1.dp, BorderHairline.copy(alpha = 0.7f), RoundedCornerShape(18.dp))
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
            .pointerInput(days.size) {
                detectHorizontalDragGestures { change, _ ->
                    if (days.isNotEmpty() && size.width > 0) {
                        val slotWidth = size.width.toFloat() / days.size
                        val draggedIdx = (change.position.x / slotWidth).toInt().coerceIn(0, days.lastIndex)
                        onSelectDay(draggedIdx)
                    }
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val chartWidth = size.width
            val chartHeight = size.height
            if (days.isEmpty() || chartWidth <= 0f || chartHeight <= 0f) return@Canvas

            val dashEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
            val gridSteps = 4
            for (i in 0..gridSteps) {
                val y = chartHeight * (i.toFloat() / gridSteps)
                drawLine(
                    color = BorderHairline.copy(alpha = 0.45f),
                    start = Offset(0f, y),
                    end = Offset(chartWidth, y),
                    strokeWidth = 1.dp.toPx(),
                    pathEffect = if (i < gridSteps) dashEffect else null
                )
            }

            // Target 180m Study Duration Reference Line (Amber Dashed)
            val targetLineY = chartHeight * (1f - (180f / maxStudyMin).coerceIn(0.1f, 0.92f))
            drawLine(
                color = WarningAmber.copy(alpha = 0.55f),
                start = Offset(0f, targetLineY),
                end = Offset(chartWidth, targetLineY),
                strokeWidth = 1.2.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
            )

            val slotWidth = chartWidth / days.size
            val barWidth = (slotWidth * 0.44f).coerceAtMost(32.dp.toPx())

            // Recharts Active Day Crosshair Column + Vertical Laser Line
            if (selectedIndex in days.indices) {
                val highlightCenterX = slotWidth * selectedIndex + slotWidth / 2f
                drawRoundRect(
                    color = FreeCyan.copy(alpha = 0.08f),
                    topLeft = Offset(highlightCenterX - slotWidth * 0.44f, 0f),
                    size = Size(slotWidth * 0.88f, chartHeight),
                    cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx())
                )
                drawLine(
                    color = FreeCyan.copy(alpha = 0.45f),
                    start = Offset(highlightCenterX, 0f),
                    end = Offset(highlightCenterX, chartHeight),
                    strokeWidth = 1.5.dp.toPx(),
                    pathEffect = dashEffect
                )
            }

            // 1. Study Duration Composed Bars (Left Axis)
            days.forEachIndexed { idx, day ->
                val centerX = slotWidth * idx + slotWidth / 2f
                val normalizedHeight = (day.studyDurationMinutes.toFloat() / maxStudyMin)
                    .coerceIn(0.05f, 1f) * animProgress
                val barHeight = chartHeight * normalizedHeight
                val topY = chartHeight - barHeight
                val isSelected = idx == selectedIndex

                val barBrush = Brush.verticalGradient(
                    colors = if (isSelected) {
                        listOf(FreeCyan, RoyalViolet.copy(alpha = 0.85f))
                    } else {
                        listOf(FreeCyan.copy(alpha = 0.65f), RoyalViolet.copy(alpha = 0.3f))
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

            // 2. Focus Score (0-100%) Overlay Spline & Glowing Area (Right Axis)
            val focusScoreCoords = days.mapIndexed { idx, day ->
                val centerX = slotWidth * idx + slotWidth / 2f
                val focusScore = computeDailyFocusScore(day)
                val normScore = (focusScore / 100f).coerceIn(0.08f, 1f) * animProgress
                val y = chartHeight - (chartHeight * 0.86f * normScore) - chartHeight * 0.06f
                Offset(centerX, y)
            }

            if (focusScoreCoords.size >= 2) {
                val splinePath = Path().apply {
                    moveTo(focusScoreCoords.first().x, focusScoreCoords.first().y)
                    for (i in 0 until focusScoreCoords.size - 1) {
                        val curr = focusScoreCoords[i]
                        val next = focusScoreCoords[i + 1]
                        val controlX1 = (curr.x + next.x) / 2f
                        val controlY1 = curr.y
                        val controlX2 = (curr.x + next.x) / 2f
                        val controlY2 = next.y
                        cubicTo(controlX1, controlY1, controlX2, controlY2, next.x, next.y)
                    }
                }

                val areaPath = Path().apply {
                    addPath(splinePath)
                    lineTo(focusScoreCoords.last().x, chartHeight)
                    lineTo(focusScoreCoords.first().x, chartHeight)
                    close()
                }

                drawPath(
                    path = areaPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            FreeGreen.copy(alpha = 0.30f),
                            FreeCyan.copy(alpha = 0.10f),
                            Color.Transparent
                        ),
                        startY = 0f,
                        endY = chartHeight
                    )
                )

                drawPath(
                    path = splinePath,
                    brush = Brush.horizontalGradient(
                        listOf(FreeCyan, FreeGreen, FreeCyan)
                    ),
                    style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            // 3. Data Nodes on Focus Score Spline
            focusScoreCoords.forEachIndexed { idx, pt ->
                val isSelected = idx == selectedIndex
                val hasViolations = days[idx].focusViolationCount > 0
                if (isSelected) {
                    drawCircle(
                        color = FreeGreen.copy(alpha = 0.28f),
                        radius = 11.dp.toPx(),
                        center = pt
                    )
                }
                drawCircle(
                    color = ObsidianBlack,
                    radius = if (isSelected) 6.5.dp.toPx() else 5.dp.toPx(),
                    center = pt
                )
                drawCircle(
                    color = if (hasViolations) WarningAmber else FreeGreen,
                    radius = if (isSelected) 4.8.dp.toPx() else 3.5.dp.toPx(),
                    center = pt
                )
            }
        }
    }
}
