package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

enum class FocusSoundMode(
    val title: String,
    val subtitle: String,
    val badge: String,
    val carrierLeftHz: Double,
    val carrierRightHz: Double
) {
    GAMMA_40HZ(
        title = "40Hz Gamma Awakening",
        subtitle = "200Hz / 240Hz stereo binaural wave for memory & deep reading",
        badge = "40Hz GAMMA",
        carrierLeftHz = 200.0,
        carrierRightHz = 240.0
    ),
    BETA_14HZ(
        title = "14Hz Beta Tactical",
        subtitle = "180Hz / 194Hz binaural pulse for active problem solving",
        badge = "14Hz BETA",
        carrierLeftHz = 180.0,
        carrierRightHz = 194.0
    ),
    THETA_6HZ(
        title = "6Hz Theta Deep Flow",
        subtitle = "144Hz / 150Hz astral resonance for calm zero-anxiety study",
        badge = "6Hz THETA",
        carrierLeftHz = 144.0,
        carrierRightHz = 150.0
    ),
    SHRINE_KOTO_ZEN(
        title = "Night Shrine Koto",
        subtitle = "Hirajoshi Japanese pentatonic harp harmonics & astral pad",
        badge = "SHRINE ZEN",
        carrierLeftHz = 220.0,
        carrierRightHz = 226.0
    ),
    LOFI_BROWN_NOISE(
        title = "Lo-Fi Brown Shield",
        subtitle = "Warm low-frequency ambient acoustic shield with sub-pad",
        badge = "BROWN SHIELD",
        carrierLeftHz = 128.0,
        carrierRightHz = 132.0
    ),
    CYBER_WHITE_RAIN(
        title = "Tokyo Night Rain",
        subtitle = "Spatial stereo rain & pink noise for distraction masking",
        badge = "NIGHT RAIN",
        carrierLeftHz = 160.0,
        carrierRightHz = 166.0
    )
}

/**
 * Advanced Multi-Layer Stereo Acoustic & Binaural DSP Synthesizer + Polyphonic Anime RPG SFX Engine:
 * - Gapless continuous stereo streaming (AudioTrack.MODE_STREAM)
 * - 3-Layer real-time mixer: Primary Binaural/Koto Carrier + Tokyo Rain Layer + 528Hz/Sub-Bass Resonance Pad
 * - Polyphonic Stereo Anime RPG UI Sound Effects (Katana Slash, Arcane Seal, Quest Fanfare, Crystal Tap, Page Flip)
 */
object SoundEngine {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var sirenJob: Job? = null
    private var ambienceJob: Job? = null

    var isAudioEnabled: Boolean = true

    private val _isFocusAmbiencePlaying = MutableStateFlow(false)
    val isFocusAmbiencePlaying: StateFlow<Boolean> = _isFocusAmbiencePlaying.asStateFlow()

    private val _selectedSoundMode = MutableStateFlow(FocusSoundMode.GAMMA_40HZ)
    val selectedSoundMode: StateFlow<FocusSoundMode> = _selectedSoundMode.asStateFlow()

    private val _volumeLevel = MutableStateFlow(0.60f)
    val volumeLevel: StateFlow<Float> = _volumeLevel.asStateFlow()

    private val _rainLayerLevel = MutableStateFlow(0.25f)
    val rainLayerLevel: StateFlow<Float> = _rainLayerLevel.asStateFlow()

    private val _subPadLayerLevel = MutableStateFlow(0.35f)
    val subPadLayerLevel: StateFlow<Float> = _subPadLayerLevel.asStateFlow()

    private val _uiSfxEnabled = MutableStateFlow(true)
    val uiSfxEnabled: StateFlow<Boolean> = _uiSfxEnabled.asStateFlow()

    private val _autoSyncWith57_3Cycle = MutableStateFlow(true)
    val autoSyncWith57_3Cycle: StateFlow<Boolean> = _autoSyncWith57_3Cycle.asStateFlow()

    // Japanese Hirajoshi Pentatonic Scale frequencies (A3, B3, C4, E4, F4, A4, B4, C5, E5)
    private val HIRAJOSHI_FREQS = doubleArrayOf(
        220.00, 246.94, 261.63, 329.63, 349.23, 440.00, 493.88, 523.25, 659.25
    )

    fun toggleFocusAmbience(): Boolean {
        val next = !_isFocusAmbiencePlaying.value
        if (next) {
            startFocusAmbience()
        } else {
            stopFocusAmbience()
        }
        return next
    }

    fun selectSoundMode(mode: FocusSoundMode, autoPlay: Boolean = true) {
        _selectedSoundMode.value = mode
        playAnimeTap()
        if (autoPlay && !_isFocusAmbiencePlaying.value) {
            startFocusAmbience()
        }
    }

    fun setVolume(volume: Float) {
        _volumeLevel.value = volume.coerceIn(0.05f, 1.0f)
    }

    fun setRainLayerLevel(level: Float) {
        _rainLayerLevel.value = level.coerceIn(0.0f, 1.0f)
    }

    fun setSubPadLayerLevel(level: Float) {
        _subPadLayerLevel.value = level.coerceIn(0.0f, 1.0f)
    }

    fun setUiSfxEnabled(enabled: Boolean) {
        _uiSfxEnabled.value = enabled
        if (enabled) playAnimeTap()
    }

    fun setAutoSyncWithCycle(enabled: Boolean) {
        _autoSyncWith57_3Cycle.value = enabled
    }

    private fun startFocusAmbience() {
        _isFocusAmbiencePlaying.value = true
        ambienceJob?.cancel()
        ambienceJob = scope.launch {
            streamContinuousFocusAudio()
        }
    }

    fun stopFocusAmbience() {
        _isFocusAmbiencePlaying.value = false
        ambienceJob?.cancel()
        ambienceJob = null
    }

    fun triggerViolationSiren(durationCycles: Int = 6) {
        sirenJob?.cancel()
        sirenJob = null
    }

    fun stopSiren() {
        sirenJob?.cancel()
        sirenJob = null
    }

    fun playBreakUnlockedChime() {
        playAnimeQuestClear()
    }

    fun playLockSlamAlert() {
        playAnimeSealEngage()
    }

    fun playGuiltWarningPulse() {
        // Silent
    }

    /**
     * Crisp Stereo Anime Crystal HUD Tap (Polyphonic B5 + E6 + harmonic shimmer).
     */
    fun playAnimeTap() {
        if (!isAudioEnabled || !_uiSfxEnabled.value) return
        scope.launch {
            playStereoPolyphonicSfx(
                notes = listOf(
                    SfxNote(freqHz = 987.77, startMs = 0, durationMs = 42, pan = -0.25, amp = 0.55),
                    SfxNote(freqHz = 1318.51, startMs = 18, durationMs = 65, pan = 0.25, amp = 0.75),
                    SfxNote(freqHz = 1975.53, startMs = 24, durationMs = 55, pan = 0.0, amp = 0.35)
                ),
                masterGain = 0.24 * _volumeLevel.value
            )
        }
    }

    /**
     * Anime Katana Blade Draw / Tab Whoosh (Swept metallic harmonic + D5-A5-D6 chord).
     */
    fun playAnimeTabSwitch() {
        if (!isAudioEnabled || !_uiSfxEnabled.value) return
        scope.launch {
            playStereoPolyphonicSfx(
                notes = listOf(
                    SfxNote(freqHz = 587.33, startMs = 0, durationMs = 55, pan = -0.5, amp = 0.65),
                    SfxNote(freqHz = 880.00, startMs = 22, durationMs = 65, pan = 0.0, amp = 0.75),
                    SfxNote(freqHz = 1174.66, startMs = 44, durationMs = 95, pan = 0.5, amp = 0.85),
                    SfxNote(freqHz = 1760.00, startMs = 50, durationMs = 80, pan = 0.2, amp = 0.40)
                ),
                masterGain = 0.25 * _volumeLevel.value
            )
        }
    }

    /**
     * Triumphant Anime Quest Clear / Level-Up Fanfare (Rich stereo C5-E5-G5-B5-C6 arpeggio with sub-octave).
     */
    fun playAnimeQuestClear() {
        if (!isAudioEnabled || !_uiSfxEnabled.value) return
        scope.launch {
            playStereoPolyphonicSfx(
                notes = listOf(
                    SfxNote(freqHz = 523.25, startMs = 0, durationMs = 75, pan = -0.6, amp = 0.70),
                    SfxNote(freqHz = 659.25, startMs = 55, durationMs = 75, pan = -0.2, amp = 0.75),
                    SfxNote(freqHz = 783.99, startMs = 110, durationMs = 85, pan = 0.2, amp = 0.80),
                    SfxNote(freqHz = 1046.50, startMs = 165, durationMs = 210, pan = 0.5, amp = 0.95),
                    SfxNote(freqHz = 523.25, startMs = 165, durationMs = 210, pan = -0.4, amp = 0.55),
                    SfxNote(freqHz = 1567.98, startMs = 185, durationMs = 180, pan = 0.0, amp = 0.45)
                ),
                masterGain = 0.30 * _volumeLevel.value
            )
        }
    }

    /**
     * Resonant Crimson Arcane Barrier Seal Lock (Deep sub-drop + A4-E5-A5 mystic lock chord).
     */
    fun playAnimeSealEngage() {
        if (!isAudioEnabled || !_uiSfxEnabled.value) return
        scope.launch {
            playStereoPolyphonicSfx(
                notes = listOf(
                    SfxNote(freqHz = 110.00, startMs = 0, durationMs = 180, pan = 0.0, amp = 0.90),
                    SfxNote(freqHz = 440.00, startMs = 20, durationMs = 110, pan = -0.45, amp = 0.75),
                    SfxNote(freqHz = 659.25, startMs = 65, durationMs = 120, pan = 0.45, amp = 0.80),
                    SfxNote(freqHz = 880.00, startMs = 115, durationMs = 190, pan = 0.0, amp = 0.90),
                    SfxNote(freqHz = 1318.51, startMs = 130, durationMs = 160, pan = 0.25, amp = 0.45)
                ),
                masterGain = 0.28 * _volumeLevel.value
            )
        }
    }

    /**
     * Anime Katana Raid Engage Slash (High-energy harmonic sweep for starting 57m Raid).
     */
    fun playAnimeKatanaRaid() {
        if (!isAudioEnabled || !_uiSfxEnabled.value) return
        scope.launch {
            playStereoPolyphonicSfx(
                notes = listOf(
                    SfxNote(freqHz = 329.63, startMs = 0, durationMs = 60, pan = -0.7, amp = 0.75),
                    SfxNote(freqHz = 659.25, startMs = 30, durationMs = 70, pan = -0.2, amp = 0.85),
                    SfxNote(freqHz = 987.77, startMs = 60, durationMs = 80, pan = 0.3, amp = 0.90),
                    SfxNote(freqHz = 1318.51, startMs = 90, durationMs = 180, pan = 0.7, amp = 1.00),
                    SfxNote(freqHz = 659.25, startMs = 90, durationMs = 180, pan = -0.4, amp = 0.55)
                ),
                masterGain = 0.30 * _volumeLevel.value
            )
        }
    }

    /**
     * Crisp 2-tone upward chime when a custom Quiz Pacer question timer finishes and auto-advances (+1).
     */
    fun playQuizNextQuestionCue() {
        if (!isAudioEnabled) return
        scope.launch {
            playStereoPolyphonicSfx(
                notes = listOf(
                    SfxNote(freqHz = 880.00, startMs = 0, durationMs = 55, pan = -0.2, amp = 0.80),
                    SfxNote(freqHz = 1318.51, startMs = 48, durationMs = 95, pan = 0.2, amp = 0.95)
                ),
                masterGain = 0.30 * _volumeLevel.value.coerceAtLeast(0.45f)
            )
        }
    }

    /**
     * Subtle short metronome tick for the final 3 seconds of a Quiz Pacer question.
     */
    fun playQuizUrgentTick() {
        if (!isAudioEnabled) return
        scope.launch {
            playStereoPolyphonicSfx(
                notes = listOf(
                    SfxNote(freqHz = 1174.66, startMs = 0, durationMs = 28, pan = 0.0, amp = 0.55)
                ),
                masterGain = 0.20 * _volumeLevel.value.coerceAtLeast(0.40f)
            )
        }
    }

    private data class SfxNote(
        val freqHz: Double,
        val startMs: Int,
        val durationMs: Int,
        val pan: Double, // -1.0 (left) to +1.0 (right)
        val amp: Double
    )

    private fun playStereoPolyphonicSfx(
        notes: List<SfxNote>,
        masterGain: Double
    ) {
        try {
            val sampleRate = 24000
            val totalMs = notes.maxOfOrNull { it.startMs + it.durationMs } ?: return
            val totalFrames = (totalMs * sampleRate) / 1000
            if (totalFrames <= 0) return

            val mixL = DoubleArray(totalFrames)
            val mixR = DoubleArray(totalFrames)

            for (note in notes) {
                val startFrame = (note.startMs * sampleRate) / 1000
                val durFrames = (note.durationMs * sampleRate) / 1000
                if (durFrames <= 0) continue

                val attackFrames = (durFrames * 0.08).toInt().coerceAtLeast(1)
                val panL = ((1.0 - note.pan) * 0.5).coerceIn(0.1, 1.0)
                val panR = ((1.0 + note.pan) * 0.5).coerceIn(0.1, 1.0)

                for (i in 0 until durFrames) {
                    val frameIdx = startFrame + i
                    if (frameIdx >= totalFrames) break
                    val t = i.toDouble() / sampleRate
                    val env = if (i < attackFrames) {
                        i.toDouble() / attackFrames
                    } else {
                        val decayProgress = (i - attackFrames).toDouble() / (durFrames - attackFrames).coerceAtLeast(1)
                        exp(-3.2 * decayProgress)
                    }
                    // Bell/koto-like harmonic timbre (fundamental + 2nd + 3rd harmonic)
                    val wave = sin(2.0 * PI * note.freqHz * t) +
                        0.40 * sin(2.0 * PI * (note.freqHz * 2.0) * t) +
                        0.18 * sin(2.0 * PI * (note.freqHz * 3.0) * t)
                    val sample = (wave / 1.58) * env * note.amp
                    mixL[frameIdx] += sample * panL
                    mixR[frameIdx] += sample * panR
                }
            }

            val pcm = ShortArray(totalFrames * 2)
            val gain = masterGain.coerceIn(0.05, 0.55)
            for (f in 0 until totalFrames) {
                val l = (mixL[f] * gain).coerceIn(-0.98, 0.98)
                val r = (mixR[f] * gain).coerceIn(-0.98, 0.98)
                pcm[f * 2] = (l * Short.MAX_VALUE).toInt().toShort()
                pcm[f * 2 + 1] = (r * Short.MAX_VALUE).toInt().toShort()
            }

            val bufferBytes = pcm.size * 2
            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                        .build()
                )
                .setBufferSizeInBytes(bufferBytes.coerceAtLeast(2048))
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()

            track.write(pcm, 0, pcm.size)
            track.play()
            Thread.sleep(totalMs.toLong() + 30L)
            track.stop()
            track.release()
        } catch (_: Throwable) {
        }
    }

    /**
     * Gapless continuous stereo streaming synthesizer (AudioTrack.MODE_STREAM).
     * Mixes 3 real-time acoustic layers:
     * 1) Selected Focus Mode (40Hz Gamma, 14Hz Beta, 6Hz Theta, Night Shrine Koto, Brown Shield, Tokyo Rain)
     * 2) Adjustable Rain & Wind Ambience Layer
     * 3) Adjustable 528Hz Solfeggio & Warm Sub-Bass Pad Layer
     */
    private suspend fun streamContinuousFocusAudio() {
        val sampleRate = 22050
        val chunkFrames = sampleRate / 5 // 200ms seamless chunks
        val pcmChunk = ShortArray(chunkFrames * 2)
        val minBuf = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_STEREO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(chunkFrames * 4)

        var track: AudioTrack? = null
        try {
            track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                        .build()
                )
                .setBufferSizeInBytes(minBuf)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()

            track.play()

            var globalFrame = 0L
            var brownL = 0.0
            var brownR = 0.0
            var pinkL = 0.0
            var pinkR = 0.0
            var kotoNoteFreq = HIRAJOSHI_FREQS[0]
            var kotoNoteAgeFrames = 0
            var kotoNoteTriggerFrames = sampleRate // 1 note per second in Koto mode
            var kotoPan = 0.0

            while (scope.isActive && _isFocusAmbiencePlaying.value && isAudioEnabled) {
                val mode = _selectedSoundMode.value
                val masterVol = (_volumeLevel.value * 0.34f).toDouble()
                val rainMix = _rainLayerLevel.value.toDouble()
                val subPadMix = _subPadLayerLevel.value.toDouble()

                for (i in 0 until chunkFrames) {
                    val t = globalFrame.toDouble() / sampleRate
                    globalFrame++

                    val angleL = 2.0 * PI * mode.carrierLeftHz * t
                    val angleR = 2.0 * PI * mode.carrierRightHz * t

                    // Layer 1: Primary Mode Synthesis
                    val (modeL, modeR) = when (mode) {
                        FocusSoundMode.GAMMA_40HZ,
                        FocusSoundMode.BETA_14HZ,
                        FocusSoundMode.THETA_6HZ -> {
                            val shimmer = 0.18 * sin(2.0 * PI * (mode.carrierLeftHz * 1.5) * t)
                            val l = (sin(angleL) + shimmer) / 1.18
                            val r = (sin(angleR) + shimmer) / 1.18
                            l to r
                        }

                        FocusSoundMode.SHRINE_KOTO_ZEN -> {
                            if (kotoNoteAgeFrames >= kotoNoteTriggerFrames) {
                                kotoNoteAgeFrames = 0
                                kotoNoteFreq = HIRAJOSHI_FREQS[Random.nextInt(HIRAJOSHI_FREQS.size)]
                                kotoNoteTriggerFrames = (sampleRate * Random.nextDouble(0.65, 1.45)).toInt()
                                kotoPan = Random.nextDouble(-0.55, 0.55)
                            }
                            val noteT = kotoNoteAgeFrames.toDouble() / sampleRate
                            kotoNoteAgeFrames++
                            val pluckEnv = exp(-4.2 * noteT)
                            // Koto plucked string harmonics
                            val kotoWave = (
                                sin(2.0 * PI * kotoNoteFreq * noteT) +
                                    0.48 * sin(2.0 * PI * (kotoNoteFreq * 2.0) * noteT) +
                                    0.24 * sin(2.0 * PI * (kotoNoteFreq * 3.0) * noteT)
                                ) / 1.72 * pluckEnv
                            val padL = 0.32 * sin(angleL)
                            val padR = 0.32 * sin(angleR)
                            val l = padL + kotoWave * (0.75 - kotoPan * 0.35)
                            val r = padR + kotoWave * (0.75 + kotoPan * 0.35)
                            l.coerceIn(-1.0, 1.0) to r.coerceIn(-1.0, 1.0)
                        }

                        FocusSoundMode.LOFI_BROWN_NOISE -> {
                            val wL = Random.nextDouble(-1.0, 1.0)
                            val wR = Random.nextDouble(-1.0, 1.0)
                            brownL = ((brownL + 0.032 * wL) / 1.032).coerceIn(-1.0, 1.0)
                            brownR = ((brownR + 0.032 * wR) / 1.032).coerceIn(-1.0, 1.0)
                            val warmL = 0.30 * sin(angleL)
                            val warmR = 0.30 * sin(angleR)
                            ((brownL * 1.7 + warmL) / 1.45).coerceIn(-1.0, 1.0) to
                                ((brownR * 1.7 + warmR) / 1.45).coerceIn(-1.0, 1.0)
                        }

                        FocusSoundMode.CYBER_WHITE_RAIN -> {
                            val wL = Random.nextDouble(-1.0, 1.0)
                            val wR = Random.nextDouble(-1.0, 1.0)
                            pinkL = 0.84 * pinkL + 0.16 * wL
                            pinkR = 0.84 * pinkR + 0.16 * wR
                            val padL = 0.20 * sin(angleL)
                            val padR = 0.20 * sin(angleR)
                            ((pinkL + padL) * 0.85).coerceIn(-1.0, 1.0) to
                                ((pinkR + padR) * 0.85).coerceIn(-1.0, 1.0)
                        }
                    }

                    // Layer 2: Real-Time Stereo Rain & Shrine Wind Layer
                    var rainOutL = 0.0
                    var rainOutR = 0.0
                    if (rainMix > 0.02) {
                        val rwL = Random.nextDouble(-1.0, 1.0)
                        val rwR = Random.nextDouble(-1.0, 1.0)
                        pinkL = 0.86 * pinkL + 0.14 * rwL
                        pinkR = 0.86 * pinkR + 0.14 * rwR
                        rainOutL = pinkL * rainMix * 0.45
                        rainOutR = pinkR * rainMix * 0.45
                    }

                    // Layer 3: 528Hz Solfeggio + 108Hz Warm Sub-Bass Resonance Pad
                    var padOutL = 0.0
                    var padOutR = 0.0
                    if (subPadMix > 0.02) {
                        val subWave = 0.65 * sin(2.0 * PI * 108.0 * t)
                        val solfeggioWave = 0.35 * sin(2.0 * PI * 528.0 * t)
                        val slowBreath = 0.75 + 0.25 * sin(2.0 * PI * 0.18 * t)
                        val padSignal = (subWave + solfeggioWave) * slowBreath * subPadMix * 0.42
                        padOutL = padSignal
                        padOutR = padSignal
                    }

                    val finalL = ((modeL * 0.75 + rainOutL + padOutL) * masterVol).coerceIn(-0.96, 0.96)
                    val finalR = ((modeR * 0.75 + rainOutR + padOutR) * masterVol).coerceIn(-0.96, 0.96)

                    pcmChunk[i * 2] = (finalL * Short.MAX_VALUE).toInt().toShort()
                    pcmChunk[i * 2 + 1] = (finalR * Short.MAX_VALUE).toInt().toShort()
                }

                track.write(pcmChunk, 0, pcmChunk.size)
            }
        } catch (_: Throwable) {
        } finally {
            runCatching {
                track?.stop()
                track?.release()
            }
        }
    }
}
