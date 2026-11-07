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
    val todayActiveReadingSeconds: Long = 960L, // 16m active baseline on Day 1
    val todayPagesTurned: Int = 18,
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
        val readingSec = if (savedDay == today) prefs.getLong("today_reading_sec", 960L) else 0L
        val pagesTurned = if (savedDay == today) prefs.getInt("today_pages_turned", 18) else 0
        if (savedDay != today) {
            prefs.edit()
                .putLong("last_active_epoch_day", today)
                .putLong("today_reading_sec", 0L)
                .putInt("today_pages_turned", 0)
                .apply()
        }

        val modeName = prefs.getString("cycle_mode", CycleMode.CLOCK_ALIGNED.name)
        val cycleMode = runCatching { CycleMode.valueOf(modeName ?: CycleMode.CLOCK_ALIGNED.name) }
            .getOrDefault(CycleMode.CLOCK_ALIGNED)

        val rawFocus = prefs.getString(
            "main_focus",
            "Complete 3× 57m Study Blocks & 40 Pages PDF"
        ) ?: "Complete 3× 57m Study Blocks & 40 Pages PDF"
        val cleanFocus = if (rawFocus.contains("DISTRIBUTED CONSENSUS", ignoreCase = true)) {
            "Complete 3× 57m Study Blocks & 40 Pages PDF"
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

    fun saveConfig(state: SystemConfigState) {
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
            .putString("blacklisted_apps", state.blacklistedAppsCsv)
            .putString("blacklisted_sites", state.blacklistedSitesCsv)
            .putLong("today_reading_sec", state.todayActiveReadingSeconds)
            .putInt("today_pages_turned", state.todayPagesTurned)
            .putLong("last_active_epoch_day", state.lastActiveEpochDay)
            .putBoolean("strict_nav_hard_block", state.strictNavHardBlock)
            .apply()
    }

    suspend fun seedInitialDataIfEmpty() {
        val todayDate = LocalDate.now()
        val today = todayDate.toEpochDay()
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
                        activeReadingSeconds = if (idx == 0) 960L else 420L,
                        lastReadTimestamp = System.currentTimeMillis() - idx * 60_000L
                    )
                )
            }
        }

        // Upgrade any old geeky placeholder habits if present, while keeping user's own habits
        val existingHabits = dao.getAllHabitsOnce()
        for (h in existingHabits) {
            when {
                h.title.contains("DEEP TECHNICAL TEXT SYNTHESIS", ignoreCase = true) -> {
                    dao.updateHabit(
                        h.copy(
                            title = "Read 35 Pages Study PDF",
                            category = "Reading Goal",
                            currentStreakDay = if (h.currentStreakDay == 0) 12 else h.currentStreakDay,
                            lastCompletedEpochDay = today - 1,
                            completedDaysCsv = "1,2,3,4,5,6,7,8,9,10,11,12",
                            phasesEncoded = HabitEntity.encodePhases(
                                listOf(
                                    HabitPhaseSpec(1, 5, "Foundation", "Read 15 pages during 57m focus + write summary"),
                                    HabitPhaseSpec(6, 14, "Intensity", "Read 35 pages + solve chapter exercises"),
                                    HabitPhaseSpec(15, 20, "Mastery", "Complete 2× 57m reading blocks with zero distractions")
                                )
                            )
                        )
                    )
                }
                h.title.contains("ZERO ALGORITHMIC DOPAMINE", ignoreCase = true) -> {
                    dao.updateHabit(
                        h.copy(
                            title = "No Shorts, Reels & Social Media",
                            category = "Digital Detox",
                            currentStreakDay = if (h.currentStreakDay == 0) 16 else h.currentStreakDay,
                            lastCompletedEpochDay = today,
                            completedDaysCsv = "1,2,3,4,5,6,7,8,9,10,11,12,13,14,15,16",
                            phasesEncoded = HabitEntity.encodePhases(
                                listOf(
                                    HabitPhaseSpec(1, 5, "Foundation", "Block YouTube Shorts & Instagram Reels during study hours"),
                                    HabitPhaseSpec(6, 14, "Intensity", "Strict 57/3 schedule; use 3m break only for water/stretching"),
                                    HabitPhaseSpec(15, 20, "Mastery", "Zero social feeds before 10:00 PM")
                                )
                            )
                        )
                    )
                }
                h.title.contains("90-MINUTE FORMAL PROOF", ignoreCase = true) -> {
                    dao.updateHabit(
                        h.copy(
                            title = "Solve 25 Math & Physics Problems",
                            category = "Exam Practice",
                            currentStreakDay = if (h.currentStreakDay == 0) 8 else h.currentStreakDay,
                            lastCompletedEpochDay = today - 1,
                            completedDaysCsv = "1,2,3,4,5,6,7,8",
                            phasesEncoded = HabitEntity.encodePhases(
                                listOf(
                                    HabitPhaseSpec(1, 5, "Foundation", "Solve 15 concept problems without looking at solutions"),
                                    HabitPhaseSpec(6, 14, "Intensity", "Solve 25 timed exam questions under 57m lock"),
                                    HabitPhaseSpec(15, 20, "Mastery", "Full timed model test + mistake review")
                                )
                            )
                        )
                    )
                }
            }
        }

        if (dao.countHabits() == 0) {
            dao.insertHabit(
                HabitEntity(
                    title = "Read 35 Pages Study PDF",
                    category = "Reading Goal",
                    currentStreakDay = 12,
                    bestStreakDay = 14,
                    brutalResetCount = 1,
                    lastCompletedEpochDay = today - 1,
                    completedDaysCsv = "1,2,3,4,5,6,7,8,9,10,11,12",
                    phasesEncoded = HabitEntity.encodePhases(
                        listOf(
                            HabitPhaseSpec(1, 5, "Foundation", "Read 15 pages during 57m focus + write summary"),
                            HabitPhaseSpec(6, 14, "Intensity", "Read 35 pages + solve chapter exercises"),
                            HabitPhaseSpec(15, 20, "Mastery", "Complete 2× 57m reading blocks with zero distractions")
                        )
                    )
                )
            )
            dao.insertHabit(
                HabitEntity(
                    title = "No Shorts, Reels & Social Media",
                    category = "Digital Detox",
                    currentStreakDay = 16,
                    bestStreakDay = 16,
                    brutalResetCount = 0,
                    lastCompletedEpochDay = today,
                    completedDaysCsv = "1,2,3,4,5,6,7,8,9,10,11,12,13,14,15,16",
                    phasesEncoded = HabitEntity.encodePhases(
                        listOf(
                            HabitPhaseSpec(1, 5, "Foundation", "Block YouTube Shorts & Instagram Reels during study hours"),
                            HabitPhaseSpec(6, 14, "Intensity", "Strict 57/3 schedule; use 3m break only for water/stretching"),
                            HabitPhaseSpec(15, 20, "Mastery", "Zero social feeds before 10:00 PM")
                        )
                    )
                )
            )
            dao.insertHabit(
                HabitEntity(
                    title = "Solve 25 Math & Physics Problems",
                    category = "Exam Practice",
                    currentStreakDay = 8,
                    bestStreakDay = 10,
                    brutalResetCount = 1,
                    lastCompletedEpochDay = today - 1,
                    completedDaysCsv = "1,2,3,4,5,6,7,8",
                    phasesEncoded = HabitEntity.encodePhases(
                        listOf(
                            HabitPhaseSpec(1, 5, "Foundation", "Solve 15 concept problems without looking at solutions"),
                            HabitPhaseSpec(6, 14, "Intensity", "Solve 25 timed exam questions under 57m lock"),
                            HabitPhaseSpec(15, 20, "Mastery", "Full timed model test + mistake review")
                        )
                    )
                )
            )
        }

        if (dao.countMicroTasks() == 0) {
            dao.insertMicroTask(
                MicroTaskEntity(
                    title = "Complete Chapter 1 lecture notes & formulas",
                    isCompletedToday = true,
                    completedEpochDay = today
                )
            )
            dao.insertMicroTask(
                MicroTaskEntity(
                    title = "Read 25 pages in PDF Reader during 57m Lock",
                    isCompletedToday = false,
                    completedEpochDay = -1L
                )
            )
            dao.insertMicroTask(
                MicroTaskEntity(
                    title = "Solve 20 practice MCQs without phone distractions",
                    isCompletedToday = false,
                    completedEpochDay = -1L
                )
            )
        }

        if (dao.countProofLogs() == 0) {
            dao.insertProofLog(
                ProofLogEntity(
                    timestamp = System.currentTimeMillis() - 86_400_000L,
                    statement = "Completed 4× 57-minute focus blocks on Straightline & Vector chapters. Zero tab switches.",
                    pagesReadCount = 42,
                    activeReadingMinutes = 228,
                    habitsCompletedCount = 3,
                    violationsCount = 0
                )
            )
            dao.insertProofLog(
                ProofLogEntity(
                    timestamp = System.currentTimeMillis() - 172_800_000L,
                    statement = "Finished 36 pages of textbook PDF and solved 25 practice problems under Strict Mode.",
                    pagesReadCount = 36,
                    activeReadingMinutes = 195,
                    habitsCompletedCount = 3,
                    violationsCount = 1
                )
            )
        }

        if (dao.countTelemetryDays() == 0) {
            val dayFormatter = DateTimeFormatter.ofPattern("EEE", Locale.US)
            val dateFormatter = DateTimeFormatter.ofPattern("MM/dd", Locale.US)
            // Seed a realistic 7-day trajectory showing progress (rising study duration, dropping violations)
            val presetStudyMins = listOf(145, 175, 160, 210, 240, 228, 185)
            val presetViolations = listOf(4, 3, 2, 1, 1, 0, 0)
            val presetHabits = listOf(2, 2, 2, 3, 3, 3, 2)
            val presetPages = listOf(22, 28, 25, 36, 44, 42, 31)
            val presetCycles = listOf(2, 3, 3, 4, 4, 4, 3)

            for (i in 0..6) {
                val d = todayDate.minusDays((6 - i).toLong())
                dao.upsertTelemetryDay(
                    DailyTelemetryEntity(
                        epochDay = d.toEpochDay(),
                        dayShortLabel = d.format(dayFormatter).uppercase(Locale.US),
                        dateIso = d.format(dateFormatter),
                        studyDurationMinutes = presetStudyMins[i],
                        targetDurationMinutes = 180,
                        focusViolationCount = presetViolations[i],
                        habitsCompletedCount = presetHabits[i],
                        pagesReadCount = presetPages[i],
                        deepWorkCyclesCompleted = presetCycles[i]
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
                deepWorkCyclesCompleted = (newMins / 57).coerceAtLeast(1)
            )
            dao.upsertTelemetryDay(updated)
        } else {
            dao.upsertTelemetryDay(
                DailyTelemetryEntity(
                    epochDay = epoch,
                    dayShortLabel = todayDate.format(dayFormatter).uppercase(Locale.US),
                    dateIso = todayDate.format(dateFormatter),
                    studyDurationMinutes = (180 + additionalStudyMinutes).coerceAtLeast(15),
                    targetDurationMinutes = 180,
                    focusViolationCount = additionalViolations.coerceAtLeast(0),
                    habitsCompletedCount = habitsCompletedToday ?: 2,
                    pagesReadCount = pagesReadToday ?: 25,
                    deepWorkCyclesCompleted = 3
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
