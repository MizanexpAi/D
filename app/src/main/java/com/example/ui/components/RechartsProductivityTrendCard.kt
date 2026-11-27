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
    Surface(
        modifier = modifier,
        color = ObsidianBlack.copy(alpha = 0.65f),
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, primaryColor.copy(alpha = 0.28f), RoundedCornerShape(18.dp))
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
                    fontWeight = FontWeight.ExtraBold,
                    softWrap = false,
                    maxLines = 1
                )
            }

            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = primaryColor,
                fontWeight = FontWeight.Bold,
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
        shape = RoundedCornerShape(10.dp),
        shadowElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, BorderHairline, RoundedCornerShape(10.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Clean Header with `ⓘ` button + "+57m" Action Key
            ProfessionalSectionHeader(
                title = "7-DAY TELEMETRY // VU MATRIX",
                infoText = "Segmented LED columns display daily study duration (minutes), white step trace shows Focus Score %, and dashed line marks the 180m target.",
                leadingIcon = Icons.Default.AutoGraph,
                accentColor = FreeCyan,
                trailingContent = {
                    if (onLogCompleted57mBlock != null) {
                        Button(
                            onClick = onLogCompleted57mBlock,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ElevatedBunker,
                                contentColor = TerminalWhite
                            ),
                            shape = RoundedCornerShape(4.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier
                                .border(1.dp, BorderHairline, RoundedCornerShape(4.dp))
                                .testTag("btn_log_57m_study_block")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = null,
                                tint = FreeCyan,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = "57M",
                                fontFamily = com.example.ui.theme.JetBrainsMonoFontFamily,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            )

            // 2. Interactive Teenage Engineering Segmented VU-Meter Canvas
            RechartsFocusOverlayCanvas(
                days = days,
                selectedIndex = selectedIndex,
                animProgress = animProgress,
                onSelectDay = onSelectDay
            )

            // 3. Teenage Engineering 7-Key Sequencer Day Selector Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                days.forEachIndexed { idx, day ->
                    val isSelected = idx == selectedIndex
                    val dayLedColor = com.example.ui.theme.prismaticColorForIndex(idx)
                    val cleanLabel = day.dayShortLabel.uppercase(Locale.US)

                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .border(
                                width = 1.dp,
                                color = if (isSelected) TerminalWhite else BorderHairline,
                                shape = RoundedCornerShape(4.dp)
                            )
                            .clickable { onSelectDay(idx) }
                            .testTag("chart_day_selector_$idx"),
                        color = if (isSelected) ElevatedBunker else ObsidianBlack,
                        shape = RoundedCornerShape(4.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(5.dp)
                                    .clip(CircleShape)
                                    .background(if (isSelected) dayLedColor else dayLedColor.copy(alpha = 0.45f))
                            )
                            Text(
                                text = cleanLabel,
                                fontFamily = com.example.ui.theme.JetBrainsMonoFontFamily,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isSelected) TerminalWhite else SteelSlate,
                                fontSize = 9.5.sp,
                                fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold
                            )
                            Text(
                                text = "${day.studyDurationMinutes}M",
                                fontFamily = com.example.ui.theme.JetBrainsMonoFontFamily,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isSelected) dayLedColor else SteelSlate,
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // 4. Single-Line Swiss Technical Telemetry Readout
            if (selectedDay != null) {
                val activeDayColor = com.example.ui.theme.prismaticColorForIndex(selectedIndex)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(4.dp))
                        .background(ObsidianBlack)
                        .border(1.dp, BorderHairline, RoundedCornerShape(4.dp))
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(activeDayColor)
                        )
                        Text(
                            text = "CH.0${selectedIndex + 1} // ${selectedDay.dayShortLabel.uppercase(Locale.US)} [${selectedDay.dateIso}]",
                            fontFamily = com.example.ui.theme.JetBrainsMonoFontFamily,
                            style = MaterialTheme.typography.labelSmall,
                            color = TerminalWhite,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = "${selectedDay.studyDurationMinutes}M • ${selectedDay.pagesReadCount}P • $selectedFocusScore%",
                        fontFamily = com.example.ui.theme.JetBrainsMonoFontFamily,
                        style = MaterialTheme.typography.labelSmall,
                        color = activeDayColor,
                        fontWeight = FontWeight.ExtraBold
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
    val spectrumColors = com.example.ui.theme.Prismatic7Colors

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(210.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(ObsidianBlack)
            .border(1.dp, BorderHairline, RoundedCornerShape(6.dp))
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
            val gridSteps = 4
            for (i in 0..gridSteps) {
                val y = chartHeight * (i.toFloat() / gridSteps)
                drawLine(
                    color = BorderHairline.copy(alpha = 0.65f),
                    start = Offset(0f, y),
                    end = Offset(chartWidth, y),
                    strokeWidth = 1.dp.toPx(),
                    pathEffect = if (i < gridSteps) dashEffect else null
                )
            }

            // Target 180m Study Duration Reference Line
            val targetLineY = chartHeight * (1f - (180f / maxStudyMin).coerceIn(0.1f, 0.92f))
            drawLine(
                color = WarningAmber.copy(alpha = 0.70f),
                start = Offset(0f, targetLineY),
                end = Offset(chartWidth, targetLineY),
                strokeWidth = 1.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 6f), 0f)
            )

            val slotWidth = chartWidth / days.size
            val barWidth = (slotWidth * 0.44f).coerceAtMost(28.dp.toPx())

            // Active Channel Column Highlight
            if (selectedIndex in days.indices) {
                val highlightCenterX = slotWidth * selectedIndex + slotWidth / 2f
                drawRect(
                    color = TerminalWhite.copy(alpha = 0.05f),
                    topLeft = Offset(highlightCenterX - slotWidth * 0.42f, 0f),
                    size = Size(slotWidth * 0.84f, chartHeight)
                )
                drawLine(
                    color = BorderHairline,
                    start = Offset(highlightCenterX, 0f),
                    end = Offset(highlightCenterX, chartHeight),
                    strokeWidth = 1.dp.toPx(),
                    pathEffect = dashEffect
                )
            }

            // 1. Teenage Engineering Segmented LED VU-Meter Columns (12 discrete LED blocks per day)
            val totalSegments = 12
            val segmentGap = 2.2.dp.toPx()
            val segmentHeight = ((chartHeight - (segmentGap * (totalSegments - 1))) / totalSegments).coerceAtLeast(3f)

            days.forEachIndexed { idx, day ->
                val centerX = slotWidth * idx + slotWidth / 2f
                val normalizedRatio = (day.studyDurationMinutes.toFloat() / maxStudyMin)
                    .coerceIn(0.06f, 1f) * animProgress
                val litSegments = (normalizedRatio * totalSegments).roundToInt().coerceIn(1, totalSegments)
                val isSelected = idx == selectedIndex
                val dayLedColor = spectrumColors[idx % spectrumColors.size]

                for (s in 0 until totalSegments) {
                    val segBottomY = chartHeight - s * (segmentHeight + segmentGap)
                    val segTopY = segBottomY - segmentHeight
                    val isLit = s < litSegments
                    val blockColor = when {
                        isLit && isSelected -> dayLedColor
                        isLit -> dayLedColor.copy(alpha = 0.72f)
                        else -> ElevatedBunker.copy(alpha = 0.65f)
                    }
                    drawRoundRect(
                        color = blockColor,
                        topLeft = Offset(centerX - barWidth / 2f, segTopY),
                        size = Size(barWidth, segmentHeight),
                        cornerRadius = CornerRadius(1.5.dp.toPx(), 1.5.dp.toPx())
                    )
                }
            }

            // 2. Crisp Monochrome White Technical Oscilloscope Line for Focus Score %
            val focusScoreCoords = days.mapIndexed { idx, day ->
                val centerX = slotWidth * idx + slotWidth / 2f
                val focusScore = computeDailyFocusScore(day)
                val normScore = (focusScore / 100f).coerceIn(0.08f, 1f) * animProgress
                val y = chartHeight - (chartHeight * 0.86f * normScore) - chartHeight * 0.06f
                Offset(centerX, y)
            }

            if (focusScoreCoords.size >= 2) {
                val tracePath = Path().apply {
                    moveTo(focusScoreCoords.first().x, focusScoreCoords.first().y)
                    for (i in 0 until focusScoreCoords.size - 1) {
                        val next = focusScoreCoords[i + 1]
                        lineTo(next.x, next.y)
                    }
                }
                drawPath(
                    path = tracePath,
                    color = TerminalWhite.copy(alpha = 0.85f),
                    style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Square)
                )
            }

            // 3. Square Hardware Nodes on Oscilloscope Line
            focusScoreCoords.forEachIndexed { idx, pt ->
                val isSelected = idx == selectedIndex
                val nodeColor = spectrumColors[idx % spectrumColors.size]
                val sq = if (isSelected) 7.dp.toPx() else 5.dp.toPx()
                drawRect(
                    color = ObsidianBlack,
                    topLeft = Offset(pt.x - sq / 2f - 1.dp.toPx(), pt.y - sq / 2f - 1.dp.toPx()),
                    size = Size(sq + 2.dp.toPx(), sq + 2.dp.toPx())
                )
                drawRect(
                    color = if (isSelected) TerminalWhite else nodeColor,
                    topLeft = Offset(pt.x - sq / 2f, pt.y - sq / 2f),
                    size = Size(sq, sq)
                )
            }
        }
    }
}
