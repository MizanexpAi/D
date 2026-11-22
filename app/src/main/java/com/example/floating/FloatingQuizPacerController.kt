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
 * - Left side: Circular transparent countdown ring draining smoothly per question (e.g. 20s -> 0s)
 *   and restarting automatically from full seconds for the next question.
 * - Right side: Live Question Counter (Q 1/30 -> Q 2/30) + Completed Tally (✓ 1 DONE) with
 *   a brief visual pulse + audio/haptic cue on every auto-increment.
 * - Single tap expands quick controls: Pause/Play, Next (+1), Restart, Close.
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
    private var subMetaView: TextView? = null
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
                // Paused or finished: bind latest visual once and STOP runnable (0% idle CPU/GPU drain!)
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
        subMetaView = null
        pauseBtnView = null
    }

    private fun handleTickEvent(state: QuizPacerState, event: QuizTickEvent) {
        when (event) {
            QuizTickEvent.URGENT_SECOND_TICK -> {
                if (state.config.beepOnNextQuestion) {
                    SoundEngine.playQuizUrgentTick()
                }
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
                    "🎉 Quiz Complete! ${state.completedQuestions}/${state.config.totalQuestions} finished!",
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
        badge.scaleX = 1.24f
        badge.scaleY = 1.24f
        badge.animate()
            .scaleX(1f)
            .scaleY(1f)
            .setDuration(260L)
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
            (204f * dp).toInt().coerceAtMost((screenW * 0.66f).toInt())
        } else {
            (144f * dp).toInt()
        }

        val defaultX = (12f * dp).toInt() // Left side of screen by default so it stays clear of right-side clocks!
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

        val accentColor = Color.parseColor("#00E5FF")
        val bgAlpha = if (state.isExpanded) {
            (((opacity + 26).coerceAtMost(92) / 100f) * 255f).toInt().coerceIn(120, 240)
        } else {
            (((opacity + 10).coerceAtMost(86) / 100f) * 255f).toInt().coerceIn(82, 224)
        }

        val container = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            val padH = (8f * dp).toInt()
            val padV = (7f * dp).toInt()
            setPadding(padH, padV, padH, padV)
            background = GradientDrawable().apply {
                setColor(Color.argb(bgAlpha, 12, 10, 28))
                cornerRadius = (if (state.isExpanded) 18f else 28f) * dp
                setStroke((1.3f * dp).toInt().coerceAtLeast(2), applyAlpha(accentColor, 0.78f))
            }
            elevation = 12f * dp
        }

        // Top Dual-Side Row: [Circular Countdown Clock]  |  [Q Counter + Completed Tally]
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
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f)
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }
        counterCol.addView(qTitle)
        questionTitleView = qTitle

        val donePill = TextView(context).apply {
            setTextColor(Color.parseColor("#00F59B"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f)
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            maxLines = 1
            setPadding((6f * dp).toInt(), (1.5f * dp).toInt(), (6f * dp).toInt(), (1.5f * dp).toInt())
            background = GradientDrawable().apply {
                setColor(Color.argb(46, 0, 245, 155))
                cornerRadius = 50f * dp
                setStroke((0.8f * dp).toInt().coerceAtLeast(1), Color.argb(135, 0, 245, 155))
            }
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = (2f * dp).toInt()
            }
        }
        counterCol.addView(donePill)
        completedBadgeView = donePill

        val subMeta = TextView(context).apply {
            setTextColor(Color.parseColor("#9DA8C6"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 8.8f)
            typeface = Typeface.DEFAULT_BOLD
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
            val controlsRow = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    topMargin = (8f * dp).toInt()
                }
            }

            val pauseBtn = makeControlPill(
                label = if (state.isRunning) "⏸" else "▶",
                bgHex = if (state.isRunning) "#2A2254" else "#00F59B",
                fgHex = if (state.isRunning) "#FDFBFF" else "#070612",
                dp = dp,
                weight = 1f
            ) {
                SoundEngine.playAnimeTap()
                val updated = QuizPacerStore.togglePause()
                lastTickElapsedMs = SystemClock.elapsedRealtime()
                bindLiveWidgets(updated)
                ensureTickerScheduled(updated)
                onStateChanged()
            }
            pauseBtnView = pauseBtn
            controlsRow.addView(pauseBtn)

            val nextBtn = makeControlPill(
                label = "⏭ +1",
                bgHex = "#00E5FF",
                fgHex = "#070612",
                dp = dp,
                weight = 1.25f
            ) {
                val (updated, ev) = QuizPacerStore.skipToNextQuestion()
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
            controlsRow.addView(nextBtn)

            val resetBtn = makeControlPill(
                label = "↺",
                bgHex = "#241E4A",
                fgHex = "#FFC700",
                dp = dp,
                weight = 0.85f
            ) {
                SoundEngine.playAnimeTap()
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
            controlsRow.addView(resetBtn)

            val closeBtn = makeControlPill(
                label = "✕",
                bgHex = "#3A1732",
                fgHex = "#FF66B2",
                dp = dp,
                weight = 0.85f
            ) {
                SoundEngine.playAnimeTap()
                QuizPacerStore.stopAndHide()
                hideImmediate()
                onStateChanged()
            }
            controlsRow.addView(closeBtn)

            container.addView(controlsRow)
        } else {
            pauseBtnView = null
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
        onClick: () -> Unit
    ): TextView {
        return TextView(context).apply {
            text = label
            setTextColor(Color.parseColor(fgHex))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding((6f * dp).toInt(), (5f * dp).toInt(), (6f * dp).toInt(), (5f * dp).toInt())
            background = GradientDrawable().apply {
                setColor(Color.parseColor(bgHex))
                cornerRadius = 50f * dp
            }
            layoutParams = LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                weight
            ).apply {
                marginEnd = (4f * dp).toInt()
            }
            setOnClickListener { onClick() }
        }
    }

    private fun bindLiveWidgets(state: QuizPacerState) {
        val opacity = FloatingBoardStore.glassOpacityPercent.value
        val ringAccent = if (state.isFinished) Color.parseColor("#00F59B") else Color.parseColor("#00E5FF")
        val snap = FloatingClockSnapshot(
            remainingFraction = state.remainingFraction,
            compactText = state.compactRingLabel(),
            detailText = "",
            status = state.clockStatus()
        )
        ringView?.updateClock(snap, ringAccent, opacity)

        questionTitleView?.text = if (state.isFinished) {
            "DONE ${state.config.totalQuestions}/${state.config.totalQuestions}"
        } else {
            "Q ${state.currentQuestionNumber}/${state.config.totalQuestions}"
        }

        completedBadgeView?.text = "✓ ${state.completedQuestions} DONE"

        subMetaView?.text = when {
            state.isFinished -> "🎉 ${state.config.title}"
            !state.isRunning -> "⏸ PAUSED • ${QuizPacerStore.formatDurationMmSs(state.totalRemainingSeconds)}"
            state.isExpanded -> "${QuizPacerStore.formatDurationMmSs(state.totalRemainingSeconds)} left • ${state.config.secondsPerQuestion}s/Q"
            else -> "${state.config.secondsPerQuestion}s/Q • Tap"
        }

        pauseBtnView?.apply {
            text = if (state.isRunning) "⏸" else "▶"
            setTextColor(Color.parseColor(if (state.isRunning) "#FDFBFF" else "#070612"))
            background = GradientDrawable().apply {
                setColor(Color.parseColor(if (state.isRunning) "#2A2254" else "#00F59B"))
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
