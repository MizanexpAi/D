package com.example.audio

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.speech.tts.TextToSpeech
import android.widget.Toast
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.data.HabitEntity
import com.example.service.HabitReminderReceiver
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.util.Locale

data class HabitVoiceSchedule(
    val habitId: Long,
    val enabled: Boolean,
    val hour: Int,
    val minute: Int
) {
    val hour24: Int get() = hour

    val isPm: Boolean get() = hour >= 12

    val hour12: Int
        get() = when {
            hour == 0 -> 12
            hour > 12 -> hour - 12
            else -> hour
        }

    fun formattedTime(): String {
        val amPm = if (hour < 12) "AM" else "PM"
        return String.format(Locale.US, "%02d:%02d %s", hour12, minute, amPm)
    }
}

/**
 * Real Android TextToSpeech (TTS) + AlarmManager + High-Priority Notification Reminder Engine
 * for Habit Tracker & Time-Wasting Warnings.
 * Automatically triggers notification + chime + voice announcement at the scheduled time!
 */
object VoiceReminderEngine {

    private const val REMINDER_CHANNEL_ID = "coramin_habit_voice_reminder_channel"

    @Volatile
    private var tts: TextToSpeech? = null

    @Volatile
    private var isTtsReady: Boolean = false

    @Volatile
    private var pendingUtterance: String? = null

    private fun ensureInitialized(context: Context) {
        if (tts != null && isTtsReady) return
        synchronized(this) {
            if (tts != null) return
            val appCtx = context.applicationContext
            tts = TextToSpeech(appCtx) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    val engine = tts ?: return@TextToSpeech
                    runCatching {
                        engine.setAudioAttributes(
                            AudioAttributes.Builder()
                                .setUsage(AudioAttributes.USAGE_ALARM)
                                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                                .build()
                        )
                    }
                    engine.language = Locale.US
                    engine.setSpeechRate(0.95f)
                    engine.setPitch(1.0f)
                    isTtsReady = true
                    pendingUtterance?.let { text ->
                        pendingUtterance = null
                        speakInternal(text)
                    }
                }
            }
        }
    }

    private fun speakInternal(text: String) {
        try {
            val params = Bundle().apply {
                putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, 1.0f)
                putInt(TextToSpeech.Engine.KEY_PARAM_STREAM, AudioManager.STREAM_ALARM)
            }
            tts?.speak(text, TextToSpeech.QUEUE_FLUSH, params, "coramin_voice_${System.currentTimeMillis()}")
        } catch (_: Throwable) {
        }
    }

    fun speakHabitReminderNow(
        context: Context,
        habitTitle: String,
        actionPlan: String = ""
    ) {
        val appCtx = context.applicationContext
        ensureInitialized(appCtx)
        playAttentionChimeAndVibrate(appCtx)
        postHabitReminderNotification(appCtx, habitTitle, actionPlan)

        val extraPlan = if (actionPlan.isNotBlank()) " Today's goal: $actionPlan." else ""
        val speechText = "Attention! It is time for your scheduled habit: $habitTitle.$extraPlan Start right now!"

        Handler(Looper.getMainLooper()).post {
            runCatching {
                Toast.makeText(
                    appCtx,
                    "🔔 Habit Reminder: $habitTitle!",
                    Toast.LENGTH_LONG
                ).show()
            }
        }

        if (isTtsReady) {
            speakInternal(speechText)
        } else {
            pendingUtterance = speechText
        }
    }

    fun speakMotivationWarningNow(context: Context, customQuote: String) {
        val appCtx = context.applicationContext
        ensureInitialized(appCtx)
        val speechText = "Warning! Stop wasting your study time! $customQuote"

        if (isTtsReady) {
            speakInternal(speechText)
        } else {
            pendingUtterance = speechText
        }
    }

    /**
     * Speaks a context-specific warning line directly without prepending study-hour wording,
     * so Anti-Uninstall, 3/57 Cooldown, YouTube Shorts, Website, and Study Hour alerts stay distinct.
     */
    fun speakContextWarningNow(context: Context, speechText: String) {
        val clean = speechText.trim()
        if (clean.isEmpty()) return
        val appCtx = context.applicationContext
        ensureInitialized(appCtx)
        if (isTtsReady) {
            speakInternal(clean)
        } else {
            pendingUtterance = clean
        }
    }

    private fun playAttentionChimeAndVibrate(context: Context) {
        runCatching {
            val toneGen = ToneGenerator(AudioManager.STREAM_ALARM, 95)
            toneGen.startTone(ToneGenerator.TONE_PROP_BEEP2, 450)
            Handler(Looper.getMainLooper()).postDelayed({
                runCatching { toneGen.release() }
            }, 600L)
        }
        runCatching {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (vibrator != null && vibrator.hasVibrator()) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator.vibrate(
                        VibrationEffect.createWaveform(longArrayOf(0, 280, 140, 350), -1)
                    )
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(500L)
                }
            }
        }
    }

    private fun postHabitReminderNotification(
        context: Context,
        habitTitle: String,
        actionPlan: String
    ) {
        try {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val channel = NotificationChannel(
                    REMINDER_CHANNEL_ID,
                    "Habit Voice & Alarm Reminders",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "High-priority alerts and voice reminders for scheduled 20-Day Habits"
                    enableVibration(true)
                }
                nm.createNotificationChannel(channel)
            }

            val openIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pendingOpen = PendingIntent.getActivity(
                context,
                habitTitle.hashCode(),
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val bodyText = if (actionPlan.isNotBlank()) {
                "It's time for '$habitTitle' • Goal: $actionPlan"
            } else {
                "It's time to complete your scheduled habit: '$habitTitle'!"
            }

            val notification = NotificationCompat.Builder(context, REMINDER_CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle("🔔 Habit Reminder: $habitTitle")
                .setContentText(bodyText)
                .setStyle(NotificationCompat.BigTextStyle().bigText(bodyText))
                .setPriority(NotificationCompat.PRIORITY_MAX)
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setAutoCancel(true)
                .setContentIntent(pendingOpen)
                .build()

            nm.notify(7000 + (habitTitle.hashCode() and 0x0FFF), notification)
        } catch (_: Throwable) {
        }
    }

    fun getHabitSchedule(context: Context, habitId: Long, defaultIndex: Int = 0): HabitVoiceSchedule {
        val prefs = context.getSharedPreferences("coramin_os_prefs", Context.MODE_PRIVATE)
        val enabled = prefs.getBoolean("habit_voice_enabled_$habitId", true)
        val hour = prefs.getInt("habit_voice_hour_$habitId", 7).coerceIn(0, 23)
        val minute = prefs.getInt("habit_voice_min_$habitId", 0).coerceIn(0, 59)
        return HabitVoiceSchedule(
            habitId = habitId,
            enabled = enabled,
            hour = hour,
            minute = minute
        )
    }

    fun saveHabitSchedule(
        context: Context,
        habitId: Long,
        enabled: Boolean,
        hour24: Int,
        minute: Int,
        habitTitle: String = ""
    ) {
        val safeHour = hour24.coerceIn(0, 23)
        val safeMin = minute.coerceIn(0, 59)
        val prefs = context.getSharedPreferences("coramin_os_prefs", Context.MODE_PRIVATE)
        val editor = prefs.edit()
            .putBoolean("habit_voice_enabled_$habitId", enabled)
            .putInt("habit_voice_hour_$habitId", safeHour)
            .putInt("habit_voice_min_$habitId", safeMin)
            .remove("habit_voice_last_fired_day_$habitId")
            .remove("habit_voice_last_fired_${habitId}_${safeHour}_${safeMin}")

        // Also clear any previous fired markers for this habitId today so updated time fires immediately when reached
        for (key in prefs.all.keys.toList()) {
            if (key.startsWith("habit_voice_last_fired_${habitId}_")) {
                editor.remove(key)
            }
        }
        editor.commit()

        ensureInitialized(context)
        if (enabled) {
            scheduleExactAlarmForHabit(context, habitId, habitTitle, safeHour, safeMin)
        } else {
            cancelAlarmForHabit(context, habitId)
        }
    }

    fun scheduleExactAlarmForHabit(
        context: Context,
        habitId: Long,
        habitTitle: String,
        hour24: Int,
        minute: Int
    ) {
        try {
            val appCtx = context.applicationContext
            val am = appCtx.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
            val intent = Intent(appCtx, HabitReminderReceiver::class.java).apply {
                action = HabitReminderReceiver.ACTION_HABIT_REMINDER_ALARM
                putExtra(HabitReminderReceiver.EXTRA_HABIT_ID, habitId)
                putExtra(HabitReminderReceiver.EXTRA_HABIT_TITLE, habitTitle)
            }
            val requestCode = (habitId.toInt() and 0x0FFFFFFF) + 4000
            val pendingIntent = PendingIntent.getBroadcast(
                appCtx,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val now = LocalDateTime.now()
            var target = now.withHour(hour24.coerceIn(0, 23))
                .withMinute(minute.coerceIn(0, 59))
                .withSecond(0)
                .withNano(0)
            if (target.isBefore(now)) {
                target = target.plusDays(1)
            }

            val triggerAtMillis = target.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                runCatching {
                    am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
                }.onFailure {
                    runCatching {
                        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
                    }
                }
            } else {
                am.setExact(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
            }
        } catch (_: Throwable) {
        }
    }

    fun cancelAlarmForHabit(context: Context, habitId: Long) {
        try {
            val appCtx = context.applicationContext
            val am = appCtx.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
            val intent = Intent(appCtx, HabitReminderReceiver::class.java).apply {
                action = HabitReminderReceiver.ACTION_HABIT_REMINDER_ALARM
            }
            val requestCode = (habitId.toInt() and 0x0FFFFFFF) + 4000
            val pendingIntent = PendingIntent.getBroadcast(
                appCtx,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            am.cancel(pendingIntent)
        } catch (_: Throwable) {
        }
    }

    fun isHabitTimerLocked(context: Context, habitId: Long): Boolean {
        val prefs = context.getSharedPreferences("coramin_os_prefs", Context.MODE_PRIVATE)
        val untilMs = prefs.getLong("habit_lock_until_ms_$habitId", 0L)
        if (untilMs <= 0L) return false
        val now = System.currentTimeMillis()
        if (now >= untilMs) {
            prefs.edit()
                .remove("habit_lock_until_ms_$habitId")
                .putBoolean("habit_simple_locked_$habitId", false)
                .apply()
            return false
        }
        return true
    }

    fun isHabitLocked(context: Context, habitId: Long): Boolean {
        if (isHabitTimerLocked(context, habitId)) return true
        val prefs = context.getSharedPreferences("coramin_os_prefs", Context.MODE_PRIVATE)
        return prefs.getBoolean("habit_simple_locked_$habitId", false)
    }

    fun getHabitLockRemainingLabel(context: Context, habitId: Long): String {
        val prefs = context.getSharedPreferences("coramin_os_prefs", Context.MODE_PRIVATE)
        val untilMs = prefs.getLong("habit_lock_until_ms_$habitId", 0L)
        val now = System.currentTimeMillis()
        if (untilMs > now) {
            val remMs = untilMs - now
            val totalHours = remMs / (1000L * 60L * 60L)
            val days = totalHours / 24L
            val hours = totalHours % 24L
            return if (days > 0L) "🔒 ${days}d ${hours}h" else "🔒 ${hours}h"
        }
        return if (prefs.getBoolean("habit_simple_locked_$habitId", false)) {
            "🔒 Locked"
        } else {
            ""
        }
    }

    fun toggleHabitSimpleLock(context: Context, habitId: Long): Boolean {
        if (isHabitTimerLocked(context, habitId)) {
            return true
        }
        val prefs = context.getSharedPreferences("coramin_os_prefs", Context.MODE_PRIVATE)
        val next = !prefs.getBoolean("habit_simple_locked_$habitId", false)
        prefs.edit().putBoolean("habit_simple_locked_$habitId", next).commit()
        return next
    }

    fun lockHabitForDays(context: Context, habitId: Long, days: Int) {
        val safeDays = days.coerceIn(1, 365)
        val prefs = context.getSharedPreferences("coramin_os_prefs", Context.MODE_PRIVATE)
        val requestedUntil = System.currentTimeMillis() + (safeDays.toLong() * 24L * 60L * 60L * 1000L)
        val existingUntil = prefs.getLong("habit_lock_until_ms_$habitId", 0L)
        prefs.edit()
            .putBoolean("habit_simple_locked_$habitId", true)
            .putLong("habit_lock_until_ms_$habitId", maxOf(existingUntil, requestedUntil))
            .commit()
    }

    fun cleanupDeletedHabitPrefs(context: Context, habitId: Long) {
        cancelAlarmForHabit(context, habitId)
        val prefs = context.getSharedPreferences("coramin_os_prefs", Context.MODE_PRIVATE)
        val editor = prefs.edit()
            .remove("habit_voice_enabled_$habitId")
            .remove("habit_voice_hour_$habitId")
            .remove("habit_voice_min_$habitId")
            .remove("habit_simple_locked_$habitId")
            .remove("habit_lock_until_ms_$habitId")
        for (key in prefs.all.keys.toList()) {
            if (key.startsWith("habit_voice_last_fired_${habitId}_")) {
                editor.remove(key)
            }
        }
        editor.commit()
    }

    fun syncAllHabitAlarms(context: Context, habits: List<HabitEntity>) {
        ensureInitialized(context)
        for (habit in habits) {
            val sched = getHabitSchedule(context, habit.id)
            if (sched.enabled) {
                scheduleExactAlarmForHabit(context, habit.id, habit.title, sched.hour, sched.minute)
            }
        }
    }

    /**
     * Called every few seconds by CoraminFocusAccessibilityService, LockdownForegroundService,
     * and CoraminViewModel to automatically speak out loud & post notification when a habit's scheduled time arrives!
     */
    fun checkAndTriggerDueHabitVoiceReminders(context: Context, habits: List<HabitEntity>) {
        if (habits.isEmpty()) return
        val now = LocalTime.now()
        val todayEpoch = LocalDate.now().toEpochDay()
        val prefs = context.getSharedPreferences("coramin_os_prefs", Context.MODE_PRIVATE)

        for (habit in habits) {
            val schedule = getHabitSchedule(context, habit.id)
            if (!schedule.enabled) continue

            if (now.hour == schedule.hour && now.minute == schedule.minute) {
                val lastFiredKey = "habit_voice_last_fired_${habit.id}_${schedule.hour}_${schedule.minute}"
                val lastFiredDay = prefs.getLong(lastFiredKey, -1L)
                if (lastFiredDay != todayEpoch) {
                    prefs.edit().putLong(lastFiredKey, todayEpoch).commit()
                    val actionPlan = habit.activePhaseForNextDay().dailyActionPlan
                    speakHabitReminderNow(context, habit.title, actionPlan)
                }
            }
        }
    }
}
