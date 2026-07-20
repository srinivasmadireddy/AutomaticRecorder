package com.autorecorder.app.ui.player

import android.view.LayoutInflater
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.net.toUri
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.autorecorder.app.R
import com.autorecorder.app.util.MediaUtils
import java.io.File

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
        ExoPlayer.Builder(context).build().apply { playWhenReady = false }
    }

    // Load the media whenever the recording resolves. This must NOT release the
    // player — releasing here (a previous bug) left playback on a dead player,
    // which showed a black frame.
    LaunchedEffect(recording) {
        recording?.let { rec ->
            val file = File(rec.filePath)
            if (file.exists()) {
                exoPlayer.setMediaItem(MediaItem.fromUri(file.toUri()))
                exoPlayer.prepare()
            }
        }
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
        Column(Modifier.fillMaxSize().padding(padding)) {
            // Inflate the XML PlayerView (TextureView surface) for reliable video.
            AndroidView(
                factory = { ctx ->
                    val view = LayoutInflater.from(ctx)
                        .inflate(R.layout.view_player, null) as PlayerView
                    view.player = exoPlayer
                    view
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .padding(8.dp)
            )
            recording?.let { r ->
                Column(Modifier.padding(16.dp)) {
                    InfoRow("Source", r.sourceName)
                    InfoRow("Duration", MediaUtils.formatDuration(r.durationMillis))
                    InfoRow("Size", MediaUtils.formatSize(r.sizeBytes))
                    InfoRow("Resolution", r.resolutionLabel)
                    InfoRow("Audio", if (r.hasAudio) "Microphone included" else "No audio")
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
