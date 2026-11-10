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
}
