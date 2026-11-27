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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.audio.SoundEngine
import com.example.floating.FloatingTaskBoardService
import com.example.floating.QuizPacerConfig
import com.example.floating.QuizPacerStore
import com.example.service.CoraminFocusAccessibilityService
import com.example.ui.theme.BorderHairline
import com.example.ui.theme.ElevatedBunker
import com.example.ui.theme.FreeCyan
import com.example.ui.theme.FreeGreen
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LockdownRed
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.SteelSlate
import com.example.ui.theme.TerminalWhite
import com.example.ui.theme.WarningAmber

@Composable
fun QuizPacerSetupSection(
    onQuizLaunched: () -> Unit
) {
    val context = LocalContext.current
    val quizState by QuizPacerStore.state.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        QuizPacerStore.ensureLoaded(context)
    }

    var quizTitle by remember(quizState.config.title) { mutableStateOf(quizState.config.title) }
    var totalQuestionsText by remember(quizState.config.totalQuestions) {
        mutableStateOf(quizState.config.totalQuestions.toString())
    }
    var secondsPerQText by remember(quizState.config.secondsPerQuestion) {
        mutableStateOf(quizState.config.secondsPerQuestion.toString())
    }
    var beepEnabled by remember(quizState.config.beepOnNextQuestion) {
        mutableStateOf(quizState.config.beepOnNextQuestion)
    }
    var vibrateEnabled by remember(quizState.config.vibrateOnNextQuestion) {
        mutableStateOf(quizState.config.vibrateOnNextQuestion)
    }
    var askCompletedOnTimeUp by remember(quizState.config.askCompletedOnTimeUp) {
        mutableStateOf(quizState.config.askCompletedOnTimeUp)
    }

    val parsedQuestions = (totalQuestionsText.toIntOrNull() ?: 30).coerceIn(1, 500)
    val parsedSeconds = (secondsPerQText.toIntOrNull() ?: 20).coerceIn(5, 600)
    val totalDurationFormatted = QuizPacerStore.formatDurationMmSs(parsedQuestions * parsedSeconds)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("quiz_pacer_setup_section"),
        verticalArrangement = Arrangement.spacedBy(11.dp)
    ) {
        // Live Floating Quiz Status Card (shown while the floating Quiz Timer is active)
        if (quizState.isFloatingVisible) {
            Surface(
                color = FreeCyan.copy(alpha = 0.12f),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.2.dp, FreeCyan.copy(alpha = 0.65f), RoundedCornerShape(16.dp))
                    .testTag("quiz_pacer_live_card")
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
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (quizState.isFinished) "🎉 QUIZ FINISHED" else "⚡ LIVE FLOATING QUIZ",
                                fontFamily = JetBrainsMonoFontFamily,
                                color = if (quizState.isFinished) FreeGreen else FreeCyan,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 10.sp
                            )
                            Text(
                                text = "Q ${quizState.currentQuestionNumber}/${quizState.config.totalQuestions}  •  ✓ ${quizState.completedQuestions}  •  ✗ ${quizState.missedQuestions}  •  +${quizState.totalExtraWholeSeconds}s",
                                fontFamily = JetBrainsMonoFontFamily,
                                color = TerminalWhite,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 12.sp
                            )
                        }
                        Surface(
                            color = ObsidianBlack.copy(alpha = 0.78f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.border(1.dp, FreeCyan.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                        ) {
                            Text(
                                text = quizState.compactRingLabel(),
                                fontFamily = JetBrainsMonoFontFamily,
                                color = if (quizState.isFinished) FreeGreen else if (quizState.awaitingTimeUpChoice) LockdownRed else WarningAmber,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 16.sp,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        QuizMiniControlPill(
                            label = "✓ Done",
                            icon = Icons.Default.SkipNext,
                            accent = FreeGreen,
                            modifier = Modifier.weight(1.1f),
                            tag = "btn_quiz_live_next"
                        ) {
                            SoundEngine.playQuizNextQuestionCue()
                            QuizPacerStore.markQuestionCompleted(context)
                            FloatingTaskBoardService.launchQuizPacer(context)
                        }
                        QuizMiniControlPill(
                            label = "✗ Not",
                            icon = Icons.Default.Close,
                            accent = LockdownRed,
                            modifier = Modifier.weight(1.1f),
                            tag = "btn_quiz_live_not_done"
                        ) {
                            SoundEngine.playAnimeTap()
                            QuizPacerStore.markQuestionNotCompleted(context)
                            FloatingTaskBoardService.launchQuizPacer(context)
                        }
                        QuizMiniControlPill(
                            label = if (quizState.isRunning) "Pause" else "Resume",
                            icon = if (quizState.isRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                            accent = if (quizState.isRunning) WarningAmber else FreeCyan,
                            modifier = Modifier.weight(0.95f),
                            tag = "btn_quiz_live_pause"
                        ) {
                            SoundEngine.playAnimeTap()
                            QuizPacerStore.togglePause()
                            FloatingTaskBoardService.launchQuizPacer(context)
                        }
                        QuizMiniControlPill(
                            label = "Reset",
                            icon = Icons.Default.Refresh,
                            accent = SteelSlate,
                            modifier = Modifier.weight(0.8f),
                            tag = "btn_quiz_live_reset"
                        ) {
                            SoundEngine.playAnimeTap()
                            QuizPacerStore.clearLogs(context)
                            QuizPacerStore.restartCurrent()
                            FloatingTaskBoardService.launchQuizPacer(context)
                        }
                        QuizMiniControlPill(
                            label = "Stop",
                            icon = Icons.Default.Close,
                            accent = LockdownRed,
                            modifier = Modifier.weight(0.8f),
                            tag = "btn_quiz_live_stop"
                        ) {
                            SoundEngine.playAnimeTap()
                            FloatingTaskBoardService.stopQuizPacer(context)
                        }
                    }
                }
            }
        }

        // Main Custom Quiz Pacer Setup Card
        Surface(
            color = ObsidianBlack.copy(alpha = 0.72f),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, FreeCyan.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "⚡ Custom Quiz Auto-Loop Timer",
                    style = MaterialTheme.typography.titleSmall,
                    color = FreeCyan,
                    fontWeight = FontWeight.ExtraBold
                )

                OutlinedTextField(
                    value = quizTitle,
                    onValueChange = { quizTitle = it.take(28) },
                    label = { Text("Quiz Name (Optional)", fontSize = 11.sp) },
                    placeholder = { Text("e.g., Physics MCQ Set", fontSize = 12.sp) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_quiz_title")
                )

                // 1. Total Questions Selector
                Text(
                    text = "📝 Total Questions",
                    style = MaterialTheme.typography.labelMedium,
                    color = TerminalWhite,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(10, 20, 30, 40, 50, 100).forEach { count ->
                        val selected = parsedQuestions == count
                        QuizPresetChip(
                            text = "$count Q",
                            selected = selected,
                            accent = FreeCyan
                        ) {
                            SoundEngine.playAnimeTap()
                            totalQuestionsText = count.toString()
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QuizStepperButton("−5") {
                        totalQuestionsText = (parsedQuestions - 5).coerceAtLeast(1).toString()
                    }
                    OutlinedTextField(
                        value = totalQuestionsText,
                        onValueChange = { totalQuestionsText = it.filter(Char::isDigit).take(3) },
                        label = { Text("Custom Questions", fontSize = 10.sp) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("input_quiz_total_questions")
                    )
                    QuizStepperButton("+5") {
                        totalQuestionsText = (parsedQuestions + 5).coerceAtMost(500).toString()
                    }
                }

                // 2. Custom Seconds per Question Selector
                Text(
                    text = "⏱️ Seconds / Question",
                    style = MaterialTheme.typography.labelMedium,
                    color = TerminalWhite,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(15, 20, 25, 30, 45, 60).forEach { secs ->
                        val selected = parsedSeconds == secs
                        QuizPresetChip(
                            text = "${secs}s",
                            selected = selected,
                            accent = FreeGreen
                        ) {
                            SoundEngine.playAnimeTap()
                            secondsPerQText = secs.toString()
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QuizStepperButton("−5s") {
                        secondsPerQText = (parsedSeconds - 5).coerceAtLeast(5).toString()
                    }
                    OutlinedTextField(
                        value = secondsPerQText,
                        onValueChange = { secondsPerQText = it.filter(Char::isDigit).take(3) },
                        label = { Text("Custom Seconds", fontSize = 10.sp) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("input_quiz_seconds_per_q")
                    )
                    QuizStepperButton("+5s") {
                        secondsPerQText = (parsedSeconds + 5).coerceAtMost(600).toString()
                    }
                }

                // Live Calculated Summary Strip
                Surface(
                    color = ElevatedBunker,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, FreeGreen.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "$parsedQuestions Q × ${parsedSeconds}s",
                            fontFamily = JetBrainsMonoFontFamily,
                            color = FreeCyan,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 12.sp
                        )
                        Text(
                            text = "Total: $totalDurationFormatted",
                            fontFamily = JetBrainsMonoFontFamily,
                            color = FreeGreen,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 12.sp
                        )
                    }
                }

                // Cue Toggles (Beep + Vibrate + Overtime Choice)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "🔊 Next-Q Beep",
                            style = MaterialTheme.typography.labelSmall,
                            color = TerminalWhite,
                            fontWeight = FontWeight.Bold
                        )
                        Switch(
                            checked = beepEnabled,
                            onCheckedChange = { beepEnabled = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = ObsidianBlack,
                                checkedTrackColor = FreeCyan
                            )
                        )
                    }
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "📳 Vibrate",
                            style = MaterialTheme.typography.labelSmall,
                            color = TerminalWhite,
                            fontWeight = FontWeight.Bold
                        )
                        Switch(
                            checked = vibrateEnabled,
                            onCheckedChange = { vibrateEnabled = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = ObsidianBlack,
                                checkedTrackColor = FreeGreen
                            )
                        )
                    }
                }

                // Count Extra Time at 0s until ✓ Done / ✗ Not is tapped
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "⏰ Count Extra Time (+s) & Wait for ✓ Done / ✗ Not",
                        style = MaterialTheme.typography.labelSmall,
                        color = TerminalWhite,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = askCompletedOnTimeUp,
                        onCheckedChange = { askCompletedOnTimeUp = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = ObsidianBlack,
                            checkedTrackColor = FreeGreen
                        )
                    )
                }

                // Launch Primary CTA
                Button(
                    onClick = {
                        val cfg = QuizPacerConfig(
                            title = quizTitle,
                            totalQuestions = parsedQuestions,
                            secondsPerQuestion = parsedSeconds,
                            beepOnNextQuestion = beepEnabled,
                            vibrateOnNextQuestion = vibrateEnabled,
                            askCompletedOnTimeUp = askCompletedOnTimeUp
                        )
                        QuizPacerStore.saveConfig(context, cfg)
                        if (!CoraminFocusAccessibilityService.isOverlayPermissionGranted(context)) {
                            CoraminFocusAccessibilityService.openOverlaySettings(context)
                        } else {
                            SoundEngine.playAnimeSealEngage()
                            QuizPacerStore.startNewQuiz(context, cfg)
                            FloatingTaskBoardService.launchQuizPacer(context)
                            onQuizLaunched()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = FreeGreen,
                        contentColor = ObsidianBlack
                    ),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(vertical = 12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("btn_start_floating_quiz_timer")
                ) {
                    Icon(
                        imageVector = Icons.Default.Timer,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (quizState.isFloatingVisible) {
                            "Restart Floating Quiz ($parsedQuestions Q • ${parsedSeconds}s)"
                        } else {
                            "Start Floating Quiz ($parsedQuestions Q • ${parsedSeconds}s)"
                        },
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 12.5.sp
                    )
                }

                // Question Time & Extra Time Log History Section
                if (quizState.questionLogs.isNotEmpty()) {
                    Surface(
                        color = ObsidianBlack.copy(alpha = 0.85f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, FreeCyan.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                            .testTag("quiz_question_time_logs_box")
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "📊 Question Time & Extra Log (${quizState.questionLogs.size})",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    color = FreeCyan,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 11.sp
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "Extra: +${quizState.totalExtraWholeSeconds}s",
                                        fontFamily = JetBrainsMonoFontFamily,
                                        color = WarningAmber,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 11.sp
                                    )
                                    Icon(
                                        imageVector = Icons.Default.DeleteOutline,
                                        contentDescription = "Clear Logs",
                                        tint = SteelSlate,
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clickable {
                                                SoundEngine.playAnimeTap()
                                                QuizPacerStore.clearLogs(context)
                                            }
                                    )
                                }
                            }

                            quizState.questionLogs.takeLast(15).reversed().forEach { log ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(ElevatedBunker.copy(alpha = 0.65f))
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Q#${log.questionNumber}  ${if (log.completed) "✓ Done" else "✗ Not"}",
                                        fontFamily = JetBrainsMonoFontFamily,
                                        color = if (log.completed) FreeGreen else LockdownRed,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 11.sp
                                    )
                                    Text(
                                        text = if (log.extraWholeSeconds > 0) {
                                            "Spent ${log.spentWholeSeconds}s  •  Extra +${log.extraWholeSeconds}s"
                                        } else {
                                            "Spent ${log.spentWholeSeconds}s / ${log.allocatedSeconds}s"
                                        },
                                        fontFamily = JetBrainsMonoFontFamily,
                                        color = if (log.extraWholeSeconds > 0) WarningAmber else TerminalWhite,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.5.sp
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

@Composable
private fun QuizPresetChip(
    text: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit
) {
    Surface(
        color = if (selected) accent.copy(alpha = 0.22f) else ElevatedBunker,
        shape = RoundedCornerShape(50),
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .border(
                width = if (selected) 1.3.dp else 1.dp,
                color = if (selected) accent else BorderHairline,
                shape = RoundedCornerShape(50)
            )
            .clickable(onClick = onClick)
    ) {
        Text(
            text = text,
            fontFamily = JetBrainsMonoFontFamily,
            color = if (selected) accent else SteelSlate,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 11.sp,
            softWrap = false,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun QuizStepperButton(
    label: String,
    onClick: () -> Unit
) {
    Surface(
        color = ElevatedBunker,
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier
            .height(48.dp)
            .clip(RoundedCornerShape(10.dp))
            .border(1.dp, BorderHairline, RoundedCornerShape(10.dp))
            .clickable {
                SoundEngine.playAnimeTap()
                onClick()
            }
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                fontFamily = JetBrainsMonoFontFamily,
                color = FreeCyan,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 12.sp
            )
        }
    }
}

@Composable
private fun QuizMiniControlPill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    modifier: Modifier = Modifier,
    tag: String,
    onClick: () -> Unit
) {
    Surface(
        color = accent.copy(alpha = 0.16f),
        shape = RoundedCornerShape(10.dp),
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .border(1.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .testTag(tag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = accent,
                modifier = Modifier.size(13.dp)
            )
            Spacer(modifier = Modifier.width(3.dp))
            Text(
                text = label,
                color = accent,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 9.5.sp,
                softWrap = false,
                maxLines = 1
            )
        }
    }
}
