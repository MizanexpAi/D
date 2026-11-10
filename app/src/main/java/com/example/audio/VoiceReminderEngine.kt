package com.example.audio

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.widget.Toast
import com.example.data.HabitEntity
import java.time.LocalDate
import java.time.LocalTime
import java.util.Locale

data class HabitVoiceSchedule(
    val habitId: Long,
    val enabled: Boolean,
    val hour: Int,
    val minute: Int
) {
    val hour24: Int get() = hour

    fun formattedTime(): String {
        val amPm = if (hour < 12) "AM" else "PM"
        val displayHour = when {
            hour == 0 -> 12
            hour > 12 -> hour - 12
            else -> hour
        }
        return String.format(Locale.US, "%02d:%02d %s", displayHour, minute, amPm)
    }
}

/**
 * Real Android TextToSpeech (TTS) Voice Reminder Engine for Habit Tracker & Time-Wasting Warnings.
 * Automatically speaks out loud when a habit's scheduled time arrives!
 */
object VoiceReminderEngine {

    @Volatile
    private var tts: TextToSpeech? = null

    @Volatile
    private var isTtsReady: Boolean = false

    @Volatile
    private var pendingUtterance: String? = null

    private fun ensureInitialized(context: Context) {
        if (tts != null) return
        synchronized(this) {
            if (tts != null) return
            val appCtx = context.applicationContext
            tts = TextToSpeech(appCtx) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    val engine = tts ?: return@TextToSpeech
                    val bnBd = Locale("bn", "BD")
                    val bnIn = Locale("bn", "IN")
                    val langResult = engine.isLanguageAvailable(bnBd)
                    if (langResult >= TextToSpeech.LANG_AVAILABLE) {
                        engine.language = bnBd
                    } else if (engine.isLanguageAvailable(bnIn) >= TextToSpeech.LANG_AVAILABLE) {
                        engine.language = bnIn
                    } else {
                        engine.language = Locale.US
                    }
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
        ensureInitialized(context)
        playAttentionChime()

        val engine = tts
        val bnAvailable = engine != null && (
            engine.isLanguageAvailable(Locale("bn", "BD")) >= TextToSpeech.LANG_AVAILABLE ||
                engine.isLanguageAvailable(Locale("bn", "IN")) >= TextToSpeech.LANG_AVAILABLE
            )

        val extraPlan = if (actionPlan.isNotBlank()) " আজকের লক্ষ্য: $actionPlan।" else ""
        val speechText = if (bnAvailable) {
            "সময় হয়েছে! এখন আপনার হ্যাবিট শুরু করার সময়: $habitTitle।$extraPlan অবহেলা না করে এখনই শুরু করুন!"
        } else {
            "Attention! It is time for your scheduled habit: $habitTitle. Start right now!"
        }

        Handler(Looper.getMainLooper()).post {
            Toast.makeText(
                context.applicationContext,
                "🔊 Voice Reminder: $habitTitle এর সময় হয়েছে!",
                Toast.LENGTH_LONG
            ).show()
        }

        if (isTtsReady) {
            speakInternal(speechText)
        } else {
            pendingUtterance = speechText
        }
    }

    fun speakMotivationWarningNow(context: Context, customQuote: String) {
        ensureInitialized(context)
        val engine = tts
        val bnAvailable = engine != null && (
            engine.isLanguageAvailable(Locale("bn", "BD")) >= TextToSpeech.LANG_AVAILABLE ||
                engine.isLanguageAvailable(Locale("bn", "IN")) >= TextToSpeech.LANG_AVAILABLE
            )

        val speechText = if (bnAvailable) {
            "সতর্কবার্তা! সময় নষ্ট বন্ধ করুন! $customQuote"
        } else {
            "Warning! Stop wasting your study time! $customQuote"
        }

        if (isTtsReady) {
            speakInternal(speechText)
        } else {
            pendingUtterance = speechText
        }
    }

    private fun playAttentionChime() {
        try {
            val tone = ToneGenerator(AudioManager.STREAM_ALARM, 90)
            tone.startTone(ToneGenerator.TONE_PROP_BEEP2, 320)
        } catch (_: Throwable) {
        }
    }

    fun getHabitSchedule(context: Context, habitId: Long, defaultIndex: Int = 0): HabitVoiceSchedule {
        val prefs = context.getSharedPreferences("coramin_os_prefs", Context.MODE_PRIVATE)
        val defaultHour = when (defaultIndex % 3) {
            0 -> 7
            1 -> 14
            else -> 20
        }
        val enabled = prefs.getBoolean("habit_voice_enabled_$habitId", true)
        val hour = prefs.getInt("habit_voice_hour_$habitId", defaultHour).coerceIn(0, 23)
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
        minute: Int
    ) {
        val prefs = context.getSharedPreferences("coramin_os_prefs", Context.MODE_PRIVATE)
        prefs.edit()
            .putBoolean("habit_voice_enabled_$habitId", enabled)
            .putInt("habit_voice_hour_$habitId", hour24.coerceIn(0, 23))
            .putInt("habit_voice_min_$habitId", minute.coerceIn(0, 59))
            .remove("habit_voice_last_fired_day_$habitId")
            .apply()
    }

    /**
     * Called every few seconds by LockdownForegroundService to automatically speak out loud
     * as soon as the clock matches any habit's scheduled reminder time!
     */
    fun checkAndTriggerDueHabitVoiceReminders(context: Context, habits: List<HabitEntity>) {
        if (habits.isEmpty()) return
        val now = LocalTime.now()
        val todayEpoch = LocalDate.now().toEpochDay()
        val prefs = context.getSharedPreferences("coramin_os_prefs", Context.MODE_PRIVATE)

        habits.forEachIndexed { idx, habit ->
            val schedule = getHabitSchedule(context, habit.id, idx)
            if (!schedule.enabled) return@forEachIndexed

            if (now.hour == schedule.hour && now.minute == schedule.minute) {
                val lastFiredKey = "habit_voice_last_fired_${habit.id}_${schedule.hour}_${schedule.minute}"
                val lastFiredDay = prefs.getLong(lastFiredKey, -1L)
                if (lastFiredDay != todayEpoch) {
                    prefs.edit().putLong(lastFiredKey, todayEpoch).apply()
                    speakHabitReminderNow(context, habit.title)
                }
            }
        }
    }
}
