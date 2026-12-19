package com.playereden.gridmates.crossroads

import androidx.compose.runtime.mutableStateOf
import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.SoundPool
import androidx.media3.common.AudioAttributes as Media3AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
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
        val mix = DoubleArray(count)
        // Fixed local seed: texture never touches match randomness.
        val noise = kotlin.random.Random(701 + cue.ordinal)
        fun impact(atMs: Int, frequency: Double, gain: Double, decay: Double) {
            val start = atMs * rate / 1000
            var filtered = 0.0
            for (i in start until count) {
                val t = (i - start).toDouble() / rate
                if (t > .095) break
                filtered = .65 * filtered + .35 * (noise.nextDouble() * 2 - 1)
                val envelope = minOf(1.0, t / .0015, (.095 - t) / .008)
                    .coerceAtLeast(0.0) * exp(-t * decay)
                val phase = 2 * Math.PI * frequency * t
                mix[i] += gain * envelope * (.55 * sin(phase) +
                    .23 * sin(phase * 2.71) + .12 * sin(phase * 4.13) + .30 * filtered)
            }
        }
        when (cue) {
            TabletopCue.CLICK -> impact(0, 740.0, .42, 105.0)
            TabletopCue.STEP -> impact(0, 390.0, .55, 85.0)
            TabletopCue.LAND -> {
                impact(0, 240.0, .82, 53.0)
                impact(19, 570.0, .22, 100.0)
            }
            TabletopCue.SETTLE -> {
                impact(0, 310.0, .88, 70.0)
                impact(23, 680.0, .30, 105.0)
            }
            TabletopCue.ROLL -> {
                val times = intArrayOf(0, 34, 73, 116, 165, 224, 267)
                times.forEachIndexed { i, ms ->
                    impact(ms, 350.0 + noise.nextDouble() * 390.0,
                        .78 - i * .065, 82.0 + i * 5)
                }
            }
            else -> {
                val segment = count / cue.notes.size
                cue.notes.forEachIndexed { index, frequency ->
                    val start = index * segment
                    val length = if (index == cue.notes.lastIndex) count - start else segment
                    for (j in 0 until length) {
                        val t = j.toDouble() / rate
                        val tail = (length - 1 - j).toDouble() / rate
                        val envelope = minOf(1.0, t / .006, tail / .014)
                            .coerceAtLeast(0.0) * exp(-t * 19)
                        val phase = 2 * Math.PI * frequency * t
                        mix[start + j] += .82 * envelope *
                            (sin(phase) + .19 * sin(phase * 2) + .08 * sin(phase * 3))
                    }
                }
            }
        }
        return ShortArray(count) { i ->
            val edge = minOf(1.0, i / 44.0, (count - 1 - i) / 132.0).coerceAtLeast(0.0)
            (mix[i] * edge * 12500).toInt().coerceIn(-19000, 19000).toShort()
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

/** Playback intent is independent of decoder readiness and audible state. */
internal object CrossroadsPlaybackGate {
    fun mayPlay(foreground: Boolean, focused: Boolean, volume: Float, paused: Boolean): Boolean =
        foreground && focused && volume > 0f && !paused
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
    private var lastFocusAttemptAt: Long? = null
    private var closed = false
    private var music: ExoPlayer? = null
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
            !foreground -> "Suspended"
            !focused -> "Audio interrupted"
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
                val file = File(context.cacheDir, "crossroads_cue_v2_${cue.name}.wav")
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
            val player = ExoPlayer.Builder(assetContext).build()
            music = player
            // Crossroads owns audio focus for both music and short effects.
            player.setAudioAttributes(
                Media3AudioAttributes.Builder()
                    .setUsage(C.USAGE_GAME)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC).build(),
                false
            )
            player.playWhenReady = false
            player.volume = musicVolume
            player.addListener(object : Player.Listener {
                override fun onPlaybackStateChanged(playbackState: Int) {
                    if (closed || music !== player) return
                    when (playbackState) {
                        Player.STATE_READY -> {
                            musicPrepared = true
                            reconcileFocus()
                            updateMusicPlayback()
                        }
                        Player.STATE_ENDED -> {
                            val next = rotation.next(currentTrack.id, mode)
                            musicPrefs.edit().putString("track", next.id).apply()
                            loadTrack(next)
                        }
                        else -> publishMusicState()
                    }
                }
                override fun onIsPlayingChanged(isPlaying: Boolean) {
                    if (!closed && music === player) publishMusicState()
                }
                override fun onPlayerError(error: PlaybackException) {
                    if (!closed && music === player) {
                        musicFailed = true
                        releaseMusic()
                        reconcileFocus()
                        publishMusicState()
                    }
                }
            })
            player.setMediaItem(MediaItem.fromUri("asset:///soundtrack/" + track.filename))
            player.prepare()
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
        lastFocusAttemptAt = SystemClock.elapsedRealtime()
        focused = manager.requestAudioFocus(focus) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        requested = focused
    }

    private fun updateMusicPlayback() {
        if (closed) return
        if (musicFailed) { publishMusicState(); return }
        val player = music ?: return
        runCatching {
            player.volume = musicVolume
            // playWhenReady is intent, unlike isPlaying which becomes false during buffering.
            // Always revoke intent on pause/focus loss, even if not currently audible.
            player.playWhenReady = CrossroadsPlaybackGate.mayPlay(foreground, focused, musicVolume, userPaused)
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
        if (closed || !foreground) return
        val now = SystemClock.elapsedRealtime()
        // Gameplay events may recover music even with SFX muted. Bound
        // requests after denial; a retained transient focus request is
        // still handled by Android's focus callback, not another request.
        val lastAttempt = lastFocusAttemptAt
        if (!focused && !requested && needsFocus() &&
            (lastAttempt == null || now - lastAttempt >= 2_000L)) {
            requestFocus()
            updateMusicPlayback()
        }
        if (!focused || volume <= 0f) return
        val id = ids[cue] ?: return
        if (id !in ready) return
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
