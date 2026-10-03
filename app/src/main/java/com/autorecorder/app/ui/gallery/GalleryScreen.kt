package com.autorecorder.app.ui.gallery

import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.defaultMinSize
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
import androidx.compose.material.icons.filled.CalendarToday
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
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.autorecorder.app.database.RecordingEntity
import com.autorecorder.app.model.displayLabel
import com.autorecorder.app.model.galleryDisplayLabel
import com.autorecorder.app.model.resolvedCallSource
import com.autorecorder.app.model.resolvedSourceLabel
import com.autorecorder.app.model.CallDirection
import com.autorecorder.app.model.GallerySortOrder
import com.autorecorder.app.model.GalleryViewMode
import com.autorecorder.app.ui.components.clickableWithLongPress
import com.autorecorder.app.ui.recording.shareRecordings
import com.autorecorder.app.ui.components.shimmer
import com.autorecorder.app.ui.theme.AppBrushes
import com.autorecorder.app.ui.theme.AppColors
import com.autorecorder.app.ui.theme.AppShapes
import com.autorecorder.app.ui.theme.AppSpacing
import com.autorecorder.app.ui.theme.StatusBarIconStyle
import com.autorecorder.app.ui.theme.recordingsHeaderBackground
import com.autorecorder.app.util.MediaUtils
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.random.Random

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

    StatusBarIconStyle(
        lightIconsOnStatusBar = false,
        transparentStatusBar = !state.inSelectionMode
    )

    Scaffold(
        containerColor = AppColors.Background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            if (state.inSelectionMode) {
                SelectionTopBar(
                    count = state.selectedIds.size,
                    onClose = viewModel::clearSelection,
                    onSelectAll = viewModel::selectAll,
                    onShare = { shareMany(context, state.recordings.filter { it.id in state.selectedIds }) },
                    onDelete = viewModel::deleteSelected
                )
            }
        }
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .background(AppColors.Background)
        ) {
            if (!state.inSelectionMode) {
                RecordingsTopSection(
                    summary = recordingsHeaderSummary(state),
                    viewMode = state.viewMode,
                    sortMenuOpen = sortMenuOpen,
                    currentSort = state.sortOrder,
                    tab = state.tab,
                    filter = state.filter,
                    allCount = state.allCount,
                    videoCount = state.videoCount,
                    audioCount = state.audioCount,
                    onToggleSearch = { searchOpen = !searchOpen },
                    onOpenSort = { sortMenuOpen = true },
                    onCloseSort = { sortMenuOpen = false },
                    onPickSort = { viewModel.setSort(it); sortMenuOpen = false },
                    onToggleView = viewModel::toggleViewMode,
                    onPickTab = viewModel::setTab,
                    onPickFilter = viewModel::setFilter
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
                        .padding(horizontal = AppSpacing.ScreenHorizontal, vertical = 6.dp)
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
private fun RecordingsTopSection(
    summary: String,
    viewMode: GalleryViewMode,
    sortMenuOpen: Boolean,
    currentSort: GallerySortOrder,
    tab: GalleryTab,
    filter: GalleryFilter,
    allCount: Int,
    videoCount: Int,
    audioCount: Int,
    onToggleSearch: () -> Unit,
    onOpenSort: () -> Unit,
    onCloseSort: () -> Unit,
    onPickSort: (GallerySortOrder) -> Unit,
    onToggleView: () -> Unit,
    onPickTab: (GalleryTab) -> Unit,
    onPickFilter: (GalleryFilter) -> Unit
) {
    Column(Modifier.fillMaxWidth()) {
        Column(
            Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 132.dp)
                .recordingsHeaderBackground()
                .padding(bottom = 10.dp)
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = AppSpacing.ScreenHorizontal)
                    .padding(top = 22.dp, bottom = 22.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
            Column(
                Modifier
                    .weight(1f)
                    .padding(end = 10.dp)
            ) {
                Text(
                    "Recordings",
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    color = AppColors.HeaderOnGradient,
                    maxLines = 1
                )
                if (summary.isNotBlank()) {
                    Text(
                        summary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = AppColors.TextPrimary,
                        modifier = Modifier.padding(top = 6.dp),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                GalleryHeaderIconButton(
                    onClick = onToggleSearch,
                    contentDescription = "Search",
                    icon = Icons.Filled.Search
                )
                Box {
                    GalleryHeaderIconButton(
                        onClick = onOpenSort,
                        contentDescription = "Sort",
                        icon = Icons.Filled.Sort
                    )
                    DropdownMenu(expanded = sortMenuOpen, onDismissRequest = onCloseSort) {
                        GallerySortOrder.entries.forEach { order ->
                            DropdownMenuItem(
                                text = { Text(order.label) },
                                trailingIcon = {
                                    if (order == currentSort) {
                                        Icon(Icons.Filled.CheckCircle, contentDescription = null)
                                    }
                                },
                                onClick = { onPickSort(order) }
                            )
                        }
                    }
                }
                GalleryHeaderIconButton(
                    onClick = onToggleView,
                    contentDescription = "Toggle grid or list",
                    icon = if (viewMode == GalleryViewMode.GRID) Icons.AutoMirrored.Filled.ViewList
                    else Icons.Filled.GridView,
                    emphasized = true
                )
            }
        }
        }
        Column(
            Modifier
                .fillMaxWidth()
                .background(AppColors.Background)
                .padding(horizontal = AppSpacing.ScreenHorizontal)
                .padding(top = 4.dp, bottom = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MediaTypePillsRow(
                selected = tab,
                allCount = allCount,
                videoCount = videoCount,
                audioCount = audioCount,
                onPick = onPickTab
            )
            FilterChipsRow(active = filter, onPick = onPickFilter)
        }
    }
}

@Composable
private fun GalleryHeaderIconButton(
    onClick: () -> Unit,
    contentDescription: String,
    icon: ImageVector,
    emphasized: Boolean = false
) {
    val elevation = if (emphasized) 4.dp else 2.dp
    val bg = if (emphasized) AppColors.HeaderActionSurfaceEmphasis else AppColors.HeaderActionSurface
    val tint = if (emphasized) AppColors.PrimaryBlue else AppColors.TextSecondary
    Box(
        Modifier
            .size(42.dp)
            .shadow(elevation, CircleShape, clip = false)
            .clip(CircleShape)
            .background(bg)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(20.dp)
        )
    }
}

private fun galleryTabIcon(tab: GalleryTab): ImageVector = when (tab) {
    GalleryTab.ALL -> Icons.Filled.GridView
    GalleryTab.VIDEO -> Icons.Filled.Videocam
    GalleryTab.AUDIO -> Icons.Filled.Mic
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
        modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        GalleryTab.entries.forEach { tab ->
            val count = when (tab) {
                GalleryTab.ALL -> allCount
                GalleryTab.VIDEO -> videoCount
                GalleryTab.AUDIO -> audioCount
            }
            val isSelected = selected == tab
            val shape = AppShapes.TabPill
            Box(
                Modifier
                    .weight(1f)
                    .height(44.dp)
                    .clip(shape)
                    .background(if (isSelected) AppColors.PrimaryBlue else AppColors.SurfaceAlt)
                    .clickableWithLongPress(onClick = { onPick(tab) }, onLongClick = {}),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 6.dp)
                ) {
                    Icon(
                        galleryTabIcon(tab),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = if (isSelected) AppColors.OnPrimary else AppColors.TextSecondary
                    )
                    Text(
                        "${tab.label} ($count)",
                        fontSize = 14.sp,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (isSelected) AppColors.OnPrimary else AppColors.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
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
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        listOf(GalleryFilter.TODAY, GalleryFilter.THIS_WEEK, GalleryFilter.FAVORITES).forEach { f ->
            val selected = active == f
            val shape = AppShapes.Chip
            Row(
                Modifier
                    .height(40.dp)
                    .clip(shape)
                    .then(
                        if (selected) {
                            Modifier
                                .background(AppColors.Surface)
                                .border(1.dp, AppColors.PrimaryBlue, shape)
                        } else {
                            Modifier.background(AppColors.Surface)
                        }
                    )
                    .clickableWithLongPress(onClick = { onPick(f) }, onLongClick = {})
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                when (f) {
                    GalleryFilter.FAVORITES -> Icon(
                        Icons.Filled.Star,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = if (selected) AppColors.PrimaryBlue else AppColors.TextSecondary
                    )
                    else -> Icon(
                        Icons.Filled.CalendarToday,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = if (selected) AppColors.PrimaryBlue else AppColors.TextSecondary
                    )
                }
                Text(
                    f.label,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (selected) AppColors.PrimaryBlue else AppColors.TextSecondary
                )
            }
        }
    }
}

/* ----------------------------- List & grid ----------------------------- */

private val listContentPadding = PaddingValues(
    start = 0.dp,
    end = 0.dp,
    top = 2.dp,
    bottom = AppSpacing.BottomNavClearance
)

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
    val groups = remember(state.recordings) { groupRecordingsByDay(state.recordings) }
    LazyColumn(
        state = listState,
        contentPadding = listContentPadding,
        verticalArrangement = Arrangement.spacedBy(2.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        groups.forEach { group ->
            item(key = "day-${group.dayKey}") {
                DaySectionHeader(
                    heading = group.heading,
                    subheading = group.subheading,
                    itemCount = group.items.size
                )
            }
            items(group.items, key = { it.id }) { rec ->
                RecordingListItem(
                    recording = rec,
                    playback = playback,
                    selected = rec.id in state.selectedIds,
                    selectionMode = state.inSelectionMode,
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
private fun RecordingListItem(
    recording: RecordingEntity,
    playback: GalleryInlinePlaybackState,
    selected: Boolean,
    selectionMode: Boolean,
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
    when {
        recording.videoAvailable -> VideoRecordingListCard(
            recording = recording,
            selected = selected,
            selectionMode = selectionMode,
            onCardClick = onCardClick,
            onLongClick = onLongClick,
            onPlayFromMenu = onPlayFromMenu,
            onToggleFavorite = onToggleFavorite,
            onShare = onShare,
            onDelete = onDelete,
            onRename = onRename,
            onDetails = onDetails
        )
        playback.isActiveFor(recording.id) -> ExpandedAudioPlayerCard(
            recording = recording,
            playback = playback,
            selected = selected,
            selectionMode = selectionMode,
            onLongClick = onLongClick,
            onPlayFromMenu = onPlayFromMenu,
            onToggleFavorite = onToggleFavorite,
            onInlinePlayPause = onInlinePlayPause,
            onInlineSeek = onInlineSeek,
            onShare = onShare,
            onDelete = onDelete,
            onRename = onRename,
            onDetails = onDetails
        )
        else -> CompactAudioListCard(
            recording = recording,
            selected = selected,
            selectionMode = selectionMode,
            onLongClick = onLongClick,
            onPlayFromMenu = onPlayFromMenu,
            onToggleFavorite = onToggleFavorite,
            onInlinePlayPause = onInlinePlayPause,
            onShare = onShare,
            onDelete = onDelete,
            onRename = onRename,
            onDetails = onDetails
        )
    }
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
    if (!compact) {
        RecordingListItem(
            recording, playback, selected, selectionMode,
            onCardClick, onLongClick, onPlayFromMenu, onToggleFavorite,
            onInlinePlayPause, onInlineSeek, onShare, onDelete, onRename, onDetails
        )
        return
    }
    var menuOpen by remember { mutableStateOf(false) }
    val isVideo = recording.videoAvailable
    Column(
        Modifier
            .fillMaxWidth()
            .background(AppColors.Surface)
            .animateContentSize()
            .then(
                if (selectionMode || isVideo) Modifier.clickableWithLongPress(onCardClick, onLongClick)
                else Modifier.clickableWithLongPress(onClick = {}, onLongClick = onLongClick)
            )
    ) {
        Column(Modifier.padding(8.dp)) {
            if (isVideo) {
                Column(
                    Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    VideoRecordingThumbnail(
                        recording = recording,
                        modifier = Modifier.fillMaxWidth().aspectRatio(1.35f)
                    )
                    Text(
                        "Video recording",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Medium,
                        color = AppColors.TextMuted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
            } else if (playback.isActiveFor(recording.id)) {
                ExpandedAudioPlayerCard(
                    recording = recording,
                    playback = playback,
                    selected = selected,
                    selectionMode = selectionMode,
                    onLongClick = onLongClick,
                    onPlayFromMenu = onPlayFromMenu,
                    onToggleFavorite = onToggleFavorite,
                    onInlinePlayPause = onInlinePlayPause,
                    onInlineSeek = onInlineSeek,
                    onShare = onShare,
                    onDelete = onDelete,
                    onRename = onRename,
                    onDetails = onDetails,
                    embedded = true
                )
            } else {
                CompactAudioListCard(
                    recording = recording,
                    selected = selected,
                    selectionMode = selectionMode,
                    onLongClick = onLongClick,
                    onPlayFromMenu = onPlayFromMenu,
                    onToggleFavorite = onToggleFavorite,
                    onInlinePlayPause = onInlinePlayPause,
                    onShare = onShare,
                    onDelete = onDelete,
                    onRename = onRename,
                    onDetails = onDetails,
                    embedded = true
                )
            }
            if (isVideo) {
                Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            recording.galleryDisplayLabel(),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        RecordingSourceLine(
                            recording = recording,
                            modifier = Modifier.padding(top = 2.dp),
                            iconSize = 12.dp,
                            textSize = 11.sp
                        )
                        RecordingDateLine(
                            recording = recording,
                            modifier = Modifier.padding(top = 1.dp),
                            textSize = 11.sp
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
                            onDetails = onDetails
                        )
                    }
                }
            }
        }
        HorizontalDivider(color = AppColors.Border, thickness = 0.5.dp)
    }
}

@Composable
private fun DaySectionHeader(heading: String, subheading: String, itemCount: Int) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = AppSpacing.ScreenHorizontal)
            .padding(top = 10.dp, bottom = 4.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        Text(heading, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = AppColors.TextPrimary)
        Text(
            subheading,
            fontSize = 11.sp,
            color = AppColors.TextMuted,
            modifier = Modifier.padding(start = 6.dp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (itemCount > 0) {
            Text(
                " · $itemCount",
                fontSize = 11.sp,
                color = AppColors.TextMuted,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun RecordingListCard(
    highlight: Boolean = false,
    embedded: Boolean = false,
    content: @Composable () -> Unit
) {
    if (embedded) {
        content()
        return
    }
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = AppSpacing.ScreenHorizontal, vertical = 4.dp)
            .border(0.5.dp, AppColors.Border, AppShapes.Card),
        shape = AppShapes.Card,
        colors = CardDefaults.cardColors(
            containerColor = if (highlight) AppColors.ActiveAudioRowSurface else AppColors.Surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        content()
    }
}

@Composable
private fun VideoRecordingListCard(
    recording: RecordingEntity,
    selected: Boolean,
    selectionMode: Boolean,
    onCardClick: () -> Unit,
    onLongClick: () -> Unit,
    onPlayFromMenu: () -> Unit,
    onToggleFavorite: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit,
    onRename: () -> Unit,
    onDetails: () -> Unit
) {
    var menuOpen by remember { mutableStateOf(false) }
    RecordingListCard {
        Row(
            Modifier
                .fillMaxWidth()
                .clickableWithLongPress(onCardClick, onLongClick)
                .padding(AppSpacing.CardPadding),
            verticalAlignment = Alignment.Top
        ) {
            if (selected) {
                Icon(Icons.Filled.CheckCircle, null, tint = AppColors.PrimaryBlue, modifier = Modifier.size(16.dp).padding(end = 4.dp))
            }
            RecordingMediaLeadColumn(isVideo = true, recording = recording)
            Column(Modifier.weight(1f).padding(start = 8.dp, end = 4.dp)) {
                RecordingCardTitle(recording)
                RecordingSourceLine(recording, modifier = Modifier.padding(top = 4.dp))
                RecordingDateLine(recording, modifier = Modifier.padding(top = 2.dp))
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
                    onDetails = onDetails
                )
            }
        }
    }
}

@Composable
private fun CompactAudioListCard(
    recording: RecordingEntity,
    selected: Boolean,
    selectionMode: Boolean,
    onLongClick: () -> Unit,
    onPlayFromMenu: () -> Unit,
    onToggleFavorite: () -> Unit,
    onInlinePlayPause: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit,
    onRename: () -> Unit,
    onDetails: () -> Unit,
    embedded: Boolean = false
) {
    AudioRecordingRow(
        recording = recording,
        playback = null,
        selected = selected,
        selectionMode = selectionMode,
        onLongClick = onLongClick,
        onPlayFromMenu = onPlayFromMenu,
        onToggleFavorite = onToggleFavorite,
        onInlinePlayPause = onInlinePlayPause,
        onInlineSeek = {},
        onShare = onShare,
        onDelete = onDelete,
        onRename = onRename,
        onDetails = onDetails,
        embedded = embedded
    )
}

@Composable
private fun ExpandedAudioPlayerCard(
    recording: RecordingEntity,
    playback: GalleryInlinePlaybackState,
    selected: Boolean,
    selectionMode: Boolean,
    onLongClick: () -> Unit,
    onPlayFromMenu: () -> Unit,
    onToggleFavorite: () -> Unit,
    onInlinePlayPause: () -> Unit,
    onInlineSeek: (Float) -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit,
    onRename: () -> Unit,
    onDetails: () -> Unit,
    embedded: Boolean = false
) {
    AudioRecordingRow(
        recording = recording,
        playback = playback,
        selected = selected,
        selectionMode = selectionMode,
        onLongClick = onLongClick,
        onPlayFromMenu = onPlayFromMenu,
        onToggleFavorite = onToggleFavorite,
        onInlinePlayPause = onInlinePlayPause,
        onInlineSeek = onInlineSeek,
        onShare = onShare,
        onDelete = onDelete,
        onRename = onRename,
        onDetails = onDetails,
        embedded = embedded
    )
}

@Composable
private fun AudioRecordingRow(
    recording: RecordingEntity,
    playback: GalleryInlinePlaybackState?,
    selected: Boolean,
    selectionMode: Boolean,
    onLongClick: () -> Unit,
    onPlayFromMenu: () -> Unit,
    onToggleFavorite: () -> Unit,
    onInlinePlayPause: () -> Unit,
    onInlineSeek: (Float) -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit,
    onRename: () -> Unit,
    onDetails: () -> Unit,
    embedded: Boolean
) {
    var menuOpen by remember { mutableStateOf(false) }
    val isActive = playback?.isActiveFor(recording.id) == true
    val durationMs = when {
        isActive && (playback?.durationMs ?: 0L) > 0L -> playback!!.durationMs
        else -> recording.durationMillis.coerceAtLeast(0L)
    }
    val positionMs = if (isActive) playback?.positionMs ?: 0L else 0L
    val progress = if (durationMs > 0L) positionMs.toFloat() / durationMs else 0f
    val showPause = isActive && playback?.isPlaying == true && playback.isBuffering != true
    val showBuffering = isActive && playback?.isBuffering == true

    val row = @Composable {
        Row(
            Modifier
                .fillMaxWidth()
                .clickableWithLongPress(onClick = {}, onLongClick = onLongClick)
                .padding(if (embedded) 0.dp else AppSpacing.CardPadding),
            verticalAlignment = Alignment.Top
        ) {
            if (selected && !embedded) {
                Icon(Icons.Filled.CheckCircle, null, tint = AppColors.PrimaryBlue, modifier = Modifier.size(16.dp).padding(end = 4.dp))
            }
            RecordingMediaLeadColumn(
                isVideo = false,
                recording = recording,
                isActive = isActive,
                showPause = showPause,
                showBuffering = showBuffering,
                onPlayClick = onInlinePlayPause,
                playEnabled = !selectionMode
            )
            Column(Modifier.weight(1f).padding(start = 8.dp, end = 4.dp)) {
                RecordingCardTitle(recording, compact = isActive)
                RecordingSourceLine(
                    recording,
                    modifier = Modifier.padding(top = 4.dp),
                    includeDate = true
                )
                DecorativeWaveform(
                    seed = recording.id.toInt(),
                    progress = if (isActive) progress else 0f,
                    interactive = isActive && !selectionMode,
                    onSeek = onInlineSeek,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp)
                        .height(if (isActive) 24.dp else 16.dp),
                    barHeight = if (isActive) 24.dp else 16.dp,
                    emphasizeProgress = isActive,
                    useHeaderGradient = isActive
                )
                if (isActive) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            MediaUtils.formatDuration(positionMs),
                            fontSize = 13.sp,
                            color = AppColors.TextSecondary
                        )
                        Text(
                            MediaUtils.formatDuration(durationMs),
                            fontSize = 13.sp,
                            color = AppColors.TextMuted
                        )
                    }
                }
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
                    favoriteTintActive = if (isActive) AppColors.PrimaryBlue else AppColors.Warning,
                    modifier = if (isActive) Modifier.padding(top = 4.dp) else Modifier
                )
            }
        }
    }
    if (embedded) {
        row()
    } else {
        RecordingListCard(highlight = isActive, embedded = embedded) { row() }
    }
}

@Composable
private fun CompactPlayButton(
    showPause: Boolean,
    showBuffering: Boolean,
    onClick: () -> Unit,
    size: androidx.compose.ui.unit.Dp,
    modifier: Modifier = Modifier
) {
    Box(
        modifier
            .size(size)
            .clip(CircleShape)
            .background(AppBrushes.recordingsMediaGradient)
            .clickableWithLongPress(onClick = onClick, onLongClick = {}),
        contentAlignment = Alignment.Center
    ) {
        when {
            showBuffering -> CircularProgressIndicator(
                modifier = Modifier.size(size * 0.45f),
                strokeWidth = 2.dp,
                color = AppColors.OnPrimary
            )
            showPause -> Icon(Icons.Filled.Pause, "Pause", tint = AppColors.OnPrimary, modifier = Modifier.size(size * 0.42f))
            else -> Icon(
                Icons.Filled.PlayArrow,
                "Play",
                tint = AppColors.OnPrimary,
                modifier = Modifier.size(size * 0.46f)
            )
        }
    }
}

@Composable
private fun RecordingMediaLeadColumn(
    isVideo: Boolean,
    recording: RecordingEntity,
    isActive: Boolean = false,
    showPause: Boolean = false,
    showBuffering: Boolean = false,
    onPlayClick: () -> Unit = {},
    playEnabled: Boolean = true,
    compactLabel: Boolean = false
) {
    val playSize = when {
        isVideo -> 0.dp
        isActive -> 50.dp
        else -> 44.dp
    }
    Column(
        Modifier.width(RecordingLeadWidth),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (isVideo) {
            VideoRecordingThumbnail(
                recording = recording,
                modifier = Modifier.size(width = 72.dp, height = 52.dp)
            )
        } else {
            CompactPlayButton(
                showPause = showPause,
                showBuffering = showBuffering,
                onClick = onPlayClick,
                size = playSize,
                modifier = Modifier.then(if (!playEnabled) Modifier.alpha(0.55f) else Modifier)
            )
        }
        Text(
            text = if (isVideo) "Video recording" else "Audio recording",
            fontSize = if (compactLabel) 9.sp else 10.sp,
            fontWeight = FontWeight.Medium,
            color = AppColors.TextMuted,
            textAlign = TextAlign.Center,
            lineHeight = if (compactLabel) 11.sp else 12.sp,
            maxLines = 2,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp)
        )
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
    favoriteTintActive: Color = AppColors.Warning,
    modifier: Modifier = Modifier
) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onToggleFavorite, modifier = Modifier.size(36.dp)) {
            Icon(
                if (favorite) Icons.Filled.Star else Icons.Filled.StarBorder,
                contentDescription = if (favorite) "Unfavorite" else "Favorite",
                tint = if (favorite) favoriteTintActive else AppColors.TextMuted,
                modifier = Modifier.size(20.dp)
            )
        }
        Box {
            IconButton(onClick = onOpenMenu, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Filled.MoreVert, contentDescription = "More", tint = AppColors.TextMuted, modifier = Modifier.size(20.dp))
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
            .clip(AppShapes.Thumb)
            .background(AppColors.VideoPreviewBackdrop)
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
                .size(28.dp)
                .clip(CircleShape)
                .background(AppColors.MediaScrimLight),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Filled.PlayArrow,
                contentDescription = null,
                tint = AppColors.PrimaryBlue,
                modifier = Modifier.size(16.dp)
            )
        }
        DurationBadge(
            text = MediaUtils.formatDuration(recording.durationMillis),
            modifier = Modifier.align(Alignment.BottomEnd).padding(6.dp)
        )
    }
}

@Composable
private fun DecorativeWaveform(
    progress: Float,
    seed: Int,
    interactive: Boolean,
    onSeek: (Float) -> Unit = {},
    modifier: Modifier = Modifier,
    barHeight: androidx.compose.ui.unit.Dp,
    emphasizeProgress: Boolean = false,
    useHeaderGradient: Boolean = false
) {
    val playedBrush = if (useHeaderGradient) AppBrushes.recordingsMediaGradient else null
    val bars = remember(seed) {
        Random(seed).let { r -> List(28) { r.nextFloat() * 0.65f + 0.25f } }
    }
    var dragProgress by remember { mutableStateOf<Float?>(null) }
    val displayProgress = (dragProgress ?: progress).coerceIn(0f, 1f)
    val density = LocalDensity.current

    BoxWithConstraints(
        modifier = modifier
            .height(barHeight)
            .then(
                if (interactive) {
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
                        .clip(AppShapes.WaveBar)
                        .then(
                            when {
                                !played -> Modifier.background(AppColors.Border)
                                playedBrush != null -> Modifier.background(playedBrush)
                                emphasizeProgress -> Modifier.background(AppColors.AudioAccent)
                                else -> Modifier.background(AppColors.AudioAccent.copy(alpha = 0.85f))
                            }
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
    val bg = if (dark) AppColors.MediaScrim else AppColors.MediaScrimLight
    val fg = if (dark) AppColors.OnPrimary else AppColors.TextMuted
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
private fun DurationBadge(text: String, modifier: Modifier = Modifier) {
    Box(
        modifier
            .clip(RoundedCornerShape(4.dp))
            .background(AppColors.MediaScrim)
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Text(text, color = AppColors.OnPrimary, fontSize = 11.sp, fontWeight = FontWeight.Medium)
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
            Icon(icon, contentDescription = null, tint = AppColors.PrimaryBlue, modifier = Modifier.size(64.dp))
            Text(
                title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(top = 12.dp)
            )
            Text(
                subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = AppColors.TextMuted,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}

@Composable
private fun ShimmerList() {
    LazyColumn(
        contentPadding = listContentPadding,
        verticalArrangement = Arrangement.spacedBy(0.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        items(8) {
            Column(Modifier.fillMaxWidth()) {
                Row(
                    Modifier.padding(horizontal = AppSpacing.ScreenHorizontal, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(Modifier.size(76.dp, 52.dp).clip(AppShapes.Thumb).shimmer())
                    Column(
                        Modifier.weight(1f).padding(start = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(Modifier.fillMaxWidth(0.7f).height(12.dp).clip(RoundedCornerShape(4.dp)).shimmer())
                        Box(Modifier.fillMaxWidth(0.5f).height(10.dp).clip(RoundedCornerShape(4.dp)).shimmer())
                    }
                }
                HorizontalDivider(color = AppColors.Border, thickness = 0.5.dp)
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
                DetailRow("App / source", recording.resolvedSourceLabel())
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

private val RecordingLeadWidth = 72.dp

@Composable
private fun RecordingCardTitle(recording: RecordingEntity, compact: Boolean = false) {
    Text(
        recording.galleryDisplayLabel(),
        fontSize = if (compact) 16.sp else 18.sp,
        fontWeight = FontWeight.SemiBold,
        color = AppColors.TextPrimary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
private fun RecordingSourceLine(
    recording: RecordingEntity,
    modifier: Modifier = Modifier,
    includeDate: Boolean = false,
    iconSize: androidx.compose.ui.unit.Dp = 18.dp,
    textSize: androidx.compose.ui.unit.TextUnit = 14.sp
) {
    val source = remember(recording.id, recording.sourceName, recording.filePath) {
        recording.resolvedCallSource()
    }
    val appLabel = remember(recording.id, recording.sourceName, recording.filePath) {
        recording.resolvedSourceLabel()
    }
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        CallSourceIcon(source = source, size = iconSize)
        Spacer(Modifier.width(6.dp))
        Text(
            appLabel,
            fontSize = textSize,
            color = AppColors.TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (includeDate) {
            Text(
                " · ${MediaUtils.formatDateTime(recording.createdAtMillis)}",
                fontSize = textSize,
                color = AppColors.TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )
        }
    }
}

@Composable
private fun RecordingDateLine(
    recording: RecordingEntity,
    modifier: Modifier = Modifier,
    textSize: androidx.compose.ui.unit.TextUnit = 13.sp
) {
    Text(
        MediaUtils.formatDateTime(recording.createdAtMillis),
        modifier = modifier,
        fontSize = textSize,
        color = AppColors.TextMuted,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}

/* ----------------------------- Grouping & summary ----------------------------- */

private data class RecordingDayGroup(
    val dayKey: Long,
    val heading: String,
    val subheading: String,
    val items: List<RecordingEntity>
)

/** Subtitle under "Recordings": library totals unless search/tab/filter narrows the list. */
private fun recordingsHeaderSummary(state: GalleryUiState): String {
    val narrowed = state.query.isNotBlank() ||
        state.filter != GalleryFilter.ALL ||
        state.tab != GalleryTab.ALL
    return if (narrowed) {
        recordingsSummary(state.recordings)
    } else {
        recordingsSummaryFromCounts(state.allCount, state.videoCount, state.audioCount)
    }
}

private fun recordingsSummaryFromCounts(total: Int, videos: Int, audios: Int): String {
    if (total == 0) return ""
    val totalLabel = if (total == 1) "recording" else "recordings"
    val videoLabel = if (videos == 1) "video" else "videos"
    val audioLabel = if (audios == 1) "audio" else "audio"
    return "$total $totalLabel • $videos $videoLabel • $audios $audioLabel"
}

private fun recordingsSummary(recordings: List<RecordingEntity>): String {
    if (recordings.isEmpty()) return ""
    val videos = recordings.count { it.videoAvailable }
    val audios = recordings.count { !it.videoAvailable }
    return recordingsSummaryFromCounts(recordings.size, videos, audios)
}

private fun groupRecordingsByDay(recordings: List<RecordingEntity>): List<RecordingDayGroup> {
    if (recordings.isEmpty()) return emptyList()
    val todayKey = dayKeyMillis(System.currentTimeMillis())
    val yesterdayKey = dayKeyMillis(
        Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }.timeInMillis
    )
    val dateFmt = SimpleDateFormat("MMM d, yyyy", Locale.getDefault())

    return recordings
        .groupBy { dayKeyMillis(it.createdAtMillis) }
        .toSortedMap(compareByDescending { it })
        .map { (key, items) ->
            val sortedItems = items.sortedByDescending { it.createdAtMillis }
            val sampleDate = sortedItems.first().createdAtMillis
            val heading = when (key) {
                todayKey -> "Today"
                yesterdayKey -> "Yesterday"
                else -> SimpleDateFormat("EEEE", Locale.getDefault()).format(Date(sampleDate))
            }
            val subheading = dateFmt.format(Date(sampleDate))
            RecordingDayGroup(key, heading, subheading, sortedItems)
        }
}

private fun dayKeyMillis(millis: Long): Long =
    Calendar.getInstance().apply {
        timeInMillis = millis
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis

/* ----------------------------- Sharing ----------------------------- */

private fun shareOne(context: Context, recording: RecordingEntity) =
    shareMany(context, listOf(recording))

private fun shareMany(context: Context, recordings: List<RecordingEntity>) =
    shareRecordings(context, recordings)
