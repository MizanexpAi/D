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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.audio.FocusSoundMode
import com.example.audio.SoundEngine
import com.example.ui.theme.BorderHairline
import com.example.ui.theme.BunkerSurface
import com.example.ui.theme.ElevatedBunker
import com.example.ui.theme.FreeCyan
import com.example.ui.theme.FreeGreen
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.RoyalViolet
import com.example.ui.theme.SteelSlate
import com.example.ui.theme.TerminalWhite
import com.example.ui.theme.WarningAmber
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

/**
 * Minimalist, high-contrast cyber Deep Focus Audio Player card that synthesizes
 * low-fi brown/white ambient noise and stereo binaural beats (40Hz Gamma / 14Hz Beta)
 * to assist during 57/3 study cycles.
 */
@Composable
fun DeepFocusAudioPlayerCard(
    is57mLockActive: Boolean,
    modifier: Modifier = Modifier
) {
    val isPlaying by SoundEngine.isFocusAmbiencePlaying.collectAsStateWithLifecycle()
    val selectedMode by SoundEngine.selectedSoundMode.collectAsStateWithLifecycle()
    val volume by SoundEngine.volumeLevel.collectAsStateWithLifecycle()
    val autoSync by SoundEngine.autoSyncWith57_3Cycle.collectAsStateWithLifecycle()

    val activeAccent = when (selectedMode) {
        FocusSoundMode.GAMMA_40HZ -> FreeCyan
        FocusSoundMode.BETA_14HZ -> FreeGreen
        FocusSoundMode.LOFI_BROWN_NOISE -> WarningAmber
        FocusSoundMode.CYBER_WHITE_RAIN -> RoyalViolet
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("deep_focus_audio_player_card"),
        color = ObsidianBlack,
        shape = RoundedCornerShape(24.dp),
        shadowElevation = 8.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            activeAccent.copy(alpha = if (isPlaying) 0.16f else 0.06f),
                            BunkerSurface,
                            ObsidianBlack
                        )
                    )
                )
                .border(
                    width = 1.5.dp,
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            activeAccent.copy(alpha = if (isPlaying) 0.85f else 0.35f),
                            RoyalViolet.copy(alpha = 0.45f)
                        )
                    ),
                    shape = RoundedCornerShape(24.dp)
                )
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Minimalist High-Contrast Header + Play/Pause Cyber Orb
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(activeAccent.copy(alpha = 0.16f))
                            .border(1.dp, activeAccent.copy(alpha = 0.5f), RoundedCornerShape(14.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Headphones,
                            contentDescription = null,
                            tint = activeAccent,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Deep Focus Audio",
                                style = MaterialTheme.typography.titleSmall,
                                color = TerminalWhite,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Surface(
                                color = activeAccent.copy(alpha = 0.18f),
                                shape = RoundedCornerShape(50)
                            ) {
                                Text(
                                    text = selectedMode.badge,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = activeAccent,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 10.sp,
                                    softWrap = false,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = selectedMode.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = SteelSlate,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                // High-Contrast Play / Pause Orb Button
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(
                            if (isPlaying) activeAccent else ElevatedBunker
                        )
                        .border(
                            width = 2.dp,
                            color = activeAccent,
                            shape = CircleShape
                        )
                        .clickable { SoundEngine.toggleFocusAmbience() }
                        .testTag("btn_deep_focus_play_pause"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (isPlaying) "Pause Focus Audio" else "Play Focus Audio",
                        tint = if (isPlaying) ObsidianBlack else activeAccent,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }

            // 2. Live Animated Cyber Spectrum Visualizer
            DeepFocusWaveformVisualizer(
                isPlaying = isPlaying,
                accentColor = activeAccent,
                mode = selectedMode
            )

            // 3. 4 Soundscape Selector Pills (Binaural Beats & Lo-Fi Ambient Noise)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FocusSoundMode.entries.forEach { mode ->
                    val isSelected = selectedMode == mode
                    val modeColor = when (mode) {
                        FocusSoundMode.GAMMA_40HZ -> FreeCyan
                        FocusSoundMode.BETA_14HZ -> FreeGreen
                        FocusSoundMode.LOFI_BROWN_NOISE -> WarningAmber
                        FocusSoundMode.CYBER_WHITE_RAIN -> RoyalViolet
                    }

                    Surface(
                        color = if (isSelected) modeColor.copy(alpha = 0.2f) else ElevatedBunker.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .border(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) modeColor else BorderHairline,
                                shape = RoundedCornerShape(14.dp)
                            )
                            .clickable { SoundEngine.selectSoundMode(mode, autoPlay = true) }
                            .testTag("sound_mode_chip_${mode.name}")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = mode.title,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isSelected) TerminalWhite else SteelSlate,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            )
                            Text(
                                text = mode.badge,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isSelected) modeColor else SteelSlate.copy(alpha = 0.7f),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // 4. Minimalist Volume Slider + 57/3 Cycle Sync Bar
            Surface(
                color = ObsidianBlack.copy(alpha = 0.65f),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = "Volume",
                            tint = activeAccent,
                            modifier = Modifier.size(18.dp)
                        )
                        Slider(
                            value = volume,
                            onValueChange = { SoundEngine.setVolume(it) },
                            valueRange = 0.05f..1.0f,
                            colors = SliderDefaults.colors(
                                thumbColor = activeAccent,
                                activeTrackColor = activeAccent,
                                inactiveTrackColor = ElevatedBunker
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(26.dp)
                                .testTag("slider_deep_focus_volume")
                        )
                        Text(
                            text = "${(volume * 100).toInt()}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = TerminalWhite,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Sync,
                                contentDescription = null,
                                tint = if (autoSync) FreeGreen else SteelSlate,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = if (is57mLockActive)
                                    "57/3 Cycle Sync • Active for 57m Focus"
                                else
                                    "57/3 Cycle Sync • Softened for 3m Break",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (autoSync) FreeGreen else SteelSlate
                            )
                        }

                        Switch(
                            checked = autoSync,
                            onCheckedChange = { SoundEngine.setAutoSyncWithCycle(it) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = ObsidianBlack,
                                checkedTrackColor = FreeGreen
                            ),
                            modifier = Modifier.testTag("switch_audio_cycle_sync")
                        )
                    }
                }
            }
        }
    }
}

/**
 * Compact Minimalist Deep Focus Audio Bar for the PDF Reader screen so students can
 * toggle Binaural Beats or Lo-Fi Brown Noise without leaving their book.
 */
@Composable
fun DeepFocusMiniPlayerBar(
    onOpenFullAudioModal: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isPlaying by SoundEngine.isFocusAmbiencePlaying.collectAsStateWithLifecycle()
    val selectedMode by SoundEngine.selectedSoundMode.collectAsStateWithLifecycle()

    val accentColor = when (selectedMode) {
        FocusSoundMode.GAMMA_40HZ -> FreeCyan
        FocusSoundMode.BETA_14HZ -> FreeGreen
        FocusSoundMode.LOFI_BROWN_NOISE -> WarningAmber
        FocusSoundMode.CYBER_WHITE_RAIN -> RoyalViolet
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("deep_focus_mini_player_bar"),
        color = BunkerSurface,
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .border(
                    width = 1.dp,
                    color = if (isPlaying) accentColor.copy(alpha = 0.6f) else BorderHairline,
                    shape = RoundedCornerShape(16.dp)
                )
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .clickable { onOpenFullAudioModal() }
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(
                            if (isPlaying) accentColor else ElevatedBunker
                        )
                        .clickable { SoundEngine.toggleFocusAmbience() }
                        .testTag("btn_mini_audio_toggle"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = "Toggle Focus Audio",
                        tint = if (isPlaying) ObsidianBlack else accentColor,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = selectedMode.title,
                            style = MaterialTheme.typography.labelLarge,
                            color = TerminalWhite,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (isPlaying) "• PLAYING" else "• READY",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isPlaying) FreeGreen else SteelSlate,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = "Tap to switch Binaural Beats or Lo-Fi White Noise",
                        style = MaterialTheme.typography.labelSmall,
                        color = SteelSlate,
                        fontSize = 10.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Quick Mode Cycle Pill
            Surface(
                color = accentColor.copy(alpha = 0.16f),
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable {
                        val modes = FocusSoundMode.entries
                        val nextIdx = (modes.indexOf(selectedMode) + 1) % modes.size
                        SoundEngine.selectSoundMode(modes[nextIdx], autoPlay = true)
                    }
                    .testTag("btn_mini_cycle_sound_mode")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.GraphicEq,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = selectedMode.badge,
                        style = MaterialTheme.typography.labelSmall,
                        color = accentColor,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun DeepFocusWaveformVisualizer(
    isPlaying: Boolean,
    accentColor: Color,
    mode: FocusSoundMode
) {
    val infiniteTransition = rememberInfiniteTransition(label = "focusWave")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wavePhase"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(64.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(ObsidianBlack.copy(alpha = 0.85f))
            .border(1.dp, BorderHairline.copy(alpha = 0.7f), RoundedCornerShape(16.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val barCount = 32
            val totalWidth = size.width
            val totalHeight = size.height
            val slotWidth = totalWidth / barCount
            val barWidth = (slotWidth * 0.58f).coerceAtLeast(3.dp.toPx())

            for (i in 0 until barCount) {
                val normX = i.toFloat() / barCount.toFloat()
                val harmonic = when (mode) {
                    FocusSoundMode.GAMMA_40HZ -> sin(normX * PI * 4 + phase.toDouble())
                    FocusSoundMode.BETA_14HZ -> sin(normX * PI * 2.5 + phase.toDouble())
                    FocusSoundMode.LOFI_BROWN_NOISE -> sin(normX * PI * 1.5 + phase.toDouble() * 0.7) * 0.7
                    FocusSoundMode.CYBER_WHITE_RAIN -> sin(i * 1.7 + phase.toDouble() * 1.4)
                }
                val centerWeight = 1f - abs(normX - 0.5f) * 1.4f
                val amplitude = if (isPlaying) {
                    (0.22f + 0.75f * abs(harmonic).toFloat() * centerWeight.coerceIn(0.25f, 1f))
                        .coerceIn(0.15f, 1f)
                } else {
                    0.12f
                }

                val barHeight = totalHeight * amplitude
                val topY = (totalHeight - barHeight) / 2f
                val x = i * slotWidth + (slotWidth - barWidth) / 2f

                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            accentColor,
                            RoyalViolet.copy(alpha = 0.75f)
                        ),
                        startY = topY,
                        endY = topY + barHeight
                    ),
                    topLeft = Offset(x, topY),
                    size = Size(barWidth, barHeight),
                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                )
            }
        }
    }
}

@Composable
fun DeepFocusAudioDialog(
    is57mLockActive: Boolean,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .clip(RoundedCornerShape(26.dp))
                .background(ObsidianBlack)
                .border(1.5.dp, FreeCyan.copy(alpha = 0.5f), RoundedCornerShape(26.dp))
                .padding(16.dp)
                .testTag("deep_focus_audio_dialog"),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Deep Focus Soundscape Player",
                    style = MaterialTheme.typography.titleMedium,
                    color = TerminalWhite,
                    fontWeight = FontWeight.Bold
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("btn_close_deep_focus_dialog")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close Audio Player",
                        tint = SteelSlate
                    )
                }
            }

            DeepFocusAudioPlayerCard(is57mLockActive = is57mLockActive)
        }
    }
}
