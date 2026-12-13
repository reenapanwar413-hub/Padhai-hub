package com.example.core

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

enum class FocusSoundscape(
    val title: String,
    val subtitle: String,
    val tag: String
) {
    OFF("Silent", "No background audio", "Off"),
    BROWN_NOISE("Deep Brown Noise", "Masks distractions & calms busy thoughts", "ADHD Focus"),
    GENTLE_RAIN("Monsoon Rain", "Soft rain hush for long study hours", "Calming"),
    GAMMA_40HZ("40Hz Gamma Beat", "Stereo binaural focus tone (headphones best)", "Memory"),
    ALPHA_DRONE("Alpha Warm Drone", "10Hz gentle chord hum for reading & revision", "Flow"),
    LIBRARY_HUSH("Study Library", "Soft filtered room air for exam focus", "Ambient")
}

data class FocusAudioState(
    val activeSoundscape: FocusSoundscape = FocusSoundscape.OFF,
    val isPlaying: Boolean = false,
    val volume: Float = 0.55f
)

/**
 * 100% offline, procedural PCM audio synthesizer for science-backed focus soundscapes.
 * Uses Android's native AudioTrack on Dispatchers.Default for zero-latency looping audio.
 */
class FocusAudioEngine {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var playJob: Job? = null

    @Volatile
    private var liveVolume: Float = 0.55f

    private val _state = MutableStateFlow(FocusAudioState())
    val state: StateFlow<FocusAudioState> = _state.asStateFlow()

    fun selectSoundscape(soundscape: FocusSoundscape) {
        if (soundscape == FocusSoundscape.OFF) {
            stop()
            _state.update { it.copy(activeSoundscape = FocusSoundscape.OFF, isPlaying = false) }
            return
        }
        val wasSameAndPlaying = _state.value.activeSoundscape == soundscape && _state.value.isPlaying
        if (wasSameAndPlaying) {
            stop()
            _state.update { it.copy(isPlaying = false) }
            return
        }
        startPlayback(soundscape)
    }

    fun togglePlayPause() {
        val current = _state.value
        if (current.isPlaying) {
            stop()
            _state.update { it.copy(isPlaying = false) }
        } else {
            val target = if (current.activeSoundscape == FocusSoundscape.OFF) {
                FocusSoundscape.BROWN_NOISE
            } else {
                current.activeSoundscape
            }
            startPlayback(target)
        }
    }

    fun setVolume(volume: Float) {
        val clamped = volume.coerceIn(0.05f, 1.0f)
        liveVolume = clamped
        _state.update { it.copy(volume = clamped) }
    }

    private fun startPlayback(soundscape: FocusSoundscape) {
        stop()
        _state.update { it.copy(activeSoundscape = soundscape, isPlaying = true) }

        playJob = scope.launch {
            val sampleRate = 22050
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_STEREO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(4096)

            val track = try {
                AudioTrack.Builder()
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
                    .setBufferSizeInBytes(minBuf * 2)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            } catch (e: Exception) {
                Log.w("FocusAudioEngine", "AudioTrack init unavailable on this device: ${e.message}")
                _state.update { it.copy(isPlaying = false) }
                return@launch
            }

            try {
                track.play()
                val frameCount = 1024
                val buffer = ShortArray(frameCount * 2)

                // Synthesizer state variables
                var brownL = 0.0
                var brownR = 0.0
                var pink0 = 0.0
                var pink1 = 0.0
                var pink2 = 0.0
                var lpAirL = 0.0
                var lpAirR = 0.0
                var phaseL = 0.0
                var phaseR = 0.0
                var phaseHarm = 0.0
                var lfoPhase = 0.0
                var rainDropEnv = 0.0
                var sampleCounter = 0L

                val twoPi = 2.0 * PI

                while (isActive) {
                    val vol = liveVolume.toDouble()
                    for (i in 0 until frameCount) {
                        var outL = 0.0
                        var outR = 0.0

                        when (soundscape) {
                            FocusSoundscape.BROWN_NOISE -> {
                                val wL = Random.nextDouble(-1.0, 1.0)
                                val wR = Random.nextDouble(-1.0, 1.0)
                                brownL = (brownL + 0.032 * wL) / 1.028
                                brownR = (brownR + 0.032 * wR) / 1.028
                                outL = (brownL * 2.8).coerceIn(-1.0, 1.0)
                                outR = (brownR * 2.8).coerceIn(-1.0, 1.0)
                            }

                            FocusSoundscape.GENTLE_RAIN -> {
                                val white = Random.nextDouble(-1.0, 1.0)
                                pink0 = 0.997 * pink0 + white * 0.029
                                pink1 = 0.985 * pink1 + white * 0.032
                                pink2 = 0.950 * pink2 + white * 0.048
                                val baseRain = (pink0 + pink1 + pink2 + white * 0.05) * 0.65

                                // Occasional gentle raindrop burst
                                if (Random.nextInt(900) == 0) {
                                    rainDropEnv = Random.nextDouble(0.15, 0.38)
                                }
                                rainDropEnv *= 0.992
                                val drop = rainDropEnv * Random.nextDouble(-1.0, 1.0)

                                // Slow breeze swell
                                lfoPhase += twoPi * 0.12 / sampleRate
                                val swell = 0.78 + 0.22 * sin(lfoPhase)
                                outL = ((baseRain + drop * 0.7) * swell).coerceIn(-1.0, 1.0)
                                outR = ((baseRain * 0.96 + drop * 0.4) * swell).coerceIn(-1.0, 1.0)
                            }

                            FocusSoundscape.GAMMA_40HZ -> {
                                // Stereo binaural beat: 200 Hz left, 240 Hz right (40 Hz Gamma difference)
                                phaseL += twoPi * 200.0 / sampleRate
                                phaseR += twoPi * 240.0 / sampleRate
                                if (phaseL > twoPi) phaseL -= twoPi
                                if (phaseR > twoPi) phaseR -= twoPi

                                val w = Random.nextDouble(-1.0, 1.0)
                                brownL = (brownL + 0.02 * w) / 1.02
                                val bed = brownL * 0.9

                                outL = (0.34 * sin(phaseL) + bed).coerceIn(-1.0, 1.0)
                                outR = (0.34 * sin(phaseR) + bed).coerceIn(-1.0, 1.0)
                            }

                            FocusSoundscape.ALPHA_DRONE -> {
                                // Warm 10Hz Alpha-modulated calm harmonic pad (C3 130.8Hz + G3 196Hz)
                                phaseL += twoPi * 130.81 / sampleRate
                                phaseR += twoPi * 140.81 / sampleRate // 10 Hz binaural alpha
                                phaseHarm += twoPi * 196.0 / sampleRate
                                lfoPhase += twoPi * 0.18 / sampleRate
                                if (phaseL > twoPi) phaseL -= twoPi
                                if (phaseR > twoPi) phaseR -= twoPi
                                if (phaseHarm > twoPi) phaseHarm -= twoPi

                                val breathe = 0.8 + 0.2 * sin(lfoPhase)
                                val harm = 0.14 * sin(phaseHarm)
                                outL = ((0.28 * sin(phaseL) + harm) * breathe).coerceIn(-1.0, 1.0)
                                outR = ((0.28 * sin(phaseR) + harm) * breathe).coerceIn(-1.0, 1.0)
                            }

                            FocusSoundscape.LIBRARY_HUSH -> {
                                // Very soft bandpass-style quiet room air
                                val wL = Random.nextDouble(-1.0, 1.0)
                                val wR = Random.nextDouble(-1.0, 1.0)
                                lpAirL = lpAirL * 0.88 + wL * 0.12
                                lpAirR = lpAirR * 0.88 + wR * 0.12
                                brownL = (brownL + 0.015 * wL) / 1.015
                                outL = ((lpAirL * 0.45 + brownL * 0.7)).coerceIn(-1.0, 1.0)
                                outR = ((lpAirR * 0.45 + brownL * 0.7)).coerceIn(-1.0, 1.0)
                            }

                            FocusSoundscape.OFF -> Unit
                        }

                        // Soft fade-in over first 0.25s to avoid clicks
                        val fadeIn = if (sampleCounter < sampleRate / 4) {
                            sampleCounter.toDouble() / (sampleRate / 4)
                        } else 1.0
                        sampleCounter++

                        val gain = vol * fadeIn * 24000.0
                        buffer[i * 2] = (outL * gain).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                        buffer[i * 2 + 1] = (outR * gain).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                    }
                    track.write(buffer, 0, buffer.size)
                }
            } catch (e: Exception) {
                Log.w("FocusAudioEngine", "Audio playback stopped: ${e.message}")
            } finally {
                try {
                    track.pause()
                    track.flush()
                    track.release()
                } catch (_: Exception) {
                }
            }
        }
    }

    fun stop() {
        playJob?.cancel()
        playJob = null
    }

    fun release() {
        stop()
        scope.cancel()
    }
}
