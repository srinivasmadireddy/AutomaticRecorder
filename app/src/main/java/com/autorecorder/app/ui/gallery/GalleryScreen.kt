package com.autorecorder.app.ui.gallery

import android.content.Context
import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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

    // Scroll states are remembered separately so each view keeps its position
    // when the user toggles between grid and list.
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
                    placeholder = { Text("Search name, date or source") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }

            when {
                state.isLoading -> ShimmerGrid()
                state.isEmpty -> EmptyState()
                else -> Crossfade(targetState = state.viewMode, animationSpec = tween(250), label = "viewMode") { mode ->
                    when (mode) {
                        GalleryViewMode.GRID -> RecordingsGrid(
                            state = state,
                            gridState = gridState,
                            onOpen = onOpenPlayer,
                            onToggleSelect = viewModel::toggleSelection,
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
            current = target.title,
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

/* ----------------------------- Grid ----------------------------- */

@Composable
private fun RecordingsGrid(
    state: GalleryUiState,
    gridState: androidx.compose.foundation.lazy.grid.LazyGridState,
    onOpen: (Long) -> Unit,
    onToggleSelect: (Long) -> Unit,
    onShare: (RecordingEntity) -> Unit,
    onDelete: (RecordingEntity) -> Unit,
    onRename: (RecordingEntity) -> Unit,
    onDetails: (RecordingEntity) -> Unit
) {
    // Adaptive columns: ~2 on phones, ~4 on tablet portrait, more on wider
    // screens/landscape/foldables — without hardcoding a column count.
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
                Thumbnail(recording, Modifier.fillMaxSize())
                DurationBadge(
                    text = MediaUtils.formatDuration(recording.durationMillis),
                    modifier = Modifier.align(Alignment.BottomEnd).padding(6.dp)
                )
                if (selected) {
                    Box(Modifier.fillMaxSize().background(Color(0x5522AA55)))
                    Icon(
                        Icons.Filled.CheckCircle, contentDescription = null, tint = Color.White,
                        modifier = Modifier.align(Alignment.TopStart).padding(6.dp)
                    )
                }
            }
            Row(
                Modifier.fillMaxWidth().padding(start = 8.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        recording.title,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        recording.sourceName,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1
                    )
                    Text(
                        MediaUtils.formatDateTime(recording.createdAtMillis),
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                    Text(
                        MediaUtils.formatSize(recording.sizeBytes),
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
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
        Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .width(120.dp)
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(8.dp))
            ) {
                Thumbnail(recording, Modifier.fillMaxSize())
                DurationBadge(
                    text = MediaUtils.formatDuration(recording.durationMillis),
                    modifier = Modifier.align(Alignment.BottomEnd).padding(4.dp)
                )
                if (selected) {
                    Box(Modifier.fillMaxSize().background(Color(0x5522AA55)))
                    Icon(
                        Icons.Filled.CheckCircle, contentDescription = null, tint = Color.White,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
            }
            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                Text(recording.title, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                Text(recording.sourceName, fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                Text(
                    MediaUtils.formatDateTime(recording.createdAtMillis),
                    fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    "${MediaUtils.formatDuration(recording.durationMillis)} · ${MediaUtils.formatSize(recording.sizeBytes)}",
                    fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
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

/* ----------------------------- Shared pieces ----------------------------- */

@Composable
private fun Thumbnail(recording: RecordingEntity, modifier: Modifier) {
    if (recording.thumbnailPath != null) {
        AsyncImage(
            model = File(recording.thumbnailPath),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = modifier.background(Color(0xFF1C1C1C))
        )
    } else {
        Box(modifier.background(Color(0xFF1C1C1C)), contentAlignment = Alignment.Center) {
            Icon(Icons.Filled.Videocam, contentDescription = null, tint = Color.White)
        }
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
private fun EmptyState() {
    Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                Icons.Filled.Videocam,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(72.dp)
            )
            Text(
                "No recordings found",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(top = 12.dp)
            )
            Text(
                "Recordings you make will appear here.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp)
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
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Details") },
        text = {
            Column {
                DetailRow("Name", recording.title)
                DetailRow("Source", recording.sourceName)
                DetailRow("Date", MediaUtils.formatDateTime(recording.createdAtMillis))
                DetailRow("Duration", MediaUtils.formatDuration(recording.durationMillis))
                DetailRow("Size", MediaUtils.formatSize(recording.sizeBytes))
                DetailRow("Resolution", recording.resolutionLabel)
                DetailRow("Audio", if (recording.hasAudio) "Microphone included" else "No audio")
                DetailRow("Path", recording.filePath)
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
        Text(label, fontSize = 13.sp, fontWeight = FontWeight.Medium, modifier = Modifier.width(90.dp))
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
        val intent = if (uris.size == 1) {
            Intent(Intent.ACTION_SEND).apply {
                type = "video/mp4"
                putExtra(Intent.EXTRA_STREAM, uris.first())
            }
        } else {
            Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                type = "video/mp4"
                putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
            }
        }.apply { addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION) }
        context.startActivity(Intent.createChooser(intent, "Share recording"))
    }
}
