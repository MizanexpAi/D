package com.example.floating

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

enum class QuizTickEvent {
    NONE,
    URGENT_SECOND_TICK,
    QUESTION_ADVANCED,
    TIME_UP_AWAITING_CHOICE,
    QUIZ_ALL_COMPLETED
}

data class QuizQuestionTimeLog(
    val questionNumber: Int,
    val allocatedSeconds: Int,
    val spentMillis: Long,
    val extraMillis: Long,
    val completed: Boolean,
    val timestampMs: Long = System.currentTimeMillis()
) {
    val spentWholeSeconds: Int
        get() = ((spentMillis + 500L) / 1000L).toInt().coerceAtLeast(1)

    val extraWholeSeconds: Int
        get() = ((extraMillis + 500L) / 1000L).toInt().coerceAtLeast(0)
}

data class QuizPacerConfig(
    val title: String = "MCQ Quiz",
    val totalQuestions: Int = 30,
    val secondsPerQuestion: Int = 20,
    val beepOnNextQuestion: Boolean = true,
    val vibrateOnNextQuestion: Boolean = true,
    val askCompletedOnTimeUp: Boolean = false
) {
    fun sanitized(): QuizPacerConfig = copy(
        title = title.trim().ifEmpty { "MCQ Quiz" }.take(28),
        totalQuestions = totalQuestions.coerceIn(1, 500),
        secondsPerQuestion = secondsPerQuestion.coerceIn(5, 600)
    )

    fun totalDurationSeconds(): Int = totalQuestions * secondsPerQuestion
}

data class QuizPacerState(
    val config: QuizPacerConfig = QuizPacerConfig(),
    val isFloatingVisible: Boolean = false,
    val isRunning: Boolean = false,
    val isFinished: Boolean = false,
    val isExpanded: Boolean = false,
    val completedQuestions: Int = 0,
    val missedQuestions: Int = 0,
    val awaitingTimeUpChoice: Boolean = false,
    val currentOvertimeMillis: Long = 0L,
    val totalExtraMillis: Long = 0L,
    val questionLogs: List<QuizQuestionTimeLog> = emptyList(),
    val remainingMillis: Long = 20_000L,
    val posX: Int = -1,
    val posY: Int = -1
) {
    val answeredQuestions: Int
        get() = (completedQuestions + missedQuestions).coerceIn(0, config.totalQuestions)

    val currentQuestionNumber: Int
        get() = if (isFinished) {
            config.totalQuestions
        } else {
            (answeredQuestions + 1).coerceIn(1, config.totalQuestions)
        }

    val remainingWholeSeconds: Int
        get() = if (remainingMillis <= 0L) 0 else ((remainingMillis + 999L) / 1000L).toInt()

    val currentOvertimeWholeSeconds: Int
        get() = if (currentOvertimeMillis <= 0L) 0 else ((currentOvertimeMillis + 999L) / 1000L).toInt()

    val totalExtraWholeSeconds: Int
        get() = (((totalExtraMillis + currentOvertimeMillis) + 500L) / 1000L).toInt().coerceAtLeast(0)

    val remainingFraction: Float
        get() {
            val totalMs = (config.secondsPerQuestion * 1000L).coerceAtLeast(1000L)
            return if (isFinished) 1f else (remainingMillis.toFloat() / totalMs.toFloat()).coerceIn(0f, 1f)
        }

    val totalRemainingSeconds: Int
        get() {
            if (isFinished) return 0
            val futureQuestions = (config.totalQuestions - answeredQuestions - 1).coerceAtLeast(0)
            return remainingWholeSeconds + (futureQuestions * config.secondsPerQuestion)
        }

    fun compactRingLabel(): String {
        if (isFinished) return "DONE"
        if (awaitingTimeUpChoice) {
            val ot = currentOvertimeWholeSeconds
            return if (ot >= 60) {
                String.format(Locale.US, "+%d:%02d", ot / 60, ot % 60)
            } else {
                "+${ot}s"
            }
        }
        val sec = remainingWholeSeconds
        return if (sec >= 60) {
            String.format(Locale.US, "%d:%02d", sec / 60, sec % 60)
        } else {
            "${sec}s"
        }
    }

    fun clockStatus(): FloatingClockStatus {
        if (isFinished) return FloatingClockStatus.UNTIMED
        if (awaitingTimeUpChoice) return FloatingClockStatus.OVERDUE
        val frac = remainingFraction
        val sec = remainingWholeSeconds
        return when {
            sec <= 5 || frac <= 0.20f -> FloatingClockStatus.RUNNING_URGENT
            frac <= 0.45f -> FloatingClockStatus.RUNNING_WARNING
            else -> FloatingClockStatus.RUNNING_CALM
        }
    }
}

/**
 * Custom Floating Quiz Pacer Engine:
 * - User sets Total Questions and Custom Seconds per Question.
 * - Counts down smoothly per question with a YouTube Stopwatch rotating needle.
 * - When [QuizPacerConfig.askCompletedOnTimeUp] is true and a question reaches 0s:
 *   switches into live Overtime / Extra Time counting (`+1s`, `+2s`, ...) until the user taps
 *   "✓ Done" or "✗ Not", and records a per-question time & extra-time log!
 */
object QuizPacerStore {
    private const val PREFS_NAME = "coramin_os_prefs"
    private const val KEY_QUIZ_TITLE = "quiz_pacer_title"
    private const val KEY_QUIZ_TOTAL_Q = "quiz_pacer_total_q"
    private const val KEY_QUIZ_SEC_PER_Q = "quiz_pacer_sec_per_q"
    private const val KEY_QUIZ_BEEP = "quiz_pacer_beep"
    private const val KEY_QUIZ_VIBRATE = "quiz_pacer_vibrate"
    private const val KEY_QUIZ_ASK_ON_TIME_UP = "quiz_pacer_ask_on_time_up"
    private const val KEY_QUIZ_POS_X = "quiz_pacer_pos_x"
    private const val KEY_QUIZ_POS_Y = "quiz_pacer_pos_y"
    private const val KEY_QUIZ_LOGS_JSON = "quiz_pacer_logs_json"
    private const val KEY_QUIZ_TOTAL_EXTRA_MS = "quiz_pacer_total_extra_ms"

    private val _state = MutableStateFlow(QuizPacerState())
    val state: StateFlow<QuizPacerState> = _state.asStateFlow()

    @Volatile
    private var initialized = false

    @Synchronized
    fun ensureLoaded(context: Context): QuizPacerState {
        if (initialized) return _state.value
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val config = QuizPacerConfig(
            title = prefs.getString(KEY_QUIZ_TITLE, "MCQ Quiz") ?: "MCQ Quiz",
            totalQuestions = prefs.getInt(KEY_QUIZ_TOTAL_Q, 30),
            secondsPerQuestion = prefs.getInt(KEY_QUIZ_SEC_PER_Q, 20),
            beepOnNextQuestion = prefs.getBoolean(KEY_QUIZ_BEEP, true),
            vibrateOnNextQuestion = prefs.getBoolean(KEY_QUIZ_VIBRATE, true),
            askCompletedOnTimeUp = prefs.getBoolean(KEY_QUIZ_ASK_ON_TIME_UP, true)
        ).sanitized()
        val posX = prefs.getInt(KEY_QUIZ_POS_X, -1)
        val posY = prefs.getInt(KEY_QUIZ_POS_Y, -1)
        val savedLogs = loadPersistedLogs(prefs)
        val savedExtraMs = prefs.getLong(KEY_QUIZ_TOTAL_EXTRA_MS, 0L).coerceAtLeast(0L)
        _state.value = _state.value.copy(
            config = config,
            remainingMillis = config.secondsPerQuestion * 1000L,
            questionLogs = savedLogs,
            totalExtraMillis = savedExtraMs,
            posX = posX,
            posY = posY
        )
        initialized = true
        return _state.value
    }

    @Synchronized
    fun saveConfig(context: Context, rawConfig: QuizPacerConfig): QuizPacerConfig {
        val clean = rawConfig.sanitized()
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_QUIZ_TITLE, clean.title)
            .putInt(KEY_QUIZ_TOTAL_Q, clean.totalQuestions)
            .putInt(KEY_QUIZ_SEC_PER_Q, clean.secondsPerQuestion)
            .putBoolean(KEY_QUIZ_BEEP, clean.beepOnNextQuestion)
            .putBoolean(KEY_QUIZ_VIBRATE, clean.vibrateOnNextQuestion)
            .putBoolean(KEY_QUIZ_ASK_ON_TIME_UP, clean.askCompletedOnTimeUp)
            .apply()
        initialized = true
        val cur = _state.value
        if (!cur.isFloatingVisible) {
            _state.value = cur.copy(
                config = clean,
                completedQuestions = 0,
                missedQuestions = 0,
                awaitingTimeUpChoice = false,
                currentOvertimeMillis = 0L,
                remainingMillis = clean.secondsPerQuestion * 1000L,
                isFinished = false
            )
        } else {
            val maxMs = clean.secondsPerQuestion * 1000L
            val clampedCompleted = cur.completedQuestions.coerceIn(0, clean.totalQuestions)
            val clampedMissed = cur.missedQuestions.coerceIn(0, (clean.totalQuestions - clampedCompleted).coerceAtLeast(0))
            val nowFinished = (clampedCompleted + clampedMissed) >= clean.totalQuestions
            _state.value = cur.copy(
                config = clean,
                completedQuestions = clampedCompleted,
                missedQuestions = clampedMissed,
                awaitingTimeUpChoice = if (nowFinished) false else cur.awaitingTimeUpChoice,
                currentOvertimeMillis = if (nowFinished) 0L else cur.currentOvertimeMillis,
                remainingMillis = if (nowFinished) 0L else cur.remainingMillis.coerceIn(0L, maxMs),
                isFinished = nowFinished,
                isRunning = if (nowFinished) false else cur.isRunning
            )
        }
        return clean
    }

    @Synchronized
    fun startNewQuiz(context: Context, rawConfig: QuizPacerConfig): QuizPacerState {
        ensureLoaded(context)
        val clean = saveConfig(context, rawConfig)
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .remove(KEY_QUIZ_LOGS_JSON)
            .putLong(KEY_QUIZ_TOTAL_EXTRA_MS, 0L)
            .apply()
        val next = _state.value.copy(
            config = clean,
            isFloatingVisible = true,
            isRunning = true,
            isFinished = false,
            isExpanded = true,
            completedQuestions = 0,
            missedQuestions = 0,
            awaitingTimeUpChoice = false,
            currentOvertimeMillis = 0L,
            totalExtraMillis = 0L,
            questionLogs = emptyList(),
            remainingMillis = clean.secondsPerQuestion * 1000L
        )
        _state.value = next
        return next
    }

    @Synchronized
    fun clearLogs(context: Context): QuizPacerState {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .remove(KEY_QUIZ_LOGS_JSON)
            .putLong(KEY_QUIZ_TOTAL_EXTRA_MS, 0L)
            .apply()
        val next = _state.value.copy(
            questionLogs = emptyList(),
            totalExtraMillis = 0L,
            currentOvertimeMillis = 0L
        )
        _state.value = next
        return next
    }

    @Synchronized
    fun togglePause(): QuizPacerState {
        val cur = _state.value
        if (cur.isFinished) return restartCurrent()
        val next = cur.copy(isRunning = !cur.isRunning)
        _state.value = next
        return next
    }

    @Synchronized
    fun restartCurrent(): QuizPacerState {
        val cur = _state.value
        val next = cur.copy(
            isFloatingVisible = true,
            isRunning = true,
            isFinished = false,
            isExpanded = cur.isExpanded,
            completedQuestions = 0,
            missedQuestions = 0,
            awaitingTimeUpChoice = false,
            currentOvertimeMillis = 0L,
            totalExtraMillis = 0L,
            questionLogs = emptyList(),
            remainingMillis = cur.config.secondsPerQuestion * 1000L
        )
        _state.value = next
        return next
    }

    @Synchronized
    fun markQuestionCompleted(context: Context? = null): Pair<QuizPacerState, QuizTickEvent> {
        val cur = _state.value
        val result = computeMarkQuestionOutcome(cur, completed = true)
        _state.value = result.first
        if (context != null) {
            persistLogs(context, result.first)
        }
        return result
    }

    @Synchronized
    fun markQuestionNotCompleted(context: Context? = null): Pair<QuizPacerState, QuizTickEvent> {
        val cur = _state.value
        val result = computeMarkQuestionOutcome(cur, completed = false)
        _state.value = result.first
        if (context != null) {
            persistLogs(context, result.first)
        }
        return result
    }

    @Synchronized
    fun skipToNextQuestion(): Pair<QuizPacerState, QuizTickEvent> {
        return markQuestionCompleted()
    }

    @Synchronized
    fun tick(deltaMillis: Long): Pair<QuizPacerState, QuizTickEvent> {
        val cur = _state.value
        val result = computeAdvanceTick(cur, deltaMillis)
        _state.value = result.first
        return result
    }

    @Synchronized
    fun setExpanded(expanded: Boolean): QuizPacerState {
        val next = _state.value.copy(isExpanded = expanded)
        _state.value = next
        return next
    }

    @Synchronized
    fun updatePosition(context: Context, x: Int, y: Int) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putInt(KEY_QUIZ_POS_X, x)
            .putInt(KEY_QUIZ_POS_Y, y)
            .apply()
        _state.value = _state.value.copy(posX = x, posY = y)
    }

    @Synchronized
    fun stopAndHide(): QuizPacerState {
        val cur = _state.value
        val next = cur.copy(
            isFloatingVisible = false,
            isRunning = false,
            isExpanded = false,
            awaitingTimeUpChoice = false,
            currentOvertimeMillis = 0L
        )
        _state.value = next
        return next
    }

    /**
     * Pure deterministic tick transition for unit tests & live 200ms service loop.
     */
    fun computeAdvanceTick(
        current: QuizPacerState,
        deltaMillis: Long
    ): Pair<QuizPacerState, QuizTickEvent> {
        if (!current.isFloatingVisible || !current.isRunning || current.isFinished || deltaMillis <= 0L) {
            return current to QuizTickEvent.NONE
        }

        val fullMs = (current.config.secondsPerQuestion * 1000L).coerceAtLeast(1000L)
        val safeDelta = deltaMillis.coerceIn(0L, fullMs)

        // When time is up on the current question and awaiting ✓ Done / ✗ Not choice, count Extra Time (Overtime) upward!
        if (current.awaitingTimeUpChoice) {
            return current.copy(
                remainingMillis = 0L,
                currentOvertimeMillis = (current.currentOvertimeMillis + safeDelta).coerceAtMost(3_600_000L)
            ) to QuizTickEvent.NONE
        }

        val prevWholeSec = current.remainingWholeSeconds
        val newRemaining = current.remainingMillis - safeDelta

        if (newRemaining <= 0L) {
            if (current.config.askCompletedOnTimeUp) {
                val carryOvertime = (-newRemaining).coerceAtLeast(0L)
                return current.copy(
                    remainingMillis = 0L,
                    isRunning = true,
                    awaitingTimeUpChoice = true,
                    currentOvertimeMillis = carryOvertime,
                    isExpanded = true
                ) to QuizTickEvent.TIME_UP_AWAITING_CHOICE
            }

            val qNum = current.currentQuestionNumber
            val logEntry = QuizQuestionTimeLog(
                questionNumber = qNum,
                allocatedSeconds = current.config.secondsPerQuestion,
                spentMillis = fullMs,
                extraMillis = 0L,
                completed = true
            )
            val updatedLogs = (current.questionLogs + logEntry).takeLast(500)
            val nextCompleted = (current.completedQuestions + 1).coerceAtMost(current.config.totalQuestions - current.missedQuestions)
            val totalAnswered = nextCompleted + current.missedQuestions
            return if (totalAnswered >= current.config.totalQuestions) {
                current.copy(
                    completedQuestions = nextCompleted,
                    awaitingTimeUpChoice = false,
                    currentOvertimeMillis = 0L,
                    questionLogs = updatedLogs,
                    remainingMillis = 0L,
                    isRunning = false,
                    isFinished = true,
                    isExpanded = true
                ) to QuizTickEvent.QUIZ_ALL_COMPLETED
            } else {
                val carryMs = (-newRemaining).coerceIn(0L, fullMs - 100L)
                current.copy(
                    completedQuestions = nextCompleted,
                    awaitingTimeUpChoice = false,
                    currentOvertimeMillis = 0L,
                    questionLogs = updatedLogs,
                    remainingMillis = (fullMs - carryMs).coerceAtLeast(100L)
                ) to QuizTickEvent.QUESTION_ADVANCED
            }
        }

        val updated = current.copy(remainingMillis = newRemaining)
        val nextWholeSec = updated.remainingWholeSeconds
        val event = if (nextWholeSec < prevWholeSec && nextWholeSec in 1..3 && current.config.secondsPerQuestion >= 6) {
            QuizTickEvent.URGENT_SECOND_TICK
        } else {
            QuizTickEvent.NONE
        }
        return updated to event
    }

    /**
     * Pure deterministic outcome transition for "✓ Done" (completed = true) vs "✗ Not" (completed = false).
     * Logs the exact time spent and any extra overtime taken for the question!
     */
    fun computeMarkQuestionOutcome(
        current: QuizPacerState,
        completed: Boolean
    ): Pair<QuizPacerState, QuizTickEvent> {
        if (current.isFinished) return current to QuizTickEvent.NONE
        val fullMs = (current.config.secondsPerQuestion * 1000L).coerceAtLeast(1000L)
        val baseSpentMs = (fullMs - current.remainingMillis).coerceIn(0L, fullMs)
        val extraMs = current.currentOvertimeMillis.coerceAtLeast(0L)
        val totalSpentMs = (baseSpentMs + extraMs).coerceAtLeast(500L)
        val logEntry = QuizQuestionTimeLog(
            questionNumber = current.currentQuestionNumber,
            allocatedSeconds = current.config.secondsPerQuestion,
            spentMillis = totalSpentMs,
            extraMillis = extraMs,
            completed = completed
        )
        val updatedLogs = (current.questionLogs + logEntry).takeLast(500)
        val updatedTotalExtraMs = current.totalExtraMillis + extraMs

        val nextCompleted = if (completed) current.completedQuestions + 1 else current.completedQuestions
        val nextMissed = if (!completed) current.missedQuestions + 1 else current.missedQuestions
        val totalAnswered = nextCompleted + nextMissed
        return if (totalAnswered >= current.config.totalQuestions) {
            current.copy(
                completedQuestions = nextCompleted.coerceAtMost(current.config.totalQuestions),
                missedQuestions = nextMissed.coerceAtMost(current.config.totalQuestions - nextCompleted.coerceAtMost(current.config.totalQuestions)),
                awaitingTimeUpChoice = false,
                currentOvertimeMillis = 0L,
                totalExtraMillis = updatedTotalExtraMs,
                questionLogs = updatedLogs,
                remainingMillis = 0L,
                isRunning = false,
                isFinished = true,
                isExpanded = true
            ) to QuizTickEvent.QUIZ_ALL_COMPLETED
        } else {
            current.copy(
                completedQuestions = nextCompleted,
                missedQuestions = nextMissed,
                awaitingTimeUpChoice = false,
                currentOvertimeMillis = 0L,
                totalExtraMillis = updatedTotalExtraMs,
                questionLogs = updatedLogs,
                isRunning = true,
                remainingMillis = current.config.secondsPerQuestion * 1000L
            ) to QuizTickEvent.QUESTION_ADVANCED
        }
    }

    /**
     * Pure deterministic manual "+1 Next Question" skip transition.
     */
    fun computeSkipToNext(current: QuizPacerState): Pair<QuizPacerState, QuizTickEvent> {
        return computeMarkQuestionOutcome(current, completed = true)
    }

    private fun persistLogs(context: Context, state: QuizPacerState) {
        runCatching {
            val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val arr = JSONArray()
            state.questionLogs.takeLast(120).forEach { log ->
                val obj = JSONObject().apply {
                    put("q", log.questionNumber)
                    put("alloc", log.allocatedSeconds)
                    put("spent", log.spentMillis)
                    put("extra", log.extraMillis)
                    put("done", log.completed)
                    put("ts", log.timestampMs)
                }
                arr.put(obj)
            }
            prefs.edit()
                .putString(KEY_QUIZ_LOGS_JSON, arr.toString())
                .putLong(KEY_QUIZ_TOTAL_EXTRA_MS, state.totalExtraMillis)
                .apply()
        }
    }

    private fun loadPersistedLogs(prefs: android.content.SharedPreferences): List<QuizQuestionTimeLog> {
        val raw = prefs.getString(KEY_QUIZ_LOGS_JSON, null) ?: return emptyList()
        val list = mutableListOf<QuizQuestionTimeLog>()
        runCatching {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                list.add(
                    QuizQuestionTimeLog(
                        questionNumber = obj.optInt("q", i + 1),
                        allocatedSeconds = obj.optInt("alloc", 20),
                        spentMillis = obj.optLong("spent", 20_000L),
                        extraMillis = obj.optLong("extra", 0L),
                        completed = obj.optBoolean("done", true),
                        timestampMs = obj.optLong("ts", 0L)
                    )
                )
            }
        }
        return list
    }

    fun formatDurationMmSs(totalSeconds: Int): String {
        val safe = totalSeconds.coerceAtLeast(0)
        val hrs = safe / 3600
        val mins = (safe % 3600) / 60
        val secs = safe % 60
        return if (hrs > 0) {
            String.format(Locale.US, "%dh %02dm %02ds", hrs, mins, secs)
        } else {
            String.format(Locale.US, "%02d:%02d", mins, secs)
        }
    }
}
