package com.hex.gitareader.player

import android.content.Context
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** What is playing right now. Only one verse can play at a time. */
data class PlaybackState(
    val chapter: Int = 0,
    val verse: Int = 0,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val buffering: Boolean = false
) {
    val isActive: Boolean get() = chapter > 0

    fun matches(otherChapter: Int, otherVerse: Int): Boolean =
        chapter == otherChapter && verse == otherVerse

    val progress: Float
        get() = if (durationMs > 0L) {
            (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
        } else {
            0f
        }
}

/**
 * Owns the single ExoPlayer instance. Lives in [com.hex.gitareader.di.AppContainer]
 * so playback survives navigation between screens; it is stopped when the app
 * leaves the foreground because this build has no foreground service yet.
 *
 * The recordings are bundled as assets, so a verse is addressed by
 * `asset:///audio/<chapter>/<verse>.mp3` and never touches the network.
 */
class PlaybackController(context: Context) {

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(Dispatchers.Main.immediate + SupervisorJob())

    private val _state = MutableStateFlow(PlaybackState())
    val state: StateFlow<PlaybackState> = _state.asStateFlow()

    private var player: ExoPlayer? = null
    private var ticker: Job? = null

    private val listener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _state.update { it.copy(isPlaying = isPlaying) }
            if (isPlaying) startTicker() else stopTicker()
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            val duration = player?.duration?.coerceAtLeast(0L) ?: 0L
            _state.update {
                it.copy(
                    buffering = playbackState == Player.STATE_BUFFERING,
                    durationMs = if (duration > 0L) duration else it.durationMs
                )
            }
            if (playbackState == Player.STATE_ENDED) {
                // Only reached if looping is ever turned off: stop cleanly rather
                // than seeking back with playWhenReady still true, which restarts it.
                player?.pause()
                player?.seekTo(0L)
                _state.update { it.copy(isPlaying = false, positionMs = 0L) }
                stopTicker()
            }
        }
    }

    private fun ensurePlayer(): ExoPlayer {
        player?.let { return it }
        val created = ExoPlayer.Builder(appContext).build()
        created.setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(C.USAGE_MEDIA)
                .setContentType(C.AUDIO_CONTENT_TYPE_SPEECH)
                .build(),
            /* handleAudioFocus = */ true
        )
        // Pause when headphones are unplugged.
        created.setHandleAudioBecomingNoisy(true)
        // A verse repeats for as long as its page is open; leaving the page stops it.
        created.repeatMode = Player.REPEAT_MODE_ONE
        created.addListener(listener)
        player = created
        return created
    }

    /**
     * Starts [chapter].[verse], or pauses it if that verse is already loaded.
     */
    fun toggle(chapter: Int, verse: Int, assetPath: String) {
        val exo = ensurePlayer()
        val current = _state.value
        if (current.matches(chapter, verse)) {
            if (exo.isPlaying) exo.pause() else exo.play()
            return
        }
        exo.setMediaItem(MediaItem.fromUri("asset:///$assetPath"))
        exo.prepare()
        exo.play()
        _state.value = PlaybackState(
            chapter = chapter,
            verse = verse,
            isPlaying = true,
            buffering = true
        )
        startTicker()
    }

    fun pause() {
        player?.pause()
    }

    /** Stops and forgets the current verse; used when the app is backgrounded. */
    fun stop() {
        player?.pause()
        player?.clearMediaItems()
        stopTicker()
        _state.value = PlaybackState()
    }

    fun release() {
        stopTicker()
        player?.release()
        player = null
        _state.value = PlaybackState()
    }

    private fun startTicker() {
        if (ticker?.isActive == true) return
        ticker = scope.launch {
            while (true) {
                val exo = player ?: break
                val position = exo.currentPosition.coerceAtLeast(0L)
                val duration = exo.duration.coerceAtLeast(0L)
                _state.update {
                    it.copy(
                        positionMs = position,
                        durationMs = if (duration > 0L) duration else it.durationMs
                    )
                }
                delay(250L)
            }
        }
    }

    private fun stopTicker() {
        ticker?.cancel()
        ticker = null
    }
}
