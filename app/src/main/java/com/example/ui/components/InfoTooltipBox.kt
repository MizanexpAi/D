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
import androidx.compose.ui.geometry.Offset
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
                // Rotating Arcane Magic Seal Circle + Hexagram + Pulsing Core Lock
                drawCircle(
                    color = accentColor.copy(alpha = 0.25f * pulse),
                    radius = r * (0.92f + 0.12f * pulse),
                    center = Offset(cx, cy)
                )
                rotate(degrees = spinDeg, pivot = Offset(cx, cy)) {
                    drawCircle(
                        color = accentColor,
                        radius = r,
                        center = Offset(cx, cy),
                        style = Stroke(width = 1.6.dp.toPx())
                    )
                    val star = Path()
                    for (i in 0 until 6) {
                        val angle = (-PI / 2.0) + (2.0 * PI * i / 6.0)
                        val px = cx + (r * 0.78f * cos(angle)).toFloat()
                        val py = cy + (r * 0.78f * sin(angle)).toFloat()
                        if (i == 0) star.moveTo(px, py) else star.lineTo(px, py)
                    }
                    star.close()
                    drawPath(star, color = accentColor.copy(alpha = 0.90f), style = Stroke(width = 1.2.dp.toPx()))
                }
                drawCircle(color = TerminalWhite, radius = r * (0.20f + 0.08f * pulse), center = Offset(cx, cy))
            }

            AnimeEmblemType.KATANA_RAID -> {
                // Diagonal Anime Katana Slash + Crossguard + Traveling Blade Glint Spark
                drawCircle(
                    color = accentColor.copy(alpha = 0.38f * pulse),
                    radius = r * pulse,
                    center = Offset(cx, cy),
                    style = Stroke(width = 1.2.dp.toPx())
                )
                drawLine(
                    color = TerminalWhite,
                    start = Offset(w * 0.16f, h * 0.84f),
                    end = Offset(w * 0.86f, h * 0.14f),
                    strokeWidth = 2.2.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = accentColor,
                    start = Offset(w * 0.26f, h * 0.56f),
                    end = Offset(w * 0.48f, h * 0.78f),
                    strokeWidth = 1.8.dp.toPx(),
                    cap = StrokeCap.Round
                )
                val sparkT = (spinDeg / 360f)
                val sx = w * (0.16f + 0.70f * sparkT)
                val sy = h * (0.84f - 0.70f * sparkT)
                drawCircle(
                    color = TerminalWhite,
                    radius = 2.2.dp.toPx() * pulse,
                    center = Offset(sx, sy)
                )
            }

            AnimeEmblemType.AEGIS_SHIELD -> {
                // Anime Barrier Crest Shield + Pulsing Inner Diamond Core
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
                val coreScale = 0.85f + 0.20f * pulse
                val core = Path().apply {
                    moveTo(cx, cy - h * 0.20f * coreScale)
                    lineTo(cx + w * 0.16f * coreScale, cy)
                    lineTo(cx, cy + h * 0.20f * coreScale)
                    lineTo(cx - w * 0.16f * coreScale, cy)
                    close()
                }
                drawPath(core, color = TerminalWhite)
            }

            AnimeEmblemType.SPIRIT_FLAME -> {
                // Living Flickering Anime Awakening Spirit Flame Crest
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
                // Rotating Arcane Grimoire Star Emblem
                rotate(degrees = spinDeg * 0.5f, pivot = Offset(cx, cy)) {
                    val diamond = Path().apply {
                        moveTo(cx, h * 0.10f)
                        lineTo(w * 0.90f, cy)
                        lineTo(cx, h * 0.90f)
                        lineTo(w * 0.10f, cy)
                        close()
                    }
                    drawPath(diamond, color = accentColor, style = Stroke(width = 1.6.dp.toPx()))
                }
                drawCircle(color = TerminalWhite, radius = r * (0.24f + 0.07f * pulse), center = Offset(cx, cy))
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
 * Ambient 60FPS Floating Anime Spirit Embers & Energy Wave Overlay for Hero Banners.
 */
@Composable
fun AnimeFloatingParticlesOverlay(
    accentColor: Color,
    secondaryColor: Color = RoyalViolet,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "hero_particles")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "particle_drift"
    )

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val xSeeds = floatArrayOf(0.08f, 0.19f, 0.31f, 0.44f, 0.57f, 0.69f, 0.81f, 0.92f)
        val ySeeds = floatArrayOf(0.15f, 0.62f, 0.38f, 0.85f, 0.27f, 0.73f, 0.49f, 0.91f)

        for (i in xSeeds.indices) {
            val localP = (phase + ySeeds[i]) % 1f
            val px = w * xSeeds[i] + sin((localP * 2.0 * PI) + i).toFloat() * 10.dp.toPx()
            val py = h * (1f - localP)
            val alpha = sin(localP * PI).toFloat().coerceIn(0f, 1f) * 0.55f
            val color = if (i % 2 == 0) accentColor else secondaryColor
            drawCircle(
                color = color.copy(alpha = alpha),
                radius = (2.2f + (i % 3) * 1.1f).dp.toPx(),
                center = Offset(px, py)
            )
            drawCircle(
                color = TerminalWhite.copy(alpha = alpha * 0.85f),
                radius = 1.1.dp.toPx(),
                center = Offset(px, py)
            )
        }
    }
}

/**
 * Flagship Anime Art Action Button with 60FPS Interactive Katana Slash,
 * Arcane Shockwave Ring Burst, Sweeping Light Glint, and Floating Mana Sparks.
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
    val shape = RoundedCornerShape(12.dp)
    val coroutineScope = rememberCoroutineScope()

    // Interactive On-Tap Katana Slash + Arcane Shockwave Burst (0f -> 1f over 450ms)
    val slashBurst = remember { Animatable(0f) }

    // Continuous 60FPS Ambient Sweeping Light Glint + Breathing Aura
    val infiniteTransition = rememberInfiniteTransition(label = "anime_btn_fx")
    val glintSweep by infiniteTransition.animateFloat(
        initialValue = -0.35f,
        targetValue = 1.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "glint_sweep"
    )
    val auraGlow by infiniteTransition.animateFloat(
        initialValue = 0.55f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "aura_glow"
    )

    val burstVal = slashBurst.value
    val pressScale = if (burstVal > 0.01f && burstVal < 0.35f) {
        1f - 0.045f * (burstVal / 0.35f)
    } else if (burstVal >= 0.35f) {
        0.955f + 0.045f * ((burstVal - 0.35f) / 0.65f)
    } else {
        1f
    }

    Surface(
        color = ObsidianBlack,
        shape = shape,
        shadowElevation = 6.dp,
        modifier = modifier
            .height(height)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .clip(shape)
            .border(
                width = 1.5.dp,
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        accentColor.copy(alpha = auraGlow),
                        TerminalWhite.copy(alpha = 0.45f + 0.35f * auraGlow),
                        accentColor.copy(alpha = auraGlow)
                    )
                ),
                shape = shape
            )
            .clickable {
                if (playSealSound) {
                    SoundEngine.playAnimeSealEngage()
                } else {
                    SoundEngine.playAnimeKatanaRaid()
                }
                coroutineScope.launch {
                    slashBurst.snapTo(0.02f)
                    slashBurst.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(durationMillis = 460, easing = FastOutSlowInEasing)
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
            // 1. Real Anime Artwork Background
            Image(
                painter = painterResource(id = artResId),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )

            // 2. High-Contrast Anime Dark-Glass Vignette
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                ObsidianBlack.copy(alpha = 0.84f),
                                ObsidianBlack.copy(alpha = 0.58f),
                                ObsidianBlack.copy(alpha = 0.84f)
                            )
                        )
                    )
            )

            // 3. 60FPS Animated Katana Light Glint + Floating Mana Motes + On-Tap Slash Shockwave Canvas
            Canvas(modifier = Modifier.matchParentSize()) {
                val w = size.width
                val h = size.height

                // Ambient sweeping diagonal katana light glint
                val glintX = w * glintSweep
                val glintPath = Path().apply {
                    moveTo(glintX - 26.dp.toPx(), h)
                    lineTo(glintX + 4.dp.toPx(), 0f)
                    lineTo(glintX + 24.dp.toPx(), 0f)
                    lineTo(glintX - 6.dp.toPx(), h)
                    close()
                }
                drawPath(
                    path = glintPath,
                    color = accentColor.copy(alpha = 0.16f * auraGlow)
                )

                // Ambient floating mana sparks inside button
                val sparkOffsets = floatArrayOf(0.18f, 0.48f, 0.78f)
                for (i in sparkOffsets.indices) {
                    val sx = w * sparkOffsets[i]
                    val sy = h * (((glintSweep + i * 0.33f).mod(1f)))
                    drawCircle(
                        color = accentColor.copy(alpha = 0.38f * auraGlow),
                        radius = 1.6.dp.toPx(),
                        center = Offset(sx, h - sy)
                    )
                }

                // Interactive On-Tap Katana Slash + Arcane Shockwave Ring Burst
                if (burstVal > 0.01f) {
                    val fade = (1f - burstVal).coerceIn(0f, 1f)
                    val cx = w / 2f
                    val cy = h / 2f

                    // Expanding arcane shockwave circle
                    drawCircle(
                        color = accentColor.copy(alpha = 0.65f * fade),
                        radius = (w * 0.58f) * burstVal,
                        center = Offset(cx, cy),
                        style = Stroke(width = (3.2f * fade).dp.toPx())
                    )

                    // Diagonal Katana Energy Slash across the button
                    val slashEndProgress = (burstVal * 1.5f).coerceIn(0f, 1f)
                    val slashStartProgress = ((burstVal - 0.25f) * 1.35f).coerceIn(0f, 1f)
                    drawLine(
                        color = TerminalWhite.copy(alpha = fade),
                        start = Offset(w * (0.08f + 0.84f * slashStartProgress), h * (0.88f - 0.76f * slashStartProgress)),
                        end = Offset(w * (0.08f + 0.84f * slashEndProgress), h * (0.88f - 0.76f * slashEndProgress)),
                        strokeWidth = (3.5f * fade).dp.toPx(),
                        cap = StrokeCap.Round
                    )

                    // 8 flying energy sparks from center
                    for (k in 0 until 8) {
                        val angle = (2.0 * PI * k / 8.0) + (burstVal * 0.8)
                        val dist = (size.minDimension * 0.65f) * burstVal
                        val px = cx + (cos(angle) * dist).toFloat()
                        val py = cy + (sin(angle) * dist).toFloat()
                        drawCircle(
                            color = if (k % 2 == 0) TerminalWhite.copy(alpha = fade) else accentColor.copy(alpha = fade),
                            radius = (2.4f * fade).dp.toPx(),
                            center = Offset(px, py)
                        )
                    }
                }
            }

            // Top anime button glass highlight line
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .height(1.5.dp)
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color.Transparent,
                                accentColor.copy(alpha = 0.90f * auraGlow),
                                Color.Transparent
                            )
                        )
                    )
            )

            // 4. Animated Vector Anime Sigil Crest + Crisp Label (Zero Emojis)
            Row(
                modifier = Modifier.padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(ObsidianBlack.copy(alpha = 0.82f))
                        .border(1.dp, accentColor.copy(alpha = 0.85f * auraGlow), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    AnimeVectorSigil(
                        type = emblemType,
                        accentColor = accentColor,
                        modifier = Modifier.size(14.dp)
                    )
                }

                Spacer(modifier = Modifier.width(7.dp))

                Column(horizontalAlignment = Alignment.Start) {
                    Text(
                        text = text,
                        style = MaterialTheme.typography.labelLarge,
                        color = TerminalWhite,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 11.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            fontFamily = JetBrainsMonoFontFamily,
                            color = accentColor,
                            fontWeight = FontWeight.Bold,
                            fontSize = 9.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

/**
 * Clean Rounded Card container used across Insights, Habits, and Journal screens.
 */
@Composable
fun AnimeSystemWindowCard(
    modifier: Modifier = Modifier,
    accentColor: Color = FreeCyan,
    secondaryColor: Color = RoyalViolet,
    content: @Composable BoxScope.() -> Unit
) {
    val shape = RoundedCornerShape(18.dp)
    Surface(
        color = BunkerSurface,
        shape = shape,
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .border(
                width = 1.dp,
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        accentColor.copy(alpha = 0.45f),
                        BorderHairline,
                        secondaryColor.copy(alpha = 0.35f)
                    )
                ),
                shape = shape
            )
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            content()
        }
    }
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
