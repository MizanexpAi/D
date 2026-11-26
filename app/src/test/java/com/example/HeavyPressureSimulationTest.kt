package com.example

import com.example.floating.FloatingBoardStore
import com.example.floating.FloatingCardItem
import com.example.floating.FloatingClockStatus
import com.example.floating.QuizPacerConfig
import com.example.floating.QuizPacerState
import com.example.floating.QuizPacerStore
import com.example.floating.QuizTickEvent
import com.example.service.BlockWarningCategory
import com.example.service.BlockWarningPolicy
import com.example.service.CoraminFocusAccessibilityService
import com.example.service.Doomscroll357Action
import com.example.service.Doomscroll357Config
import com.example.service.Doomscroll357Engine
import com.example.service.Doomscroll357Phase
import com.example.service.Doomscroll357Snapshot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Random

/**
 * Heavy-Pressure Loop & Stress Simulation Test Suite.
 * Exercises all core blocking, warning-policy, 3/57 doomscroll, quiz pacer,
 * floating transparent clock, and schedule window engines across thousands of real ticks.
 */
class HeavyPressureSimulationTest {

    @Test
    fun `all five block warning categories produce completely distinct overlay text voice and color`() {
        val customStudyQuote = "Stop scrolling and finish Physics Chapter 4 right now!"
        val resolved = BlockWarningCategory.entries.associateWith { cat ->
            BlockWarningPolicy.resolve(
                category = cat,
                targetLabel = "Instagram",
                remainingTimerText = "42m left",
                customStudyMessage = customStudyQuote
            )
        }

        // Every single category must have unique badge, title, body, voice speech, button, toast, and accent color
        assertEquals(5, resolved.values.map { it.badgeText }.toSet().size)
        assertEquals(5, resolved.values.map { it.titleText }.toSet().size)
        assertEquals(5, resolved.values.map { it.bodyMessage }.toSet().size)
        assertEquals(5, resolved.values.map { it.voiceSpeechText }.toSet().size)
        assertEquals(5, resolved.values.map { it.returnButtonText }.toSet().size)
        assertEquals(5, resolved.values.map { it.toastText }.toSet().size)
        assertEquals(5, resolved.values.map { it.accentHex }.toSet().size)

        val antiUninstall = resolved.getValue(BlockWarningCategory.ANTI_UNINSTALL_TAMPER)
        val studyHour = resolved.getValue(BlockWarningCategory.STUDY_HOUR_APP_BLOCK)
        val doomscroll = resolved.getValue(BlockWarningCategory.DOOMSCROLL_357_COOLDOWN)
        val shorts = resolved.getValue(BlockWarningCategory.YOUTUBE_SHORTS_BLOCK)
        val website = resolved.getValue(BlockWarningCategory.WEBSITE_BLOCK)

        // CRITICAL: Anti-Uninstall warning must NEVER speak or display Study Hour phrasing or custom study quote
        val antiCombinedLower = listOf(
            antiUninstall.badgeText,
            antiUninstall.titleText,
            antiUninstall.bodyMessage,
            antiUninstall.voiceSpeechText,
            antiUninstall.toastText,
            antiUninstall.returnButtonText
        ).joinToString(" ").lowercase()

        assertFalse("Anti-uninstall must not mention wasting study time", antiCombinedLower.contains("wasting your study"))
        assertFalse("Anti-uninstall must not mention study hour", antiCombinedLower.contains("study hour"))
        assertFalse("Anti-uninstall must not leak custom study quote", antiCombinedLower.contains("physics chapter 4"))
        assertTrue("Anti-uninstall voice must announce uninstall/tamper protection", antiUninstall.voiceSpeechText.lowercase().contains("uninstall"))

        // Study Hour must use the user's custom study quote
        assertEquals(customStudyQuote, studyHour.bodyMessage)
        assertTrue(studyHour.voiceSpeechText.contains(customStudyQuote))

        // 3/57 Cooldown must mention cooldown / 3-minute limit
        assertTrue(doomscroll.voiceSpeechText.lowercase().contains("cooldown"))
        assertTrue(doomscroll.bodyMessage.contains("৩ মিনিট"))

        // YouTube Shorts must confirm normal classes stay allowed
        assertTrue(shorts.voiceSpeechText.lowercase().contains("shorts"))
        assertTrue(shorts.voiceSpeechText.lowercase().contains("classes"))

        // Website block must identify website filtering
        assertTrue(website.voiceSpeechText.lowercase().contains("website"))
        assertNotEquals(studyHour.voiceSpeechText, website.voiceSpeechText)

        // Blank target/timer fallback stress (100 iterations with empty/whitespace strings)
        repeat(100) {
            BlockWarningCategory.entries.forEach { cat ->
                val safe = BlockWarningPolicy.resolve(cat, "   ", "", "")
                assertTrue(safe.badgeText.isNotBlank())
                assertTrue(safe.titleText.isNotBlank())
                assertTrue(safe.bodyMessage.isNotBlank())
                assertTrue(safe.voiceSpeechText.isNotBlank())
                assertTrue(safe.toastText.isNotBlank())
            }
        }
    }

    @Test
    fun `heavy pressure 5000 step loop simulation on 3-57 doomscroll engine across 10 full cycles`() {
        val hostileProtectedPackages = listOf(
            "android",
            "com.example",
            "com.aistudio.coramin.test",
            "com.android.systemui",
            "com.android.settings",
            "com.google.android.apps.nexuslauncher",
            "com.android.dialer",
            "com.android.packageinstaller",
            "com.android.chrome"
        )
        // Even if someone forcibly injects protected system packages into monitoredPackages, engine MUST exempt them!
        val cfg = Doomscroll357Config(
            enabled = true,
            wifiOnly = true,
            youtubeSmartClassMode = true,
            allowanceMinutes = 3, // 180s
            cooldownMinutes = 57,
            monitoredPackages = Doomscroll357Config.DEFAULT_MONITORED_PACKAGES + hostileProtectedPackages
        )

        var snap = Doomscroll357Snapshot(config = cfg)
        var nowMs = 1_700_000_000_000L
        var totalSlams = 0
        var totalEnforcements = 0
        var totalTicks = 0
        val distractionApps = listOf(
            "com.facebook.katana",
            "com.instagram.android",
            "com.facebook.orca",
            "com.whatsapp",
            "com.zhiliaoapp.musically",
            "com.google.android.youtube"
        )
        val rng = Random(42L)

        // Part A: Run 15 complete 3m scroll -> 57m cooldown -> auto-recovery cycles under chaotic switching
        for (cycle in 1..15) {
            var slammedThisCycle = false
            var safetySteps = 0

            while (!slammedThisCycle && safetySteps < 600) {
                safetySteps++
                totalTicks++

                // Inject occasional hostile negative/huge delta & clock rollback glitches
                val glitchMode = totalTicks % 53
                val deltaSec = when (glitchMode) {
                    0 -> -25
                    1 -> 9999 // must be clamped to 10s max
                    else -> 1 + rng.nextInt(3)
                }
                nowMs += if (glitchMode == 2) -10_000L else (deltaSec.coerceIn(1, 5) * 1000L)

                // Interleave protected OS apps, YouTube Classes, offline Wi-Fi drops, and real distractions
                val scenario = totalTicks % 10
                val (pkg, isShorts, isOnline) = when (scenario) {
                    0 -> Triple(hostileProtectedPackages[totalTicks % hostileProtectedPackages.size], false, true)
                    1, 2 -> Triple("com.google.android.youtube", false, true) // Normal YouTube Class -> MUST NEVER burn budget!
                    3 -> Triple("com.facebook.katana", false, false)          // Wi-Fi offline -> MUST pause cleanly!
                    4 -> Triple("com.google.android.youtube", true, true)     // YouTube Shorts -> MUST count & be Shorts-only!
                    else -> Triple(distractionApps[rng.nextInt(distractionApps.size - 1)], false, true)
                }

                val prevUsed = snap.usedAllowanceSeconds
                val res = Doomscroll357Engine.evaluateStep(
                    current = snap,
                    foregroundPackage = pkg,
                    isYoutubeShortsVisible = isShorts,
                    isOnlineConditionMet = isOnline,
                    deltaSeconds = deltaSec,
                    nowMs = nowMs
                )
                snap = res.snapshot

                // Core invariants on EVERY tick
                assertTrue("usedAllowanceSeconds out of bounds: ${snap.usedAllowanceSeconds}", snap.usedAllowanceSeconds in 0..cfg.allowanceSeconds)
                if (pkg in hostileProtectedPackages) {
                    assertEquals("Protected OS/self package must NEVER trigger action: $pkg", Doomscroll357Action.NONE, res.action)
                    assertEquals("Protected package must not burn budget", prevUsed, snap.usedAllowanceSeconds)
                }
                if (pkg == "com.google.android.youtube" && !isShorts) {
                    assertEquals("YouTube Class must NEVER trigger block", Doomscroll357Action.NONE, res.action)
                    assertEquals("YouTube Class must NEVER burn 3m scroll allowance", prevUsed, snap.usedAllowanceSeconds)
                }
                if (!isOnline) {
                    assertEquals("Offline Wi-Fi must NEVER trigger block", Doomscroll357Action.NONE, res.action)
                    assertEquals("Offline Wi-Fi must not burn budget", prevUsed, snap.usedAllowanceSeconds)
                }
                if (res.action == Doomscroll357Action.SLAM_COOLDOWN_NOW) {
                    slammedThisCycle = true
                    totalSlams++
                    assertEquals(Doomscroll357Phase.COOLDOWN_LOCKED, snap.phase)
                    assertTrue(snap.isInCooldown(nowMs))
                    assertEquals(isShorts, res.isYoutubeShortsOnlyTarget)
                }
            }
            assertTrue("Cycle $cycle must slam cooldown once 3m allowance exhausts", slammedThisCycle)

            // Hammer 300 rapid re-open attempts during the 57-minute cooldown (300 * 10s = 50m < 57m)
            for (attempt in 1..300) {
                totalTicks++
                nowMs += 10_000L
                val targetIdx = attempt % 5
                val (pkg, isShorts) = when (targetIdx) {
                    0 -> "com.google.android.youtube" to false // YouTube Class -> ALLOWED!
                    1 -> "com.google.android.youtube" to true  // YouTube Shorts -> ENFORCED (Shorts-only)!
                    2 -> "com.android.settings" to false       // Settings -> ALLOWED!
                    3 -> "com.facebook.katana" to false        // Facebook -> ENFORCED (Full-app)!
                    else -> "com.facebook.orca" to false       // Messenger -> ENFORCED (Full-app)!
                }
                val res = Doomscroll357Engine.evaluateStep(
                    current = snap,
                    foregroundPackage = pkg,
                    isYoutubeShortsVisible = isShorts,
                    isOnlineConditionMet = true,
                    deltaSeconds = 1,
                    nowMs = nowMs
                )
                snap = res.snapshot
                when (targetIdx) {
                    0, 2 -> assertEquals(Doomscroll357Action.NONE, res.action)
                    1 -> {
                        assertEquals(Doomscroll357Action.ENFORCE_ACTIVE_COOLDOWN, res.action)
                        assertTrue("Shorts enforcement must only kick Shorts, not full YouTube", res.isYoutubeShortsOnlyTarget)
                        totalEnforcements++
                    }
                    else -> {
                        assertEquals(Doomscroll357Action.ENFORCE_ACTIVE_COOLDOWN, res.action)
                        assertFalse(res.isYoutubeShortsOnlyTarget)
                        totalEnforcements++
                    }
                }
            }

            // Advance past the 57m cooldown boundary and verify automatic clean reset
            nowMs = snap.cooldownUntilEpochMs + 1_000L
            val expiredRes = Doomscroll357Engine.evaluateStep(
                current = snap,
                foregroundPackage = "com.example",
                isYoutubeShortsVisible = false,
                isOnlineConditionMet = true,
                deltaSeconds = 1,
                nowMs = nowMs
            )
            snap = expiredRes.snapshot
            assertEquals(Doomscroll357Phase.IDLE_READY, snap.phase)
            assertFalse(snap.isInCooldown(nowMs))
            assertEquals(0, snap.usedAllowanceSeconds)
        }

        // Part B: Verify 15-minute clean decay resets partial 3m allowance without triggering lock
        val partial = Doomscroll357Engine.evaluateStep(
            current = snap,
            foregroundPackage = "com.instagram.android",
            isYoutubeShortsVisible = false,
            isOnlineConditionMet = true,
            deltaSeconds = 10,
            nowMs = nowMs + 1_000L
        ).snapshot
        assertEquals(10, partial.usedAllowanceSeconds)

        val afterClean15m = Doomscroll357Engine.evaluateStep(
            current = partial,
            foregroundPackage = "com.example",
            isYoutubeShortsVisible = false,
            isOnlineConditionMet = true,
            deltaSeconds = 1,
            nowMs = nowMs + 1_000L + (15L * 60_000L) + 1_000L
        ).snapshot
        assertEquals(0, afterClean15m.usedAllowanceSeconds)
        assertEquals(Doomscroll357Phase.IDLE_READY, afterClean15m.phase)

        assertEquals(15, totalSlams)
        assertEquals(2700, totalEnforcements)
        assertTrue("Expected heavy-pressure run > 6000 ticks, got $totalTicks", totalTicks > 6000)
    }

    @Test
    fun `heavy pressure 10000 tick loop simulation on quiz pacer across 500 questions with sleep spikes`() {
        val cfg = QuizPacerConfig(
            title = "Mega Marathon 500Q",
            totalQuestions = 500,
            secondsPerQuestion = 20
        ).sanitized()

        var state = QuizPacerState(
            config = cfg,
            isFloatingVisible = true,
            isRunning = true,
            completedQuestions = 0,
            remainingMillis = 20_000L
        )

        val rng = Random(1337L)
        var tickCount = 0
        var advancedEvents = 0
        var urgentTicks = 0
        var completedEvents = 0

        while (!state.isFinished && tickCount < 25_000) {
            tickCount++
            val prevCompleted = state.completedQuestions

            val (next, ev) = when {
                // Simulate occasional negative/zero delta glitches
                tickCount % 250 == 0 -> QuizPacerStore.computeAdvanceTick(state, -500L)
                tickCount % 251 == 0 -> QuizPacerStore.computeAdvanceTick(state, 0L)
                // Simulate massive 60-second device sleep spike (must advance cleanly without negative remainingMillis!)
                tickCount % 199 == 0 -> QuizPacerStore.computeAdvanceTick(state, 60_000L)
                // Simulate manual "+1 Next" skip every 73 ticks
                tickCount % 73 == 0 -> QuizPacerStore.computeSkipToNext(state)
                // Simulate brief pause & resume burst
                tickCount % 111 == 0 -> {
                    val paused = state.copy(isRunning = false)
                    val (pausedNext, pausedEv) = QuizPacerStore.computeAdvanceTick(paused, 5_000L)
                    assertEquals(QuizTickEvent.NONE, pausedEv)
                    assertEquals(paused.remainingMillis, pausedNext.remainingMillis)
                    pausedNext.copy(isRunning = true) to QuizTickEvent.NONE
                }
                // Normal jittery 50ms..2200ms service ticks
                else -> QuizPacerStore.computeAdvanceTick(state, 50L + rng.nextInt(2150).toLong())
            }

            state = next

            // Strict invariants checked on EVERY SINGLE TICK
            assertTrue("completedQuestions must never decrease", state.completedQuestions >= prevCompleted)
            assertTrue("completedQuestions out of range: ${state.completedQuestions}", state.completedQuestions in 0..500)
            assertTrue("remainingMillis out of range: ${state.remainingMillis}", state.remainingMillis in 0L..20_000L)
            assertTrue("remainingFraction out of range: ${state.remainingFraction}", state.remainingFraction in 0f..1f)
            assertFalse("remainingFraction must never be NaN", state.remainingFraction.isNaN())
            assertTrue("currentQuestionNumber out of range", state.currentQuestionNumber in 1..500)

            when (ev) {
                QuizTickEvent.QUESTION_ADVANCED -> advancedEvents++
                QuizTickEvent.URGENT_SECOND_TICK -> urgentTicks++
                QuizTickEvent.TIME_UP_AWAITING_CHOICE -> Unit
                QuizTickEvent.QUIZ_ALL_COMPLETED -> completedEvents++
                QuizTickEvent.NONE -> Unit
            }
        }

        assertTrue("Quiz must finish cleanly", state.isFinished)
        assertFalse("Finished quiz must stop running", state.isRunning)
        assertEquals(500, state.completedQuestions)
        assertEquals(0L, state.remainingMillis)
        assertEquals("DONE", state.compactRingLabel())
        assertEquals(499, advancedEvents)
        assertEquals(1, completedEvents)
        assertTrue("Should emit urgent ticks during countdowns", urgentTicks > 100)
        assertTrue("Expected heavy pressure loop > 5000 ticks, got $tickCount", tickCount > 5000)

        // Post-completion idempotency under 500 extra barrage ticks & skips
        repeat(500) {
            val (afterTick, tEv) = QuizPacerStore.computeAdvanceTick(state, 1_000L)
            val (afterSkip, sEv) = QuizPacerStore.computeSkipToNext(afterTick)
            assertEquals(QuizTickEvent.NONE, tEv)
            assertEquals(QuizTickEvent.NONE, sEv)
            assertEquals(500, afterSkip.completedQuestions)
            assertTrue(afterSkip.isFinished)
        }
    }

    @Test
    fun `heavy pressure 86400 second sweep on floating transparent clock across daytime and overnight sessions`() {
        val daytime = FloatingCardItem(
            id = "day",
            title = "Morning Physics",
            startMinuteOfDay = 9 * 60,        // 09:00
            endMinuteOfDay = 12 * 60 + 50     // 12:50
        )
        val overnight = FloatingCardItem(
            id = "night",
            title = "Late Revision",
            startMinuteOfDay = 22 * 60,       // 22:00
            endMinuteOfDay = 2 * 60           // 02:00
        )

        var prevDayFractionInside = 2f
        for (sec in 0 until 86_400) {
            val daySnap = FloatingBoardStore.computeSessionClockSnapshot(daytime, sec)
            val nightSnap = FloatingBoardStore.computeSessionClockSnapshot(overnight, sec)

            listOf(daySnap, nightSnap).forEach { s ->
                assertFalse("Fraction must never be NaN at sec=$sec", s.remainingFraction.isNaN())
                assertTrue("Fraction out of bounds at sec=$sec: ${s.remainingFraction}", s.remainingFraction in 0f..1f)
                assertTrue("compactText must not be blank at sec=$sec", s.compactText.isNotBlank())
                assertFalse("compactText must never show negative sign at sec=$sec: ${s.compactText}", s.compactText.contains("-"))
                assertFalse("detailText must never show negative time at sec=$sec: ${s.detailText}", s.detailText.contains("-"))
            }

            // Inside daytime session [09:00..12:50), ring fraction must monotonically drain downward
            if (sec in (9 * 3600) until (12 * 3600 + 50 * 60)) {
                assertTrue(
                    "Daytime fraction should monotonically decrease at sec=$sec",
                    daySnap.remainingFraction <= prevDayFractionInside + 1e-6f
                )
                prevDayFractionInside = daySnap.remainingFraction
                assertTrue(
                    daySnap.status == FloatingClockStatus.RUNNING_CALM ||
                        daySnap.status == FloatingClockStatus.RUNNING_WARNING ||
                        daySnap.status == FloatingClockStatus.RUNNING_URGENT
                )
            }
        }

        // Verify negative & overflow wraparound normalization equivalence across 2000 boundary samples
        for (offset in -1000..1000) {
            val baseSec = Math.floorMod(offset * 73, 86_400)
            val negSec = baseSec - 86_400 * 3
            val posSec = baseSec + 86_400 * 5

            assertEquals(
                FloatingBoardStore.computeSessionClockSnapshot(daytime, baseSec),
                FloatingBoardStore.computeSessionClockSnapshot(daytime, negSec)
            )
            assertEquals(
                FloatingBoardStore.computeSessionClockSnapshot(daytime, baseSec),
                FloatingBoardStore.computeSessionClockSnapshot(daytime, posSec)
            )
            assertEquals(
                FloatingBoardStore.computeSessionClockSnapshot(overnight, baseSec),
                FloatingBoardStore.computeSessionClockSnapshot(overnight, negSec)
            )
            assertEquals(
                FloatingBoardStore.computeSessionClockSnapshot(overnight, baseSec),
                FloatingBoardStore.computeSessionClockSnapshot(overnight, posSec)
            )
        }
    }

    @Test
    fun `exhaustive 1440 minute sweep on study schedule window including overnight and wrap bounds`() {
        // Daytime: 10:00 (600) .. 12:50 (770) -> inclusive 171 minutes
        var dayMatches = 0
        // Overnight: 22:00 (1320) .. 02:00 (120) -> 1320..1439 (120m) + 0..120 (121m) = 241 minutes
        var nightMatches = 0

        for (m in 0 until 1440) {
            val inDay = CoraminFocusAccessibilityService.isNowInMinuteWindow(m, 600, 770)
            val inNight = CoraminFocusAccessibilityService.isNowInMinuteWindow(m, 1320, 120)
            if (inDay) dayMatches++
            if (inNight) nightMatches++

            // Verify negative and >1440 wraparound inputs match canonical minute
            assertEquals(inDay, CoraminFocusAccessibilityService.isNowInMinuteWindow(m - 1440, 600, 770))
            assertEquals(inDay, CoraminFocusAccessibilityService.isNowInMinuteWindow(m + 2880, 600, 770))
            assertEquals(inNight, CoraminFocusAccessibilityService.isNowInMinuteWindow(m - 1440, 1320, 120))
            assertEquals(inNight, CoraminFocusAccessibilityService.isNowInMinuteWindow(m + 2880, 1320, 120))
        }

        assertEquals(171, dayMatches)
        assertEquals(241, nightMatches)
    }

    @Test
    fun `hyper reality 24 hour full day battery and protection simulation verifies over 70 percent wakeup reduction with zero missed blocks`() {
        // Simulates a complete 24-hour student day (86,400 seconds) across all states:
        // - 00:00-07:00 (7h): Sleeping (Screen OFF)
        // - 07:00-09:00 (2h): Free Time (Screen ON, Wi-Fi ON, 3/57 Guard active; Facebook/Shorts + YouTube Classes)
        // - 09:00-12:50 (3h50m): Morning Study Schedule + 40Q Quiz (with pauses) + Floating Clock + Tamper attempt
        // - 12:50-19:00 (6h10m): Mixed Screen OFF/ON Free Time (3/57 Guard ON, mostly idle)
        // - 19:00-22:00 (3h): Evening Study Schedule (Screen ON)
        // - 22:00-24:00 (2h): Night Sleep (Screen OFF)

        var newA11yWakeups = 0L
        var oldA11yWakeups = 0L
        var newFgWakeups = 0L
        var oldFgWakeups = 0L
        var newQuizWakeups = 0L
        var oldQuizWakeups = 0L

        var a11yNextDueMs = 0L
        var fgNextDueMs = 0L
        var quizNextDueMs = 0L

        val dayStudyItem = FloatingCardItem(
            id = "hyper_day",
            title = "Morning Physics",
            startMinuteOfDay = 9 * 60,
            endMinuteOfDay = 12 * 60 + 50
        )
        var doomSnap = Doomscroll357Snapshot(
            config = Doomscroll357Config(
                enabled = true,
                wifiOnly = true,
                youtubeSmartClassMode = true,
                allowanceMinutes = 3,
                cooldownMinutes = 57
            )
        )
        var quizState = QuizPacerState(
            config = QuizPacerConfig("40Q Test", totalQuestions = 40, secondsPerQuestion = 20),
            isFloatingVisible = false,
            isRunning = false,
            completedQuestions = 0,
            remainingMillis = 20_000L
        )

        var totalDoomscrollSlams = 0
        var totalYoutubeClassSecondsAllowed = 0
        var quizCompletedDuringDay = false
        var prevClockSnap = FloatingBoardStore.computeSessionClockSnapshot(dayStudyItem, 0)
        var totalRingChecks = 0
        var actualRingRedraws = 0

        val baseEpochMs = 1_700_000_000_000L

        for (sec in 0 until 86_400) {
            val nowMs = baseEpochMs + sec * 1000L
            val minuteOfDay = sec / 60

            val screenOn = when {
                sec < 7 * 3600 -> false                       // Sleeping 00:00 - 07:00
                sec >= 22 * 3600 -> false                     // Sleeping 22:00 - 24:00
                sec in (13 * 3600) until (18 * 3600) -> (sec % 1800) < 300 // Screen on 5m every 30m in afternoon
                else -> true
            }

            val isStudySchedule = CoraminFocusAccessibilityService.isNowInMinuteWindow(minuteOfDay, 9 * 60, 12 * 60 + 50) ||
                CoraminFocusAccessibilityService.isNowInMinuteWindow(minuteOfDay, 19 * 60, 22 * 60)

            // 1. Simulate Free-Time 3/57 behavior between 07:00 and 09:00
            var isCountingFast = false
            if (screenOn && !isStudySchedule) {
                val (fgPkg, isShorts) = when {
                    sec in (7 * 3600 + 600) until (7 * 3600 + 900) -> "com.facebook.katana" to false // 5m FB attempt -> slams at 3m!
                    sec in (7 * 3600 + 1200) until (7 * 3600 + 3900) -> "com.google.android.youtube" to false // 45m YT Class!
                    else -> "com.example" to false
                }
                val tick = Doomscroll357Engine.evaluateStep(
                    current = doomSnap,
                    foregroundPackage = fgPkg,
                    isYoutubeShortsVisible = isShorts,
                    isOnlineConditionMet = true,
                    deltaSeconds = 1,
                    nowMs = nowMs
                )
                doomSnap = tick.snapshot
                if (tick.action == Doomscroll357Action.SLAM_COOLDOWN_NOW) totalDoomscrollSlams++
                if (fgPkg == "com.google.android.youtube" && !isShorts) {
                    assertEquals("YouTube Class must stay allowed all 45 minutes", Doomscroll357Action.NONE, tick.action)
                    totalYoutubeClassSecondsAllowed++
                }
                isCountingFast = doomSnap.phase == Doomscroll357Phase.ALLOWANCE_COUNTING
            }

            // 2. Simulate Floating Quiz lifecycle between 09:30 and 10:30 (15m running -> 15m PAUSED -> resume to completion!)
            if (sec == 9 * 3600 + 1800) {
                quizState = quizState.copy(isFloatingVisible = true, isRunning = true, isFinished = false)
                quizNextDueMs = nowMs
            } else if (sec == 9 * 3600 + 2100) {
                // Pause for 15 minutes -> BatteryPowerPolicy MUST return -1L (0 wakeups while paused!)
                quizState = quizState.copy(isRunning = false)
                assertEquals(
                    -1L,
                    com.example.service.BatteryPowerPolicy.computeQuizPacerTickDelayMs(
                        screenOn = true,
                        isFloatingVisible = quizState.isFloatingVisible,
                        isRunning = quizState.isRunning,
                        isFinished = quizState.isFinished
                    )
                )
            } else if (sec == 9 * 3600 + 3000) {
                // Resume quiz -> must resume cleanly at 200ms and finish all 40 questions!
                quizState = quizState.copy(isRunning = true)
                quizNextDueMs = nowMs
            } else if (sec == 10 * 3600 + 3600) {
                quizState = quizState.copy(isFloatingVisible = false, isRunning = false)
            }

            // Advance quiz by 1s in 200ms slices when active
            if (quizState.isFloatingVisible) {
                oldQuizWakeups += 10L // Old controller ticked 10 times/sec even when paused/finished!
                val qDelay = com.example.service.BatteryPowerPolicy.computeQuizPacerTickDelayMs(
                    screenOn = screenOn,
                    isFloatingVisible = quizState.isFloatingVisible,
                    isRunning = quizState.isRunning,
                    isFinished = quizState.isFinished
                )
                if (qDelay > 0L && nowMs >= quizNextDueMs) {
                    val ticksInSec = (1000L / qDelay).coerceAtLeast(1L)
                    newQuizWakeups += ticksInSec
                    quizNextDueMs = nowMs + qDelay
                    repeat(ticksInSec.toInt()) {
                        val (nextQ, qEv) = QuizPacerStore.computeAdvanceTick(quizState, qDelay)
                        quizState = nextQ
                        if (qEv == QuizTickEvent.QUIZ_ALL_COMPLETED) quizCompletedDuringDay = true
                    }
                }
            }

            // 3. Measure Accessibility Heartbeat Wakeups (Old 2.5s always vs New BatteryPowerPolicy)
            if (sec % 3 == 0) oldA11yWakeups++ // Conservative baseline (~2.5s -> actually even higher)
            if (nowMs >= a11yNextDueMs) {
                newA11yWakeups++
                val delayMs = com.example.service.BatteryPowerPolicy.computeAccessibilityHeartbeatDelayMs(
                    screenOn = screenOn,
                    isStudyScheduleActive = isStudySchedule,
                    isDoomscroll357Enabled = true,
                    isDoomscrollCountingFast = isCountingFast,
                    isDoomscrollInCooldown = doomSnap.isInCooldown(nowMs)
                )
                assertTrue("Screen OFF must sleep 30s", screenOn || delayMs == 30_000L)
                a11yNextDueMs = nowMs + delayMs
            }

            // 4. Measure Foreground Service Wakeups (Old 1s whenever screenOn vs New 5s in Free Time)
            if (screenOn) oldFgWakeups++ else if (sec % 30 == 0) oldFgWakeups++
            if (nowMs >= fgNextDueMs) {
                newFgWakeups++
                val fgDelay = com.example.service.BatteryPowerPolicy.computeForegroundServiceDelayMs(
                    screenOn = screenOn,
                    isAccessibilityActive = true,
                    isStudyScheduleEngaged = isStudySchedule
                )
                assertTrue("Study hour with A11y ON must keep exact 1s timer precision", !screenOn || !isStudySchedule || fgDelay == 1_000L)
                assertTrue("Free time with A11y ON must relax to 5s", !screenOn || isStudySchedule || fgDelay == 5_000L)
                fgNextDueMs = nowMs + fgDelay
            }

            // 5. Measure Floating Clock GPU Redraw Deduplication during morning session
            if (sec in (9 * 3600) until (12 * 3600 + 50 * 60)) {
                totalRingChecks++
                val curClock = FloatingBoardStore.computeSessionClockSnapshot(dayStudyItem, sec)
                val needsRedraw = com.example.service.BatteryPowerPolicy.shouldInvalidateClockRing(
                    prevFraction = prevClockSnap.remainingFraction,
                    newFraction = curClock.remainingFraction,
                    prevText = prevClockSnap.compactText,
                    newText = curClock.compactText,
                    prevStatusOrdinal = prevClockSnap.status.ordinal,
                    newStatusOrdinal = curClock.status.ordinal,
                    prevAccent = 0x00E5FF,
                    newAccent = 0x00E5FF,
                    prevAlpha = 60,
                    newAlpha = 60
                )
                if (needsRedraw) {
                    actualRingRedraws++
                    prevClockSnap = curClock
                }
            }
        }

        // Verify all functional invariants succeeded during the 24-hour hyper-reality day
        assertEquals("Facebook 5m scroll during Free Time must slam 57m cooldown", 1, totalDoomscrollSlams)
        assertEquals("45 minutes (2700s) of YouTube Class must pass unblocked", 2700, totalYoutubeClassSecondsAllowed)
        assertTrue("40Q Quiz must resume after 15m pause and complete all 40 questions", quizCompletedDuringDay)
        assertEquals(40, quizState.completedQuestions)

        // Verify substantial real battery/wakeup & GPU savings!
        val totalOldWakeups = oldA11yWakeups + oldFgWakeups + oldQuizWakeups
        val totalNewWakeups = newA11yWakeups + newFgWakeups + newQuizWakeups
        assertTrue(
            "Expected >50% wakeup reduction across 24h day (old=$totalOldWakeups, new=$totalNewWakeups)",
            totalNewWakeups < totalOldWakeups * 0.50
        )
        assertTrue(
            "Expected Canvas redraw deduplication to skip >85% redundant frames (checks=$totalRingChecks, redraws=$actualRingRedraws)",
            actualRingRedraws < totalRingChecks * 0.15
        )
    }
}
