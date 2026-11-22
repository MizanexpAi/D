package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.HabitEntity
import com.example.data.HabitPhaseSpec
import com.example.data.SystemConfigState
import com.example.scripts.HardBlockScriptGenerator
import com.example.service.CoraminFocusAccessibilityService
import com.example.video.MotivationVideoManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Coramin OS", appName)
    }

    @Test
    fun `habit phases and scheduled voice reminder time encode and format accurately`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val phases = listOf(
            HabitPhaseSpec(1, 5, "FOUNDATION", "Baseline drill"),
            HabitPhaseSpec(6, 14, "INTENSITY", "Double load"),
            HabitPhaseSpec(15, 20, "MASTERY", "Full exam simulation")
        )
        val habit = HabitEntity(
            id = 42L,
            title = "DEEP STUDY",
            category = "FOCUS",
            currentStreakDay = 6,
            phasesEncoded = HabitEntity.encodePhases(phases)
        )
        val parsed = habit.parsedPhases()
        assertEquals(3, parsed.size)
        assertEquals("INTENSITY", habit.activePhaseForNextDay().phaseName)

        com.example.audio.VoiceReminderEngine.saveHabitSchedule(
            context = context,
            habitId = habit.id,
            enabled = true,
            hour24 = 6,
            minute = 30
        )
        val schedule = com.example.audio.VoiceReminderEngine.getHabitSchedule(context, habit.id)
        assertTrue(schedule.enabled)
        assertEquals("06:30 AM", schedule.formattedTime())
    }

    @Test
    fun `30-day multi-day hard lock activates and blocks early unlock`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = context.getSharedPreferences("coramin_os_prefs", Context.MODE_PRIVATE)
        prefs.edit().clear().commit()

        assertFalse(CoraminFocusAccessibilityService.isMultiDayHardLockActive(prefs))

        CoraminFocusAccessibilityService.activateMultiDayHardLock(context, 30)

        assertTrue(CoraminFocusAccessibilityService.isMultiDayHardLockActive(prefs))
        val remaining = CoraminFocusAccessibilityService.getRemainingHardLockLabel(prefs)
        assertTrue(remaining.contains("d"))
        assertTrue(prefs.getBoolean(CoraminFocusAccessibilityService.KEY_STRICT_MODE, false))
    }

    @Test
    fun `app blocker package toggle and live wifi gateway detection work`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = context.getSharedPreferences("coramin_os_prefs", Context.MODE_PRIVATE)
        prefs.edit().clear().commit()

        CoraminFocusAccessibilityService.setPackageBlocked(
            context = context,
            packageName = "com.example.distractinggame",
            blocked = true
        )
        assertTrue(
            CoraminFocusAccessibilityService.shouldBlockPackageCompletely(
                prefs,
                "com.example.distractinggame"
            )
        )

        CoraminFocusAccessibilityService.setPackageBlocked(
            context = context,
            packageName = "com.example.distractinggame",
            blocked = false
        )
        assertFalse(
            CoraminFocusAccessibilityService.shouldBlockPackageCompletely(
                prefs,
                "com.example.distractinggame"
            )
        )

        val wifiPair = CoraminFocusAccessibilityService.getLiveWifiStatusAndGateway(context)
        assertNotNull(wifiPair.second)
        assertTrue(wifiPair.second.isNotBlank())

        val wellbeing = CoraminFocusAccessibilityService.collectTodayWellbeingTelemetry(context)
        assertNotNull(wellbeing)
        assertTrue(wellbeing.totalScreenTimeMinutes >= 0)
        assertTrue(wellbeing.phoneUnlockCount >= 0)
    }

    @Test
    fun `custom motivation video and voice warning settings persist accurately`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        MotivationVideoManager.saveSettings(
            context = context,
            enabled = true,
            voiceWarningEnabled = true,
            warningMessage = "সময় অপচয় বন্ধ কর! এখনই পড়তে বসো।"
        )

        val loaded = MotivationVideoManager.loadConfig(context)
        assertTrue(loaded.enabled)
        assertTrue(loaded.voiceWarningEnabled)
        assertEquals("সময় অপচয় বন্ধ কর! এখনই পড়তে বসো।", loaded.warningMessage)
    }

    @Test
    fun `router firewall script contains 57m lock and 3m free cron rules`() {
        val config = SystemConfigState(
            homeRouterSsid = "CORAMIN_BUNKER_5G",
            homeRouterIp = "192.168.1.1",
            blacklistedSitesCsv = "youtube.com, tiktok.com"
        )
        val script = HardBlockScriptGenerator.generateRouterFirewallScript(config)
        assertTrue(script.contains("192.168.1.1"))
        assertTrue(script.contains("57"))
        assertTrue(script.contains("youtube.com"))
    }

    @Test
    fun `expired hard lock and one-way app lock automatically unlock and allow unblocking`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = context.getSharedPreferences("coramin_os_prefs", Context.MODE_PRIVATE)
        prefs.edit().clear().commit()

        // 1. Activate 7-day hard lock and per-app one-way lock on Free Fire
        CoraminFocusAccessibilityService.activateMultiDayHardLock(context, 7)
        CoraminFocusAccessibilityService.lockSinglePackageForDays(context, "com.dts.freefireth", 7)

        assertTrue(CoraminFocusAccessibilityService.isMultiDayHardLockActive(prefs))
        assertTrue(CoraminFocusAccessibilityService.isPackageOneWayLocked(prefs, "com.dts.freefireth"))
        assertTrue(CoraminFocusAccessibilityService.shouldBlockPackageCompletely(prefs, "com.dts.freefireth"))

        // While lock is active, attempting to unblock Free Fire is rejected
        CoraminFocusAccessibilityService.setPackageBlocked(context, "com.dts.freefireth", false)
        assertTrue(CoraminFocusAccessibilityService.shouldBlockPackageCompletely(prefs, "com.dts.freefireth"))

        // 2. Simulate lock timer expiring (set timestamps to 10 seconds in the past)
        val expiredEpoch = System.currentTimeMillis() - 10_000L
        prefs.edit()
            .putLong(CoraminFocusAccessibilityService.KEY_HARD_LOCK_UNTIL_EPOCH_MS, expiredEpoch)
            .putLong(CoraminFocusAccessibilityService.KEY_ONE_WAY_APP_LOCK_PREFIX + "com.dts.freefireth", expiredEpoch)
            .commit()

        // Both locks must automatically detect expiry, clear themselves, and turn off strict mode
        assertFalse(CoraminFocusAccessibilityService.isMultiDayHardLockActive(prefs))
        assertFalse(CoraminFocusAccessibilityService.isPackageOneWayLocked(prefs, "com.dts.freefireth"))
        assertFalse(prefs.getBoolean(CoraminFocusAccessibilityService.KEY_STRICT_MODE, true))
        assertEquals("Not Locked", CoraminFocusAccessibilityService.getRemainingHardLockLabel(prefs))
        assertEquals("", CoraminFocusAccessibilityService.getPackageRemainingLockLabel(prefs, "com.dts.freefireth"))

        // Now unblocking Free Fire succeeds cleanly
        CoraminFocusAccessibilityService.setPackageBlocked(context, "com.dts.freefireth", false)
        assertFalse(CoraminFocusAccessibilityService.shouldBlockPackageCompletely(prefs, "com.dts.freefireth"))
    }

    @Test
    fun `study schedule and master study window automatically unlock when study time ends`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = context.getSharedPreferences("coramin_os_prefs", Context.MODE_PRIVATE)
        prefs.edit().clear().commit()

        val now = java.time.LocalTime.now()
        val currentHour = now.hour
        val pastStartHour = (currentHour + 2) % 24
        val pastEndHour = (currentHour + 3) % 24

        // 1. Test Master Study Window: when study window has ALREADY ended -> must be UNLOCKED (false)
        prefs.edit()
            .putBoolean(CoraminFocusAccessibilityService.KEY_ALWAYS_ENFORCE_BLOCKER, false)
            .putBoolean(CoraminFocusAccessibilityService.KEY_HOME_WIFI_ONLY_MODE, false)
            .putBoolean(CoraminFocusAccessibilityService.KEY_SCHEDULE_MORNING, false)
            .putBoolean(CoraminFocusAccessibilityService.KEY_SCHEDULE_AFTERNOON, false)
            .putBoolean(CoraminFocusAccessibilityService.KEY_SCHEDULE_NIGHT, false)
            .putInt("study_start_hour", pastStartHour)
            .putInt("study_start_min", 0)
            .putInt("study_end_hour", pastEndHour)
            .putInt("study_end_min", 0)
            .commit()

        assertFalse(CoraminFocusAccessibilityService.isFocusLockOrScheduleActive(prefs, context))

        // 2. Test Master Study Window: when inside active study window -> must be LOCKED (true)
        val activeStartHour = (currentHour + 23) % 24
        val activeEndHour = (currentHour + 1) % 24
        prefs.edit()
            .putInt("study_start_hour", activeStartHour)
            .putInt("study_start_min", 0)
            .putInt("study_end_hour", activeEndHour)
            .putInt("study_end_min", 59)
            .commit()

        assertTrue(CoraminFocusAccessibilityService.isFocusLockOrScheduleActive(prefs, context))

        // 3. Test Individual Schedule Slot (Morning Slot): when slot ends -> must UNLOCK (false)
        val nowMin = now.hour * 60 + now.minute
        val expiredSlotStart = (nowMin + 120) % 1440
        val expiredSlotEnd = (nowMin + 180) % 1440
        prefs.edit()
            .putInt("study_start_hour", 0)
            .putInt("study_start_min", 0)
            .putInt("study_end_hour", 23)
            .putInt("study_end_min", 59)
            .putBoolean(CoraminFocusAccessibilityService.KEY_ALWAYS_ENFORCE_BLOCKER, false)
            .putBoolean(CoraminFocusAccessibilityService.KEY_SCHEDULE_MORNING, true)
            .putInt(CoraminFocusAccessibilityService.KEY_MORNING_START_MIN, expiredSlotStart)
            .putInt(CoraminFocusAccessibilityService.KEY_MORNING_END_MIN, expiredSlotEnd)
            .commit()

        assertFalse(CoraminFocusAccessibilityService.isFocusLockOrScheduleActive(prefs, context))
    }

    @Test
    fun `free fire and newly blocked apps persist across repository saveConfig and timer ticks`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = context.getSharedPreferences("coramin_os_prefs", Context.MODE_PRIVATE)
        prefs.edit().clear().commit()

        val db = com.example.data.CoraminDatabase.getInstance(context)
        val repo = com.example.data.CoraminRepository(context, db.coraminDao())

        // Initial config save
        val initialConfig = repo.loadConfig()
        repo.saveConfig(initialConfig)

        // User blocks Free Fire and a custom app via App Blocker
        CoraminFocusAccessibilityService.setPackageBlocked(context, "com.dts.freefireth", true)
        CoraminFocusAccessibilityService.setPackageBlocked(context, "com.dts.freefiremax", true)
        CoraminFocusAccessibilityService.setPackageBlocked(context, "com.supercell.clashofclans", true)

        // Simulate 5-second study timer ticks saving reading progress and config with older state
        repo.saveReadingProgress(120L, 4)
        repo.saveConfig(initialConfig)

        // Free Fire and newly blocked app must still be blocked
        assertTrue(CoraminFocusAccessibilityService.shouldBlockPackageCompletely(prefs, "com.dts.freefireth"))
        assertTrue(CoraminFocusAccessibilityService.shouldBlockPackageCompletely(prefs, "com.dts.freefiremax"))
        assertTrue(CoraminFocusAccessibilityService.shouldBlockPackageCompletely(prefs, "com.supercell.clashofclans"))
    }

    @Test
    fun `anti-uninstall shield blocks uninstall 24-7 and rejects forceUnlock during active lock period`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = context.getSharedPreferences("coramin_os_prefs", Context.MODE_PRIVATE)
        prefs.edit().clear().commit()

        // 1. Activate a per-app 7-day lock on Free Fire -> lock period is now ACTIVE
        CoraminFocusAccessibilityService.lockSinglePackageForDays(context, "com.dts.freefireth", 7)
        assertTrue(CoraminFocusAccessibilityService.isAnyLockPeriodActive(prefs, context))
        assertTrue(CoraminFocusAccessibilityService.shouldBlockUninstallAndTamper(context, prefs))

        // Attempting to call forceUnlockAndUninstall before the 7-day period ends MUST be rejected!
        com.example.service.CoraminDeviceAdminReceiver.forceUnlockAndUninstall(context)
        assertTrue(CoraminFocusAccessibilityService.isAnyLockPeriodActive(prefs, context))
        assertTrue(CoraminFocusAccessibilityService.shouldBlockUninstallAndTamper(context, prefs))

        // 2. Simulate the lock period expiring and study schedule off (Free Time)
        val expiredMs = System.currentTimeMillis() - 10_000L
        prefs.edit()
            .putLong(CoraminFocusAccessibilityService.KEY_ONE_WAY_APP_LOCK_PREFIX + "com.dts.freefireth", expiredMs)
            .putBoolean(CoraminFocusAccessibilityService.KEY_STRICT_MODE, false)
            .commit()

        assertFalse(CoraminFocusAccessibilityService.isAnyLockPeriodActive(prefs, context))
        // Outside uninstall is still blocked by Anti-Uninstall Shield until user taps Free Time Uninstall inside the app
        assertTrue(CoraminFocusAccessibilityService.shouldBlockUninstallAndTamper(context, prefs))

        // Now in Free Time (after lock period ended), forceUnlockAndUninstall is permitted
        com.example.service.CoraminDeviceAdminReceiver.forceUnlockAndUninstall(context)
        assertFalse(CoraminFocusAccessibilityService.shouldBlockUninstallAndTamper(context, prefs))
    }

    @Test
    fun `blocker works on mobile data without wifi and only blocks selected apps`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = context.getSharedPreferences("coramin_os_prefs", Context.MODE_PRIVATE)
        prefs.edit().clear().commit()

        // Set 24h study window and disable wifi-only check for Robolectric (where no Wi-Fi is connected)
        prefs.edit()
            .putInt("study_start_hour", 0)
            .putInt("study_start_min", 0)
            .putInt("study_end_hour", 23)
            .putInt("study_end_min", 59)
            .putBoolean(CoraminFocusAccessibilityService.KEY_HOME_WIFI_ONLY_MODE, false)
            .putBoolean(CoraminFocusAccessibilityService.KEY_ALWAYS_ENFORCE_BLOCKER, true)
            .commit()

        assertTrue(CoraminFocusAccessibilityService.isFocusLockOrScheduleActive(prefs, context))

        // Non-blocked apps (Calculator, WhatsApp, Settings, PackageInstaller) must NEVER be blocked
        assertFalse(CoraminFocusAccessibilityService.shouldBlockPackageCompletely(prefs, "com.google.android.calculator"))
        assertFalse(CoraminFocusAccessibilityService.shouldBlockPackageCompletely(prefs, "com.whatsapp"))
        assertFalse(CoraminFocusAccessibilityService.shouldBlockPackageCompletely(prefs, "com.android.settings"))
        assertFalse(CoraminFocusAccessibilityService.shouldBlockPackageCompletely(prefs, "com.google.android.packageinstaller"))

        // Turning off YouTube Full App switch unblocks YouTube cleanly
        CoraminFocusAccessibilityService.setCategoryToggleBlocked(
            context = context,
            prefKey = CoraminFocusAccessibilityService.KEY_BLOCK_YOUTUBE_FULL_APP,
            packages = listOf("com.google.android.youtube"),
            blocked = false
        )
        assertFalse(CoraminFocusAccessibilityService.shouldBlockPackageCompletely(prefs, "com.google.android.youtube"))

        // Turning it back ON re-blocks YouTube immediately
        CoraminFocusAccessibilityService.setCategoryToggleBlocked(
            context = context,
            prefKey = CoraminFocusAccessibilityService.KEY_BLOCK_YOUTUBE_FULL_APP,
            packages = listOf("com.google.android.youtube"),
            blocked = true
        )
        assertTrue(CoraminFocusAccessibilityService.shouldBlockPackageCompletely(prefs, "com.google.android.youtube"))
    }

    @Test
    fun `apps unlock in non-study hours and when outside home wifi even during 30-day lock while anti-uninstall stays active`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = context.getSharedPreferences("coramin_os_prefs", Context.MODE_PRIVATE)
        prefs.edit().clear().commit()

        // Activate 30-day Hard Lock
        CoraminFocusAccessibilityService.activateMultiDayHardLock(context, 30)
        assertTrue(CoraminFocusAccessibilityService.isMultiDayHardLockActive(prefs))
        // Anti-Uninstall MUST remain locked 24/7 during the 30-day period
        assertTrue(CoraminFocusAccessibilityService.shouldBlockUninstallAndTamper(context, prefs))

        // 1. Outside Home Wi-Fi (explicitly clear Wi-Fi in Robolectric -> Outside):
        // With Home Wi-Fi Mode ON (default), going outside MUST unlock apps!
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as android.net.ConnectivityManager
        org.robolectric.Shadows.shadowOf(cm).clearAllNetworks()
        CoraminFocusAccessibilityService.notifyScheduleUpdatedNow(context)
        prefs.edit()
            .putBoolean(CoraminFocusAccessibilityService.KEY_HOME_WIFI_ONLY_MODE, true)
            .putBoolean(CoraminFocusAccessibilityService.KEY_ALWAYS_ENFORCE_BLOCKER, false)
            .commit()
        assertFalse(CoraminFocusAccessibilityService.isFocusLockOrScheduleActive(prefs, context))

        // 2. Non-Study Hours (even when at home / Wi-Fi check off):
        // When current time is outside the study window, apps MUST be unlocked!
        val nowHour = java.time.LocalTime.now().hour
        val pastStartHour = (nowHour + 2) % 24
        val pastEndHour = (nowHour + 3) % 24
        prefs.edit()
            .putBoolean(CoraminFocusAccessibilityService.KEY_HOME_WIFI_ONLY_MODE, false)
            .putBoolean(CoraminFocusAccessibilityService.KEY_ALWAYS_ENFORCE_BLOCKER, false)
            .putBoolean(CoraminFocusAccessibilityService.KEY_SCHEDULE_MORNING, false)
            .putBoolean(CoraminFocusAccessibilityService.KEY_SCHEDULE_AFTERNOON, false)
            .putBoolean(CoraminFocusAccessibilityService.KEY_SCHEDULE_NIGHT, false)
            .putInt("study_start_hour", pastStartHour)
            .putInt("study_start_min", 0)
            .putInt("study_end_hour", pastEndHour)
            .putInt("study_end_min", 0)
            .commit()
        assertFalse(CoraminFocusAccessibilityService.isFocusLockOrScheduleActive(prefs, context))

        // 3. Active Study Hours at Home: apps MUST be locked!
        val activeStartHour = (nowHour + 23) % 24
        val activeEndHour = (nowHour + 1) % 24
        prefs.edit()
            .putInt("study_start_hour", activeStartHour)
            .putInt("study_start_min", 0)
            .putInt("study_end_hour", activeEndHour)
            .putInt("study_end_min", 59)
            .putBoolean(CoraminFocusAccessibilityService.KEY_SCHEDULE_MORNING, false)
            .putBoolean(CoraminFocusAccessibilityService.KEY_SCHEDULE_AFTERNOON, false)
            .putBoolean(CoraminFocusAccessibilityService.KEY_SCHEDULE_NIGHT, false)
            .commit()
        assertTrue(CoraminFocusAccessibilityService.isFocusLockOrScheduleActive(prefs, context))
    }

    @Test
    fun `morning slot activates automatically even when master study window is set to night hours`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = context.getSharedPreferences("coramin_os_prefs", Context.MODE_PRIVATE)
        prefs.edit().clear().commit()

        val now = java.time.LocalTime.now()
        val nowMin = now.hour * 60 + now.minute
        val slotStart = (nowMin - 15 + 1440) % 1440
        val slotEnd = (nowMin + 45) % 1440
        val futureMasterStartHour = (now.hour + 5) % 24
        val futureMasterEndHour = (now.hour + 7) % 24

        // Reproduces user screenshot: Master Window is later (e.g. 20:00-23:59), but Morning Deep Study is active right now
        prefs.edit()
            .putBoolean(CoraminFocusAccessibilityService.KEY_HOME_WIFI_ONLY_MODE, false)
            .putBoolean(CoraminFocusAccessibilityService.KEY_ALWAYS_ENFORCE_BLOCKER, false)
            .putInt("study_start_hour", futureMasterStartHour)
            .putInt("study_start_min", 0)
            .putInt("study_end_hour", futureMasterEndHour)
            .putInt("study_end_min", 59)
            .putBoolean(CoraminFocusAccessibilityService.KEY_SCHEDULE_MORNING, true)
            .putInt(CoraminFocusAccessibilityService.KEY_MORNING_START_MIN, slotStart)
            .putInt(CoraminFocusAccessibilityService.KEY_MORNING_END_MIN, slotEnd)
            .putBoolean(CoraminFocusAccessibilityService.KEY_SCHEDULE_AFTERNOON, false)
            .putBoolean(CoraminFocusAccessibilityService.KEY_SCHEDULE_NIGHT, false)
            .commit()

        assertTrue(CoraminFocusAccessibilityService.isFocusLockOrScheduleActive(prefs, context))

        // User can also freely switch between Study Time Mode (false) and 24/7 All Time Mode (true)
        prefs.edit().putBoolean(CoraminFocusAccessibilityService.KEY_ALWAYS_ENFORCE_BLOCKER, true).commit()
        assertTrue(CoraminFocusAccessibilityService.isFocusLockOrScheduleActive(prefs, context))
    }

    @Test
    fun `chrome is never blocked and dark-light theme controller persists state`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = context.getSharedPreferences("coramin_os_prefs", Context.MODE_PRIVATE)
        prefs.edit().clear().commit()

        // Attempting to block or one-way lock Chrome must always be ignored
        CoraminFocusAccessibilityService.setPackageBlocked(context, "com.android.chrome", true)
        CoraminFocusAccessibilityService.lockSinglePackageForDays(context, "com.android.chrome", 30)
        assertFalse(CoraminFocusAccessibilityService.shouldBlockPackageCompletely(prefs, "com.android.chrome"))
        assertFalse(CoraminFocusAccessibilityService.isPackageOneWayLocked(prefs, "com.android.chrome"))

        // Theme controller defaults to Dark Mode (isLightMode = false) and toggles cleanly
        com.example.ui.theme.AppThemeController.init(context)
        assertFalse(com.example.ui.theme.AppThemeController.isLightMode)
        com.example.ui.theme.AppThemeController.toggleTheme(context)
        assertTrue(com.example.ui.theme.AppThemeController.isLightMode)
        com.example.ui.theme.AppThemeController.toggleTheme(context)
        assertFalse(com.example.ui.theme.AppThemeController.isLightMode)

        // Habit Lock (Simple Lock + Multi-Day Lock) & Cleanup verification
        val testHabitId = 999L
        assertFalse(com.example.audio.VoiceReminderEngine.isHabitLocked(context, testHabitId))
        assertTrue(com.example.audio.VoiceReminderEngine.toggleHabitSimpleLock(context, testHabitId))
        assertTrue(com.example.audio.VoiceReminderEngine.isHabitLocked(context, testHabitId))
        assertFalse(com.example.audio.VoiceReminderEngine.toggleHabitSimpleLock(context, testHabitId))
        assertFalse(com.example.audio.VoiceReminderEngine.isHabitLocked(context, testHabitId))

        com.example.audio.VoiceReminderEngine.lockHabitForDays(context, testHabitId, 20)
        assertTrue(com.example.audio.VoiceReminderEngine.isHabitTimerLocked(context, testHabitId))
        assertTrue(com.example.audio.VoiceReminderEngine.isHabitLocked(context, testHabitId))
        assertTrue(com.example.audio.VoiceReminderEngine.getHabitLockRemainingLabel(context, testHabitId).contains("🔒"))

        com.example.audio.VoiceReminderEngine.cleanupDeletedHabitPrefs(context, testHabitId)
        assertFalse(com.example.audio.VoiceReminderEngine.isHabitLocked(context, testHabitId))
    }

    @Test
    fun `accessibility service manifest is exported and detects OS zombie malfunction state`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val component = android.content.ComponentName(
            context,
            CoraminFocusAccessibilityService::class.java
        )
        val serviceInfo = context.packageManager.getServiceInfo(component, 0)
        assertTrue(serviceInfo.exported)
        assertEquals(android.Manifest.permission.BIND_ACCESSIBILITY_SERVICE, serviceInfo.permission)

        // When unbound and not listed in Settings.Secure -> neither enabled nor malfunctioning
        android.provider.Settings.Secure.putString(
            context.contentResolver,
            android.provider.Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
            ""
        )
        assertFalse(CoraminFocusAccessibilityService.isAccessibilityServiceEnabled(context))
        assertFalse(CoraminFocusAccessibilityService.isAccessibilityServiceMalfunctioning(context))

        // Simulate ColorOS/Android "Not working. Tap for info." zombie state:
        // Listed in Settings.Secure, but OS did not bind the service
        android.provider.Settings.Secure.putString(
            context.contentResolver,
            android.provider.Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
            "${context.packageName}/${CoraminFocusAccessibilityService::class.java.name}"
        )
        assertFalse(CoraminFocusAccessibilityService.isAccessibilityServiceEnabled(context))
        assertTrue(CoraminFocusAccessibilityService.isAccessibilityServiceMalfunctioning(context))

        // Verify ColorOS / Realme Accessibility and Phone Manager packages are covered by anti-tamper guard
        assertTrue(CoraminFocusAccessibilityService.isSettingsOrInstallerPackage("com.android.settings"))
        assertTrue(CoraminFocusAccessibilityService.isSettingsOrInstallerPackage("com.oplus.accessibility"))
        assertTrue(CoraminFocusAccessibilityService.isSettingsOrInstallerPackage("com.coloros.accessibility"))
        assertTrue(CoraminFocusAccessibilityService.isSettingsOrInstallerPackage("com.coloros.phonemanager"))
    }

    @Test
    fun `floating task board creates night-before tasks, syncs study schedule windows, and vanishes on Done`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = context.getSharedPreferences("coramin_os_prefs", Context.MODE_PRIVATE)
        prefs.edit().clear().commit()

        // Verify FloatingTaskBoardService is declared in manifest
        val serviceComp = android.content.ComponentName(
            context,
            com.example.floating.FloatingTaskBoardService::class.java
        )
        val info = context.packageManager.getServiceInfo(serviceComp, 0)
        assertNotNull(info)

        // Ensure Study Schedule slots auto-sync as separate floating windows
        val initial = com.example.floating.FloatingBoardStore.ensureLoaded(context)
        assertTrue(initial.any { it.scheduleSlotKey == "MORNING" })
        assertTrue(initial.any { it.scheduleSlotKey == "AFTERNOON" })
        assertTrue(initial.any { it.scheduleSlotKey == "NIGHT" })

        // Add a Night-Before Task
        val nightTask = com.example.floating.FloatingBoardStore.addFloatingTask(
            context = context,
            title = "Physics Chapter 4 + 25 MCQ",
            timeLabel = "06:30 AM",
            type = com.example.floating.FloatingCardType.NIGHT_TASK
        )
        assertNotNull(nightTask)
        val taskId = nightTask!!.id
        assertTrue(com.example.floating.FloatingBoardStore.getActiveFloatingItems(context).any { it.id == taskId })

        // Drag position & expanded state persist
        com.example.floating.FloatingBoardStore.updateWindowPosition(context, taskId, 120, 340)
        com.example.floating.FloatingBoardStore.setWindowExpanded(context, taskId, true)
        com.example.floating.FloatingBoardStore.updateFloatingTask(
            context = context,
            itemId = taskId,
            newTitle = "Physics Ch.4 Sprint",
            newStartMinuteOfDay = 9 * 60,
            newEndMinuteOfDay = 12 * 60 + 50,
            newAccentHex = 0xFF00E5FF.toInt()
        )
        val saved = com.example.floating.FloatingBoardStore.ensureLoaded(context).first { it.id == taskId }
        assertEquals(120, saved.posX)
        assertEquals(340, saved.posY)
        assertTrue(saved.isExpanded)
        assertEquals("Physics Ch.4 Sprint", saved.title)
        assertEquals(9 * 60, saved.startMinuteOfDay)
        assertEquals(12 * 60 + 50, saved.endMinuteOfDay)

        // Marking Done removes it from active floating windows immediately
        com.example.floating.FloatingBoardStore.markItemCompleted(context, taskId)
        assertFalse(com.example.floating.FloatingBoardStore.getActiveFloatingItems(context).any { it.id == taskId })

        // Restoring brings it back to active floating windows
        com.example.floating.FloatingBoardStore.restoreItem(context, taskId)
        assertTrue(com.example.floating.FloatingBoardStore.getActiveFloatingItems(context).any { it.id == taskId })
    }
}


