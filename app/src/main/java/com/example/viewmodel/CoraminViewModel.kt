package com.example.viewmodel

import android.content.Context
import android.graphics.Bitmap
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.audio.SoundEngine
import com.example.data.CoraminRepository
import com.example.data.CycleMode
import com.example.data.DailyTelemetryEntity
import com.example.data.HabitEntity
import com.example.data.HabitPhaseSpec
import com.example.data.LockPhase
import com.example.data.MainTab
import com.example.data.MicroTaskEntity
import com.example.data.PdfBookEntity
import com.example.data.ProofLogEntity
import com.example.data.SystemConfigState
import com.example.data.ViolationEntity
import com.example.pdf.PdfEngine
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime

data class RuntimeUiState(
    val config: SystemConfigState = SystemConfigState(),
    val selectedTab: MainTab = MainTab.ANALYTICS,
    val lockPhase: LockPhase = LockPhase.HARD_LOCK_57M,
    val phaseRemainingSeconds: Int = 57 * 60,
    val phaseTotalSeconds: Int = 57 * 60,
    val sessionElapsedSeconds: Int = 0,
    val manualOverridePhase: LockPhase? = null,
    val manualOverrideSecondsLeft: Int = 0,
    val secondsSinceLastInteraction: Int = 0,
    val isGuiltOverlayActive: Boolean = false,
    val activeViolationAlert: ViolationEntity? = null,
    val brutalResetAlertHabits: List<String> = emptyList(),
    val lockSlamBannerMessage: String? = null,
    val blockedNavigationWarning: String? = null,
    val selectedBookId: Long? = null,
    val renderedPdfBitmap: Bitmap? = null,
    val isRenderingPdf: Boolean = false,
    val isAudioSirenEnabled: Boolean = false,
    val liveNetworkDetectedWifi: Boolean = true,
    val peerTickerIndex: Int = 0
) {
    val is57mHardLockActive: Boolean
        get() = lockPhase == LockPhase.HARD_LOCK_57M

    val is3mFreeWindowActive: Boolean
        get() = lockPhase == LockPhase.FREE_WINDOW_3M

    val cycleProgressFraction: Float
        get() = if (phaseTotalSeconds > 0) {
            ((phaseTotalSeconds - phaseRemainingSeconds).toFloat() / phaseTotalSeconds.toFloat())
                .coerceIn(0f, 1f)
        } else 0f
}

class CoraminViewModel(
    private val appContext: Context,
    private val repository: CoraminRepository
) : ViewModel() {

    val books: StateFlow<List<PdfBookEntity>> = repository.booksFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val habits: StateFlow<List<HabitEntity>> = repository.habitsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val microTasks: StateFlow<List<MicroTaskEntity>> = repository.microTasksFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val proofLogs: StateFlow<List<ProofLogEntity>> = repository.proofLogsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val violations: StateFlow<List<ViolationEntity>> = repository.violationsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val weeklyTelemetry: StateFlow<List<DailyTelemetryEntity>> = repository.weeklyTelemetryFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _uiState = MutableStateFlow(RuntimeUiState(config = repository.loadConfig()))
    val uiState: StateFlow<RuntimeUiState> = _uiState.asStateFlow()

    private var tickerJob: Job? = null
    private var renderJob: Job? = null

    val peerMessages = listOf(
        "🔥 Ariful (BUET) completed 4× 57m Focus blocks today • 19/20 Day Streak",
        "⚡ Hanna (Tokyo) just finished 46 PDF pages with zero tab-switch alerts",
        "🏆 Tanvir (DMC) hit Day 20/20 Mastery at 6:45 AM • Top 1% Focus Rank",
        "🚀 Lucas (Zurich) is on his 3rd continuous 57m session right now",
        "💎 Nadia (Seoul) cleared her No Zero Day goal in the first hour today"
    )

    init {
        viewModelScope.launch {
            repository.seedInitialDataIfEmpty()
            val resetTitles = repository.auditBrutalHabitResets(LocalDate.now().toEpochDay())
            if (resetTitles.isNotEmpty()) {
                _uiState.update { it.copy(brutalResetAlertHabits = resetTitles) }
            }
        }

        viewModelScope.launch {
            books.collect { list ->
                val currentSelected = _uiState.value.selectedBookId
                val bookToSelect = list.firstOrNull { it.id == currentSelected } ?: list.firstOrNull()
                if (bookToSelect != null && currentSelected != bookToSelect.id) {
                    _uiState.update { it.copy(selectedBookId = bookToSelect.id) }
                    renderBookPage(bookToSelect)
                } else if (bookToSelect != null && _uiState.value.renderedPdfBitmap == null) {
                    renderBookPage(bookToSelect)
                }
            }
        }

        viewModelScope.launch {
            habits.collect { list ->
                if (list.isNotEmpty()) {
                    runCatching {
                        com.example.audio.VoiceReminderEngine.syncAllHabitAlarms(appContext, list)
                    }
                }
            }
        }

        inspectDeviceNetworkState()
        startMasterEngineTicker()
    }

    private fun startMasterEngineTicker() {
        tickerJob?.cancel()
        tickerJob = viewModelScope.launch {
            var tickCounter = 0
            while (isActive) {
                delay(1000L)
                tickCounter++
                onOneSecondTick(tickCounter)
            }
        }
    }

    private fun onOneSecondTick(tickCounter: Int) {
        val state = _uiState.value
        val cfg = state.config
        val previousPhase = state.lockPhase

        if (tickCounter % 5 == 0) {
            inspectDeviceNetworkState()
            runCatching {
                com.example.service.CoraminDeviceAdminReceiver.syncOsLevelProtection(appContext)
            }
            runCatching {
                com.example.audio.VoiceReminderEngine.checkAndTriggerDueHabitVoiceReminders(
                    appContext,
                    habits.value
                )
            }
        }

        // 1. Evaluate Study Hours + Home Wi-Fi Connected State via unified blocker engine
        val now = LocalTime.now()
        val prefs = appContext.getSharedPreferences("coramin_os_prefs", Context.MODE_PRIVATE)
        com.example.service.CoraminFocusAccessibilityService.ensureV5BlockerStateMigrated(prefs)

        val isLockdownEngaged =
            com.example.service.CoraminFocusAccessibilityService.isFocusLockOrScheduleActive(
                prefs = prefs,
                context = appContext,
                ignoreFreeBreakWindow = true
            )

        val nextPhase: LockPhase
        val nextRemainingSec: Int
        val nextTotalSec: Int
        var nextManualOverride = state.manualOverridePhase
        var nextManualSec = state.manualOverrideSecondsLeft
        var nextSessionElapsed = state.sessionElapsedSeconds

        if (nextManualOverride == LockPhase.FREE_WINDOW_3M &&
            !prefs.getBoolean(com.example.service.CoraminFocusAccessibilityService.KEY_IS_IN_FREE_BREAK_WINDOW, false)
        ) {
            nextManualOverride = LockPhase.HARD_LOCK_57M
            nextManualSec = 57 * 60
        }

        if (nextManualOverride != null && nextManualSec > 0) {
            nextManualSec -= 1
            if (nextManualSec <= 0) {
                if (nextManualOverride == LockPhase.FREE_WINDOW_3M) {
                    nextManualOverride = LockPhase.HARD_LOCK_57M
                    nextManualSec = 57 * 60
                } else {
                    nextManualOverride = null
                }
            }
        }

        if (!isLockdownEngaged && nextManualOverride == LockPhase.HARD_LOCK_57M) {
            nextManualOverride = null
            nextManualSec = 0
        }

        if (nextManualOverride != null && nextManualSec > 0) {
            nextPhase = nextManualOverride
            nextRemainingSec = nextManualSec
            nextTotalSec = if (nextPhase == LockPhase.FREE_WINDOW_3M) 180 else 57 * 60
        } else if (!isLockdownEngaged) {
            nextPhase = LockPhase.OUTSIDE_STUDY_HOURS
            nextRemainingSec = 0
            nextTotalSec = 3600
        } else if (cfg.cycleMode == CycleMode.CLOCK_ALIGNED) {
            val breakStartMin = cfg.clockBreakStartMinute.coerceIn(30, 59)
            val secOfHour = now.minute * 60 + now.second
            val breakStartSec = breakStartMin * 60
            if (secOfHour < breakStartSec) {
                nextPhase = LockPhase.HARD_LOCK_57M
                nextRemainingSec = breakStartSec - secOfHour
                nextTotalSec = breakStartSec
            } else {
                nextPhase = LockPhase.FREE_WINDOW_3M
                nextRemainingSec = 3600 - secOfHour
                nextTotalSec = (3600 - breakStartSec).coerceAtLeast(60)
            }
        } else {
            val lockSec = cfg.sessionLockMinutes.coerceIn(10, 180) * 60
            val breakSec = cfg.sessionBreakMinutes.coerceIn(1, 30) * 60
            val cycleTotal = lockSec + breakSec
            nextSessionElapsed = (state.sessionElapsedSeconds + 1) % cycleTotal
            if (nextSessionElapsed < lockSec) {
                nextPhase = LockPhase.HARD_LOCK_57M
                nextRemainingSec = lockSec - nextSessionElapsed
                nextTotalSec = lockSec
            } else {
                nextPhase = LockPhase.FREE_WINDOW_3M
                nextRemainingSec = cycleTotal - nextSessionElapsed
                nextTotalSec = breakSec
            }
        }

        val isFreeBreakNow = (nextPhase == LockPhase.FREE_WINDOW_3M)
        if (prefs.getBoolean(com.example.service.CoraminFocusAccessibilityService.KEY_IS_IN_FREE_BREAK_WINDOW, false) != isFreeBreakNow) {
            val untilMs = if (isFreeBreakNow) {
                System.currentTimeMillis() + (nextRemainingSec.coerceIn(1, 900) * 1000L) + 2000L
            } else {
                0L
            }
            prefs.edit()
                .putBoolean(com.example.service.CoraminFocusAccessibilityService.KEY_IS_IN_FREE_BREAK_WINDOW, isFreeBreakNow)
                .putLong(com.example.service.CoraminFocusAccessibilityService.KEY_FREE_BREAK_UNTIL_EPOCH_MS, untilMs)
                .apply()
        }

        val forcedTab = state.selectedTab
        val slamMessage = state.lockSlamBannerMessage

        // 3. Active Study Timer: Counts during ANY active 57-minute Focus Lock session (whether the user
        // is studying in another app, studying offline with physical books, or using any tab in Coramin OS!)
        var updatedConfig = cfg
        if (nextPhase == LockPhase.HARD_LOCK_57M) {
            if (previousPhase != LockPhase.HARD_LOCK_57M || tickCounter % 2 == 0) {
                runCatching {
                    com.example.service.CoraminFocusAccessibilityService.notifyScheduleUpdatedNow(appContext)
                    com.example.service.CoraminFocusAccessibilityService.checkAndInterceptForegroundApp(appContext)
                }
            }
            val newReadingSec = cfg.todayActiveReadingSeconds + 1
            updatedConfig = cfg.copy(todayActiveReadingSeconds = newReadingSec)
            if (newReadingSec % 5L == 0L) {
                repository.saveReadingProgress(newReadingSec, cfg.todayPagesTurned)
            }
            if (newReadingSec % 60L == 0L) {
                viewModelScope.launch {
                    repository.syncTodayTelemetry(additionalStudyMinutes = 1)
                }
            }
            if (forcedTab == MainTab.PDF_READER) {
                val activeBookId = state.selectedBookId
                if (activeBookId != null && newReadingSec % 5L == 0L) {
                    val activeBook = books.value.firstOrNull { it.id == activeBookId }
                    if (activeBook != null) {
                        viewModelScope.launch {
                            repository.updateBook(
                                activeBook.copy(activeReadingSeconds = activeBook.activeReadingSeconds + 5)
                            )
                        }
                    }
                }
            }
        }

        val nextTickerIdx = if (tickCounter % 6 == 0) {
            (state.peerTickerIndex + 1) % peerMessages.size
        } else {
            state.peerTickerIndex
        }

        _uiState.update {
            it.copy(
                config = updatedConfig,
                selectedTab = forcedTab,
                lockPhase = nextPhase,
                phaseRemainingSeconds = nextRemainingSec,
                phaseTotalSeconds = nextTotalSec,
                sessionElapsedSeconds = nextSessionElapsed,
                manualOverridePhase = nextManualOverride,
                manualOverrideSecondsLeft = nextManualSec,
                secondsSinceLastInteraction = 0,
                isGuiltOverlayActive = false,
                lockSlamBannerMessage = slamMessage,
                peerTickerIndex = nextTickerIdx
            )
        }
    }

    fun recordUserStudyActivity() {
        _uiState.update {
            it.copy(
                secondsSinceLastInteraction = 0,
                isGuiltOverlayActive = false,
                lockSlamBannerMessage = null,
                blockedNavigationWarning = null
            )
        }
    }

    fun selectTab(tab: MainTab) {
        val state = _uiState.value
        if (state.is57mHardLockActive &&
            state.config.strictNavHardBlock &&
            tab.lockedDuring57m
        ) {
            SoundEngine.playGuiltWarningPulse()
            _uiState.update {
                it.copy(
                    blockedNavigationWarning = "57M HARD LOCK ACTIVE: SCREEN LOCKED TO STUDY, HABITS & ANALYTICS. (${tab.title} unlocks in 3m Free Window or via Override)"
                )
            }
            return
        }
        _uiState.update {
            it.copy(
                selectedTab = tab,
                blockedNavigationWarning = null
            )
        }
    }

    fun toggleStrictNavHardBlock() {
        val updated = _uiState.value.config.copy(
            strictNavHardBlock = !_uiState.value.config.strictNavHardBlock
        )
        repository.saveConfig(updated)
        _uiState.update {
            it.copy(
                config = updated,
                blockedNavigationWarning = null
            )
        }
    }

    // --- 57/3 CYCLE SIMULATION & TESTING CONTROLS ---
    fun triggerTest3MinFreeWindow(seconds: Int = 180) {
        SoundEngine.playBreakUnlockedChime()
        val safeSec = seconds.coerceIn(5, 900)
        appContext.getSharedPreferences("coramin_os_prefs", Context.MODE_PRIVATE)
            .edit()
            .putBoolean(com.example.service.CoraminFocusAccessibilityService.KEY_IS_IN_FREE_BREAK_WINDOW, true)
            .putLong(
                com.example.service.CoraminFocusAccessibilityService.KEY_FREE_BREAK_UNTIL_EPOCH_MS,
                System.currentTimeMillis() + (safeSec * 1000L)
            )
            .apply()
        _uiState.update {
            it.copy(
                lockPhase = LockPhase.FREE_WINDOW_3M,
                phaseRemainingSeconds = safeSec,
                phaseTotalSeconds = 180,
                manualOverridePhase = LockPhase.FREE_WINDOW_3M,
                manualOverrideSecondsLeft = safeSec,
                secondsSinceLastInteraction = 0,
                isGuiltOverlayActive = false,
                blockedNavigationWarning = null,
                lockSlamBannerMessage = null
            )
        }
    }

    fun triggerImmediateAutoReLockSlam() {
        SoundEngine.playLockSlamAlert()
        appContext.getSharedPreferences("coramin_os_prefs", Context.MODE_PRIVATE)
            .edit()
            .putBoolean(com.example.service.CoraminFocusAccessibilityService.KEY_IS_IN_FREE_BREAK_WINDOW, false)
            .putLong(com.example.service.CoraminFocusAccessibilityService.KEY_FREE_BREAK_UNTIL_EPOCH_MS, 0L)
            .apply()
        _uiState.update {
            it.copy(
                selectedTab = MainTab.PDF_READER,
                lockPhase = LockPhase.HARD_LOCK_57M,
                phaseRemainingSeconds = 57 * 60,
                phaseTotalSeconds = 57 * 60,
                manualOverridePhase = LockPhase.HARD_LOCK_57M,
                manualOverrideSecondsLeft = 57 * 60,
                lockSlamBannerMessage = "00:00 REACHED // RED LOCKDOWN GATE SLAMMED SHUT — FORCE-FOCUSED TO PDF READER",
                blockedNavigationWarning = null
            )
        }
    }

    fun triggerTestGuiltOverlay() {
        SoundEngine.playGuiltWarningPulse()
        _uiState.update {
            it.copy(
                secondsSinceLastInteraction = 185,
                isGuiltOverlayActive = true
            )
        }
    }

    // --- TAB / APP SWITCH FOCUS VIOLATION ALARM ---
    fun onUserLeftTabDuringLock(sourceReason: String = "Left Coramin OS Tab/Viewport during 57m Hard Lock") {
        val state = _uiState.value
        if (!state.is57mHardLockActive) return
        SoundEngine.triggerViolationSiren(durationCycles = 6)
        viewModelScope.launch {
            val violation = ViolationEntity(
                type = "TAB_SWITCH_ALARM",
                description = sourceReason,
                lockSecondsRemaining = state.phaseRemainingSeconds
            )
            repository.insertViolation(violation)
            repository.syncTodayTelemetry(additionalViolations = 1)
            _uiState.update {
                it.copy(
                    activeViolationAlert = violation,
                    selectedTab = MainTab.PDF_READER
                )
            }
        }
    }

    fun dismissViolationAlert() {
        SoundEngine.stopSiren()
        recordUserStudyActivity()
        _uiState.update { it.copy(activeViolationAlert = null) }
    }

    fun toggleAudioSiren() {
        val next = !_uiState.value.isAudioSirenEnabled
        SoundEngine.isAudioEnabled = next
        if (!next) SoundEngine.stopSiren()
        _uiState.update { it.copy(isAudioSirenEnabled = next) }
    }

    // --- WEEKLY TELEMETRY & ANALYTICS CALIBRATION ---
    fun logCompleted57MinStudyBlock() {
        recordUserStudyActivity()
        val updatedCfg = _uiState.value.config.copy(
            todayActiveReadingSeconds = _uiState.value.config.todayActiveReadingSeconds + 57 * 60L
        )
        repository.saveConfig(updatedCfg)
        _uiState.update { it.copy(config = updatedCfg) }
        viewModelScope.launch {
            repository.syncTodayTelemetry(additionalStudyMinutes = 57)
        }
    }

    fun updateSelectedDayTelemetry(
        dayEntity: DailyTelemetryEntity,
        newStudyMinutes: Int,
        newViolations: Int
    ) {
        recordUserStudyActivity()
        viewModelScope.launch {
            repository.updateDayTelemetryDirectly(
                dayEntity.copy(
                    studyDurationMinutes = newStudyMinutes.coerceIn(0, 960),
                    focusViolationCount = newViolations.coerceIn(0, 99),
                    deepWorkCyclesCompleted = (newStudyMinutes / 57).coerceAtLeast(0)
                )
            )
        }
    }

    // --- PDF READER OPERATIONS ---
    fun selectBook(book: PdfBookEntity) {
        recordUserStudyActivity()
        _uiState.update { it.copy(selectedBookId = book.id) }
        renderBookPage(book)
    }

    fun importLocalPdf(uri: Uri) {
        recordUserStudyActivity()
        viewModelScope.launch {
            _uiState.update { it.copy(isRenderingPdf = true) }
            val imported = PdfEngine.importPdfFromUri(appContext, uri)
            if (imported != null) {
                val newBook = PdfBookEntity(
                    title = imported.title,
                    filePath = imported.filePath,
                    totalPages = imported.totalPages,
                    currentPage = 0,
                    zoomPercent = 100
                )
                val newId = repository.insertBook(newBook)
                val savedBook = newBook.copy(id = newId)
                _uiState.update { it.copy(selectedBookId = newId) }
                renderBookPage(savedBook)
            } else {
                _uiState.update { it.copy(isRenderingPdf = false) }
            }
        }
    }

    fun navigatePdfPage(delta: Int) {
        val currentBook = getSelectedBook() ?: return
        val targetPage = (currentBook.currentPage + delta).coerceIn(0, (currentBook.totalPages - 1).coerceAtLeast(0))
        if (targetPage == currentBook.currentPage) return
        jumpToPdfPage(targetPage + 1)
    }

    fun jumpToPdfPage(oneBasedPageNumber: Int) {
        val currentBook = getSelectedBook() ?: return
        val zeroBased = (oneBasedPageNumber - 1).coerceIn(0, (currentBook.totalPages - 1).coerceAtLeast(0))
        recordUserStudyActivity()

        val newPagesTurned = _uiState.value.config.todayPagesTurned + 1
        val updatedConfig = _uiState.value.config.copy(todayPagesTurned = newPagesTurned)
        repository.saveConfig(updatedConfig)
        _uiState.update { it.copy(config = updatedConfig) }

        val updatedBook = currentBook.copy(
            currentPage = zeroBased,
            lastReadTimestamp = System.currentTimeMillis()
        )
        viewModelScope.launch {
            repository.updateBook(updatedBook)
            repository.syncTodayTelemetry(pagesReadToday = newPagesTurned)
            renderBookPage(updatedBook)
        }
    }

    fun adjustPdfZoom(deltaPercent: Int) {
        val currentBook = getSelectedBook() ?: return
        val nextZoom = (currentBook.zoomPercent + deltaPercent).coerceIn(60, 220)
        if (nextZoom == currentBook.zoomPercent) return
        recordUserStudyActivity()
        val updatedBook = currentBook.copy(zoomPercent = nextZoom)
        viewModelScope.launch {
            repository.updateBook(updatedBook)
            renderBookPage(updatedBook)
        }
    }

    private fun renderBookPage(book: PdfBookEntity) {
        renderJob?.cancel()
        renderJob = viewModelScope.launch {
            _uiState.update { it.copy(isRenderingPdf = true) }
            val bitmap = PdfEngine.renderPageBitmap(
                filePath = book.filePath,
                pageIndex = book.currentPage,
                zoomPercent = book.zoomPercent
            )
            _uiState.update {
                it.copy(
                    renderedPdfBitmap = bitmap,
                    isRenderingPdf = false
                )
            }
        }
    }

    fun getSelectedBook(): PdfBookEntity? {
        val id = _uiState.value.selectedBookId
        return books.value.firstOrNull { it.id == id } ?: books.value.firstOrNull()
    }

    // --- 20-DAY CUSTOM HABIT BUILDER & BRUTAL RESET ---
    fun createCustomHabit(
        title: String,
        category: String,
        phases: List<HabitPhaseSpec>
    ) {
        if (title.isBlank()) return
        recordUserStudyActivity()
        viewModelScope.launch {
            val cleanTitle = title.trim().uppercase()
            val prefs = appContext.getSharedPreferences("coramin_os_prefs", Context.MODE_PRIVATE)
            val defaultTime = LocalTime.now().plusMinutes(2)
            val reminderHour24 = prefs.getInt("pending_new_habit_hour24", defaultTime.hour).coerceIn(0, 23)
            val reminderMinute = prefs.getInt("pending_new_habit_min", defaultTime.minute).coerceIn(0, 59)
            prefs.edit()
                .remove("pending_new_habit_hour24")
                .remove("pending_new_habit_min")
                .apply()

            val newId = repository.insertHabit(
                HabitEntity(
                    title = cleanTitle,
                    category = category.trim().uppercase().ifBlank { "CORE DISCIPLINE" },
                    currentStreakDay = 0,
                    bestStreakDay = 0,
                    brutalResetCount = 0,
                    lastCompletedEpochDay = -1L,
                    completedDaysCsv = "",
                    phasesEncoded = HabitEntity.encodePhases(phases)
                )
            )
            com.example.audio.VoiceReminderEngine.saveHabitSchedule(
                context = appContext,
                habitId = newId,
                enabled = true,
                hour24 = reminderHour24,
                minute = reminderMinute,
                habitTitle = cleanTitle
            )
        }
    }

    fun checkInHabitToday(habit: HabitEntity) {
        recordUserStudyActivity()
        val today = LocalDate.now().toEpochDay()
        val completedSet = habit.completedDaySet().toMutableSet()

        if (habit.lastCompletedEpochDay == today) {
            // Toggle OFF today's check-in so the user can freely check/uncheck like Loop & HabitKit
            val currentDay = habit.currentStreakDay.coerceIn(1, 20)
            completedSet.remove(currentDay)
            val newStreak = (habit.currentStreakDay - 1).coerceAtLeast(0)
            val updated = habit.copy(
                currentStreakDay = newStreak,
                lastCompletedEpochDay = today - 1,
                completedDaysCsv = completedSet.sorted().joinToString(",")
            )
            viewModelScope.launch {
                repository.updateHabit(updated)
                val doneTodayCount = habits.value.count { it.id != habit.id && it.lastCompletedEpochDay == today }
                repository.syncTodayTelemetry(habitsCompletedToday = doneTodayCount)
            }
            return
        }

        val nextDay = (habit.currentStreakDay + 1).coerceAtMost(20)
        completedSet.add(nextDay)
        SoundEngine.playBreakUnlockedChime()
        val updated = habit.copy(
            currentStreakDay = nextDay,
            bestStreakDay = maxOf(habit.bestStreakDay, nextDay),
            lastCompletedEpochDay = today,
            completedDaysCsv = completedSet.sorted().joinToString(",")
        )
        viewModelScope.launch {
            repository.updateHabit(updated)
            val doneTodayCount = habits.value.count { it.id == habit.id || it.lastCompletedEpochDay == today }
            repository.syncTodayTelemetry(habitsCompletedToday = doneTodayCount)
        }
    }

    fun toggleHabitDay(habit: HabitEntity, dayNumber: Int) {
        recordUserStudyActivity()
        val targetDay = dayNumber.coerceIn(1, 20)
        val completedSet = habit.completedDaySet().toMutableSet()
        // Populate any implicit streak days first so toggling is accurate
        for (d in 1..habit.currentStreakDay) {
            completedSet.add(d)
        }
        if (completedSet.contains(targetDay)) {
            completedSet.remove(targetDay)
        } else {
            completedSet.add(targetDay)
            SoundEngine.playBreakUnlockedChime()
        }
        val newStreak = completedSet.size.coerceIn(0, 20)
        val today = LocalDate.now().toEpochDay()
        val updated = habit.copy(
            currentStreakDay = newStreak,
            bestStreakDay = maxOf(habit.bestStreakDay, newStreak),
            lastCompletedEpochDay = if (completedSet.contains(targetDay)) today else habit.lastCompletedEpochDay,
            completedDaysCsv = completedSet.sorted().joinToString(",")
        )
        viewModelScope.launch {
            repository.updateHabit(updated)
        }
    }

    fun triggerBrutalHabitResetToDayZero(habit: HabitEntity) {
        if (com.example.audio.VoiceReminderEngine.isHabitLocked(appContext, habit.id)) {
            val rem = com.example.audio.VoiceReminderEngine.getHabitLockRemainingLabel(appContext, habit.id)
            android.widget.Toast.makeText(
                appContext,
                "🔒 Habit is locked ($rem)! Unlock it first to reset.",
                android.widget.Toast.LENGTH_SHORT
            ).show()
            return
        }
        SoundEngine.playLockSlamAlert()
        viewModelScope.launch {
            val resetHabit = habit.copy(
                currentStreakDay = 0,
                completedDaysCsv = "",
                lastCompletedEpochDay = -1L,
                brutalResetCount = habit.brutalResetCount + 1
            )
            repository.updateHabit(resetHabit)
            _uiState.update {
                it.copy(brutalResetAlertHabits = listOf(habit.title))
            }
        }
    }

    fun dismissBrutalResetAlert() {
        _uiState.update { it.copy(brutalResetAlertHabits = emptyList()) }
    }

    fun deleteHabit(habitId: Long) {
        if (com.example.audio.VoiceReminderEngine.isHabitLocked(appContext, habitId)) {
            val rem = com.example.audio.VoiceReminderEngine.getHabitLockRemainingLabel(appContext, habitId)
            android.widget.Toast.makeText(
                appContext,
                "🔒 Habit is locked ($rem)! Unlock it first to delete.",
                android.widget.Toast.LENGTH_SHORT
            ).show()
            return
        }
        viewModelScope.launch {
            com.example.audio.VoiceReminderEngine.cleanupDeletedHabitPrefs(appContext, habitId)
            repository.deleteHabit(habitId)
        }
    }

    // --- GOAL MICRO-TASKS (FEEDS NO ZERO DAY) ---
    fun addMicroTask(title: String) {
        if (title.isBlank()) return
        recordUserStudyActivity()
        viewModelScope.launch {
            repository.insertMicroTask(
                MicroTaskEntity(
                    title = title.trim(),
                    isCompletedToday = false,
                    completedEpochDay = -1L
                )
            )
        }
    }

    fun toggleMicroTask(task: MicroTaskEntity) {
        recordUserStudyActivity()
        val today = LocalDate.now().toEpochDay()
        val nowCompleted = !task.isCompletedToday
        viewModelScope.launch {
            repository.updateMicroTask(
                task.copy(
                    isCompletedToday = nowCompleted,
                    completedEpochDay = if (nowCompleted) today else -1L
                )
            )
        }
    }

    fun deleteMicroTask(taskId: Long) {
        viewModelScope.launch {
            repository.deleteMicroTask(taskId)
        }
    }

    // --- DAILY PROOF LOGGING ---
    fun commitDailyProofLog(statement: String) {
        if (statement.isBlank()) return
        recordUserStudyActivity()
        val cfg = _uiState.value.config
        val today = LocalDate.now().toEpochDay()
        val habitsDoneToday = habits.value.count { it.lastCompletedEpochDay == today } +
            microTasks.value.count { it.isCompletedToday }
        val violationsToday = violations.value.size

        viewModelScope.launch {
            repository.insertProofLog(
                ProofLogEntity(
                    timestamp = System.currentTimeMillis(),
                    statement = statement.trim(),
                    pagesReadCount = cfg.todayPagesTurned,
                    activeReadingMinutes = (cfg.todayActiveReadingSeconds / 60L).toInt(),
                    habitsCompletedCount = habitsDoneToday,
                    violationsCount = violationsToday
                )
            )
        }
    }

    // --- SYSTEM & ROUTER CONFIGURATION ---
    fun updateMainFocus(newFocus: String) {
        if (newFocus.isBlank()) return
        recordUserStudyActivity()
        val updated = _uiState.value.config.copy(mainFocus = newFocus.trim().uppercase())
        repository.saveConfig(updated)
        _uiState.update { it.copy(config = updated) }
    }

    fun updateRouterAndStudySettings(
        startHour: Int,
        startMin: Int,
        endHour: Int,
        endMin: Int,
        routerSsid: String,
        routerIp: String,
        isRouterConnected: Boolean,
        cycleMode: CycleMode,
        blacklistedApps: String,
        blacklistedSites: String
    ) {
        recordUserStudyActivity()
        val updated = _uiState.value.config.copy(
            studyStartHour = startHour.coerceIn(0, 23),
            studyStartMinute = startMin.coerceIn(0, 59),
            studyEndHour = endHour.coerceIn(0, 23),
            studyEndMinute = endMin.coerceIn(0, 59),
            homeRouterSsid = routerSsid.trim().ifBlank { "CORAMIN_BUNKER_5G" },
            homeRouterIp = routerIp.trim().ifBlank { "192.168.1.1" },
            isHomeRouterConnected = isRouterConnected,
            cycleMode = cycleMode,
            blacklistedAppsCsv = blacklistedApps.trim(),
            blacklistedSitesCsv = blacklistedSites.trim()
        )
        repository.saveConfig(updated)
        _uiState.update {
            it.copy(
                config = updated,
                manualOverridePhase = null,
                manualOverrideSecondsLeft = 0
            )
        }
    }

    fun toggleCycleMode() {
        val current = _uiState.value.config.cycleMode
        val next = if (current == CycleMode.CLOCK_ALIGNED) {
            CycleMode.SESSION_57_3
        } else {
            CycleMode.CLOCK_ALIGNED
        }
        setCycleMode(next)
    }

    fun setCycleMode(mode: CycleMode) {
        recordUserStudyActivity()
        val updated = _uiState.value.config.copy(cycleMode = mode)
        repository.saveConfig(updated)
        _uiState.update {
            it.copy(
                config = updated,
                sessionElapsedSeconds = 0,
                manualOverridePhase = null,
                manualOverrideSecondsLeft = 0
            )
        }
    }

    fun updateCycleEngineParameters(
        clockBreakStartMin: Int,
        sessionLockMins: Int,
        sessionBreakMins: Int,
        guiltIdleSeconds: Int,
        autoForcePdfOnRelock: Boolean
    ) {
        recordUserStudyActivity()
        val updated = _uiState.value.config.copy(
            clockBreakStartMinute = clockBreakStartMin.coerceIn(30, 59),
            sessionLockMinutes = sessionLockMins.coerceIn(10, 180),
            sessionBreakMinutes = sessionBreakMins.coerceIn(1, 30),
            guiltIdleThresholdSeconds = guiltIdleSeconds.coerceIn(60, 600),
            autoForcePdfOnRelock = autoForcePdfOnRelock
        )
        repository.saveConfig(updated)
        _uiState.update {
            it.copy(
                config = updated,
                manualOverridePhase = null,
                manualOverrideSecondsLeft = 0
            )
        }
    }

    fun resetContinuousSession() {
        recordUserStudyActivity()
        SoundEngine.playLockSlamAlert()
        val lockSecs = _uiState.value.config.sessionLockMinutes.coerceIn(10, 180) * 60
        _uiState.update {
            it.copy(
                sessionElapsedSeconds = 0,
                lockPhase = LockPhase.HARD_LOCK_57M,
                phaseRemainingSeconds = lockSecs,
                phaseTotalSeconds = lockSecs,
                manualOverridePhase = null,
                manualOverrideSecondsLeft = 0,
                lockSlamBannerMessage = "CONTINUOUS 57/3 SESSION RESET TO ${lockSecs / 60}:00 HARD LOCK"
            )
        }
    }

    fun toggleHomeRouterConnectionState() {
        val updated = _uiState.value.config.copy(
            isHomeRouterConnected = !_uiState.value.config.isHomeRouterConnected
        )
        repository.saveConfig(updated)
        _uiState.update {
            it.copy(
                config = updated,
                manualOverridePhase = null,
                manualOverrideSecondsLeft = 0
            )
        }
    }

    fun inspectDeviceNetworkState() {
        val prefs = appContext.getSharedPreferences("coramin_os_prefs", Context.MODE_PRIVATE)
        val connectedHomeWifi = try {
            com.example.service.CoraminFocusAccessibilityService.isCurrentlyAtHomeOnWifi(appContext, prefs)
        } catch (_: Throwable) {
            false
        }
        _uiState.update { it.copy(liveNetworkDetectedWifi = connectedHomeWifi) }
    }

    companion object {
        fun provideFactory(context: Context, repository: CoraminRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return CoraminViewModel(context.applicationContext, repository) as T
                }
            }
    }
}
