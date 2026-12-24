package com.scope.app.service

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Native PCM synthesizer recreating the exact 4 timer tones from the Scope web app:
 * Bell (880Hz sine decay), Chime (1200->600Hz sweep), Digital (800/1000/800Hz square),
 * and Alarm (440->880Hz sawtooth).
 */
object AlarmSynthesizer {
    private const val SAMPLE_RATE = 22050
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var loopJob: Job? = null

    fun playOnce(soundType: String) {
        scope.launch {
            playBuffer(synthesize(soundType))
        }
    }

    fun startLoop(soundType: String) {
        stop()
        loopJob = scope.launch {
            val pcm = synthesize(soundType)
            while (isActive) {
                playBuffer(pcm)
                delay(2500L)
            }
        }
    }

    fun stop() {
        loopJob?.cancel()
        loopJob = null
    }

    private fun synthesize(soundType: String): ShortArray {
        return when (soundType) {
            "Chime" -> {
                val durationSec = 1.5
                val count = (SAMPLE_RATE * durationSec).toInt()
                ShortArray(count) { i ->
                    val t = i.toDouble() / SAMPLE_RATE
                    val freq = 1200.0 - (600.0 * (t / durationSec))
                    val phase = 2.0 * PI * (1200.0 * t - 300.0 * (t * t) / durationSec)
                    val env = if (t < 0.1) (t / 0.1) else exp(-4.5 * (t - 0.1))
                    val sample = sin(phase) * env * 0.35
                    (sample.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
                }
            }
            "Digital" -> {
                val durationSec = 0.4
                val count = (SAMPLE_RATE * durationSec).toInt()
                ShortArray(count) { i ->
                    val t = i.toDouble() / SAMPLE_RATE
                    val freq = when {
                        t < 0.1 -> 800.0
                        t < 0.2 -> 1000.0
                        else -> 800.0
                    }
                    val sq = if (sin(2.0 * PI * freq * t) >= 0.0) 1.0 else -1.0
                    val env = if (t < 0.35) 0.18 else 0.0
                    (sq * env * Short.MAX_VALUE).toInt().toShort()
                }
            }
            "Alarm" -> {
                val durationSec = 0.5
                val count = (SAMPLE_RATE * durationSec).toInt()
                ShortArray(count) { i ->
                    val t = i.toDouble() / SAMPLE_RATE
                    val phase = 440.0 * t + 440.0 * (t * t)
                    val frac = phase - kotlin.math.floor(phase)
                    val saw = 2.0 * frac - 1.0
                    val env = (0.2 * (1.0 - t / durationSec)).coerceAtLeast(0.0)
                    (saw * env * Short.MAX_VALUE).toInt().toShort()
                }
            }
            else -> { // Bell (default)
                val durationSec = 2.0
                val count = (SAMPLE_RATE * durationSec).toInt()
                ShortArray(count) { i ->
                    val t = i.toDouble() / SAMPLE_RATE
                    val env = if (t < 0.05) (t / 0.05) else exp(-3.5 * (t - 0.05))
                    val sample = sin(2.0 * PI * 880.0 * t) * env * 0.4
                    (sample.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
                }
            }
        }
    }

    private fun playBuffer(pcm: ShortArray) {
        var track: AudioTrack? = null
        try {
            val byteLen = pcm.size * 2
            track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(SAMPLE_RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(byteLen.coerceAtLeast(AudioTrack.getMinBufferSize(SAMPLE_RATE, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT)))
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            track.write(pcm, 0, pcm.size)
            track.play()
            val sleepMs = (pcm.size.toLong() * 1000L) / SAMPLE_RATE + 50L
            Thread.sleep(sleepMs)
        } catch (_: Exception) {
        } finally {
            try {
                track?.stop()
                track?.release()
            } catch (_: Exception) {
            }
        }
    }
}
