package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.HabitEntity
import com.example.ui.theme.BorderHairline
import com.example.ui.theme.BunkerSurface
import com.example.ui.theme.ElevatedBunker
import com.example.ui.theme.FreeCyan
import com.example.ui.theme.FreeGreen
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LockdownRed
import com.example.ui.theme.LockdownRedBright
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.RoyalViolet
import com.example.ui.theme.SteelSlate
import com.example.ui.theme.TerminalWhite
import com.example.ui.theme.WarningAmber
import kotlinx.coroutines.delay
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

/**
 * Event model representing a daily goal check-in or reset animation trigger
 * in the 20-Day Habit Builder.
 */
data class CliHabitExecutionEvent(
    val habitId: Long,
    val habitTitle: String,
    val category: String,
    val previousDay: Int,
    val targetDay: Int,
    val phaseName: String,
    val isResetToZero: Boolean = false,
    val triggerTimestampMs: Long = System.currentTimeMillis()
)

/**
 * Top-level Brutalist Command-Line Progress Console for the 20-Day Habit Builder.
 * Runs a multi-step typewriter & block-matrix progress animation whenever a daily goal
 * is completed (or re-simulated by the user).
 */
@Composable
fun BrutalistCliHabitConsole(
    habits: List<HabitEntity>,
    activeEvent: CliHabitExecutionEvent?,
    onSimulateCliGoalUpdate: (HabitEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val leadHabit = remember(habits, activeEvent) {
        habits.firstOrNull { it.id == activeEvent?.habitId }
            ?: habits.maxByOrNull { it.currentStreakDay }
            ?: habits.firstOrNull()
    }

    val targetDay = activeEvent?.targetDay ?: (leadHabit?.currentStreakDay ?: 8)
    val prevDay = activeEvent?.previousDay ?: (targetDay - 1).coerceAtLeast(0)
    val habitTitle = activeEvent?.habitTitle ?: (leadHabit?.title ?: "Zero-Distraction Core Study")
    val phaseName = activeEvent?.phaseName
        ?: (leadHabit?.activePhaseForNextDay()?.phaseName ?: "Intensity")
    val isReset = activeEvent?.isResetToZero == true

    // Step-by-step animation state triggered whenever activeEvent changes or on initial load
    var animationCycleKey by remember { mutableIntStateOf(0) }
    var visibleLogStage by remember { mutableIntStateOf(0) }
    var animatedSlotCount by remember { mutableIntStateOf(prevDay) }
    var isAnimating by remember { mutableStateOf(false) }

    LaunchedEffect(activeEvent?.triggerTimestampMs, leadHabit?.currentStreakDay, animationCycleKey) {
        isAnimating = true
        visibleLogStage = 1
        animatedSlotCount = if (isReset) prevDay.coerceAtLeast(5) else 0
        delay(90)
        visibleLogStage = 2

        val destination = targetDay.coerceIn(0, 20)
        if (isReset) {
            for (step in animatedSlotCount downTo 0) {
                animatedSlotCount = step
                delay(38)
            }
        } else {
            for (step in 0..destination) {
                animatedSlotCount = step
                delay(42)
            }
        }
        visibleLogStage = 3
        delay(140)
        visibleLogStage = 4
        isAnimating = false
    }

    // Blinking terminal cursor
    val infiniteTransition = rememberInfiniteTransition(label = "cliCursorBlink")
    val cursorAlpha by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 520, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "cursorAlpha"
    )

    val pct = ((animatedSlotCount / 20f) * 100f).roundToInt()
    val filledBlocks = animatedSlotCount.coerceIn(0, 20)
    val emptyBlocks = (20 - filledBlocks).coerceAtLeast(0)
    val asciiBar = buildString {
        append("[")
        repeat(filledBlocks) { append("█") }
        if (isAnimating && filledBlocks < 20) {
            append("▓")
            repeat((emptyBlocks - 1).coerceAtLeast(0)) { append("░") }
        } else {
            repeat(emptyBlocks) { append("░") }
        }
        append("]")
    }

    val accentColor = when {
        isReset -> LockdownRedBright
        filledBlocks >= 15 -> FreeGreen
        filledBlocks >= 7 -> FreeCyan
        else -> WarningAmber
    }

    val timeString = remember(activeEvent?.triggerTimestampMs, animationCycleKey) {
        LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss"))
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("brutalist_cli_habit_console"),
        color = ObsidianBlack,
        shape = RoundedCornerShape(22.dp),
        shadowElevation = 8.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            accentColor.copy(alpha = 0.12f),
                            BunkerSurface,
                            ObsidianBlack
                        )
                    )
                )
                .border(1.5.dp, accentColor.copy(alpha = 0.55f), RoundedCornerShape(22.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top Terminal Window Header Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Brutalist terminal status dots
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(LockdownRedBright)
                        )
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(WarningAmber)
                        )
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(FreeGreen)
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.Default.Terminal,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "CORAMIN-CLI // 20-DAY STREAK ENGINE",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = accentColor
                    )
                }

                OutlinedButton(
                    onClick = {
                        animationCycleKey++
                        leadHabit?.let { onSimulateCliGoalUpdate(it) }
                    },
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier
                        .height(30.dp)
                        .testTag("btn_replay_cli_progress")
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = "Run CLI Progress Animation",
                        tint = FreeCyan,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Run CLI Sync",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 10.sp,
                        color = FreeCyan,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Brutalist Command-Line Output Screen
            Surface(
                color = Color(0xFF060911),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, BorderHairline, RoundedCornerShape(14.dp))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    // Line 1: Command invocation
                    AnimatedVisibility(
                        visible = visibleLogStage >= 1,
                        enter = fadeIn() + expandVertically()
                    ) {
                        Text(
                            text = if (isReset) {
                                "[$timeString] $ coramin-streak --reset-day-zero --target=\"$habitTitle\""
                            } else {
                                "[$timeString] $ coramin-streak --commit-goal --day=$targetDay/20 --phase=\"$phaseName\""
                            },
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 11.sp,
                            color = TerminalWhite,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // Line 2: Live ASCII Block Progress Bar + Percentage
                    AnimatedVisibility(
                        visible = visibleLogStage >= 2,
                        enter = fadeIn() + expandVertically()
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = asciiBar,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 12.sp,
                                    color = accentColor,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.testTag("cli_ascii_progress_bar")
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = String.format("%3d%% (%02d/20)", pct, filledBlocks),
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 12.sp,
                                        color = TerminalWhite,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Text(
                                        text = " ▋",
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 12.sp,
                                        color = accentColor.copy(alpha = cursorAlpha),
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            // 20-Slot Segmented Brutalist LED Matrix Bar
                            Brutalist20SlotLedBar(
                                filledSlots = filledBlocks,
                                isReset = isReset,
                                accentColor = accentColor
                            )
                        }
                    }

                    // Line 3: Verification / Phase Pipeline Output
                    AnimatedVisibility(
                        visible = visibleLogStage >= 3,
                        enter = fadeIn() + expandVertically()
                    ) {
                        Text(
                            text = if (isReset) {
                                ">> [WARN_0x00] MISSED DAY DETECTED -> STREAK WIPED TO DAY 00/20"
                            } else {
                                ">> [OK_0x${(targetDay * 17 + 42).toString(16).uppercase()}] GOAL VERIFIED: \"$habitTitle\" • PHASE: ${phaseName.uppercase()}"
                            },
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 11.sp,
                            color = if (isReset) LockdownRedBright else FreeGreen,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    // Line 4: Final Status Badge Row
                    AnimatedVisibility(
                        visible = visibleLogStage >= 4,
                        enter = fadeIn() + expandVertically()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isReset) {
                                    "STATUS: STREAK_RESET_TO_ZERO // REBUILD REQUIRED"
                                } else {
                                    "STATUS: DAY_${targetDay}_COMMITTED // ${20 - targetDay} DAYS TO MASTERY"
                                },
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 10.sp,
                                color = SteelSlate,
                                fontWeight = FontWeight.Bold
                            )

                            Surface(
                                color = accentColor.copy(alpha = 0.18f),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = if (isReset) "RESET: 0%" else "SYNCED • $pct%",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 10.sp,
                                    color = accentColor,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * 20-Slot Brutalist Segmented LED Matrix Canvas for crisp visual feedback
 * alongside the ASCII terminal bar.
 */
@Composable
fun Brutalist20SlotLedBar(
    filledSlots: Int,
    isReset: Boolean,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val animatedFill by animateFloatAsState(
        targetValue = filledSlots.toFloat(),
        animationSpec = tween(durationMillis = 380, easing = FastOutSlowInEasing),
        label = "ledSlotFill"
    )

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(14.dp)
    ) {
        val totalSlots = 20
        val gap = 3.dp.toPx()
        val slotWidth = ((size.width - gap * (totalSlots - 1)) / totalSlots).coerceAtLeast(2f)

        for (i in 0 until totalSlots) {
            val x = i * (slotWidth + gap)
            val isLit = (i + 1) <= animatedFill + 0.2f
            val slotColor = when {
                isReset -> LockdownRed.copy(alpha = 0.28f)
                !isLit -> ElevatedBunker
                i < 5 -> FreeCyan
                i < 14 -> RoyalViolet
                else -> FreeGreen
            }

            drawRoundRect(
                color = if (isLit) slotColor else ElevatedBunker,
                topLeft = Offset(x, 0f),
                size = Size(slotWidth, size.height),
                cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
            )
        }
    }
}

/**
 * Compact Per-Card Brutalist Command-Line Progress Bar embedded inside each Habit Card.
 * Animates automatically whenever the habit's streak day updates or when the user taps
 * to replay the CLI check-in sequence.
 */
@Composable
fun HabitCardCliProgressStrip(
    habit: HabitEntity,
    isCompletedToday: Boolean,
    onTriggerCliCheckIn: () -> Unit,
    modifier: Modifier = Modifier
) {
    var displayedBlocks by remember(habit.id) { mutableIntStateOf(habit.currentStreakDay) }
    var flashActive by remember { mutableStateOf(false) }

    LaunchedEffect(habit.currentStreakDay, isCompletedToday) {
        flashActive = true
        val start = (habit.currentStreakDay - 3).coerceAtLeast(0)
        for (b in start..habit.currentStreakDay.coerceIn(0, 20)) {
            displayedBlocks = b
            delay(45)
        }
        delay(250)
        flashActive = false
    }

    val filled = displayedBlocks.coerceIn(0, 20)
    val empty = (20 - filled).coerceAtLeast(0)
    val pct = ((filled / 20f) * 100f).roundToInt()
    val cliBar = "[" + "█".repeat(filled) + "░".repeat(empty) + "]"
    val activePhase = habit.activePhaseForNextDay()
    val statusColor = if (isCompletedToday) FreeGreen else FreeCyan

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable {
                if (!isCompletedToday && habit.currentStreakDay < 20) {
                    onTriggerCliCheckIn()
                }
            }
            .testTag("habit_cli_strip_${habit.id}"),
        color = Color(0xFF070B13),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .border(
                    width = if (flashActive) 1.5.dp else 1.dp,
                    color = if (flashActive) FreeGreen else statusColor.copy(alpha = 0.35f),
                    shape = RoundedCornerShape(14.dp)
                )
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.Bolt,
                        contentDescription = null,
                        tint = statusColor,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = if (isCompletedToday) {
                            "$ habit-sync --status=COMMITTED"
                        } else {
                            "$ habit-sync --day=${habit.currentStreakDay + 1}"
                        },
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 10.sp,
                        color = statusColor,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Text(
                    text = "${activePhase.phaseName.uppercase()} • $pct%",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 10.sp,
                    color = WarningAmber,
                    fontWeight = FontWeight.ExtraBold,
                    softWrap = false,
                    maxLines = 1
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = cliBar,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 11.sp,
                    color = statusColor,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = String.format("DAY %02d/20", filled),
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 11.sp,
                    color = TerminalWhite,
                    fontWeight = FontWeight.ExtraBold,
                    softWrap = false,
                    maxLines = 1
                )
            }
        }
    }
}
