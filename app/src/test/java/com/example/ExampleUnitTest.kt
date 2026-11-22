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

    @Test
    fun `transparent floating clock ring depletes smoothly from start to deadline with urgency shifts`() {
        val session = com.example.floating.FloatingCardItem(
            id = "s1",
            title = "Morning Physics",
            startMinuteOfDay = 9 * 60,        // 09:00 AM
            endMinuteOfDay = 12 * 60 + 50     // 12:50 PM (230 mins total)
        )

        // Before 09:00 AM -> UPCOMING with full ring
        val before = com.example.floating.FloatingBoardStore.computeSessionClockSnapshot(session, 8 * 3600)
        assertEquals(com.example.floating.FloatingClockStatus.UPCOMING, before.status)
        assertEquals(1f, before.remainingFraction, 0.01f)

        // 09:50 AM -> 50m elapsed / 230m total (~78% left) -> RUNNING_CALM
        val calm = com.example.floating.FloatingBoardStore.computeSessionClockSnapshot(session, 9 * 3600 + 50 * 60)
        assertEquals(com.example.floating.FloatingClockStatus.RUNNING_CALM, calm.status)
        assertTrue(calm.remainingFraction in 0.70f..0.85f)

        // 12:00 PM -> 50m left / 230m total (~21% left) -> RUNNING_WARNING (Amber pressure)
        val warning = com.example.floating.FloatingBoardStore.computeSessionClockSnapshot(session, 12 * 3600)
        assertEquals(com.example.floating.FloatingClockStatus.RUNNING_WARNING, warning.status)
        assertTrue(warning.remainingFraction in 0.16f..0.30f)

        // 12:45 PM -> 5m left -> RUNNING_URGENT (Red deadline pressure)
        val urgent = com.example.floating.FloatingBoardStore.computeSessionClockSnapshot(session, 12 * 3600 + 45 * 60)
        assertEquals(com.example.floating.FloatingClockStatus.RUNNING_URGENT, urgent.status)
        assertEquals("05:00", urgent.compactText)

        // 13:00 PM -> Deadline passed -> OVERDUE
        val overdue = com.example.floating.FloatingBoardStore.computeSessionClockSnapshot(session, 13 * 3600)
        assertEquals(com.example.floating.FloatingClockStatus.OVERDUE, overdue.status)
        assertEquals("TIME UP", overdue.compactText)
    }

    @Test
    fun `custom quiz pacer auto-increments counter and resets countdown on every question`() {
        val cfg = com.example.floating.QuizPacerConfig(
            title = "Physics 30Q",
            totalQuestions = 30,
            secondsPerQuestion = 20
        )
        var state = com.example.floating.QuizPacerState(
            config = cfg,
            isFloatingVisible = true,
            isRunning = true,
            completedQuestions = 0,
            remainingMillis = 20_000L
        )
        assertEquals(1, state.currentQuestionNumber)
        assertEquals("20s", state.compactRingLabel())

        // Advance 17.5s -> 2.5s left (3s whole), emits URGENT_SECOND_TICK
        val (nearEnd, urgentEvent) = com.example.floating.QuizPacerStore.computeAdvanceTick(state, 17_500L)
        assertEquals(com.example.floating.QuizTickEvent.URGENT_SECOND_TICK, urgentEvent)
        assertEquals(0, nearEnd.completedQuestions)
        assertEquals(1, nearEnd.currentQuestionNumber)
        assertEquals(3, nearEnd.remainingWholeSeconds)

        // Advance remaining 2.5s -> Question 1 finishes, counter becomes 1 DONE, Q 2/30 starts fresh at 20s!
        val (afterQ1, advEvent) = com.example.floating.QuizPacerStore.computeAdvanceTick(nearEnd, 2_500L)
        assertEquals(com.example.floating.QuizTickEvent.QUESTION_ADVANCED, advEvent)
        assertEquals(1, afterQ1.completedQuestions)
        assertEquals(2, afterQ1.currentQuestionNumber)
        assertEquals(20_000L, afterQ1.remainingMillis)

        // Manual "+1 Next" jumps straight to Q 3/30 with fresh 20s countdown
        val (afterSkip, skipEvent) = com.example.floating.QuizPacerStore.computeSkipToNext(afterQ1)
        assertEquals(com.example.floating.QuizTickEvent.QUESTION_ADVANCED, skipEvent)
        assertEquals(2, afterSkip.completedQuestions)
        assertEquals(3, afterSkip.currentQuestionNumber)
        assertEquals(20_000L, afterSkip.remainingMillis)

        // Final question completion (29 -> 30) marks entire quiz complete!
        val lastQState = afterSkip.copy(completedQuestions = 29, remainingMillis = 1_000L)
        val (finished, doneEvent) = com.example.floating.QuizPacerStore.computeAdvanceTick(lastQState, 1_000L)
        assertEquals(com.example.floating.QuizTickEvent.QUIZ_ALL_COMPLETED, doneEvent)
        assertTrue(finished.isFinished)
        assertFalse(finished.isRunning)
        assertEquals(30, finished.completedQuestions)
        assertEquals("DONE", finished.compactRingLabel())
    }

    @Test
    fun `free time 3-57 guard allows youtube classes freely while locking shorts and social apps after 3m`() {
        val baseNow = 1_700_000_000_000L
        val cfg = com.example.service.Doomscroll357Config(
            enabled = true,
            wifiOnly = true,
            youtubeSmartClassMode = true,
            allowanceMinutes = 3, // 180s
            cooldownMinutes = 57
        )
        var snap = com.example.service.Doomscroll357Snapshot(config = cfg)

        // 1. Watching normal YouTube Class video (not Shorts) -> 0s burned, never locked!
        val ytClass = com.example.service.Doomscroll357Engine.evaluateStep(
            current = snap,
            foregroundPackage = "com.google.android.youtube",
            isYoutubeShortsVisible = false,
            isOnlineConditionMet = true,
            deltaSeconds = 10,
            nowMs = baseNow
        )
        assertEquals(com.example.service.Doomscroll357Action.NONE, ytClass.action)
        assertEquals(0, ytClass.snapshot.usedAllowanceSeconds)

        // 2. Watching Facebook + YouTube Shorts burns 3m budget -> warns at 1m left (120s used)
        snap = ytClass.snapshot
        var t = baseNow
        var sawOneMinWarn = false
        var sawFifteenSecWarn = false
        var slamResult: com.example.service.DoomscrollTickResult? = null

        for (step in 1..40) {
            t += 5_000L
            val pkg = if (step % 2 == 0) "com.facebook.katana" else "com.google.android.youtube"
            val isShorts = pkg == "com.google.android.youtube"
            val res = com.example.service.Doomscroll357Engine.evaluateStep(
                current = snap,
                foregroundPackage = pkg,
                isYoutubeShortsVisible = isShorts,
                isOnlineConditionMet = true,
                deltaSeconds = 5,
                nowMs = t
            )
            snap = res.snapshot
            if (res.action == com.example.service.Doomscroll357Action.WARN_ONE_MINUTE_LEFT) sawOneMinWarn = true
            if (res.action == com.example.service.Doomscroll357Action.WARN_FIFTEEN_SECONDS_LEFT) sawFifteenSecWarn = true
            if (res.action == com.example.service.Doomscroll357Action.SLAM_COOLDOWN_NOW) {
                slamResult = res
                break
            }
        }
        assertTrue(sawOneMinWarn)
        assertTrue(sawFifteenSecWarn)
        assertNotNull(slamResult)
        assertEquals(com.example.service.Doomscroll357Phase.COOLDOWN_LOCKED, snap.phase)
        assertTrue(snap.isInCooldown(t))

        // 3. During 57m Cooldown: YouTube Class is STILL allowed freely!
        val classDuringCooldown = com.example.service.Doomscroll357Engine.evaluateStep(
            current = snap,
            foregroundPackage = "com.google.android.youtube",
            isYoutubeShortsVisible = false,
            isOnlineConditionMet = true,
            deltaSeconds = 5,
            nowMs = t + 60_000L
        )
        assertEquals(com.example.service.Doomscroll357Action.NONE, classDuringCooldown.action)

        // 4. During 57m Cooldown: YouTube Shorts is kicked out (Shorts-only target)!
        val shortsDuringCooldown = com.example.service.Doomscroll357Engine.evaluateStep(
            current = snap,
            foregroundPackage = "com.google.android.youtube",
            isYoutubeShortsVisible = true,
            isOnlineConditionMet = true,
            deltaSeconds = 0,
            nowMs = t + 60_000L
        )
        assertEquals(com.example.service.Doomscroll357Action.ENFORCE_ACTIVE_COOLDOWN, shortsDuringCooldown.action)
        assertTrue(shortsDuringCooldown.isYoutubeShortsOnlyTarget)

        // 5. During 57m Cooldown: Messenger/Chat is immediately blocked (full-app target)!
        val chatDuringCooldown = com.example.service.Doomscroll357Engine.evaluateStep(
            current = snap,
            foregroundPackage = "com.facebook.orca",
            isYoutubeShortsVisible = false,
            isOnlineConditionMet = true,
            deltaSeconds = 0,
            nowMs = t + 60_000L
        )
        assertEquals(com.example.service.Doomscroll357Action.ENFORCE_ACTIVE_COOLDOWN, chatDuringCooldown.action)
        assertFalse(chatDuringCooldown.isYoutubeShortsOnlyTarget)

        // 6. After 57 minutes pass -> cooldown expires automatically & fresh 3m allowance returns!
        val after57m = com.example.service.Doomscroll357Engine.evaluateStep(
            current = snap,
            foregroundPackage = "com.facebook.katana",
            isYoutubeShortsVisible = false,
            isOnlineConditionMet = true,
            deltaSeconds = 1,
            nowMs = t + (57L * 60_000L) + 1_000L
        )
        assertEquals(com.example.service.Doomscroll357Phase.ALLOWANCE_COUNTING, after57m.snapshot.phase)
        assertEquals(1, after57m.snapshot.usedAllowanceSeconds)
        assertFalse(after57m.snapshot.isInCooldown(t + (57L * 60_000L) + 1_000L))
    }
}
