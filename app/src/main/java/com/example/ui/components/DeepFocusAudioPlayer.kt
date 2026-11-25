package com.example.ui.components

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
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.audio.FocusSoundMode
import com.example.audio.SoundEngine
import com.example.ui.theme.BorderHairline
import com.example.ui.theme.BunkerSurface
import com.example.ui.theme.ElevatedBunker
import com.example.ui.theme.FreeCyan
import com.example.ui.theme.FreeGreen
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LockdownRed
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.RoyalViolet
import com.example.ui.theme.SteelSlate
import com.example.ui.theme.TerminalWhite
import com.example.ui.theme.WarningAmber
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

private fun soundModeColor(mode: FocusSoundMode): Color = when (mode) {
    FocusSoundMode.GAMMA_40HZ -> FreeCyan
    FocusSoundMode.BETA_14HZ -> FreeGreen
    FocusSoundMode.THETA_6HZ -> RoyalViolet
    FocusSoundMode.SHRINE_KOTO_ZEN -> WarningAmber
    FocusSoundMode.LOFI_BROWN_NOISE -> WarningAmber
    FocusSoundMode.CYBER_WHITE_RAIN -> FreeCyan
}

private fun soundModeArtRes(mode: FocusSoundMode): Int = when (mode) {
    FocusSoundMode.GAMMA_40HZ -> R.drawable.img_btn_azure_raid_clean_1795603105025
    FocusSoundMode.BETA_14HZ -> R.drawable.img_anime_shield_guardian_1794710545722
    FocusSoundMode.THETA_6HZ -> R.drawable.img_btn_azure_raid_clean_1795603105025
    FocusSoundMode.SHRINE_KOTO_ZEN -> R.drawable.img_anime_habit_sensei_clean_1795603101863
    FocusSoundMode.LOFI_BROWN_NOISE -> R.drawable.img_btn_sound_sanctuary_1794758718074
    FocusSoundMode.CYBER_WHITE_RAIN -> R.drawable.img_anime_hero_banner_1794710543116
}

/**
 * Advanced Multi-Layer Anime Sound Sanctuary & Binaural Synthesizer Card:
 * - 6 Studio-Grade Soundscapes (40Hz Gamma, 14Hz Beta, 6Hz Theta, Night Shrine Koto, Brown Shield, Tokyo Rain)
 * - 3-Layer Real-Time Acoustic Mixer (Binaural/Koto Carrier + Tokyo Rain Layer + 528Hz Solfeggio Sub-Pad)
 * - Polyphonic Stereo Anime RPG Soundboard (Katana Raid, Crimson Seal, Quest Fanfare, Crystal Tap)
 */
@Composable
fun DeepFocusAudioPlayerCard(
    is57mLockActive: Boolean,
    modifier: Modifier = Modifier
) {
    val isPlaying by SoundEngine.isFocusAmbiencePlaying.collectAsStateWithLifecycle()
    val selectedMode by SoundEngine.selectedSoundMode.collectAsStateWithLifecycle()
    val volume by SoundEngine.volumeLevel.collectAsStateWithLifecycle()
    val rainLevel by SoundEngine.rainLayerLevel.collectAsStateWithLifecycle()
    val subPadLevel by SoundEngine.subPadLayerLevel.collectAsStateWithLifecycle()
    val uiSfxEnabled by SoundEngine.uiSfxEnabled.collectAsStateWithLifecycle()
    val autoSync by SoundEngine.autoSyncWith57_3Cycle.collectAsStateWithLifecycle()

    val activeAccent = soundModeColor(selectedMode)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("deep_focus_audio_player_card"),
        color = ObsidianBlack,
        shape = RoundedCornerShape(22.dp),
        shadowElevation = 8.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .border(
                    width = 1.5.dp,
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            activeAccent.copy(alpha = if (isPlaying) 0.90f else 0.45f),
                            RoyalViolet.copy(alpha = 0.65f),
                            WarningAmber.copy(alpha = 0.55f)
                        )
                    ),
                    shape = RoundedCornerShape(22.dp)
                )
        ) {
            // Full-Bleed Anime Sound Sanctuary Key Visual Background
            Image(
                painter = painterResource(id = R.drawable.img_btn_sound_sanctuary_1794758718074),
                contentDescription = "Anime Sound Sanctuary",
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )

            AnimeFloatingParticlesOverlay(
                accentColor = activeAccent,
                secondaryColor = RoyalViolet,
                modifier = Modifier.matchParentSize()
            )

            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                ObsidianBlack.copy(alpha = 0.52f),
                                BunkerSurface.copy(alpha = 0.90f),
                                ObsidianBlack.copy(alpha = 0.97f)
                            )
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // 1. Header + Anime Art Play/Pause Orb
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
                                .size(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .border(1.2.dp, activeAccent, RoundedCornerShape(14.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                painter = painterResource(id = soundModeArtRes(selectedMode)),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.matchParentSize()
                            )
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .background(ObsidianBlack.copy(alpha = 0.55f))
                            )
                            AnimeVectorSigil(
                                type = AnimeEmblemType.SOUND_WAVE,
                                accentColor = activeAccent,
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Astral Sound Sanctuary",
                                style = MaterialTheme.typography.titleMedium,
                                color = TerminalWhite,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(
                                    color = activeAccent.copy(alpha = 0.20f),
                                    shape = RoundedCornerShape(50)
                                ) {
                                    Text(
                                        text = selectedMode.badge,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        color = activeAccent,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 9.sp,
                                        softWrap = false,
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                                Text(
                                    text = selectedMode.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SteelSlate,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    // Art-Backed Play / Pause Orb Button
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .border(
                                width = 2.dp,
                                color = activeAccent,
                                shape = CircleShape
                            )
                            .clickable {
                                SoundEngine.playAnimeTap()
                                SoundEngine.toggleFocusAmbience()
                            }
                            .testTag("btn_deep_focus_play_pause"),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(id = soundModeArtRes(selectedMode)),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.matchParentSize()
                        )
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(
                                    if (isPlaying) activeAccent.copy(alpha = 0.78f)
                                    else ObsidianBlack.copy(alpha = 0.72f)
                                )
                        )
                        Icon(
                            imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = if (isPlaying) "Pause Focus Audio" else "Play Focus Audio",
                            tint = if (isPlaying) ObsidianBlack else TerminalWhite,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }

                // 2. Live Multi-Harmonic Spectrum Visualizer
                DeepFocusWaveformVisualizer(
                    isPlaying = isPlaying,
                    accentColor = activeAccent,
                    mode = selectedMode
                )

                // 3. 6 Anime Art Soundscape Mode Buttons (Horizontal Scroll)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FocusSoundMode.entries.forEach { mode ->
                        val isSelected = selectedMode == mode
                        val modeColor = soundModeColor(mode)
                        val artRes = soundModeArtRes(mode)

                        Surface(
                            color = ObsidianBlack,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .width(152.dp)
                                .height(62.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .border(
                                    width = if (isSelected) 1.6.dp else 1.dp,
                                    color = if (isSelected) modeColor else BorderHairline,
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .clickable { SoundEngine.selectSoundMode(mode, autoPlay = true) }
                                .testTag("sound_mode_chip_${mode.name}")
                        ) {
                            Box(modifier = Modifier.fillMaxSize()) {
                                Image(
                                    painter = painterResource(id = artRes),
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.matchParentSize()
                                )
                                Box(
                                    modifier = Modifier
                                        .matchParentSize()
                                        .background(
                                            Brush.horizontalGradient(
                                                colors = listOf(
                                                    ObsidianBlack.copy(alpha = 0.88f),
                                                    ObsidianBlack.copy(alpha = if (isSelected) 0.55f else 0.78f)
                                                )
                                            )
                                        )
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    AnimeVectorSigil(
                                        type = if (mode == FocusSoundMode.SHRINE_KOTO_ZEN) AnimeEmblemType.GRIMOIRE_RUNE else AnimeEmblemType.SOUND_WAVE,
                                        accentColor = modeColor,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = mode.title,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = TerminalWhite,
                                            fontWeight = FontWeight.ExtraBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = mode.badge,
                                            fontFamily = JetBrainsMonoFontFamily,
                                            color = modeColor,
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 4. 3-Layer Real-Time Studio Acoustic Mixer
                Surface(
                    color = ObsidianBlack.copy(alpha = 0.78f),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, BorderHairline, RoundedCornerShape(16.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "3-LAYER ACOUSTIC SYNTH MIXER",
                            fontFamily = JetBrainsMonoFontFamily,
                            color = activeAccent,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp
                        )

                        // Slider 1: Master Binaural / Koto Wave
                        MixerSliderRow(
                            label = "Binaural / Koto",
                            value = volume,
                            accent = activeAccent,
                            sliderTestTag = "slider_deep_focus_volume",
                            onValueChange = { SoundEngine.setVolume(it) }
                        )

                        // Slider 2: Tokyo Night Rain & Shrine Wind Layer
                        MixerSliderRow(
                            label = "Rain & Wind",
                            value = rainLevel,
                            accent = FreeCyan,
                            sliderTestTag = null,
                            onValueChange = { SoundEngine.setRainLayerLevel(it) }
                        )

                        // Slider 3: 528Hz Solfeggio + 108Hz Sub-Bass Pad
                        MixerSliderRow(
                            label = "528Hz Sub-Pad",
                            value = subPadLevel,
                            accent = RoyalViolet,
                            sliderTestTag = null,
                            onValueChange = { SoundEngine.setSubPadLayerLevel(it) }
                        )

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

                // 5. Polyphonic Stereo Anime RPG Soundboard (Art-Backed Buttons, Zero Emojis)
                Surface(
                    color = ObsidianBlack.copy(alpha = 0.78f),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, BorderHairline, RoundedCornerShape(16.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "POLYPHONIC ANIME UI SFX ENGINE",
                                fontFamily = JetBrainsMonoFontFamily,
                                color = WarningAmber,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = if (uiSfxEnabled) "SFX ON" else "MUTED",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    color = if (uiSfxEnabled) FreeGreen else SteelSlate,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Switch(
                                    checked = uiSfxEnabled,
                                    onCheckedChange = { SoundEngine.setUiSfxEnabled(it) },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = ObsidianBlack,
                                        checkedTrackColor = FreeGreen
                                    )
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AnimeArtActionButton(
                                text = "Katana Slash",
                                subtitle = "RAID CHORD",
                                artResId = R.drawable.img_btn_azure_raid_clean_1795603105025,
                                emblemType = AnimeEmblemType.KATANA_RAID,
                                accentColor = FreeCyan,
                                onClick = { SoundEngine.playAnimeKatanaRaid() },
                                modifier = Modifier.weight(1f),
                                height = 42.dp
                            )
                            AnimeArtActionButton(
                                text = "Crimson Seal",
                                subtitle = "BARRIER LOCK",
                                artResId = R.drawable.img_btn_crimson_lock_clean_1795603221383,
                                emblemType = AnimeEmblemType.CRIMSON_SEAL,
                                accentColor = LockdownRed,
                                onClick = { SoundEngine.playAnimeSealEngage() },
                                modifier = Modifier.weight(1f),
                                height = 42.dp,
                                playSealSound = true
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AnimeArtActionButton(
                                text = "Quest Clear",
                                subtitle = "LEVEL UP",
                                artResId = R.drawable.img_anime_habit_sensei_clean_1795603101863,
                                emblemType = AnimeEmblemType.SPIRIT_FLAME,
                                accentColor = FreeGreen,
                                onClick = { SoundEngine.playAnimeQuestClear() },
                                modifier = Modifier.weight(1f),
                                height = 42.dp
                            )
                            AnimeArtActionButton(
                                text = "Crystal Resonance",
                                subtitle = "HUD CHIME",
                                artResId = R.drawable.img_btn_sound_sanctuary_1794758718074,
                                emblemType = AnimeEmblemType.GRIMOIRE_RUNE,
                                accentColor = RoyalViolet,
                                onClick = { SoundEngine.playAnimeTap() },
                                modifier = Modifier.weight(1f),
                                height = 42.dp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MixerSliderRow(
    label: String,
    value: Float,
    accent: Color,
    sliderTestTag: String?,
    onValueChange: (Float) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Filled.VolumeUp,
            contentDescription = label,
            tint = accent,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = TerminalWhite,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.width(86.dp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        val sliderMod = Modifier
            .weight(1f)
            .height(24.dp)
            .let { if (sliderTestTag != null) it.testTag(sliderTestTag) else it }

        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = 0.0f..1.0f,
            colors = SliderDefaults.colors(
                thumbColor = accent,
                activeTrackColor = accent,
                inactiveTrackColor = ElevatedBunker
            ),
            modifier = sliderMod
        )
        Text(
            text = "${(value * 100).toInt()}%",
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 10.5.sp,
            color = accent,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.width(34.dp)
        )
    }
}

/**
 * Compact Minimalist Deep Focus Audio Bar for the PDF Reader screen.
 */
@Composable
fun DeepFocusMiniPlayerBar(
    onOpenFullAudioModal: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isPlaying by SoundEngine.isFocusAmbiencePlaying.collectAsStateWithLifecycle()
    val selectedMode by SoundEngine.selectedSoundMode.collectAsStateWithLifecycle()

    val accentColor = soundModeColor(selectedMode)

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

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = selectedMode.title,
                        style = MaterialTheme.typography.labelLarge,
                        color = TerminalWhite,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (isPlaying) "• PLAYING" else "• READY",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isPlaying) FreeGreen else SteelSlate,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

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
                    FocusSoundMode.THETA_6HZ -> sin(normX * PI * 2.0 + phase.toDouble() * 0.8)
                    FocusSoundMode.SHRINE_KOTO_ZEN -> sin(normX * PI * 5.0 + phase.toDouble() * 1.2)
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
                .verticalScroll(rememberScrollState())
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
                    text = "Astral Sound Sanctuary & Mixer",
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
