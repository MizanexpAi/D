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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.example.ui.components.AnimeArtActionButton
import com.example.ui.components.AnimeEmblemType
import com.example.ui.components.AnimeFloatingParticlesOverlay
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
import com.example.ui.theme.ElevatedBunker
import com.example.ui.theme.FreeCyan
import com.example.ui.theme.FreeGreen
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LockdownRed
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.RoyalViolet
import com.example.ui.theme.SteelSlate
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
    val heroShape = RoundedCornerShape(20.dp)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .testTag("analytics_habit_monitor_screen"),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Flagship Hero Card matching Video 1 (00:33)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                val heroAccent = if (isHardLockActive) LockdownRed else if (is57mLockActive) FreeCyan else FreeGreen
                Surface(
                    color = BunkerSurface,
                    shape = heroShape,
                    shadowElevation = 12.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(heroShape)
                        .border(
                            width = 1.4.dp,
                            brush = Brush.horizontalGradient(
                                colors = listOf(
                                    heroAccent,
                                    RoyalViolet,
                                    WarningAmber.copy(alpha = 0.85f)
                                )
                            ),
                            shape = heroShape
                        )
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Image(
                            painter = painterResource(id = R.drawable.img_anime_hero_banner_1794710543116),
                            contentDescription = "Anime Sanctuary Key Visual",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.matchParentSize()
                        )

                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            ObsidianBlack.copy(alpha = 0.35f),
                                            ObsidianBlack.copy(alpha = 0.72f),
                                            BunkerSurface.copy(alpha = 0.95f)
                                        )
                                    )
                                )
                        )

                        // Live 60FPS Floating Anime Spirit Embers & Mana Particles
                        AnimeFloatingParticlesOverlay(
                            accentColor = heroAccent,
                            secondaryColor = FreeCyan,
                            modifier = Modifier.matchParentSize()
                        )

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            // Top HUD Row: Rounded Status Pill + 40Hz Audio Pill
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    color = ObsidianBlack.copy(alpha = 0.82f),
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier.border(1.dp, heroAccent, RoundedCornerShape(50))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(7.dp)
                                                .clip(CircleShape)
                                                .background(heroAccent)
                                        )
                                        Text(
                                            text = when {
                                                isHardLockActive -> "SEALED • $hardLockLabel"
                                                is57mLockActive -> "57M FOCUS • HOME LOCKED"
                                                else -> "FREE ROAM • UNLOCKED"
                                            },
                                            fontFamily = JetBrainsMonoFontFamily,
                                            color = TerminalWhite,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 10.5.sp
                                        )
                                    }
                                }

                                Surface(
                                    color = if (isFocusAmbiencePlaying) FreeCyan.copy(alpha = 0.24f) else ObsidianBlack.copy(alpha = 0.82f),
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .border(
                                            1.dp,
                                            if (isFocusAmbiencePlaying) FreeCyan else BorderHairline,
                                            RoundedCornerShape(50)
                                        )
                                        .clickable { onToggleFocusAmbience() }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.GraphicEq,
                                            contentDescription = "40Hz Mana Audio",
                                            tint = if (isFocusAmbiencePlaying) FreeCyan else SteelSlate,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = if (isFocusAmbiencePlaying) "40Hz ON" else "40Hz AUDIO",
                                            fontFamily = JetBrainsMonoFontFamily,
                                            color = if (isFocusAmbiencePlaying) FreeCyan else SteelSlate,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 10.sp
                                        )
                                    }
                                }
                            }

                            // Centerpiece: Countdown Dial + Arcane Focus Core
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Box(
                                    modifier = Modifier.size(116.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Canvas(modifier = Modifier.fillMaxSize()) {
                                        val center = Offset(size.width / 2f, size.height / 2f)
                                        val outerRadius = (size.minDimension / 2f) - 3.dp.toPx()
                                        val midRadius = outerRadius - 8.dp.toPx()

                                        rotate(degrees = outerRuneRotation, pivot = center) {
                                            drawCircle(
                                                color = heroAccent.copy(alpha = 0.55f),
                                                radius = outerRadius,
                                                center = center,
                                                style = Stroke(
                                                    width = 1.4.dp.toPx(),
                                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f)
                                                )
                                            )
                                        }

                                        drawCircle(
                                            color = ElevatedBunker,
                                            radius = midRadius,
                                            center = center,
                                            style = Stroke(width = 6.dp.toPx())
                                        )

                                        val cycleFraction = (remainingCycleSeconds / (selectedPresetMins * 60f)).coerceIn(0.08f, 1f)
                                        drawArc(
                                            brush = Brush.sweepGradient(
                                                listOf(heroAccent, RoyalViolet, FreeGreen, heroAccent)
                                            ),
                                            startAngle = -90f,
                                            sweepAngle = 360f * cycleFraction,
                                            useCenter = false,
                                            topLeft = Offset(center.x - midRadius, center.y - midRadius),
                                            size = androidx.compose.ui.geometry.Size(midRadius * 2f, midRadius * 2f),
                                            style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
                                        )
                                    }

                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            text = cycleTimerText,
                                            fontFamily = JetBrainsMonoFontFamily,
                                            color = TerminalWhite,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 20.sp
                                        )
                                        Text(
                                            text = "${selectedPresetMins}M RAID",
                                            fontFamily = JetBrainsMonoFontFamily,
                                            color = WarningAmber,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 9.5.sp
                                        )
                                    }
                                }

                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = activeArchetype.title.uppercase(Locale.US),
                                            fontFamily = JetBrainsMonoFontFamily,
                                            color = WarningAmber,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 10.sp
                                        )
                                        Text(
                                            text = "Arcane Focus Core",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = TerminalWhite,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                        Text(
                                            text = "$blockedAppsCount Apps Sealed • $totalBlockedIntercepts Intercepts",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = FreeCyan,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 10.5.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    // Preset Selector (25m / 57m / 90m)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        listOf(25 to "25m", 57 to "57m", 90 to "90m").forEach { (mins, label) ->
                                            val isSelected = selectedPresetMins == mins
                                            val chipShape = RoundedCornerShape(8.dp)
                                            Surface(
                                                color = if (isSelected) heroAccent.copy(alpha = 0.24f) else ObsidianBlack.copy(alpha = 0.78f),
                                                shape = chipShape,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clip(chipShape)
                                                    .border(
                                                        1.dp,
                                                        if (isSelected) heroAccent else BorderHairline,
                                                        chipShape
                                                    )
                                                    .clickable {
                                                        selectedPresetMins = mins
                                                        prefs.edit().putInt("focus_preset_mins", mins).apply()
                                                        onQuickStart57_3Timer()
                                                    }
                                            ) {
                                                Text(
                                                    text = label,
                                                    fontFamily = JetBrainsMonoFontFamily,
                                                    color = if (isSelected) TerminalWhite else SteelSlate,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 10.5.sp,
                                                    textAlign = TextAlign.Center,
                                                    modifier = Modifier.padding(vertical = 5.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // Anime Art-Backed Action Buttons (Zero Emojis)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                AnimeArtActionButton(
                                    title = "Barrier Shield",
                                    subtitle = "Aegis Gate",
                                    artRes = R.drawable.img_anime_shield_guardian_1794710545722,
                                    accentColor = FreeCyan,
                                    emblem = AnimeEmblemType.AEGIS_SHIELD,
                                    height = 46.dp,
                                    onClick = onNavigateToBlocker,
                                    modifier = Modifier.weight(1f)
                                )

                                AnimeArtActionButton(
                                    title = "Engage ${selectedPresetMins}m Raid",
                                    subtitle = "Focus Slash",
                                    artRes = R.drawable.img_btn_azure_raid_clean_1795603105025,
                                    accentColor = FreeGreen,
                                    emblem = AnimeEmblemType.KATANA_RAID,
                                    height = 46.dp,
                                    onClick = onQuickStart57_3Timer,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                // Rounded 2-Tab Switcher matching Video 1 (00:34)
                val switcherShape = RoundedCornerShape(14.dp)
                Surface(
                    color = BunkerSurface,
                    shape = switcherShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, BorderHairline, switcherShape)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        StatsSubTabButton(
                            title = "Hunter Attributes",
                            icon = Icons.Default.AutoGraph,
                            selected = selectedSubTab == 0,
                            onClick = { selectedSubTab = 0 },
                            modifier = Modifier.weight(1f)
                        )
                        StatsSubTabButton(
                            title = "Soundscape & Guild",
                            icon = Icons.Default.Headphones,
                            selected = selectedSubTab == 1,
                            onClick = { selectedSubTab = 1 },
                            modifier = Modifier.weight(1f)
                        )
                    }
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
                                "🔒 টাইমার লক চালু আছে ($habitLockLabel)! মেয়াদ শেষ হওয়ার আগে আনলক করা যাবে না।",
                                android.widget.Toast.LENGTH_SHORT
                            ).show()
                        } else {
                            val nowLocked = com.example.audio.VoiceReminderEngine.toggleHabitSimpleLock(context, habit.id)
                            habitLockRefreshTick++
                            android.widget.Toast.makeText(
                                context,
                                if (nowLocked) "🔒 \"${habit.title}\" লক করা হয়েছে!" else "🔓 \"${habit.title}\" আনলক করা হয়েছে!",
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
    val tabShape = RoundedCornerShape(10.dp)
    Surface(
        color = if (selected) ElevatedBunker else Color.Transparent,
        shape = tabShape,
        modifier = modifier
            .clip(tabShape)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(vertical = 9.dp, horizontal = 10.dp),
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
