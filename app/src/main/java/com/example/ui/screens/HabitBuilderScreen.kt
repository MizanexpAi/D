package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.EditCalendar
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.HabitEntity
import com.example.data.HabitPhaseSpec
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
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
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
    var showCreateHabitDialog by remember { mutableStateOf(false) }
    var showWidgetPinModal by remember { mutableStateOf(false) }
    var inspectedDayByHabit by remember { mutableStateOf<Map<Long, Int>>(emptyMap()) }
    val todayDate = LocalDate.now()
    val todayEpoch = todayDate.toEpochDay()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .testTag("habit_builder_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Clean, Soothing Header + Widget Button + New Habit Button (HabitKit & Loop Inspired)
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = BunkerSurface,
                shape = RoundedCornerShape(22.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, BorderHairline, RoundedCornerShape(22.dp))
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.LocalFireDepartment,
                                contentDescription = null,
                                tint = FreeGreen,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "HabitKit + Loop Tracker",
                                style = MaterialTheme.typography.labelMedium,
                                color = FreeGreen,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "20-Day Study Habits",
                            style = MaterialTheme.typography.titleLarge,
                            color = TerminalWhite,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Tap any ✓ or day tile (1–20) to check or uncheck",
                            style = MaterialTheme.typography.bodySmall,
                            color = SteelSlate
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        IconButton(
                            onClick = { showWidgetPinModal = !showWidgetPinModal },
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(ElevatedBunker)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Widgets,
                                contentDescription = "Home Screen Widget",
                                tint = FreeCyan,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        Button(
                            onClick = { showCreateHabitDialog = true },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = FreeGreen,
                                contentColor = ObsidianBlack
                            ),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            modifier = Modifier.testTag("btn_open_create_habit")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = "New Habit",
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "New",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                softWrap = false,
                                maxLines = 1
                            )
                        }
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

        // 2. Loop Habit Tracker Style 5-Day Quick Checkmark Matrix Card (Video 1 Style!)
        item {
            LoopStyleFiveDayCheckMatrixCard(
                habits = habits,
                todayDate = todayDate,
                todayEpoch = todayEpoch,
                onToggleToday = { habit -> onCheckInHabitToday(habit) },
                onTogglePastDayOffset = { habit, offsetDays ->
                    val targetDay = (habit.currentStreakDay - offsetDays + 1).coerceIn(1, 20)
                    onToggleHabitDay(habit, targetDay)
                }
            )
        }

        // 3. Clean, Soothing HabitKit Cards (Tile Grid + Score Ring + 1-Tap Toggle)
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

            Surface(
                color = BunkerSurface,
                shape = RoundedCornerShape(22.dp),
                shadowElevation = 3.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("habit_card_${habit.id}")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            width = 1.dp,
                            color = if (isCompletedToday) FreeGreen.copy(alpha = 0.4f) else BorderHairline,
                            shape = RoundedCornerShape(22.dp)
                        )
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Header: Title + Category +HabitKit 1-Tap Checkmark Button on Right
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    color = RoyalViolet.copy(alpha = 0.16f),
                                    shape = RoundedCornerShape(50)
                                ) {
                                    Text(
                                        text = habit.category,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = FreeCyan,
                                        fontWeight = FontWeight.SemiBold,
                                        softWrap = false,
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                    )
                                }

                                Surface(
                                    color = accentColor.copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(50)
                                ) {
                                    Text(
                                        text = "🔥 ${habit.currentStreakDay}/20 Days",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = accentColor,
                                        fontWeight = FontWeight.Bold,
                                        softWrap = false,
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = habit.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = TerminalWhite,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Spacer(modifier = Modifier.width(10.dp))

                        // HabitKit Style Big Rounded Checkmark Toggle Button
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (isCompletedToday) FreeGreen else ElevatedBunker
                                )
                                .border(
                                    width = 1.5.dp,
                                    color = if (isCompletedToday) FreeGreen else FreeCyan.copy(alpha = 0.5f),
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .clickable { onCheckInHabitToday(habit) }
                                .testTag("btn_checkin_habit_${habit.id}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "Toggle Habit Today",
                                tint = if (isCompletedToday) ObsidianBlack else TerminalWhite,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }

                    // Smooth Progress Bar
                    LinearProgressIndicator(
                        progress = { (habit.currentStreakDay / 20f).coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(50)),
                        color = accentColor,
                        trackColor = ElevatedBunker
                    )

                    // Overview Stats Row (Loop Habit Tracker Overview Style: Score, Streak, Best, Resets)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        HabitOverviewStatPill(
                            label = "Score",
                            value = "$scorePct%",
                            color = accentColor,
                            modifier = Modifier.weight(1f)
                        )
                        HabitOverviewStatPill(
                            label = "Streak",
                            value = "${habit.currentStreakDay}d",
                            color = FreeGreen,
                            modifier = Modifier.weight(1f)
                        )
                        HabitOverviewStatPill(
                            label = "Best",
                            value = "${habit.bestStreakDay}d",
                            color = FreeCyan,
                            modifier = Modifier.weight(1f)
                        )
                        HabitOverviewStatPill(
                            label = "Resets",
                            value = "${habit.brutalResetCount}",
                            color = if (habit.brutalResetCount > 0) WarningAmber else SteelSlate,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // 20-Day HabitKit Interactive Tile Grid (2 exact rows of 10 tiles — never wraps Day 20 onto a 3rd row!)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "20-Day HabitKit Grid (Tap any day 1–20 to mark ✓ or unmark):",
                            style = MaterialTheme.typography.labelSmall,
                            color = SteelSlate
                        )

                        for (rowIndex in 0..1) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                for (colIndex in 1..10) {
                                    val dayNum = rowIndex * 10 + colIndex
                                    val isDone = completedDays.contains(dayNum) ||
                                        (completedDays.isEmpty() && dayNum <= habit.currentStreakDay)
                                    val isInspected = dayNum == inspectedDay
                                    val cellBg = when {
                                        isDone -> FreeGreen.copy(alpha = 0.3f)
                                        isInspected -> FreeCyan.copy(alpha = 0.18f)
                                        else -> ElevatedBunker
                                    }
                                    val cellBorder = when {
                                        isDone -> FreeGreen
                                        isInspected -> FreeCyan
                                        else -> BorderHairline
                                    }
                                    val cellText = when {
                                        isDone -> FreeGreen
                                        isInspected -> FreeCyan
                                        else -> SteelSlate
                                    }

                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(30.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(cellBg)
                                            .border(
                                                if (isInspected || isDone) 1.5.dp else 1.dp,
                                                cellBorder,
                                                RoundedCornerShape(8.dp)
                                            )
                                            .clickable {
                                                inspectedDayByHabit = inspectedDayByHabit + (habit.id to dayNum)
                                                onToggleHabitDay(habit, dayNum)
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "$dayNum",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontSize = 11.sp,
                                            color = cellText,
                                            softWrap = false,
                                            maxLines = 1,
                                            fontWeight = if (isDone || isInspected) FontWeight.Bold else FontWeight.Medium
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Compact Inspected Phase Plan + Reset / Delete Footer
                    Surface(
                        color = ObsidianBlack.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Day $inspectedDay • ${inspectedPhase.phaseName} (Days ${inspectedPhase.startDay}–${inspectedPhase.endDay})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = FreeCyan,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = inspectedPhase.dailyActionPlan,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SteelSlate,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { onSimulateMissedDayReset(habit) },
                                    modifier = Modifier
                                        .size(32.dp)
                                        .testTag("btn_brutal_reset_${habit.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Restore,
                                        contentDescription = "Reset to Day 0",
                                        tint = LockdownRedBright,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { onDeleteHabit(habit.id) },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.DeleteOutline,
                                        contentDescription = "Delete Habit",
                                        tint = SteelSlate,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateHabitDialog) {
        var title by remember { mutableStateOf("") }
        var category by remember { mutableStateOf("Study Habit") }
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
            shape = RoundedCornerShape(24.dp),
            title = {
                Text(
                    text = "Create 20-Day Habit Plan",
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
                    Text(
                        text = "Custom Phases (Days 1–20)",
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

/**
 * Loop Habit Tracker Style 5-Day Quick Checkmark Matrix:
 * Shows the full habit title on top and 5 full-width date columns below so zero habit names are ever truncated!
 */
@Composable
private fun LoopStyleFiveDayCheckMatrixCard(
    habits: List<HabitEntity>,
    todayDate: LocalDate,
    todayEpoch: Long,
    onToggleToday: (HabitEntity) -> Unit,
    onTogglePastDayOffset: (HabitEntity, Int) -> Unit
) {
    val last5Dates = remember(todayDate) {
        (0..4).map { offset -> todayDate.minusDays(offset.toLong()) }
    }

    Surface(
        color = BunkerSurface,
        shape = RoundedCornerShape(22.dp),
        shadowElevation = 3.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, BorderHairline, RoundedCornerShape(22.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Last 5 Days Quick Check-In",
                        style = MaterialTheme.typography.titleMedium,
                        color = TerminalWhite,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Tap any day box below to toggle ✓ or ×",
                        style = MaterialTheme.typography.bodySmall,
                        color = SteelSlate
                    )
                }
            }

            // Habit Cards with Full Title + 5 Full-Width Day Columns (Zero Truncation!)
            habits.forEach { habit ->
                val isDoneToday = habit.lastCompletedEpochDay == todayEpoch
                val streak = habit.currentStreakDay
                val completedSet = habit.completedDaySet()
                val pct = ((streak / 20f) * 100f).roundToInt().coerceIn(0, 100)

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
                        // Line 1: Score Ring + Full Habit Name + Score %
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
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.size(22.dp)) {
                                    CircularProgressIndicator(
                                        progress = { (pct / 100f).coerceIn(0.08f, 1f) },
                                        modifier = Modifier.size(22.dp),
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
                            Text(
                                text = "${habit.currentStreakDay}/20d ($pct%)",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isDoneToday) FreeGreen else FreeCyan,
                                fontWeight = FontWeight.Bold,
                                softWrap = false,
                                maxLines = 1
                            )
                        }

                        // Line 2: 5 Evenly Spaced Date + Checkmark Pills across the full width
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

@Composable
private fun HabitOverviewStatPill(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = ObsidianBlack.copy(alpha = 0.55f),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                color = color,
                fontWeight = FontWeight.ExtraBold,
                softWrap = false,
                maxLines = 1,
                textAlign = TextAlign.Center
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = SteelSlate,
                fontSize = 10.sp,
                softWrap = false,
                maxLines = 1,
                textAlign = TextAlign.Center
            )
        }
    }
}
