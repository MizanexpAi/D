package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.DotMatrixFontFamily
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.SteelSlate
import com.example.ui.theme.TeChassisBlack
import com.example.ui.theme.TeCreamKeycap
import com.example.ui.theme.TeCreamKeycapMuted
import com.example.ui.theme.TeKeycapInk
import com.example.ui.theme.TeModuleBottom
import com.example.ui.theme.TeModuleRim
import com.example.ui.theme.TeModuleTop
import com.example.ui.theme.TeRecessedTrack
import com.example.ui.theme.TeSignalRed
import com.example.ui.theme.TeUnlitPad
import com.example.ui.theme.TeWireframeGrid
import com.example.ui.theme.TechMonoFontFamily
import com.example.ui.theme.TerminalWhite
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Architectural Swiss Blueprint Wireframe Grid Background (exact Teenage Engineering OP-M1 backdrop).
 * Draws crisp 1px horizontal and vertical structural lines across the entire viewport behind modules.
 */
@Composable
fun SwissBlueprintGridBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val bgColor = TeChassisBlack
    val isLight = com.example.ui.theme.AppThemeController.isLightMode
    val topAura = com.example.ui.theme.FreeCyan.copy(alpha = if (isLight) 0.08f else 0.14f)
    val sideAura = com.example.ui.theme.FreeGreen.copy(alpha = if (isLight) 0.06f else 0.09f)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bgColor)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            // Soft atmospheric ambient top glow (Opal / Linear style — zero noisy grid lines)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(topAura, Color.Transparent),
                    center = Offset(w * 0.5f, h * 0.12f),
                    radius = w * 0.95f
                ),
                radius = w * 0.95f,
                center = Offset(w * 0.5f, h * 0.12f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(sideAura, Color.Transparent),
                    center = Offset(w * 0.85f, h * 0.55f),
                    radius = w * 0.72f
                ),
                radius = w * 0.72f,
                center = Offset(w * 0.85f, h * 0.55f)
            )
        }
        content()
    }
}

/**
 * Flagship Elevated Matte Glass Card Surface (24.dp organic corners, whisper-thin top specular rim).
 */
@Composable
fun TeHardwareChassisPanel(
    modifier: Modifier = Modifier,
    showRedLed: Boolean = false,
    ledColor: Color = TeSignalRed,
    content: @Composable BoxScope.() -> Unit
) {
    val isLight = com.example.ui.theme.AppThemeController.isLightMode
    val shape = RoundedCornerShape(24.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(TeModuleTop, TeModuleBottom)
                )
            )
            .border(
                width = 0.9.dp,
                brush = Brush.verticalGradient(
                    colors = if (isLight) {
                        listOf(TeModuleRim, TeModuleRim.copy(alpha = 0.65f))
                    } else {
                        listOf(
                            Color.White.copy(alpha = 0.10f),
                            Color.White.copy(alpha = 0.04f),
                            Color.Transparent
                        )
                    }
                ),
                shape = shape
            )
    ) {
        content()
    }
}

/**
 * Subtle Tonal Inset Well for clean scannable stats without heavy box clutter.
 */
@Composable
fun TeOledWell(
    modifier: Modifier = Modifier,
    borderColor: Color = TeModuleRim.copy(alpha = 0.45f),
    content: @Composable BoxScope.() -> Unit
) {
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(TeRecessedTrack.copy(alpha = 0.78f))
            .border(0.8.dp, borderColor, shape),
        content = content
    )
}

/**
 * Flagship Full-Pill Action Button (Pure Crisp White primary pill or matte glass secondary pill).
 */
@Composable
fun TeTactileKeycap(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isPrimary: Boolean = true,
    leadingIcon: ImageVector? = null,
    accentDot: Color? = null,
    height: Dp = 48.dp
) {
    val shape = RoundedCornerShape(50)
    val bg = if (isPrimary) TeCreamKeycap else TeUnlitPad
    val ink = if (isPrimary) TeKeycapInk else TerminalWhite
    val rim = if (isPrimary) Color.Transparent else Color.White.copy(alpha = 0.09f)

    Box(
        modifier = modifier
            .height(height)
            .clip(shape)
            .background(bg)
            .border(0.9.dp, rim, shape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            if (accentDot != null) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(accentDot)
                )
            }
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = ink,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = label,
                fontFamily = com.example.ui.theme.PlusJakartaSansFontFamily,
                color = ink,
                fontWeight = FontWeight.Bold,
                fontSize = 13.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Recessed Pill Hardware Toggle Switch (matches OP-M1 top-right STATUS toggle and ON/OFF panel switches).
 */
@Composable
fun TeHardwarePillSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    width: Dp = 38.dp,
    height: Dp = 18.dp,
    activeLedColor: Color = TeSignalRed
) {
    val pillShape = RoundedCornerShape(50)
    Box(
        modifier = modifier
            .width(width)
            .height(height)
            .clip(pillShape)
            .background(TeRecessedTrack)
            .border(1.dp, TeModuleRim.copy(alpha = 0.75f), pillShape)
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 3.dp, vertical = 2.dp),
        contentAlignment = if (checked) Alignment.CenterEnd else Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .size(height - 5.dp)
                .clip(CircleShape)
                .background(if (checked) TeCreamKeycap else SteelSlate.copy(alpha = 0.7f))
                .border(0.7.dp, Color.Black.copy(alpha = 0.45f), CircleShape)
        )
    }
}

/**
 * Chunky Warm Cream-White Tactile Square Hardware Button (matches NOW PLAYING Pause/Play keys).
 */
@Composable
fun TeCreamHardwareButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 42.dp,
    isActive: Boolean = true
) {
    val shape = RoundedCornerShape(6.dp)
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(if (isActive) TeCreamKeycap else TeUnlitPad)
            .border(
                width = 1.dp,
                color = if (isActive) Color.White.copy(alpha = 0.65f) else TeModuleRim,
                shape = shape
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        // Subtle tactile bottom bevel edge
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(2.5.dp)
                .background(Color.Black.copy(alpha = 0.18f))
        )
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (isActive) TeKeycapInk else TeCreamKeycapMuted,
            modifier = Modifier.size(size * 0.50f)
        )
    }
}

/**
 * Authentic OP-M1 Dot-Matrix Audio / Focus Telemetry Waveform Display.
 * Renders a crisp 32x14 grid of circular LED matrix dots animated smoothly in real time.
 */
@Composable
fun TeDotMatrixWaveformDisplay(
    intensity: Float,
    isAnimated: Boolean,
    modifier: Modifier = Modifier,
    dotColor: Color = TeCreamKeycap,
    peakColor: Color = TeSignalRed
) {
    val infiniteTransition = rememberInfiniteTransition(label = "te_opm1_wave")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_phase"
    )
    val effectivePhase = if (isAnimated) phase else 0.75f

    Canvas(
        modifier = modifier
            .clip(RoundedCornerShape(4.dp))
            .background(Color.Transparent)
    ) {
        val cols = 30
        val rows = 13
        val cellW = size.width / cols
        val cellH = size.height / rows
        val dotRadius = (minOf(cellW, cellH) * 0.34f).coerceIn(1.2f, 3.2f)

        // Pre-shaped harmonic envelope matching the twin-mountain silhouette in OP-M1
        val baseProfile = floatArrayOf(
            0.22f, 0.34f, 0.48f, 0.62f, 0.78f, 0.94f, 0.86f, 0.72f, 0.56f, 0.68f,
            0.54f, 0.44f, 0.66f, 0.80f, 0.72f, 0.52f, 0.42f, 0.56f, 0.68f, 0.82f,
            0.90f, 0.84f, 0.70f, 0.60f, 0.48f, 0.38f, 0.50f, 0.62f, 0.54f, 0.36f
        )

        for (c in 0 until cols) {
            val waveMod = 0.82f + 0.18f * sin(effectivePhase + c * 0.45f)
            val normHeight = (baseProfile[c] * waveMod * (0.55f + 0.45f * intensity)).coerceIn(0.12f, 1.0f)
            val litRows = (normHeight * rows).roundToInt().coerceIn(1, rows)

            for (r in 0 until rows) {
                val rowFromBottom = (rows - 1) - r
                val cx = (c + 0.5f) * cellW
                val cy = (r + 0.5f) * cellH
                val isLit = rowFromBottom < litRows
                if (isLit) {
                    val isPeak = rowFromBottom >= rows - 1 && litRows >= rows
                    drawCircle(
                        color = if (isPeak) peakColor else dotColor.copy(alpha = 0.92f),
                        radius = dotRadius,
                        center = Offset(cx, cy)
                    )
                } else {
                    drawCircle(
                        color = TeUnlitPad.copy(alpha = 0.28f),
                        radius = dotRadius * 0.68f,
                        center = Offset(cx, cy)
                    )
                }
            }
        }
    }
}

/**
 * 3D Tactile Grooved Metallic Vertical Fader Slider (exact right-hand OP-M1 hardware faders).
 * Interactive: tap or drag vertically to adjust [value] in 0f..1f.
 */
@Composable
fun TeVerticalGroovedFader(
    value: Float,
    label: String,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 112.dp
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .width(28.dp)
                .height(height)
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        val next = (1f - (offset.y / size.height.coerceAtLeast(1))).coerceIn(0f, 1f)
                        onValueChange(next)
                    }
                }
                .pointerInput(Unit) {
                    detectVerticalDragGestures { change, _ ->
                        val next = (1f - (change.position.y / size.height.coerceAtLeast(1))).coerceIn(0f, 1f)
                        onValueChange(next)
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width / 2f
                val trackW = 5.dp.toPx()
                val padY = 10.dp.toPx()
                val trackTop = padY
                val trackBottom = size.height - padY
                val trackH = (trackBottom - trackTop).coerceAtLeast(10f)

                // Horizontal calibration ticks along left & right sides
                val tickCount = 12
                for (i in 0..tickCount) {
                    val ty = trackTop + (trackH * i / tickCount)
                    val isMid = i == tickCount / 2 || i == 0 || i == tickCount
                    val tickLen = if (isMid) 5.dp.toPx() else 3.dp.toPx()
                    drawLine(
                        color = SteelSlate.copy(alpha = if (isMid) 0.7f else 0.4f),
                        start = Offset(cx - trackW / 2f - 2.dp.toPx() - tickLen, ty),
                        end = Offset(cx - trackW / 2f - 2.dp.toPx(), ty),
                        strokeWidth = 0.8.dp.toPx()
                    )
                    drawLine(
                        color = SteelSlate.copy(alpha = if (isMid) 0.7f else 0.4f),
                        start = Offset(cx + trackW / 2f + 2.dp.toPx(), ty),
                        end = Offset(cx + trackW / 2f + 2.dp.toPx() + tickLen, ty),
                        strokeWidth = 0.8.dp.toPx()
                    )
                }

                // Recessed dark channel groove
                drawRoundRect(
                    color = TeRecessedTrack,
                    topLeft = Offset(cx - trackW / 2f, trackTop),
                    size = Size(trackW, trackH),
                    cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                )
                drawRoundRect(
                    color = TeModuleRim.copy(alpha = 0.5f),
                    topLeft = Offset(cx - trackW / 2f, trackTop),
                    size = Size(trackW, trackH),
                    cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
                    style = Stroke(width = 0.8.dp.toPx())
                )

                // Tactile 3D Grooved Metallic Fader Cap
                val capW = 20.dp.toPx()
                val capH = 26.dp.toPx()
                val capCy = trackBottom - (value.coerceIn(0f, 1f) * trackH)
                val capTop = (capCy - capH / 2f).coerceIn(0f, size.height - capH)

                // Drop shadow
                drawRoundRect(
                    color = Color.Black.copy(alpha = 0.6f),
                    topLeft = Offset(cx - capW / 2f + 1.dp.toPx(), capTop + 2.dp.toPx()),
                    size = Size(capW, capH),
                    cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                )
                // Metallic cap body
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color(0xFF474A52), Color(0xFF23252A), Color(0xFF33363D)),
                        startY = capTop,
                        endY = capTop + capH
                    ),
                    topLeft = Offset(cx - capW / 2f, capTop),
                    size = Size(capW, capH),
                    cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                )
                drawRoundRect(
                    color = Color(0xFF646872),
                    topLeft = Offset(cx - capW / 2f, capTop),
                    size = Size(capW, capH),
                    cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
                    style = Stroke(width = 0.8.dp.toPx())
                )
                // Tactile grip grooves
                for (g in listOf(-6.dp.toPx(), -3.dp.toPx(), 3.dp.toPx(), 6.dp.toPx())) {
                    drawLine(
                        color = Color.Black.copy(alpha = 0.55f),
                        start = Offset(cx - capW * 0.36f, capTop + capH / 2f + g),
                        end = Offset(cx + capW * 0.36f, capTop + capH / 2f + g),
                        strokeWidth = 1.dp.toPx()
                    )
                }
                // Crisp center cream-white indicator line
                drawLine(
                    color = TeCreamKeycap,
                    start = Offset(cx - capW * 0.42f, capTop + capH / 2f),
                    end = Offset(cx + capW * 0.42f, capTop + capH / 2f),
                    strokeWidth = 1.8.dp.toPx()
                )
            }
        }
        Text(
            text = label.uppercase(),
            fontFamily = TechMonoFontFamily,
            color = SteelSlate,
            fontSize = 8.sp,
            maxLines = 1
        )
    }
}

/**
 * 3D Tactile Grooved Metallic Horizontal Fader Slider (matches OP-M1 bottom-left DIGITAL sliders).
 */
@Composable
fun TeHorizontalGroovedFader(
    value: Float,
    label: String,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        if (label.isNotBlank()) {
            Text(
                text = label.uppercase(),
                fontFamily = TechMonoFontFamily,
                color = SteelSlate,
                fontSize = 8.sp,
                maxLines = 1
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(22.dp)
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        onValueChange((offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f))
                    }
                }
                .pointerInput(Unit) {
                    detectHorizontalDragGestures { change, _ ->
                        onValueChange((change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f))
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cy = size.height / 2f
                val trackH = 6.dp.toPx()
                val padX = 12.dp.toPx()
                val trackLeft = padX
                val trackRight = size.width - padX
                val trackW = (trackRight - trackLeft).coerceAtLeast(10f)

                // Recessed groove
                drawRoundRect(
                    color = TeRecessedTrack,
                    topLeft = Offset(trackLeft, cy - trackH / 2f),
                    size = Size(trackW, trackH),
                    cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                )
                drawRoundRect(
                    color = TeModuleRim.copy(alpha = 0.55f),
                    topLeft = Offset(trackLeft, cy - trackH / 2f),
                    size = Size(trackW, trackH),
                    cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
                    style = Stroke(width = 0.8.dp.toPx())
                )

                // Tactile horizontal metal cap
                val capW = 34.dp.toPx()
                val capH = 16.dp.toPx()
                val capCx = trackLeft + (value.coerceIn(0f, 1f) * trackW)
                val capLeft = (capCx - capW / 2f).coerceIn(0f, size.width - capW)

                drawRoundRect(
                    color = Color.Black.copy(alpha = 0.55f),
                    topLeft = Offset(capLeft + 1.dp.toPx(), cy - capH / 2f + 1.5.dp.toPx()),
                    size = Size(capW, capH),
                    cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                )
                drawRoundRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(Color(0xFF2A2C32), Color(0xFF474B53), Color(0xFF23252A)),
                        startX = capLeft,
                        endX = capLeft + capW
                    ),
                    topLeft = Offset(capLeft, cy - capH / 2f),
                    size = Size(capW, capH),
                    cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                )
                drawRoundRect(
                    color = Color(0xFF666A74),
                    topLeft = Offset(capLeft, cy - capH / 2f),
                    size = Size(capW, capH),
                    cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
                    style = Stroke(width = 0.8.dp.toPx())
                )
                // Vertical grip ribs
                for (dx in listOf(-10.dp.toPx(), -6.dp.toPx(), 6.dp.toPx(), 10.dp.toPx())) {
                    drawLine(
                        color = Color.Black.copy(alpha = 0.55f),
                        start = Offset(capLeft + capW / 2f + dx, cy - capH * 0.34f),
                        end = Offset(capLeft + capW / 2f + dx, cy + capH * 0.34f),
                        strokeWidth = 1.dp.toPx()
                    )
                }
                // Cream-white center indicator bar
                drawLine(
                    color = TeCreamKeycap,
                    start = Offset(capLeft + capW / 2f, cy - capH * 0.42f),
                    end = Offset(capLeft + capW / 2f, cy + capH * 0.42f),
                    strokeWidth = 2.dp.toPx()
                )
            }
        }
    }
}

/**
 * Physical 3D Shaded Tactile Rotary Encoder Knob (matches OP-M1 bottom-right DEC / ROT knobs).
 */
@Composable
fun TeRotaryHardwareKnob(
    fraction: Float,
    leftLabel: String,
    rightLabel: String,
    onTapCycle: () -> Unit,
    modifier: Modifier = Modifier,
    knobSize: Dp = 56.dp,
    accentRingColor: Color = TeCreamKeycap
) {
    Column(
        modifier = modifier.clickable(onClick = onTapCycle),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Canvas(modifier = Modifier.size(knobSize)) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val outerR = size.minDimension / 2f - 2.dp.toPx()
            val ringR = outerR - 4.dp.toPx()
            val bodyR = ringR - 3.5.dp.toPx()

            // 11 Outer Calibration Dots (225 deg sweep from bottom-left to bottom-right)
            for (i in 0..10) {
                val angleDeg = 135f + (i * 27f)
                val rad = Math.toRadians(angleDeg.toDouble())
                val dx = center.x + (outerR * cos(rad)).toFloat()
                val dy = center.y + (outerR * sin(rad)).toFloat()
                val lit = (i / 10f) <= fraction.coerceIn(0f, 1f)
                drawCircle(
                    color = if (lit) TeCreamKeycap else SteelSlate.copy(alpha = 0.42f),
                    radius = if (i == 0 || i == 5 || i == 10) 1.4.dp.toPx() else 1.dp.toPx(),
                    center = Offset(dx, dy)
                )
            }

            // Outer recessed collar arc
            drawArc(
                color = TeRecessedTrack,
                startAngle = 135f,
                sweepAngle = 270f,
                useCenter = false,
                topLeft = Offset(center.x - ringR, center.y - ringR),
                size = Size(ringR * 2f, ringR * 2f),
                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
            )
            // Active glowing collar arc
            drawArc(
                color = accentRingColor,
                startAngle = 135f,
                sweepAngle = 270f * fraction.coerceIn(0.05f, 1f),
                useCenter = false,
                topLeft = Offset(center.x - ringR, center.y - ringR),
                size = Size(ringR * 2f, ringR * 2f),
                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
            )

            // Drop shadow under rotary dial
            drawCircle(
                color = Color.Black.copy(alpha = 0.65f),
                radius = bodyR,
                center = Offset(center.x, center.y + 2.5.dp.toPx())
            )
            // 3D Anodized Knob Cylinder
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF3E4149), Color(0xFF1F2126), Color(0xFF121316)),
                    center = Offset(center.x - bodyR * 0.25f, center.y - bodyR * 0.25f),
                    radius = bodyR * 1.45f
                ),
                radius = bodyR,
                center = center
            )
            drawCircle(
                color = Color(0xFF565A64).copy(alpha = 0.65f),
                radius = bodyR,
                center = center,
                style = Stroke(width = 1.dp.toPx())
            )

            // Crisp White Pointer Notch rotated to [fraction]
            val pointerDeg = 135f + (270f * fraction.coerceIn(0f, 1f))
            val pRad = Math.toRadians(pointerDeg.toDouble())
            val pStart = Offset(
                center.x + (bodyR * 0.28f * cos(pRad)).toFloat(),
                center.y + (bodyR * 0.28f * sin(pRad)).toFloat()
            )
            val pEnd = Offset(
                center.x + (bodyR * 0.88f * cos(pRad)).toFloat(),
                center.y + (bodyR * 0.88f * sin(pRad)).toFloat()
            )
            drawLine(
                color = TeCreamKeycap,
                start = pStart,
                end = pEnd,
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
        Row(
            modifier = Modifier.width(knobSize),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = leftLabel.uppercase(),
                fontFamily = TechMonoFontFamily,
                color = SteelSlate,
                fontSize = 7.5.sp,
                maxLines = 1
            )
            Text(
                text = rightLabel.uppercase(),
                fontFamily = TechMonoFontFamily,
                color = SteelSlate,
                fontSize = 7.5.sp,
                maxLines = 1
            )
        }
    }
}

/**
 * Teenage Engineering Segmented Dot-Matrix Progress Bar (matches NOW PLAYING progress ticks).
 */
@Composable
fun TeDotProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    segments: Int = 28,
    activeColor: Color = TeCreamKeycap
) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(9.dp)
    ) {
        val gap = 2.2.dp.toPx()
        val segW = ((size.width - gap * (segments - 1)) / segments).coerceAtLeast(2f)
        val litCount = (progress.coerceIn(0f, 1f) * segments).roundToInt()

        for (i in 0 until segments) {
            val x = i * (segW + gap)
            drawRoundRect(
                color = if (i < litCount) activeColor else TeUnlitPad,
                topLeft = Offset(x, 0f),
                size = Size(segW, size.height),
                cornerRadius = CornerRadius(1.dp.toPx(), 1.dp.toPx())
            )
        }
    }
}

/**
 * Teenage Engineering Mini 3-Row Dot-Matrix Telemetry Block (matches SYSTEM STATUS bottom-right R00/OP0/MSX grid).
 */
@Composable
fun TeMiniDotMatrixGrid(
    values: List<Float>,
    labels: List<String> = listOf("R00", "OP0", "MSX"),
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        labels.forEachIndexed { rowIdx, lbl ->
            val v = values.getOrElse(rowIdx) { 0.5f }.coerceIn(0.08f, 1f)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    text = lbl,
                    fontFamily = TechMonoFontFamily,
                    color = SteelSlate,
                    fontSize = 7.5.sp,
                    maxLines = 1
                )
                Canvas(
                    modifier = Modifier
                        .width(64.dp)
                        .height(7.dp)
                ) {
                    val cols = 14
                    val rows = 2
                    val cw = size.width / cols
                    val ch = size.height / rows
                    val litCols = (v * cols).roundToInt().coerceIn(1, cols)
                    for (r in 0 until rows) {
                        for (c in 0 until cols) {
                            val isLit = c < litCols && ((c + r + rowIdx) % 5 != 4)
                            drawRect(
                                color = if (isLit) TeCreamKeycap else TeUnlitPad,
                                topLeft = Offset(c * cw + 0.5f, r * ch + 0.5f),
                                size = Size((cw - 1.3f).coerceAtLeast(1f), (ch - 1.3f).coerceAtLeast(1f))
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Teenage Engineering ON/OFF Step-Sequencer Pad Matrix (exact match to Module 2 in screenshot):
 * Tall warm cream-white lit pads & dark charcoal unlit pads + bottom row of micro grey/red LED dots.
 */
@Composable
fun TeStepSequencerPadMatrix(
    totalPads: Int = 20,
    litCount: Int,
    columns: Int = 10,
    litMask: Set<Int>? = null,
    padHeight: Dp = 24.dp,
    onPadTap: (Int) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val rows = ((totalPads + columns - 1) / columns).coerceAtLeast(1)
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        for (r in 0 until rows) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                for (c in 0 until columns) {
                    val padIdx = r * columns + c
                    if (padIdx < totalPads) {
                        val isLit = if (litMask != null) {
                            litMask.contains(padIdx)
                        } else {
                            padIdx < litCount
                        }
                        val padShape = RoundedCornerShape(7.dp)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(padHeight)
                                .clip(padShape)
                                .background(
                                    if (isLit) com.example.ui.theme.FreeGreen
                                    else TeUnlitPad
                                )
                                .border(
                                    0.8.dp,
                                    if (isLit) com.example.ui.theme.FreeGreen.copy(alpha = 0.8f)
                                    else Color.White.copy(alpha = 0.05f),
                                    padShape
                                )
                                .clickable { onPadTap(padIdx + 1) }
                        )
                    } else {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}
