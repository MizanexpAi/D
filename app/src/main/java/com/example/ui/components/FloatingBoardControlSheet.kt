package com.example.ui.components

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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.audio.SoundEngine
import com.example.data.MicroTaskEntity
import com.example.floating.FloatingBoardStore
import com.example.floating.FloatingCardItem
import com.example.floating.FloatingCardType
import com.example.floating.FloatingTaskBoardService
import com.example.service.CoraminFocusAccessibilityService
import com.example.ui.theme.BorderHairline
import com.example.ui.theme.BunkerSurface
import com.example.ui.theme.ElevatedBunker
import com.example.ui.theme.FreeCyan
import com.example.ui.theme.FreeGreen
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LockdownRed
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.SteelSlate
import com.example.ui.theme.TerminalWhite
import com.example.ui.theme.WarningAmber
import java.time.LocalTime
import java.util.Locale

import com.example.floating.QuizPacerStore

@Composable
fun FloatingBoardControlDialog(
    microTasks: List<MicroTaskEntity>,
    initialTab: Int = 0,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val items by FloatingBoardStore.items.collectAsStateWithLifecycle()
    val isBoardActive by FloatingBoardStore.isBoardActive.collectAsStateWithLifecycle()
    val includeSchedule by FloatingBoardStore.includeStudySchedule.collectAsStateWithLifecycle()
    val glassOpacity by FloatingBoardStore.glassOpacityPercent.collectAsStateWithLifecycle()
    val quizState by QuizPacerStore.state.collectAsStateWithLifecycle()
    var activeTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 1)) }

    var hasOverlayPermission by remember {
        mutableStateOf(CoraminFocusAccessibilityService.isOverlayPermissionGranted(context))
    }

    val now = remember { LocalTime.now() }
    var newSessionName by remember { mutableStateOf("") }
    var startHr by remember { mutableStateOf(String.format(Locale.US, "%02d", now.hour)) }
    var startMin by remember { mutableStateOf(String.format(Locale.US, "%02d", now.minute)) }
    val defaultEnd = remember { now.plusMinutes(60) }
    var endHr by remember { mutableStateOf(String.format(Locale.US, "%02d", defaultEnd.hour)) }
    var endMin by remember { mutableStateOf(String.format(Locale.US, "%02d", defaultEnd.minute)) }
    var useTimerClock by remember { mutableStateOf(true) }
    var selectedType by remember { mutableStateOf(FloatingCardType.NIGHT_TASK) }
    var selectedAccentHex by remember { mutableIntStateOf(FloatingCardType.NIGHT_TASK.defaultAccentHex) }

    var editingItem by remember { mutableStateOf<FloatingCardItem?>(null) }

    LaunchedEffect(Unit) {
        hasOverlayPermission = CoraminFocusAccessibilityService.isOverlayPermissionGranted(context)
        FloatingBoardStore.ensureLoaded(context)
    }

    val pendingItems = remember(items) { items.filter { !it.isCompleted } }
    val completedItems = remember(items) { items.filter { it.isCompleted } }
    val pinnedPendingCount = remember(pendingItems) { pendingItems.count { it.isPinnedToFloat } }

    val colorChoices = listOf(
        0xFF00F59B.toInt(),
        0xFF00E5FF.toInt(),
        0xFFFFC700.toInt(),
        0xFF9D4EDD.toInt(),
        0xFFFF2E93.toInt()
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = BunkerSurface,
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .heightIn(max = 710.dp)
                .border(1.4.dp, FreeCyan.copy(alpha = 0.55f), RoundedCornerShape(24.dp))
                .testTag("floating_board_control_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(11.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(FreeCyan.copy(alpha = 0.16f))
                                .border(1.dp, FreeCyan.copy(alpha = 0.55f), RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Layers,
                                contentDescription = "Floating Clocks",
                                tint = FreeCyan,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "Floating Clock Windows",
                                style = MaterialTheme.typography.titleMedium,
                                color = TerminalWhite,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "অ্যাপ-আইকন সাইজের ট্রান্সপারেন্ট ঘড়ি • গোল টাইমার কমে শেষ হবে • ট্যাপ করে ✓ Done দিলেই গায়েব",
                                style = MaterialTheme.typography.labelSmall,
                                color = SteelSlate,
                                fontSize = 10.sp,
                                maxLines = 2
                            )
                        }
                    }

                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = SteelSlate
                        )
                    }
                }

                // 2-Tab Mode Switcher: Study Clocks vs Custom Quiz Timer
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(ObsidianBlack.copy(alpha = 0.72f))
                        .border(1.dp, BorderHairline, RoundedCornerShape(14.dp))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val isClocksTab = activeTab == 0
                    val isQuizTab = activeTab == 1
                    Surface(
                        color = if (isClocksTab) FreeCyan.copy(alpha = 0.22f) else Color.Transparent,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .border(
                                width = if (isClocksTab) 1.dp else 0.dp,
                                color = if (isClocksTab) FreeCyan.copy(alpha = 0.7f) else Color.Transparent,
                                shape = RoundedCornerShape(10.dp)
                            )
                            .clickable {
                                SoundEngine.playAnimeTap()
                                activeTab = 0
                            }
                            .testTag("tab_floating_study_clocks")
                    ) {
                        Text(
                            text = "⏱️ Study Clocks ($pinnedPendingCount)",
                            color = if (isClocksTab) FreeCyan else SteelSlate,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 11.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp)
                        )
                    }

                    Surface(
                        color = if (isQuizTab) FreeGreen.copy(alpha = 0.22f) else Color.Transparent,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .border(
                                width = if (isQuizTab) 1.dp else 0.dp,
                                color = if (isQuizTab) FreeGreen.copy(alpha = 0.7f) else Color.Transparent,
                                shape = RoundedCornerShape(10.dp)
                            )
                            .clickable {
                                SoundEngine.playAnimeTap()
                                activeTab = 1
                            }
                            .testTag("tab_floating_quiz_timer")
                    ) {
                        Text(
                            text = if (quizState.isFloatingVisible) {
                                "⚡ Quiz Q ${quizState.currentQuestionNumber}/${quizState.config.totalQuestions}"
                            } else {
                                "⚡ Quiz Timer"
                            },
                            color = if (isQuizTab) FreeGreen else if (quizState.isFloatingVisible) FreeCyan else SteelSlate,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 11.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp)
                        )
                    }
                }

                // Scrollable Body
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(11.dp)
                ) {
                    if (!hasOverlayPermission) {
                        Surface(
                            color = WarningAmber.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, WarningAmber.copy(alpha = 0.65f), RoundedCornerShape(14.dp))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "ফ্লোটিং ঘড়ি ও কুইজ টাইমারের জন্য Display Over Apps পারমিশন দিন",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TerminalWhite,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Button(
                                    onClick = { CoraminFocusAccessibilityService.openOverlaySettings(context) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = WarningAmber,
                                        contentColor = ObsidianBlack
                                    ),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text("Allow", fontWeight = FontWeight.ExtraBold, fontSize = 11.sp)
                                }
                            }
                        }
                    }

                    if (activeTab == 1) {
                        QuizPacerSetupSection(
                            onQuizLaunched = onDismiss
                        )
                    } else {
                    // Launch / Arrange / Hide Controls
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                SoundEngine.playAnimeSealEngage()
                                hasOverlayPermission = CoraminFocusAccessibilityService.isOverlayPermissionGranted(context)
                                if (!hasOverlayPermission) {
                                    CoraminFocusAccessibilityService.openOverlaySettings(context)
                                } else {
                                    FloatingTaskBoardService.launchOrSync(context)
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isBoardActive) FreeGreen else FreeCyan,
                                contentColor = ObsidianBlack
                            ),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("btn_launch_floating_windows")
                        ) {
                            Icon(Icons.Default.Layers, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isBoardActive) "Sync Clocks ($pinnedPendingCount)" else "Float Clocks ($pinnedPendingCount)",
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 12.sp,
                                softWrap = false,
                                maxLines = 1
                            )
                        }

                        if (isBoardActive) {
                            Surface(
                                color = ElevatedBunker,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .border(1.dp, BorderHairline, RoundedCornerShape(14.dp))
                                    .clickable {
                                        SoundEngine.playAnimeTap()
                                        FloatingTaskBoardService.restackAll(context)
                                    }
                                    .testTag("btn_restack_floating_windows")
                            ) {
                                Box(modifier = Modifier.padding(horizontal = 11.dp, vertical = 10.dp)) {
                                    Icon(Icons.Default.Refresh, contentDescription = "Arrange", tint = FreeCyan, modifier = Modifier.size(16.dp))
                                }
                            }

                            Surface(
                                color = LockdownRed.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .border(1.dp, LockdownRed.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                                    .clickable {
                                        SoundEngine.playAnimeTap()
                                        FloatingTaskBoardService.hideAll(context)
                                    }
                                    .testTag("btn_hide_all_floating_windows")
                            ) {
                                Box(modifier = Modifier.padding(horizontal = 11.dp, vertical = 10.dp)) {
                                    Icon(Icons.Default.VisibilityOff, contentDescription = "Hide All", tint = LockdownRed, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }

                    // Transparency Slider + Auto-Float Study Schedule Toggle
                    Surface(
                        color = ObsidianBlack.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, BorderHairline, RoundedCornerShape(14.dp))
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "🫧 Transparent Glass Level",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TerminalWhite,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${100 - glassOpacity}% Clear",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    color = FreeCyan,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Slider(
                                value = glassOpacity.toFloat(),
                                onValueChange = { v ->
                                    FloatingBoardStore.setGlassOpacityPercent(context, v.toInt())
                                },
                                onValueChangeFinished = {
                                    if (isBoardActive) FloatingTaskBoardService.launchOrSync(context)
                                },
                                valueRange = 22f..85f,
                                colors = SliderDefaults.colors(
                                    thumbColor = FreeCyan,
                                    activeTrackColor = FreeCyan,
                                    inactiveTrackColor = ElevatedBunker
                                ),
                                modifier = Modifier.height(28.dp)
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "📅 Study Schedule Clocks",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = TerminalWhite,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Morning / Afternoon / Night শিডিউল গোল ঘড়ি হয়ে ভাসবে",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SteelSlate,
                                        fontSize = 10.sp
                                    )
                                }
                                Switch(
                                    checked = includeSchedule,
                                    onCheckedChange = { enabled ->
                                        FloatingBoardStore.setIncludeStudySchedule(context, enabled)
                                        if (isBoardActive) FloatingTaskBoardService.launchOrSync(context)
                                    },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = ObsidianBlack,
                                        checkedTrackColor = FreeCyan
                                    )
                                )
                            }

                            val unimportedMicroCount = microTasks.count { mt ->
                                !mt.isCompletedToday && items.none { it.linkedMicroTaskId == mt.id }
                            }
                            if (unimportedMicroCount > 0) {
                                TextButton(
                                    onClick = {
                                        SoundEngine.playAnimeTap()
                                        FloatingBoardStore.importPendingMicroTasks(context, microTasks)
                                        if (isBoardActive) FloatingTaskBoardService.launchOrSync(context)
                                    },
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                                ) {
                                    Text(
                                        text = "+ Import $unimportedMicroCount Reader Tasks as Floating Clocks",
                                        color = WarningAmber,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    // Add New Session / Night-Before Task with Start → End Countdown Clock
                    Surface(
                        color = ObsidianBlack.copy(alpha = 0.72f),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, FreeGreen.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "⏱️ Tomorrow's Routine / Night-Before Clock",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = FreeGreen,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Surface(
                                    color = if (useTimerClock) FreeCyan.copy(alpha = 0.18f) else ElevatedBunker,
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .clickable { useTimerClock = !useTimerClock }
                                ) {
                                    Text(
                                        text = if (useTimerClock) "⏱️ Clock ON" else "No Timer",
                                        color = if (useTimerClock) FreeCyan else SteelSlate,
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = newSessionName,
                                onValueChange = { newSessionName = it },
                                placeholder = { Text("Routine / Subject Name (e.g., Physics)", fontSize = 12.sp) },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("input_floating_task_title")
                            )

                            if (useTimerClock) {
                                // Quick Start→End Presets
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    listOf(
                                        "+30m" to 30,
                                        "+1h" to 60,
                                        "+2h" to 120,
                                        "09:00–12:50" to -1
                                    ).forEach { (label, addMins) ->
                                        Surface(
                                            color = ElevatedBunker,
                                            shape = RoundedCornerShape(50),
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(50))
                                                .border(1.dp, BorderHairline, RoundedCornerShape(50))
                                                .clickable {
                                                    if (addMins == -1) {
                                                        startHr = "09"; startMin = "00"
                                                        endHr = "12"; endMin = "50"
                                                    } else {
                                                        val tNow = LocalTime.now()
                                                        val tEnd = tNow.plusMinutes(addMins.toLong())
                                                        startHr = String.format(Locale.US, "%02d", tNow.hour)
                                                        startMin = String.format(Locale.US, "%02d", tNow.minute)
                                                        endHr = String.format(Locale.US, "%02d", tEnd.hour)
                                                        endMin = String.format(Locale.US, "%02d", tEnd.minute)
                                                    }
                                                }
                                        ) {
                                            Text(
                                                text = label,
                                                color = FreeCyan,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                softWrap = false,
                                                maxLines = 1,
                                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }

                                // Start (HH:MM) → End (HH:MM) 24-hour inputs
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedTextField(
                                        value = startHr,
                                        onValueChange = { startHr = it.filter(Char::isDigit).take(2) },
                                        label = { Text("Start H", fontSize = 9.sp) },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedTextField(
                                        value = startMin,
                                        onValueChange = { startMin = it.filter(Char::isDigit).take(2) },
                                        label = { Text("Min", fontSize = 9.sp) },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text("→", color = FreeCyan, fontWeight = FontWeight.Bold)
                                    OutlinedTextField(
                                        value = endHr,
                                        onValueChange = { endHr = it.filter(Char::isDigit).take(2) },
                                        label = { Text("End H", fontSize = 9.sp) },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedTextField(
                                        value = endMin,
                                        onValueChange = { endMin = it.filter(Char::isDigit).take(2) },
                                        label = { Text("Min", fontSize = 9.sp) },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }

                            // Color dots + Add & Float button
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                                ) {
                                    colorChoices.forEach { hex ->
                                        val isChosen = selectedAccentHex == hex
                                        Box(
                                            modifier = Modifier
                                                .size(22.dp)
                                                .clip(CircleShape)
                                                .background(Color(hex))
                                                .border(
                                                    width = if (isChosen) 2.5.dp else 1.dp,
                                                    color = if (isChosen) TerminalWhite else Color.Transparent,
                                                    shape = CircleShape
                                                )
                                                .clickable { selectedAccentHex = hex }
                                        )
                                    }
                                }

                                Button(
                                    onClick = {
                                        if (newSessionName.isNotBlank()) {
                                            SoundEngine.playAnimeQuestClear()
                                            val sMin = if (useTimerClock) {
                                                (startHr.toIntOrNull()?.coerceIn(0, 23) ?: 9) * 60 +
                                                    (startMin.toIntOrNull()?.coerceIn(0, 59) ?: 0)
                                            } else -1
                                            val eMin = if (useTimerClock) {
                                                (endHr.toIntOrNull()?.coerceIn(0, 23) ?: 12) * 60 +
                                                    (endMin.toIntOrNull()?.coerceIn(0, 59) ?: 50)
                                            } else -1
                                            FloatingBoardStore.addFloatingTask(
                                                context = context,
                                                title = newSessionName,
                                                startMinuteOfDay = sMin,
                                                endMinuteOfDay = eMin,
                                                type = selectedType,
                                                accentHex = selectedAccentHex
                                            )
                                            newSessionName = ""
                                            if (CoraminFocusAccessibilityService.isOverlayPermissionGranted(context)) {
                                                FloatingTaskBoardService.launchOrSync(context)
                                            }
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = FreeGreen,
                                        contentColor = ObsidianBlack
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 9.dp),
                                    modifier = Modifier.testTag("btn_add_floating_task")
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Add Clock", fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                                }
                            }
                        }
                    }

                    // Active Floating Clocks Queue
                    Text(
                        text = "ACTIVE CLOCK WINDOWS (${pendingItems.size})",
                        fontFamily = JetBrainsMonoFontFamily,
                        color = FreeCyan,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.5.sp
                    )

                    if (pendingItems.isEmpty()) {
                        Surface(
                            color = ObsidianBlack.copy(alpha = 0.45f),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "🎉 সব সেশন সম্পন্ন! উপরে নতুন সেশনের নাম ও সময় দিয়ে Add Clock চাপুন।",
                                style = MaterialTheme.typography.bodySmall,
                                color = SteelSlate,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    } else {
                        pendingItems.forEach { item ->
                            FloatingItemManageRow(
                                item = item,
                                onEdit = { editingItem = item },
                                onTogglePin = {
                                    FloatingBoardStore.togglePinToFloat(context, item.id)
                                    if (isBoardActive) FloatingTaskBoardService.launchOrSync(context)
                                },
                                onComplete = {
                                    SoundEngine.playAnimeQuestClear()
                                    FloatingBoardStore.markItemCompleted(context, item.id)
                                    if (isBoardActive) FloatingTaskBoardService.launchOrSync(context)
                                },
                                onDelete = {
                                    FloatingBoardStore.deleteItem(context, item.id)
                                    if (isBoardActive) FloatingTaskBoardService.launchOrSync(context)
                                }
                            )
                        }
                    }

                    // Completed Section
                    if (completedItems.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "COMPLETED (${completedItems.size})",
                                fontFamily = JetBrainsMonoFontFamily,
                                color = FreeGreen,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.5.sp
                            )
                            Text(
                                text = "Clear Done",
                                color = SteelSlate,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { FloatingBoardStore.clearCompletedTasks(context) }
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        completedItems.forEach { item ->
                            Surface(
                                color = ObsidianBlack.copy(alpha = 0.45f),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "✓ ${item.title}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SteelSlate,
                                        textDecoration = TextDecoration.LineThrough,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    TextButton(
                                        onClick = {
                                            FloatingBoardStore.restoreItem(context, item.id)
                                            if (isBoardActive) FloatingTaskBoardService.launchOrSync(context)
                                        },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                    ) {
                                        Text("↺ Restore", color = FreeCyan, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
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

    // Rename Session Name & Edit Start/End Timer Modal (works for EVERY floating window!)
    editingItem?.let { target ->
        var editName by remember(target.id) { mutableStateOf(target.title) }
        var editStartH by remember(target.id) {
            mutableStateOf(if (target.startMinuteOfDay >= 0) String.format(Locale.US, "%02d", target.startMinuteOfDay / 60) else "09")
        }
        var editStartM by remember(target.id) {
            mutableStateOf(if (target.startMinuteOfDay >= 0) String.format(Locale.US, "%02d", target.startMinuteOfDay % 60) else "00")
        }
        var editEndH by remember(target.id) {
            mutableStateOf(if (target.endMinuteOfDay >= 0) String.format(Locale.US, "%02d", target.endMinuteOfDay / 60) else "12")
        }
        var editEndM by remember(target.id) {
            mutableStateOf(if (target.endMinuteOfDay >= 0) String.format(Locale.US, "%02d", target.endMinuteOfDay % 60) else "50")
        }
        var editAccent by remember(target.id) { mutableIntStateOf(target.accentHex) }

        AlertDialog(
            onDismissRequest = { editingItem = null },
            containerColor = BunkerSurface,
            title = {
                Text(
                    text = "✏️ Rename Session & Clock Time",
                    style = MaterialTheme.typography.titleMedium,
                    color = TerminalWhite,
                    fontWeight = FontWeight.ExtraBold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = editName,
                        onValueChange = { editName = it },
                        label = { Text("Session Name") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = editStartH,
                            onValueChange = { editStartH = it.filter(Char::isDigit).take(2) },
                            label = { Text("Start H", fontSize = 9.sp) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = editStartM,
                            onValueChange = { editStartM = it.filter(Char::isDigit).take(2) },
                            label = { Text("Min", fontSize = 9.sp) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        )
                        Text("→", color = FreeCyan, fontWeight = FontWeight.Bold)
                        OutlinedTextField(
                            value = editEndH,
                            onValueChange = { editEndH = it.filter(Char::isDigit).take(2) },
                            label = { Text("End H", fontSize = 9.sp) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = editEndM,
                            onValueChange = { editEndM = it.filter(Char::isDigit).take(2) },
                            label = { Text("Min", fontSize = 9.sp) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        colorChoices.forEach { hex ->
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(Color(hex))
                                    .border(
                                        if (editAccent == hex) 2.5.dp else 1.dp,
                                        if (editAccent == hex) TerminalWhite else Color.Transparent,
                                        CircleShape
                                    )
                                    .clickable { editAccent = hex }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val sM = (editStartH.toIntOrNull()?.coerceIn(0, 23) ?: 9) * 60 +
                            (editStartM.toIntOrNull()?.coerceIn(0, 59) ?: 0)
                        val eM = (editEndH.toIntOrNull()?.coerceIn(0, 23) ?: 12) * 60 +
                            (editEndM.toIntOrNull()?.coerceIn(0, 59) ?: 50)
                        FloatingBoardStore.updateFloatingTask(
                            context = context,
                            itemId = target.id,
                            newTitle = editName,
                            newStartMinuteOfDay = sM,
                            newEndMinuteOfDay = eM,
                            newAccentHex = editAccent
                        )
                        editingItem = null
                        if (isBoardActive) FloatingTaskBoardService.launchOrSync(context)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = FreeCyan,
                        contentColor = ObsidianBlack
                    ),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Save Session", fontWeight = FontWeight.ExtraBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { editingItem = null }) {
                    Text("Cancel", color = SteelSlate)
                }
            }
        )
    }
}

@Composable
private fun FloatingItemManageRow(
    item: FloatingCardItem,
    onEdit: () -> Unit,
    onTogglePin: () -> Unit,
    onComplete: () -> Unit,
    onDelete: () -> Unit
) {
    val accent = Color(item.accentHex)
    val clockSnap = remember(item) { FloatingBoardStore.computeSessionClockSnapshot(item) }
    val windowText = item.displayWindowLabel()

    Surface(
        color = ObsidianBlack.copy(alpha = 0.65f),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                1.dp,
                if (item.isPinnedToFloat) accent.copy(alpha = 0.55f) else BorderHairline,
                RoundedCornerShape(14.dp)
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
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
                    Box(
                        modifier = Modifier
                            .width(4.dp)
                            .height(28.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(accent)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TerminalWhite,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (windowText.isNotBlank()) {
                                "⏱️ $windowText • ${clockSnap.compactText}"
                            } else {
                                item.type.badgeLabel
                            },
                            fontFamily = JetBrainsMonoFontFamily,
                            color = accent,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.width(6.dp))

                Surface(
                    color = if (item.isPinnedToFloat) accent.copy(alpha = 0.18f) else ElevatedBunker,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .border(
                            1.dp,
                            if (item.isPinnedToFloat) accent.copy(alpha = 0.65f) else BorderHairline,
                            RoundedCornerShape(50)
                        )
                        .clickable(onClick = onTogglePin)
                ) {
                    Text(
                        text = if (item.isPinnedToFloat) "ON" else "OFF",
                        color = if (item.isPinnedToFloat) accent else SteelSlate,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        softWrap = false,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
            }

            // Clean Action Row: Rename Session, ✓ Done, Delete (available for ALL windows!)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = ElevatedBunker,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .border(1.dp, BorderHairline, RoundedCornerShape(50))
                        .clickable(onClick = onEdit)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = "Rename Session", tint = FreeCyan, modifier = Modifier.size(12.dp))
                        Text("Rename / Time", color = FreeCyan, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, softWrap = false, maxLines = 1)
                    }
                }

                Surface(
                    color = FreeGreen.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .border(1.dp, FreeGreen.copy(alpha = 0.6f), RoundedCornerShape(50))
                        .clickable(onClick = onComplete)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    ) {
                        Icon(Icons.Default.Check, contentDescription = "Done", tint = FreeGreen, modifier = Modifier.size(12.dp))
                        Text("Done", color = FreeGreen, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, softWrap = false, maxLines = 1)
                    }
                }

                Spacer(modifier = Modifier.weight(1f))

                Surface(
                    color = ElevatedBunker,
                    shape = CircleShape,
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .border(1.dp, LockdownRed.copy(alpha = 0.45f), CircleShape)
                        .clickable(onClick = onDelete)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = "Delete Window",
                            tint = LockdownRed,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            }
        }
    }
}
