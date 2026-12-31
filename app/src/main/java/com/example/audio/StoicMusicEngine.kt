package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Real-time procedural Stoic ambient soundscape synthesizer (D Dorian meditative harmonic pad
 * with slow breathing LFOs and soft contemplative chimes). Works 100% offline with zero external files.
 */
class StoicMusicEngine {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var playbackJob: Job? = null

    @Volatile
    private var targetGain: Float = 0.24f

    @Volatile
    private var isRunning: Boolean = false

    fun start() {
        if (isRunning) return
        isRunning = true
        playbackJob?.cancel()
        playbackJob = scope.launch {
            val sampleRate = 22050
            val bufferSamples = 2048
            val minBufBytes = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(bufferSamples * 2)

            val track = runCatching {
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
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .setBufferSizeInBytes(minBufBytes * 2)
                    .build()
            }.getOrNull() ?: run {
                isRunning = false
                return@launch
            }

            try {
                track.play()
                val pcm = ShortArray(bufferSamples)
                var sampleIndex = 0L
                val twoPiOverSr = (2.0 * PI) / sampleRate

                // Contemplative D-Dorian chime tones (D4, A3, F4, E4, C4, G4)
                val chimeNotes = doubleArrayOf(293.66, 220.0, 349.23, 329.63, 261.63, 392.00)
                val chimeIntervalSeconds = 7.5
                var currentEnvelope = 0.0

                while (isActive && isRunning) {
                    val masterGain = targetGain.toDouble()
                    for (i in 0 until bufferSamples) {
                        val t = sampleIndex.toDouble() / sampleRate

                        // Smooth fade-in over first ~2 seconds
                        if (currentEnvelope < 1.0) {
                            currentEnvelope = (currentEnvelope + 1.0 / (sampleRate * 2.0)).coerceAtMost(1.0)
                        }

                        // Slow organic breathing modulators
                        val breath1 = 0.55 + 0.45 * sin(2.0 * PI * 0.055 * t)
                        val breath2 = 0.50 + 0.50 * sin(2.0 * PI * 0.038 * t + 1.3)
                        val breath3 = 0.50 + 0.50 * sin(2.0 * PI * 0.072 * t + 2.7)

                        // Deep Stoic drone foundation (D2 + A2 + warm D3/F3/A3/C4 harmonic pad)
                        val d2 = sin(twoPiOverSr * 73.42 * sampleIndex) * 0.30
                        val a2 = sin(twoPiOverSr * 110.00 * sampleIndex) * 0.22 * breath1
                        val d3 = sin(twoPiOverSr * 146.83 * sampleIndex) * 0.16 * breath2
                        val f3 = sin(twoPiOverSr * 174.61 * sampleIndex) * 0.11 * breath3
                        val a3 = sin(twoPiOverSr * 220.00 * sampleIndex) * 0.08 * breath1
                        val c4 = sin(twoPiOverSr * 261.63 * sampleIndex) * 0.06 * breath2

                        // Gentle contemplative bell chime every 7.5s
                        val chimeCycle = (t / chimeIntervalSeconds).toInt()
                        val chimeAge = t - chimeCycle * chimeIntervalSeconds
                        val chimeFreq = chimeNotes[chimeCycle % chimeNotes.size]
                        val chimeAttack = (chimeAge / 0.18).coerceIn(0.0, 1.0)
                        val chimeDecay = exp(-chimeAge * 0.65)
                        val chime = (
                            sin(twoPiOverSr * chimeFreq * sampleIndex) * 0.11 +
                                sin(twoPiOverSr * (chimeFreq * 2.0) * sampleIndex) * 0.03
                            ) * chimeAttack * chimeDecay

                        val mixed = (d2 + a2 + d3 + f3 + a3 + c4 + chime) * masterGain * currentEnvelope
                        val clamped = mixed.coerceIn(-0.95, 0.95)
                        pcm[i] = (clamped * Short.MAX_VALUE).toInt().toShort()
                        sampleIndex++
                    }
                    track.write(pcm, 0, pcm.size)
                }
            } catch (_: Throwable) {
                // Gracefully exit on audio interruption
            } finally {
                runCatching {
                    track.pause()
                    track.flush()
                    track.release()
                }
            }
        }
    }

    fun stop() {
        isRunning = false
        playbackJob?.cancel()
        playbackJob = null
    }
}

object YouTubeUrlParser {
    private val patterns = listOf(
        Regex("""(?:youtu\.be/)([A-Za-z0-9_-]{11})"""),
        Regex("""(?:youtube\.com/watch\?[^#\s]*v=)([A-Za-z0-9_-]{11})"""),
        Regex("""(?:music\.youtube\.com/watch\?[^#\s]*v=)([A-Za-z0-9_-]{11})"""),
        Regex("""(?:youtube\.com/embed/)([A-Za-z0-9_-]{11})"""),
        Regex("""(?:youtube\.com/live/)([A-Za-z0-9_-]{11})"""),
        Regex("""(?:youtube\.com/shorts/)([A-Za-z0-9_-]{11})""")
    )

    fun extractVideoId(rawUrl: String): String? {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) return null
        for (regex in patterns) {
            val match = regex.find(trimmed)
            val id = match?.groupValues?.getOrNull(1)
            if (!id.isNullOrBlank()) return id
        }
        return null
    }
}
