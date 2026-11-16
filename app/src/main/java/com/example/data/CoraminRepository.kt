package com.example.data

import android.content.Context
import android.content.SharedPreferences
import com.example.pdf.PdfEngine
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

data class SystemConfigState(
    val mainFocus: String = "Complete 3× 57m Study Blocks & 40 Pages PDF",
    val studyStartHour: Int = 6,
    val studyStartMinute: Int = 0,
    val studyEndHour: Int = 23,
    val studyEndMinute: Int = 59,
    val homeRouterSsid: String = "Home_Study_WiFi_5G",
    val homeRouterIp: String = "192.168.1.1",
    val isHomeRouterConnected: Boolean = true,
    val cycleMode: CycleMode = CycleMode.CLOCK_ALIGNED,
    val clockBreakStartMinute: Int = 57, // XX:57 to XX:00 is the 3-minute free window
    val sessionLockMinutes: Int = 57,    // 57m continuous lock
    val sessionBreakMinutes: Int = 3,    // 3m micro-break
    val guiltIdleThresholdSeconds: Int = 180, // 3m inactivity guilt overlay
    val autoForcePdfOnRelock: Boolean = true,
    val blacklistedAppsCsv: String = "com.zhiliaoapp.musically, com.instagram.android, com.google.android.youtube, com.facebook.katana, com.reddit.frontpage",
    val blacklistedSitesCsv: String = "youtube.com, tiktok.com, instagram.com, facebook.com, x.com, reddit.com, netflix.com",
    val todayActiveReadingSeconds: Long = 0L,
    val todayPagesTurned: Int = 0,
    val lastActiveEpochDay: Long = LocalDate.now().toEpochDay(),
    val strictNavHardBlock: Boolean = false
)

class CoraminRepository(
    private val context: Context,
    private val dao: CoraminDao
) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("coramin_os_prefs", Context.MODE_PRIVATE)

    val booksFlow: Flow<List<PdfBookEntity>> = dao.observeAllBooks()
    val habitsFlow: Flow<List<HabitEntity>> = dao.observeAllHabits()
    val microTasksFlow: Flow<List<MicroTaskEntity>> = dao.observeMicroTasks()
    val proofLogsFlow: Flow<List<ProofLogEntity>> = dao.observeProofLogs()
    val violationsFlow: Flow<List<ViolationEntity>> = dao.observeViolations()
    val weeklyTelemetryFlow: Flow<List<DailyTelemetryEntity>> = dao.observeWeeklyTelemetry()

    fun loadConfig(): SystemConfigState {
        val today = LocalDate.now().toEpochDay()
        val savedDay = prefs.getLong("last_active_epoch_day", today)
        val rawSec = if (savedDay == today) prefs.getLong("today_reading_sec", 0L) else 0L
        // Clean up old demo 960L baseline if present
        val readingSec = if (rawSec == 960L && !prefs.getBoolean("real_data_migrated_v2", false)) 0L else rawSec
        val pagesTurned = if (savedDay == today && prefs.getBoolean("real_data_migrated_v2", false)) {
            prefs.getInt("today_pages_turned", 0)
        } else 0

        if (savedDay != today) {
            prefs.edit()
                .putLong("last_active_epoch_day", today)
                .putLong("today_reading_sec", 0L)
                .putInt("today_pages_turned", 0)
                .apply()
        }

        val modeName = prefs.getString("cycle_mode", CycleMode.SESSION_57_3.name)
        val cycleMode = runCatching { CycleMode.valueOf(modeName ?: CycleMode.SESSION_57_3.name) }
            .getOrDefault(CycleMode.SESSION_57_3)

        val rawFocus = prefs.getString(
            "main_focus",
            "Deep Study & Zero Distraction"
        ) ?: "Deep Study & Zero Distraction"
        val cleanFocus = if (rawFocus.contains("DISTRIBUTED CONSENSUS", ignoreCase = true) ||
            rawFocus.contains("Complete 3× 57m", ignoreCase = true)
        ) {
            "Deep Study & Zero Distraction"
        } else {
            rawFocus
        }

        return SystemConfigState(
            mainFocus = cleanFocus,
            studyStartHour = prefs.getInt("study_start_hour", 6),
            studyStartMinute = prefs.getInt("study_start_min", 0),
            studyEndHour = prefs.getInt("study_end_hour", 23),
            studyEndMinute = prefs.getInt("study_end_min", 59),
            homeRouterSsid = prefs.getString("router_ssid", "Home_Study_WiFi_5G") ?: "Home_Study_WiFi_5G",
            homeRouterIp = prefs.getString("router_ip", "192.168.1.1") ?: "192.168.1.1",
            isHomeRouterConnected = prefs.getBoolean("router_connected", true),
            cycleMode = cycleMode,
            clockBreakStartMinute = prefs.getInt("clock_break_start_min", 57).coerceIn(50, 59),
            sessionLockMinutes = prefs.getInt("session_lock_mins", 57).coerceIn(45, 59),
            sessionBreakMinutes = prefs.getInt("session_break_mins", 3).coerceIn(1, 15),
            guiltIdleThresholdSeconds = prefs.getInt("guilt_idle_sec", 180).coerceIn(60, 600),
            autoForcePdfOnRelock = prefs.getBoolean("auto_force_pdf_relock", true),
            blacklistedAppsCsv = prefs.getString(
                "blacklisted_apps",
                "com.zhiliaoapp.musically, com.instagram.android, com.google.android.youtube, com.facebook.katana, com.reddit.frontpage"
            ) ?: "",
            blacklistedSitesCsv = prefs.getString(
                "blacklisted_sites",
                "youtube.com, tiktok.com, instagram.com, facebook.com, x.com, reddit.com, netflix.com"
            ) ?: "",
            todayActiveReadingSeconds = readingSec,
            todayPagesTurned = pagesTurned,
            lastActiveEpochDay = today,
            strictNavHardBlock = prefs.getBoolean("strict_nav_hard_block", false)
        )
    }

    fun saveReadingProgress(readingSeconds: Long, pagesTurned: Int) {
        prefs.edit()
            .putLong("today_reading_sec", readingSeconds)
            .putInt("today_pages_turned", pagesTurned)
            .putLong("last_active_epoch_day", LocalDate.now().toEpochDay())
            .apply()
    }

    fun saveConfig(state: SystemConfigState) {
        // Always preserve any newly blocked apps in SharedPreferences so 5s timer ticks never overwrite them
        val currentBlockedCsv = prefs.getString("blacklisted_apps", null)
        val mergedBlockedCsv = if (!currentBlockedCsv.isNullOrBlank()) {
            val combined = (currentBlockedCsv.split(",") + state.blacklistedAppsCsv.split(","))
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .distinct()
            combined.joinToString(", ")
        } else {
            state.blacklistedAppsCsv
        }

        prefs.edit()
            .putString("main_focus", state.mainFocus)
            .putInt("study_start_hour", state.studyStartHour)
            .putInt("study_start_min", state.studyStartMinute)
            .putInt("study_end_hour", state.studyEndHour)
            .putInt("study_end_min", state.studyEndMinute)
            .putString("router_ssid", state.homeRouterSsid)
            .putString("router_ip", state.homeRouterIp)
            .putBoolean("router_connected", state.isHomeRouterConnected)
            .putString("cycle_mode", state.cycleMode.name)
            .putInt("clock_break_start_min", state.clockBreakStartMinute)
            .putInt("session_lock_mins", state.sessionLockMinutes)
            .putInt("session_break_mins", state.sessionBreakMinutes)
            .putInt("guilt_idle_sec", state.guiltIdleThresholdSeconds)
            .putBoolean("auto_force_pdf_relock", state.autoForcePdfOnRelock)
            .putString("blacklisted_apps", mergedBlockedCsv)
            .putString("blacklisted_sites", state.blacklistedSitesCsv)
            .putLong("today_reading_sec", state.todayActiveReadingSeconds)
            .putInt("today_pages_turned", state.todayPagesTurned)
            .putLong("last_active_epoch_day", state.lastActiveEpochDay)
            .putBoolean("strict_nav_hard_block", state.strictNavHardBlock)
            .putBoolean("real_data_migrated_v2", true)
            .apply()
    }

    suspend fun seedInitialDataIfEmpty() {
        val todayDate = LocalDate.now()
        val today = todayDate.toEpochDay()

        // One-time cleanup of old demo/mock data if upgrading from previous build
        if (!prefs.getBoolean("real_data_migrated_v2", false)) {
            prefs.edit()
                .putBoolean("real_data_migrated_v2", true)
                .putLong("today_reading_sec", 0L)
                .putInt("today_pages_turned", 0)
                .apply()
            dao.clearViolations()
        }

        if (dao.countBooks() == 0) {
            val starterPdfs = PdfEngine.ensureStarterPdfsExist(context)
            starterPdfs.forEachIndexed { idx, info ->
                dao.insertBook(
                    PdfBookEntity(
                        title = info.title,
                        filePath = info.filePath,
                        totalPages = info.totalPages,
                        currentPage = 0,
                        zoomPercent = 100,
                        activeReadingSeconds = 0L,
                        lastReadTimestamp = System.currentTimeMillis() - idx * 60_000L
                    )
                )
            }
        }

        if (!prefs.getBoolean("default_habits_seeded_once", false)) {
            prefs.edit().putBoolean("default_habits_seeded_once", true).apply()
            if (dao.countHabits() == 0) {
                dao.insertHabit(
                    HabitEntity(
                        title = "Read Study PDF / Textbook",
                        category = "Study",
                        currentStreakDay = 0,
                        bestStreakDay = 0,
                        brutalResetCount = 0,
                        lastCompletedEpochDay = -1L,
                        completedDaysCsv = "",
                        phasesEncoded = HabitEntity.encodePhases(
                            listOf(
                                HabitPhaseSpec(1, 5, "Foundation", "Read 15 pages during 57m focus"),
                                HabitPhaseSpec(6, 14, "Intensity", "Read 30 pages + solve chapter exercises"),
                                HabitPhaseSpec(15, 20, "Mastery", "Complete 2× 57m reading blocks")
                            )
                        )
                    )
                )
                dao.insertHabit(
                    HabitEntity(
                        title = "No YouTube Shorts & Reels",
                        category = "Digital Detox",
                        currentStreakDay = 0,
                        bestStreakDay = 0,
                        brutalResetCount = 0,
                        lastCompletedEpochDay = -1L,
                        completedDaysCsv = "",
                        phasesEncoded = HabitEntity.encodePhases(
                            listOf(
                                HabitPhaseSpec(1, 5, "Foundation", "Keep Shorts & Reels blocked during study"),
                                HabitPhaseSpec(6, 14, "Intensity", "Use 3m break only for water & rest"),
                                HabitPhaseSpec(15, 20, "Mastery", "Zero social media feeds all day")
                            )
                        )
                    )
                )
                dao.insertHabit(
                    HabitEntity(
                        title = "Practice Problem Solving",
                        category = "Exam Prep",
                        currentStreakDay = 0,
                        bestStreakDay = 0,
                        brutalResetCount = 0,
                        lastCompletedEpochDay = -1L,
                        completedDaysCsv = "",
                        phasesEncoded = HabitEntity.encodePhases(
                            listOf(
                                HabitPhaseSpec(1, 5, "Foundation", "Solve 15 concept problems"),
                                HabitPhaseSpec(6, 14, "Intensity", "Solve 25 timed exam questions"),
                                HabitPhaseSpec(15, 20, "Mastery", "Full timed model test")
                            )
                        )
                    )
                )
            }
        }

        if (dao.countTelemetryDays() == 0) {
            val dayFormatter = DateTimeFormatter.ofPattern("EEE", Locale.US)
            val dateFormatter = DateTimeFormatter.ofPattern("MM/dd", Locale.US)
            for (i in 0..6) {
                val d = todayDate.minusDays((6 - i).toLong())
                dao.upsertTelemetryDay(
                    DailyTelemetryEntity(
                        epochDay = d.toEpochDay(),
                        dayShortLabel = d.format(dayFormatter).uppercase(Locale.US),
                        dateIso = d.format(dateFormatter),
                        studyDurationMinutes = 0,
                        targetDurationMinutes = 180,
                        focusViolationCount = 0,
                        habitsCompletedCount = 0,
                        pagesReadCount = 0,
                        deepWorkCyclesCompleted = 0
                    )
                )
            }
        }
    }

    suspend fun syncTodayTelemetry(
        additionalStudyMinutes: Int = 0,
        additionalViolations: Int = 0,
        habitsCompletedToday: Int? = null,
        pagesReadToday: Int? = null
    ) {
        val todayDate = LocalDate.now()
        val epoch = todayDate.toEpochDay()
        val dayFormatter = DateTimeFormatter.ofPattern("EEE", Locale.US)
        val dateFormatter = DateTimeFormatter.ofPattern("MM/dd", Locale.US)
        val existing = dao.getTelemetryForDay(epoch)
        if (existing != null) {
            val newMins = (existing.studyDurationMinutes + additionalStudyMinutes).coerceAtLeast(0)
            val newViols = (existing.focusViolationCount + additionalViolations).coerceAtLeast(0)
            val updated = existing.copy(
                studyDurationMinutes = newMins,
                focusViolationCount = newViols,
                habitsCompletedCount = habitsCompletedToday ?: existing.habitsCompletedCount,
                pagesReadCount = pagesReadToday ?: existing.pagesReadCount,
                deepWorkCyclesCompleted = (newMins / 57)
            )
            dao.upsertTelemetryDay(updated)
        } else {
            dao.upsertTelemetryDay(
                DailyTelemetryEntity(
                    epochDay = epoch,
                    dayShortLabel = todayDate.format(dayFormatter).uppercase(Locale.US),
                    dateIso = todayDate.format(dateFormatter),
                    studyDurationMinutes = additionalStudyMinutes.coerceAtLeast(0),
                    targetDurationMinutes = 180,
                    focusViolationCount = additionalViolations.coerceAtLeast(0),
                    habitsCompletedCount = habitsCompletedToday ?: 0,
                    pagesReadCount = pagesReadToday ?: 0,
                    deepWorkCyclesCompleted = (additionalStudyMinutes / 57)
                )
            )
        }
    }

    suspend fun updateDayTelemetryDirectly(entity: DailyTelemetryEntity) {
        dao.upsertTelemetryDay(entity)
    }

    /**
     * Enforces the Brutal Reset Rule:
     * Missing a single calendar day (todayEpochDay - lastCompletedEpochDay > 1)
     * strictly resets currentStreakDay back to Day 0.
     */
    suspend fun auditBrutalHabitResets(todayEpochDay: Long): List<String> {
        val resetHabitTitles = mutableListOf<String>()
        val allHabits = dao.getAllHabitsOnce()
        for (habit in allHabits) {
            if (habit.currentStreakDay > 0 &&
                habit.lastCompletedEpochDay >= 0 &&
                (todayEpochDay - habit.lastCompletedEpochDay) > 1L
            ) {
                val updated = habit.copy(
                    currentStreakDay = 0,
                    completedDaysCsv = "",
                    brutalResetCount = habit.brutalResetCount + 1
                )
                dao.updateHabit(updated)
                resetHabitTitles.add(habit.title)
            }
        }
        return resetHabitTitles
    }

    suspend fun insertBook(book: PdfBookEntity): Long = dao.insertBook(book)
    suspend fun updateBook(book: PdfBookEntity) = dao.updateBook(book)
    suspend fun deleteBook(bookId: Long) = dao.deleteBook(bookId)

    suspend fun insertHabit(habit: HabitEntity): Long = dao.insertHabit(habit)
    suspend fun updateHabit(habit: HabitEntity) = dao.updateHabit(habit)
    suspend fun deleteHabit(habitId: Long) = dao.deleteHabit(habitId)

    suspend fun insertMicroTask(task: MicroTaskEntity): Long = dao.insertMicroTask(task)
    suspend fun updateMicroTask(task: MicroTaskEntity) = dao.updateMicroTask(task)
    suspend fun deleteMicroTask(taskId: Long) = dao.deleteMicroTask(taskId)

    suspend fun insertProofLog(log: ProofLogEntity): Long = dao.insertProofLog(log)
    suspend fun insertViolation(violation: ViolationEntity): Long = dao.insertViolation(violation)
    suspend fun clearViolations() = dao.clearViolations()
}
