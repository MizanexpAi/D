package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.SoundEngine
import com.example.ui.theme.BorderHairline
import com.example.ui.theme.BunkerSurface
import com.example.ui.theme.ElevatedBunker
import com.example.ui.theme.FreeCyan
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.RoyalViolet
import com.example.ui.theme.SteelSlate
import com.example.ui.theme.TerminalWhite
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Custom Vector-Drawn Anime Emblems (replaces generic emojis with bespoke animated anime sigils).
 */
enum class AnimeEmblemType {
    CRIMSON_SEAL,
    KATANA_RAID,
    AEGIS_SHIELD,
    SPIRIT_FLAME,
    GRIMOIRE_RUNE,
    SOUND_WAVE
}

/**
 * Draws a live 60FPS animated vector anime crest emblem with zero emojis.
 */
@Composable
fun AnimeVectorSigil(
    type: AnimeEmblemType,
    accentColor: Color,
    modifier: Modifier = Modifier.size(18.dp)
) {
    val infiniteTransition = rememberInfiniteTransition(label = "anime_sigil_anim")
    val spinDeg by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 7200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sigil_spin"
    )
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.72f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "sigil_pulse"
    )

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f
        val r = (size.minDimension / 2f) * 0.86f

        when (type) {
            AnimeEmblemType.CRIMSON_SEAL -> {
                // Original Concentric Circular Ring Seal (NO hexagram star — pure concentric rings + glowing core)
                rotate(spinDeg) {
                    drawCircle(
                        color = accentColor.copy(alpha = 0.30f),
                        radius = r,
                        center = Offset(cx, cy),
                        style = Stroke(width = 1.4.dp.toPx())
                    )
                    drawCircle(
                        color = accentColor,
                        radius = r * 0.64f,
                        center = Offset(cx, cy),
                        style = Stroke(width = 1.6.dp.toPx())
                    )
                }
                drawCircle(color = TerminalWhite, radius = 2.4.dp.toPx() * pulse, center = Offset(cx, cy))
            }

            AnimeEmblemType.KATANA_RAID -> {
                // Original Glowing Circular Ring + Diagonal Katana Slash (zero stars)
                drawCircle(
                    color = accentColor.copy(alpha = 0.28f * pulse),
                    radius = r * 0.85f,
                    center = Offset(cx, cy),
                    style = Stroke(width = 1.4.dp.toPx())
                )
                drawLine(
                    color = TerminalWhite,
                    start = Offset(w * 0.16f, h * 0.84f),
                    end = Offset(w * 0.84f, h * 0.16f),
                    strokeWidth = 2.6.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = accentColor,
                    start = Offset(w * 0.30f, h * 0.56f),
                    end = Offset(w * 0.44f, h * 0.70f),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            AnimeEmblemType.AEGIS_SHIELD -> {
                // Clean Shield Crest + Inner Core
                val shield = Path().apply {
                    moveTo(cx, h * 0.10f)
                    lineTo(w * 0.86f, h * 0.26f)
                    lineTo(w * 0.78f, h * 0.66f)
                    lineTo(cx, h * 0.92f)
                    lineTo(w * 0.22f, h * 0.66f)
                    lineTo(w * 0.14f, h * 0.26f)
                    close()
                }
                drawPath(shield, color = accentColor.copy(alpha = 0.28f * pulse))
                drawPath(shield, color = accentColor, style = Stroke(width = 1.6.dp.toPx()))
                drawCircle(
                    color = TerminalWhite,
                    radius = r * (0.20f + 0.06f * pulse),
                    center = Offset(cx, cy)
                )
            }

            AnimeEmblemType.SPIRIT_FLAME -> {
                // Original Spirit Flame Aura
                val tipY = h * (0.06f + 0.08f * (1f - pulse))
                val flame = Path().apply {
                    moveTo(cx, tipY)
                    cubicTo(w * 0.90f, h * 0.35f, w * 0.84f, h * 0.78f, cx, h * 0.90f)
                    cubicTo(w * 0.16f, h * 0.78f, w * 0.10f, h * 0.35f, cx, tipY)
                    close()
                }
                drawPath(flame, color = accentColor.copy(alpha = 0.34f * pulse))
                drawPath(flame, color = accentColor, style = Stroke(width = 1.6.dp.toPx()))
                drawCircle(
                    color = TerminalWhite,
                    radius = r * (0.22f + 0.08f * pulse),
                    center = Offset(cx, h * 0.62f)
                )
            }

            AnimeEmblemType.GRIMOIRE_RUNE -> {
                // Original Rotating Crystal Diamond + Core Dot (zero stars)
                rotate(spinDeg * 0.6f) {
                    val diamond = Path().apply {
                        moveTo(cx, cy - r * 0.88f)
                        lineTo(cx + r * 0.88f, cy)
                        lineTo(cx, cy + r * 0.88f)
                        lineTo(cx - r * 0.88f, cy)
                        close()
                    }
                    drawPath(diamond, color = accentColor.copy(alpha = 0.26f * pulse))
                    drawPath(diamond, color = accentColor, style = Stroke(width = 1.5.dp.toPx()))
                }
                drawCircle(color = TerminalWhite, radius = 2.dp.toPx(), center = Offset(cx, cy))
            }

            AnimeEmblemType.SOUND_WAVE -> {
                // Live Oscillating Harmonic Resonance Wave Bars
                val baseHeights = floatArrayOf(0.38f, 0.75f, 0.95f, 0.68f, 0.42f)
                val step = w / 6f
                val phaseRad = (spinDeg * PI / 180.0) * 3.0
                for (i in baseHeights.indices) {
                    val x = step * (i + 1)
                    val waveMod = 0.65f + 0.35f * sin(phaseRad + i * 1.1).toFloat()
                    val barHalf = (h * baseHeights[i] * waveMod).coerceIn(h * 0.18f, h * 0.95f) / 2f
                    drawLine(
                        color = if (i == 2) TerminalWhite else accentColor,
                        start = Offset(x, cy - barHalf),
                        end = Offset(x, cy + barHalf),
                        strokeWidth = 2.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }
        }
    }
}

@Composable
fun AnimeVectorSigil(
    emblem: AnimeEmblemType,
    tint: Color,
    modifier: Modifier = Modifier.size(18.dp),
    glowAlpha: Float = 1f
) {
    AnimeVectorSigil(
        type = emblem,
        accentColor = tint.copy(alpha = glowAlpha),
        modifier = modifier
    )
}

/**
 * Nothing OS / Teenage Engineering Dot-Matrix & Swiss Crosshair Grid Overlay for Hardware Modules.
 */
@Composable
fun AnimeFloatingParticlesOverlay(
    accentColor: Color,
    secondaryColor: Color = RoyalViolet,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "te_matrix_scan")
    val scanPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "matrix_scan"
    )

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val step = 14.dp.toPx()
        val cols = (w / step).toInt().coerceAtLeast(1)
        val rows = (h / step).toInt().coerceAtLeast(1)
        val activeRow = (scanPhase * rows).toInt()

        // Subtle Nothing OS Dot-Matrix Background Array
        for (r in 1 until rows) {
            for (c in 1 until cols) {
                val dx = c * step
                val dy = r * step
                val isScanLine = (r == activeRow) && (c % 3 == 0)
                drawCircle(
                    color = if (isScanLine) accentColor.copy(alpha = 0.42f) else TerminalWhite.copy(alpha = 0.07f),
                    radius = if (isScanLine) 1.5.dp.toPx() else 0.9.dp.toPx(),
                    center = Offset(dx, dy)
                )
            }
        }
    }
}

/**
 * Teenage Engineering / Nothing OS Industrial Hardware Action Key with crisp 1px Swiss bezel,
 * status LED dot, and tactile mechanical press response.
 */
@Composable
fun AnimeArtActionButton(
    title: String,
    @DrawableRes artRes: Int,
    accentColor: Color,
    emblem: AnimeEmblemType,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    height: Dp = 44.dp,
    playSealSound: Boolean = false
) {
    AnimeArtActionButton(
        text = title,
        artResId = artRes,
        emblemType = emblem,
        accentColor = accentColor,
        onClick = onClick,
        modifier = modifier,
        subtitle = subtitle,
        height = height,
        playSealSound = playSealSound
    )
}

@Composable
fun AnimeArtActionButton(
    text: String,
    @DrawableRes artResId: Int,
    emblemType: AnimeEmblemType,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    height: Dp = 44.dp,
    playSealSound: Boolean = false
) {
    val shape = RoundedCornerShape(8.dp)
    val coroutineScope = rememberCoroutineScope()
    val slashBurst = remember { Animatable(0f) }

    val burstVal = slashBurst.value
    val pressScale = if (burstVal > 0.01f && burstVal < 0.35f) {
        1f - 0.035f * (burstVal / 0.35f)
    } else if (burstVal >= 0.35f) {
        0.965f + 0.035f * ((burstVal - 0.35f) / 0.65f)
    } else {
        1f
    }

    Surface(
        color = ElevatedBunker,
        shape = shape,
        shadowElevation = 0.dp,
        modifier = modifier
            .height(height)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .clip(shape)
            .border(
                width = 1.dp,
                color = BorderHairline,
                shape = shape
            )
            .clickable {
                if (playSealSound) {
                    SoundEngine.playAnimeSealEngage()
                } else {
                    SoundEngine.playAnimeTap()
                }
                coroutineScope.launch {
                    slashBurst.snapTo(0.02f)
                    slashBurst.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing)
                    )
                    slashBurst.snapTo(0f)
                }
                onClick()
            }
    ) {
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            // Left Vertical Hardware LED Accent Bar (Teenage Engineering Physical Key style)
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .width(3.5.dp)
                    .height(height)
                    .background(accentColor)
            )

            // Subtle Dot-Matrix Grid inside keycap
            Canvas(modifier = Modifier.matchParentSize()) {
                val step = 10.dp.toPx()
                val cols = (size.width / step).toInt()
                val rows = (size.height / step).toInt()
                for (r in 1..rows) {
                    for (c in 1..cols) {
                        drawCircle(
                            color = TerminalWhite.copy(alpha = 0.04f),
                            radius = 0.7.dp.toPx(),
                            center = Offset(c * step, r * step)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(ObsidianBlack)
                            .border(1.dp, BorderHairline, RoundedCornerShape(5.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        AnimeVectorSigil(
                            type = emblemType,
                            accentColor = accentColor,
                            modifier = Modifier.size(13.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Column(horizontalAlignment = Alignment.Start) {
                        Text(
                            text = text.uppercase(),
                            fontFamily = JetBrainsMonoFontFamily,
                            color = TerminalWhite,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 11.sp,
                            letterSpacing = 0.4.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!subtitle.isNullOrBlank()) {
                            Text(
                                text = subtitle.uppercase(),
                                fontFamily = JetBrainsMonoFontFamily,
                                color = SteelSlate,
                                fontWeight = FontWeight.Bold,
                                fontSize = 8.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // Active Hardware LED Indicator Dot
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(accentColor)
                )
            }
        }
    }
}

/**
 * Teenage Engineering OP-M1 Beveled Anodized Aluminum Hardware Module container
 * used across Insights, Habits, Blocker, and Journal screens.
 */
@Composable
fun AnimeSystemWindowCard(
    modifier: Modifier = Modifier,
    accentColor: Color = FreeCyan,
    secondaryColor: Color = RoyalViolet,
    content: @Composable BoxScope.() -> Unit
) {
    TeHardwareChassisPanel(
        modifier = modifier,
        showRedLed = true,
        ledColor = com.example.ui.theme.TeSignalRed,
        content = content
    )
}

/**
 * Clean Section Header with optional leading icon, `ⓘ` info toggle, and rounded status pill.
 */
@Composable
fun ProfessionalSectionHeader(
    title: String,
    infoText: String,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    accentColor: Color = FreeCyan,
    badgeText: String? = null,
    badgeColor: Color = FreeCyan,
    onHeaderClick: (() -> Unit)? = null,
    trailingContent: (@Composable () -> Unit)? = null
) {
    var showInfo by remember { mutableStateOf(false) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (onHeaderClick != null) {
                        Modifier.clickable { onHeaderClick() }
                    } else {
                        Modifier
                    }
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                if (leadingIcon != null) {
                    Icon(
                        imageVector = leadingIcon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = TerminalWhite,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(if (showInfo) accentColor.copy(alpha = 0.22f) else ElevatedBunker)
                        .border(
                            width = 1.dp,
                            color = if (showInfo) accentColor else BorderHairline,
                            shape = CircleShape
                        )
                        .clickable { showInfo = !showInfo },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Info,
                        contentDescription = "Info Details",
                        tint = if (showInfo) accentColor else SteelSlate,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (!badgeText.isNullOrBlank()) {
                    Surface(
                        color = badgeColor.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelSmall,
                            color = badgeColor,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            softWrap = false,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                }
                trailingContent?.invoke()
            }
        }

        AnimatedVisibility(visible = showInfo) {
            Surface(
                color = ObsidianBlack.copy(alpha = 0.75f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, accentColor.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
            ) {
                Text(
                    text = infoText,
                    style = MaterialTheme.typography.bodySmall,
                    color = TerminalWhite.copy(alpha = 0.9f),
                    lineHeight = 17.sp,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                )
            }
        }
    }
}
