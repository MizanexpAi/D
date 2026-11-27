package com.example.floating

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.provider.Settings
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.audio.SoundEngine
import kotlin.math.abs

/**
 * Custom lightweight Canvas view rendering a translucent circular countdown clock ring
 * (App-Icon sized: ~62dp diameter) that visibly depletes clockwise as the session deadline approaches.
 * Shifts color from Calm Neon -> Warning Amber -> Urgent Crimson Red for psychological deadline focus.
 */
class TransparentClockRingView(
    context: Context,
    private var baseAccentColor: Int,
    private var glassAlphaPercent: Int,
    private var compactMode: Boolean = true
) : View(context) {

    private var remainingFraction: Float = 1f
    private var centerText: String = ""
    private var status: FloatingClockStatus = FloatingClockStatus.UNTIMED

    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val tickPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val sectorPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val arcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val needlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val pivotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val textBackdropPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#FDFBFF")
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
    }
    private val arcRect = RectF()
    private val textPillRect = RectF()

    fun updateClock(
        snapshot: FloatingClockSnapshot,
        accentColor: Int,
        opacityPercent: Int
    ) {
        val nextFrac = snapshot.remainingFraction.coerceIn(0f, 1f)
        val nextAlpha = opacityPercent.coerceIn(22, 88)
        val changed = com.example.service.BatteryPowerPolicy.shouldInvalidateClockRing(
            prevFraction = remainingFraction,
            newFraction = nextFrac,
            prevText = centerText,
            newText = snapshot.compactText,
            prevStatusOrdinal = status.ordinal,
            newStatusOrdinal = snapshot.status.ordinal,
            prevAccent = baseAccentColor,
            newAccent = accentColor,
            prevAlpha = glassAlphaPercent,
            newAlpha = nextAlpha
        )
        if (!changed) return
        remainingFraction = nextFrac
        centerText = snapshot.compactText
        status = snapshot.status
        baseAccentColor = accentColor
        glassAlphaPercent = nextAlpha
        invalidate()
    }

    private fun resolveActiveRingColor(): Int {
        return when (status) {
            FloatingClockStatus.RUNNING_URGENT,
            FloatingClockStatus.OVERDUE -> Color.parseColor("#FF2E93") // Psychological Crimson Urgency
            FloatingClockStatus.RUNNING_WARNING -> Color.parseColor("#FFC700") // Amber Time-Low Pressure
            else -> baseAccentColor
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        val minDim = minOf(w, h)
        if (minDim <= 4f) return

        val dp = resources.displayMetrics.density
        val strokeW = (if (compactMode) 3.8f else 3.0f) * dp
        val pad = strokeW * 0.75f + 1.8f * dp
        val cx = w / 2f
        val cy = h / 2f
        val radius = (minDim / 2f) - pad

        // 1. Translucent dark-glass stopwatch face (lets wallpaper / PDF subtly show through!)
        val bgAlpha = ((glassAlphaPercent / 100f) * 255f).toInt().coerceIn(56, 232)
        bgPaint.color = Color.argb(bgAlpha, 11, 9, 24)
        canvas.drawCircle(cx, cy, radius + strokeW * 0.35f, bgPaint)

        // 2. Subtle transparent outer stopwatch track ring
        trackPaint.strokeWidth = strokeW
        trackPaint.color = Color.argb(68, 255, 255, 255)
        canvas.drawCircle(cx, cy, radius, trackPaint)

        // 3. 7-Color Prismatic Stopwatch Perimeter Tick Marks (12 indices around dial)
        val activeColor = resolveActiveRingColor()
        val rRed = Color.red(activeColor)
        val rGreen = Color.green(activeColor)
        val rBlue = Color.blue(activeColor)
        val prismaticTicks = intArrayOf(
            Color.parseColor("#FF2E63"),
            Color.parseColor("#FF8811"),
            Color.parseColor("#FFD60A"),
            Color.parseColor("#00F59B"),
            Color.parseColor("#00E5FF"),
            Color.parseColor("#6366F1"),
            Color.parseColor("#B5179E")
        )
        for (i in 0 until 12) {
            val angleRad = Math.toRadians((i * 30 - 90).toDouble())
            val isCardinal = (i % 3 == 0)
            val outerR = radius - strokeW * 0.55f
            val tickLen = (if (isCardinal) 4.4f else 2.6f) * dp
            val innerR = (outerR - tickLen).coerceAtLeast(2f)
            tickPaint.strokeWidth = (if (isCardinal) 1.6f else 1.1f) * dp
            val tickCol = prismaticTicks[i % prismaticTicks.size]
            tickPaint.color = if (isCardinal) {
                Color.argb(225, Color.red(tickCol), Color.green(tickCol), Color.blue(tickCol))
            } else {
                Color.argb(145, Color.red(tickCol), Color.green(tickCol), Color.blue(tickCol))
            }
            val cosA = kotlin.math.cos(angleRad).toFloat()
            val sinA = kotlin.math.sin(angleRad).toFloat()
            canvas.drawLine(
                cx + outerR * cosA,
                cy + outerR * sinA,
                cx + innerR * cosA,
                cy + innerR * sinA,
                tickPaint
            )
        }

        // 4. YouTube Stopwatch Swept Sector + Prismatic Outer Ring Arc
        arcRect.set(cx - radius, cy - radius, cx + radius, cy + radius)
        val sweepDeg = (360f * remainingFraction).coerceIn(0f, 360f)
        if (sweepDeg > 1f) {
            sectorPaint.color = Color.argb(46, rRed, rGreen, rBlue)
            canvas.drawArc(arcRect, -90f, sweepDeg, true, sectorPaint)

            arcPaint.strokeWidth = strokeW
            arcPaint.color = activeColor
            canvas.drawArc(arcRect, -90f, sweepDeg, false, arcPaint)
        }

        // 5. YouTube Stopwatch Rotating Center Needle / Hand (কাঁটা) from Center Pivot to Perimeter!
        val needleAngleDeg = -90f + sweepDeg
        val needleRad = Math.toRadians(needleAngleDeg.toDouble())
        val cosN = kotlin.math.cos(needleRad).toFloat()
        val sinN = kotlin.math.sin(needleRad).toFloat()
        val needleLen = radius - strokeW * 0.2f
        val tailLen = (radius * 0.22f).coerceAtLeast(3f * dp)

        // Counter-tail + Main Rotating Hand (কাঁটা)
        needlePaint.strokeWidth = (if (compactMode) 2.2f else 1.8f) * dp
        needlePaint.color = activeColor
        canvas.drawLine(
            cx - tailLen * cosN,
            cy - tailLen * sinN,
            cx + needleLen * cosN,
            cy + needleLen * sinN,
            needlePaint
        )

        // Glowing Tip Dot on the perimeter where the stopwatch needle points
        val tipX = cx + needleLen * cosN
        val tipY = cy + needleLen * sinN
        pivotPaint.color = Color.parseColor("#FDFBFF")
        canvas.drawCircle(tipX, tipY, (if (compactMode) 2.6f else 2.1f) * dp, pivotPaint)
        pivotPaint.color = activeColor
        canvas.drawCircle(tipX, tipY, (if (compactMode) 1.6f else 1.3f) * dp, pivotPaint)

        // Center Stopwatch Pivot Hub (কেন্দ্র)
        pivotPaint.color = activeColor
        canvas.drawCircle(cx, cy, (if (compactMode) 3.4f else 2.8f) * dp, pivotPaint)
        pivotPaint.color = Color.parseColor("#070612")
        canvas.drawCircle(cx, cy, (if (compactMode) 1.5f else 1.2f) * dp, pivotPaint)

        // 6. Crisp Auto-Fit Digital Readout with subtle dark pill backdrop so text is 100% readable over the needle
        if (centerText.isNotBlank()) {
            val isRoutineLabel = status == FloatingClockStatus.UPCOMING || status == FloatingClockStatus.UNTIMED
            textPaint.typeface = if (isRoutineLabel) {
                Typeface.DEFAULT_BOLD
            } else {
                Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            }
            textPaint.color = when (status) {
                FloatingClockStatus.OVERDUE,
                FloatingClockStatus.RUNNING_URGENT -> Color.parseColor("#FF66B2")
                FloatingClockStatus.RUNNING_WARNING -> Color.parseColor("#FFE066")
                else -> Color.parseColor("#FDFBFF")
            }

            val sd = resources.displayMetrics.scaledDensity
            val maxTextWidth = radius * 1.54f

            if (isRoutineLabel && centerText.contains(" ") && centerText.length > 7) {
                val words = centerText.split(" ").filter { it.isNotBlank() }
                val splitIdx = (words.size + 1) / 2
                val line1 = words.take(splitIdx).joinToString(" ")
                val line2 = words.drop(splitIdx).joinToString(" ")
                var spSize = if (compactMode) 10.0f else 8.0f
                val minSp = if (compactMode) 6.5f else 5.5f
                textPaint.textSize = spSize * sd
                while (spSize > minSp &&
                    (textPaint.measureText(line1) > maxTextWidth || textPaint.measureText(line2) > maxTextWidth)
                ) {
                    spSize -= 0.5f
                    textPaint.textSize = spSize * sd
                }
                val fm = textPaint.fontMetrics
                val lineGap = (fm.descent - fm.ascent) * 0.92f
                val centerBaseline = cy - (fm.ascent + fm.descent) / 2f
                val maxW = maxOf(textPaint.measureText(line1), textPaint.measureText(line2))
                val pillHalfW = (maxW / 2f + 4f * dp).coerceAtMost(radius * 0.86f)
                val pillHalfH = (lineGap + 3f * dp).coerceAtMost(radius * 0.72f)
                textBackdropPaint.color = Color.argb(175, 7, 6, 18)
                textPillRect.set(cx - pillHalfW, cy - pillHalfH, cx + pillHalfW, cy + pillHalfH)
                canvas.drawRoundRect(textPillRect, 6f * dp, 6f * dp, textBackdropPaint)

                if (line2.isNotBlank()) {
                    canvas.drawText(line1, cx, centerBaseline - lineGap * 0.52f, textPaint)
                    canvas.drawText(line2, cx, centerBaseline + lineGap * 0.52f, textPaint)
                } else {
                    canvas.drawText(line1, cx, centerBaseline, textPaint)
                }
            } else {
                var spSize = when {
                    !compactMode -> 8.8f
                    centerText.length >= 6 -> 10.0f
                    else -> 11.2f
                }
                val minSp = if (compactMode) 6.5f else 5.5f
                textPaint.textSize = spSize * sd
                while (spSize > minSp && textPaint.measureText(centerText) > maxTextWidth) {
                    spSize -= 0.5f
                    textPaint.textSize = spSize * sd
                }
                val fm = textPaint.fontMetrics
                val textW = textPaint.measureText(centerText)
                val textH = fm.descent - fm.ascent
                val pillHalfW = (textW / 2f + 4.5f * dp).coerceAtMost(radius * 0.86f)
                val pillHalfH = (textH / 2f + 1.5f * dp).coerceAtMost(radius * 0.55f)
                textBackdropPaint.color = Color.argb(182, 7, 6, 18)
                textPillRect.set(cx - pillHalfW, cy - pillHalfH, cx + pillHalfW, cy + pillHalfH)
                canvas.drawRoundRect(textPillRect, 50f * dp, 50f * dp, textBackdropPaint)

                val textY = cy - (fm.ascent + fm.descent) / 2f
                canvas.drawText(centerText, cx, textY, textPaint)
            }
        }
    }
}

/**
 * Professional Multi-Window Floating Transparent Clock Service.
 * - Default state: App-Icon sized (~64dp) translucent circular countdown clock + crisp session label.
 * - Live circular countdown arc drains smoothly as your session deadline approaches!
 * - Single tap expands into a compact action card with Session Name, remaining time, & "✓ Done" (vanishes!).
 * - Smooth free dragging with persistent per-window screen coordinates.
 */
class FloatingTaskBoardService : Service() {

    private var windowManager: WindowManager? = null
    private val mainHandler = Handler(Looper.getMainLooper())

    private data class ActiveFloatingWindow(
        val itemId: String,
        val rootView: View,
        val params: WindowManager.LayoutParams,
        val clockRingView: TransparentClockRingView,
        val detailTimeView: TextView?,
        val labelPillView: TextView? = null
    )

    private val activeWindows = LinkedHashMap<String, ActiveFloatingWindow>()
    private var quizPacerController: FloatingQuizPacerController? = null

    private fun resolveCompactPillText(item: FloatingCardItem, snapshot: FloatingClockSnapshot): String {
        return if (snapshot.status == FloatingClockStatus.UPCOMING && item.hasTimerWindow()) {
            FloatingBoardStore.formatClockShort24or12(item.startMinuteOfDay)
        } else {
            item.title
        }
    }

    private val clockTickRunnable = object : Runnable {
        override fun run() {
            try {
                if (activeWindows.isEmpty()) return
                val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager
                val screenOn = pm?.isInteractive != false
                if (!screenOn) {
                    mainHandler.postDelayed(this, 15_000L)
                    return
                }

                val opacity = FloatingBoardStore.glassOpacityPercent.value
                val currentItems = FloatingBoardStore.ensureLoaded(applicationContext).associateBy { it.id }
                var needsFastTick = false

                activeWindows.values.forEach { win ->
                    val item = currentItems[win.itemId] ?: return@forEach
                    val snap = FloatingBoardStore.computeSessionClockSnapshot(item)
                    if (snap.compactText.contains(":") || snap.status == FloatingClockStatus.RUNNING_URGENT) {
                        needsFastTick = true
                    }
                    win.clockRingView.updateClock(snap, item.accentHex, opacity)
                    win.detailTimeView?.text = snap.detailText
                    win.labelPillView?.let { pill ->
                        val nextPill = resolveCompactPillText(item, snap)
                        if (pill.text?.toString() != nextPill) {
                            pill.text = nextPill
                        }
                    }
                }

                val nextDelay = if (needsFastTick) 1000L else 5000L
                mainHandler.postDelayed(this, nextDelay)
            } catch (_: Throwable) {
                mainHandler.postDelayed(this, 5000L)
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(Context.WINDOW_SERVICE) as? WindowManager
        createNotificationChannel()
        quizPacerController = FloatingQuizPacerController(
            context = this,
            windowManager = windowManager,
            onStateChanged = { refreshNotificationOrStopIfIdle() }
        )
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_HIDE_ALL -> {
                FloatingBoardStore.setBoardActiveFlag(applicationContext, false)
                QuizPacerStore.stopAndHide()
                removeAllFloatingWindows()
                quizPacerController?.hideImmediate()
                stopSelfCleanly()
                return START_NOT_STICKY
            }
            ACTION_STOP_QUIZ_PACER -> {
                QuizPacerStore.stopAndHide()
                quizPacerController?.hideImmediate()
                refreshNotificationOrStopIfIdle()
                return START_NOT_STICKY
            }
            ACTION_LAUNCH_QUIZ_PACER -> {
                startOrUpdateForegroundNotification(activeWindows.size)
                if (!Settings.canDrawOverlays(applicationContext)) {
                    Toast.makeText(
                        applicationContext,
                        "⚠️ Allow Display Over Apps permission to show Floating Quiz Timer!",
                        Toast.LENGTH_LONG
                    ).show()
                    QuizPacerStore.stopAndHide()
                    refreshNotificationOrStopIfIdle()
                    return START_NOT_STICKY
                }
                quizPacerController?.showOrSync()
                return START_STICKY
            }
            ACTION_RESTACK_ALL -> {
                val activeCount = FloatingBoardStore.getActiveFloatingItems(applicationContext).size.coerceAtLeast(1)
                startOrUpdateForegroundNotification(activeCount)
                FloatingBoardStore.resetAllWindowPositions(applicationContext)
                syncAllFloatingWindows(forceRecreate = true)
            }
            else -> {
                val activeCount = FloatingBoardStore.getActiveFloatingItems(applicationContext).size.coerceAtLeast(1)
                startOrUpdateForegroundNotification(activeCount)
                if (!Settings.canDrawOverlays(applicationContext)) {
                    Toast.makeText(
                        applicationContext,
                        "⚠️ Allow Display Over Apps permission to show Floating Clocks!",
                        Toast.LENGTH_LONG
                    ).show()
                    FloatingBoardStore.setBoardActiveFlag(applicationContext, false)
                    refreshNotificationOrStopIfIdle()
                    return START_NOT_STICKY
                }
                FloatingBoardStore.setBoardActiveFlag(applicationContext, true)
                syncAllFloatingWindows(forceRecreate = false)
                if (QuizPacerStore.state.value.isFloatingVisible) {
                    quizPacerController?.showOrSync()
                }
            }
        }
        return START_STICKY
    }

    private fun syncAllFloatingWindows(forceRecreate: Boolean) {
        mainHandler.post {
            try {
                val desiredItems = FloatingBoardStore.getActiveFloatingItems(applicationContext)
                if (desiredItems.isEmpty()) {
                    removeAllFloatingWindows()
                    FloatingBoardStore.setBoardActiveFlag(applicationContext, false)
                    Toast.makeText(
                        applicationContext,
                        "✨ No pending floating sessions — all completed!",
                        Toast.LENGTH_SHORT
                    ).show()
                    refreshNotificationOrStopIfIdle()
                    return@post
                }

                startOrUpdateForegroundNotification(desiredItems.size)

                val desiredIds = desiredItems.map { it.id }.toSet()
                val toRemove = activeWindows.keys.filter { it !in desiredIds || forceRecreate }
                toRemove.forEach { removeSingleWindowImmediate(it) }

                val dm = resources.displayMetrics
                val screenW = dm.widthPixels
                val screenH = dm.heightPixels
                val dp = dm.density
                val opacity = FloatingBoardStore.glassOpacityPercent.value

                desiredItems.forEachIndexed { index, item ->
                    if (activeWindows.containsKey(item.id)) {
                        removeSingleWindowImmediate(item.id)
                    }
                    addFloatingWindowForItem(item, index, screenW, screenH, dp, opacity)
                }

                mainHandler.removeCallbacks(clockTickRunnable)
                mainHandler.postDelayed(clockTickRunnable, 1000L)
            } catch (_: Throwable) {
            }
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun addFloatingWindowForItem(
        item: FloatingCardItem,
        stackIndex: Int,
        screenW: Int,
        screenH: Int,
        dp: Float,
        opacityPercent: Int
    ) {
        val wm = windowManager ?: return
        val overlayType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val widthPx = if (item.isExpanded) {
            (184f * dp).toInt().coerceAtMost((screenW * 0.56f).toInt())
        } else {
            (72f * dp).toInt() // True App-Icon Size!
        }

        // Arrange app-icon sized clocks cleanly along the right edge in a tidy vertical column!
        val col = stackIndex / 5
        val row = stackIndex % 5
        val defaultX = (screenW - (86f * dp).toInt() - (col * (78f * dp).toInt())).coerceAtLeast((10f * dp).toInt())
        val defaultY = (110f * dp).toInt() + (row * (92f * dp).toInt())
        val safeMaxX = (screenW - (72f * dp).toInt()).coerceAtLeast(0)
        val safeMaxY = (screenH - (130f * dp).toInt()).coerceAtLeast((100f * dp).toInt())

        val initialX = if (item.posX >= 0) item.posX.coerceIn(0, safeMaxX) else defaultX
        val initialY = if (item.posY >= 0) item.posY.coerceIn((42f * dp).toInt(), safeMaxY) else defaultY.coerceIn((54f * dp).toInt(), safeMaxY)

        val params = WindowManager.LayoutParams(
            widthPx,
            WindowManager.LayoutParams.WRAP_CONTENT,
            overlayType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = initialX
            y = initialY
        }

        val snapshot = FloatingBoardStore.computeSessionClockSnapshot(item)
        val built = if (item.isExpanded) {
            val res = buildExpandedMiniCard(item, snapshot, opacityPercent, dp, params)
            Triple(res.first, res.second, Pair(res.third, null as TextView?))
        } else {
            buildAppIconClockView(item, snapshot, opacityPercent, dp, params)
        }

        val rootView = built.first
        rootView.alpha = 0f
        rootView.scaleX = 0.85f
        rootView.scaleY = 0.85f

        try {
            wm.addView(rootView, params)
            activeWindows[item.id] = ActiveFloatingWindow(
                itemId = item.id,
                rootView = rootView,
                params = params,
                clockRingView = built.second,
                detailTimeView = built.third.first,
                labelPillView = built.third.second
            )
            rootView.animate()
                .alpha(1f)
                .scaleX(1f)
                .scaleY(1f)
                .setDuration(180L)
                .start()
        } catch (_: Throwable) {
        }
    }

    /**
     * App-Icon Sized Transparent Circular Countdown Clock (~62dp circle + tiny crisp session/time pill below).
     * Single tap expands into the mini action popup with ✓ Done button.
     */
    @SuppressLint("ClickableViewAccessibility")
    private fun buildAppIconClockView(
        item: FloatingCardItem,
        snapshot: FloatingClockSnapshot,
        opacityPercent: Int,
        dp: Float,
        params: WindowManager.LayoutParams
    ): Triple<View, TransparentClockRingView, Pair<TextView?, TextView?>> {
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding((2f * dp).toInt(), (2f * dp).toInt(), (2f * dp).toInt(), (2f * dp).toInt())
        }

        val clockSizePx = (62f * dp).toInt()
        val clockRing = TransparentClockRingView(
            context = this,
            baseAccentColor = item.accentHex,
            glassAlphaPercent = opacityPercent,
            compactMode = true
        ).apply {
            layoutParams = LinearLayout.LayoutParams(clockSizePx, clockSizePx)
            updateClock(snapshot, item.accentHex, opacityPercent)
        }
        container.addView(clockRing)

        // Crisp mini app-icon-style pill directly under the transparent clock
        // Shows start time (e.g. "8:00p") while routine name is inside the clock when UPCOMING, then switches to routine name when RUNNING.
        val labelPill = TextView(this).apply {
            text = resolveCompactPillText(item, snapshot)
            setTextColor(Color.parseColor("#FDFBFF"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 9.5f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            setPadding((6f * dp).toInt(), (1.5f * dp).toInt(), (6f * dp).toInt(), (1.5f * dp).toInt())
            val labelBgAlpha = ((opacityPercent / 100f) * 235f).toInt().coerceIn(70, 225)
            background = GradientDrawable().apply {
                setColor(Color.argb(labelBgAlpha, 11, 9, 24))
                cornerRadius = 50f * dp
                setStroke((0.8f * dp).toInt().coerceAtLeast(1), applyAlpha(item.accentHex, 0.55f))
            }
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = (2f * dp).toInt()
            }
        }
        container.addView(labelPill)

        attachDragListener(container, item.id, params) {
            SoundEngine.playAnimeTap()
            FloatingBoardStore.setWindowExpanded(applicationContext, item.id, true)
            syncAllFloatingWindows(forceRecreate = false)
        }
        return Triple(container, clockRing, Pair(null, labelPill))
    }

    /**
     * Compact Expanded Popup Card (~184dp) shown when user taps the App-Icon Clock:
     * Shows live mini clock ring, Session Name, exact countdown/deadline, ✓ Done (vanish!), & Shrink/Hide.
     */
    @SuppressLint("ClickableViewAccessibility")
    private fun buildExpandedMiniCard(
        item: FloatingCardItem,
        snapshot: FloatingClockSnapshot,
        opacityPercent: Int,
        dp: Float,
        params: WindowManager.LayoutParams
    ): Triple<View, TransparentClockRingView, TextView?> {
        val bgAlpha = (((opacityPercent + 24).coerceAtMost(92) / 100f) * 255f).toInt().coerceIn(115, 242)
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            val p = (9f * dp).toInt()
            setPadding(p, p, p, p)
            background = GradientDrawable().apply {
                setColor(Color.argb(bgAlpha, 15, 12, 32))
                cornerRadius = 16f * dp
                setStroke((1.3f * dp).toInt().coerceAtLeast(2), applyAlpha(item.accentHex, 0.80f))
            }
            elevation = 12f * dp
        }

        // Row 1: Mini Clock Ring + Session Name + Collapse (−)
        val headerRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }

        val miniRing = TransparentClockRingView(
            context = this,
            baseAccentColor = item.accentHex,
            glassAlphaPercent = opacityPercent,
            compactMode = false
        ).apply {
            val sz = (36f * dp).toInt()
            layoutParams = LinearLayout.LayoutParams(sz, sz).apply {
                marginEnd = (7f * dp).toInt()
            }
            updateClock(snapshot, item.accentHex, opacityPercent)
        }
        headerRow.addView(miniRing)

        val textCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }

        val titleView = TextView(this).apply {
            text = item.title
            setTextColor(Color.parseColor("#FDFBFF"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            typeface = Typeface.DEFAULT_BOLD
            maxLines = 2
            ellipsize = TextUtils.TruncateAt.END
        }
        textCol.addView(titleView)

        val detailTimeView = TextView(this).apply {
            text = snapshot.detailText
            setTextColor(item.accentHex)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 9.2f)
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }
        textCol.addView(detailTimeView)
        headerRow.addView(textCol)

        val shrinkBtn = TextView(this).apply {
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
                marginStart = (5f * dp).toInt()
            }
            setOnClickListener {
                SoundEngine.playAnimeTap()
                FloatingBoardStore.setWindowExpanded(applicationContext, item.id, false)
                syncAllFloatingWindows(forceRecreate = false)
            }
        }
        headerRow.addView(shrinkBtn)
        card.addView(headerRow)

        // Row 2: Action Buttons (Hide ×  +  ✓ Done to vanish!)
        val actionRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = (7f * dp).toInt()
            }
        }

        val hideBtn = TextView(this).apply {
            text = "Hide"
            setTextColor(Color.parseColor("#B5A8D9"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding((9f * dp).toInt(), (4f * dp).toInt(), (9f * dp).toInt(), (4f * dp).toInt())
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#241E4A"))
                cornerRadius = 50f * dp
            }
            setOnClickListener {
                SoundEngine.playAnimeTap()
                FloatingBoardStore.togglePinToFloat(applicationContext, item.id)
                animateOutAndRemove(item.id, showDoneToast = false)
            }
        }
        actionRow.addView(hideBtn)

        val spacer = View(this).apply {
            layoutParams = LinearLayout.LayoutParams(0, 1, 1f)
        }
        actionRow.addView(spacer)

        val doneBtn = TextView(this).apply {
            text = "✓ Done"
            setTextColor(Color.parseColor("#070612"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding((12f * dp).toInt(), (4.5f * dp).toInt(), (12f * dp).toInt(), (4.5f * dp).toInt())
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#00F59B"))
                cornerRadius = 50f * dp
            }
            setOnClickListener {
                handleCompleteAndVanish(item)
            }
        }
        actionRow.addView(doneBtn)
        card.addView(actionRow)

        attachDragListener(card, item.id, params) {
            SoundEngine.playAnimeTap()
            FloatingBoardStore.setWindowExpanded(applicationContext, item.id, false)
            syncAllFloatingWindows(forceRecreate = false)
        }
        return Triple(card, miniRing, detailTimeView)
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun attachDragListener(
        targetView: View,
        itemId: String,
        params: WindowManager.LayoutParams,
        onTap: (() -> Unit)?
    ) {
        val touchSlopPx = (8f * resources.displayMetrics.density).toInt()
        val dm = resources.displayMetrics
        val maxX = (dm.widthPixels - (58f * dm.density).toInt()).coerceAtLeast(0)
        val maxY = (dm.heightPixels - (84f * dm.density).toInt()).coerceAtLeast(0)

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
                        FloatingBoardStore.updateWindowPosition(applicationContext, itemId, params.x, params.y)
                    } else if (event.actionMasked == MotionEvent.ACTION_UP) {
                        onTap?.invoke()
                    }
                    true
                }
                else -> false
            }
        }
    }

    private fun handleCompleteAndVanish(item: FloatingCardItem) {
        SoundEngine.playAnimeQuestClear()
        FloatingBoardStore.markItemCompleted(applicationContext, item.id)
        animateOutAndRemove(item.id, showDoneToast = true, completedTitle = item.title)
    }

    private fun animateOutAndRemove(
        itemId: String,
        showDoneToast: Boolean,
        completedTitle: String = ""
    ) {
        val win = activeWindows[itemId]
        if (win == null) {
            checkRemainingWindowsAndUpdateNotification()
            return
        }
        win.rootView.animate()
            .alpha(0f)
            .scaleX(0.6f)
            .scaleY(0.6f)
            .setDuration(200L)
            .withEndAction {
                removeSingleWindowImmediate(itemId)
                if (showDoneToast) {
                    Toast.makeText(
                        applicationContext,
                        "✅ Done: $completedTitle",
                        Toast.LENGTH_SHORT
                    ).show()
                }
                checkRemainingWindowsAndUpdateNotification()
            }
            .start()
    }

    private fun checkRemainingWindowsAndUpdateNotification() {
        val remaining = activeWindows.size
        if (remaining == 0) {
            mainHandler.removeCallbacks(clockTickRunnable)
            FloatingBoardStore.setBoardActiveFlag(applicationContext, false)
            Toast.makeText(
                applicationContext,
                "🎉 All floating sessions completed!",
                Toast.LENGTH_SHORT
            ).show()
            refreshNotificationOrStopIfIdle()
        } else {
            startOrUpdateForegroundNotification(remaining)
        }
    }

    private fun refreshNotificationOrStopIfIdle() {
        val clocksActive = activeWindows.size
        val quizActive = QuizPacerStore.state.value.isFloatingVisible
        if (clocksActive == 0 && !quizActive) {
            stopSelfCleanly()
        } else {
            startOrUpdateForegroundNotification(clocksActive)
        }
    }

    private fun removeSingleWindowImmediate(itemId: String) {
        val win = activeWindows.remove(itemId) ?: return
        runCatching {
            windowManager?.removeViewImmediate(win.rootView)
        }
    }

    private fun removeAllFloatingWindows() {
        mainHandler.removeCallbacks(clockTickRunnable)
        val keys = activeWindows.keys.toList()
        keys.forEach { removeSingleWindowImmediate(it) }
    }

    private fun startOrUpdateForegroundNotification(activeCount: Int) {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPending = PendingIntent.getActivity(
            this,
            9101,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val hideIntent = Intent(this, FloatingTaskBoardService::class.java).apply {
            action = ACTION_HIDE_ALL
        }
        val hidePending = PendingIntent.getService(
            this,
            9102,
            hideIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val quizState = QuizPacerStore.state.value
        val titleText = when {
            quizState.isFloatingVisible && activeCount > 0 ->
                "⚡ Quiz Q ${quizState.currentQuestionNumber}/${quizState.config.totalQuestions} + $activeCount Clocks"
            quizState.isFloatingVisible ->
                "⚡ Quiz Timer • Q ${quizState.currentQuestionNumber}/${quizState.config.totalQuestions} (${quizState.config.secondsPerQuestion}s/Q)"
            else ->
                "⏱️ Coramin Floating Clocks • $activeCount active"
        }
        val bodyText = if (quizState.isFloatingVisible) {
            "Done: ${quizState.completedQuestions}/${quizState.config.totalQuestions} • Tap floating timer for Pause/Next"
        } else {
            "Tap any clock to view & mark ✓ Done • Drag anywhere"
        }

        val notification: Notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(titleText)
            .setContentText(bodyText)
            .setOngoing(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(openPending)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Hide All", hidePending)
            .build()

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
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Floating Task & Study Clocks",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Keeps your app-icon sized transparent study countdown clocks floating over other apps."
                setShowBadge(false)
            }
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            nm?.createNotificationChannel(channel)
        }
    }

    private fun stopSelfCleanly() {
        mainHandler.removeCallbacks(clockTickRunnable)
        runCatching { stopForeground(STOP_FOREGROUND_REMOVE) }
        stopSelf()
    }

    private fun applyAlpha(color: Int, alphaFraction: Float): Int {
        val alpha = (255 * alphaFraction).toInt().coerceIn(0, 255)
        return (color and 0x00FFFFFF) or (alpha shl 24)
    }

    override fun onDestroy() {
        removeAllFloatingWindows()
        quizPacerController?.hideImmediate()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val CHANNEL_ID = "coramin_floating_board_channel"
        const val NOTIFICATION_ID = 5799
        const val ACTION_SHOW_OR_SYNC = "com.example.floating.ACTION_SHOW_OR_SYNC"
        const val ACTION_HIDE_ALL = "com.example.floating.ACTION_HIDE_ALL"
        const val ACTION_RESTACK_ALL = "com.example.floating.ACTION_RESTACK_ALL"
        const val ACTION_LAUNCH_QUIZ_PACER = "com.example.floating.ACTION_LAUNCH_QUIZ_PACER"
        const val ACTION_STOP_QUIZ_PACER = "com.example.floating.ACTION_STOP_QUIZ_PACER"

        fun launchOrSync(context: Context) {
            try {
                val intent = Intent(context.applicationContext, FloatingTaskBoardService::class.java).apply {
                    action = ACTION_SHOW_OR_SYNC
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.applicationContext.startForegroundService(intent)
                } else {
                    context.applicationContext.startService(intent)
                }
            } catch (_: Throwable) {
            }
        }

        fun launchQuizPacer(context: Context) {
            try {
                val intent = Intent(context.applicationContext, FloatingTaskBoardService::class.java).apply {
                    action = ACTION_LAUNCH_QUIZ_PACER
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.applicationContext.startForegroundService(intent)
                } else {
                    context.applicationContext.startService(intent)
                }
            } catch (_: Throwable) {
            }
        }

        fun stopQuizPacer(context: Context) {
            QuizPacerStore.stopAndHide()
            try {
                val intent = Intent(context.applicationContext, FloatingTaskBoardService::class.java).apply {
                    action = ACTION_STOP_QUIZ_PACER
                }
                context.applicationContext.startService(intent)
            } catch (_: Throwable) {
            }
        }

        fun restackAll(context: Context) {
            try {
                val intent = Intent(context.applicationContext, FloatingTaskBoardService::class.java).apply {
                    action = ACTION_RESTACK_ALL
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.applicationContext.startForegroundService(intent)
                } else {
                    context.applicationContext.startService(intent)
                }
            } catch (_: Throwable) {
            }
        }

        fun hideAll(context: Context) {
            FloatingBoardStore.setBoardActiveFlag(context.applicationContext, false)
            QuizPacerStore.stopAndHide()
            try {
                val intent = Intent(context.applicationContext, FloatingTaskBoardService::class.java).apply {
                    action = ACTION_HIDE_ALL
                }
                context.applicationContext.startService(intent)
            } catch (_: Throwable) {
            }
        }
    }
}
