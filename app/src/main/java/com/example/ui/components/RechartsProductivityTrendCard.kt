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
            label = "Study Hours",
            centerValue = String.format(Locale.US, "%.1fh", totalWeekHours),
            fraction = (totalWeekHours / 21f).coerceIn(0.08f, 1f) * animProgress,
            primaryColor = FreeCyan,
            secondaryColor = RoyalViolet
        )
        RadialCyberGaugeCard(
            modifier = Modifier.weight(1f),
            label = "Focus Score",
            centerValue = "$focusIntegrityScore%",
            fraction = (focusIntegrityScore / 100f).coerceIn(0.08f, 1f) * animProgress,
            primaryColor = if (totalWeekViolations == 0) FreeGreen else WarningAmber,
            secondaryColor = FreeCyan
        )
        RadialCyberGaugeCard(
            modifier = Modifier.weight(1f),
            label = "Habit Streak",
            centerValue = String.format(Locale.US, "%.0fd", avgHabitStreak),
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
    fraction: Float,
    primaryColor: Color,
    secondaryColor: Color
) {
    TeOledWell(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier.size(60.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val stroke = 5.dp.toPx()
                    drawArc(
                        color = ElevatedBunker,
                        startAngle = 150f,
                        sweepAngle = 240f,
                        useCenter = false,
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = primaryColor,
                        startAngle = 150f,
                        sweepAngle = 240f * fraction.coerceIn(0f, 1f),
                        useCenter = false,
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                }
                Text(
                    text = centerValue,
                    fontFamily = com.example.ui.theme.SpaceGroteskFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = TerminalWhite,
                    softWrap = false,
                    maxLines = 1
                )
            }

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
            // 1. Clean Material 3 Header + "+57m" Action Chip
            ProfessionalSectionHeader(
                title = "Weekly Focus Activity",
                infoText = "Daily study minutes are shown as vertical columns, with the soft line tracking your daily Focus Score % and the dashed line marking your 180m daily goal.",
                leadingIcon = Icons.Default.AutoGraph,
                accentColor = FreeCyan,
                trailingContent = {
                    if (onLogCompleted57mBlock != null) {
                        Surface(
                            color = ElevatedBunker,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .border(1.dp, BorderHairline, RoundedCornerShape(10.dp))
                                .clickable(onClick = onLogCompleted57mBlock)
                                .testTag("btn_log_57m_study_block")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = "Log 57m Block",
                                    tint = FreeCyan,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "57m",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TerminalWhite
                                )
                            }
                        }
                    }
                }
            )

            // 2. Clean Minimalist Weekly Activity Bar & Trend Canvas
            RechartsFocusOverlayCanvas(
                days = days,
                selectedIndex = selectedIndex,
                animProgress = animProgress,
                onSelectDay = onSelectDay
            )

            // 3. Clean 7-Day Selector Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                days.forEachIndexed { idx, day ->
                    val isSelected = idx == selectedIndex
                    val cleanLabel = day.dayShortLabel

                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .border(
                                width = 1.dp,
                                color = if (isSelected) FreeCyan.copy(alpha = 0.65f) else BorderHairline,
                                shape = RoundedCornerShape(10.dp)
                            )
                            .clickable { onSelectDay(idx) }
                            .testTag("chart_day_selector_$idx"),
                        color = if (isSelected) FreeCyan.copy(alpha = 0.14f) else ElevatedBunker,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 7.dp, horizontal = 2.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = cleanLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isSelected) TerminalWhite else SteelSlate,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                maxLines = 1,
                                softWrap = false
                            )
                            Text(
                                text = "${day.studyDurationMinutes}m",
                                fontFamily = com.example.ui.theme.JetBrainsMonoFontFamily,
                                color = if (isSelected) FreeCyan else SteelSlate,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }

            // 4. Clean Single-Line Summary Footer
            if (selectedDay != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(com.example.ui.theme.TeRecessedTrack)
                        .border(1.dp, BorderHairline, RoundedCornerShape(10.dp))
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${selectedDay.dayShortLabel} · ${selectedDay.dateIso}",
                        style = MaterialTheme.typography.labelMedium,
                        color = TerminalWhite
                    )
                    Text(
                        text = "${selectedDay.studyDurationMinutes}m · ${selectedDay.pagesReadCount} pages · $selectedFocusScore%",
                        fontFamily = com.example.ui.theme.JetBrainsMonoFontFamily,
                        fontSize = 11.sp,
                        color = FreeCyan,
                        fontWeight = FontWeight.SemiBold
                    )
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
                .size(8.dp)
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
private fun RechartsFocusOverlayCanvas(
    days: List<DailyTelemetryEntity>,
    selectedIndex: Int,
    animProgress: Float,
    onSelectDay: (Int) -> Unit
) {
    val maxStudyMin = remember(days) {
        max(220f, (days.maxOfOrNull { it.studyDurationMinutes } ?: 180).toFloat() * 1.18f)
    }
    val trackBg = com.example.ui.theme.TeRecessedTrack
    val gridColor = BorderHairline
    val primaryBar = FreeCyan
    val scoreLineColor = FreeGreen

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(190.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(trackBg)
            .border(1.dp, gridColor, RoundedCornerShape(12.dp))
            .padding(horizontal = 14.dp, vertical = 14.dp)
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

            val dashEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
            val gridSteps = 3
            for (i in 0..gridSteps) {
                val y = chartHeight * (i.toFloat() / gridSteps)
                drawLine(
                    color = gridColor.copy(alpha = 0.65f),
                    start = Offset(0f, y),
                    end = Offset(chartWidth, y),
                    strokeWidth = 1.dp.toPx(),
                    pathEffect = if (i < gridSteps) dashEffect else null
                )
            }

            // Subtle 180m Daily Goal Reference Line
            val targetLineY = chartHeight * (1f - (180f / maxStudyMin).coerceIn(0.1f, 0.92f))
            drawLine(
                color = WarningAmber.copy(alpha = 0.45f),
                start = Offset(0f, targetLineY),
                end = Offset(chartWidth, targetLineY),
                strokeWidth = 1.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
            )

            val slotWidth = chartWidth / days.size
            val barWidth = (slotWidth * 0.42f).coerceAtMost(24.dp.toPx())

            // Clean Rounded Bar Columns in Single Muted Primary Accent
            days.forEachIndexed { idx, day ->
                val centerX = slotWidth * idx + slotWidth / 2f
                val normalizedRatio = (day.studyDurationMinutes.toFloat() / maxStudyMin)
                    .coerceIn(0.05f, 1f) * animProgress
                val barHeight = (chartHeight * normalizedRatio).coerceAtLeast(6.dp.toPx())
                val isSelected = idx == selectedIndex

                drawRoundRect(
                    color = if (isSelected) primaryBar else primaryBar.copy(alpha = 0.34f),
                    topLeft = Offset(centerX - barWidth / 2f, chartHeight - barHeight),
                    size = Size(barWidth, barHeight),
                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                )
            }

            // Smooth Focus Score % Overlay Line
            val focusScoreCoords = days.mapIndexed { idx, day ->
                val centerX = slotWidth * idx + slotWidth / 2f
                val focusScore = computeDailyFocusScore(day)
                val normScore = (focusScore / 100f).coerceIn(0.08f, 1f) * animProgress
                val y = chartHeight - (chartHeight * 0.84f * normScore) - chartHeight * 0.08f
                Offset(centerX, y)
            }

            if (focusScoreCoords.size >= 2) {
                val tracePath = Path().apply {
                    moveTo(focusScoreCoords.first().x, focusScoreCoords.first().y)
                    for (i in 0 until focusScoreCoords.size - 1) {
                        val current = focusScoreCoords[i]
                        val next = focusScoreCoords[i + 1]
                        val midX = (current.x + next.x) / 2f
                        cubicTo(midX, current.y, midX, next.y, next.x, next.y)
                    }
                }
                drawPath(
                    path = tracePath,
                    color = scoreLineColor.copy(alpha = 0.85f),
                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            // Crisp Circular Data Points
            focusScoreCoords.forEachIndexed { idx, pt ->
                val isSelected = idx == selectedIndex
                drawCircle(
                    color = trackBg,
                    radius = if (isSelected) 5.5.dp.toPx() else 3.5.dp.toPx(),
                    center = pt
                )
                drawCircle(
                    color = if (isSelected) TerminalWhite else scoreLineColor,
                    radius = if (isSelected) 4.dp.toPx() else 2.5.dp.toPx(),
                    center = pt
                )
            }
        }
    }
}
