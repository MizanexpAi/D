package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class CycleMode(val label: String, val shortDesc: String) {
    CLOCK_ALIGNED(
        label = "Clock Hour (XX:00–XX:57 Focus / XX:57–XX:00 Break)",
        shortDesc = "Focuses minutes 00–56 of every hour; unlocks last 3m (XX:57–XX:00)"
    ),
    SESSION_57_3(
        label = "Continuous Session (57m Focus → 3m Break)",
        shortDesc = "57 minutes of continuous focus study triggers a 180s break"
    )
}

enum class LockPhase {
    HARD_LOCK_57M,
    FREE_WINDOW_3M,
    OUTSIDE_STUDY_HOURS
}

enum class MainTab(val title: String, val lockedDuring57m: Boolean) {
    PDF_READER("Reader", lockedDuring57m = false),
    HABIT_BUILDER("Habits", lockedDuring57m = false),
    ANALYTICS("Insights", lockedDuring57m = false),
    ACCOUNTABILITY_LOG("Journal", lockedDuring57m = true),
    ROUTER_CONFIG("Settings", lockedDuring57m = true)
}

data class HabitPhaseSpec(
    val startDay: Int,
    val endDay: Int,
    val phaseName: String,
    val dailyActionPlan: String
)

@Entity(tableName = "pdf_books")
data class PdfBookEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val filePath: String,
    val totalPages: Int,
    val currentPage: Int = 0, // 0-indexed page auto-bookmark
    val zoomPercent: Int = 100,
    val activeReadingSeconds: Long = 0L,
    val lastReadTimestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "habits_20d")
data class HabitEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val category: String,
    val currentStreakDay: Int = 0, // 0..20 (Brutal Reset to 0 on missed day)
    val bestStreakDay: Int = 0,
    val brutalResetCount: Int = 0,
    val lastCompletedEpochDay: Long = -1L,
    val completedDaysCsv: String = "", // e.g., "1,2,3"
    val phasesEncoded: String = ""
    // Format: "1-5:FOUNDATION:Action plan|6-14:INTENSITY:Action plan|15-20:MASTERY:Action plan"
) {
    fun parsedPhases(): List<HabitPhaseSpec> {
        if (phasesEncoded.isBlank()) {
            return defaultPhases()
        }
        return phasesEncoded.split("|").mapNotNull { token ->
            val parts = token.split(":", limit = 3)
            if (parts.size < 3) return@mapNotNull null
            val rangeParts = parts[0].split("-")
            val start = rangeParts.getOrNull(0)?.toIntOrNull() ?: 1
            val end = rangeParts.getOrNull(1)?.toIntOrNull() ?: 20
            HabitPhaseSpec(
                startDay = start,
                endDay = end,
                phaseName = parts[1],
                dailyActionPlan = parts[2]
            )
        }.ifEmpty { defaultPhases() }
    }

    fun activePhaseForNextDay(): HabitPhaseSpec {
        val targetDay = (currentStreakDay + 1).coerceIn(1, 20)
        return parsedPhases().firstOrNull { targetDay in it.startDay..it.endDay }
            ?: parsedPhases().last()
    }

    fun completedDaySet(): Set<Int> {
        if (completedDaysCsv.isBlank()) return emptySet()
        return completedDaysCsv.split(",").mapNotNull { it.trim().toIntOrNull() }.toSet()
    }

    companion object {
        fun defaultPhases(): List<HabitPhaseSpec> = listOf(
            HabitPhaseSpec(1, 5, "FOUNDATION", "Execute 45m zero-distraction baseline drill"),
            HabitPhaseSpec(6, 14, "INTENSITY", "Double problem density & timed recall synthesis"),
            HabitPhaseSpec(15, 20, "MASTERY", "Full 57m unassisted exam-level simulation")
        )

        fun encodePhases(phases: List<HabitPhaseSpec>): String =
            phases.joinToString("|") {
                "${it.startDay}-${it.endDay}:${it.phaseName.replace("|", "").replace(":", "")}:${it.dailyActionPlan.replace("|", "")}"
            }
    }
}

@Entity(tableName = "micro_tasks")
data class MicroTaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val isCompletedToday: Boolean = false,
    val completedEpochDay: Long = -1L
)

@Entity(tableName = "proof_logs")
data class ProofLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestamp: Long = System.currentTimeMillis(),
    val statement: String,
    val pagesReadCount: Int,
    val activeReadingMinutes: Int,
    val habitsCompletedCount: Int,
    val violationsCount: Int
)

@Entity(tableName = "focus_violations")
data class ViolationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestamp: Long = System.currentTimeMillis(),
    val type: String, // "TAB_SWITCH_ALARM" or "INACTIVITY_GUILT_3M"
    val description: String,
    val lockSecondsRemaining: Int
)

@Entity(tableName = "daily_study_telemetry")
data class DailyTelemetryEntity(
    @PrimaryKey val epochDay: Long,
    val dayShortLabel: String, // e.g., "MON", "TUE"
    val dateIso: String,       // e.g., "11-06"
    val studyDurationMinutes: Int,
    val targetDurationMinutes: Int = 180,
    val focusViolationCount: Int,
    val habitsCompletedCount: Int,
    val pagesReadCount: Int,
    val deepWorkCyclesCompleted: Int
)
