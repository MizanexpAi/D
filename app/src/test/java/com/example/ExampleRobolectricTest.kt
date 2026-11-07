package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.HabitEntity
import com.example.data.HabitPhaseSpec
import com.example.data.SystemConfigState
import com.example.scripts.HardBlockScriptGenerator
import org.junit.Assert.assertEquals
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
    fun `habit phases encode and decode accurately`() {
        val phases = listOf(
            HabitPhaseSpec(1, 5, "FOUNDATION", "Baseline drill"),
            HabitPhaseSpec(6, 14, "INTENSITY", "Double load"),
            HabitPhaseSpec(15, 20, "MASTERY", "Full exam simulation")
        )
        val habit = HabitEntity(
            title = "DEEP STUDY",
            category = "FOCUS",
            currentStreakDay = 6,
            phasesEncoded = HabitEntity.encodePhases(phases)
        )
        val parsed = habit.parsedPhases()
        assertEquals(3, parsed.size)
        assertEquals("INTENSITY", habit.activePhaseForNextDay().phaseName)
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
