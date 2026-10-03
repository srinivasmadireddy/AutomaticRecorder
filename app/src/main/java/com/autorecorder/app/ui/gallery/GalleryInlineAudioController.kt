package com.autorecorder.app.ui.gallery

import android.content.Context
import androidx.core.net.toUri
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.autorecorder.app.database.RecordingEntity
import com.autorecorder.app.util.AppLog
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class GalleryInlinePlaybackState(
    val activeRecordingId: Long? = null,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L
) {
    fun isActiveFor(recordingId: Long): Boolean = activeRecordingId == recordingId
}

/**
 * Single shared ExoPlayer for inline audio previews on the gallery list.
 * Only one recording plays at a time; state survives list scroll while the screen ViewModel lives.
 */
class GalleryInlineAudioController(
    context: Context,
    private val scope: CoroutineScope,
    private val emit: (GalleryInlinePlaybackState) -> Unit
) {
    private var state = GalleryInlinePlaybackState()
    private var progressJob: Job? = null
    private var pendingSeekFraction: Float? = null

    private val player = ExoPlayer.Builder(context).build().apply {
        playWhenReady = false
        setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(C.USAGE_MEDIA)
                .setContentType(C.AUDIO_CONTENT_TYPE_SPEECH)
                .build(),
            true
        )
        addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                updateState {
                    copy(
                        isPlaying = isPlaying && activeRecordingId != null,
                        isBuffering = false
                    )
                }
                if (isPlaying) startProgressTicker() else stopProgressTicker()
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                when (playbackState) {
                    Player.STATE_BUFFERING -> updateState { copy(isBuffering = true) }
                    Player.STATE_READY -> {
                        val d = duration
                        updateState {
                            copy(
                                isBuffering = false,
                                durationMs = if (d > 0) d else durationMs
                            )
                        }
                        syncPositionOnce()
                        pendingSeekFraction?.let { fraction ->
                            pendingSeekFraction = null
                            state.activeRecordingId?.let { id -> seek(id, fraction) }
                        }
                    }
                    Player.STATE_ENDED -> {
                        pause()
                        seekTo(0)
                        updateState {
                            copy(isPlaying = false, isBuffering = false, positionMs = 0L)
                        }
                        stopProgressTicker()
                    }
                }
            }

            override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                AppLog.e("GalleryAudio", "Inline playback error: ${error.message}", error)
                updateState { copy(isPlaying = false, isBuffering = false) }
                stopProgressTicker()
            }
        })
    }

    fun playbackState(): GalleryInlinePlaybackState = state

    fun togglePlayPause(recording: RecordingEntity) {
        if (recording.videoAvailable) return
        val file = File(recording.filePath)
        if (!file.exists()) return

        if (state.activeRecordingId == recording.id) {
            if (player.isPlaying) player.pause() else {
                player.playWhenReady = true
                player.play()
            }
            return
        }

        state = state.copy(
            activeRecordingId = recording.id,
            isPlaying = false,
            isBuffering = true,
            positionMs = 0L,
            durationMs = recording.durationMillis.coerceAtLeast(0L)
        )
        emit(state)

        player.setMediaItem(MediaItem.fromUri(file.toUri()))
        player.prepare()
        player.playWhenReady = true
        player.play()
    }

    fun seekTo(recording: RecordingEntity, fraction: Float) {
        if (recording.videoAvailable) return
        val clamped = fraction.coerceIn(0f, 1f)
        if (state.activeRecordingId != recording.id) {
            pendingSeekFraction = clamped
            togglePlayPause(recording)
            return
        }
        seek(recording.id, clamped)
    }

    private fun seek(recordingId: Long, fraction: Float) {
        if (state.activeRecordingId != recordingId) return
        val duration = effectiveDuration(recordingId)
        if (duration <= 0L) return
        val clamped = fraction.coerceIn(0f, 1f)
        val target = (duration * clamped).toLong()
        player.seekTo(target)
        updateState { copy(positionMs = target, durationMs = duration) }
    }

    fun stopIfActive(recordingId: Long) {
        if (state.activeRecordingId != recordingId) return
        player.stop()
        player.clearMediaItems()
        stopProgressTicker()
        state = GalleryInlinePlaybackState()
        emit(state)
    }

    fun release() {
        stopProgressTicker()
        player.release()
        state = GalleryInlinePlaybackState()
        emit(state)
    }

    private fun effectiveDuration(recordingId: Long): Long {
        val fromPlayer = player.duration
        if (state.activeRecordingId == recordingId && fromPlayer > 0) return fromPlayer
        return state.durationMs.coerceAtLeast(0L)
    }

    private fun updateState(block: GalleryInlinePlaybackState.() -> GalleryInlinePlaybackState) {
        state = state.block()
        emit(state)
    }

    private fun syncPositionOnce() {
        if (state.activeRecordingId == null) return
        val d = player.duration
        updateState {
            copy(
                positionMs = player.currentPosition.coerceAtLeast(0L),
                durationMs = if (d > 0) d else durationMs
            )
        }
    }

    private fun startProgressTicker() {
        if (progressJob?.isActive == true) return
        progressJob = scope.launch {
            while (isActive) {
                if (state.activeRecordingId == null || !player.isPlaying) break
                val d = player.duration
                updateState {
                    copy(
                        positionMs = player.currentPosition.coerceAtLeast(0L),
                        durationMs = if (d > 0) d else durationMs
                    )
                }
                delay(50L)
            }
        }
    }

    private fun stopProgressTicker() {
        progressJob?.cancel()
        progressJob = null
    }
}
