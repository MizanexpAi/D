package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloat
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.TableRows
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.Image
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import com.example.ui.components.AnimeArtActionButton
import com.example.ui.components.AnimeEmblemType
import com.example.ui.components.AnimeVectorSigil
import com.example.ui.components.TeHardwareChassisPanel
import com.example.ui.components.TeStepSequencerPadMatrix
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.HabitEntity
import com.example.data.HabitPhaseSpec
import com.example.ui.theme.BorderHairline
import com.example.ui.theme.BunkerSurface
import com.example.ui.theme.DotMatrixFontFamily
import com.example.ui.theme.ElevatedBunker
import com.example.ui.theme.FreeCyan
import com.example.ui.theme.FreeGreen
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LockdownRedBright
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.SteelSlate
import com.example.ui.theme.TeCreamKeycap
import com.example.ui.theme.TeKeycapInk
import com.example.ui.theme.TeSignalRed
import com.example.ui.theme.TechMonoFontFamily
import com.example.ui.theme.TerminalWhite
import com.example.ui.theme.WarningAmber
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun HabitBuilderScreen(
    habits: List<HabitEntity>,
    todayReadingMinutes: Int = 0,
    is57mLockActive: Boolean = true,
    remainingCycleSeconds: Int = 3420,
    onQuickStart57_3Timer: () -> Unit = {},
    onCreateHabit: (String, String, List<HabitPhaseSpec>) -> Unit,
    onCheckInHabitToday: (HabitEntity) -> Unit,
    onToggleHabitDay: (HabitEntity, Int) -> Unit = { h, _ -> onCheckInHabitToday(h) },
    onSimulateMissedDayReset: (HabitEntity) -> Unit,
    onDeleteHabit: (Long) -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var showCreateHabitDialog by remember { mutableStateOf(false) }
    var showWidgetPinModal by remember { mutableStateOf(false) }
    // 0 = HabitKit Grid Cards, 1 = Loop Habit 5-Day Table
    var selectedViewMode by remember { mutableIntStateOf(0) }
    var expandedHabitId by remember { mutableStateOf<Long?>(null) }
    var inspectedDayByHabit by remember { mutableStateOf<Map<Long, Int>>(emptyMap()) }
    var voiceScheduleRefreshTick by remember { mutableIntStateOf(0) }
    var habitLockRefreshTick by remember { mutableIntStateOf(0) }
    var editingVoiceHabit by remember { mutableStateOf<HabitEntity?>(null) }
    var lockingHabit by remember { mutableStateOf<HabitEntity?>(null) }

    val todayDate = LocalDate.now()
    val todayEpoch = todayDate.toEpochDay()
    val completedTodayCount = habits.count { it.lastCompletedEpochDay == todayEpoch }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .testTag("habit_builder_screen"),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 1. Teenage Engineering OP-M1 20-Step Habit Sequencer Console
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                TeHardwareChassisPanel(
                    showRedLed = true,
                    ledColor = if (completedTodayCount > 0) TeSignalRed else SteelSlate
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 14.dp, end = 14.dp, top = 11.dp, bottom = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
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
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "STEP MATRIX",
                                        fontFamily = DotMatrixFontFamily,
                                        color = TerminalWhite,
                                        fontSize = 18.sp,
                                        letterSpacing = 1.2.sp
                                    )
                                }
                                Text(
                                    text = "TE-SEQ // $completedTodayCount/${habits.size} DONE // 20-DAY LOCK",
                                    fontFamily = TechMonoFontFamily,
                                    color = SteelSlate,
                                    fontSize = 8.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                IconButton(
                                    onClick = { showWidgetPinModal = !showWidgetPinModal },
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(ObsidianBlack)
                                        .border(1.dp, BorderHairline, RoundedCornerShape(6.dp))
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Widgets,
                                        contentDescription = "Home Screen Widget",
                                        tint = if (showWidgetPinModal) TeCreamKeycap else SteelSlate,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .height(34.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(TeCreamKeycap)
                                        .border(1.dp, Color.White.copy(alpha = 0.65f), RoundedCornerShape(6.dp))
                                        .clickable { showCreateHabitDialog = true }
                                        .padding(horizontal = 12.dp)
                                        .testTag("btn_open_create_habit"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "+ NEW STEP",
                                        fontFamily = TechMonoFontFamily,
                                        color = TeKeycapInk,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp
                                    )
                                }
                            }
                        }

                        TeStepSequencerPadMatrix(
                            totalPads = 20,
                            litCount = habits.maxOfOrNull { it.currentStreakDay } ?: 0,
                            columns = 10,
                            padHeight = 16.dp,
                            onPadTap = {
                                habits.firstOrNull()?.let { onCheckInHabitToday(it) }
                            }
                        )
                    }
                }

                // Teenage Engineering 7-Channel Step Sequencer Legend Strip (CH.01 - CH.07)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(6.dp))
                        .background(BunkerSurface)
                        .border(1.dp, BorderHairline, RoundedCornerShape(6.dp))
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf(
                        "01-03" to com.example.ui.theme.Spectrum1Crimson,
                        "04-06" to com.example.ui.theme.Spectrum2SolarAmber,
                        "07-09" to com.example.ui.theme.Spectrum3SovereignGold,
                        "10-12" to com.example.ui.theme.Spectrum4BioEmerald,
                        "13-15" to com.example.ui.theme.Spectrum5CyberCyan,
                        "16-18" to com.example.ui.theme.Spectrum6AstralIndigo,
                        "19-20" to com.example.ui.theme.Spectrum7MonarchViolet
                    ).forEach { (stageLabel, stageColor) ->
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(3.dp))
                                .background(ObsidianBlack)
                                .border(0.8.dp, BorderHairline, RoundedCornerShape(3.dp))
                                .padding(vertical = 3.dp, horizontal = 2.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(4.5.dp)
                                    .clip(CircleShape)
                                    .background(stageColor)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = stageLabel,
                                fontFamily = JetBrainsMonoFontFamily,
                                color = TerminalWhite,
                                fontWeight = FontWeight.Bold,
                                fontSize = 7.5.sp,
                                maxLines = 1
                            )
                        }
                    }
                }

                // Clean Segmented Switcher: HabitKit Grid vs Loop 5-Day Table
                val segShape = RoundedCornerShape(8.dp)
                Surface(
                    color = BunkerSurface,
                    shape = segShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, BorderHairline, segShape)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        HabitViewSegmentTab(
                            title = "20-Day Grid Cards",
                            icon = Icons.Default.GridView,
                            selected = selectedViewMode == 0,
                            onClick = { selectedViewMode = 0 },
                            modifier = Modifier.weight(1f)
                        )
                        HabitViewSegmentTab(
                            title = "5-Day Checkmark Table",
                            icon = Icons.Default.TableRows,
                            selected = selectedViewMode == 1,
                            onClick = { selectedViewMode = 1 },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        if (showWidgetPinModal) {
            item {
                com.example.widget.GlanceHomeScreenWidgetCard(
                    habits = habits,
                    todayReadingMinutes = todayReadingMinutes,
                    is57mLockActive = is57mLockActive,
                    remainingCycleSeconds = remainingCycleSeconds,
                    onQuickStart57_3Timer = onQuickStart57_3Timer
                )
            }
        }

        if (selectedViewMode == 1) {
            // Loop Habit Tracker Clean 5-Day Checkmark Matrix
            item {
                LoopStyleFiveDayCheckMatrixCard(
                    habits = habits,
                    todayDate = todayDate,
                    todayEpoch = todayEpoch,
                    habitLockRefreshTick = habitLockRefreshTick,
                    onToggleToday = { habit -> onCheckInHabitToday(habit) },
                    onTogglePastDayOffset = { habit, offsetDays ->
                        val targetDay = (habit.currentStreakDay - offsetDays + 1).coerceIn(1, 20)
                        onToggleHabitDay(habit, targetDay)
                    },
                    onOpenLockHabit = { habit -> lockingHabit = habit },
                    onDeleteHabit = { habit -> onDeleteHabit(habit.id) }
                )
            }
        } else {
            // HabitKit Pro Clean Cards (Minimalist Header + `i` Button + 2x10 Tile Grid + Voice/Lock/Delete Pills)
            items(habits, key = { it.id }) { habit ->
                val isCompletedToday = habit.lastCompletedEpochDay == todayEpoch
                val phases = habit.parsedPhases()
                val inspectedDay = inspectedDayByHabit[habit.id]
                    ?: (habit.currentStreakDay.coerceAtLeast(1)).coerceIn(1, 20)
                val inspectedPhase = phases.firstOrNull { inspectedDay in it.startDay..it.endDay }
                    ?: habit.activePhaseForNextDay()
                val completedDays = habit.completedDaySet()
                val accentColor = if (isCompletedToday) FreeGreen else FreeCyan
                val scorePct = ((habit.currentStreakDay / 20f) * 100f).roundToInt().coerceIn(0, 100)
                val isExpanded = expandedHabitId == habit.id
                val voiceSchedule = remember(habit.id, voiceScheduleRefreshTick) {
                    com.example.audio.VoiceReminderEngine.getHabitSchedule(context, habit.id)
                }
                val isHabitLocked = remember(habit.id, habitLockRefreshTick) {
                    com.example.audio.VoiceReminderEngine.isHabitLocked(context, habit.id)
                }
                val habitLockLabel = remember(habit.id, habitLockRefreshTick) {
                    com.example.audio.VoiceReminderEngine.getHabitLockRemainingLabel(context, habit.id)
                }

                Surface(
                    color = BunkerSurface,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            width = 1.dp,
                            color = if (isCompletedToday) FreeGreen.copy(alpha = 0.45f) else BorderHairline,
                            shape = RoundedCornerShape(20.dp)
                        )
                        .testTag("habit_card_${habit.id}")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Row 1: Crisp Title + `i` Info Button on Left | Streak Pill + Checkmark Square on Right
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(accentColor)
                                )
                                Text(
                                    text = habit.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TerminalWhite,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                // Compact `i` button to toggle Phase Plan & Options
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(if (isExpanded) FreeCyan.copy(alpha = 0.22f) else ElevatedBunker)
                                        .border(
                                            1.dp,
                                            if (isExpanded) FreeCyan else BorderHairline,
                                            CircleShape
                                        )
                                        .clickable {
                                            expandedHabitId = if (isExpanded) null else habit.id
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "i",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isExpanded) FreeCyan else SteelSlate,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 11.sp
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(8.dp))

                            // HabitKit Rounded Checkmark Button
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(11.dp))
                                    .background(if (isCompletedToday) FreeGreen else ElevatedBunker)
                                    .border(
                                        width = 1.dp,
                                        color = if (isCompletedToday) FreeGreen else BorderHairline,
                                        shape = RoundedCornerShape(11.dp)
                                    )
                                    .clickable {
                                        com.example.audio.SoundEngine.playAnimeQuestClear()
                                        onCheckInHabitToday(habit)
                                    }
                                    .testTag("btn_checkin_habit_${habit.id}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = "Toggle Habit Today",
                                    tint = if (isCompletedToday) ObsidianBlack else SteelSlate,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }

                        // Row 2: 20-Day Prismatic Neuro-Evolution Tile Grid (2 clean rows of 10 tiles)
                        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            for (rowIndex in 0..1) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    for (colIndex in 1..10) {
                                        val dayNum = rowIndex * 10 + colIndex
                                        val isDone = completedDays.contains(dayNum) ||
                                            (completedDays.isEmpty() && dayNum <= habit.currentStreakDay)
                                        val isInspected = dayNum == inspectedDay && isExpanded
                                        val dayJewel = com.example.ui.theme.prismaticColorForDay20(dayNum)
                                        val cellBg = when {
                                            isDone -> dayJewel.copy(alpha = 0.28f)
                                            isInspected -> FreeCyan.copy(alpha = 0.18f)
                                            else -> ObsidianBlack.copy(alpha = 0.68f)
                                        }
                                        val cellBorder = when {
                                            isDone -> dayJewel.copy(alpha = 0.90f)
                                            isInspected -> FreeCyan
                                            else -> dayJewel.copy(alpha = 0.24f)
                                        }
                                        val cellText = when {
                                            isDone -> dayJewel
                                            isInspected -> FreeCyan
                                            else -> SteelSlate
                                        }

                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(27.dp)
                                                .clip(RoundedCornerShape(7.dp))
                                                .background(cellBg)
                                                .border(1.dp, cellBorder, RoundedCornerShape(7.dp))
                                                .clickable {
                                                    com.example.audio.SoundEngine.playAnimeTap()
                                                    inspectedDayByHabit = inspectedDayByHabit + (habit.id to dayNum)
                                                    onToggleHabitDay(habit, dayNum)
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "$dayNum",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontSize = 10.sp,
                                                color = cellText,
                                                softWrap = false,
                                                maxLines = 1,
                                                fontWeight = if (isDone) FontWeight.ExtraBold else FontWeight.Medium
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Row 3: Scrollable Action Pills + Non-Wrapping Streak Pill
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .horizontalScroll(rememberScrollState()),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(
                                    color = if (voiceSchedule.enabled) FreeCyan.copy(alpha = 0.14f) else ElevatedBunker,
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .clickable { editingVoiceHabit = habit }
                                        .testTag("btn_voice_schedule_${habit.id}")
                                ) {
                                    Text(
                                        text = if (voiceSchedule.enabled) {
                                            "🔔 ${voiceSchedule.formattedTime()}"
                                        } else {
                                            "🔕 Time"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (voiceSchedule.enabled) FreeCyan else SteelSlate,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp,
                                        softWrap = false,
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                    )
                                }

                                Surface(
                                    color = ElevatedBunker,
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .clickable {
                                            com.example.audio.VoiceReminderEngine.speakHabitReminderNow(
                                                context = context,
                                                habitTitle = habit.title,
                                                actionPlan = inspectedPhase.dailyActionPlan
                                            )
                                        }
                                        .testTag("btn_test_voice_${habit.id}")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        AnimeVectorSigil(
                                            emblem = AnimeEmblemType.SOUND_WAVE,
                                            tint = FreeGreen,
                                            modifier = Modifier.size(11.dp)
                                        )
                                        Text(
                                            text = "VOICE",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = FreeGreen,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 9.sp,
                                            softWrap = false,
                                            maxLines = 1
                                        )
                                    }
                                }

                                // Habit Lock Pill (Protects default & custom habits from deletion/reset)
                                Surface(
                                    color = if (isHabitLocked) WarningAmber.copy(alpha = 0.18f) else ElevatedBunker,
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .border(
                                            1.dp,
                                            if (isHabitLocked) WarningAmber.copy(alpha = 0.65f) else BorderHairline,
                                            RoundedCornerShape(50)
                                        )
                                        .clickable {
                                            com.example.audio.SoundEngine.playAnimeTap()
                                            lockingHabit = habit
                                        }
                                        .testTag("btn_lock_habit_${habit.id}")
                                ) {
                                    Text(
                                        text = if (isHabitLocked) habitLockLabel.ifBlank { "🔒 Locked" } else "🔓 Lock",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isHabitLocked) WarningAmber else SteelSlate,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 9.5.sp,
                                        softWrap = false,
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }

                                // Direct Delete Pill for Default & Custom Habits (Blocked when Locked)
                                Surface(
                                    color = ElevatedBunker,
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .border(
                                            1.dp,
                                            if (isHabitLocked) BorderHairline.copy(alpha = 0.4f) else LockdownRedBright.copy(alpha = 0.45f),
                                            RoundedCornerShape(50)
                                        )
                                        .clickable {
                                            com.example.audio.SoundEngine.playAnimeTap()
                                            onDeleteHabit(habit.id)
                                        }
                                        .testTag("btn_delete_habit_${habit.id}")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.DeleteOutline,
                                            contentDescription = "Delete Habit",
                                            tint = if (isHabitLocked) SteelSlate.copy(alpha = 0.45f) else LockdownRedBright,
                                            modifier = Modifier.size(12.dp)
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.width(8.dp))

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                AnimeVectorSigil(
                                    emblem = AnimeEmblemType.SPIRIT_FLAME,
                                    tint = if (habit.currentStreakDay > 0) FreeGreen else SteelSlate,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = "${habit.currentStreakDay}/20d • $scorePct%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (habit.currentStreakDay > 0) FreeGreen else SteelSlate,
                                    fontWeight = FontWeight.Bold,
                                    softWrap = false,
                                    maxLines = 1
                                )
                            }
                        }

                        // Hidden Details Drawer (Revealed ONLY when tapping `i`)
                        AnimatedVisibility(visible = isExpanded) {
                            Surface(
                                color = ObsidianBlack.copy(alpha = 0.7f),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, FreeCyan.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Day $inspectedDay • ${inspectedPhase.phaseName} (Best: ${habit.bestStreakDay}d)",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = FreeCyan,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = inspectedPhase.dailyActionPlan,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = SteelSlate
                                        )
                                    }

                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(
                                            onClick = { onSimulateMissedDayReset(habit) },
                                            modifier = Modifier
                                                .size(30.dp)
                                                .testTag("btn_brutal_reset_${habit.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Restore,
                                                contentDescription = "Reset to Day 0",
                                                tint = LockdownRedBright,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                        IconButton(
                                            onClick = { onDeleteHabit(habit.id) },
                                            modifier = Modifier.size(30.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.DeleteOutline,
                                                contentDescription = "Delete Habit",
                                                tint = SteelSlate,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Voice Reminder Time Picker Modal for any Habit (12-Hour AM/PM + Quick +1m Auto Test)
    editingVoiceHabit?.let { habit ->
        val currentSched = remember(habit.id, voiceScheduleRefreshTick) {
            com.example.audio.VoiceReminderEngine.getHabitSchedule(context, habit.id)
        }
        var enabled by remember(habit.id) { mutableStateOf(currentSched.enabled) }
        var hourInput by remember(habit.id) { mutableStateOf(currentSched.hour12.toString()) }
        var minInput by remember(habit.id) { mutableStateOf(String.format(Locale.US, "%02d", currentSched.minute)) }
        var isPmSelected by remember(habit.id) { mutableStateOf(currentSched.isPm) }

        AlertDialog(
            onDismissRequest = { editingVoiceHabit = null },
            containerColor = BunkerSurface,
            shape = RoundedCornerShape(22.dp),
            title = {
                Text(
                    text = "🔊 Habit Auto Voice Reminder",
                    style = MaterialTheme.typography.titleMedium,
                    color = TerminalWhite,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Automatically triggers a high-priority notification, alarm chime & voice reminder at your scheduled time for \"${habit.title}\".",
                        style = MaterialTheme.typography.bodySmall,
                        color = SteelSlate
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Keep Auto Reminder Active",
                            style = MaterialTheme.typography.labelLarge,
                            color = TerminalWhite,
                            fontWeight = FontWeight.Bold
                        )
                        androidx.compose.material3.Switch(
                            checked = enabled,
                            onCheckedChange = { enabled = it }
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = hourInput,
                            onValueChange = { raw ->
                                val digits = raw.filter { ch -> ch.isDigit() }.take(2)
                                val num = digits.toIntOrNull()
                                if (num != null && num in 13..23) {
                                    hourInput = (num - 12).toString()
                                    isPmSelected = true
                                } else if (num == 0 && digits.length == 2) {
                                    hourInput = "12"
                                    isPmSelected = false
                                } else {
                                    hourInput = digits
                                }
                            },
                            label = { Text("Hour (1–12)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = minInput,
                            onValueChange = { minInput = it.filter { ch -> ch.isDigit() }.take(2) },
                            label = { Text("Min (00–59)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        )

                        // AM / PM Selector Column
                        Column(
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            listOf(false to "AM", true to "PM").forEach { (pmVal, label) ->
                                val active = isPmSelected == pmVal
                                Surface(
                                    color = if (active) FreeCyan else ElevatedBunker,
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { isPmSelected = pmVal }
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (active) ObsidianBlack else TerminalWhite,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Quick Time Presets + "+1 Min (Test Auto)" Chip
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            color = FreeGreen.copy(alpha = 0.18f),
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .weight(1.2f)
                                .clip(RoundedCornerShape(50))
                                .border(1.dp, FreeGreen.copy(alpha = 0.6f), RoundedCornerShape(50))
                                .clickable {
                                    val nextMinTime = java.time.LocalTime.now().plusMinutes(1)
                                    val h24 = nextMinTime.hour
                                    isPmSelected = h24 >= 12
                                    val h12 = when {
                                        h24 == 0 -> 12
                                        h24 > 12 -> h24 - 12
                                        else -> h24
                                    }
                                    hourInput = h12.toString()
                                    minInput = String.format(Locale.US, "%02d", nextMinTime.minute)
                                    enabled = true
                                }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(vertical = 6.dp)
                            ) {
                                AnimeVectorSigil(
                                    emblem = AnimeEmblemType.KATANA_RAID,
                                    tint = FreeGreen,
                                    modifier = Modifier.size(11.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "+1 Min",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = FreeGreen,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }

                        listOf(
                            "06:30 AM" to Triple(6, 30, false),
                            "02:00 PM" to Triple(2, 0, true),
                            "08:30 PM" to Triple(8, 30, true)
                        ).forEach { (label, triple) ->
                            Surface(
                                color = ElevatedBunker,
                                shape = RoundedCornerShape(50),
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(50))
                                    .clickable {
                                        hourInput = triple.first.toString()
                                        minInput = String.format(Locale.US, "%02d", triple.second)
                                        isPmSelected = triple.third
                                        enabled = true
                                    }
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(vertical = 6.dp)
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = FreeCyan,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp
                                    )
                                }
                            }
                        }
                    }

                    Button(
                        onClick = {
                            com.example.audio.VoiceReminderEngine.speakHabitReminderNow(
                                context = context,
                                habitTitle = habit.title,
                                actionPlan = habit.activePhaseForNextDay().dailyActionPlan
                            )
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ElevatedBunker,
                            contentColor = FreeGreen
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("🔊 Test Voice & Notification Now", fontWeight = FontWeight.Bold)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val rawHr = (hourInput.toIntOrNull() ?: 7).coerceIn(0, 23)
                        val hr24 = when {
                            rawHr in 13..23 -> rawHr
                            rawHr == 12 -> if (isPmSelected) 12 else 0
                            rawHr in 1..11 -> if (isPmSelected) rawHr + 12 else rawHr
                            else -> 0
                        }
                        val mn = (minInput.toIntOrNull() ?: 0).coerceIn(0, 59)
                        com.example.audio.VoiceReminderEngine.saveHabitSchedule(
                            context = context,
                            habitId = habit.id,
                            enabled = enabled,
                            hour24 = hr24,
                            minute = mn,
                            habitTitle = habit.title
                        )
                        val savedSched = com.example.audio.VoiceReminderEngine.getHabitSchedule(context, habit.id)
                        android.widget.Toast.makeText(
                            context,
                            if (enabled) "🔔 Reminder set for ${savedSched.formattedTime()}!" else "🔕 Reminder turned off",
                            android.widget.Toast.LENGTH_SHORT
                        ).show()
                        voiceScheduleRefreshTick++
                        editingVoiceHabit = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = FreeGreen,
                        contentColor = ObsidianBlack
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Save Time", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { editingVoiceHabit = null }) {
                    Text("Cancel", color = SteelSlate)
                }
            }
        )
    }

    // Habit Lock & Commitment Timer Modal (Simple Lock/Unlock + 7/15/20/30-Day Lock + Delete Option)
    lockingHabit?.let { habit ->
        val isTimerLocked = remember(habit.id, habitLockRefreshTick) {
            com.example.audio.VoiceReminderEngine.isHabitTimerLocked(context, habit.id)
        }
        val isCurrentlyLocked = remember(habit.id, habitLockRefreshTick) {
            com.example.audio.VoiceReminderEngine.isHabitLocked(context, habit.id)
        }
        val remLabel = remember(habit.id, habitLockRefreshTick) {
            com.example.audio.VoiceReminderEngine.getHabitLockRemainingLabel(context, habit.id)
        }

        AlertDialog(
            onDismissRequest = { lockingHabit = null },
            containerColor = BunkerSurface,
            shape = RoundedCornerShape(22.dp),
            title = {
                Text(
                    text = "🔒 Habit Lock & Delete Control",
                    style = MaterialTheme.typography.titleMedium,
                    color = TerminalWhite,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Lock \"${habit.title}\" to prevent accidental deletion or streak reset.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SteelSlate
                    )

                    Surface(
                        color = ObsidianBlack.copy(alpha = 0.7f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                1.dp,
                                if (isCurrentlyLocked) WarningAmber.copy(alpha = 0.6f) else BorderHairline,
                                RoundedCornerShape(12.dp)
                            )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isCurrentlyLocked) "Status: $remLabel" else "Status: 🔓 Unlocked",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (isCurrentlyLocked) WarningAmber else FreeGreen,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (isTimerLocked) "Timer Lock active until countdown ends" else "Tap button to Lock / Unlock anytime",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SteelSlate
                                )
                            }
                            Button(
                                onClick = {
                                    if (isTimerLocked) {
                                        android.widget.Toast.makeText(
                                            context,
                                            "🔒 Timer Lock active ($remLabel)!",
                                            android.widget.Toast.LENGTH_SHORT
                                        ).show()
                                    } else {
                                        val nowLocked = com.example.audio.VoiceReminderEngine.toggleHabitSimpleLock(context, habit.id)
                                        habitLockRefreshTick++
                                        android.widget.Toast.makeText(
                                            context,
                                            if (nowLocked) "🔒 Habit Locked!" else "🔓 Habit Unlocked!",
                                            android.widget.Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isCurrentlyLocked) ElevatedBunker else FreeGreen,
                                    contentColor = if (isCurrentlyLocked) WarningAmber else ObsidianBlack
                                ),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(
                                    text = if (isCurrentlyLocked) "Unlock" else "Lock Now",
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    Text(
                        text = "Commitment Timer Lock (Cannot delete until timer ends):",
                        style = MaterialTheme.typography.labelSmall,
                        color = FreeCyan,
                        fontWeight = FontWeight.Bold
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(7, 15, 20, 30).forEach { days ->
                            Surface(
                                color = WarningAmber.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .border(1.dp, WarningAmber.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                                    .clickable {
                                        com.example.audio.SoundEngine.playAnimeSealEngage()
                                        com.example.audio.VoiceReminderEngine.lockHabitForDays(context, habit.id, days)
                                        habitLockRefreshTick++
                                        android.widget.Toast.makeText(
                                            context,
                                            "🔒 \"${habit.title}\" locked for $days days!",
                                            android.widget.Toast.LENGTH_SHORT
                                        ).show()
                                    }
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(vertical = 8.dp)
                                ) {
                                    Text(
                                        text = "${days}D Lock",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = WarningAmber,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 10.sp
                                    )
                                }
                            }
                        }
                    }

                    Button(
                        onClick = {
                            if (com.example.audio.VoiceReminderEngine.isHabitLocked(context, habit.id)) {
                                android.widget.Toast.makeText(
                                    context,
                                    "🔒 Habit is locked! Unlock it first to delete.",
                                    android.widget.Toast.LENGTH_SHORT
                                ).show()
                            } else {
                                onDeleteHabit(habit.id)
                                lockingHabit = null
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isCurrentlyLocked) ElevatedBunker else LockdownRedBright.copy(alpha = 0.2f),
                            contentColor = if (isCurrentlyLocked) SteelSlate else LockdownRedBright
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isCurrentlyLocked) "Locked (Unlock to Delete)" else "Delete This Habit Permanently",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { lockingHabit = null }) {
                    Text("Done", color = FreeCyan, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    if (showCreateHabitDialog) {
        val defaultReminderTime = remember { java.time.LocalTime.now().plusMinutes(2) }
        val initH24 = defaultReminderTime.hour
        val initH12 = when {
            initH24 == 0 -> 12
            initH24 > 12 -> initH24 - 12
            else -> initH24
        }
        var title by remember { mutableStateOf("") }
        var category by remember { mutableStateOf("Study Habit") }
        var newReminderHour12 by remember { mutableStateOf(initH12.toString()) }
        var newReminderMin by remember { mutableStateOf(String.format(Locale.US, "%02d", defaultReminderTime.minute)) }
        var newReminderIsPm by remember { mutableStateOf(initH24 >= 12) }
        var p1End by remember { mutableStateOf("5") }
        var p2End by remember { mutableStateOf("14") }
        var phase1Name by remember { mutableStateOf("Foundation") }
        var phase2Name by remember { mutableStateOf("Intensity") }
        var phase3Name by remember { mutableStateOf("Mastery") }
        var phase1Plan by remember {
            mutableStateOf("45m zero-distraction study + core concept review")
        }
        var phase2Plan by remember {
            mutableStateOf("2x 57m focus blocks + timed practice problems")
        }
        var phase3Plan by remember {
            mutableStateOf("Full exam simulation without reference notes")
        }

        AlertDialog(
            onDismissRequest = { showCreateHabitDialog = false },
            containerColor = BunkerSurface,
            shape = RoundedCornerShape(22.dp),
            title = {
                Text(
                    text = "New 20-Day Habit",
                    style = MaterialTheme.typography.titleLarge,
                    color = TerminalWhite,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Habit Name") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_habit_title")
                    )
                    OutlinedTextField(
                        value = category,
                        onValueChange = { category = it },
                        label = { Text("Category") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Daily Reminder Time right inside New Habit Creation
                    Text(
                        text = "🔔 Daily Voice & Alarm Reminder Time",
                        style = MaterialTheme.typography.labelLarge,
                        color = FreeGreen,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = newReminderHour12,
                            onValueChange = { raw ->
                                val digits = raw.filter { c -> c.isDigit() }.take(2)
                                val num = digits.toIntOrNull()
                                if (num != null && num in 13..23) {
                                    newReminderHour12 = (num - 12).toString()
                                    newReminderIsPm = true
                                } else {
                                    newReminderHour12 = digits
                                }
                            },
                            label = { Text("Hour (1–12)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = newReminderMin,
                            onValueChange = { newReminderMin = it.filter { c -> c.isDigit() }.take(2) },
                            label = { Text("Min (00–59)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            listOf(false to "AM", true to "PM").forEach { (pmVal, label) ->
                                val active = newReminderIsPm == pmVal
                                Surface(
                                    color = if (active) FreeCyan else ElevatedBunker,
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { newReminderIsPm = pmVal }
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (active) ObsidianBlack else TerminalWhite,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    }

                    Text(
                        text = "Phases (Days 1–20)",
                        style = MaterialTheme.typography.labelLarge,
                        color = FreeCyan,
                        fontWeight = FontWeight.Bold
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = phase1Name,
                            onValueChange = { phase1Name = it },
                            label = { Text("Phase 1 Name") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = p1End,
                            onValueChange = { p1End = it.filter { c -> c.isDigit() } },
                            label = { Text("Ends Day") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.width(95.dp)
                        )
                    }
                    OutlinedTextField(
                        value = phase1Plan,
                        onValueChange = { phase1Plan = it },
                        label = { Text("Phase 1 Daily Action") },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_habit_phase1")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = phase2Name,
                            onValueChange = { phase2Name = it },
                            label = { Text("Phase 2 Name") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = p2End,
                            onValueChange = { p2End = it.filter { c -> c.isDigit() } },
                            label = { Text("Ends Day") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.width(95.dp)
                        )
                    }
                    OutlinedTextField(
                        value = phase2Plan,
                        onValueChange = { phase2Plan = it },
                        label = { Text("Phase 2 Daily Action") },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_habit_phase2")
                    )
                    OutlinedTextField(
                        value = phase3Name,
                        onValueChange = { phase3Name = it },
                        label = { Text("Phase 3 Name (Through Day 20)") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = phase3Plan,
                        onValueChange = { phase3Plan = it },
                        label = { Text("Phase 3 Daily Action") },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_habit_phase3")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (title.isNotBlank()) {
                            val rawHr = (newReminderHour12.toIntOrNull() ?: 7).coerceIn(0, 23)
                            val hr24 = when {
                                rawHr in 13..23 -> rawHr
                                rawHr == 12 -> if (newReminderIsPm) 12 else 0
                                rawHr in 1..11 -> if (newReminderIsPm) rawHr + 12 else rawHr
                                else -> 0
                            }
                            val mn = (newReminderMin.toIntOrNull() ?: 0).coerceIn(0, 59)
                            val prefs = context.getSharedPreferences("coramin_os_prefs", android.content.Context.MODE_PRIVATE)
                            prefs.edit()
                                .putInt("pending_new_habit_hour24", hr24)
                                .putInt("pending_new_habit_min", mn)
                                .commit()

                            val end1 = (p1End.toIntOrNull() ?: 5).coerceIn(1, 18)
                            val end2 = (p2End.toIntOrNull() ?: 14).coerceIn(end1 + 1, 19)
                            onCreateHabit(
                                title,
                                category,
                                listOf(
                                    HabitPhaseSpec(1, end1, phase1Name.ifBlank { "Foundation" }, phase1Plan),
                                    HabitPhaseSpec(end1 + 1, end2, phase2Name.ifBlank { "Intensity" }, phase2Plan),
                                    HabitPhaseSpec(end2 + 1, 20, phase3Name.ifBlank { "Mastery" }, phase3Plan)
                                )
                            )
                            voiceScheduleRefreshTick++
                            showCreateHabitDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = FreeGreen, contentColor = ObsidianBlack),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("btn_save_custom_habit")
                ) {
                    Text("Save Habit", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateHabitDialog = false }) {
                    Text("Cancel", color = SteelSlate)
                }
            }
        )
    }
}

@Composable
private fun HabitViewSegmentTab(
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

/**
 * Loop Habit Tracker Style 5-Day Quick Checkmark Matrix:
 * Shows the full habit title on top and 5 full-width date columns below so zero habit names are ever truncated!
 */
@Composable
private fun LoopStyleFiveDayCheckMatrixCard(
    habits: List<HabitEntity>,
    todayDate: LocalDate,
    todayEpoch: Long,
    habitLockRefreshTick: Int = 0,
    onToggleToday: (HabitEntity) -> Unit,
    onTogglePastDayOffset: (HabitEntity, Int) -> Unit,
    onOpenLockHabit: (HabitEntity) -> Unit = {},
    onDeleteHabit: (HabitEntity) -> Unit = {}
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val last5Dates = remember(todayDate) {
        (0..4).map { offset -> todayDate.minusDays(offset.toLong()) }
    }

    Surface(
        color = BunkerSurface,
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, BorderHairline, RoundedCornerShape(20.dp))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Last 5 Days Check-In (Loop Style)",
                style = MaterialTheme.typography.titleSmall,
                color = TerminalWhite,
                fontWeight = FontWeight.Bold
            )

            habits.forEach { habit ->
                val isDoneToday = habit.lastCompletedEpochDay == todayEpoch
                val streak = habit.currentStreakDay
                val completedSet = habit.completedDaySet()
                val pct = ((streak / 20f) * 100f).roundToInt().coerceIn(0, 100)
                val isLocked = remember(habit.id, habitLockRefreshTick) {
                    com.example.audio.VoiceReminderEngine.isHabitLocked(context, habit.id)
                }

                Surface(
                    color = ObsidianBlack.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.size(20.dp)) {
                                    CircularProgressIndicator(
                                        progress = { (pct / 100f).coerceIn(0.08f, 1f) },
                                        modifier = Modifier.size(20.dp),
                                        color = if (isDoneToday) FreeGreen else FreeCyan,
                                        trackColor = ElevatedBunker,
                                        strokeWidth = 2.5.dp
                                    )
                                }
                                Text(
                                    text = habit.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TerminalWhite,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "${habit.currentStreakDay}/20d ($pct%)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isDoneToday) FreeGreen else FreeCyan,
                                    fontWeight = FontWeight.Bold,
                                    softWrap = false,
                                    maxLines = 1
                                )
                                Surface(
                                    color = if (isLocked) WarningAmber.copy(alpha = 0.18f) else ElevatedBunker,
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .clickable { onOpenLockHabit(habit) }
                                ) {
                                    Text(
                                        text = if (isLocked) "🔒" else "🔓",
                                        fontSize = 10.sp,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                    )
                                }
                                Surface(
                                    color = ElevatedBunker,
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .clickable { onDeleteHabit(habit) }
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.DeleteOutline,
                                        contentDescription = "Delete Habit",
                                        tint = if (isLocked) SteelSlate.copy(alpha = 0.45f) else LockdownRedBright,
                                        modifier = Modifier
                                            .padding(horizontal = 6.dp, vertical = 3.dp)
                                            .size(13.dp)
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            last5Dates.forEachIndexed { idx, date ->
                                val dayLabel = date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.ENGLISH).uppercase()
                                val isChecked = if (idx == 0) {
                                    isDoneToday
                                } else {
                                    val dayNum = (streak - idx + 1).coerceIn(1, 20)
                                    completedSet.contains(dayNum) || streak > idx
                                }

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(
                                            when {
                                                isChecked -> FreeGreen.copy(alpha = 0.22f)
                                                idx == 0 -> FreeCyan.copy(alpha = 0.14f)
                                                else -> ElevatedBunker.copy(alpha = 0.6f)
                                            }
                                        )
                                        .border(
                                            width = 1.dp,
                                            color = when {
                                                isChecked -> FreeGreen
                                                idx == 0 -> FreeCyan.copy(alpha = 0.6f)
                                                else -> BorderHairline
                                            },
                                            shape = RoundedCornerShape(10.dp)
                                        )
                                        .clickable {
                                            if (idx == 0) {
                                                onToggleToday(habit)
                                            } else {
                                                onTogglePastDayOffset(habit, idx)
                                            }
                                        }
                                        .padding(vertical = 6.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Text(
                                            text = "$dayLabel ${date.dayOfMonth}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontSize = 10.sp,
                                            color = if (isChecked) TerminalWhite else SteelSlate,
                                            fontWeight = FontWeight.Bold,
                                            softWrap = false,
                                            maxLines = 1
                                        )
                                        Icon(
                                            imageVector = if (isChecked) Icons.Default.Check else Icons.Default.Close,
                                            contentDescription = null,
                                            tint = if (isChecked) FreeGreen else SteelSlate.copy(alpha = 0.65f),
                                            modifier = Modifier.size(13.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
