package com.autorecorder.app.ui.player

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.view.LayoutInflater
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DriveFileRenameOutline
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Hd
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.SdStorage
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.net.toUri
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import android.media.audiofx.LoudnessEnhancer
import com.autorecorder.app.R
import com.autorecorder.app.database.RecordingEntity
import com.autorecorder.app.model.CallDirection
import com.autorecorder.app.model.displayLabel
import com.autorecorder.app.model.resolvedCallSource
import com.autorecorder.app.model.resolvedSourceLabel
import com.autorecorder.app.ui.components.GradientScreenHeader
import com.autorecorder.app.ui.components.clickableWithLongPress
import com.autorecorder.app.ui.theme.StatusBarIconStyle
import com.autorecorder.app.ui.gallery.CallSourceIcon
import com.autorecorder.app.ui.recording.shareRecording
import com.autorecorder.app.ui.theme.AppColors
import com.autorecorder.app.ui.theme.AppShapes
import com.autorecorder.app.ui.theme.AppSpacing
import com.autorecorder.app.util.AppLog
import com.autorecorder.app.util.MediaUtils
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext

private val PlayerCorner = RoundedCornerShape(18.dp)
private val ActionIconBox = RoundedCornerShape(14.dp)
private val DetailTileShape = RoundedCornerShape(12.dp)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerScreen(
    recordingId: Long,
    onBack: () -> Unit,
    viewModel: PlayerViewModel = hiltViewModel()
) {
    val recording by viewModel.recording.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var renameOpen by remember { mutableStateOf(false) }
    var detailsOpen by remember { mutableStateOf(false) }
    var headerMenuOpen by remember { mutableStateOf(false) }
    var fullscreen by remember { mutableStateOf(false) }

    val exoPlayer = remember {
        ExoPlayer.Builder(context).build().apply {
            playWhenReady = false
            setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
                    .build(),
                true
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

    DisposableEffect(Unit) {
        onDispose { exoPlayer.release() }
    }

    val isAudioOnly = recording?.videoAvailable == false

    StatusBarIconStyle(lightIconsOnStatusBar = false, transparentStatusBar = true)

    if (fullscreen && recording != null && !isAudioOnly) {
        Dialog(
            onDismissRequest = { fullscreen = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black)
            ) {
                ModernVideoPlayer(
                    exoPlayer = exoPlayer,
                    isAudioOnly = false,
                    modifier = Modifier.fillMaxSize(),
                    expanded = true,
                    onToggleFullscreen = { fullscreen = false }
                )
            }
        }
    }

    Scaffold(
        containerColor = AppColors.Background,
        contentWindowInsets = androidx.compose.foundation.layout.WindowInsets(0, 0, 0, 0)
    ) { padding ->
        recording?.let { rec ->
            Column(
                Modifier
                    .fillMaxSize()
                    .padding(bottom = padding.calculateBottomPadding())
            ) {
                PlayerTopBar(
                    title = rec.title,
                    menuOpen = headerMenuOpen,
                    onOpenMenu = { headerMenuOpen = true },
                    onCloseMenu = { headerMenuOpen = false },
                    onBack = onBack,
                    onShare = { shareRecording(context, rec) },
                    onRename = { renameOpen = true; headerMenuOpen = false },
                    onDetails = { detailsOpen = true; headerMenuOpen = false },
                    onDelete = {
                        headerMenuOpen = false
                        exoPlayer.stop()
                        viewModel.delete(onBack)
                    }
                )
                Column(
                    Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .navigationBarsPadding()
                ) {
                ModernVideoPlayer(
                    exoPlayer = exoPlayer,
                    isAudioOnly = isAudioOnly,
                    modifier = Modifier
                        .padding(horizontal = AppSpacing.ScreenHorizontal)
                        .padding(top = 8.dp)
                        .fillMaxWidth()
                        .then(
                            if (isAudioOnly) Modifier.height(120.dp)
                            else Modifier.aspectRatio(16f / 9f)
                        ),
                    expanded = false,
                    onToggleFullscreen = { if (!isAudioOnly) fullscreen = true }
                )

                PlayerWarningMessages(
                    isAudioOnly = isAudioOnly,
                    callAudioBlockedOnDevice = callAudioBlockedOnDevice,
                    callAudioLikelySilent = callAudioLikelySilent
                )

                RecordingInfoCard(
                    recording = rec,
                    onToggleFavorite = viewModel::toggleFavorite,
                    modifier = Modifier.padding(horizontal = AppSpacing.ScreenHorizontal, vertical = 12.dp)
                )

                MediaDetailsGrid(
                    recording = rec,
                    isAudioOnly = isAudioOnly,
                    callAudioLikelySilent = callAudioLikelySilent,
                    modifier = Modifier.padding(horizontal = AppSpacing.ScreenHorizontal)
                )

                PlayerActionsSection(
                    onShare = { shareRecording(context, rec) },
                    onRename = { renameOpen = true },
                    onDelete = {
                        exoPlayer.stop()
                        viewModel.delete(onBack)
                    },
                    onMore = { detailsOpen = true },
                    modifier = Modifier.padding(top = 20.dp, bottom = 8.dp)
                )

                FilePathSection(
                    path = rec.filePath,
                    onCopy = { copyPathToClipboard(context, rec.filePath) },
                    modifier = Modifier.padding(horizontal = AppSpacing.ScreenHorizontal, vertical = 12.dp)
                )
                Spacer(Modifier.height(AppSpacing.BottomNavClearance))
                }
            }
        }
    }

    if (renameOpen) {
        recording?.let { rec ->
            PlayerRenameDialog(
                current = rec.displayLabel,
                onDismiss = { renameOpen = false },
                onConfirm = { name ->
                    viewModel.rename(name)
                    renameOpen = false
                }
            )
        }
    }
    if (detailsOpen) {
        recording?.let { rec ->
            PlayerDetailsDialog(recording = rec, onDismiss = { detailsOpen = false })
        }
    }
}

@Composable
private fun PlayerTopBar(
    title: String,
    menuOpen: Boolean,
    onOpenMenu: () -> Unit,
    onCloseMenu: () -> Unit,
    onBack: () -> Unit,
    onShare: () -> Unit,
    onRename: () -> Unit,
    onDetails: () -> Unit,
    onDelete: () -> Unit
) {
    GradientScreenHeader(
        title = title,
        titleFontSize = 15.sp,
        compactTitle = true,
        navigationIcon = {
            IconButton(onClick = onBack, modifier = Modifier.size(44.dp)) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = AppColors.TextPrimary
                )
            }
        },
        actions = {
            Box {
                IconButton(
                    onClick = onOpenMenu,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(AppColors.HeaderActionSurface)
                ) {
                    Icon(Icons.Filled.MoreVert, contentDescription = "More", tint = AppColors.TextSecondary)
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = onCloseMenu) {
                    DropdownMenuItem(
                        text = { Text("Share") },
                        leadingIcon = { Icon(Icons.Filled.Share, null) },
                        onClick = { onCloseMenu(); onShare() }
                    )
                    DropdownMenuItem(
                        text = { Text("Rename") },
                        leadingIcon = { Icon(Icons.Filled.DriveFileRenameOutline, null) },
                        onClick = onRename
                    )
                    DropdownMenuItem(
                        text = { Text("Details") },
                        leadingIcon = { Icon(Icons.Filled.Info, null) },
                        onClick = onDetails
                    )
                    DropdownMenuItem(
                        text = { Text("Delete", color = AppColors.Error) },
                        leadingIcon = { Icon(Icons.Filled.Delete, null, tint = AppColors.Error) },
                        onClick = onDelete
                    )
                }
            }
        }
    )
}

@Composable
private fun ModernVideoPlayer(
    exoPlayer: ExoPlayer,
    isAudioOnly: Boolean,
    modifier: Modifier,
    expanded: Boolean,
    onToggleFullscreen: () -> Unit
) {
    var isPlaying by remember { mutableStateOf(false) }
    var positionMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(0L) }
    var sliderPosition by remember { mutableFloatStateOf(0f) }
    var userSeeking by remember { mutableStateOf(false) }
    var volumeMuted by remember { mutableStateOf(false) }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onPlaybackStateChanged(state: Int) {
                if (state == Player.STATE_READY && exoPlayer.duration > 0) {
                    durationMs = exoPlayer.duration
                }
            }
        }
        exoPlayer.addListener(listener)
        onDispose { exoPlayer.removeListener(listener) }
    }

    LaunchedEffect(exoPlayer) {
        while (isActive) {
            if (!userSeeking) {
                positionMs = exoPlayer.currentPosition.coerceAtLeast(0L)
                if (exoPlayer.duration > 0) {
                    durationMs = exoPlayer.duration
                    sliderPosition = (positionMs.toFloat() / durationMs).coerceIn(0f, 1f)
                }
            }
            delay(250L)
        }
    }

    Box(
        modifier
            .clip(if (expanded) RoundedCornerShape(0.dp) else PlayerCorner)
            .background(AppColors.VideoPreviewBackdrop)
    ) {
        AndroidView(
            factory = { ctx ->
                val view = LayoutInflater.from(ctx)
                    .inflate(R.layout.view_player, null) as PlayerView
                view.player = exoPlayer
                view.useController = false
                view.controllerAutoShow = false
                view
            },
            update = { it.player = exoPlayer },
            modifier = Modifier.fillMaxSize()
        )

        if (!isAudioOnly) {
            Row(
                Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PlayerTransportIcon(Icons.Filled.SkipPrevious, "Previous") {
                    exoPlayer.seekTo(0)
                }
                PlayerTransportIcon(Icons.Filled.Replay10, "Rewind 10 seconds") {
                    exoPlayer.seekTo((exoPlayer.currentPosition - 10_000).coerceAtLeast(0))
                }
                Box(
                    Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(AppColors.Surface.copy(alpha = 0.92f))
                        .clickableWithLongPress(
                            onClick = {
                                if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                            },
                            onLongClick = {}
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = if (isPlaying) "Pause" else "Play",
                        tint = AppColors.PrimaryBlue,
                        modifier = Modifier.size(28.dp)
                    )
                }
                PlayerTransportIcon(Icons.Filled.Forward10, "Forward 10 seconds") {
                    val dur = exoPlayer.duration.coerceAtLeast(0)
                    exoPlayer.seekTo((exoPlayer.currentPosition + 10_000).coerceAtMost(dur))
                }
                PlayerTransportIcon(Icons.Filled.SkipNext, "Next") {
                    val dur = exoPlayer.duration.coerceAtLeast(0)
                    exoPlayer.seekTo(dur)
                }
            }
        }

        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.Transparent, AppColors.MediaScrim.copy(alpha = 0.55f))
                    )
                )
                .padding(horizontal = 8.dp, vertical = 8.dp)
        ) {
            if (!isAudioOnly) {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            volumeMuted = !volumeMuted
                            exoPlayer.volume = if (volumeMuted) 0f else 1f
                        },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            if (volumeMuted) Icons.Filled.VolumeOff else Icons.Filled.VolumeUp,
                            contentDescription = "Volume",
                            tint = AppColors.OnPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column(
                        Modifier
                            .weight(1f)
                            .padding(horizontal = 4.dp)
                    ) {
                        Slider(
                            value = sliderPosition,
                            onValueChange = {
                                userSeeking = true
                                sliderPosition = it
                                if (durationMs > 0) positionMs = (it * durationMs).toLong()
                            },
                            onValueChangeFinished = {
                                userSeeking = false
                                if (durationMs > 0) {
                                    exoPlayer.seekTo((sliderPosition * durationMs).toLong())
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            colors = SliderDefaults.colors(
                                thumbColor = AppColors.PrimaryBlue,
                                activeTrackColor = AppColors.PrimaryBlue,
                                inactiveTrackColor = AppColors.Surface.copy(alpha = 0.45f)
                            )
                        )
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                MediaUtils.formatDuration(positionMs),
                                color = AppColors.OnPrimary,
                                fontSize = 11.sp
                            )
                            Text(
                                MediaUtils.formatDuration(durationMs),
                                color = AppColors.OnPrimary.copy(alpha = 0.85f),
                                fontSize = 11.sp
                            )
                        }
                    }
                    IconButton(
                        onClick = onToggleFullscreen,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            if (expanded) Icons.Filled.FullscreenExit else Icons.Filled.Fullscreen,
                            contentDescription = "Fullscreen",
                            tint = AppColors.OnPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            } else {
                Row(
                    Modifier.fillMaxWidth().padding(top = 4.dp),
                    horizontalArrangement = Arrangement.Center
                ) {
                    Box(
                        Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(AppColors.Surface.copy(alpha = 0.9f))
                            .clickableWithLongPress(
                                onClick = {
                                    if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                                },
                                onLongClick = {}
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = null,
                            tint = AppColors.PrimaryBlue
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PlayerTransportIcon(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit
) {
    IconButton(onClick = onClick, modifier = Modifier.size(40.dp)) {
        Icon(
            icon,
            contentDescription = contentDescription,
            tint = AppColors.OnPrimary,
            modifier = Modifier.size(26.dp)
        )
    }
}

@Composable
private fun PlayerWarningMessages(
    isAudioOnly: Boolean,
    callAudioBlockedOnDevice: Boolean,
    callAudioLikelySilent: Boolean
) {
    if (isAudioOnly) {
        Text(
            "Audio-only recording (e.g. screen locked). Use the player controls above.",
            fontSize = 13.sp,
            color = AppColors.TextSecondary,
            modifier = Modifier.padding(horizontal = AppSpacing.ScreenHorizontal, vertical = 8.dp)
        )
    }
    if (callAudioBlockedOnDevice && !callAudioLikelySilent) {
        Text(
            "This is a screen recording only. On Samsung, WhatsApp and similar apps do not " +
                "allow other apps to capture call audio — video is still saved.",
            fontSize = 13.sp,
            color = AppColors.TextSecondary,
            modifier = Modifier.padding(horizontal = AppSpacing.ScreenHorizontal, vertical = 6.dp)
        )
    }
    if (callAudioLikelySilent) {
        Text(
            "This file has an audio track but it is effectively silent (common on Samsung VoIP). " +
                "Try speakerphone on future calls; full call capture may still be impossible.",
            fontSize = 13.sp,
            color = AppColors.Error,
            modifier = Modifier.padding(horizontal = AppSpacing.ScreenHorizontal, vertical = 6.dp)
        )
    }
}

@Composable
private fun RecordingInfoCard(
    recording: RecordingEntity,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier
) {
    val source = remember(recording.id, recording.sourceName, recording.filePath) {
        recording.resolvedCallSource()
    }
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = AppShapes.CardLarge,
        colors = CardDefaults.cardColors(containerColor = AppColors.Surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(AppSpacing.CardPaddingLarge),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(AppColors.BlueLight),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Filled.PlayArrow,
                    contentDescription = null,
                    tint = AppColors.PrimaryBlue,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column(
                Modifier
                    .weight(1f)
                    .padding(horizontal = 12.dp)
            ) {
                Text(
                    recording.title,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = AppColors.TextPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    Modifier.padding(top = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CallSourceIcon(source = source, size = 16.dp)
                    Spacer(Modifier.width(6.dp))
                    Text(
                        recording.resolvedSourceLabel(),
                        fontSize = 13.sp,
                        color = AppColors.TextSecondary
                    )
                }
                Row(
                    Modifier.padding(top = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Filled.CalendarToday,
                        contentDescription = null,
                        tint = AppColors.TextMuted,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        MediaUtils.formatDateTime(recording.createdAtMillis),
                        fontSize = 13.sp,
                        color = AppColors.TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            IconButton(onClick = onToggleFavorite, modifier = Modifier.size(40.dp)) {
                Icon(
                    if (recording.favorite) Icons.Filled.Star else Icons.Filled.StarBorder,
                    contentDescription = "Favorite",
                    tint = if (recording.favorite) AppColors.Warning else AppColors.TextMuted,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Composable
private fun MediaDetailsGrid(
    recording: RecordingEntity,
    isAudioOnly: Boolean,
    callAudioLikelySilent: Boolean,
    modifier: Modifier = Modifier
) {
    val audioLabel = when {
        isAudioOnly -> "Microphone / speaker (no screen capture)"
        callAudioLikelySilent || !recording.audioAvailable -> "Video only (call audio blocked on device)"
        recording.hasAudio -> "Video + audible audio"
        else -> "No audio track"
    }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MediaDetailTile(
                icon = Icons.Filled.Schedule,
                label = "Duration",
                value = MediaUtils.formatDuration(recording.durationMillis),
                accent = AppColors.AudioAccent,
                modifier = Modifier.weight(1f)
            )
            MediaDetailTile(
                icon = Icons.Filled.SdStorage,
                label = "Size",
                value = MediaUtils.formatSize(recording.sizeBytes),
                accent = AppColors.Success,
                modifier = Modifier.weight(1f)
            )
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (recording.videoAvailable) {
                MediaDetailTile(
                    icon = Icons.Filled.Hd,
                    label = "Resolution",
                    value = recording.resolutionLabel.ifBlank { "—" },
                    accent = AppColors.Info,
                    modifier = Modifier.weight(1f)
                )
            }
            MediaDetailTile(
                icon = Icons.Filled.VolumeUp,
                label = "Audio",
                value = audioLabel,
                accent = AppColors.Warning,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun MediaDetailTile(
    icon: ImageVector,
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier
            .clip(DetailTileShape)
            .background(AppColors.Surface)
            .border(0.5.dp, AppColors.Border, DetailTileShape)
            .padding(12.dp)
            .defaultMinSize(minHeight = 88.dp)
    ) {
        Box(
            Modifier
                .size(32.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(AppColors.statusSurface(accent)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
        }
        Text(
            label,
            fontSize = 12.sp,
            color = AppColors.TextMuted,
            modifier = Modifier.padding(top = 8.dp)
        )
        Text(
            value,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = AppColors.TextPrimary,
            modifier = Modifier.padding(top = 2.dp),
            maxLines = 3,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun PlayerActionsSection(
    onShare: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
    onMore: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier.padding(horizontal = AppSpacing.ScreenHorizontal)) {
        Text(
            "Actions",
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            color = AppColors.TextPrimary,
            modifier = Modifier.padding(bottom = 12.dp)
        )
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            PlayerActionChip("Share", Icons.Filled.Share, AppColors.PrimaryBlue, AppColors.BlueLight, onShare)
            PlayerActionChip(
                "Rename",
                Icons.Filled.DriveFileRenameOutline,
                AppColors.TextSecondary,
                AppColors.SurfaceAlt,
                onRename
            )
            PlayerActionChip("Delete", Icons.Filled.Delete, AppColors.Error, AppColors.statusSurface(AppColors.Error), onDelete)
            PlayerActionChip("More", Icons.Filled.MoreVert, AppColors.TextSecondary, AppColors.SurfaceAlt, onMore)
        }
    }
}

@Composable
private fun PlayerActionChip(
    label: String,
    icon: ImageVector,
    iconTint: Color,
    background: Color,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.width(72.dp)
    ) {
        Box(
            Modifier
                .size(48.dp)
                .clip(ActionIconBox)
                .background(background)
                .clickableWithLongPress(onClick = onClick, onLongClick = {}),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = label, tint = iconTint, modifier = Modifier.size(22.dp))
        }
        Text(
            label,
            fontSize = 11.sp,
            color = AppColors.TextSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 6.dp),
            maxLines = 1
        )
    }
}

@Composable
private fun FilePathSection(
    path: String,
    onCopy: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier
            .fillMaxWidth()
            .clip(AppShapes.CardLarge)
            .background(AppColors.Surface)
            .border(0.5.dp, AppColors.Border, AppShapes.CardLarge)
            .padding(AppSpacing.CardPaddingLarge)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.FolderOpen, null, tint = AppColors.TextSecondary, modifier = Modifier.size(20.dp))
            Text(
                "File Path",
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = AppColors.TextPrimary,
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 8.dp)
            )
            IconButton(onClick = onCopy, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Filled.ContentCopy, contentDescription = "Copy path", tint = AppColors.PrimaryBlue)
            }
        }
        Text(
            path,
            fontSize = 12.sp,
            color = AppColors.TextMuted,
            lineHeight = 16.sp,
            modifier = Modifier.padding(top = 8.dp)
        )
    }
}

@Composable
private fun PlayerRenameDialog(current: String, onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    var text by remember { mutableStateOf(TextFieldValue(current)) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Rename recording") },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                singleLine = true,
                keyboardOptions = KeyboardOptions.Default
            )
        },
        confirmButton = { TextButton(onClick = { onConfirm(text.text) }) { Text("Save") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun PlayerDetailsDialog(recording: RecordingEntity, onDismiss: () -> Unit) {
    val dir = CallDirection.fromName(recording.callDirection)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(recording.displayLabel) },
        text = {
            Column {
                PlayerDetailRow("Name", recording.displayLabel)
                recording.contactName?.let { PlayerDetailRow("Contact", it) }
                recording.phoneNumber?.let { PlayerDetailRow("Number", it) }
                PlayerDetailRow("App / source", recording.resolvedSourceLabel())
                PlayerDetailRow("Type", if (recording.videoAvailable) "Video" else "Audio only")
                if (dir != CallDirection.UNKNOWN) {
                    PlayerDetailRow("Direction", dir.name.lowercase().replaceFirstChar { it.uppercase() })
                }
                PlayerDetailRow("Date", MediaUtils.formatDateTime(recording.createdAtMillis))
                PlayerDetailRow("Duration", MediaUtils.formatDuration(recording.durationMillis))
                PlayerDetailRow("Size", MediaUtils.formatSize(recording.sizeBytes))
                if (recording.videoAvailable) PlayerDetailRow("Resolution", recording.resolutionLabel)
                PlayerDetailRow("Audio", if (recording.audioAvailable) "Microphone included" else "No audio")
                PlayerDetailRow("File", recording.title)
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

@Composable
private fun PlayerDetailRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
        Text(label, fontSize = 13.sp, fontWeight = FontWeight.Medium, modifier = Modifier.width(96.dp))
        Text(value, fontSize = 13.sp, color = AppColors.TextSecondary)
    }
}

private fun copyPathToClipboard(context: Context, path: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    clipboard.setPrimaryClip(ClipData.newPlainText("recording_path", path))
    Toast.makeText(context, "Path copied", Toast.LENGTH_SHORT).show()
}
