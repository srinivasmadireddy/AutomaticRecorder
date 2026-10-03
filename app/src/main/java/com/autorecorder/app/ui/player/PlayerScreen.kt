package com.autorecorder.app.ui.player

import android.view.LayoutInflater
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.net.toUri
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import android.media.audiofx.LoudnessEnhancer
import com.autorecorder.app.util.AppLog
import androidx.media3.ui.PlayerView
import com.autorecorder.app.R
import com.autorecorder.app.util.MediaUtils
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Media3 PlayerView default controller hide delay (ms). */
private const val VIDEO_CONTROLLER_TIMEOUT_MS = 5_000

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerScreen(
    recordingId: Long,
    onBack: () -> Unit,
    viewModel: PlayerViewModel = hiltViewModel()
) {
    val recording by viewModel.recording.collectAsStateWithLifecycle()
    val context = LocalContext.current

    // Create the player once and keep it for the lifetime of this screen.
    val exoPlayer = remember {
        ExoPlayer.Builder(context).build().apply {
            playWhenReady = false
            setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
                    .build(),
                /* handleAudioFocus= */ true
            )
            addListener(object : Player.Listener {
                override fun onPlayerError(error: PlaybackException) {
                    AppLog.e("Player", "Playback error code=${error.errorCode} ${error.message}", error)
                }
            })
        }
    }

    var callAudioLikelySilent by remember { mutableStateOf(false) }
    var callAudioBlockedOnDevice by remember { mutableStateOf(false) }

    // Load once per recording id (not on every StateFlow re-emission). Probe/decode off main.
    LaunchedEffect(recording?.id) {
        val rec = recording ?: return@LaunchedEffect
        val file = File(rec.filePath)
        if (!file.exists()) return@LaunchedEffect
        val (hasTrack, audible) = withContext(Dispatchers.IO) {
            MediaUtils.logRecordingProbe(file)
            val track = MediaUtils.hasAudioTrack(file)
            track to (track && MediaUtils.recordingHasAudibleAudio(file))
        }
        callAudioBlockedOnDevice = rec.videoAvailable && (!rec.audioAvailable || !hasTrack)
        callAudioLikelySilent = hasTrack && !audible
        if (callAudioLikelySilent) {
            AppLog.w("Player", "Recording has a silent audio track: ${file.name}")
        }
        exoPlayer.setMediaItem(MediaItem.fromUri(file.toUri()))
        exoPlayer.prepare()
        if (hasTrack && !audible) {
            val session = exoPlayer.audioSessionId
            if (session != C.AUDIO_SESSION_ID_UNSET) {
                runCatching {
                    LoudnessEnhancer(session).apply {
                        setTargetGain(2500)
                        enabled = true
                    }
                }
            }
        }
        exoPlayer.volume = 1f
    }

    // Release exactly once, when the screen leaves composition.
    DisposableEffect(Unit) {
        onDispose { exoPlayer.release() }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(recording?.title ?: "Playback") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        val isAudioOnly = recording?.videoAvailable == false
        Column(Modifier.fillMaxSize().padding(padding)) {
            // Inflate the XML PlayerView (TextureView surface) for reliable video.
            AndroidView(
                factory = { ctx ->
                    val view = LayoutInflater.from(ctx)
                        .inflate(R.layout.view_player, null) as PlayerView
                    view.player = exoPlayer
                    view.useController = true
                    view.controllerShowTimeoutMs = if (isAudioOnly) 0 else VIDEO_CONTROLLER_TIMEOUT_MS
                    view
                },
                update = { view ->
                    view.controllerShowTimeoutMs = if (isAudioOnly) 0 else VIDEO_CONTROLLER_TIMEOUT_MS
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (isAudioOnly) Modifier.height(120.dp)
                        else Modifier.aspectRatio(16f / 9f)
                    )
                    .padding(8.dp)
            )
            if (isAudioOnly) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    Text(
                        "Audio-only recording (e.g. screen locked). Tap play on the bar above.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
            if (callAudioBlockedOnDevice && !callAudioLikelySilent) {
                Text(
                    "This is a screen recording only. On Samsung, WhatsApp and similar apps do not " +
                        "allow other apps to capture call audio — video is still saved.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
            if (callAudioLikelySilent) {
                Text(
                    "This file has an audio track but it is effectively silent (common on Samsung VoIP). " +
                        "Try speakerphone on future calls; full call capture may still be impossible.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
            recording?.let { r ->
                Column(Modifier.padding(16.dp)) {
                    InfoRow("Source", r.sourceName)
                    InfoRow("Duration", MediaUtils.formatDuration(r.durationMillis))
                    InfoRow("Size", MediaUtils.formatSize(r.sizeBytes))
                    if (r.videoAvailable) InfoRow("Resolution", r.resolutionLabel)
                    InfoRow(
                        "Audio",
                        when {
                            isAudioOnly -> "Microphone / speaker (no screen capture)"
                            callAudioLikelySilent || !r.audioAvailable -> "Video only (call audio blocked on device)"
                            r.hasAudio -> "Video + audible audio"
                            else -> "No audio track"
                        }
                    )
                    InfoRow("Recorded", MediaUtils.formatDateTime(r.createdAtMillis))
                }
            }
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    androidx.compose.foundation.layout.Row(
        Modifier.fillMaxWidth().padding(vertical = 4.dp)
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(end = 12.dp)
        )
        Text(value, style = MaterialTheme.typography.bodyMedium)
    }
}
