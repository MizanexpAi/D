package com.example.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.audio.VoiceReminderEngine
import com.example.data.CoraminDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate

class HabitReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val appCtx = context.applicationContext
        val habitId = intent?.getLongExtra(EXTRA_HABIT_ID, -1L) ?: -1L
        val habitTitleFromIntent = intent?.getStringExtra(EXTRA_HABIT_TITLE).orEmpty()

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val db = CoraminDatabase.getInstance(appCtx)
                val habits = db.coraminDao().getAllHabitsOnce()
                val targetHabit = habits.firstOrNull { it.id == habitId }
                val title = targetHabit?.title?.ifBlank { null } ?: habitTitleFromIntent
                val actionPlan = targetHabit?.activePhaseForNextDay()?.dailyActionPlan.orEmpty()

                if (title.isNotBlank()) {
                    val schedule = VoiceReminderEngine.getHabitSchedule(appCtx, habitId)
                    if (schedule.enabled) {
                        val todayEpoch = LocalDate.now().toEpochDay()
                        val prefs = appCtx.getSharedPreferences("coramin_os_prefs", Context.MODE_PRIVATE)
                        val lastFiredKey = "habit_voice_last_fired_${habitId}_${schedule.hour}_${schedule.minute}"
                        val lastFiredDay = prefs.getLong(lastFiredKey, -1L)
                        if (lastFiredDay != todayEpoch) {
                            prefs.edit().putLong(lastFiredKey, todayEpoch).apply()
                            VoiceReminderEngine.speakHabitReminderNow(appCtx, title, actionPlan)
                        }
                        // Reschedule for tomorrow
                        VoiceReminderEngine.scheduleExactAlarmForHabit(
                            appCtx,
                            habitId,
                            title,
                            schedule.hour,
                            schedule.minute
                        )
                    }
                } else {
                    VoiceReminderEngine.checkAndTriggerDueHabitVoiceReminders(appCtx, habits)
                }
            } catch (_: Throwable) {
            } finally {
                runCatching { pendingResult.finish() }
            }
        }
    }

    companion object {
        const val ACTION_HABIT_REMINDER_ALARM = "com.example.service.ACTION_HABIT_REMINDER_ALARM"
        const val EXTRA_HABIT_ID = "extra_habit_id"
        const val EXTRA_HABIT_TITLE = "extra_habit_title"
    }
}
