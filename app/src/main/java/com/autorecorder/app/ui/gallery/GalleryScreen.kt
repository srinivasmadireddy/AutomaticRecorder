package com.autorecorder.app.ui.gallery

import android.content.Context
import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.filled.CallMade
import androidx.compose.material.icons.filled.CallMissed
import androidx.compose.material.icons.filled.CallReceived
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GalleryScreen(
    onOpenPlayer: (Long) -> Unit,
    viewModel: GalleryViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var searchOpen by remember { mutableStateOf(false) }
    var sortMenuOpen by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<RecordingEntity?>(null) }
    var detailsTarget by remember { mutableStateOf<RecordingEntity?>(null) }

    val gridState = rememberLazyGridState()
    val listState = rememberLazyListState()

    Scaffold(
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
        Column(Modifier.fillMaxSize().padding(padding)) {

            // --- Tabs: All / Video / Audio (hidden during selection) ---
            if (!state.inSelectionMode) {
                TabRow(selectedTabIndex = state.tab.ordinal) {
                    GalleryTab.entries.forEach { t ->
                        val count = when (t) {
                            GalleryTab.ALL -> state.allCount
                            GalleryTab.VIDEO -> state.videoCount
                            GalleryTab.AUDIO -> state.audioCount
                        }
                        Tab(
                            selected = state.tab == t,
                            onClick = { viewModel.setTab(t) },
                            text = { Text("${t.label} ($count)") }
                        )
                    }
                }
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
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }

            // --- Smart filter chips ---
            if (!state.inSelectionMode) {
                FilterChipsRow(
                    active = state.filter,
                    onPick = viewModel::setFilter
                )
            }

            when {
                state.isLoading -> ShimmerGrid()
                state.isEmpty -> EmptyState(tab = state.tab, filter = state.filter, searching = state.query.isNotBlank())
                else -> Crossfade(targetState = state.viewMode, animationSpec = tween(250), label = "viewMode") { mode ->
                    when (mode) {
                        GalleryViewMode.GRID -> RecordingsGrid(
                            state = state,
                            gridState = gridState,
                            onOpen = onOpenPlayer,
                            onToggleSelect = viewModel::toggleSelection,
                            onToggleFavorite = viewModel::toggleFavorite,
                            onShare = { shareOne(context, it) },
                            onDelete = viewModel::delete,
                            onRename = { renameTarget = it },
                            onDetails = { detailsTarget = it }
                        )
                        GalleryViewMode.LIST -> RecordingsList(
                            state = state,
                            listState = listState,
                            onOpen = onOpenPlayer,
                            onToggleSelect = viewModel::toggleSelection,
                            onToggleFavorite = viewModel::toggleFavorite,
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

@OptIn(ExperimentalMaterial3Api::class)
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
    TopAppBar(
        title = { Text("Recordings") },
        actions = {
            IconButton(onClick = onToggleSearch) {
                Icon(Icons.Filled.Search, contentDescription = "Search")
            }
            Box {
                IconButton(onClick = onOpenSort) {
                    Icon(Icons.Filled.Sort, contentDescription = "Sort")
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
                    contentDescription = "Toggle grid or list"
                )
            }
        }
    )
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

/* ----------------------------- Filter chips ----------------------------- */

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FilterChipsRow(active: GalleryFilter, onPick: (GalleryFilter) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // "All" is implicit (no active filter); show the three quick filters.
        listOf(GalleryFilter.TODAY, GalleryFilter.THIS_WEEK, GalleryFilter.FAVORITES).forEach { f ->
            FilterChip(
                selected = active == f,
                onClick = { onPick(f) },
                label = { Text(f.label) },
                leadingIcon = if (f == GalleryFilter.FAVORITES) {
                    { Icon(Icons.Filled.Star, contentDescription = null, modifier = Modifier.size(18.dp)) }
                } else null
            )
        }
    }
}

/* ----------------------------- Grid ----------------------------- */

@Composable
private fun RecordingsGrid(
    state: GalleryUiState,
    gridState: androidx.compose.foundation.lazy.grid.LazyGridState,
    onOpen: (Long) -> Unit,
    onToggleSelect: (Long) -> Unit,
    onToggleFavorite: (RecordingEntity) -> Unit,
    onShare: (RecordingEntity) -> Unit,
    onDelete: (RecordingEntity) -> Unit,
    onRename: (RecordingEntity) -> Unit,
    onDetails: (RecordingEntity) -> Unit
) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 180.dp),
        state = gridState,
        contentPadding = PaddingValues(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        items(state.recordings, key = { it.id }) { rec ->
            GridCard(
                recording = rec,
                selected = rec.id in state.selectedIds,
                selectionMode = state.inSelectionMode,
                onClick = { if (state.inSelectionMode) onToggleSelect(rec.id) else onOpen(rec.id) },
                onLongClick = { onToggleSelect(rec.id) },
                onToggleFavorite = { onToggleFavorite(rec) },
                onShare = { onShare(rec) },
                onDelete = { onDelete(rec) },
                onRename = { onRename(rec) },
                onDetails = { onDetails(rec) }
            )
        }
    }
}

@Composable
private fun GridCard(
    recording: RecordingEntity,
    selected: Boolean,
    selectionMode: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit,
    onRename: () -> Unit,
    onDetails: () -> Unit
) {
    var menuOpen by remember { mutableStateOf(false) }
    Card(
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        colors = if (selected) CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
        else CardDefaults.cardColors(),
        modifier = Modifier
            .fillMaxWidth()
            .clickableWithLongPress(onClick, onLongClick)
    ) {
        Column {
            Box(
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp))
            ) {
                MediaPreview(recording, Modifier.fillMaxSize())
                TypeChip(
                    recording = recording,
                    modifier = Modifier.align(Alignment.TopStart).padding(6.dp)
                )
                DurationBadge(
                    text = MediaUtils.formatDuration(recording.durationMillis),
                    modifier = Modifier.align(Alignment.BottomEnd).padding(6.dp)
                )
                if (!selectionMode) {
                    FavoriteToggle(
                        favorite = recording.favorite,
                        onToggle = onToggleFavorite,
                        modifier = Modifier.align(Alignment.TopEnd)
                    )
                }
                if (selected) {
                    Box(Modifier.fillMaxSize().background(Color(0x5522AA55)))
                    Icon(
                        Icons.Filled.CheckCircle, contentDescription = null, tint = Color.White,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
            }
            Row(
                Modifier.fillMaxWidth().padding(start = 8.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ContactAvatar(recording, size = 36.dp)
                Column(Modifier.weight(1f).padding(start = 8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        DirectionIcon(recording)
                        Text(
                            recording.displayLabel,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            style = MaterialTheme.typography.titleSmall
                        )
                    }
                    Text(
                        recording.sourceName,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1
                    )
                    Text(
                        MediaUtils.formatDateTime(recording.createdAtMillis),
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
                if (!selectionMode) {
                    Box {
                        IconButton(onClick = { menuOpen = true }) {
                            Icon(Icons.Filled.MoreVert, contentDescription = "More")
                        }
                        ItemMenu(menuOpen, { menuOpen = false }, onClick, onRename, onShare, onDelete, onDetails)
                    }
                }
            }
        }
    }
}

/* ----------------------------- List ----------------------------- */

@Composable
private fun RecordingsList(
    state: GalleryUiState,
    listState: androidx.compose.foundation.lazy.LazyListState,
    onOpen: (Long) -> Unit,
    onToggleSelect: (Long) -> Unit,
    onToggleFavorite: (RecordingEntity) -> Unit,
    onShare: (RecordingEntity) -> Unit,
    onDelete: (RecordingEntity) -> Unit,
    onRename: (RecordingEntity) -> Unit,
    onDetails: (RecordingEntity) -> Unit
) {
    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        items(state.recordings, key = { it.id }) { rec ->
            ListRow(
                recording = rec,
                selected = rec.id in state.selectedIds,
                selectionMode = state.inSelectionMode,
                onClick = { if (state.inSelectionMode) onToggleSelect(rec.id) else onOpen(rec.id) },
                onLongClick = { onToggleSelect(rec.id) },
                onToggleFavorite = { onToggleFavorite(rec) },
                onShare = { onShare(rec) },
                onDelete = { onDelete(rec) },
                onRename = { onRename(rec) },
                onDetails = { onDetails(rec) }
            )
        }
    }
}

@Composable
private fun ListRow(
    recording: RecordingEntity,
    selected: Boolean,
    selectionMode: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit,
    onRename: () -> Unit,
    onDetails: () -> Unit
) {
    var menuOpen by remember { mutableStateOf(false) }
    Card(
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        colors = if (selected) CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
        else CardDefaults.cardColors(),
        modifier = Modifier.fillMaxWidth().clickableWithLongPress(onClick, onLongClick)
    ) {
        Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
            if (selected) {
                Icon(
                    Icons.Filled.CheckCircle, contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(end = 8.dp)
                )
            }
            ContactAvatar(recording, size = 48.dp)
            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    DirectionIcon(recording)
                    Text(recording.displayLabel, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(recording.sourceName, fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(6.dp))
                    TypeChip(recording, inline = true)
                }
                Text(
                    "${MediaUtils.formatDateTime(recording.createdAtMillis)} · ${MediaUtils.formatDuration(recording.durationMillis)} · ${MediaUtils.formatSize(recording.sizeBytes)}",
                    fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1
                )
            }
            if (!selectionMode) {
                FavoriteToggle(favorite = recording.favorite, onToggle = onToggleFavorite)
                Box {
                    IconButton(onClick = { menuOpen = true }) {
                        Icon(Icons.Filled.MoreVert, contentDescription = "More")
                    }
                    ItemMenu(menuOpen, { menuOpen = false }, onClick, onRename, onShare, onDelete, onDetails)
                }
            }
        }
    }
}

/* ----------------------------- Shared pieces ----------------------------- */

/** Video → thumbnail; audio → mic/waveform tile. */
@Composable
private fun MediaPreview(recording: RecordingEntity, modifier: Modifier) {
    if (recording.videoAvailable && recording.thumbnailPath != null) {
        AsyncImage(
            model = File(recording.thumbnailPath),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = modifier.background(Color(0xFF1C1C1C))
        )
    } else if (recording.videoAvailable) {
        Box(modifier.background(Color(0xFF1C1C1C)), contentAlignment = Alignment.Center) {
            Icon(Icons.Filled.Videocam, contentDescription = null, tint = Color.White)
        }
    } else {
        // Audio-only recording — show a mic + waveform tile.
        Box(
            modifier.background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    Icons.Filled.Mic, contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(28.dp)
                )
                Icon(
                    Icons.Filled.GraphicEq, contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f),
                    modifier = Modifier.size(40.dp)
                )
            }
        }
    }
}

/** Circular contact avatar: photo if available, else colored initials. */
@Composable
private fun ContactAvatar(recording: RecordingEntity, size: androidx.compose.ui.unit.Dp) {
    val photo = recording.contactPhotoUri
    if (photo != null) {
        AsyncImage(
            model = photo,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.size(size).clip(CircleShape).background(Color(0xFFBBBBBB))
        )
    } else {
        val label = recording.displayLabel
        Box(
            Modifier.size(size).clip(CircleShape).background(avatarColor(label)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                initialsOf(label),
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = (size.value / 2.4f).sp
            )
        }
    }
}

/** Small "Video"/"Audio" type chip. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TypeChip(recording: RecordingEntity, modifier: Modifier = Modifier, inline: Boolean = false) {
    val isVideo = recording.videoAvailable
    val label = if (isVideo) "Video" else "Audio"
    val icon = if (isVideo) Icons.Filled.Videocam else Icons.Filled.Mic
    if (inline) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.secondary)
            Spacer(Modifier.width(2.dp))
            Text(label, fontSize = 11.sp, color = MaterialTheme.colorScheme.secondary)
        }
    } else {
        Box(
            modifier
                .clip(RoundedCornerShape(6.dp))
                .background(Color(0xB3000000))
                .padding(horizontal = 6.dp, vertical = 2.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(12.dp), tint = Color.White)
                Spacer(Modifier.width(3.dp))
                Text(label, color = Color.White, fontSize = 11.sp)
            }
        }
    }
}

/** Call-direction arrow, shown only when known. */
@Composable
private fun DirectionIcon(recording: RecordingEntity) {
    val dir = CallDirection.fromName(recording.callDirection)
    if (dir == CallDirection.UNKNOWN) return
    val (icon, tint) = when (dir) {
        CallDirection.INCOMING -> Icons.Filled.CallReceived to Color(0xFF2E7D32)
        CallDirection.OUTGOING -> Icons.Filled.CallMade to Color(0xFF1565C0)
        CallDirection.MISSED -> Icons.Filled.CallMissed to Color(0xFFC62828)
        CallDirection.UNKNOWN -> return
    }
    Icon(icon, contentDescription = dir.name, tint = tint, modifier = Modifier.size(15.dp).padding(end = 2.dp))
}

@Composable
private fun FavoriteToggle(favorite: Boolean, onToggle: () -> Unit, modifier: Modifier = Modifier) {
    IconButton(onClick = onToggle, modifier = modifier) {
        Icon(
            if (favorite) Icons.Filled.Star else Icons.Filled.StarBorder,
            contentDescription = if (favorite) "Unfavorite" else "Favorite",
            tint = if (favorite) Color(0xFFFFC107) else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun DurationBadge(text: String, modifier: Modifier = Modifier) {
    Box(
        modifier
            .clip(RoundedCornerShape(4.dp))
            .background(Color(0xB3000000))
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Text(text, color = Color.White, fontSize = 12.sp)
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
        DropdownMenuItem(text = { Text("Play") }, leadingIcon = { Icon(Icons.Filled.PlayArrow, null) },
            onClick = { onDismiss(); onPlay() })
        DropdownMenuItem(text = { Text("Rename") },
            onClick = { onDismiss(); onRename() })
        DropdownMenuItem(text = { Text("Share") }, leadingIcon = { Icon(Icons.Filled.Share, null) },
            onClick = { onDismiss(); onShare() })
        DropdownMenuItem(text = { Text("Details") }, leadingIcon = { Icon(Icons.Filled.Info, null) },
            onClick = { onDismiss(); onDetails() })
        DropdownMenuItem(text = { Text("Delete") }, leadingIcon = { Icon(Icons.Filled.Delete, null) },
            onClick = { onDismiss(); onDelete() })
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
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(72.dp))
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 12.dp))
            Text(
                subtitle, style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}

@Composable
private fun ShimmerGrid() {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 180.dp),
        contentPadding = PaddingValues(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        items(8) {
            Card(elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)) {
                Column {
                    Box(Modifier.fillMaxWidth().aspectRatio(16f / 9f).shimmer())
                    Column(
                        Modifier.padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(Modifier.fillMaxWidth(0.7f).height(14.dp).clip(RoundedCornerShape(4.dp)).shimmer())
                        Box(Modifier.fillMaxWidth(0.4f).height(12.dp).clip(RoundedCornerShape(4.dp)).shimmer())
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
                if (dir != CallDirection.UNKNOWN) DetailRow("Direction", dir.name.lowercase().replaceFirstChar { it.uppercase() })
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

/* ----------------------------- Avatar helpers ----------------------------- */

private fun initialsOf(name: String): String {
    val parts = name.trim().split(" ", "·", "-").map { it.trim() }.filter { it.isNotBlank() }
    return when {
        parts.isEmpty() -> "?"
        parts.size == 1 -> parts[0].take(if (parts[0].firstOrNull()?.isDigit() == true) 1 else 2).uppercase()
        else -> (parts[0].take(1) + parts.last().take(1)).uppercase()
    }
}

private val AVATAR_COLORS = listOf(
    Color(0xFF5C6BC0), Color(0xFF26A69A), Color(0xFFEF5350), Color(0xFFAB47BC),
    Color(0xFF42A5F5), Color(0xFF66BB6A), Color(0xFFFFA726), Color(0xFF8D6E63)
)

private fun avatarColor(key: String): Color {
    if (key.isBlank()) return AVATAR_COLORS.first()
    val idx = (key.hashCode() and 0x7FFFFFFF) % AVATAR_COLORS.size
    return AVATAR_COLORS[idx]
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
        // Mixed video/audio selections use a generic media type so every target app is offered.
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
