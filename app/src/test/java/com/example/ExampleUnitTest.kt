package com.example

import org.junit.Assert.*
import org.junit.Test

/**
 * Example local unit test, which will execute on the development machine (host).
 *
 * See [testing documentation](http://d.android.com/tools/testing).
 */
class ExampleUnitTest {
    @Test
    fun `minute window calculation handles daytime and overnight ranges accurately`() {
        // 10:00 AM (600) to 12:50 PM (770)
        assertTrue(com.example.service.CoraminFocusAccessibilityService.isNowInMinuteWindow(609, 600, 770))
        assertFalse(com.example.service.CoraminFocusAccessibilityService.isNowInMinuteWindow(599, 600, 770))
        assertFalse(com.example.service.CoraminFocusAccessibilityService.isNowInMinuteWindow(771, 600, 770))

        // Overnight window: 10:00 PM (1320) to 02:00 AM (120)
        assertTrue(com.example.service.CoraminFocusAccessibilityService.isNowInMinuteWindow(1380, 1320, 120))
        assertTrue(com.example.service.CoraminFocusAccessibilityService.isNowInMinuteWindow(60, 1320, 120))
        assertFalse(com.example.service.CoraminFocusAccessibilityService.isNowInMinuteWindow(600, 1320, 120))

        assertEquals(
            "10:00 AM – 12:50 PM",
            com.example.service.CoraminFocusAccessibilityService.formatMinuteWindow12h(600, 770)
        )
    }
}
