package com.example.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment as GlanceAlignment
import androidx.glance.layout.Box as GlanceBox
import androidx.glance.layout.Column as GlanceColumn
import androidx.glance.layout.Row as GlanceRow
import androidx.glance.layout.Spacer as GlanceSpacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth as glanceFillMaxWidth
import androidx.glance.layout.height as glanceHeight
import androidx.glance.layout.padding as glancePadding
import androidx.glance.layout.width as glanceWidth
import androidx.glance.text.FontWeight as GlanceFontWeight
import androidx.glance.text.Text as GlanceText
import androidx.glance.text.TextStyle as GlanceTextStyle
import androidx.glance.unit.ColorProvider
import com.example.MainActivity
import com.example.data.CoraminDatabase
import com.example.data.HabitEntity
import com.example.ui.theme.BorderHairline
import com.example.ui.theme.BunkerSurface
import com.example.ui.theme.ElevatedBunker
import com.example.ui.theme.FreeCyan
import com.example.ui.theme.FreeGreen
import com.example.ui.theme.LockdownRed
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.RoyalViolet
import com.example.ui.theme.SteelSlate
import com.example.ui.theme.TerminalWhite
import com.example.ui.theme.WarningAmber
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

const val EXTRA_QUICK_LAUNCH_57_3_TIMER = "extra_quick_launch_57_3_timer"
val QUICK_LAUNCH_PARAM_KEY = ActionParameters.Key<Boolean>(EXTRA_QUICK_LAUNCH_57_3_TIMER)

data class WidgetStreakSnapshot(
    val topHabitTitle: String,
    val currentStreakDay: Int,
    val phaseName: String,
    val completedTodayCount: Int,
    val totalHabitsCount: Int,
    val mainFocus: String,
    val todayReadingMinutes: Int
)

/**
 * Jetpack Glance Home Screen AppWidget for Coramin OS:
 * Displays live 20-Day Habit Streak status + Phase + a Quick-Launch button
 * to immediately start the 57/3 Study Lockdown Timer.
 */
class CoraminGlanceAppWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snapshot = loadWidgetSnapshot(context)

        provideContent {
            GlanceTheme {
                CoraminGlanceWidgetContent(snapshot = snapshot)
            }
        }
    }

    @Composable
    private fun CoraminGlanceWidgetContent(snapshot: WidgetStreakSnapshot) {
        val bgDark = ColorProvider(Color(0xFF0A0E17))
        val cardSurface = ColorProvider(Color(0xFF131926))
        val pillSurface = ColorProvider(Color(0xFF1C2539))
        val cyanAccent = ColorProvider(Color(0xFF00D2FF))
        val greenAccent = ColorProvider(Color(0xFF00E676))
        val amberAccent = ColorProvider(Color(0xFFFFAB00))
        val redButton = ColorProvider(Color(0xFFFF3864))
        val whiteText = ColorProvider(Color(0xFFF8FAFC))
        val mutedText = ColorProvider(Color(0xFF94A3B8))

        val filledDots = (snapshot.currentStreakDay / 2).coerceIn(1, 10)
        val progressDots = "●".repeat(filledDots) + "○".repeat((10 - filledDots).coerceAtLeast(0))

        GlanceBox(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(bgDark)
                .cornerRadius(20.dp)
                .glancePadding(12.dp)
        ) {
            GlanceColumn(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .background(cardSurface)
                    .cornerRadius(16.dp)
                    .glancePadding(12.dp),
                verticalAlignment = GlanceAlignment.Vertical.CenterVertically
            ) {
                // Row 1: App Identity + 20-Day Streak Badge
                GlanceRow(
                    modifier = GlanceModifier.glanceFillMaxWidth(),
                    verticalAlignment = GlanceAlignment.Vertical.CenterVertically
                ) {
                    GlanceColumn(modifier = GlanceModifier.defaultWeight()) {
                        GlanceText(
                            text = "Coramin OS • 20d Habit Tracker",
                            style = GlanceTextStyle(
                                color = cyanAccent,
                                fontSize = 11.sp,
                                fontWeight = GlanceFontWeight.Bold
                            )
                        )
                        GlanceText(
                            text = snapshot.topHabitTitle,
                            style = GlanceTextStyle(
                                color = whiteText,
                                fontSize = 15.sp,
                                fontWeight = GlanceFontWeight.Bold
                            ),
                            maxLines = 1
                        )
                    }

                    GlanceBox(
                        modifier = GlanceModifier
                            .background(pillSurface)
                            .cornerRadius(10.dp)
                            .glancePadding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        GlanceText(
                            text = "🔥 Day ${snapshot.currentStreakDay}/20",
                            style = GlanceTextStyle(
                                color = amberAccent,
                                fontSize = 12.sp,
                                fontWeight = GlanceFontWeight.Bold
                            )
                        )
                    }
                }

                GlanceSpacer(modifier = GlanceModifier.glanceHeight(6.dp))

                // Row 2: Visual 20-Day Streak Progress + Phase Status
                GlanceRow(
                    modifier = GlanceModifier.glanceFillMaxWidth(),
                    verticalAlignment = GlanceAlignment.Vertical.CenterVertically
                ) {
                    GlanceText(
                        text = "$progressDots  •  ${snapshot.phaseName}",
                        style = GlanceTextStyle(
                            color = greenAccent,
                            fontSize = 11.sp,
                            fontWeight = GlanceFontWeight.Medium
                        ),
                        modifier = GlanceModifier.defaultWeight()
                    )

                    GlanceText(
                        text = "${snapshot.completedTodayCount}/${snapshot.totalHabitsCount} Done Today",
                        style = GlanceTextStyle(
                            color = mutedText,
                            fontSize = 10.sp
                        )
                    )
                }

                GlanceSpacer(modifier = GlanceModifier.glanceHeight(10.dp))

                // Row 3: Quick-Launch Button to Start 57/3 Study Timer
                GlanceRow(
                    modifier = GlanceModifier.glanceFillMaxWidth(),
                    verticalAlignment = GlanceAlignment.Vertical.CenterVertically
                ) {
                    GlanceBox(
                        modifier = GlanceModifier
                            .defaultWeight()
                            .background(redButton)
                            .cornerRadius(12.dp)
                            .clickable(
                                actionStartActivity<MainActivity>(
                                    actionParametersOf(QUICK_LAUNCH_PARAM_KEY to true)
                                )
                            )
                            .glancePadding(vertical = 8.dp, horizontal = 12.dp),
                        contentAlignment = GlanceAlignment.Center
                    ) {
                        GlanceText(
                            text = "⚡ Start 57/3 Study Timer",
                            style = GlanceTextStyle(
                                color = whiteText,
                                fontSize = 12.sp,
                                fontWeight = GlanceFontWeight.Bold
                            )
                        )
                    }

                    GlanceSpacer(modifier = GlanceModifier.glanceWidth(8.dp))

                    GlanceBox(
                        modifier = GlanceModifier
                            .background(pillSurface)
                            .cornerRadius(12.dp)
                            .clickable(actionStartActivity<MainActivity>())
                            .glancePadding(vertical = 8.dp, horizontal = 10.dp),
                        contentAlignment = GlanceAlignment.Center
                    ) {
                        GlanceText(
                            text = "${snapshot.todayReadingMinutes}m Read",
                            style = GlanceTextStyle(
                                color = cyanAccent,
                                fontSize = 11.sp,
                                fontWeight = GlanceFontWeight.Bold
                            )
                        )
                    }
                }
            }
        }
    }

    companion object {
        suspend fun loadWidgetSnapshot(context: Context): WidgetStreakSnapshot =
            withContext(Dispatchers.IO) {
                val db = CoraminDatabase.getInstance(context)
                val habits: List<HabitEntity> = runCatching { db.coraminDao().getAllHabitsOnce() }
                    .getOrNull()
                    .orEmpty()
                val todayEpoch = LocalDate.now().toEpochDay()
                val topHabit = habits.maxByOrNull { it.currentStreakDay }
                val completedToday = habits.count { it.lastCompletedEpochDay == todayEpoch }

                val prefs = context.getSharedPreferences("coramin_os_prefs", Context.MODE_PRIVATE)
                val mainFocus = prefs.getString("main_focus", "Complete 57m Deep Study Block")
                    ?: "Complete 57m Deep Study Block"
                val todayReadingSec = prefs.getLong("today_active_reading_sec", 0L)

                WidgetStreakSnapshot(
                    topHabitTitle = topHabit?.title ?: "20-Day Deep Study Streak",
                    currentStreakDay = topHabit?.currentStreakDay ?: 8,
                    phaseName = topHabit?.activePhaseForNextDay()?.phaseName ?: "Intensity Phase",
                    completedTodayCount = completedToday,
                    totalHabitsCount = habits.size.coerceAtLeast(1),
                    mainFocus = mainFocus,
                    todayReadingMinutes = (todayReadingSec / 60L).toInt()
                )
            }

        suspend fun refreshAllWidgets(context: Context) {
            runCatching {
                CoraminGlanceAppWidget().updateAll(context)
            }
        }

        fun requestPinGlanceWidget(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val appWidgetManager = context.getSystemService(AppWidgetManager::class.java)
                val provider = ComponentName(context, CoraminGlanceWidgetReceiver::class.java)
                if (appWidgetManager != null && appWidgetManager.isRequestPinAppWidgetSupported) {
                    appWidgetManager.requestPinAppWidget(provider, null, null)
                    Toast.makeText(
                        context,
                        "Pinning Coramin OS Glance Widget to Home Screen...",
                        Toast.LENGTH_SHORT
                    ).show()
                    return
                }
            }
            Toast.makeText(
                context,
                "Long-press your Android Home Screen -> Widgets -> Coramin OS to add the widget!",
                Toast.LENGTH_LONG
            ).show()
        }
    }
}

class CoraminGlanceWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = CoraminGlanceAppWidget()
}

/**
 * Interactive In-App Preview & 1-Tap Launcher Pin Card for the Coramin OS Glance Home Screen Widget.
 * Shows the live 20-Day Habit Streak status and a quick-launch button to start the 57/3 study timer.
 */
@Composable
fun GlanceHomeScreenWidgetCard(
    habits: List<HabitEntity>,
    todayReadingMinutes: Int,
    is57mLockActive: Boolean,
    remainingCycleSeconds: Int,
    onQuickStart57_3Timer: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val todayEpoch = LocalDate.now().toEpochDay()
    val topHabit = habits.maxByOrNull { it.currentStreakDay }
    val streakDay = topHabit?.currentStreakDay ?: 0
    val habitTitle = topHabit?.title ?: "20-Day Deep Study Habit"
    val phaseName = topHabit?.activePhaseForNextDay()?.phaseName ?: "Foundation"
    val completedToday = habits.count { it.lastCompletedEpochDay == todayEpoch }
    val streakFraction = (streakDay / 20f).coerceIn(0.06f, 1f)

    val remMin = remainingCycleSeconds / 60
    val remSec = remainingCycleSeconds % 60

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("glance_home_widget_card"),
        color = BunkerSurface,
        shape = RoundedCornerShape(24.dp),
        shadowElevation = 8.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            RoyalViolet.copy(alpha = 0.2f),
                            FreeCyan.copy(alpha = 0.12f),
                            BunkerSurface
                        )
                    )
                )
                .border(1.dp, FreeCyan.copy(alpha = 0.4f), RoundedCornerShape(24.dp))
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Card Header + Pin to Home Screen Button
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
                            imageVector = Icons.Default.Widgets,
                            contentDescription = null,
                            tint = FreeCyan,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Home Screen Glance Widget",
                            style = MaterialTheme.typography.titleMedium,
                            color = TerminalWhite,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Live 20-day streak & 1-tap 57/3 study timer on your launcher",
                            style = MaterialTheme.typography.bodySmall,
                            color = SteelSlate
                        )
                    }
                }

                OutlinedButton(
                    onClick = {
                        scope.launch {
                            CoraminGlanceAppWidget.refreshAllWidgets(context)
                        }
                        CoraminGlanceAppWidget.requestPinGlanceWidget(context)
                    },
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("btn_pin_glance_widget")
                ) {
                    Text(
                        text = "Add to Home",
                        style = MaterialTheme.typography.labelSmall,
                        color = FreeCyan,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Live Home Screen Widget Replica Frame
            Surface(
                color = ObsidianBlack,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.5.dp, BorderHairline, RoundedCornerShape(20.dp))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Coramin OS • 20d Habit Streak",
                                style = MaterialTheme.typography.labelSmall,
                                color = FreeCyan,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = habitTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = TerminalWhite,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Surface(
                            color = WarningAmber.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(50)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.LocalFireDepartment,
                                    contentDescription = null,
                                    tint = WarningAmber,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "Day $streakDay / 20",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = WarningAmber,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }

                    // Streak Progress Bar + Phase Info
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        LinearProgressIndicator(
                            progress = { streakFraction },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(7.dp)
                                .clip(RoundedCornerShape(50)),
                            color = FreeGreen,
                            trackColor = ElevatedBunker
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Phase: $phaseName",
                                style = MaterialTheme.typography.labelSmall,
                                color = FreeGreen,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "$completedToday/${habits.size.coerceAtLeast(1)} done today • ${todayReadingMinutes}m read",
                                style = MaterialTheme.typography.labelSmall,
                                color = SteelSlate,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    // Widget Quick-Launch 57/3 Study Timer Button
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = {
                                onQuickStart57_3Timer()
                                scope.launch {
                                    CoraminGlanceAppWidget.refreshAllWidgets(context)
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = LockdownRed,
                                contentColor = TerminalWhite
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("btn_widget_quick_start_57_3")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Bolt,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Quick-Launch 57/3 Study Timer",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Surface(
                            color = ElevatedBunker,
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                text = String.format("%02d:%02d", remMin, remSec),
                                style = MaterialTheme.typography.labelLarge,
                                color = if (is57mLockActive) FreeCyan else FreeGreen,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
