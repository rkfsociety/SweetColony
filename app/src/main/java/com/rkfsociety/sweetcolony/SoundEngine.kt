package com.rkfsociety.sweetcolony

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Процедурный звуковой движок игры: фоновая музыка и звуковые эффекты (SFX),
 * синтезируемые в PCM без внешних аудиофайлов и зависимостей.
 */
class SoundEngine(context: Context) {
    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
    private val executor = Executors.newFixedThreadPool(2)

    var soundEnabled by mutableStateOf(prefs.getBoolean(KEY_SOUND_ENABLED, true))
        private set
    var musicEnabled by mutableStateOf(prefs.getBoolean(KEY_MUSIC_ENABLED, true))
        private set
    var soundVolume by mutableFloatStateOf(prefs.getFloat(KEY_SOUND_VOLUME, 0.8f))
        private set
    var musicVolume by mutableFloatStateOf(prefs.getFloat(KEY_MUSIC_VOLUME, 0.5f))
        private set

    private var musicTrack: AudioTrack? = null
    private var appActive = false
    private var released = false
    private var lastPickupTimeMs = 0L
    private var lastPitTimeMs = 0L
    private var pickupPitchStep = 0

    private val tapPcm by lazy { synthToneSequence(listOf(Note(660.0, 0.045, 0.35))) }
    private val placePcm by lazy {
        synthToneSequence(listOf(Note(392.0, 0.055, 0.45), Note(523.25, 0.075, 0.45, offsetSec = 0.03)))
    }
    private val pickupNotes = listOf(587.33, 659.25, 783.99, 880.0, 987.77)
    private val pickupPcms by lazy {
        pickupNotes.map { freq -> synthToneSequence(listOf(Note(freq, 0.075, 0.32))) }
    }
    private val pitPcm by lazy {
        synthToneSequence(listOf(Note(293.66, 0.07, 0.32), Note(220.0, 0.09, 0.25, offsetSec = 0.02)))
    }
    private val winPcm by lazy {
        synthToneSequence(
            listOf(
                Note(523.25, 0.14, 0.45, offsetSec = 0.00),
                Note(659.25, 0.14, 0.45, offsetSec = 0.10),
                Note(783.99, 0.16, 0.45, offsetSec = 0.20),
                Note(1046.50, 0.34, 0.50, offsetSec = 0.30),
            )
        )
    }
    private val losePcm by lazy {
        synthToneSequence(
            listOf(
                Note(392.00, 0.16, 0.40, offsetSec = 0.00),
                Note(349.23, 0.16, 0.40, offsetSec = 0.14),
                Note(293.66, 0.32, 0.42, offsetSec = 0.28),
            )
        )
    }

    fun updateSoundEnabled(enabled: Boolean) {
        soundEnabled = enabled
        prefs.edit().putBoolean(KEY_SOUND_ENABLED, enabled).apply()
    }

    fun updateMusicEnabled(enabled: Boolean) {
        musicEnabled = enabled
        prefs.edit().putBoolean(KEY_MUSIC_ENABLED, enabled).apply()
        syncMusicPlayback()
    }

    fun updateSoundVolume(volume: Float) {
        soundVolume = volume.coerceIn(0f, 1f)
        prefs.edit().putFloat(KEY_SOUND_VOLUME, soundVolume).apply()
    }

    fun updateMusicVolume(volume: Float) {
        musicVolume = volume.coerceIn(0f, 1f)
        prefs.edit().putFloat(KEY_MUSIC_VOLUME, musicVolume).apply()
        runCatching { musicTrack?.setVolume(effectiveMusicVolume()) }
    }

    fun onResume() {
        appActive = true
        syncMusicPlayback()
    }

    fun onPause() {
        appActive = false
        syncMusicPlayback()
    }

    fun playTap() = playSfx(tapPcm)

    fun playPlaceNest() = playSfx(placePcm)

    fun playSugarPickup() {
        val now = System.currentTimeMillis()
        if (now - lastPickupTimeMs < 55L) return
        lastPickupTimeMs = now
        val pcm = pickupPcms[pickupPitchStep % pickupPcms.size]
        pickupPitchStep++
        playSfx(pcm)
    }

    fun playPitDrop() {
        val now = System.currentTimeMillis()
        if (now - lastPitTimeMs < 70L) return
        lastPitTimeMs = now
        playSfx(pitPcm)
    }

    fun playWin() = playSfx(winPcm)

    fun playLose() = playSfx(losePcm)

    fun release() {
        released = true
        appActive = false
        runCatching {
            musicTrack?.pause()
            musicTrack?.flush()
            musicTrack?.release()
        }
        musicTrack = null
        executor.shutdownNow()
    }

    private fun effectiveMusicVolume(): Float = musicVolume * 0.45f

    private fun syncMusicPlayback() {
        if (released) return
        val shouldPlay = appActive && musicEnabled
        executor.execute {
            if (released) return@execute
            if (shouldPlay) {
                ensureMusicTrack()
                runCatching {
                    musicTrack?.setVolume(effectiveMusicVolume())
                    if (musicTrack?.playState != AudioTrack.PLAYSTATE_PLAYING) {
                        musicTrack?.play()
                    }
                }
            } else {
                runCatching {
                    if (musicTrack?.playState == AudioTrack.PLAYSTATE_PLAYING) {
                        musicTrack?.pause()
                    }
                }
            }
        }
    }

    private fun ensureMusicTrack() {
        if (musicTrack != null) return
        val pcm = synthMusicLoop()
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
            .build()
        val format = AudioFormat.Builder()
            .setSampleRate(SAMPLE_RATE)
            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
            .build()
        val track = AudioTrack.Builder()
            .setAudioAttributes(attrs)
            .setAudioFormat(format)
            .setBufferSizeInBytes(pcm.size * 2)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()
        track.write(pcm, 0, pcm.size)
        track.setLoopPoints(0, pcm.size, -1)
        musicTrack = track
    }

    private fun playSfx(pcm: ShortArray) {
        if (released || !soundEnabled || soundVolume <= 0.01f) return
        val vol = soundVolume
        executor.execute {
            if (released) return@execute
            runCatching {
                val attrs = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
                val format = AudioFormat.Builder()
                    .setSampleRate(SAMPLE_RATE)
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
                val track = AudioTrack.Builder()
                    .setAudioAttributes(attrs)
                    .setAudioFormat(format)
                    .setBufferSizeInBytes(pcm.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                track.write(pcm, 0, pcm.size)
                track.setVolume(vol)
                track.play()
                val durationMs = (pcm.size * 1000L / SAMPLE_RATE) + 40L
                Thread.sleep(durationMs)
                track.stop()
                track.release()
            }
        }
    }

    private data class Note(
        val freq: Double,
        val durationSec: Double,
        val amp: Double,
        val offsetSec: Double = 0.0,
    )

    private fun synthToneSequence(notes: List<Note>): ShortArray {
        val totalSec = notes.maxOf { it.offsetSec + it.durationSec } + 0.02
        val len = (totalSec * SAMPLE_RATE).toInt().coerceAtLeast(1)
        val buf = DoubleArray(len)
        for (note in notes) {
            val start = (note.offsetSec * SAMPLE_RATE).toInt()
            val count = (note.durationSec * SAMPLE_RATE).toInt()
            for (i in 0 until count) {
                val idx = start + i
                if (idx >= len) break
                val t = i.toDouble() / SAMPLE_RATE
                val env = (1.0 - exp(-t / 0.006)) * exp(-t / (note.durationSec * 0.42))
                val wave = sin(2.0 * PI * note.freq * t) + 0.25 * sin(4.0 * PI * note.freq * t)
                buf[idx] += wave * note.amp * env * 0.75
            }
        }
        return ShortArray(len) { i ->
            (buf[i].coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
        }
    }

    /**
     * Мягкий 8-тактовый музыкальный луп в тёплом мажорном ладу (C — Am — F — G),
     * бесшовно зацикливается через MODE_STATIC.
     */
    private fun synthMusicLoop(): ShortArray {
        val stepSec = 0.28
        val steps = 32
        val len = (steps * stepSec * SAMPLE_RATE).toInt()
        val buf = DoubleArray(len)

        // Басовая линия (1-я и 5-я ступени каждого аккорда)
        val bass = doubleArrayOf(
            130.81, 0.0, 196.00, 0.0, 130.81, 0.0, 196.00, 0.0, // C
            110.00, 0.0, 164.81, 0.0, 110.00, 0.0, 164.81, 0.0, // Am
            87.31, 0.0, 130.81, 0.0, 87.31, 0.0, 130.81, 0.0,   // F
            98.00, 0.0, 146.83, 0.0, 98.00, 0.0, 146.83, 0.0,   // G
        )
        // Лёгкое маримба-арпеджио
        val melody = doubleArrayOf(
            523.25, 659.25, 783.99, 659.25, 523.25, 659.25, 783.99, 1046.50,
            440.00, 523.25, 659.25, 523.25, 440.00, 523.25, 659.25, 880.00,
            349.23, 440.00, 523.25, 440.00, 349.23, 440.00, 523.25, 698.46,
            392.00, 493.88, 587.33, 493.88, 392.00, 493.88, 587.33, 783.99,
        )

        for (step in 0 until steps) {
            val start = (step * stepSec * SAMPLE_RATE).toInt()
            val dur = stepSec * 1.45
            val count = (dur * SAMPLE_RATE).toInt()
            val bf = bass[step]
            val mf = melody[step]
            for (i in 0 until count) {
                val idx = (start + i) % len
                val t = i.toDouble() / SAMPLE_RATE
                if (bf > 0.0) {
                    val bEnv = (1.0 - exp(-t / 0.015)) * exp(-t / 0.35)
                    buf[idx] += sin(2.0 * PI * bf * t) * 0.24 * bEnv
                }
                if (mf > 0.0) {
                    val mEnv = (1.0 - exp(-t / 0.008)) * exp(-t / 0.20)
                    val tone = sin(2.0 * PI * mf * t) + 0.18 * sin(4.0 * PI * mf * t)
                    buf[idx] += tone * 0.16 * mEnv
                }
            }
        }
        return ShortArray(len) { i ->
            (buf[i].coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
        }
    }

    companion object {
        private const val SAMPLE_RATE = 44100
        private const val KEY_SOUND_ENABLED = "sound_enabled"
        private const val KEY_MUSIC_ENABLED = "music_enabled"
        private const val KEY_SOUND_VOLUME = "sound_volume"
        private const val KEY_MUSIC_VOLUME = "music_volume"
    }
}
