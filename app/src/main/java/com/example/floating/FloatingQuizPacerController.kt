package com.example.floating

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import com.example.audio.SoundEngine
import com.example.service.BatteryPowerPolicy
import kotlin.math.abs

/**
 * Manages the Floating Transparent Quiz Pacer Side Window inside [FloatingTaskBoardService].
 * - Left side: YouTube Stopwatch-style circular countdown dial with rotating needle
 *   and digital countdown per question (e.g. 20s -> 0s, then +1s, +2s extra time).
 * - Right side: Live Question Counter (Q 1/30) + dual Completed (✓ X) and
 *   Not Completed (✗ Y) tallies + live Extra Time counter & recent question log strip below!
 */
class FloatingQuizPacerController(
    private val context: Context,
    private val windowManager: WindowManager?,
    private val onStateChanged: () -> Unit
) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private var rootView: View? = null
    private var layoutParams: WindowManager.LayoutParams? = null
    private var ringView: TransparentClockRingView? = null
    private var questionTitleView: TextView? = null
    private var completedBadgeView: TextView? = null
    private var missedBadgeView: TextView? = null
    private var extraBadgeView: TextView? = null
    private var subMetaView: TextView? = null
    private var recentLogStripView: TextView? = null
    private var pauseBtnView: TextView? = null
    private var renderedExpanded: Boolean = false
    private var lastTickElapsedMs: Long = 0L

    val isShowing: Boolean
        get() = rootView != null && QuizPacerStore.state.value.isFloatingVisible

    private val tickRunnable = object : Runnable {
        override fun run() {
            val state = QuizPacerStore.state.value
            if (!state.isFloatingVisible || rootView == null) {
                return
            }

            val pm = context.getSystemService(Context.POWER_SERVICE) as? android.os.PowerManager
            val screenOn = pm?.isInteractive != false
            val nextDelay = BatteryPowerPolicy.computeQuizPacerTickDelayMs(
                screenOn = screenOn,
                isFloatingVisible = state.isFloatingVisible,
                isRunning = state.isRunning,
                isFinished = state.isFinished
            )

            if (nextDelay < 0L) {
                bindLiveWidgets(state)
                return
            }

            val now = SystemClock.elapsedRealtime()
            val delta = if (lastTickElapsedMs == 0L) nextDelay else (now - lastTickElapsedMs).coerceIn(16L, 2500L)
            lastTickElapsedMs = now

            if (state.isRunning && !state.isFinished) {
                val (updated, event) = QuizPacerStore.tick(delta)
                handleTickEvent(updated, event)
                if (screenOn) {
                    if (updated.isExpanded != renderedExpanded) {
                        rebuildWindow()
                    } else {
                        bindLiveWidgets(updated)
                    }
                }
                val afterDelay = BatteryPowerPolicy.computeQuizPacerTickDelayMs(
                    screenOn = screenOn,
                    isFloatingVisible = updated.isFloatingVisible,
                    isRunning = updated.isRunning,
                    isFinished = updated.isFinished
                )
                if (afterDelay > 0L) {
                    mainHandler.postDelayed(this, afterDelay)
                }
            }
        }
    }

    private fun ensureTickerScheduled(state: QuizPacerState) {
        mainHandler.removeCallbacks(tickRunnable)
        val pm = context.getSystemService(Context.POWER_SERVICE) as? android.os.PowerManager
        val screenOn = pm?.isInteractive != false
        val delayMs = BatteryPowerPolicy.computeQuizPacerTickDelayMs(
            screenOn = screenOn,
            isFloatingVisible = state.isFloatingVisible,
            isRunning = state.isRunning,
            isFinished = state.isFinished
        )
        if (delayMs > 0L && rootView != null) {
            lastTickElapsedMs = SystemClock.elapsedRealtime()
            mainHandler.postDelayed(tickRunnable, delayMs)
        }
    }

    fun showOrSync() {
        mainHandler.post {
            val state = QuizPacerStore.ensureLoaded(context)
            if (!state.isFloatingVisible) {
                hideImmediate()
                return@post
            }
            rebuildWindow()
            ensureTickerScheduled(state)
            onStateChanged()
        }
    }

    fun hideImmediate() {
        mainHandler.removeCallbacks(tickRunnable)
        rootView?.let { v ->
            runCatching { windowManager?.removeViewImmediate(v) }
        }
        rootView = null
        layoutParams = null
        ringView = null
        questionTitleView = null
        completedBadgeView = null
        missedBadgeView = null
        extraBadgeView = null
        subMetaView = null
        recentLogStripView = null
        pauseBtnView = null
    }

    private fun handleTickEvent(state: QuizPacerState, event: QuizTickEvent) {
        when (event) {
            QuizTickEvent.URGENT_SECOND_TICK -> {
                if (state.config.beepOnNextQuestion) {
                    SoundEngine.playQuizUrgentTick()
                }
            }
            QuizTickEvent.TIME_UP_AWAITING_CHOICE -> {
                if (state.config.beepOnNextQuestion) {
                    SoundEngine.playQuizNextQuestionCue()
                }
                if (state.config.vibrateOnNextQuestion) {
                    triggerShortHaptic(110L)
                }
                onStateChanged()
            }
            QuizTickEvent.QUESTION_ADVANCED -> {
                if (state.config.beepOnNextQuestion) {
                    SoundEngine.playQuizNextQuestionCue()
                }
                if (state.config.vibrateOnNextQuestion) {
                    triggerShortHaptic(65L)
                }
                pulseCompletedBadge()
                onStateChanged()
            }
            QuizTickEvent.QUIZ_ALL_COMPLETED -> {
                if (state.config.beepOnNextQuestion) {
                    SoundEngine.playAnimeQuestClear()
                }
                if (state.config.vibrateOnNextQuestion) {
                    triggerShortHaptic(180L)
                }
                Toast.makeText(
                    context.applicationContext,
                    "🎉 Quiz Finished! ✓ ${state.completedQuestions} Done • ✗ ${state.missedQuestions} Not • Extra +${state.totalExtraWholeSeconds}s",
                    Toast.LENGTH_LONG
                ).show()
                onStateChanged()
            }
            QuizTickEvent.NONE -> Unit
        }
    }

    private fun pulseCompletedBadge() {
        val badge = completedBadgeView ?: return
        badge.animate().cancel()
        badge.scaleX = 1.22f
        badge.scaleY = 1.22f
        badge.animate()
            .scaleX(1f)
            .scaleY(1f)
            .setDuration(240L)
            .start()
    }

    private fun pulseMissedBadge() {
        val badge = missedBadgeView ?: return
        badge.animate().cancel()
        badge.scaleX = 1.22f
        badge.scaleY = 1.22f
        badge.animate()
            .scaleX(1f)
            .scaleY(1f)
            .setDuration(240L)
            .start()
    }

    private fun triggerShortHaptic(durationMs: Long) {
        runCatching {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (vibrator?.hasVibrator() == true) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator.vibrate(VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(durationMs)
                }
            }
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun rebuildWindow() {
        val wm = windowManager ?: return
        val state = QuizPacerStore.state.value
        val opacity = FloatingBoardStore.glassOpacityPercent.value
        val dm = context.resources.displayMetrics
        val dp = dm.density
        val screenW = dm.widthPixels
        val screenH = dm.heightPixels

        val prevX = layoutParams?.x
        val prevY = layoutParams?.y
        rootView?.let { v -> runCatching { wm.removeViewImmediate(v) } }
        rootView = null

        renderedExpanded = state.isExpanded
        val overlayType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val widthPx = if (state.isExpanded) {
            (236f * dp).toInt().coerceAtMost((screenW * 0.78f).toInt())
        } else {
            (168f * dp).toInt()
        }

        val defaultX = (12f * dp).toInt()
        val defaultY = (118f * dp).toInt()
        val safeMaxX = (screenW - widthPx).coerceAtLeast(0)
        val safeMaxY = (screenH - (130f * dp).toInt()).coerceAtLeast((80f * dp).toInt())

        val startX = when {
            prevX != null -> prevX.coerceIn(0, safeMaxX)
            state.posX >= 0 -> state.posX.coerceIn(0, safeMaxX)
            else -> defaultX
        }
        val startY = when {
            prevY != null -> prevY.coerceIn((40f * dp).toInt(), safeMaxY)
            state.posY >= 0 -> state.posY.coerceIn((40f * dp).toInt(), safeMaxY)
            else -> defaultY.coerceIn((48f * dp).toInt(), safeMaxY)
        }

        val params = WindowManager.LayoutParams(
            widthPx,
            WindowManager.LayoutParams.WRAP_CONTENT,
            overlayType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = startX
            y = startY
        }

        val accentColor = if (state.awaitingTimeUpChoice) {
            Color.parseColor("#FF2E93")
        } else {
            Color.parseColor("#00E5FF")
        }
        val bgAlpha = if (state.isExpanded) {
            (((opacity + 28).coerceAtMost(94) / 100f) * 255f).toInt().coerceIn(130, 242)
        } else {
            (((opacity + 12).coerceAtMost(88) / 100f) * 255f).toInt().coerceIn(88, 226)
        }

        val container = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            val padH = (8f * dp).toInt()
            val padV = (7f * dp).toInt()
            setPadding(padH, padV, padH, padV)
            background = GradientDrawable().apply {
                setColor(Color.argb(bgAlpha, 8, 7, 20))
                cornerRadius = (if (state.isExpanded) 18f else 28f) * dp
                setStroke((1.4f * dp).toInt().coerceAtLeast(2), applyAlpha(accentColor, 0.88f))
            }
            elevation = 14f * dp
        }

        // 7-Color Prismatic Top Micro-Aurora Bar inside Floating MCQ Overlay
        val prismaticTopStrip = View(context).apply {
            background = GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                intArrayOf(
                    Color.parseColor("#FF2E63"),
                    Color.parseColor("#FF8811"),
                    Color.parseColor("#FFD60A"),
                    Color.parseColor("#00F59B"),
                    Color.parseColor("#00E5FF"),
                    Color.parseColor("#6366F1"),
                    Color.parseColor("#B5179E")
                )
            ).apply {
                cornerRadius = 50f * dp
            }
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                (2.2f * dp).toInt().coerceAtLeast(3)
            ).apply {
                bottomMargin = (5f * dp).toInt()
            }
        }
        container.addView(prismaticTopStrip)

        // Top Dual-Side Row: [YouTube Stopwatch Circular Dial]  |  [Q Counter + ✓ Done / ✗ Not / +Extra Tallies]
        val topRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }

        val ringSz = (52f * dp).toInt()
        val ring = TransparentClockRingView(
            context = context,
            baseAccentColor = accentColor,
            glassAlphaPercent = opacity,
            compactMode = true
        ).apply {
            layoutParams = LinearLayout.LayoutParams(ringSz, ringSz).apply {
                marginEnd = (8f * dp).toInt()
            }
        }
        topRow.addView(ring)
        ringView = ring

        val counterCol = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }

        val qTitle = TextView(context).apply {
            setTextColor(Color.parseColor("#FDFBFF"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.0f)
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }
        counterCol.addView(qTitle)
        questionTitleView = qTitle

        // Tally Badges Row: [✓ X]  [✗ Y]  [+Zs]
        val badgesRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = (2f * dp).toInt()
            }
        }

        val donePill = TextView(context).apply {
            setTextColor(Color.parseColor("#00F59B"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 9.0f)
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            maxLines = 1
            setPadding((5f * dp).toInt(), (1.5f * dp).toInt(), (5f * dp).toInt(), (1.5f * dp).toInt())
            background = GradientDrawable().apply {
                setColor(Color.argb(46, 0, 245, 155))
                cornerRadius = 50f * dp
                setStroke((0.8f * dp).toInt().coerceAtLeast(1), Color.argb(135, 0, 245, 155))
            }
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                marginEnd = (3.5f * dp).toInt()
            }
        }
        badgesRow.addView(donePill)
        completedBadgeView = donePill

        val notPill = TextView(context).apply {
            setTextColor(Color.parseColor("#FF66B2"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 9.0f)
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            maxLines = 1
            setPadding((5f * dp).toInt(), (1.5f * dp).toInt(), (5f * dp).toInt(), (1.5f * dp).toInt())
            background = GradientDrawable().apply {
                setColor(Color.argb(46, 255, 46, 147))
                cornerRadius = 50f * dp
                setStroke((0.8f * dp).toInt().coerceAtLeast(1), Color.argb(135, 255, 102, 178))
            }
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                marginEnd = (3.5f * dp).toInt()
            }
        }
        badgesRow.addView(notPill)
        missedBadgeView = notPill

        val extraPill = TextView(context).apply {
            setTextColor(Color.parseColor("#FFC700"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 9.0f)
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            maxLines = 1
            setPadding((5f * dp).toInt(), (1.5f * dp).toInt(), (5f * dp).toInt(), (1.5f * dp).toInt())
            background = GradientDrawable().apply {
                setColor(Color.argb(46, 255, 199, 0))
                cornerRadius = 50f * dp
                setStroke((0.8f * dp).toInt().coerceAtLeast(1), Color.argb(135, 255, 199, 0))
            }
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }
        badgesRow.addView(extraPill)
        extraBadgeView = extraPill

        counterCol.addView(badgesRow)

        val subMeta = TextView(context).apply {
            setTextColor(Color.parseColor("#9DA8C6"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 8.6f)
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = (2f * dp).toInt()
            }
        }
        counterCol.addView(subMeta)
        subMetaView = subMeta

        topRow.addView(counterCol)

        if (state.isExpanded) {
            val collapseBtn = TextView(context).apply {
                text = "−"
                setTextColor(Color.parseColor("#CBD5E1"))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
                typeface = Typeface.DEFAULT_BOLD
                gravity = Gravity.CENTER
                background = GradientDrawable().apply {
                    setColor(Color.parseColor("#2A2254"))
                    cornerRadius = 7f * dp
                }
                layoutParams = LinearLayout.LayoutParams((22f * dp).toInt(), (22f * dp).toInt()).apply {
                    marginStart = (4f * dp).toInt()
                }
                setOnClickListener {
                    SoundEngine.playAnimeTap()
                    QuizPacerStore.setExpanded(false)
                    rebuildWindow()
                }
            }
            topRow.addView(collapseBtn)
        }

        container.addView(topRow)

        if (state.isExpanded) {
            // Row 1: Two Explicit Question Outcome Options -> [✓ Done] (Completed) & [✗ Not] (Not Completed)
            val outcomeRow = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    topMargin = (7f * dp).toInt()
                }
            }

            val doneBtn = makeControlPill(
                label = "✓ Done",
                bgHex = "#00F59B",
                fgHex = "#070612",
                dp = dp,
                weight = 1.15f
            ) {
                val (updated, ev) = QuizPacerStore.markQuestionCompleted(context)
                lastTickElapsedMs = SystemClock.elapsedRealtime()
                handleTickEvent(updated, ev)
                if (updated.isExpanded != renderedExpanded) {
                    rebuildWindow()
                } else {
                    bindLiveWidgets(updated)
                }
                ensureTickerScheduled(updated)
                onStateChanged()
            }
            outcomeRow.addView(doneBtn)

            val notDoneBtn = makeControlPill(
                label = "✗ Not",
                bgHex = "#FF2E93",
                fgHex = "#FDFBFF",
                dp = dp,
                weight = 1.15f
            ) {
                val (updated, ev) = QuizPacerStore.markQuestionNotCompleted(context)
                lastTickElapsedMs = SystemClock.elapsedRealtime()
                if (updated.config.beepOnNextQuestion) {
                    SoundEngine.playAnimeTap()
                }
                if (updated.config.vibrateOnNextQuestion) {
                    triggerShortHaptic(55L)
                }
                pulseMissedBadge()
                if (ev == QuizTickEvent.QUIZ_ALL_COMPLETED) {
                    handleTickEvent(updated, ev)
                }
                if (updated.isExpanded != renderedExpanded) {
                    rebuildWindow()
                } else {
                    bindLiveWidgets(updated)
                }
                ensureTickerScheduled(updated)
                onStateChanged()
            }
            outcomeRow.addView(notDoneBtn)

            val pauseBtn = makeControlPill(
                label = if (state.isRunning) "⏸" else "▶",
                bgHex = if (state.isRunning) "#2A2254" else "#00E5FF",
                fgHex = if (state.isRunning) "#FDFBFF" else "#070612",
                dp = dp,
                weight = 0.72f
            ) {
                SoundEngine.playAnimeTap()
                val updated = QuizPacerStore.togglePause()
                lastTickElapsedMs = SystemClock.elapsedRealtime()
                bindLiveWidgets(updated)
                ensureTickerScheduled(updated)
                onStateChanged()
            }
            pauseBtnView = pauseBtn
            outcomeRow.addView(pauseBtn)

            val resetBtn = makeControlPill(
                label = "↺",
                bgHex = "#241E4A",
                fgHex = "#FFC700",
                dp = dp,
                weight = 0.65f
            ) {
                SoundEngine.playAnimeTap()
                QuizPacerStore.clearLogs(context)
                val updated = QuizPacerStore.restartCurrent()
                lastTickElapsedMs = SystemClock.elapsedRealtime()
                if (updated.isExpanded != renderedExpanded) {
                    rebuildWindow()
                } else {
                    bindLiveWidgets(updated)
                }
                ensureTickerScheduled(updated)
                onStateChanged()
            }
            outcomeRow.addView(resetBtn)

            val closeBtn = makeControlPill(
                label = "✕",
                bgHex = "#3A1732",
                fgHex = "#FF66B2",
                dp = dp,
                weight = 0.65f,
                isLast = true
            ) {
                SoundEngine.playAnimeTap()
                QuizPacerStore.stopAndHide()
                hideImmediate()
                onStateChanged()
            }
            outcomeRow.addView(closeBtn)

            container.addView(outcomeRow)

            // Row 2: Live Extra Time & Recent Question Log Strip underneath the buttons
            val logStrip = TextView(context).apply {
                setTextColor(Color.parseColor("#CBD5E1"))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 8.5f)
                typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                maxLines = 2
                ellipsize = TextUtils.TruncateAt.END
                setPadding((6f * dp).toInt(), (3.5f * dp).toInt(), (6f * dp).toInt(), (3.5f * dp).toInt())
                background = GradientDrawable().apply {
                    setColor(Color.argb(120, 7, 6, 18))
                    cornerRadius = 8f * dp
                }
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    topMargin = (5f * dp).toInt()
                }
            }
            recentLogStripView = logStrip
            container.addView(logStrip)
        } else {
            pauseBtnView = null
            recentLogStripView = null
        }

        attachDragAndTap(container, params)
        bindLiveWidgets(state)

        try {
            wm.addView(container, params)
            rootView = container
            layoutParams = params
        } catch (_: Throwable) {
        }
    }

    private fun makeControlPill(
        label: String,
        bgHex: String,
        fgHex: String,
        dp: Float,
        weight: Float,
        isLast: Boolean = false,
        onClick: () -> Unit
    ): TextView {
        return TextView(context).apply {
            text = label
            setTextColor(Color.parseColor(fgHex))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.2f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding((5f * dp).toInt(), (5f * dp).toInt(), (5f * dp).toInt(), (5f * dp).toInt())
            background = GradientDrawable().apply {
                setColor(Color.parseColor(bgHex))
                cornerRadius = 50f * dp
            }
            layoutParams = LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                weight
            ).apply {
                marginEnd = if (isLast) 0 else (3.5f * dp).toInt()
            }
            setOnClickListener { onClick() }
        }
    }

    private fun bindLiveWidgets(state: QuizPacerState) {
        val opacity = FloatingBoardStore.glassOpacityPercent.value
        val ringAccent = when {
            state.isFinished -> Color.parseColor("#00F59B")
            state.awaitingTimeUpChoice -> Color.parseColor("#FF2E93")
            else -> Color.parseColor("#00E5FF")
        }
        val ringFrac = if (state.awaitingTimeUpChoice) {
            val cycleSec = (state.currentOvertimeMillis % 60_000L).toFloat() / 60_000f
            cycleSec.coerceIn(0.04f, 1f)
        } else {
            state.remainingFraction
        }
        val snap = FloatingClockSnapshot(
            remainingFraction = ringFrac,
            compactText = state.compactRingLabel(),
            detailText = "",
            status = state.clockStatus()
        )
        ringView?.updateClock(snap, ringAccent, opacity)

        questionTitleView?.text = when {
            state.isFinished -> "DONE ${state.config.totalQuestions}/${state.config.totalQuestions}"
            state.awaitingTimeUpChoice -> "Q ${state.currentQuestionNumber}/${state.config.totalQuestions} • +${state.currentOvertimeWholeSeconds}s"
            else -> "Q ${state.currentQuestionNumber}/${state.config.totalQuestions}"
        }

        completedBadgeView?.text = "✓ ${state.completedQuestions}"
        missedBadgeView?.text = "✗ ${state.missedQuestions}"
        extraBadgeView?.text = "+${state.totalExtraWholeSeconds}s"

        subMetaView?.text = when {
            state.isFinished -> "Total Extra: +${state.totalExtraWholeSeconds}s"
            state.awaitingTimeUpChoice -> {
                subMetaView?.setTextColor(Color.parseColor("#FF66B2"))
                "Extra: +${state.currentOvertimeWholeSeconds}s (Total +${state.totalExtraWholeSeconds}s)"
            }
            !state.isRunning -> {
                subMetaView?.setTextColor(Color.parseColor("#FFC700"))
                "PAUSED • Extra +${state.totalExtraWholeSeconds}s"
            }
            else -> {
                subMetaView?.setTextColor(Color.parseColor("#9DA8C6"))
                "${QuizPacerStore.formatDurationMmSs(state.totalRemainingSeconds)} left • Extra +${state.totalExtraWholeSeconds}s"
            }
        }

        recentLogStripView?.let { strip ->
            if (state.questionLogs.isEmpty()) {
                strip.text = if (state.awaitingTimeUpChoice) {
                    "⏱ Counting extra time: +${state.currentOvertimeWholeSeconds}s"
                } else {
                    "LOG: No completed questions yet"
                }
            } else {
                val recent = state.questionLogs.takeLast(3).reversed().joinToString("  |  ") { log ->
                    val mark = if (log.completed) "✓" else "✗"
                    val extraStr = if (log.extraWholeSeconds > 0) "(+${log.extraWholeSeconds}s)" else ""
                    "Q${log.questionNumber}$mark ${log.spentWholeSeconds}s$extraStr"
                }
                strip.text = "LOG: $recent"
            }
        }

        pauseBtnView?.apply {
            text = if (state.isRunning) "⏸" else "▶"
            setTextColor(Color.parseColor(if (state.isRunning) "#FDFBFF" else "#070612"))
            background = GradientDrawable().apply {
                setColor(Color.parseColor(if (state.isRunning) "#2A2254" else "#00E5FF"))
                cornerRadius = 50f * context.resources.displayMetrics.density
            }
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun attachDragAndTap(
        targetView: View,
        params: WindowManager.LayoutParams
    ) {
        val dm = context.resources.displayMetrics
        val touchSlopPx = (8f * dm.density).toInt()
        val maxX = (dm.widthPixels - (80f * dm.density).toInt()).coerceAtLeast(0)
        val maxY = (dm.heightPixels - (80f * dm.density).toInt()).coerceAtLeast(0)

        var startX = 0
        var startY = 0
        var touchStartX = 0f
        var touchStartY = 0f
        var isDragging = false

        targetView.setOnTouchListener { _, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    startX = params.x
                    startY = params.y
                    touchStartX = event.rawX
                    touchStartY = event.rawY
                    isDragging = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - touchStartX).toInt()
                    val dy = (event.rawY - touchStartY).toInt()
                    if (!isDragging && (abs(dx) > touchSlopPx || abs(dy) > touchSlopPx)) {
                        isDragging = true
                    }
                    if (isDragging) {
                        params.x = (startX + dx).coerceIn(0, maxX)
                        params.y = (startY + dy).coerceIn(0, maxY)
                        runCatching { windowManager?.updateViewLayout(targetView, params) }
                    }
                    true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    if (isDragging) {
                        QuizPacerStore.updatePosition(context, params.x, params.y)
                    } else if (event.actionMasked == MotionEvent.ACTION_UP) {
                        SoundEngine.playAnimeTap()
                        val cur = QuizPacerStore.state.value
                        QuizPacerStore.setExpanded(!cur.isExpanded)
                        rebuildWindow()
                    }
                    true
                }
                else -> false
            }
        }
    }

    private fun applyAlpha(color: Int, alphaFraction: Float): Int {
        val alpha = (255 * alphaFraction).toInt().coerceIn(0, 255)
        return (color and 0x00FFFFFF) or (alpha shl 24)
    }
}
