package com.playereden.gridmates.crossroads

import androidx.compose.runtime.mutableStateOf
import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.SoundPool
import android.media.MediaPlayer
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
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
        return wav(pcm(cue))
    }

    fun wav(pcm: ShortArray): ByteArray {
        val b = ByteBuffer.allocate(44 + pcm.size * 2).order(ByteOrder.LITTLE_ENDIAN)
        b.put("RIFF".toByteArray()).putInt(36 + pcm.size * 2)
        b.put("WAVEfmt ".toByteArray()).putInt(16).putShort(1.toShort()).putShort(1.toShort())
        b.putInt(22050).putInt(44100).putShort(2.toShort()).putShort(16.toShort())
        b.put("data".toByteArray()).putInt(pcm.size * 2)
        pcm.forEach { b.putShort(it) }
        return b.array()
    }
}

/** Original 32-second repeating miniature, composed for this game.
 * Four eight-second phrases; gently plucked chord tones over a soft bass.
 * Every note envelope reaches zero before the loop boundary. */
internal object WoodlandMusic {
    const val RATE = 22050
    const val SECONDS = 32
    private val chords = arrayOf(
        intArrayOf(48, 60, 64, 67), intArrayOf(45, 57, 60, 64),
        intArrayOf(53, 60, 65, 69), intArrayOf(43, 59, 62, 67),
        intArrayOf(48, 60, 64, 67), intArrayOf(52, 59, 64, 67),
        intArrayOf(53, 60, 65, 69), intArrayOf(43, 59, 62, 67)
    )
    fun pcm(): ShortArray {
        val mix = DoubleArray(RATE * SECONDS)
        fun note(midi: Int, start: Double, duration: Double, gain: Double) {
            val hz = 440.0 * Math.pow(2.0, (midi - 69) / 12.0)
            val first = (start * RATE).toInt()
            val count = (duration * RATE).toInt().coerceAtMost(mix.size - first)
            for (i in 0 until count) {
                val t = i.toDouble() / RATE
                val envelope = minOf(1.0, t / .035, (duration - t) / .15).coerceAtLeast(0.0) * exp(-t * 2.5)
                val phase = 2 * Math.PI * hz * t
                mix[first + i] += gain * envelope * (sin(phase) + .22 * sin(2 * phase) + .07 * sin(3 * phase))
            }
        }
        chords.forEachIndexed { bar, chord ->
            val start = bar * 4.0
            note(chord[0], start, 1.8, .16)
            note(chord[0] + 12, start + 2, 1.7, .09)
            for (beat in 0..3) {
                note(chord[1 + (beat % 3)], start + beat + .25, .70, .13)
                note(chord[1 + ((beat + 1) % 3)] + 12, start + beat + .75, .24, .055)
            }
        }
        return ShortArray(mix.size) { (mix[it] * 24000).toInt().coerceIn(-32767,32767).toShort() }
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
    private var requested = false
    private var closed = false
    private var music: MediaPlayer? = null
    private var musicPrepared = false
    private var musicFailed = false
    private val activeStreams = ArrayDeque<Int>()
    private val lastCueTime = mutableMapOf<TabletopCue, Long>()
    var volume = .7f
    var musicVolume = 0f
        private set
    private val musicAttributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_GAME)
        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build()
    private val focus = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
        .setAudioAttributes(musicAttributes)
        .setOnAudioFocusChangeListener({ change ->
            if (!closed && foreground && requested) {
                focused = change == AudioManager.AUDIOFOCUS_GAIN
                if (change == AudioManager.AUDIOFOCUS_LOSS) requested = false
                if (!focused) stopEffects()
                updateMusicPlayback()
            }
        }, Handler(Looper.getMainLooper())).build()

    private val assetContext = context.applicationContext
    private val musicPrefs = assetContext.getSharedPreferences("crossroads_music_corner_v1", Context.MODE_PRIVATE)
    private var currentTrack = TabletopSoundtrack.resolve(musicPrefs.getString("track", null))
    private var mode = SoundtrackMode.restore(musicPrefs.getString("mode", null))
    private val rotation = SoundtrackRotation()
    private var userPaused = musicPrefs.getBoolean("paused", false)
    internal data class MusicState(val track: SoundtrackTrack, val status: String, val userPaused: Boolean, val mode: SoundtrackMode)
    private val observableMusic = mutableStateOf(MusicState(currentTrack, "Loading", userPaused, mode))
    val musicState: MusicState get() = observableMusic.value

    private fun publishMusicState() {
        val playing = musicPrepared && runCatching { music?.isPlaying == true }.getOrDefault(false)
        val status = when {
            musicFailed -> "Unavailable"
            !musicPrepared -> "Loading"
            playing -> "Playing"
            userPaused -> "Paused"
            musicVolume <= 0f -> "Muted"
            else -> "Paused"
        }
        observableMusic.value = MusicState(currentTrack, status, userPaused, mode)
    }

    fun selectTrack(id: String) {
        if (closed) return
        rotation.reset()
        val track = TabletopSoundtrack.resolve(id)
        musicPrefs.edit().putString("track", track.id).apply()
        loadTrack(track)
    }
    fun setRotationMode(value: SoundtrackMode) {
        if (closed || mode == value) return
        mode = value
        rotation.reset()
        musicPrefs.edit().putString("mode", mode.name).apply()
        publishMusicState()
    }
    fun nextTrack() {
        if (closed) return
        // Explicit skip advances even in repeat-one mode, but respects shuffle.
        val nextMode = if (mode == SoundtrackMode.REPEAT_ONE) SoundtrackMode.SEQUENTIAL else mode
        val track = rotation.next(currentTrack.id, nextMode)
        musicPrefs.edit().putString("track", track.id).apply()
        loadTrack(track)
    }
    fun previousTrack() {
        val tracks = TabletopSoundtrack.tracks
        selectTrack(tracks[(tracks.indexOf(currentTrack) + tracks.size - 1) % tracks.size].id)
    }
    fun setMusicPaused(paused: Boolean) {
        if (closed) return
        userPaused = paused
        musicPrefs.edit().putBoolean("paused", paused).apply()
        reconcileFocus()
        updateMusicPlayback()
    }

    init {
        pool.setOnLoadCompleteListener { _, id, status -> if (!closed && status == 0) ready.add(id) }
        TabletopCue.values().forEach { cue ->
            runCatching {
                val file = File(context.cacheDir, "crossroads_cue_v1_${cue.name}.wav")
                file.writeBytes(TabletopWave.wav(cue))
                ids[cue] = pool.load(file.absolutePath, 1)
            }
        }
        // Production assets are imported privately at build time. Missing assets stay silent.
        loadTrack(currentTrack)
    }

    private fun releaseMusic() {
        val old = music
        music = null
        musicPrepared = false
        old?.release()
    }

    private fun loadTrack(track: SoundtrackTrack) {
        if (closed) return
        releaseMusic()
        currentTrack = track
        musicFailed = false
        publishMusicState()
        runCatching {
            val player = MediaPlayer()
            music = player
            player.setAudioAttributes(musicAttributes)
            assetContext.assets.openFd("soundtrack/" + track.filename).use { fd ->
                player.setDataSource(fd.fileDescriptor, fd.startOffset, fd.length)
            }
            player.setOnPreparedListener {
                if (!closed && music === it) {
                    musicPrepared = true
                    reconcileFocus()
                    updateMusicPlayback()
                }
            }
            player.setOnCompletionListener {
                if (!closed && music === it) loadTrack(rotation.next(currentTrack.id, mode))
            }
            player.setOnErrorListener { failed, _, _ ->
                if (music === failed) {
                    musicFailed = true
                    releaseMusic()
                    reconcileFocus()
                    publishMusicState()
                }
                true
            }
            player.prepareAsync()
        }.onFailure {
            musicFailed = true
            releaseMusic()
            reconcileFocus()
            publishMusicState()
        }
    }

    private fun stopEffects() {
        activeStreams.forEach { pool.stop(it) }
        activeStreams.clear()
    }

    private fun needsFocus() = volume > 0f || (musicVolume > 0f && !userPaused && !musicFailed)

    private fun reconcileFocus() {
        if (!needsFocus()) {
            manager.abandonAudioFocusRequest(focus)
            requested = false
            focused = false
        } else requestFocus()
    }

    private fun requestFocus() {
        if (!foreground || closed || requested || !needsFocus()) return
        focused = manager.requestAudioFocus(focus) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        requested = focused
    }

    private fun updateMusicPlayback() {
        if (closed) return
        if (!musicPrepared || musicFailed) { publishMusicState(); return }
        val player = music ?: return
        runCatching {
            player.setVolume(musicVolume, musicVolume)
            if (foreground && focused && musicVolume > 0f && !userPaused) {
                if (!player.isPlaying) player.start()
            } else if (player.isPlaying) player.pause()
        }.onFailure { musicFailed = true; releaseMusic(); reconcileFocus() }
        publishMusicState()
    }

    fun setVolumes(sfx: Float, score: Float) {
        if (closed) return
        volume = sfx.coerceIn(0f, 1f)
        musicVolume = score.coerceIn(0f, 1f)
        if (volume == 0f) stopEffects()
        reconcileFocus()
        updateMusicPlayback()
    }

    fun setForeground(active: Boolean) {
        if (closed || foreground == active) return
        foreground = active
        if (!active) {
            stopEffects()
            manager.abandonAudioFocusRequest(focus)
            requested = false
            focused = false
        } else requestFocus()
        updateMusicPlayback()
    }

    fun play(cue: TabletopCue) {
        if (closed || !foreground || volume <= 0f) return
        val id = ids[cue] ?: return
        if (id !in ready) return
        if (!focused) return
        val now = SystemClock.elapsedRealtime()
        val minimumGap = when (cue) {
            TabletopCue.STEP -> 65L
            TabletopCue.CLICK -> 70L
            else -> 100L
        }
        val previous = lastCueTime[cue]
        if (previous != null && now - previous < minimumGap) return
        val balance = when (cue) {
            TabletopCue.STEP -> .48f
            TabletopCue.CLICK -> .65f
            TabletopCue.LAND -> .82f
            else -> 1f
        }
        val priority = when (cue) {
            TabletopCue.FINISH -> 4
            TabletopCue.FORK, TabletopCue.BENEFIT, TabletopCue.HAZARD, TabletopCue.MISCHIEF -> 3
            TabletopCue.ROLL, TabletopCue.SETTLE, TabletopCue.LAND -> 2
            else -> 1
        }
        val gain = volume.coerceIn(0f, 1f) * balance
        val stream = pool.play(id, gain, gain, priority, 0, 1f)
        if (stream != 0) {
            lastCueTime[cue] = now
            if (activeStreams.size >= 8) activeStreams.removeFirst()
            activeStreams.addLast(stream)
        }
    }

    override fun close() {
        if (closed) return
        setForeground(false)
        closed = true
        releaseMusic()
        pool.release()
    }
}
