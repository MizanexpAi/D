package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Router
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.audio.SoundEngine
import com.example.data.CoraminDatabase
import com.example.data.CoraminRepository
import com.example.data.MainTab
import com.example.service.LockdownForegroundService
import com.example.ui.components.BrutalResetAlertDialog
import com.example.ui.components.FocusViolationSirenDialog
import com.example.ui.components.FreeWindowCountdownBanner
import com.example.ui.components.ScreenTimeGuiltOverlay
import com.example.ui.components.StatusBannersBar
import com.example.ui.components.TopPressureCommandBar
import com.example.ui.screens.AccountabilityScreen
import com.example.ui.screens.AnalyticsHabitMonitorScreen
import com.example.ui.screens.HabitBuilderScreen
import com.example.ui.screens.PdfReaderScreen
import com.example.ui.screens.RouterConfigScreen
import com.example.ui.theme.BorderHairline
import com.example.ui.theme.BunkerSurface
import com.example.ui.theme.ElevatedBunker
import com.example.ui.theme.FreeCyan
import com.example.ui.theme.LockdownRed
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.SteelSlate
import com.example.viewmodel.CoraminViewModel
import com.example.widget.CoraminGlanceAppWidget
import com.example.widget.EXTRA_QUICK_LAUNCH_57_3_TIMER
import java.time.LocalDate

class MainActivity : ComponentActivity() {
    private val interceptedAppState = androidx.compose.runtime.mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        com.example.ui.theme.AppThemeController.init(applicationContext)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )

        val database = CoraminDatabase.getInstance(applicationContext)
        val repository = CoraminRepository(applicationContext, database.coraminDao())
        val quickLaunch57_3FromWidget = intent?.getBooleanExtra(EXTRA_QUICK_LAUNCH_57_3_TIMER, false) == true
        handleInterceptIntent(intent)

        setContent {
            val viewModel: CoraminViewModel = viewModel(
                factory = CoraminViewModel.provideFactory(applicationContext, repository)
            )
            val interceptedLabel by interceptedAppState
            LaunchedEffect(quickLaunch57_3FromWidget) {
                if (quickLaunch57_3FromWidget) {
                    viewModel.triggerImmediateAutoReLockSlam()
                    viewModel.selectTab(MainTab.PDF_READER)
                    intent?.removeExtra(EXTRA_QUICK_LAUNCH_57_3_TIMER)
                }
            }
            CoraminHardcoreOsApp(
                viewModel = viewModel,
                interceptedAppName = interceptedLabel,
                onDismissInterceptDialog = { interceptedAppState.value = null }
            )
        }
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleInterceptIntent(intent)
    }

    private fun handleInterceptIntent(intent: android.content.Intent?) {
        val pkg = intent?.getStringExtra(com.example.service.CoraminFocusAccessibilityService.EXTRA_INTERCEPTED_PACKAGE)
        val label = intent?.getStringExtra(com.example.service.CoraminFocusAccessibilityService.EXTRA_INTERCEPTED_LABEL)
        if (!pkg.isNullOrBlank()) {
            interceptedAppState.value = label ?: com.example.service.CoraminFocusAccessibilityService.friendlyAppName(pkg)
            intent.removeExtra(com.example.service.CoraminFocusAccessibilityService.EXTRA_INTERCEPTED_PACKAGE)
            intent.removeExtra(com.example.service.CoraminFocusAccessibilityService.EXTRA_INTERCEPTED_LABEL)
        }
    }
}

@Composable
fun CoraminHardcoreOsApp(
    viewModel: CoraminViewModel,
    interceptedAppName: String? = null,
    onDismissInterceptDialog: () -> Unit = {}
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val books by viewModel.books.collectAsStateWithLifecycle()
    val habits by viewModel.habits.collectAsStateWithLifecycle()
    val microTasks by viewModel.microTasks.collectAsStateWithLifecycle()
    val proofLogs by viewModel.proofLogs.collectAsStateWithLifecycle()
    val violations by viewModel.violations.collectAsStateWithLifecycle()
    val weeklyTelemetry by viewModel.weeklyTelemetry.collectAsStateWithLifecycle()
    val serviceSnapshot by LockdownForegroundService.serviceState.collectAsStateWithLifecycle()
    val isFocusAmbiencePlaying by SoundEngine.isFocusAmbiencePlaying.collectAsStateWithLifecycle()
    val isFloatingBoardActive by com.example.floating.FloatingBoardStore.isBoardActive.collectAsStateWithLifecycle()
    val quizPacerState by com.example.floating.QuizPacerStore.state.collectAsStateWithLifecycle()
    var showFloatingBoardDialog by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    var floatingDialogInitialTab by androidx.compose.runtime.remember { androidx.compose.runtime.mutableIntStateOf(0) }

    // Keep Glance Home Screen Widget automatically synced with 20-day habit streaks & reading timer
    LaunchedEffect(habits, uiState.config.todayActiveReadingSeconds / 60L) {
        runCatching { CoraminGlanceAppWidget.refreshAllWidgets(context) }
    }

    // Request POST_NOTIFICATIONS on Android 13+ for scheduled Habit Reminders, and ensure persistent 57/3 notification is OFF
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ -> }

    LaunchedEffect(Unit) {
        runCatching {
            val prefs = context.getSharedPreferences("coramin_os_prefs", android.content.Context.MODE_PRIVATE)
            val a11yRunning = com.example.service.CoraminFocusAccessibilityService.isAccessibilityServiceEnabled(context)
            val needsBackupShield = !a11yRunning &&
                com.example.service.CoraminFocusAccessibilityService.isUsageStatsPermissionGranted(context) &&
                (com.example.service.CoraminFocusAccessibilityService.isAnyLockPeriodActive(prefs, context) ||
                    com.example.service.CoraminFocusAccessibilityService.isFocusLockOrScheduleActive(prefs, context) ||
                    com.example.service.Doomscroll357Engine.loadSnapshot(context).config.enabled)
            com.example.floating.FloatingBoardStore.ensureLoaded(context)
            if (needsBackupShield) {
                // Accessibility is OFF: automatically engage Foreground Backup Shield so app blocking & anti-tamper keep working!
                LockdownForegroundService.startService(context)
            } else if (a11yRunning) {
                // Accessibility Shield is healthy: stop persistent foreground notification to preserve 0% idle battery
                LockdownForegroundService.stopService(context)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val granted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
                if (!granted) {
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }
        }
    }

    val toggleForegroundService: () -> Unit = {
        if (serviceSnapshot.isServiceRunning) {
            LockdownForegroundService.stopService(context)
        } else {
            LockdownForegroundService.startService(context)
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current

    // Sync Foreground Service state cleanly WITHOUT blasting a siren just for going to the Home screen!
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                LockdownForegroundService.notifyAppForegroundChanged(false)
            } else if (event == Lifecycle.Event.ON_RESUME) {
                LockdownForegroundService.notifyAppForegroundChanged(true)
                viewModel.inspectDeviceNetworkState()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // BackHandler for custom tab navigation back to PDF Reader
    if (uiState.selectedTab != MainTab.PDF_READER) {
        BackHandler {
            viewModel.selectTab(MainTab.PDF_READER)
        }
    }

    val todayEpoch = LocalDate.now().toEpochDay()
    val completedHabitsToday = habits.count { it.lastCompletedEpochDay == todayEpoch }
    val completedTasksToday = microTasks.count { it.isCompletedToday }
    val isNoZeroDayCleared = (completedHabitsToday + completedTasksToday) >= 1 ||
        uiState.config.todayActiveReadingSeconds >= 900L

    val peerMessage = viewModel.peerMessages[uiState.peerTickerIndex % viewModel.peerMessages.size]
    val selectedBook = books.firstOrNull { it.id == uiState.selectedBookId } ?: books.firstOrNull()

    MyApplicationTheme(isFreeWindowActive = uiState.is3mFreeWindowActive) {
        com.example.ui.components.SwissBlueprintGridBackground {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = androidx.compose.ui.graphics.Color.Transparent,
            contentWindowInsets = WindowInsets.safeDrawing,
            topBar = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(androidx.compose.ui.graphics.Color.Transparent)
                        .windowInsetsPadding(
                            WindowInsets.safeDrawing.only(
                                WindowInsetsSides.Top + WindowInsetsSides.Horizontal
                            )
                        )
                        .padding(top = 4.dp)
                ) {
                    TopPressureCommandBar(
                        uiState = uiState,
                        isNoZeroDayCleared = isNoZeroDayCleared,
                        isForegroundServiceRunning = serviceSnapshot.isServiceRunning,
                        isFocusAmbiencePlaying = isFocusAmbiencePlaying,
                        isFloatingBoardActive = isFloatingBoardActive || quizPacerState.isFloatingVisible,
                        peerMessage = peerMessage,
                        onUpdateMainFocus = viewModel::updateMainFocus,
                        onOpenFloatingBoard = {
                            floatingDialogInitialTab = 0
                            showFloatingBoardDialog = true
                        },
                        onOpenQuizTimer = {
                            floatingDialogInitialTab = 1
                            showFloatingBoardDialog = true
                        },
                        onToggleCycleMode = viewModel::toggleCycleMode,
                        onSelectCycleMode = viewModel::setCycleMode,
                        onUpdateCycleParameters = viewModel::updateCycleEngineParameters,
                        onResetContinuousSession = viewModel::resetContinuousSession,
                        onToggleForegroundService = toggleForegroundService,
                        onToggleFocusAmbience = { SoundEngine.toggleFocusAmbience() },
                        onToggleRouterConnected = viewModel::toggleHomeRouterConnectionState,
                        onToggleStrictNavBlock = viewModel::toggleStrictNavHardBlock,
                        onToggleAudioSiren = viewModel::toggleAudioSiren,
                        onTest3MinFreeWindow = viewModel::triggerTest3MinFreeWindow,
                        onTestAutoReLockSlam = viewModel::triggerImmediateAutoReLockSlam,
                        onTestTabSwitchSiren = {
                            viewModel.onUserLeftTabDuringLock(
                                "Simulated Tab-Switch Breach during 57-Minute Hard Lock"
                            )
                        },
                        onTestGuiltOverlay = viewModel::triggerTestGuiltOverlay
                    )

                    if (uiState.is3mFreeWindowActive) {
                        FreeWindowCountdownBanner(
                            remainingSeconds = uiState.phaseRemainingSeconds,
                            onSlamLockEarly = viewModel::triggerImmediateAutoReLockSlam,
                            onFastForwardToLast5Seconds = { viewModel.triggerTest3MinFreeWindow(5) }
                        )
                    }

                    StatusBannersBar(
                        lockSlamMessage = uiState.lockSlamBannerMessage,
                        blockedNavWarning = uiState.blockedNavigationWarning,
                        onDismissNotifications = viewModel::recordUserStudyActivity,
                        onUnlockStrictNav = viewModel::toggleStrictNavHardBlock
                    )
                }
            },
            bottomBar = {
                // Flagship Floating Frosted Pill Navigation Dock (Opal / Linear Style)
                val dockShape = androidx.compose.foundation.shape.RoundedCornerShape(28.dp)
                val isLight = com.example.ui.theme.AppThemeController.isLightMode
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(
                            WindowInsets.safeDrawing.only(
                                WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal
                            )
                        )
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                        .testTag("bottom_navigation_bar")
                ) {
                    androidx.compose.material3.Surface(
                        color = if (isLight) {
                            androidx.compose.ui.graphics.Color(0xFFFFFFFF).copy(alpha = 0.96f)
                        } else {
                            androidx.compose.ui.graphics.Color(0xFF131620).copy(alpha = 0.96f)
                        },
                        shape = dockShape,
                        shadowElevation = 12.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                width = 1.dp,
                                color = if (isLight) {
                                    com.example.ui.theme.BorderHairline
                                } else {
                                    androidx.compose.ui.graphics.Color.White.copy(alpha = 0.10f)
                                },
                                shape = dockShape
                            )
                    ) {
                        androidx.compose.foundation.layout.Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 6.dp, vertical = 6.dp),
                            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceEvenly,
                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                        ) {
                            val tabs = listOf(
                                Triple(MainTab.ANALYTICS, Icons.Default.Analytics, "Focus" to "nav_tab_analytics"),
                                Triple(MainTab.ROUTER_CONFIG, Icons.Default.Shield, "Shield" to "nav_tab_router"),
                                Triple(MainTab.HABIT_BUILDER, Icons.Default.LocalFireDepartment, "Habits" to "nav_tab_habits"),
                                Triple(MainTab.PDF_READER, Icons.Default.MenuBook, "Library" to "nav_tab_pdf"),
                                Triple(MainTab.ACCOUNTABILITY_LOG, Icons.Default.FactCheck, "Journal" to "nav_tab_proof")
                            )

                            tabs.forEach { (tab, icon, labelTag) ->
                                val (shortLabel, tag) = labelTag
                                val isSelected = uiState.selectedTab == tab
                                val isRestrictedBy57mLock = uiState.is57mHardLockActive &&
                                    uiState.config.strictNavHardBlock &&
                                    tab.lockedDuring57m
                                val pillShape = androidx.compose.foundation.shape.RoundedCornerShape(22.dp)

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .background(
                                            color = if (isSelected) {
                                                FreeCyan.copy(alpha = if (isLight) 0.14f else 0.20f)
                                            } else {
                                                androidx.compose.ui.graphics.Color.Transparent
                                            },
                                            shape = pillShape
                                        )
                                        .clickable {
                                            SoundEngine.playAnimeTabSwitch()
                                            viewModel.selectTab(tab)
                                        }
                                        .padding(vertical = 8.dp, horizontal = 2.dp)
                                        .testTag(tag),
                                    contentAlignment = androidx.compose.ui.Alignment.Center
                                ) {
                                    Column(
                                        horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally,
                                        verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(3.dp)
                                    ) {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = tab.title,
                                            tint = when {
                                                isSelected -> if (isLight) FreeCyan else androidx.compose.ui.graphics.Color.White
                                                isRestrictedBy57mLock -> LockdownRed.copy(alpha = 0.65f)
                                                else -> SteelSlate
                                            }
                                        )
                                        Text(
                                            text = shortLabel,
                                            fontFamily = com.example.ui.theme.PlusJakartaSansFontFamily,
                                            fontWeight = if (isSelected) androidx.compose.ui.text.font.FontWeight.Bold else androidx.compose.ui.text.font.FontWeight.Medium,
                                            fontSize = androidx.compose.ui.unit.TextUnit(10.5f, androidx.compose.ui.unit.TextUnitType.Sp),
                                            color = when {
                                                isSelected -> if (isLight) FreeCyan else androidx.compose.ui.graphics.Color.White
                                                isRestrictedBy57mLock -> LockdownRed.copy(alpha = 0.65f)
                                                else -> SteelSlate
                                            },
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                androidx.compose.animation.Crossfade(
                    targetState = uiState.selectedTab,
                    animationSpec = androidx.compose.animation.core.tween(durationMillis = 220),
                    label = "AnimeTabTransition"
                ) { activeTab ->
                    when (activeTab) {
                        MainTab.PDF_READER -> {
                            PdfReaderScreen(
                                books = books,
                                selectedBook = selectedBook,
                                renderedBitmap = uiState.renderedPdfBitmap,
                                isRendering = uiState.isRenderingPdf,
                                is57mLockActive = uiState.is57mHardLockActive,
                                todayActiveReadingSeconds = uiState.config.todayActiveReadingSeconds,
                                microTasks = microTasks,
                                onSelectBook = viewModel::selectBook,
                                onImportPdfUri = viewModel::importLocalPdf,
                                onPrevPage = { viewModel.navigatePdfPage(-1) },
                                onNextPage = { viewModel.navigatePdfPage(1) },
                                onJumpToPage = viewModel::jumpToPdfPage,
                                onZoomIn = { viewModel.adjustPdfZoom(20) },
                                onZoomOut = { viewModel.adjustPdfZoom(-20) },
                                onToggleMicroTask = viewModel::toggleMicroTask,
                                onAddMicroTask = viewModel::addMicroTask,
                                onDeleteMicroTask = viewModel::deleteMicroTask
                            )
                        }

                        MainTab.HABIT_BUILDER -> {
                            HabitBuilderScreen(
                                habits = habits,
                                todayReadingMinutes = (uiState.config.todayActiveReadingSeconds / 60L).toInt(),
                                is57mLockActive = uiState.is57mHardLockActive,
                                remainingCycleSeconds = uiState.phaseRemainingSeconds,
                                onQuickStart57_3Timer = {
                                    SoundEngine.playAnimeSealEngage()
                                    viewModel.triggerImmediateAutoReLockSlam()
                                    viewModel.selectTab(MainTab.PDF_READER)
                                },
                                onCreateHabit = viewModel::createCustomHabit,
                                onCheckInHabitToday = viewModel::checkInHabitToday,
                                onToggleHabitDay = viewModel::toggleHabitDay,
                                onSimulateMissedDayReset = viewModel::triggerBrutalHabitResetToDayZero,
                                onDeleteHabit = viewModel::deleteHabit
                            )
                        }

                        MainTab.ANALYTICS -> {
                            AnalyticsHabitMonitorScreen(
                                weeklyTelemetry = weeklyTelemetry,
                                habits = habits,
                                todayActiveReadingSeconds = uiState.config.todayActiveReadingSeconds,
                                is57mLockActive = uiState.is57mHardLockActive,
                                remainingCycleSeconds = uiState.phaseRemainingSeconds,
                                onQuickStart57_3Timer = {
                                    SoundEngine.playAnimeSealEngage()
                                    viewModel.triggerImmediateAutoReLockSlam()
                                    viewModel.selectTab(MainTab.PDF_READER)
                                },
                                onNavigateToBlocker = {
                                    SoundEngine.playAnimeTabSwitch()
                                    viewModel.selectTab(MainTab.ROUTER_CONFIG)
                                },
                                isForegroundServiceRunning = serviceSnapshot.isServiceRunning,
                                backgroundProtectedSeconds = serviceSnapshot.backgroundProtectedSeconds,
                                isFocusAmbiencePlaying = isFocusAmbiencePlaying,
                                onToggleForegroundService = toggleForegroundService,
                                onToggleFocusAmbience = {
                                    SoundEngine.playAnimeTap()
                                    SoundEngine.toggleFocusAmbience()
                                },
                                onLogCompleted57mBlock = viewModel::logCompleted57MinStudyBlock,
                                onCalibrateDayTelemetry = viewModel::updateSelectedDayTelemetry,
                                onCheckInHabitToday = viewModel::checkInHabitToday,
                                onSimulateMissedDayReset = viewModel::triggerBrutalHabitResetToDayZero,
                                onDeleteHabit = viewModel::deleteHabit,
                                onNavigateToHabitBuilder = {
                                    SoundEngine.playAnimeTabSwitch()
                                    viewModel.selectTab(MainTab.HABIT_BUILDER)
                                }
                            )
                        }

                        MainTab.ACCOUNTABILITY_LOG -> {
                            AccountabilityScreen(
                                todayReadingSeconds = uiState.config.todayActiveReadingSeconds,
                                todayPagesTurned = uiState.config.todayPagesTurned,
                                completedHabitsAndTasksToday = completedHabitsToday + completedTasksToday,
                                isNoZeroDayCleared = isNoZeroDayCleared,
                                proofLogs = proofLogs,
                                violations = violations,
                                onCommitProofLog = viewModel::commitDailyProofLog,
                                onSimulateTabViolation = {
                                    viewModel.onUserLeftTabDuringLock(
                                        "Simulated Tab-Switch Breach during 57-Minute Hard Lock"
                                    )
                                },
                                onSimulateGuiltOverlay = viewModel::triggerTestGuiltOverlay
                            )
                        }

                        MainTab.ROUTER_CONFIG -> {
                            RouterConfigScreen(
                                config = uiState.config,
                                lockPhase = uiState.lockPhase,
                                phaseRemainingSeconds = uiState.phaseRemainingSeconds,
                                sessionElapsedSeconds = uiState.sessionElapsedSeconds,
                                onSelectCycleMode = viewModel::setCycleMode,
                                onUpdateCycleParameters = viewModel::updateCycleEngineParameters,
                                onResetContinuousSession = viewModel::resetContinuousSession,
                                onTrigger3MinFreeBreakNow = { viewModel.triggerTest3MinFreeWindow(180) },
                                onSlam57mLockNow = viewModel::triggerImmediateAutoReLockSlam,
                                onSaveConfig = viewModel::updateRouterAndStudySettings
                            )
                        }
                    }
                }

                // Show Floating Quick Note Overlay ONLY on the PDF Reader tab so other screens stay 100% clean
                if (uiState.selectedTab == MainTab.PDF_READER) {
                    com.example.ui.components.QuickCaptureFloatingOverlay(
                        currentBookTitle = selectedBook?.title,
                        currentBookPage = selectedBook?.currentPage ?: 0,
                        currentBookTotalPages = selectedBook?.totalPages ?: 1,
                        is57mLockActive = uiState.is57mHardLockActive,
                        remainingCycleSeconds = uiState.phaseRemainingSeconds,
                        onAddMicroTask = viewModel::addMicroTask,
                        onSyncNoteToJournal = viewModel::commitDailyProofLog,
                        onUserStudyActivity = viewModel::recordUserStudyActivity
                    )
                }

                // Screen-Time Guilt Overlay
                if (uiState.isGuiltOverlayActive) {
                    ScreenTimeGuiltOverlay(
                        idleSeconds = uiState.secondsSinceLastInteraction,
                        onResumeActiveStudy = {
                            viewModel.navigatePdfPage(1)
                            viewModel.recordUserStudyActivity()
                        }
                    )
                }
            }
        }

        // Tab-Switch Focus Violation Siren Modal
        uiState.activeViolationAlert?.let { violation ->
            FocusViolationSirenDialog(
                violation = violation,
                onAcknowledgeAndReturnToPdf = viewModel::dismissViolationAlert
            )
        }

        // Brutal Habit Reset to Day 0 Modal
        if (uiState.brutalResetAlertHabits.isNotEmpty()) {
            BrutalResetAlertDialog(
                resetHabitTitles = uiState.brutalResetAlertHabits,
                onDismiss = viewModel::dismissBrutalResetAlert
            )
        }

        // Pro Floating Task Clocks & Custom Quiz Pacer Control Dialog
        if (showFloatingBoardDialog) {
            com.example.ui.components.FloatingBoardControlDialog(
                microTasks = microTasks,
                initialTab = floatingDialogInitialTab,
                onDismiss = { showFloatingBoardDialog = false }
            )
        }

        // Real-Time OS App Blocker Intercept Modal + Custom Motivational Video Player
        if (interceptedAppName != null) {
            val videoConfig = androidx.compose.runtime.remember(interceptedAppName) {
                com.example.video.MotivationVideoManager.consumeNextVideoForIntercept(context)
            }
            LaunchedEffect(interceptedAppName) {
                if (videoConfig.voiceWarningEnabled) {
                    com.example.audio.VoiceReminderEngine.speakMotivationWarningNow(
                        context,
                        videoConfig.warningMessage
                    )
                }
            }

            androidx.compose.material3.AlertDialog(
                onDismissRequest = onDismissInterceptDialog,
                containerColor = BunkerSurface,
                title = {
                    Text(
                        text = "🛡️ $interceptedAppName Blocked!",
                        style = MaterialTheme.typography.titleLarge,
                        color = LockdownRed
                    )
                },
                text = {
                    Column(verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = videoConfig.warningMessage,
                            style = MaterialTheme.typography.bodyMedium,
                            color = com.example.ui.theme.TerminalWhite
                        )
                        if (videoConfig.enabled && videoConfig.hasCustomVideoFile && !videoConfig.localFilePath.isNullOrBlank()) {
                            androidx.compose.material3.Surface(
                                color = ObsidianBlack,
                                shape = androidx.compose.foundation.shape.RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp)
                                    .border(
                                        1.5.dp,
                                        com.example.ui.theme.WarningAmber,
                                        androidx.compose.foundation.shape.RoundedCornerShape(14.dp)
                                    )
                            ) {
                                androidx.compose.ui.viewinterop.AndroidView(
                                    factory = { ctx ->
                                        android.widget.VideoView(ctx).apply {
                                            setVideoPath(videoConfig.localFilePath)
                                            setOnPreparedListener { mp ->
                                                mp.isLooping = true
                                                start()
                                            }
                                            start()
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(4.dp)
                                        .let { m -> m }
                                )
                            }
                        }
                    }
                },
                confirmButton = {
                    androidx.compose.material3.Button(
                        onClick = {
                            onDismissInterceptDialog()
                            viewModel.selectTab(MainTab.PDF_READER)
                        },
                        colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                            containerColor = com.example.ui.theme.FreeGreen,
                            contentColor = ObsidianBlack
                        )
                    ) {
                        Text("Return to Study")
                    }
                }
            )
        }
        }
    }
}
