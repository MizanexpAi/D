package com.example.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.audio.SoundEngine
import com.example.data.CoraminDatabase
import com.example.data.CoraminRepository
import com.example.data.CycleMode
import com.example.data.LockPhase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.time.LocalTime
import java.util.Locale

data class ServiceLockdownSnapshot(
    val isServiceRunning: Boolean = false,
    val lockPhase: LockPhase = LockPhase.HARD_LOCK_57M,
    val phaseRemainingSeconds: Int = 57 * 60,
    val phaseTotalSeconds: Int = 57 * 60,
    val sessionElapsedSeconds: Int = 0,
    val todayStudySeconds: Long = 0L,
    val backgroundProtectedSeconds: Long = 0L,
    val isInAppForeground: Boolean = true,
    val backgroundGuardAutoSiren: Boolean = true
)

class LockdownForegroundService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var tickerJob: Job? = null
    private lateinit var repository: CoraminRepository

    override fun onCreate() {
        super.onCreate()
        val db = CoraminDatabase.getInstance(applicationContext)
        repository = CoraminRepository(applicationContext, db.coraminDao())
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP_SERVICE -> {
                val prefs = getSharedPreferences("coramin_os_prefs", Context.MODE_PRIVATE)
                if (CoraminFocusAccessibilityService.isMultiDayHardLockActive(prefs)) {
                    startInForegroundWithNotification()
                    startBackgroundEngineLoop()
                    return START_STICKY
                }
                stopLockdownService()
                return START_NOT_STICKY
            }
            ACTION_TRIGGER_3M_BREAK -> {
                SoundEngine.playBreakUnlockedChime()
                _serviceState.update {
                    it.copy(
                        lockPhase = LockPhase.FREE_WINDOW_3M,
                        phaseRemainingSeconds = 180,
                        phaseTotalSeconds = 180
                    )
                }
            }
            ACTION_SLAM_57M_LOCK -> {
                SoundEngine.playLockSlamAlert()
                _serviceState.update {
                    it.copy(
                        lockPhase = LockPhase.HARD_LOCK_57M,
                        phaseRemainingSeconds = 57 * 60,
                        phaseTotalSeconds = 57 * 60
                    )
                }
            }
            else -> {
                startInForegroundWithNotification()
                startBackgroundEngineLoop()
            }
        }
        return START_STICKY
    }

    private fun startInForegroundWithNotification() {
        val cfg = repository.loadConfig()
        _serviceState.update {
            it.copy(
                isServiceRunning = true,
                todayStudySeconds = cfg.todayActiveReadingSeconds
            )
        }
        val notification = buildPersistentNotification(
            phase = _serviceState.value.lockPhase,
            remainingSeconds = _serviceState.value.phaseRemainingSeconds,
            totalSeconds = _serviceState.value.phaseTotalSeconds,
            todayStudyMinutes = (cfg.todayActiveReadingSeconds / 60L).toInt(),
            mainFocus = cfg.mainFocus
        )
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                startForeground(
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
                )
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
        } catch (_: Throwable) {
            // In unit test or restricted background context, continue updating state flow
        }
    }

    private fun isPhoneScreenActive(): Boolean {
        return try {
            val pm = getSystemService(Context.POWER_SERVICE) as? android.os.PowerManager
            pm?.isInteractive != false
        } catch (_: Throwable) {
            true
        }
    }

    private fun startBackgroundEngineLoop() {
        if (tickerJob?.isActive == true) return
        tickerJob = serviceScope.launch {
            var habitCheckAccumulatorSec = 0
            var lastNotifiedPhase: LockPhase? = null
            var lastNotifiedMinuteBucket = -1
            while (isActive) {
                val screenOn = isPhoneScreenActive()
                if (!screenOn) {
                    // Phone screen is OFF: AlarmManager handles exact habit reminders; sleep 30s (0% battery drain)
                    delay(BatteryPowerPolicy.SCREEN_OFF_DEEP_SLEEP_MS)
                    continue
                }

                val prefs = getSharedPreferences("coramin_os_prefs", Context.MODE_PRIVATE)
                val a11yActive = CoraminFocusAccessibilityService.activeServiceInstance != null
                val isScheduleEngaged = CoraminFocusAccessibilityService.isFocusLockOrScheduleActive(
                    prefs = prefs,
                    context = applicationContext,
                    ignoreFreeBreakWindow = true
                )

                val is357Enabled = Doomscroll357Engine.loadSnapshot(applicationContext).config.enabled
                val loopDelayMs = BatteryPowerPolicy.computeForegroundServiceDelayMs(
                    screenOn = true,
                    isAccessibilityActive = a11yActive,
                    isStudyScheduleEngaged = isScheduleEngaged || (is357Enabled && !a11yActive)
                )

                if ((isScheduleEngaged || is357Enabled) && !a11yActive) {
                    // UsageStats fallback when Accessibility is OFF: 500ms twice = 1s tick
                    delay(loopDelayMs)
                    runCatching {
                        CoraminFocusAccessibilityService.checkAndInterceptForegroundApp(applicationContext)
                    }
                    delay(loopDelayMs)
                } else {
                    delay(loopDelayMs)
                }

                val stepSeconds = if (isScheduleEngaged) 1 else (loopDelayMs / 1000L).toInt().coerceAtLeast(1)
                habitCheckAccumulatorSec += stepSeconds

                // Run foreground check during Study Hours, when Accessibility is OFF, or when 3/57 is in cooldown
                if (isScheduleEngaged || !a11yActive || Doomscroll357Engine.state.value.isInCooldown()) {
                    runCatching {
                        CoraminFocusAccessibilityService.checkAndInterceptForegroundApp(applicationContext)
                    }
                }

                // Every 15 seconds (drift-free across 1s/2s/5s cadences), check due Habit Voice Reminders
                if (habitCheckAccumulatorSec >= 15) {
                    habitCheckAccumulatorSec = 0
                    runCatching {
                        val db = CoraminDatabase.getInstance(applicationContext)
                        val habits = db.coraminDao().getAllHabitsOnce()
                        com.example.audio.VoiceReminderEngine.checkAndTriggerDueHabitVoiceReminders(
                            applicationContext,
                            habits
                        )
                    }
                }

                val cfg = repository.loadConfig()
                val cur = _serviceState.value

                val now = LocalTime.now()
                val nextPhase: LockPhase
                val nextRem: Int
                val nextTot: Int
                var nextElapsed = cur.sessionElapsedSeconds

                if (!isScheduleEngaged) {
                    nextPhase = LockPhase.OUTSIDE_STUDY_HOURS
                    nextRem = 0
                    nextTot = 3600
                } else when (cfg.cycleMode) {
                    CycleMode.CLOCK_ALIGNED -> {
                        val breakStartSec = cfg.clockBreakStartMinute.coerceIn(50, 59) * 60
                        val secIntoHour = now.minute * 60 + now.second
                        if (secIntoHour < breakStartSec) {
                            nextPhase = LockPhase.HARD_LOCK_57M
                            nextRem = breakStartSec - secIntoHour
                            nextTot = breakStartSec
                        } else {
                            nextPhase = LockPhase.FREE_WINDOW_3M
                            nextRem = 3600 - secIntoHour
                            nextTot = (3600 - breakStartSec).coerceAtLeast(60)
                        }
                    }
                    CycleMode.SESSION_57_3 -> {
                        val lockSec = cfg.sessionLockMinutes.coerceIn(45, 59) * 60
                        val breakSec = cfg.sessionBreakMinutes.coerceIn(1, 15) * 60
                        val totalCycle = lockSec + breakSec
                        nextElapsed = (cur.sessionElapsedSeconds + 1) % totalCycle
                        if (nextElapsed < lockSec) {
                            nextPhase = LockPhase.HARD_LOCK_57M
                            nextRem = lockSec - nextElapsed
                            nextTot = lockSec
                        } else {
                            nextPhase = LockPhase.FREE_WINDOW_3M
                            nextRem = totalCycle - nextElapsed
                            nextTot = breakSec
                        }
                    }
                }

                if (!cur.isInAppForeground) {
                    val isFreeBreakNow = (nextPhase == LockPhase.FREE_WINDOW_3M)
                    if (prefs.getBoolean(CoraminFocusAccessibilityService.KEY_IS_IN_FREE_BREAK_WINDOW, false) != isFreeBreakNow) {
                        val untilMs = if (isFreeBreakNow) {
                            System.currentTimeMillis() + (nextRem.coerceIn(1, 900) * 1000L) + 2000L
                        } else {
                            0L
                        }
                        prefs.edit()
                            .putBoolean(CoraminFocusAccessibilityService.KEY_IS_IN_FREE_BREAK_WINDOW, isFreeBreakNow)
                            .putLong(CoraminFocusAccessibilityService.KEY_FREE_BREAK_UNTIL_EPOCH_MS, untilMs)
                            .apply()
                    }
                }

                val newBgProtected = if (!cur.isInAppForeground) {
                    cur.backgroundProtectedSeconds + stepSeconds
                } else {
                    cur.backgroundProtectedSeconds
                }

                // Credit study time accurately when studying outside Coramin OS
                var latestStudySeconds = maxOf(cfg.todayActiveReadingSeconds, cur.todayStudySeconds)
                if (!cur.isInAppForeground && nextPhase == LockPhase.HARD_LOCK_57M) {
                    latestStudySeconds += stepSeconds
                    if (latestStudySeconds % 15L == 0L) {
                        repository.saveReadingProgress(latestStudySeconds, cfg.todayPagesTurned)
                    }
                    if (latestStudySeconds % 60L == 0L) {
                        repository.syncTodayTelemetry(additionalStudyMinutes = 1)
                    }
                }

                _serviceState.update {
                    it.copy(
                        isServiceRunning = true,
                        lockPhase = nextPhase,
                        phaseRemainingSeconds = nextRem,
                        phaseTotalSeconds = nextTot,
                        sessionElapsedSeconds = nextElapsed,
                        todayStudySeconds = latestStudySeconds,
                        backgroundProtectedSeconds = newBgProtected
                    )
                }

                // Battery Saver Notification Update:
                // Only call NotificationManager.notify() when the phase changes OR once per minute (60s)!
                // SystemUI's native ChronometerCountDown handles live second-by-second rendering with 0% CPU wakeups.
                val currentMinuteBucket = nextRem / 60
                if (nextPhase != lastNotifiedPhase || currentMinuteBucket != lastNotifiedMinuteBucket) {
                    lastNotifiedPhase = nextPhase
                    lastNotifiedMinuteBucket = currentMinuteBucket
                    updatePersistentNotification(
                        phase = nextPhase,
                        remainingSeconds = nextRem,
                        totalSeconds = nextTot,
                        todayStudyMinutes = (latestStudySeconds / 60L).toInt(),
                        mainFocus = cfg.mainFocus
                    )
                }
            }
        }
    }

    private fun updatePersistentNotification(
        phase: LockPhase,
        remainingSeconds: Int,
        totalSeconds: Int,
        todayStudyMinutes: Int,
        mainFocus: String
    ) {
        try {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            val notification = buildPersistentNotification(
                phase = phase,
                remainingSeconds = remainingSeconds,
                totalSeconds = totalSeconds,
                todayStudyMinutes = todayStudyMinutes,
                mainFocus = mainFocus
            )
            nm.notify(NOTIFICATION_ID, notification)
        } catch (_: Throwable) {
        }
    }

    private fun buildPersistentNotification(
        phase: LockPhase,
        remainingSeconds: Int,
        totalSeconds: Int,
        todayStudyMinutes: Int,
        mainFocus: String
    ): Notification {
        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingOpen = PendingIntent.getActivity(
            this,
            0,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(this, LockdownForegroundService::class.java).apply {
            action = ACTION_STOP_SERVICE
        }
        val pendingStop = PendingIntent.getService(
            this,
            1,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val minLeft = (remainingSeconds / 60).coerceAtLeast(1)

        val title = when (phase) {
            LockPhase.HARD_LOCK_57M -> "🔒 57m Focus Lock • ~${minLeft}m left (Battery Saver)"
            LockPhase.FREE_WINDOW_3M -> "🌿 3m Micro-Break Unlocked • ${minLeft}m left"
            LockPhase.OUTSIDE_STUDY_HOURS -> "⚡ Coramin Focus Guard • Standby"
        }

        val noZeroStatus = if (todayStudyMinutes >= 15) "No Zero Day: Cleared ✅" else "No Zero Day: ${todayStudyMinutes}/15m"
        val body = "$noZeroStatus • Today: ${todayStudyMinutes}m • Focus: $mainFocus"
        val elapsed = (totalSeconds - remainingSeconds).coerceAtLeast(0)

        val prefs = getSharedPreferences("coramin_os_prefs", Context.MODE_PRIVATE)
        val isStrictLocked = prefs.getBoolean(CoraminFocusAccessibilityService.KEY_STRICT_MODE, true) &&
            phase == LockPhase.HARD_LOCK_57M

        val targetWhenMs = System.currentTimeMillis() + (remainingSeconds.coerceAtLeast(0) * 1000L)

        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setWhen(targetWhenMs)
            .setUsesChronometer(phase != LockPhase.OUTSIDE_STUDY_HOURS)
            .setChronometerCountDown(true)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setProgress(totalSeconds.coerceAtLeast(1), elapsed, false)
            .setContentIntent(pendingOpen)
            .addAction(
                android.R.drawable.ic_lock_idle_lock,
                "Open Study OS",
                pendingOpen
            )

        if (!isStrictLocked) {
            builder.addAction(
                android.R.drawable.ic_menu_close_clear_cancel,
                "Pause Guard",
                pendingStop
            )
        }

        return builder.build()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Coramin 57/3 Persistent Study Guard",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Tracks 57/3 study lockdown progress and keeps the focus engine active in the background."
                setShowBadge(false)
            }
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            nm?.createNotificationChannel(channel)
        }
    }

    private fun stopLockdownService() {
        tickerJob?.cancel()
        _serviceState.update { it.copy(isServiceRunning = false) }
        try {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } catch (_: Throwable) {
        }
        stopSelf()
    }

    override fun onDestroy() {
        tickerJob?.cancel()
        serviceScope.cancel()
        _serviceState.update { it.copy(isServiceRunning = false) }
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val CHANNEL_ID = "coramin_57_3_lockdown_channel"
        const val NOTIFICATION_ID = 5703
        const val ACTION_START_SERVICE = "com.example.service.START_LOCKDOWN_SERVICE"
        const val ACTION_STOP_SERVICE = "com.example.service.STOP_LOCKDOWN_SERVICE"
        const val ACTION_TRIGGER_3M_BREAK = "com.example.service.TRIGGER_3M_BREAK"
        const val ACTION_SLAM_57M_LOCK = "com.example.service.SLAM_57M_LOCK"

        private val _serviceState = MutableStateFlow(ServiceLockdownSnapshot())
        val serviceState: StateFlow<ServiceLockdownSnapshot> = _serviceState.asStateFlow()

        fun notifyAppForegroundChanged(inForeground: Boolean) {
            _serviceState.update { it.copy(isInAppForeground = inForeground) }
        }

        fun startService(context: Context) {
            _serviceState.update { it.copy(isServiceRunning = true) }
            try {
                val intent = Intent(context, LockdownForegroundService::class.java).apply {
                    action = ACTION_START_SERVICE
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
            } catch (_: Throwable) {
            }
        }

        fun stopService(context: Context) {
            _serviceState.update { it.copy(isServiceRunning = false) }
            try {
                val intent = Intent(context, LockdownForegroundService::class.java).apply {
                    action = ACTION_STOP_SERVICE
                }
                context.stopService(intent)
            } catch (_: Throwable) {
            }
        }
    }
}
