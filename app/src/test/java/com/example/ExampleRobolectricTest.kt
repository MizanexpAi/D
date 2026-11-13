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
}



