package com.example.ui.screens

import android.content.Context
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoGraph
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Shield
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.example.ui.components.AnimeArtActionButton
import com.example.ui.components.AnimeEmblemType
import com.example.ui.components.AnimeFloatingParticlesOverlay
import com.example.ui.components.TeCreamHardwareButton
import com.example.ui.components.TeDotMatrixWaveformDisplay
import com.example.ui.components.TeDotProgressBar
import com.example.ui.components.TeHardwareChassisPanel
import com.example.ui.components.TeHardwarePillSwitch
import com.example.ui.components.TeHorizontalGroovedFader
import com.example.ui.components.TeMiniDotMatrixGrid
import com.example.ui.components.TeRotaryHardwareKnob
import com.example.ui.components.TeStepSequencerPadMatrix
import com.example.ui.components.TeVerticalGroovedFader
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.DailyTelemetryEntity
import com.example.data.HabitEntity
import com.example.service.CoraminFocusAccessibilityService
import com.example.ui.components.AnimeSystemWindowCard
import com.example.ui.theme.BorderHairline
import com.example.ui.theme.BunkerSurface
import com.example.ui.theme.DotMatrixFontFamily
import com.example.ui.theme.ElevatedBunker
import com.example.ui.theme.FreeCyan
import com.example.ui.theme.FreeGreen
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LockdownRed
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.RoyalViolet
import com.example.ui.theme.SteelSlate
import com.example.ui.theme.TeCreamKeycap
import com.example.ui.theme.TeCreamKeycapMuted
import com.example.ui.theme.TeKeycapInk
import com.example.ui.theme.TeModuleRim
import com.example.ui.theme.TeRecessedTrack
import com.example.ui.theme.TeSignalRed
import com.example.ui.theme.TeUnlitPad
import com.example.ui.theme.TechMonoFontFamily
import com.example.ui.theme.TerminalWhite
import com.example.ui.theme.WarningAmber
import java.time.LocalDate
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private data class HunterClassArchetype(
    val id: String,
    val title: String,
    val rankTag: String,
    val buffLabel: String,
    val primaryColor: Color
)

private val HUNTER_CLASSES: List<HunterClassArchetype>
    get() = listOf(
        HunterClassArchetype("monarch", "Shadow Monarch", "S-RANK", "+25% Deep Focus Seal Authority", FreeCyan),
        HunterClassArchetype("scholar", "Arcane Scholar", "S-RANK", "+20% Grimoire Reading Focus", RoyalViolet),
        HunterClassArchetype("ronin", "Cyber Ronin", "A-RANK", "Zero-Distraction Streak Guard", FreeGreen),
        HunterClassArchetype("alchemist", "Astral Alchemist", "S-RANK", "40Hz Gamma Resonance Mastery", WarningAmber)
    )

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
        animationSpec = tween(durationMillis = 750, easing = FastOutSlowInEasing),
        label = "statsProgress"
    )

    if (selectedSubTab != 0) {
        androidx.activity.compose.BackHandler {
            selectedSubTab = 0
        }
    }

    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("coramin_os_prefs", Context.MODE_PRIVATE) }
    var selectedClassIndex by remember {
        mutableIntStateOf(prefs.getInt("hunter_class_index", 0).coerceIn(0, HUNTER_CLASSES.lastIndex))
    }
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
    val wellbeingSnapshot = remember(todayActiveReadingSeconds, selectedSubTab) {
        CoraminFocusAccessibilityService.collectTodayWellbeingTelemetry(context)
    }
    val studyMinsToday = ((todayActiveReadingSeconds / 60L).toInt()).coerceAtLeast(
        sortedDays.lastOrNull()?.studyDurationMinutes ?: 0
    )

    val remMins = (remainingCycleSeconds / 60).coerceAtLeast(0)
    val remSecs = (remainingCycleSeconds % 60).coerceAtLeast(0)
    val cycleTimerText = String.format(Locale.US, "%02d:%02d", remMins, remSecs)

    val infiniteTransition = rememberInfiniteTransition(label = "animeMagicCircle")
    val outerRuneRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 16000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "outerRuneRotation"
    )
    val innerPulse by infiniteTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1700, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "innerPulse"
    )

    val activeArchetype = HUNTER_CLASSES[selectedClassIndex]
    val cycleFraction = (remainingCycleSeconds / (selectedPresetMins * 60f)).coerceIn(0.05f, 1f)
    var waveIntensityFader by remember { mutableFloatStateOf(0.84f) }
    var digitalThresholdFader by remember { mutableFloatStateOf(0.58f) }
    var audioGainFader by remember { mutableFloatStateOf(if (isFocusAmbiencePlaying) 0.78f else 0.42f) }
    val presetFaderValue = when (selectedPresetMins) {
        25 -> 0.25f
        90 -> 0.90f
        else -> 0.62f
    }
    var customSequencerToggles by remember { mutableStateOf<Set<Int>>(emptySet()) }

    val primaryHabit = habits.firstOrNull()
    val completedHabitsToday = habits.count { it.lastCompletedEpochDay == todayEpoch }
    val sequencerLitMask = remember(habits, goalMetDays, focusIntegrityScore, customSequencerToggles, cycleFraction) {
        val base = mutableSetOf<Int>()
        // Row 1 (0..9): Focus integrity + cycle blocks
        val row1Lit = (cycleFraction * 10f).roundToInt().coerceIn(2, 10)
        for (c in 0 until 10) {
            if (c < row1Lit && (c != 3 && c != 6 || row1Lit >= 9)) base.add(c)
        }
        // Row 2 (10..19): Active habit streak / check-in sequencer steps
        val streakSteps = ((avgHabitStreak / 20.0) * 10.0).roundToInt().coerceIn(3, 10)
        for (c in 0 until 10) {
            if (c < streakSteps && (c != 2 || completedHabitsToday > 0)) base.add(10 + c)
        }
        // Row 3 (20..29): 7-day consistency steps
        val goalSteps = ((goalMetDays / 7f) * 10f).roundToInt().coerceIn(4, 10)
        for (c in 0 until 10) {
            if (c < goalSteps && (c != 4 || goalMetDays >= 6)) base.add(20 + c)
        }
        // Apply user tactile pad toggles
        customSequencerToggles.forEach { idx ->
            if (base.contains(idx)) base.remove(idx) else base.add(idx)
        }
        base.toSet()
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .testTag("analytics_habit_monitor_screen"),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // =========================================================================
        // MODULE 1: OP-M1 MASTER HARDWARE SYNTH & FOCUS TELEMETRY CONSOLE
        // =========================================================================
        item {
            TeHardwareChassisPanel(
                showRedLed = true,
                ledColor = if (isHardLockActive || is57mLockActive) TeSignalRed else TeCreamKeycapMuted
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 14.dp, top = 11.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Header row: OP-M1 (Dot-Matrix) ... STATUS [pill switch] 057
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "OP-M1",
                                fontFamily = DotMatrixFontFamily,
                                color = TerminalWhite,
                                fontWeight = FontWeight.Normal,
                                fontSize = 18.sp,
                                letterSpacing = 1.4.sp
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Text(
                                text = "STATUS",
                                fontFamily = TechMonoFontFamily,
                                color = SteelSlate,
                                fontSize = 8.5.sp,
                                letterSpacing = 0.8.sp
                            )
                            TeHardwarePillSwitch(
                                checked = is57mLockActive || isHardLockActive,
                                onCheckedChange = { onQuickStart57_3Timer() },
                                width = 36.dp,
                                height = 16.dp
                            )
                            Text(
                                text = String.format(Locale.US, "%03d", selectedPresetMins),
                                fontFamily = DotMatrixFontFamily,
                                color = TerminalWhite,
                                fontSize = 15.sp,
                                letterSpacing = 1.sp
                            )
                        }
                    }

                    // Micro-legend right aligned above waveform matching OP-M1 faceplate
                    Text(
                        text = if (isHardLockActive) {
                            "LOCKDOWN ACTIVE // $hardLockLabel"
                        } else {
                            "CORAMIN ACOUSTIC FOCUS SYNTHESIZER // SEALED:$blockedAppsCount"
                        },
                        fontFamily = TechMonoFontFamily,
                        color = SteelSlate.copy(alpha = 0.72f),
                        fontSize = 7.5.sp,
                        letterSpacing = 0.7.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Centerpiece Row: Dot-Matrix Waveform Display + 2 Vertical 3D Grooved Metallic Faders
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            TeDotMatrixWaveformDisplay(
                                intensity = (waveIntensityFader * (0.65f + 0.35f * cycleFraction)).coerceIn(0.25f, 1f),
                                isAnimated = isFocusAmbiencePlaying || is57mLockActive,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(106.dp)
                                    .clickable { onToggleFocusAmbience() }
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "CH.${selectedPresetMins}M // 40HZ ${if (isFocusAmbiencePlaying) "ON" else "OFF"} // ${cycleTimerText}",
                                    fontFamily = TechMonoFontFamily,
                                    color = SteelSlate.copy(alpha = 0.85f),
                                    fontSize = 7.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "CTRL",
                                    fontFamily = TechMonoFontFamily,
                                    color = TeCreamKeycapMuted,
                                    fontSize = 8.sp
                                )
                            }
                        }

                        // Right-hand Twin 3D Grooved Metallic Vertical Faders
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            TeVerticalGroovedFader(
                                value = presetFaderValue,
                                label = "OUT",
                                height = 104.dp,
                                onValueChange = { v ->
                                    val nextMins = when {
                                        v < 0.38f -> 25
                                        v > 0.74f -> 90
                                        else -> 57
                                    }
                                    if (nextMins != selectedPresetMins) {
                                        selectedPresetMins = nextMins
                                        prefs.edit().putInt("focus_preset_mins", nextMins).apply()
                                    }
                                }
                            )
                            TeVerticalGroovedFader(
                                value = waveIntensityFader,
                                label = "SCRL",
                                height = 104.dp,
                                onValueChange = { v ->
                                    waveIntensityFader = v
                                    if ((v > 0.65f && !isFocusAmbiencePlaying) || (v < 0.2f && isFocusAmbiencePlaying)) {
                                        onToggleFocusAmbience()
                                    }
                                }
                            )
                        }
                    }

                    // Bottom Control Row: 2 Horizontal Grooved Faders (left) + 2 3D Shaded Rotary Knobs (right)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            TeHorizontalGroovedFader(
                                value = digitalThresholdFader,
                                label = "",
                                onValueChange = { digitalThresholdFader = it }
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "DIGITAL",
                                    fontFamily = TechMonoFontFamily,
                                    color = TeCreamKeycapMuted,
                                    fontSize = 7.5.sp
                                )
                                Text(
                                    text = "||||||||||||||||||||",
                                    fontFamily = TechMonoFontFamily,
                                    color = SteelSlate.copy(alpha = 0.55f),
                                    fontSize = 7.sp,
                                    letterSpacing = 1.sp,
                                    maxLines = 1
                                )
                            }
                            TeHorizontalGroovedFader(
                                value = audioGainFader,
                                label = "",
                                onValueChange = { v ->
                                    audioGainFader = v
                                    if ((v > 0.6f && !isFocusAmbiencePlaying) || (v < 0.25f && isFocusAmbiencePlaying)) {
                                        onToggleFocusAmbience()
                                    }
                                }
                            )
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TeRotaryHardwareKnob(
                                fraction = presetFaderValue,
                                leftLabel = "DEC",
                                rightLabel = "${selectedPresetMins}M",
                                knobSize = 56.dp,
                                accentRingColor = TeCreamKeycap,
                                onTapCycle = {
                                    val next = when (selectedPresetMins) {
                                        25 -> 57
                                        57 -> 90
                                        else -> 25
                                    }
                                    selectedPresetMins = next
                                    prefs.edit().putInt("focus_preset_mins", next).apply()
                                    onQuickStart57_3Timer()
                                }
                            )
                            TeRotaryHardwareKnob(
                                fraction = (focusIntegrityScore / 100f).coerceIn(0.15f, 1f),
                                leftLabel = "DEC",
                                rightLabel = "SHLD",
                                knobSize = 56.dp,
                                accentRingColor = if (isHardLockActive) TeSignalRed else TeCreamKeycap,
                                onTapCycle = onNavigateToBlocker
                            )
                        }
                    }
                }
            }
        }

        // =========================================================================
        // MODULE 2: ON/OFF STEP-SEQUENCER PAD MATRIX (HABITS & SHIELD CHANNELS)
        // =========================================================================
        item {
            TeHardwareChassisPanel(
                showRedLed = true,
                ledColor = TeSignalRed
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 11.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Header: ON/OFF ... STATUS [red dot] [pill switch]
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "ON/OFF",
                                fontFamily = TechMonoFontFamily,
                                color = TerminalWhite,
                                fontSize = 11.sp,
                                letterSpacing = 1.sp
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Text(
                                text = "STATUS",
                                fontFamily = TechMonoFontFamily,
                                color = SteelSlate,
                                fontSize = 8.5.sp,
                                letterSpacing = 0.8.sp
                            )
                            Box(
                                modifier = Modifier
                                    .size(5.5.dp)
                                    .clip(CircleShape)
                                    .background(if (isForegroundServiceRunning) TeSignalRed else SteelSlate)
                            )
                            TeHardwarePillSwitch(
                                checked = isForegroundServiceRunning,
                                onCheckedChange = { onToggleForegroundService() },
                                width = 38.dp,
                                height = 16.dp
                            )
                        }
                    }

                    // Main Sequencer Area: Left Hardware Controls + Right 3x10 Tall Cream/Charcoal Pad Matrix
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        // Left control column matching OP-M1 Module 2
                        Column(
                            modifier = Modifier.width(56.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            TeHardwarePillSwitch(
                                checked = is57mLockActive,
                                onCheckedChange = { onQuickStart57_3Timer() },
                                width = 48.dp,
                                height = 17.dp
                            )

                            // Chunky Warm Cream-White Oval ON/OFF Keycap
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(22.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(TeCreamKeycap)
                                    .border(1.dp, Color.White.copy(alpha = 0.65f), RoundedCornerShape(50))
                                    .clickable { onQuickStart57_3Timer() }
                                    .testTag("btn_te_on_off_keycap"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "ON/OFF",
                                    fontFamily = TechMonoFontFamily,
                                    color = TeKeycapInk,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 8.5.sp,
                                    letterSpacing = 0.6.sp
                                )
                            }

                            // Recessed Record Red LED + White LED Pair
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(11.dp)
                                        .clip(CircleShape)
                                        .background(TeRecessedTrack)
                                        .border(1.dp, TeSignalRed.copy(alpha = 0.65f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(5.dp)
                                            .clip(CircleShape)
                                            .background(TeSignalRed)
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(TeCreamKeycap)
                                )
                            }

                            TeHardwarePillSwitch(
                                checked = isHardLockActive,
                                onCheckedChange = { onNavigateToBlocker() },
                                width = 48.dp,
                                height = 17.dp
                            )
                        }

                        // Right 3x10 Step-Sequencer Pad Matrix + Micro-LED Strip
                        TeStepSequencerPadMatrix(
                            totalPads = 30,
                            litCount = sequencerLitMask.size,
                            columns = 10,
                            litMask = sequencerLitMask,
                            padHeight = 20.dp,
                            onPadTap = { padNumber ->
                                val idx = padNumber - 1
                                customSequencerToggles = if (customSequencerToggles.contains(idx)) {
                                    customSequencerToggles - idx
                                } else {
                                    customSequencerToggles + idx
                                }
                                if (primaryHabit != null && primaryHabit.lastCompletedEpochDay != todayEpoch) {
                                    onCheckInHabitToday(primaryHabit)
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // =========================================================================
        // MODULE 3: NOW PLAYING // TE-01 TRANSPORT DECK & DOT-MATRIX PROGRESS
        // =========================================================================
        item {
            TeHardwareChassisPanel(
                showRedLed = true,
                ledColor = if (isFocusAmbiencePlaying) TeSignalRed else TeCreamKeycapMuted
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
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
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "NOW PLAYING",
                                fontFamily = DotMatrixFontFamily,
                                color = TerminalWhite,
                                fontSize = 19.sp,
                                letterSpacing = 1.4.sp
                            )
                        }
                        Text(
                            text = if (isFocusAmbiencePlaying) "40HZ-01" else "TE-01",
                            fontFamily = TechMonoFontFamily,
                            color = TeCreamKeycapMuted,
                            fontSize = 11.sp,
                            letterSpacing = 1.sp
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TeCreamHardwareButton(
                            icon = Icons.Default.Pause,
                            contentDescription = "Pause 40Hz Synth",
                            onClick = onToggleFocusAmbience,
                            size = 44.dp,
                            isActive = true,
                            modifier = Modifier.testTag("btn_te_pause_synth")
                        )
                        TeCreamHardwareButton(
                            icon = Icons.Default.PlayArrow,
                            contentDescription = "Start Focus Cycle",
                            onClick = onQuickStart57_3Timer,
                            size = 44.dp,
                            isActive = true,
                            modifier = Modifier.testTag("btn_te_play_cycle")
                        )

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            TeDotProgressBar(
                                progress = cycleFraction,
                                segments = 26,
                                activeColor = TeCreamKeycap
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "PROGRESS TIME",
                                    fontFamily = TechMonoFontFamily,
                                    color = SteelSlate,
                                    fontSize = 8.sp,
                                    letterSpacing = 0.8.sp
                                )
                                Text(
                                    text = "TE-${selectedPresetMins} • $cycleTimerText",
                                    fontFamily = TechMonoFontFamily,
                                    color = TeCreamKeycapMuted,
                                    fontSize = 8.5.sp
                                )
                            }
                        }
                    }
                }
            }
        }

        // =========================================================================
        // MODULE 4: SYSTEM STATUS // DOT-MATRIX NUMERIC TELEMETRY + R00/OP0/MSX GRID
        // =========================================================================
        item {
            TeHardwareChassisPanel(
                showRedLed = true,
                ledColor = TeSignalRed
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(9.dp)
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
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "SYSTEM STATUS",
                                fontFamily = DotMatrixFontFamily,
                                color = TerminalWhite,
                                fontSize = 18.sp,
                                letterSpacing = 1.2.sp
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = if (isHardLockActive || is57mLockActive) "ON" else "OFF",
                                fontFamily = TechMonoFontFamily,
                                color = SteelSlate,
                                fontSize = 8.5.sp
                            )
                            TeHardwarePillSwitch(
                                checked = isHardLockActive || is57mLockActive,
                                onCheckedChange = { onNavigateToBlocker() },
                                width = 36.dp,
                                height = 16.dp
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Metric 1: Focus Countdown / Minutes
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = cycleTimerText,
                                fontFamily = DotMatrixFontFamily,
                                color = TerminalWhite,
                                fontSize = 20.sp,
                                maxLines = 1
                            )
                            Text(
                                text = "TIME LEFT",
                                fontFamily = TechMonoFontFamily,
                                color = SteelSlate,
                                fontSize = 7.5.sp
                            )
                        }

                        // Metric 2: Integrity Score
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "$focusIntegrityScore",
                                fontFamily = DotMatrixFontFamily,
                                color = TerminalWhite,
                                fontSize = 20.sp,
                                maxLines = 1
                            )
                            Text(
                                text = "MAX SCORE",
                                fontFamily = TechMonoFontFamily,
                                color = SteelSlate,
                                fontSize = 7.5.sp
                            )
                        }

                        // Metric 3: Shield Intercepts
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "$totalBlockedIntercepts",
                                fontFamily = DotMatrixFontFamily,
                                color = TerminalWhite,
                                fontSize = 20.sp,
                                maxLines = 1
                            )
                            Text(
                                text = "BLOCKS",
                                fontFamily = TechMonoFontFamily,
                                color = SteelSlate,
                                fontSize = 7.5.sp
                            )
                        }

                        // Right Mini Dot-Matrix Activity Grid (R00 / OP0 / MSX)
                        TeMiniDotMatrixGrid(
                            values = listOf(
                                (studyMinsToday / 90f).coerceIn(0.18f, 1f),
                                (focusIntegrityScore / 100f).coerceIn(0.22f, 1f),
                                ((avgHabitStreak.toFloat() / 20f).coerceIn(0.2f, 1f))
                            ),
                            labels = listOf("R00", "OP0", "MSX")
                        )
                    }
                }
            }
        }

        // Industrial OP-M1 2-Channel Sub-Deck Switcher (below the 4 flagship hardware modules)
        item {
            TeHardwareChassisPanel(showRedLed = false) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(5.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    StatsSubTabButton(
                        title = "TELEMETRY & MATRIX",
                        icon = Icons.Default.AutoGraph,
                        selected = selectedSubTab == 0,
                        onClick = { selectedSubTab = 0 },
                        modifier = Modifier.weight(1f)
                    )
                    StatsSubTabButton(
                        title = "AUDIO & GUARD",
                        icon = Icons.Default.Headphones,
                        selected = selectedSubTab == 1,
                        onClick = { selectedSubTab = 1 },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        if (selectedSubTab == 0) {
            // 2. Hunter Attribute Matrix Card matching Video 1 (00:34)
            item {
                val totalHabitDays = remember(habits) { habits.sumOf { it.currentStreakDay } }
                val totalExpPoints = remember(totalWeekMinutes, studyMinsToday, totalHabitDays) {
                    (totalWeekMinutes * 8) + (studyMinsToday * 4) + (totalHabitDays * 50)
                }
                val hunterLevel = remember(totalExpPoints) {
                    (1 + (totalExpPoints / 1000)).coerceAtLeast(1)
                }
                val expProgress = remember(totalExpPoints) {
                    ((totalExpPoints % 1000) / 1000f).coerceIn(0.05f, 1.0f)
                }
                val intStat = ((totalWeekHours / 18f) * 100f).coerceIn(42f, 99f)
                val wilStat = focusIntegrityScore.toFloat().coerceIn(48f, 99f)
                val strStat = ((avgHabitStreak.toFloat() / 20f) * 100f).coerceIn(38f, 99f)
                val vitStat = ((goalMetDays / 7f) * 100f).coerceIn(50f, 99f)
                val agiStat = ((studyMinsToday / 90f) * 100f).coerceIn(45f, 99f)

                AnimeSystemWindowCard(
                    accentColor = activeArchetype.primaryColor,
                    secondaryColor = RoyalViolet
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        com.example.ui.components.ProfessionalSectionHeader(
                            title = "Hunter Attribute Matrix • LV.$hunterLevel",
                            infoText = "5-Axis Anime Attribute Radar calculated from your real study hours (INT), zero-violation purity (WIL), 20-day habit streak (STR), 7-day consistency (VIT), and daily pace (AGI).",
                            accentColor = activeArchetype.primaryColor,
                            badgeText = activeArchetype.rankTag,
                            badgeColor = WarningAmber
                        )

                        // Interactive Class Archetype Selector Chips
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            HUNTER_CLASSES.forEachIndexed { idx, cls ->
                                val isSelected = selectedClassIndex == idx
                                val chipShape = RoundedCornerShape(10.dp)
                                Surface(
                                    color = if (isSelected) cls.primaryColor.copy(alpha = 0.20f) else ObsidianBlack,
                                    shape = chipShape,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(chipShape)
                                        .border(
                                            1.dp,
                                            if (isSelected) cls.primaryColor else BorderHairline,
                                            chipShape
                                        )
                                        .clickable {
                                            selectedClassIndex = idx
                                            prefs.edit().putInt("hunter_class_index", idx).apply()
                                        }
                                ) {
                                    Text(
                                        text = cls.title.substringAfter(" "),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isSelected) TerminalWhite else SteelSlate,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        fontSize = 10.5.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(vertical = 6.dp, horizontal = 4.dp)
                                    )
                                }
                            }
                        }

                        // 5-Axis Anime Pentagon Radar Canvas + Live Stat Bars
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            AnimeStatPentagonRadar(
                                stats = listOf(
                                    intStat / 100f,
                                    wilStat / 100f,
                                    strStat / 100f,
                                    vitStat / 100f,
                                    agiStat / 100f
                                ),
                                animProgress = animProgress,
                                accentColor = activeArchetype.primaryColor,
                                modifier = Modifier.size(138.dp)
                            )

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                listOf(
                                    Triple("INT • Study", "${intStat.roundToInt()}", FreeCyan),
                                    Triple("WIL • Purity", "${wilStat.roundToInt()}", FreeGreen),
                                    Triple("STR • Streak", "${strStat.roundToInt()}", WarningAmber),
                                    Triple("VIT • 7D Goal", "${vitStat.roundToInt()}", RoyalViolet),
                                    Triple("AGI • Pace", "${agiStat.roundToInt()}", LockdownRed)
                                ).forEach { (label, valText, color) ->
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = label,
                                                fontFamily = JetBrainsMonoFontFamily,
                                                color = SteelSlate,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Text(
                                                text = valText,
                                                fontFamily = JetBrainsMonoFontFamily,
                                                color = color,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        LinearProgressIndicator(
                                            progress = { (valText.toFloat() / 100f) * animProgress },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(4.dp)
                                                .clip(RoundedCornerShape(50)),
                                            color = color,
                                            trackColor = ObsidianBlack
                                        )
                                    }
                                }
                            }
                        }

                        // Level EXP Bar
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = activeArchetype.buffLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = activeArchetype.primaryColor,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "EXP ${(expProgress * 1000).roundToInt()} / 1000",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    color = WarningAmber,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            LinearProgressIndicator(
                                progress = { expProgress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(50)),
                                color = activeArchetype.primaryColor,
                                trackColor = ObsidianBlack
                            )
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

            // 3. Chamfered Anime Telemetry Window
            item {
                AnimeSystemWindowCard(
                    accentColor = FreeCyan,
                    secondaryColor = FreeGreen,
                    modifier = Modifier.testTag("wellbeing_telemetry_card")
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        com.example.ui.components.ProfessionalSectionHeader(
                            title = "Mana & Screen Telemetry",
                            infoText = "Reads today's Screen Time, Phone Unlocks (>10s), App Launches, and Study vs Distraction ratio from Android UsageEvents in read-only mode with 0% background battery drain.",
                            accentColor = FreeCyan,
                            badgeText = if (wellbeingSnapshot.isPermissionGranted) "SYNCED" else "SETUP",
                            badgeColor = if (wellbeingSnapshot.isPermissionGranted) FreeGreen else WarningAmber,
                            trailingContent = {
                                if (!wellbeingSnapshot.isPermissionGranted) {
                                    Button(
                                        onClick = {
                                            CoraminFocusAccessibilityService.openUsageAccessSettings(context)
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = FreeCyan,
                                            contentColor = ObsidianBlack
                                        ),
                                        shape = RoundedCornerShape(8.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        modifier = Modifier.height(28.dp)
                                    ) {
                                        Text(
                                            text = "Allow Access",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            softWrap = false,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            WellbeingMetricTile(
                                label = "Unlocks",
                                value = "${wellbeingSnapshot.phoneUnlockCount}",
                                accent = FreeCyan,
                                modifier = Modifier.weight(1f)
                            )
                            WellbeingMetricTile(
                                label = "Screen Time",
                                value = "${wellbeingSnapshot.totalScreenTimeMinutes / 60}h ${wellbeingSnapshot.totalScreenTimeMinutes % 60}m",
                                accent = TerminalWhite,
                                modifier = Modifier.weight(1f)
                            )
                            WellbeingMetricTile(
                                label = "Study / Social",
                                value = "${studyMinsToday}m / ${wellbeingSnapshot.distractingMinutesToday}m",
                                accent = if (studyMinsToday >= wellbeingSnapshot.distractingMinutesToday) FreeGreen else WarningAmber,
                                modifier = Modifier.weight(1.15f)
                            )
                        }
                    }
                }
            }

            // 4. Interactive 7-Day EXP Trend Chart
            item {
                com.example.ui.components.RechartsProductivityTrendCard(
                    days = sortedDays,
                    selectedIndex = selectedDayIndex,
                    onSelectDay = { selectedDayIndex = it },
                    onLogCompleted57mBlock = onLogCompleted57mBlock
                )
            }

            // 5. Daily Quest Board Header
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("habit_monitor_matrix_header"),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Active Daily Quests (${habits.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = TerminalWhite,
                        fontWeight = FontWeight.ExtraBold
                    )
                    AnimeArtActionButton(
                        title = "Quest Sanctuary",
                        artRes = R.drawable.img_anime_habit_sensei_clean_1795603101863,
                        accentColor = FreeCyan,
                        emblem = AnimeEmblemType.SPIRIT_FLAME,
                        height = 38.dp,
                        onClick = onNavigateToHabitBuilder,
                        modifier = Modifier
                            .width(156.dp)
                            .testTag("open_habit_builder_from_monitor_button")
                    )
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
                                "🔒 Timer Lock active ($habitLockLabel)!",
                                android.widget.Toast.LENGTH_SHORT
                            ).show()
                        } else {
                            val nowLocked = com.example.audio.VoiceReminderEngine.toggleHabitSimpleLock(context, habit.id)
                            habitLockRefreshTick++
                            android.widget.Toast.makeText(
                                context,
                                if (nowLocked) "🔒 \"${habit.title}\" Locked!" else "🔓 \"${habit.title}\" Unlocked!",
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
            item {
                AnimeSystemWindowCard(
                    accentColor = FreeGreen,
                    secondaryColor = FreeCyan,
                    modifier = Modifier
                        .clickable { onToggleForegroundService() }
                        .testTag("analytics_foreground_service_switch")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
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
                            Text(
                                text = "Background Barrier Guard",
                                style = MaterialTheme.typography.titleSmall,
                                color = TerminalWhite,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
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
private fun AnimeStatPentagonRadar(
    stats: List<Float>,
    animProgress: Float,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val maxRadius = (size.minDimension / 2f) * 0.86f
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
                color = BorderHairline.copy(alpha = 0.7f),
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
            brush = Brush.linearGradient(
                colors = listOf(
                    accentColor.copy(alpha = 0.42f),
                    RoyalViolet.copy(alpha = 0.35f)
                )
            )
        )
        drawPath(
            path = statPath,
            color = accentColor,
            style = Stroke(width = 2.dp.toPx())
        )

        vertices.forEach { pt ->
            drawCircle(
                color = TerminalWhite,
                radius = 3.dp.toPx(),
                center = pt
            )
            drawCircle(
                color = accentColor,
                radius = 5.5.dp.toPx(),
                center = pt,
                style = Stroke(width = 1.5.dp.toPx())
            )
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
    val tabShape = RoundedCornerShape(6.dp)
    Surface(
        color = if (selected) TeCreamKeycap else TeUnlitPad,
        shape = tabShape,
        modifier = modifier
            .clip(tabShape)
            .border(
                width = 0.8.dp,
                color = if (selected) Color.White.copy(alpha = 0.6f) else TeModuleRim.copy(alpha = 0.45f),
                shape = tabShape
            )
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) TeKeycapInk else SteelSlate,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = title,
                fontFamily = TechMonoFontFamily,
                color = if (selected) TeKeycapInk else TeCreamKeycapMuted,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                letterSpacing = 0.6.sp,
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
    accent: Color,
    modifier: Modifier = Modifier
) {
    val tileShape = RoundedCornerShape(12.dp)
    Surface(
        color = ObsidianBlack.copy(alpha = 0.72f),
        shape = tileShape,
        modifier = modifier.border(1.dp, BorderHairline, tileShape)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = value,
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 13.5.sp,
                color = accent,
                fontWeight = FontWeight.Bold,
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
    val statusColor = if (checkedInToday) FreeGreen else FreeCyan

    AnimeSystemWindowCard(
        accentColor = statusColor,
        secondaryColor = RoyalViolet,
        modifier = Modifier.testTag("habit_monitor_card_${habit.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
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
                }

                Spacer(modifier = Modifier.width(8.dp))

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
                        text = "${habit.currentStreakDay}/20D",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 11.5.sp,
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
                trackColor = ObsidianBlack
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${(progressFraction * 100).toInt()}% • ${habit.category}",
                    style = MaterialTheme.typography.labelSmall,
                    color = SteelSlate,
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        color = if (isLocked) WarningAmber.copy(alpha = 0.18f) else ElevatedBunker,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .border(
                                1.dp,
                                if (isLocked) WarningAmber.copy(alpha = 0.65f) else BorderHairline,
                                RoundedCornerShape(50)
                            )
                            .clickable(onClick = onToggleLock)
                            .testTag("habit_monitor_lock_${habit.id}")
                    ) {
                        Text(
                            text = if (isLocked) lockLabel.ifBlank { "🔒 Locked" } else "🔓 Lock",
                            fontSize = 10.sp,
                            color = if (isLocked) WarningAmber else SteelSlate,
                            fontWeight = FontWeight.Bold,
                            softWrap = false,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }

                    Surface(
                        color = ElevatedBunker,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .border(
                                1.dp,
                                if (isLocked) BorderHairline.copy(alpha = 0.4f) else LockdownRed.copy(alpha = 0.5f),
                                RoundedCornerShape(50)
                            )
                            .clickable(onClick = onDelete)
                            .testTag("habit_monitor_delete_${habit.id}")
                    ) {
                        Text(
                            text = "🗑️",
                            fontSize = 10.sp,
                            softWrap = false,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }
        }
    }
}
