package com.autorecorder.app.ui.gallery

import android.content.Context
import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.autorecorder.app.database.RecordingEntity
import com.autorecorder.app.model.CallDirection
import com.autorecorder.app.model.GallerySortOrder
import com.autorecorder.app.model.GalleryViewMode
import com.autorecorder.app.ui.components.clickableWithLongPress
import com.autorecorder.app.ui.components.shimmer
import com.autorecorder.app.util.MediaUtils
import java.io.File
import kotlin.random.Random

private val GalleryPageBackground = Color(0xFFFAFAFA)
private val GalleryCardBackground = Color.White
private val GalleryAccentBlue = Color(0xFF2196F3)
private val GalleryPillTrack = Color(0xFFF0F0F3)
private val GalleryBorder = Color(0xFFE8E8ED)
private val GalleryMutedText = Color(0xFF6B7280)
private val GalleryAudioPanel = Color(0xFFEEF2FF)
private val GalleryWaveformTint = Color(0xFF9DB4FF)

private val CardShape = RoundedCornerShape(14.dp)
private val ThumbShape = RoundedCornerShape(12.dp)
private val ListBottomPadding = 88.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GalleryScreen(
    onOpenPlayer: (Long) -> Unit,
    viewModel: GalleryViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val playback by viewModel.playbackState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var searchOpen by remember { mutableStateOf(false) }
    var sortMenuOpen by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<RecordingEntity?>(null) }
    var detailsTarget by remember { mutableStateOf<RecordingEntity?>(null) }

    val gridState = rememberLazyGridState()
    val listState = rememberLazyListState()

    Scaffold(
        containerColor = GalleryPageBackground,
        topBar = {
            if (state.inSelectionMode) {
                SelectionTopBar(
                    count = state.selectedIds.size,
                    onClose = viewModel::clearSelection,
                    onSelectAll = viewModel::selectAll,
                    onShare = { shareMany(context, state.recordings.filter { it.id in state.selectedIds }) },
                    onDelete = viewModel::deleteSelected
                )
            } else {
                GalleryTopBar(
                    viewMode = state.viewMode,
                    sortMenuOpen = sortMenuOpen,
                    currentSort = state.sortOrder,
                    onToggleSearch = { searchOpen = !searchOpen },
                    onOpenSort = { sortMenuOpen = true },
                    onCloseSort = { sortMenuOpen = false },
                    onPickSort = { viewModel.setSort(it); sortMenuOpen = false },
                    onToggleView = viewModel::toggleViewMode
                )
            }
        }
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .background(GalleryPageBackground)
        ) {
            if (!state.inSelectionMode) {
                MediaTypePillsRow(
                    selected = state.tab,
                    allCount = state.allCount,
                    videoCount = state.videoCount,
                    audioCount = state.audioCount,
                    onPick = viewModel::setTab,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }

            AnimatedVisibility(visible = searchOpen && !state.inSelectionMode) {
                OutlinedTextField(
                    value = state.query,
                    onValueChange = viewModel::setQuery,
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    trailingIcon = {
                        if (state.query.isNotEmpty()) {
                            IconButton(onClick = { viewModel.setQuery("") }) {
                                Icon(Icons.Filled.Close, contentDescription = "Clear")
                            }
                        }
                    },
                    placeholder = { Text("Search name, number, date or app") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                )
            }

            if (!state.inSelectionMode) {
                FilterChipsRow(
                    active = state.filter,
                    onPick = viewModel::setFilter,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                )
            }

            when {
                state.isLoading -> ShimmerList()
                state.isEmpty -> EmptyState(tab = state.tab, filter = state.filter, searching = state.query.isNotBlank())
                else -> Crossfade(targetState = state.viewMode, animationSpec = tween(250), label = "viewMode") { mode ->
                    when (mode) {
                        GalleryViewMode.GRID -> RecordingsGrid(
                            state = state,
                            playback = playback,
                            gridState = gridState,
                            onOpen = onOpenPlayer,
                            onToggleSelect = viewModel::toggleSelection,
                            onToggleFavorite = viewModel::toggleFavorite,
                            onInlinePlayPause = viewModel::toggleInlineAudioPlayPause,
                            onInlineSeek = viewModel::seekInlineAudio,
                            onShare = { shareOne(context, it) },
                            onDelete = viewModel::delete,
                            onRename = { renameTarget = it },
                            onDetails = { detailsTarget = it }
                        )
                        GalleryViewMode.LIST -> RecordingsList(
                            state = state,
                            playback = playback,
                            listState = listState,
                            onOpen = onOpenPlayer,
                            onToggleSelect = viewModel::toggleSelection,
                            onToggleFavorite = viewModel::toggleFavorite,
                            onInlinePlayPause = viewModel::toggleInlineAudioPlayPause,
                            onInlineSeek = viewModel::seekInlineAudio,
                            onShare = { shareOne(context, it) },
                            onDelete = viewModel::delete,
                            onRename = { renameTarget = it },
                            onDetails = { detailsTarget = it }
                        )
                    }
                }
            }
        }
    }

    renameTarget?.let { target ->
        RenameDialog(
            current = target.displayLabel,
            onDismiss = { renameTarget = null },
            onConfirm = { newName -> viewModel.rename(target, newName); renameTarget = null }
        )
    }
    detailsTarget?.let { target ->
        DetailsDialog(recording = target, onDismiss = { detailsTarget = null })
    }
}

/* ----------------------------- Top bars ----------------------------- */

@Composable
private fun GalleryTopBar(
    viewMode: GalleryViewMode,
    sortMenuOpen: Boolean,
    currentSort: GallerySortOrder,
    onToggleSearch: () -> Unit,
    onOpenSort: () -> Unit,
    onCloseSort: () -> Unit,
    onPickSort: (GallerySortOrder) -> Unit,
    onToggleView: () -> Unit
) {
    Surface(color = GalleryPageBackground, shadowElevation = 0.dp) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 4.dp, top = 12.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Recordings",
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF111827),
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onToggleSearch) {
                Icon(Icons.Filled.Search, contentDescription = "Search", tint = Color(0xFF374151))
            }
            Box {
                IconButton(onClick = onOpenSort) {
                    Icon(Icons.Filled.Sort, contentDescription = "Sort", tint = Color(0xFF374151))
                }
                DropdownMenu(expanded = sortMenuOpen, onDismissRequest = onCloseSort) {
                    GallerySortOrder.entries.forEach { order ->
                        DropdownMenuItem(
                            text = { Text(order.label) },
                            trailingIcon = {
                                if (order == currentSort) Icon(Icons.Filled.CheckCircle, contentDescription = null)
                            },
                            onClick = { onPickSort(order) }
                        )
                    }
                }
            }
            IconButton(onClick = onToggleView) {
                Icon(
                    if (viewMode == GalleryViewMode.GRID) Icons.AutoMirrored.Filled.ViewList
                    else Icons.Filled.GridView,
                    contentDescription = "Toggle grid or list",
                    tint = Color(0xFF374151)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SelectionTopBar(
    count: Int,
    onClose: () -> Unit,
    onSelectAll: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit
) {
    TopAppBar(
        title = { Text("$count selected") },
        navigationIcon = {
            IconButton(onClick = onClose) {
                Icon(Icons.Filled.Close, contentDescription = "Cancel selection")
            }
        },
        actions = {
            IconButton(onClick = onShare) { Icon(Icons.Filled.Share, contentDescription = "Share") }
            IconButton(onClick = onDelete) { Icon(Icons.Filled.Delete, contentDescription = "Delete") }
            IconButton(onClick = onSelectAll) { Icon(Icons.Filled.DoneAll, contentDescription = "Select all") }
        }
    )
}

/* ----------------------------- Type pills & filter chips ----------------------------- */

@Composable
private fun MediaTypePillsRow(
    selected: GalleryTab,
    allCount: Int,
    videoCount: Int,
    audioCount: Int,
    onPick: (GalleryTab) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(GalleryPillTrack)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        GalleryTab.entries.forEach { tab ->
            val count = when (tab) {
                GalleryTab.ALL -> allCount
                GalleryTab.VIDEO -> videoCount
                GalleryTab.AUDIO -> audioCount
            }
            val isSelected = selected == tab
            val icon = when (tab) {
                GalleryTab.ALL -> Icons.Filled.GridView
                GalleryTab.VIDEO -> Icons.Filled.Videocam
                GalleryTab.AUDIO -> Icons.Filled.Mic
            }
            Row(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (isSelected) GalleryAccentBlue else Color.Transparent)
                    .clickableWithLongPress(onClick = { onPick(tab) }, onLongClick = {})
                    .padding(vertical = 10.dp, horizontal = 8.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    icon,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = if (isSelected) Color.White else GalleryMutedText
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    "${tab.label} ($count)",
                    fontSize = 13.sp,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                    color = if (isSelected) Color.White else GalleryMutedText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun FilterChipsRow(
    active: GalleryFilter,
    onPick: (GalleryFilter) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        listOf(GalleryFilter.TODAY, GalleryFilter.THIS_WEEK, GalleryFilter.FAVORITES).forEach { f ->
            val selected = active == f
            val shape = RoundedCornerShape(20.dp)
            Row(
                Modifier
                    .clip(shape)
                    .border(
                        width = 1.dp,
                        color = if (selected) GalleryAccentBlue else GalleryBorder,
                        shape = shape
                    )
                    .background(if (selected) Color.White else GalleryCardBackground)
                    .clickableWithLongPress(onClick = { onPick(f) }, onLongClick = {})
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (f == GalleryFilter.FAVORITES) {
                    Icon(
                        Icons.Filled.Star,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = if (selected) GalleryAccentBlue else GalleryMutedText
                    )
                    Spacer(Modifier.width(4.dp))
                }
                Text(
                    f.label,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (selected) GalleryAccentBlue else GalleryMutedText
                )
            }
        }
    }
}

/* ----------------------------- List & grid ----------------------------- */

private val listContentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = ListBottomPadding)

@Composable
private fun RecordingsList(
    state: GalleryUiState,
    playback: GalleryInlinePlaybackState,
    listState: androidx.compose.foundation.lazy.LazyListState,
    onOpen: (Long) -> Unit,
    onToggleSelect: (Long) -> Unit,
    onToggleFavorite: (RecordingEntity) -> Unit,
    onInlinePlayPause: (RecordingEntity) -> Unit,
    onInlineSeek: (RecordingEntity, Float) -> Unit,
    onShare: (RecordingEntity) -> Unit,
    onDelete: (RecordingEntity) -> Unit,
    onRename: (RecordingEntity) -> Unit,
    onDetails: (RecordingEntity) -> Unit
) {
    LazyColumn(
        state = listState,
        contentPadding = listContentPadding,
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        items(state.recordings, key = { it.id }) { rec ->
            CompactRecordingCard(
                recording = rec,
                playback = playback,
                selected = rec.id in state.selectedIds,
                selectionMode = state.inSelectionMode,
                compact = false,
                onCardClick = cardClickAction(rec, state.inSelectionMode, onToggleSelect, onOpen),
                onLongClick = { onToggleSelect(rec.id) },
                onPlayFromMenu = playMenuAction(rec, onOpen, onInlinePlayPause),
                onToggleFavorite = { onToggleFavorite(rec) },
                onInlinePlayPause = { onInlinePlayPause(rec) },
                onInlineSeek = { fraction -> onInlineSeek(rec, fraction) },
                onShare = { onShare(rec) },
                onDelete = { onDelete(rec) },
                onRename = { onRename(rec) },
                onDetails = { onDetails(rec) }
            )
        }
    }
}

@Composable
private fun RecordingsGrid(
    state: GalleryUiState,
    playback: GalleryInlinePlaybackState,
    gridState: androidx.compose.foundation.lazy.grid.LazyGridState,
    onOpen: (Long) -> Unit,
    onToggleSelect: (Long) -> Unit,
    onToggleFavorite: (RecordingEntity) -> Unit,
    onInlinePlayPause: (RecordingEntity) -> Unit,
    onInlineSeek: (RecordingEntity, Float) -> Unit,
    onShare: (RecordingEntity) -> Unit,
    onDelete: (RecordingEntity) -> Unit,
    onRename: (RecordingEntity) -> Unit,
    onDetails: (RecordingEntity) -> Unit
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        state = gridState,
        contentPadding = listContentPadding,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        items(state.recordings, key = { it.id }) { rec ->
            CompactRecordingCard(
                recording = rec,
                playback = playback,
                selected = rec.id in state.selectedIds,
                selectionMode = state.inSelectionMode,
                compact = true,
                onCardClick = cardClickAction(rec, state.inSelectionMode, onToggleSelect, onOpen),
                onLongClick = { onToggleSelect(rec.id) },
                onPlayFromMenu = playMenuAction(rec, onOpen, onInlinePlayPause),
                onToggleFavorite = { onToggleFavorite(rec) },
                onInlinePlayPause = { onInlinePlayPause(rec) },
                onInlineSeek = { fraction -> onInlineSeek(rec, fraction) },
                onShare = { onShare(rec) },
                onDelete = { onDelete(rec) },
                onRename = { onRename(rec) },
                onDetails = { onDetails(rec) }
            )
        }
    }
}

private fun cardClickAction(
    rec: RecordingEntity,
    selectionMode: Boolean,
    onToggleSelect: (Long) -> Unit,
    onOpen: (Long) -> Unit
): () -> Unit = {
    when {
        selectionMode -> onToggleSelect(rec.id)
        rec.videoAvailable -> onOpen(rec.id)
    }
}

private fun playMenuAction(
    rec: RecordingEntity,
    onOpen: (Long) -> Unit,
    onInlinePlayPause: (RecordingEntity) -> Unit
): () -> Unit = {
    if (rec.videoAvailable) onOpen(rec.id) else onInlinePlayPause(rec)
}

@Composable
private fun CompactRecordingCard(
    recording: RecordingEntity,
    playback: GalleryInlinePlaybackState,
    selected: Boolean,
    selectionMode: Boolean,
    compact: Boolean,
    onCardClick: () -> Unit,
    onLongClick: () -> Unit,
    onPlayFromMenu: () -> Unit,
    onToggleFavorite: () -> Unit,
    onInlinePlayPause: () -> Unit,
    onInlineSeek: (Float) -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit,
    onRename: () -> Unit,
    onDetails: () -> Unit
) {
    var menuOpen by remember { mutableStateOf(false) }
    val isVideo = recording.videoAvailable
    val borderColor = if (selected) GalleryAccentBlue else GalleryBorder
    val cardClickable = selectionMode || isVideo
    val listThumbWidth = if (compact) 0.dp else if (isVideo) 112.dp else 128.dp
    val listThumbHeight = if (compact) 0.dp else if (isVideo) 76.dp else 84.dp

    Card(
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        colors = CardDefaults.cardColors(containerColor = GalleryCardBackground),
        shape = CardShape,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, borderColor, CardShape)
            .then(
                if (cardClickable) {
                    Modifier.clickableWithLongPress(onCardClick, onLongClick)
                } else {
                    Modifier.clickableWithLongPress(onClick = {}, onLongClick = onLongClick)
                }
            )
    ) {
        if (compact) {
            Column(Modifier.padding(10.dp)) {
                if (isVideo) {
                    VideoRecordingThumbnail(
                        recording = recording,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1.35f)
                    )
                } else {
                    AudioInlinePlayerPanel(
                        recording = recording,
                        playback = playback,
                        enabled = !selectionMode,
                        compact = true,
                        onPlayPause = onInlinePlayPause,
                        onSeek = onInlineSeek,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1.35f)
                    )
                }
                Row(
                    Modifier.fillMaxWidth().padding(top = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        Modifier
                            .weight(1f)
                            .then(
                                if (!isVideo && !selectionMode) {
                                    Modifier.clickableWithLongPress(onClick = {}, onLongClick = onLongClick)
                                } else Modifier
                            )
                    ) {
                        if (selected) {
                            Icon(
                                Icons.Filled.CheckCircle,
                                contentDescription = null,
                                tint = GalleryAccentBlue,
                                modifier = Modifier.padding(bottom = 4.dp)
                            )
                        }
                        Text(
                            recording.displayLabel,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        SourceRow(recording.sourceName, iconSize = 12.dp, textSize = 11.sp)
                    }
                    if (!selectionMode) {
                        RecordingCardActions(
                            favorite = recording.favorite,
                            onToggleFavorite = onToggleFavorite,
                            menuOpen = menuOpen,
                            onOpenMenu = { menuOpen = true },
                            onDismissMenu = { menuOpen = false },
                            onPlay = onPlayFromMenu,
                            onRename = onRename,
                            onShare = onShare,
                            onDelete = onDelete,
                            onDetails = onDetails,
                            iconSize = 20.dp,
                            buttonSize = 32.dp
                        )
                    }
                }
            }
        } else {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (selected) {
                    Icon(
                        Icons.Filled.CheckCircle,
                        contentDescription = null,
                        tint = GalleryAccentBlue,
                        modifier = Modifier.padding(end = 8.dp)
                    )
                }
                if (isVideo) {
                    VideoRecordingThumbnail(
                        recording = recording,
                        modifier = Modifier.size(width = listThumbWidth, height = listThumbHeight)
                    )
                } else {
                    AudioInlinePlayerPanel(
                        recording = recording,
                        playback = playback,
                        enabled = !selectionMode,
                        compact = false,
                        onPlayPause = onInlinePlayPause,
                        onSeek = onInlineSeek,
                        modifier = Modifier.size(width = listThumbWidth, height = listThumbHeight)
                    )
                }
                Column(
                    Modifier
                        .weight(1f)
                        .padding(horizontal = 12.dp)
                        .then(
                            if (!isVideo && !selectionMode) {
                                Modifier.clickableWithLongPress(onClick = {}, onLongClick = onLongClick)
                            } else Modifier
                        )
                ) {
                    Text(
                        recording.displayLabel,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF111827),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    SourceRow(recording.sourceName, modifier = Modifier.padding(top = 4.dp))
                    Text(
                        MediaUtils.formatDateTime(recording.createdAtMillis),
                        fontSize = 12.sp,
                        color = GalleryMutedText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
                if (!selectionMode) {
                    RecordingCardActions(
                        favorite = recording.favorite,
                        onToggleFavorite = onToggleFavorite,
                        menuOpen = menuOpen,
                        onOpenMenu = { menuOpen = true },
                        onDismissMenu = { menuOpen = false },
                        onPlay = onPlayFromMenu,
                        onRename = onRename,
                        onShare = onShare,
                        onDelete = onDelete,
                        onDetails = onDetails,
                        iconSize = 22.dp,
                        buttonSize = 36.dp
                    )
                }
            }
        }
    }
}

@Composable
private fun RecordingCardActions(
    favorite: Boolean,
    onToggleFavorite: () -> Unit,
    menuOpen: Boolean,
    onOpenMenu: () -> Unit,
    onDismissMenu: () -> Unit,
    onPlay: () -> Unit,
    onRename: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit,
    onDetails: () -> Unit,
    iconSize: androidx.compose.ui.unit.Dp,
    buttonSize: androidx.compose.ui.unit.Dp
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        IconButton(onClick = onToggleFavorite, modifier = Modifier.size(buttonSize)) {
            Icon(
                if (favorite) Icons.Filled.Star else Icons.Filled.StarBorder,
                contentDescription = if (favorite) "Unfavorite" else "Favorite",
                tint = if (favorite) Color(0xFFFFC107) else GalleryMutedText,
                modifier = Modifier.size(iconSize)
            )
        }
        Box {
            IconButton(onClick = onOpenMenu, modifier = Modifier.size(buttonSize)) {
                Icon(
                    Icons.Filled.MoreVert,
                    contentDescription = "More",
                    tint = GalleryMutedText,
                    modifier = Modifier.size(iconSize)
                )
            }
            ItemMenu(
                expanded = menuOpen,
                onDismiss = onDismissMenu,
                onPlay = onPlay,
                onRename = onRename,
                onShare = onShare,
                onDelete = onDelete,
                onDetails = onDetails
            )
        }
    }
}

@Composable
private fun VideoRecordingThumbnail(recording: RecordingEntity, modifier: Modifier = Modifier) {
    Box(
        modifier
            .clip(ThumbShape)
            .background(Color(0xFF1A1A1A))
    ) {
        if (recording.thumbnailPath != null) {
            AsyncImage(
                model = File(recording.thumbnailPath),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )
        }
        TypeBadge(
            label = "Video",
            icon = Icons.Filled.Videocam,
            dark = true,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(6.dp)
        )
        Box(
            Modifier
                .align(Alignment.Center)
                .size(36.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.92f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Filled.PlayArrow,
                contentDescription = null,
                tint = Color(0xFF111827),
                modifier = Modifier.size(22.dp)
            )
        }
        DurationBadge(
            text = MediaUtils.formatDuration(recording.durationMillis),
            modifier = Modifier.align(Alignment.BottomEnd).padding(6.dp)
        )
    }
}

@Composable
private fun AudioInlinePlayerPanel(
    recording: RecordingEntity,
    playback: GalleryInlinePlaybackState,
    enabled: Boolean,
    compact: Boolean,
    onPlayPause: () -> Unit,
    onSeek: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val isActive = playback.isActiveFor(recording.id)
    val durationMs = when {
        isActive && playback.durationMs > 0L -> playback.durationMs
        else -> recording.durationMillis.coerceAtLeast(0L)
    }
    val positionMs = if (isActive) playback.positionMs else 0L
    val progress = if (durationMs > 0L) positionMs.toFloat() / durationMs.toFloat() else 0f
    val showPause = isActive && playback.isPlaying && !playback.isBuffering
    val showBuffering = isActive && playback.isBuffering

    val playButtonSize = if (compact) 32.dp else 36.dp
    val playIconSize = if (compact) 18.dp else 20.dp
    val innerPadding = if (compact) 6.dp else 8.dp

    Box(
        modifier
            .clip(ThumbShape)
            .background(GalleryAudioPanel)
            .border(1.dp, GalleryAccentBlue.copy(alpha = 0.12f), ThumbShape)
    ) {
        TypeBadge(
            label = "Audio",
            icon = Icons.Filled.Mic,
            dark = false,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(6.dp)
        )
        Row(
            Modifier
                .matchParentSize()
                .padding(start = innerPadding, end = innerPadding, top = 22.dp, bottom = innerPadding),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .size(playButtonSize)
                    .clip(CircleShape)
                    .background(GalleryAccentBlue.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                IconButton(
                    onClick = onPlayPause,
                    enabled = enabled,
                    modifier = Modifier.size(playButtonSize)
                ) {
                    when {
                        showBuffering -> CircularProgressIndicator(
                            modifier = Modifier.size(playIconSize),
                            strokeWidth = 2.dp,
                            color = GalleryAccentBlue
                        )
                        showPause -> Icon(
                            Icons.Filled.Pause,
                            contentDescription = "Pause",
                            tint = GalleryAccentBlue,
                            modifier = Modifier.size(playIconSize)
                        )
                        else -> Icon(
                            Icons.Filled.PlayArrow,
                            contentDescription = "Play",
                            tint = GalleryAccentBlue,
                            modifier = Modifier.size(playIconSize)
                        )
                    }
                }
            }
            Column(
                Modifier
                    .weight(1f)
                    .padding(start = 2.dp)
            ) {
                SeekableWaveform(
                    progress = progress,
                    seed = recording.id.toInt(),
                    enabled = enabled,
                    onSeek = onSeek,
                    barHeight = if (compact) 22.dp else 26.dp
                )
                Row(
                    Modifier.fillMaxWidth().padding(top = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        MediaUtils.formatDuration(positionMs),
                        fontSize = if (compact) 9.sp else 10.sp,
                        color = GalleryAccentBlue,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        MediaUtils.formatDuration(durationMs),
                        fontSize = if (compact) 9.sp else 10.sp,
                        color = GalleryMutedText
                    )
                }
            }
        }
    }
}

@Composable
private fun SeekableWaveform(
    progress: Float,
    seed: Int,
    enabled: Boolean,
    onSeek: (Float) -> Unit,
    barHeight: androidx.compose.ui.unit.Dp
) {
    val bars = remember(seed) {
        Random(seed).let { r -> List(28) { r.nextFloat() * 0.65f + 0.25f } }
    }
    var dragProgress by remember { mutableStateOf<Float?>(null) }
    val displayProgress = (dragProgress ?: progress).coerceIn(0f, 1f)
    val density = LocalDensity.current

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(barHeight)
            .then(
                if (enabled) {
                    Modifier.pointerInput(seed) {
                        detectTapGestures { offset ->
                            val fraction = (offset.x / size.width).coerceIn(0f, 1f)
                            onSeek(fraction)
                        }
                    }.pointerInput(seed, density) {
                        detectHorizontalDragGestures(
                            onDragStart = { start ->
                                dragProgress = (start.x / size.width).coerceIn(0f, 1f)
                            },
                            onHorizontalDrag = { change, _ ->
                                change.consume()
                                dragProgress = (change.position.x / size.width).coerceIn(0f, 1f)
                            },
                            onDragEnd = {
                                dragProgress?.let(onSeek)
                                dragProgress = null
                            },
                            onDragCancel = { dragProgress = null }
                        )
                    }
                } else Modifier
            )
    ) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            bars.forEachIndexed { index, h ->
                val barCenter = (index + 0.5f) / bars.size
                val played = barCenter <= displayProgress
                Box(
                    Modifier
                        .weight(1f)
                        .height(barHeight * h)
                        .clip(RoundedCornerShape(2.dp))
                        .background(
                            if (played) GalleryAccentBlue.copy(alpha = 0.85f)
                            else GalleryWaveformTint.copy(alpha = 0.45f)
                        )
                )
            }
        }
    }
}

@Composable
private fun TypeBadge(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    dark: Boolean,
    modifier: Modifier = Modifier
) {
    val bg = if (dark) Color(0xCC000000) else Color.White.copy(alpha = 0.92f)
    val fg = if (dark) Color.White else GalleryMutedText
    Row(
        modifier
            .clip(RoundedCornerShape(6.dp))
            .background(bg)
            .padding(horizontal = 6.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(11.dp), tint = fg)
        Spacer(Modifier.width(3.dp))
        Text(label, color = fg, fontSize = 10.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun SourceRow(
    sourceName: String,
    modifier: Modifier = Modifier,
    iconSize: androidx.compose.ui.unit.Dp = 14.dp,
    textSize: androidx.compose.ui.unit.TextUnit = 13.sp
) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        SourceLeadingIcon(sourceName, iconSize)
        Spacer(Modifier.width(4.dp))
        Text(
            sourceName,
            fontSize = textSize,
            color = GalleryMutedText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun SourceLeadingIcon(sourceName: String, size: androidx.compose.ui.unit.Dp) {
    val lower = sourceName.lowercase()
    val (icon, tint) = when {
        lower.contains("whatsapp") -> Icons.Filled.Chat to Color(0xFF25D366)
        lower.contains("phone") || lower.contains("telephony") || lower.contains("dialer") ->
            Icons.Filled.Phone to GalleryAccentBlue
        else -> Icons.Filled.Phone to GalleryMutedText
    }
    Icon(icon, contentDescription = null, modifier = Modifier.size(size), tint = tint)
}

@Composable
private fun DurationBadge(text: String, modifier: Modifier = Modifier) {
    Box(
        modifier
            .clip(RoundedCornerShape(4.dp))
            .background(Color(0xCC000000))
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Text(text, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun ItemMenu(
    expanded: Boolean,
    onDismiss: () -> Unit,
    onPlay: () -> Unit,
    onRename: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit,
    onDetails: () -> Unit
) {
    DropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
        DropdownMenuItem(
            text = { Text("Play") },
            leadingIcon = { Icon(Icons.Filled.PlayArrow, null) },
            onClick = { onDismiss(); onPlay() }
        )
        DropdownMenuItem(text = { Text("Rename") }, onClick = { onDismiss(); onRename() })
        DropdownMenuItem(
            text = { Text("Share") },
            leadingIcon = { Icon(Icons.Filled.Share, null) },
            onClick = { onDismiss(); onShare() }
        )
        DropdownMenuItem(
            text = { Text("Details") },
            leadingIcon = { Icon(Icons.Filled.Info, null) },
            onClick = { onDismiss(); onDetails() }
        )
        DropdownMenuItem(
            text = { Text("Delete") },
            leadingIcon = { Icon(Icons.Filled.Delete, null) },
            onClick = { onDismiss(); onDelete() }
        )
    }
}

@Composable
private fun EmptyState(tab: GalleryTab, filter: GalleryFilter, searching: Boolean) {
    val (icon, title, subtitle) = when {
        searching -> Triple(Icons.Filled.Search, "No matches", "Try a different name, number or date.")
        filter == GalleryFilter.FAVORITES -> Triple(Icons.Filled.Star, "No favorites yet", "Tap the star on a recording to keep it here.")
        tab == GalleryTab.AUDIO -> Triple(Icons.Filled.Mic, "No audio recordings", "Audio fallbacks (recorded when video wasn't possible) will appear here.")
        tab == GalleryTab.VIDEO -> Triple(Icons.Filled.Videocam, "No video recordings", "Screen recordings of your calls will appear here.")
        else -> Triple(Icons.Filled.Videocam, "No recordings yet", "Recordings you make will appear here.")
    }
    Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, contentDescription = null, tint = GalleryAccentBlue, modifier = Modifier.size(64.dp))
            Text(
                title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(top = 12.dp)
            )
            Text(
                subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = GalleryMutedText,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}

@Composable
private fun ShimmerList() {
    LazyColumn(
        contentPadding = listContentPadding,
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        items(6) {
            Card(
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                colors = CardDefaults.cardColors(containerColor = GalleryCardBackground),
                shape = CardShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, GalleryBorder, CardShape)
            ) {
                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(112.dp, 76.dp).clip(ThumbShape).shimmer())
                    Column(
                        Modifier
                            .weight(1f)
                            .padding(start = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(Modifier.fillMaxWidth(0.75f).height(14.dp).clip(RoundedCornerShape(4.dp)).shimmer())
                        Box(Modifier.fillMaxWidth(0.45f).height(12.dp).clip(RoundedCornerShape(4.dp)).shimmer())
                        Box(Modifier.fillMaxWidth(0.55f).height(11.dp).clip(RoundedCornerShape(4.dp)).shimmer())
                    }
                }
            }
        }
    }
}

@Composable
private fun RenameDialog(current: String, onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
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
private fun DetailsDialog(recording: RecordingEntity, onDismiss: () -> Unit) {
    val dir = CallDirection.fromName(recording.callDirection)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(recording.displayLabel) },
        text = {
            Column {
                DetailRow("Name", recording.displayLabel)
                recording.contactName?.let { DetailRow("Contact", it) }
                recording.phoneNumber?.let { DetailRow("Number", it) }
                DetailRow("App / source", recording.sourceName)
                DetailRow("Type", if (recording.videoAvailable) "Video" else "Audio only")
                if (dir != CallDirection.UNKNOWN) {
                    DetailRow("Direction", dir.name.lowercase().replaceFirstChar { it.uppercase() })
                }
                DetailRow("Date", MediaUtils.formatDateTime(recording.createdAtMillis))
                DetailRow("Duration", MediaUtils.formatDuration(recording.durationMillis))
                DetailRow("Size", MediaUtils.formatSize(recording.sizeBytes))
                if (recording.videoAvailable) DetailRow("Resolution", recording.resolutionLabel)
                DetailRow("Audio", if (recording.audioAvailable) "Microphone included" else "No audio")
                DetailRow("File", recording.title)
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
        Text(label, fontSize = 13.sp, fontWeight = FontWeight.Medium, modifier = Modifier.width(96.dp))
        Text(value, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/* ----------------------------- Sharing ----------------------------- */

private fun shareOne(context: Context, recording: RecordingEntity) =
    shareMany(context, listOf(recording))

private fun shareMany(context: Context, recordings: List<RecordingEntity>) {
    if (recordings.isEmpty()) return
    runCatching {
        val uris = ArrayList(recordings.map { rec ->
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", File(rec.filePath))
        })
        val allAudio = recordings.all { !it.videoAvailable }
        val mime = if (allAudio) "audio/*" else "video/*"
        val intent = if (uris.size == 1) {
            Intent(Intent.ACTION_SEND).apply {
                type = mime
                putExtra(Intent.EXTRA_STREAM, uris.first())
            }
        } else {
            Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                type = mime
                putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
            }
        }.apply { addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION) }
        context.startActivity(Intent.createChooser(intent, "Share recording"))
    }
}
