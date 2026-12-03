package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

private val Chassis = Color(0xFF0B0B0C)
private val Grid = Color(0xFF262628)
private val Module = Color(0xFF151517)
private val Rim = Color(0xFF2F2F32)
private val Cream = Color(0xFFEAE5D9)
private val Ink = Color(0xFF0E0E10)
private val Red = Color(0xFFE03127)
private val Recess = Color(0xFF080809)
private val Unlit = Color(0xFF1E1E21)

/** Full-screen chassis grid with subtle plus-shaped registration marks at every crossing. */
@Composable
fun TeWireframeBackground(
    modifier: Modifier = Modifier,
    content: @Composable androidx.compose.foundation.layout.BoxScope.() -> Unit = {}
) {
    Box(modifier = modifier.fillMaxSize().background(Chassis), content = content) {
        Canvas(Modifier.fillMaxSize()) {
            val step = 48.dp.toPx()
            val lineWidth = 1.dp.toPx()
            val arm = 2.dp.toPx()
            var x = 0f
            while (x <= size.width) {
                drawLine(Grid, Offset(x, 0f), Offset(x, size.height), lineWidth)
                x += step
            }
            var y = 0f
            while (y <= size.height) {
                drawLine(Grid, Offset(0f, y), Offset(size.width, y), lineWidth)
                y += step
            }
            var crossX = 0f
            while (crossX <= size.width) {
                var crossY = 0f
                while (crossY <= size.height) {
                    drawLine(Grid.copy(alpha = 0.8f), Offset(crossX - arm, crossY), Offset(crossX + arm, crossY), lineWidth)
                    drawLine(Grid.copy(alpha = 0.8f), Offset(crossX, crossY - arm), Offset(crossX, crossY + arm), lineWidth)
                    crossY += step
                }
                crossX += step
            }
        }
    }
}

private val DotGlyphs: Map<Char, List<String>> = buildMap {
    put('0', listOf("01110", "10001", "10011", "10101", "11001", "10001", "01110"))
    put('1', listOf("00100", "01100", "00100", "00100", "00100", "00100", "01110"))
    put('2', listOf("01110", "10001", "00001", "00010", "00100", "01000", "11111"))
    put('3', listOf("11110", "00001", "00001", "01110", "00001", "00001", "11110"))
    put('4', listOf("00010", "00110", "01010", "10010", "11111", "00010", "00010"))
    put('5', listOf("11111", "10000", "10000", "11110", "00001", "00001", "11110"))
    put('6', listOf("01110", "10000", "10000", "11110", "10001", "10001", "01110"))
    put('7', listOf("11111", "00001", "00010", "00100", "01000", "01000", "01000"))
    put('8', listOf("01110", "10001", "10001", "01110", "10001", "10001", "01110"))
    put('9', listOf("01110", "10001", "10001", "01111", "00001", "00001", "01110"))
    put(':', listOf("00000", "00100", "00100", "00000", "00100", "00100", "00000"))
    put('A', listOf("01110", "10001", "10001", "11111", "10001", "10001", "10001"))
    put('B', listOf("11110", "10001", "10001", "11110", "10001", "10001", "11110"))
    put('C', listOf("01111", "10000", "10000", "10000", "10000", "10000", "01111"))
    put('D', listOf("11110", "10001", "10001", "10001", "10001", "10001", "11110"))
    put('E', listOf("11111", "10000", "10000", "11110", "10000", "10000", "11111"))
    put('F', listOf("11111", "10000", "10000", "11110", "10000", "10000", "10000"))
    put('G', listOf("01111", "10000", "10000", "10111", "10001", "10001", "01111"))
    put('H', listOf("10001", "10001", "10001", "11111", "10001", "10001", "10001"))
    put('I', listOf("01110", "00100", "00100", "00100", "00100", "00100", "01110"))
    put('J', listOf("00111", "00010", "00010", "00010", "00010", "10010", "01100"))
    put('K', listOf("10001", "10010", "10100", "11000", "10100", "10010", "10001"))
    put('L', listOf("10000", "10000", "10000", "10000", "10000", "10000", "11111"))
    put('M', listOf("10001", "11011", "10101", "10101", "10001", "10001", "10001"))
    put('N', listOf("10001", "11001", "10101", "10011", "10001", "10001", "10001"))
    put('O', listOf("01110", "10001", "10001", "10001", "10001", "10001", "01110"))
    put('P', listOf("11110", "10001", "10001", "11110", "10000", "10000", "10000"))
    put('Q', listOf("01110", "10001", "10001", "10001", "10101", "10010", "01101"))
    put('R', listOf("11110", "10001", "10001", "11110", "10100", "10010", "10001"))
    put('S', listOf("01111", "10000", "10000", "01110", "00001", "00001", "11110"))
    put('T', listOf("11111", "00100", "00100", "00100", "00100", "00100", "00100"))
    put('U', listOf("10001", "10001", "10001", "10001", "10001", "10001", "01110"))
    put('V', listOf("10001", "10001", "10001", "10001", "10001", "01010", "00100"))
    put('W', listOf("10001", "10001", "10001", "10101", "10101", "10101", "01010"))
    put('X', listOf("10001", "10001", "01010", "00100", "01010", "10001", "10001"))
    put('Y', listOf("10001", "10001", "01010", "00100", "00100", "00100", "00100"))
    put('Z', listOf("11111", "00001", "00010", "00100", "01000", "10000", "11111"))
}

/** Character display using circular 5x7 LEDs; unsupported characters render as blank cells. */
@Composable
fun DotMatrixText(
    text: String,
    modifier: Modifier = Modifier,
    dotColor: Color = Cream,
    unlitColor: Color = Unlit,
    dotSize: Dp = 3.dp,
    dotSpacing: Dp = 2.dp,
    characterSpacing: Dp = 4.dp
) {
    Canvas(modifier = modifier.height(25.dp).fillMaxWidth()) {
        if (text.isEmpty()) return@Canvas
        val requestedDot = dotSize.toPx()
        val spacing = dotSpacing.toPx()
        val charGap = characterSpacing.toPx()
        val widthPerChar = requestedDot * 5 + spacing * 4
        val heightPerChar = requestedDot * 7 + spacing * 6
        val totalWidth = text.length * widthPerChar + (text.length - 1).coerceAtLeast(0) * charGap
        val scale = min(1f, min(size.width / totalWidth.coerceAtLeast(1f), size.height / heightPerChar.coerceAtLeast(1f)))
        val dot = requestedDot * scale
        val gap = spacing * scale
        val charStep = widthPerChar * scale + charGap * scale
        val matrixWidth = text.length * widthPerChar * scale + (text.length - 1).coerceAtLeast(0) * charGap * scale
        val left = (size.width - matrixWidth) / 2f
        val top = (size.height - heightPerChar * scale) / 2f
        val radius = dot / 2f
        text.forEachIndexed { index, char ->
            val glyph = DotGlyphs[char.uppercaseChar()]
            for (row in 0 until 7) for (col in 0 until 5) {
                val cx = left + index * charStep + col * (dot + gap) + radius
                val cy = top + row * (dot + gap) + radius
                val lit = glyph?.get(row)?.get(col) == '1'
                drawCircle(if (lit) dotColor else unlitColor, radius, Offset(cx, cy))
            }
        }
    }
}

/** Drag left/right to rotate through a 270-degree calibrated range. */
@Composable
fun TeRotaryKnob(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    knobSize: Dp = 88.dp
) {
    Box(
        modifier = modifier.size(knobSize)
            .pointerInput(Unit) {
                detectHorizontalDragGestures { change, dragAmount ->
                    change.consume()
                    onValueChange((value + dragAmount / (size.width.coerceAtLeast(1) * 1.5f)).coerceIn(0f, 1f))
                }
            }
            .pointerInput(Unit) {
                detectTapGestures { tap ->
                    val normalized = (tap.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                    onValueChange(normalized)
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val radius = size.minDimension * 0.34f
            val tickInner = radius + 5.dp.toPx()
            val tickOuter = radius + 10.dp.toPx()
            for (i in 0 until 24) {
                val angle = (i * 15f - 225f) * (PI / 180f).toFloat()
                val major = i % 6 == 0
                val inner = if (major) tickInner - 1.dp.toPx() else tickInner
                drawLine(
                    color = if (i / 23f <= value.coerceIn(0f, 1f)) Cream.copy(alpha = 0.9f) else Rim,
                    start = Offset(center.x + cos(angle) * inner, center.y + sin(angle) * inner),
                    end = Offset(center.x + cos(angle) * tickOuter, center.y + sin(angle) * tickOuter),
                    strokeWidth = if (major) 1.5.dp.toPx() else 1.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
            drawCircle(Color.Black.copy(alpha = 0.65f), radius, Offset(center.x, center.y + 2.dp.toPx()))
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF77797B), Color(0xFF393A3D), Color(0xFF171719)),
                    center = Offset(center.x - radius * 0.35f, center.y - radius * 0.38f),
                    radius = radius * 1.65f
                ),
                radius = radius,
                center = center
            )
            drawCircle(Rim, radius, center, style = Stroke(width = 1.dp.toPx()))
            val angle = (-225f + 270f * value.coerceIn(0f, 1f)) * (PI / 180f).toFloat()
            val start = Offset(center.x + cos(angle) * radius * 0.32f, center.y + sin(angle) * radius * 0.32f)
            val end = Offset(center.x + cos(angle) * radius * 0.82f, center.y + sin(angle) * radius * 0.82f)
            drawLine(Red.copy(alpha = 0.28f), start, end, strokeWidth = 6.dp.toPx(), cap = StrokeCap.Round)
            drawLine(Red, start, end, strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
        }
    }
}

/** Recessed two-state hardware switch with a red active-state LED. */
@Composable
fun TeHardwareToggle(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    width: Dp = 54.dp,
    height: Dp = 26.dp
) {
    Box(
        modifier = modifier.size(width, height)
            .clip(RoundedCornerShape(6.dp))
            .background(Recess)
            .clickable { onCheckedChange(!checked) },
        contentAlignment = Alignment.CenterStart
    ) {
        Canvas(Modifier.fillMaxSize()) {
            drawRoundRect(Rim.copy(alpha = 0.75f), style = Stroke(1.dp.toPx()), cornerRadius = androidx.compose.ui.geometry.CornerRadius(6.dp.toPx()))
            val thumbW = size.width * 0.43f
            val thumbH = size.height * 0.72f
            val left = if (checked) size.width - thumbW - 2.dp.toPx() else 2.dp.toPx()
            val top = (size.height - thumbH) / 2f
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(Color(0xFF77797B), Color(0xFF333437), Color(0xFF202022)), top, top + thumbH),
                topLeft = Offset(left, top), size = Size(thumbW, thumbH),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(4.dp.toPx())
            )
            for (i in 0..3) {
                val x = left + thumbW * (0.25f + i * 0.16f)
                drawLine(Color.Black.copy(alpha = 0.65f), Offset(x, top + 3.dp.toPx()), Offset(x, top + thumbH - 3.dp.toPx()), 0.7.dp.toPx())
            }
            drawCircle(if (checked) Red else Unlit, 2.dp.toPx(), Offset(size.width - 4.dp.toPx(), 4.dp.toPx()))
        }
    }
}

/** Recessed horizontal track with a knurled metallic thumb and active red LED. */
@Composable
fun TeKnurledSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 36.dp
) {
    Box(
        modifier = modifier.fillMaxWidth().height(height)
            .pointerInput(Unit) {
                detectTapGestures { point -> onValueChange((point.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)) }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    onValueChange((change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f))
                }
            }
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val cy = size.height / 2f
            val pad = 12.dp.toPx()
            val trackLeft = pad
            val trackWidth = (size.width - 2 * pad).coerceAtLeast(1f)
            drawRoundRect(Recess, Offset(trackLeft, cy - 4.dp.toPx()), Size(trackWidth, 8.dp.toPx()), androidx.compose.ui.geometry.CornerRadius(4.dp.toPx()))
            drawRoundRect(Rim.copy(alpha = 0.75f), Offset(trackLeft, cy - 4.dp.toPx()), Size(trackWidth, 8.dp.toPx()), androidx.compose.ui.geometry.CornerRadius(4.dp.toPx()), style = Stroke(1.dp.toPx()))
            val thumbW = 26.dp.toPx()
            val thumbH = 25.dp.toPx()
            val left = (trackLeft + trackWidth * value.coerceIn(0f, 1f) - thumbW / 2f).coerceIn(0f, size.width - thumbW)
            val top = cy - thumbH / 2f
            drawRoundRect(Color.Black.copy(alpha = 0.65f), Offset(left + 1.dp.toPx(), top + 1.5.dp.toPx()), Size(thumbW, thumbH), androidx.compose.ui.geometry.CornerRadius(4.dp.toPx()))
            drawRoundRect(
                brush = Brush.horizontalGradient(listOf(Color(0xFF77797B), Color(0xFF3A3B3E), Color(0xFF252527)), left, left + thumbW),
                topLeft = Offset(left, top), size = Size(thumbW, thumbH),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(4.dp.toPx())
            )
            drawRoundRect(Rim, Offset(left, top), Size(thumbW, thumbH), androidx.compose.ui.geometry.CornerRadius(4.dp.toPx()), style = Stroke(1.dp.toPx()))
            for (i in 0..4) {
                val x = left + thumbW * (0.22f + i * 0.14f)
                drawLine(Color.Black.copy(alpha = 0.65f), Offset(x, top + 5.dp.toPx()), Offset(x, top + thumbH - 5.dp.toPx()), 0.8.dp.toPx())
            }
            drawCircle(Red, 2.dp.toPx(), Offset(size.width - 4.dp.toPx(), 4.dp.toPx()))
        }
    }
}

/** Hexagonal spider-web radar chart. Values are normalized to 0..1. */
@Composable
fun TeRadarChart(
    values: List<Float>,
    modifier: Modifier = Modifier,
    levels: Int = 4
) {
    Canvas(modifier = modifier.size(220.dp)) {
        val count = values.size
        if (count < 3) return@Canvas
        val center = Offset(size.width / 2f, size.height / 2f)
        val radius = size.minDimension * 0.42f
        fun vertex(index: Int, scale: Float): Offset {
            val angle = (-90.0 + index * 360.0 / count) * PI / 180.0
            return Offset(center.x + (cos(angle) * radius * scale).toFloat(), center.y + (sin(angle) * radius * scale).toFloat())
        }
        for (level in 1..levels.coerceAtLeast(1)) {
            val scale = level.toFloat() / levels.coerceAtLeast(1)
            val path = Path().apply {
                for (i in 0 until count) {
                    val p = vertex(i, scale)
                    if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y)
                }
                close()
            }
            drawPath(path, Grid, style = Stroke(width = 1.dp.toPx()))
        }
        for (i in 0 until count) drawLine(Grid, center, vertex(i, 1f), 1.dp.toPx())
        val plot = Path().apply {
            for (i in 0 until count) {
                val p = vertex(i, values[i].coerceIn(0f, 1f))
                if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y)
            }
            close()
        }
        drawPath(plot, Cream.copy(alpha = 0.2f))
        drawPath(plot, Cream.copy(alpha = 0.72f), style = Stroke(width = 1.5.dp.toPx()))
        for (i in 0 until count) drawCircle(Red, 3.dp.toPx(), vertex(i, values[i].coerceIn(0f, 1f)))
    }
}
