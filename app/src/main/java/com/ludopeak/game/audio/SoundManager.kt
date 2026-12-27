package com.ludopeak.game.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Lightweight, fully offline PCM synthesizer for tactile Ludo sound effects
 * and gentle looping royal board-game background music.
 */
class SoundManager(context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val sampleRate = 22050
    private val appContext = context.applicationContext
    private val musicLock = Any()

    @Volatile
    var soundEnabled: Boolean = true

    @Volatile
    var musicEnabled: Boolean = false

    @Volatile
    var masterVolume: Float = 1.0f

    @Volatile
    var musicVolume: Float = 0.35f

    @Volatile
    var sfxVolume: Float = 0.85f

    @Volatile
    var vibrationEnabled: Boolean = true

    fun effectiveMusicVolume(): Float = (masterVolume * musicVolume).coerceIn(0f, 1f)
    fun effectiveSfxVolume(): Float = (masterVolume * sfxVolume).coerceIn(0f, 1f)

    private var musicTrack: AudioTrack? = null
    private var musicJob: Job? = null
    private var musicActive: Boolean = false

    private val vibrator: Vibrator? by lazy {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val mgr = appContext.getSystemService(VibratorManager::class.java)
            mgr?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }

    // -------------------------------------------------------------------------
    // Background Music
    // -------------------------------------------------------------------------

    fun startBackgroundMusic() {
        musicActive = true
        if (!musicEnabled || effectiveMusicVolume() <= 0.01f) {
            stopMusicTrackOnly()
            return
        }
        synchronized(musicLock) {
            if (musicTrack != null) {
                runCatching { musicTrack?.setVolume(effectiveMusicVolume()) }
                return
            }
        }
        musicJob?.cancel()
        musicJob = scope.launch {
            runCatching {
                val loopSamples = synthesizeAmbientLoop()
                if (loopSamples.isEmpty() || !musicActive || !musicEnabled) return@launch
                val minBuf = AudioTrack.getMinBufferSize(
                    sampleRate,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                )
                val bufferBytes = maxOf(loopSamples.size * 2, minBuf)
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build(),
                    )
                    .setAudioFormat(AudioFormatBuilderCompat.build(sampleRate))
                    .setBufferSizeInBytes(bufferBytes)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()

                track.write(loopSamples, 0, loopSamples.size)
                track.setLoopPoints(0, loopSamples.size, -1)
                track.setVolume(effectiveMusicVolume())

                synchronized(musicLock) {
                    if (!musicActive || !musicEnabled) {
                        track.release()
                        return@launch
                    }
                    musicTrack?.let { prev ->
                        runCatching {
                            prev.stop()
                            prev.release()
                        }
                    }
                    musicTrack = track
                    track.play()
                }
            }
        }
    }

    fun stopBackgroundMusic() {
        musicActive = false
        stopMusicTrackOnly()
    }

    fun updateMusicState(shouldPlay: Boolean) {
        if (shouldPlay && musicEnabled && effectiveMusicVolume() > 0.01f) {
            startBackgroundMusic()
        } else {
            stopBackgroundMusic()
        }
    }

    fun applyMasterVolume(volume: Float) {
        masterVolume = volume.coerceIn(0f, 1f)
        val effMusic = effectiveMusicVolume()
        if (effMusic <= 0.01f) {
            stopMusicTrackOnly()
            return
        }
        synchronized(musicLock) {
            val track = musicTrack
            if (track != null) {
                runCatching { track.setVolume(effMusic) }
            } else if (musicActive && musicEnabled) {
                startBackgroundMusic()
            }
        }
    }

    fun applyMusicVolume(volume: Float) {
        musicVolume = volume.coerceIn(0f, 1f)
        val effMusic = effectiveMusicVolume()
        if (effMusic <= 0.01f) {
            stopMusicTrackOnly()
            return
        }
        synchronized(musicLock) {
            val track = musicTrack
            if (track != null) {
                runCatching { track.setVolume(effMusic) }
            } else if (musicActive && musicEnabled) {
                startBackgroundMusic()
            }
        }
    }

    private fun stopMusicTrackOnly() {
        musicJob?.cancel()
        musicJob = null
        synchronized(musicLock) {
            musicTrack?.let { track ->
                runCatching {
                    track.pause()
                    track.stop()
                    track.release()
                }
            }
            musicTrack = null
        }
    }

    fun release() {
        stopBackgroundMusic()
        scope.cancel()
    }

    // -------------------------------------------------------------------------
    // Tactile Sound Effects
    // -------------------------------------------------------------------------

    fun playTap() {
        if (canPlaySfx()) playToneSequence(listOf(Tone(620.0, 42, 0.22)))
        haptic(15L, 60)
    }

    fun playDiceRoll() {
        if (canPlaySfx()) {
            val tones = List(6) { idx ->
                Tone(
                    freq = 200.0 + Random.nextDouble(0.0, 290.0),
                    durationMs = 36 + idx * 5,
                    volume = 0.22,
                    noiseMix = 0.42,
                )
            }
            playToneSequence(tones)
        }
        haptic(32L, 110)
    }

    fun playDiceLand(value: Int) {
        if (!canPlaySfx()) return
        val base = 420.0 + value * 32.0
        playToneSequence(
            if (value == 6) {
                listOf(Tone(659.25, 65, 0.28), Tone(880.0, 110, 0.30))
            } else {
                listOf(Tone(base, 78, 0.26))
            },
        )
    }

    fun playSixCelebration() {
        if (canPlaySfx()) {
            playToneSequence(
                listOf(
                    Tone(587.33, 65, 0.26), // D5
                    Tone(783.99, 70, 0.28), // G5
                    Tone(987.77, 80, 0.30), // B5
                    Tone(1174.66, 175, 0.34), // D6
                ),
            )
        }
        haptic(45L, 150)
    }

    fun playExtraTurn() {
        if (!canPlaySfx()) return
        playToneSequence(
            listOf(
                Tone(659.25, 60, 0.20),
                Tone(987.77, 95, 0.24),
            ),
        )
    }

    fun playTokenSelect() {
        if (canPlaySfx()) {
            playToneSequence(listOf(Tone(740.0, 46, 0.20, slideToFreq = 860.0)))
        }
        haptic(14L, 55)
    }

    fun playHop(stepIndex: Int = 0) {
        if (canPlaySfx()) {
            val freq = 360.0 + (stepIndex % 6) * 44.0
            playToneSequence(listOf(Tone(freq, 56, 0.25)))
        }
        haptic(12L, 45)
    }

    fun playTokenLand() {
        if (!canPlaySfx()) return
        playToneSequence(listOf(Tone(320.0, 48, 0.20, slideToFreq = 240.0)))
    }

    fun playRelease() {
        if (canPlaySfx()) {
            playToneSequence(
                listOf(
                    Tone(523.25, 65, 0.26),
                    Tone(659.25, 65, 0.28),
                    Tone(783.99, 105, 0.30),
                ),
            )
        }
        haptic(25L, 90)
    }

    fun playHomeEntry() {
        if (canPlaySfx()) {
            playToneSequence(
                listOf(
                    Tone(659.25, 70, 0.24),
                    Tone(783.99, 75, 0.26),
                    Tone(1046.5, 130, 0.28),
                ),
            )
        }
        haptic(30L, 100)
    }

    fun playSafeStar() {
        if (!canPlaySfx()) return
        playToneSequence(listOf(Tone(784.0, 60, 0.20), Tone(1046.5, 95, 0.22)))
    }

    fun playCapture() {
        if (canPlaySfx()) {
            playToneSequence(
                listOf(
                    Tone(540.0, 75, 0.34, slideToFreq = 190.0, noiseMix = 0.22),
                    Tone(310.0, 65, 0.32, slideToFreq = 120.0),
                    Tone(660.0, 95, 0.28),
                ),
            )
        }
        haptic(68L, 190)
    }

    fun playTokenFinish() {
        if (canPlaySfx()) {
            playToneSequence(
                listOf(
                    Tone(523.25, 70, 0.28),
                    Tone(659.25, 70, 0.28),
                    Tone(783.99, 75, 0.30),
                    Tone(1046.5, 175, 0.34),
                ),
            )
        }
        haptic(45L, 140)
    }

    fun playVictory() {
        if (canPlaySfx()) {
            playToneSequence(
                listOf(
                    Tone(523.25, 105, 0.32),
                    Tone(659.25, 105, 0.32),
                    Tone(783.99, 105, 0.32),
                    Tone(1046.5, 165, 0.36),
                    Tone(783.99, 95, 0.30),
                    Tone(1046.5, 320, 0.38),
                ),
            )
        }
        haptic(90L, 200)
    }

    fun playDefeat() {
        if (canPlaySfx()) {
            playToneSequence(
                listOf(
                    Tone(440.0, 140, 0.24),
                    Tone(392.0, 140, 0.22),
                    Tone(349.23, 160, 0.20),
                    Tone(293.66, 260, 0.18),
                ),
            )
        }
        haptic(55L, 120)
    }

    fun playTurnChange() {
        if (!canPlaySfx()) return
        playToneSequence(listOf(Tone(493.88, 52, 0.14), Tone(587.33, 62, 0.16)))
    }

    fun playCoin() {
        if (canPlaySfx()) {
            playToneSequence(listOf(Tone(987.77, 65, 0.26), Tone(1318.5, 145, 0.30)))
        }
        haptic(20L, 80)
    }

    fun playSkip() {
        if (canPlaySfx()) {
            playToneSequence(listOf(Tone(300.0, 90, 0.20, slideToFreq = 210.0)))
        }
    }

    /** Gentle royal ascending chime played during splash introduction. */
    fun playIntroFanfare() {
        if (!canPlaySfx()) return
        playToneSequence(
            listOf(
                Tone(392.00, 120, 0.16), // G4
                Tone(523.25, 120, 0.18), // C5
                Tone(659.25, 130, 0.20), // E5
                Tone(783.99, 150, 0.22), // G5
                Tone(1046.5, 340, 0.24), // C6
            ),
        )
    }

    private fun canPlaySfx(): Boolean = soundEnabled && effectiveSfxVolume() > 0.01f

    private fun haptic(durationMs: Long, amplitude: Int) {
        if (!vibrationEnabled) return
        val vib = vibrator ?: return
        if (!vib.hasVibrator()) return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vib.vibrate(
                    VibrationEffect.createOneShot(
                        durationMs,
                        amplitude.coerceIn(1, 255),
                    ),
                )
            } else {
                @Suppress("DEPRECATION")
                vib.vibrate(durationMs)
            }
        }
    }

    private data class Tone(
        val freq: Double,
        val durationMs: Int,
        val volume: Double,
        val slideToFreq: Double? = null,
        val noiseMix: Double = 0.0,
    )

    private fun playToneSequence(tones: List<Tone>) {
        val gain = effectiveSfxVolume().toDouble()
        scope.launch {
            runCatching {
                val samples = synthesize(tones, gain)
                if (samples.isEmpty()) return@launch
                val minBuf = AudioTrack.getMinBufferSize(
                    sampleRate,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                )
                val bufferBytes = maxOf(samples.size * 2, minBuf)
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build(),
                    )
                    .setAudioFormat(AudioFormatBuilderCompat.build(sampleRate))
                    .setBufferSizeInBytes(bufferBytes)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()

                track.write(samples, 0, samples.size)
                track.play()
                val totalMs = tones.sumOf { it.durationMs }.toLong() + 140L
                delay(totalMs)
                track.stop()
                track.release()
            }
        }
    }

    private fun synthesize(tones: List<Tone>, masterGain: Double): ShortArray {
        val totalSamples = tones.sumOf { (sampleRate * it.durationMs) / 1000 }
        val pcm = ShortArray(totalSamples)
        var offset = 0
        for (tone in tones) {
            val count = (sampleRate * tone.durationMs) / 1000
            var phase = 0.0
            for (i in 0 until count) {
                val t = i.toDouble() / count
                val freq = if (tone.slideToFreq != null) {
                    tone.freq + (tone.slideToFreq - tone.freq) * t
                } else {
                    tone.freq
                }
                phase += (2.0 * PI * freq) / sampleRate
                val attack = (i.toDouble() / (sampleRate * 0.004).coerceAtLeast(1.0)).coerceAtMost(1.0)
                val decay = exp(-3.4 * t)
                val env = attack * decay
                val sine = sin(phase)
                val noise = (Random.nextDouble(-1.0, 1.0)) * tone.noiseMix
                val wave = (sine * (1.0 - tone.noiseMix) + noise) * tone.volume * masterGain * env
                pcm[offset + i] = (wave.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
            }
            offset += count
        }
        return pcm
    }

    /** Warm, relaxed 6.4s marimba/lute-style pentatonic loop suitable for casual Ludo play. */
    private fun synthesizeAmbientLoop(): ShortArray {
        val noteMs = 400
        val progression = listOf(
            261.63, 329.63, 392.00, 329.63, // C major
            293.66, 349.23, 440.00, 349.23, // Dm
            329.63, 392.00, 493.88, 392.00, // Em
            261.63, 392.00, 523.25, 392.00, // C cadence
        )
        val bassNotes = listOf(
            130.81, 130.81, 130.81, 130.81,
            146.83, 146.83, 146.83, 146.83,
            164.81, 164.81, 164.81, 164.81,
            130.81, 130.81, 130.81, 130.81,
        )
        val samplesPerNote = (sampleRate * noteMs) / 1000
        val totalSamples = samplesPerNote * progression.size
        val pcm = ShortArray(totalSamples)

        var melPhase = 0.0
        var bassPhase = 0.0
        var overtonePhase = 0.0
        for (idx in progression.indices) {
            val fMel = progression[idx]
            val fBass = bassNotes[idx]
            val start = idx * samplesPerNote
            for (i in 0 until samplesPerNote) {
                val t = i.toDouble() / samplesPerNote
                melPhase += (2.0 * PI * fMel) / sampleRate
                overtonePhase += (2.0 * PI * (fMel * 2.0)) / sampleRate
                bassPhase += (2.0 * PI * fBass) / sampleRate
                val attack = (i.toDouble() / (sampleRate * 0.018).coerceAtLeast(1.0)).coerceAtMost(1.0)
                val decay = exp(-2.8 * t)
                val bassEnv = attack * exp(-1.5 * t)
                val mel = (sin(melPhase) * 0.78 + sin(overtonePhase) * 0.22) * 0.14 * attack * decay
                val bass = sin(bassPhase) * 0.09 * bassEnv
                val sample = (mel + bass).coerceIn(-0.9, 0.9)
                pcm[start + i] = (sample * Short.MAX_VALUE).toInt().toShort()
            }
        }
        return pcm
    }

    private object AudioFormatBuilderCompat {
        fun build(sampleRate: Int): AudioFormat = AudioFormat.Builder()
            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
            .setSampleRate(sampleRate)
            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
            .build()
    }
}
