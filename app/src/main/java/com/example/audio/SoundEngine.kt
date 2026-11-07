package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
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
        title = "40Hz Gamma Beats",
        subtitle = "200Hz / 240Hz stereo binaural wave for memory & deep reading",
        badge = "40Hz BINAURAL",
        carrierLeftHz = 200.0,
        carrierRightHz = 240.0
    ),
    BETA_14HZ(
        title = "14Hz Beta Focus",
        subtitle = "180Hz / 194Hz binaural pulse for active problem solving",
        badge = "14Hz BINAURAL",
        carrierLeftHz = 180.0,
        carrierRightHz = 194.0
    ),
    LOFI_BROWN_NOISE(
        title = "Lo-Fi Brown Noise",
        subtitle = "Warm low-frequency ambient acoustic shield with sub-pad",
        badge = "LO-FI AMBIENT",
        carrierLeftHz = 128.0,
        carrierRightHz = 132.0
    ),
    CYBER_WHITE_RAIN(
        title = "Ambient White Noise",
        subtitle = "Softly filtered high-contrast white noise for distraction masking",
        badge = "WHITE NOISE",
        carrierLeftHz = 160.0,
        carrierRightHz = 166.0
    )
}

/**
 * Procedural waveform & stereo DSP synthesizer for:
 * 1) Deep Focus Audio Player (40Hz Gamma Binaural, 14Hz Beta Binaural, Lo-Fi Brown Noise, Ambient White Noise)
 * 2) Tab-Switch Focus Violation Siren (alternating 920Hz / 1380Hz alarm)
 * 3) 3-Minute Micro-Break Unlock Chime
 * 4) Auto Re-Lock Gate Slam
 * 5) 3-Minute Inactivity Guilt Overlay Pulse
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

    private val _volumeLevel = MutableStateFlow(0.55f)
    val volumeLevel: StateFlow<Float> = _volumeLevel.asStateFlow()

    private val _autoSyncWith57_3Cycle = MutableStateFlow(true)
    val autoSyncWith57_3Cycle: StateFlow<Boolean> = _autoSyncWith57_3Cycle.asStateFlow()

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
        if (autoPlay && !_isFocusAmbiencePlaying.value) {
            startFocusAmbience()
        }
    }

    fun setVolume(volume: Float) {
        _volumeLevel.value = volume.coerceIn(0.05f, 1.0f)
    }

    fun setAutoSyncWithCycle(enabled: Boolean) {
        _autoSyncWith57_3Cycle.value = enabled
    }

    private fun startFocusAmbience() {
        _isFocusAmbiencePlaying.value = true
        ambienceJob?.cancel()
        ambienceJob = scope.launch {
            while (isActive && _isFocusAmbiencePlaying.value && isAudioEnabled) {
                val mode = _selectedSoundMode.value
                val vol = (_volumeLevel.value * 0.28f).toDouble()
                playStereoFocusBuffer(mode = mode, durationMs = 1500, volume = vol)
                delay(60)
            }
        }
    }

    fun stopFocusAmbience() {
        _isFocusAmbiencePlaying.value = false
        ambienceJob?.cancel()
        ambienceJob = null
    }

    fun triggerViolationSiren(durationCycles: Int = 6) {
        if (!isAudioEnabled) return
        sirenJob?.cancel()
        sirenJob = scope.launch {
            repeat(durationCycles) {
                if (!isActive) return@launch
                playSynthesizedTone(freqHz = 920.0, durationMs = 210, squareWave = true, volume = 0.75)
                delay(20)
                if (!isActive) return@launch
                playSynthesizedTone(freqHz = 1380.0, durationMs = 210, squareWave = true, volume = 0.75)
                delay(20)
            }
        }
    }

    fun stopSiren() {
        sirenJob?.cancel()
        sirenJob = null
    }

    fun playBreakUnlockedChime() {
        if (!isAudioEnabled) return
        scope.launch {
            val notes = listOf(523.25, 659.25, 783.99, 1046.50)
            for (freq in notes) {
                playSynthesizedTone(freqHz = freq, durationMs = 130, squareWave = false, volume = 0.55)
                delay(35)
            }
        }
    }

    fun playLockSlamAlert() {
        if (!isAudioEnabled) return
        scope.launch {
            playSynthesizedTone(freqHz = 340.0, durationMs = 150, squareWave = true, volume = 0.65)
            delay(30)
            playSynthesizedTone(freqHz = 180.0, durationMs = 220, squareWave = true, volume = 0.75)
            delay(30)
            playSynthesizedTone(freqHz = 95.0, durationMs = 340, durationMs2 = 0, squareWave = true, volume = 0.85)
        }
    }

    fun playGuiltWarningPulse() {
        if (!isAudioEnabled) return
        scope.launch {
            playSynthesizedTone(freqHz = 840.0, durationMs = 120, squareWave = true, volume = 0.5)
            delay(60)
            playSynthesizedTone(freqHz = 840.0, durationMs = 160, squareWave = true, volume = 0.6)
        }
    }

    private fun playStereoFocusBuffer(
        mode: FocusSoundMode,
        durationMs: Int,
        volume: Double
    ) {
        try {
            val sampleRate = 22050
            val numFrames = (durationMs * sampleRate) / 1000
            if (numFrames <= 0) return
            // Stereo interleaved PCM 16-bit: [L0, R0, L1, R1, ...]
            val samples = ShortArray(numFrames * 2)
            val fadeFrames = (numFrames * 0.18).toInt().coerceAtLeast(1)

            var brownStateL = 0.0
            var brownStateR = 0.0
            var pinkFilterL = 0.0
            var pinkFilterR = 0.0

            for (frame in 0 until numFrames) {
                val t = frame.toDouble() / sampleRate
                val angleL = 2.0 * PI * mode.carrierLeftHz * t
                val angleR = 2.0 * PI * mode.carrierRightHz * t

                val (rawL, rawR) = when (mode) {
                    FocusSoundMode.GAMMA_40HZ, FocusSoundMode.BETA_14HZ -> {
                        val subHarmonic = 0.25 * sin(2.0 * PI * (mode.carrierLeftHz * 0.5) * t)
                        val left = (sin(angleL) + subHarmonic) / 1.25
                        val right = (sin(angleR) + subHarmonic) / 1.25
                        left to right
                    }

                    FocusSoundMode.LOFI_BROWN_NOISE -> {
                        val whiteL = Random.nextDouble(-1.0, 1.0)
                        val whiteR = Random.nextDouble(-1.0, 1.0)
                        brownStateL = ((brownStateL + 0.035 * whiteL) / 1.035).coerceIn(-1.0, 1.0)
                        brownStateR = ((brownStateR + 0.035 * whiteR) / 1.035).coerceIn(-1.0, 1.0)
                        val warmDroneL = 0.35 * sin(angleL)
                        val warmDroneR = 0.35 * sin(angleR)
                        ((brownStateL * 1.8 + warmDroneL) / 1.5).coerceIn(-1.0, 1.0) to
                            ((brownStateR * 1.8 + warmDroneR) / 1.5).coerceIn(-1.0, 1.0)
                    }

                    FocusSoundMode.CYBER_WHITE_RAIN -> {
                        val whiteL = Random.nextDouble(-1.0, 1.0)
                        val whiteR = Random.nextDouble(-1.0, 1.0)
                        pinkFilterL = 0.82 * pinkFilterL + 0.18 * whiteL
                        pinkFilterR = 0.82 * pinkFilterR + 0.18 * whiteR
                        val gentlePadL = 0.22 * sin(angleL)
                        val gentlePadR = 0.22 * sin(angleR)
                        ((pinkFilterL + gentlePadL) * 0.85).coerceIn(-1.0, 1.0) to
                            ((pinkFilterR + gentlePadR) * 0.85).coerceIn(-1.0, 1.0)
                    }
                }

                val envelope = when {
                    frame < fadeFrames -> frame.toDouble() / fadeFrames
                    frame > numFrames - fadeFrames -> (numFrames - frame).toDouble() / fadeFrames
                    else -> 1.0
                }

                samples[frame * 2] = (rawL * envelope * volume * Short.MAX_VALUE).toInt().toShort()
                samples[frame * 2 + 1] = (rawR * envelope * volume * Short.MAX_VALUE).toInt().toShort()
            }

            val bufferSize = samples.size * 2
            val audioTrack = AudioTrack.Builder()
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
                .setBufferSizeInBytes(bufferSize.coerceAtLeast(2048))
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()

            audioTrack.write(samples, 0, samples.size)
            audioTrack.play()
            Thread.sleep(durationMs.toLong())
            audioTrack.stop()
            audioTrack.release()
        } catch (_: Throwable) {
        }
    }

    private fun playSynthesizedTone(
        freqHz: Double,
        durationMs: Int,
        durationMs2: Int = 0,
        squareWave: Boolean,
        volume: Double
    ) {
        try {
            val sampleRate = 22050
            val numSamples = ((durationMs + durationMs2) * sampleRate) / 1000
            if (numSamples <= 0) return
            val samples = ShortArray(numSamples)
            for (i in 0 until numSamples) {
                val angle = 2.0 * PI * i * freqHz / sampleRate
                val rawWave = if (squareWave) {
                    if (sin(angle) >= 0.0) 1.0 else -1.0
                } else {
                    sin(angle)
                }
                val fadeSamples = (numSamples * 0.1).toInt().coerceAtLeast(1)
                val envelope = when {
                    i < fadeSamples -> i.toDouble() / fadeSamples
                    i > numSamples - fadeSamples -> (numSamples - i).toDouble() / fadeSamples
                    else -> 1.0
                }
                samples[i] = (rawWave * envelope * volume * Short.MAX_VALUE).toInt().toShort()
            }

            val bufferSize = samples.size * 2
            val audioTrack = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(bufferSize.coerceAtLeast(1024))
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()

            audioTrack.write(samples, 0, samples.size)
            audioTrack.play()
            Thread.sleep(durationMs.toLong() + 30L)
            audioTrack.stop()
            audioTrack.release()
        } catch (_: Throwable) {
        }
    }
}
