package com.playereden.gridmates.crossroads

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.SoundPool
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.exp
import kotlin.math.sin

/** Original synthesized tabletop cues. No downloads, sampled recordings or game RNG. */
internal enum class TabletopCue(val notes: List<Int>, val durationMs: Int) {
    CLICK(listOf(540), 65),
    ROLL(listOf(280, 410, 330, 490), 320),
    SETTLE(listOf(220, 490), 105),
    STEP(listOf(380), 75),
    LAND(listOf(260, 520), 130),
    FORK(listOf(523, 659), 250),
    BENEFIT(listOf(523, 659, 784), 390),
    HAZARD(listOf(330, 220), 290),
    MISCHIEF(listOf(660, 440, 587), 330),
    FINISH(listOf(523, 659, 784, 1047), 560)
}

internal object TabletopWave {
    fun pcm(cue: TabletopCue): ShortArray {
        val rate = 22050
        val count = rate * cue.durationMs / 1000
        val segment = count / cue.notes.size
        return ShortArray(count) { i ->
            val note = (i / segment).coerceAtMost(cue.notes.lastIndex)
            val t = (i % segment).toDouble() / rate
            val f = cue.notes[note].toDouble()
            val envelope = (t * 450).coerceAtMost(1.0) * exp(-t * 34)
            val wave = sin(2 * Math.PI * f * t) + .28 * sin(2 * Math.PI * f * 2.37 * t)
            (wave * envelope * 10500).toInt().coerceIn(-32767, 32767).toShort()
        }
    }

    fun wav(cue: TabletopCue): ByteArray {
        val pcm = pcm(cue)
        val b = ByteBuffer.allocate(44 + pcm.size * 2).order(ByteOrder.LITTLE_ENDIAN)
        b.put("RIFF".toByteArray()).putInt(36 + pcm.size * 2)
        b.put("WAVEfmt ".toByteArray()).putInt(16).putShort(1.toShort()).putShort(1.toShort())
        b.putInt(22050).putInt(44100).putShort(2.toShort()).putShort(16.toShort())
        b.put("data".toByteArray()).putInt(pcm.size * 2)
        pcm.forEach { b.putShort(it) }
        return b.array()
    }
}

/** Activity-scoped, bounded SoundPool; never plays without foreground and audio focus. */
internal class CrossroadsAudio(context: Context) : AutoCloseable {
    private val manager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val attributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_GAME)
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()
    private val pool = SoundPool.Builder().setMaxStreams(3).setAudioAttributes(attributes).build()
    private val ids = mutableMapOf<TabletopCue, Int>()
    private val ready = mutableSetOf<Int>()
    private var foreground = false
    private var focused = false
    private var closed = false
    var volume = .7f
    private val focus = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
        .setAudioAttributes(attributes)
        .setOnAudioFocusChangeListener { change ->
            focused = change == AudioManager.AUDIOFOCUS_GAIN
            if (!focused) pool.autoPause()
        }.build()

    init {
        pool.setOnLoadCompleteListener { _, id, status -> if (!closed && status == 0) ready.add(id) }
        TabletopCue.values().forEach { cue ->
            runCatching {
                val file = File(context.cacheDir, "crossroads_cue_v1_${cue.name}.wav")
                file.writeBytes(TabletopWave.wav(cue))
                ids[cue] = pool.load(file.absolutePath, 1)
            }
        }
    }

    fun setForeground(active: Boolean) {
        if (closed || foreground == active) return
        foreground = active
        if (!active) {
            pool.autoPause()
            manager.abandonAudioFocusRequest(focus)
            focused = false
        }
    }

    fun play(cue: TabletopCue) {
        if (closed || !foreground || volume <= 0f) return
        val id = ids[cue] ?: return
        if (id !in ready) return
        if (!focused) focused = manager.requestAudioFocus(focus) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        if (!focused) return
        val gain = volume.coerceIn(0f, 1f)
        pool.play(id, gain, gain, 1, 0, 1f)
    }

    override fun close() {
        if (closed) return
        setForeground(false)
        closed = true
        pool.release()
    }
}
