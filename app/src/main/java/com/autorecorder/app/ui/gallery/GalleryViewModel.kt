package com.autorecorder.app.ui.gallery

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.autorecorder.app.database.RecordingEntity
import com.autorecorder.app.model.GallerySortOrder
import com.autorecorder.app.model.GalleryViewMode
import com.autorecorder.app.repository.RecordingRepository
import com.autorecorder.app.repository.SettingsRepository
import com.autorecorder.app.util.MediaUtils
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Immutable UI state for the gallery. View mode and sort come from persisted
 * settings; query and selection are transient (in-memory) session state.
 */
data class GalleryUiState(
    val isLoading: Boolean = true,
    val recordings: List<RecordingEntity> = emptyList(),
    val query: String = "",
    val sortOrder: GallerySortOrder = GallerySortOrder.NEWEST,
    val viewMode: GalleryViewMode = GalleryViewMode.GRID,
    val selectedIds: Set<Long> = emptySet()
) {
    val inSelectionMode: Boolean get() = selectedIds.isNotEmpty()
    val isEmpty: Boolean get() = !isLoading && recordings.isEmpty()
}

@HiltViewModel
class GalleryViewModel @Inject constructor(
    private val repository: RecordingRepository,
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    private val query = MutableStateFlow("")
    private val selectedIds = MutableStateFlow<Set<Long>>(emptySet())

    val uiState: StateFlow<GalleryUiState> = combine(
        repository.observeRecordings(),
        query,
        selectedIds,
        settingsRepository.settings
    ) { recordings, q, selected, settings ->
        val filtered = if (q.isBlank()) recordings else recordings.filter { rec ->
            rec.title.contains(q, ignoreCase = true) ||
                rec.sourceName.contains(q, ignoreCase = true) ||
                MediaUtils.formatDateTime(rec.createdAtMillis).contains(q, ignoreCase = true)
        }
        val sorted = sort(filtered, settings.gallerySortOrder)
        GalleryUiState(
            isLoading = false,
            recordings = sorted,
            query = q,
            sortOrder = settings.gallerySortOrder,
            viewMode = settings.galleryViewMode,
            selectedIds = selected
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), GalleryUiState())

    private fun sort(list: List<RecordingEntity>, order: GallerySortOrder): List<RecordingEntity> =
        when (order) {
            GallerySortOrder.NEWEST -> list.sortedByDescending { it.createdAtMillis }
            GallerySortOrder.OLDEST -> list.sortedBy { it.createdAtMillis }
            GallerySortOrder.NAME_AZ -> list.sortedBy { it.title.lowercase() }
            GallerySortOrder.NAME_ZA -> list.sortedByDescending { it.title.lowercase() }
            GallerySortOrder.LARGEST -> list.sortedByDescending { it.sizeBytes }
            GallerySortOrder.SMALLEST -> list.sortedBy { it.sizeBytes }
            GallerySortOrder.LONGEST -> list.sortedByDescending { it.durationMillis }
            GallerySortOrder.SHORTEST -> list.sortedBy { it.durationMillis }
        }

    fun setQuery(value: String) { query.value = value }

    fun setSort(order: GallerySortOrder) {
        viewModelScope.launch { settingsRepository.setGallerySortOrder(order) }
    }

    fun toggleViewMode() {
        viewModelScope.launch {
            settingsRepository.setGalleryViewMode(uiState.value.viewMode.toggled())
        }
    }

    fun toggleSelection(id: Long) {
        selectedIds.value = selectedIds.value.toMutableSet().apply {
            if (!add(id)) remove(id)
        }
    }

    fun selectAll() {
        selectedIds.value = uiState.value.recordings.map { it.id }.toSet()
    }

    fun clearSelection() { selectedIds.value = emptySet() }

    fun rename(recording: RecordingEntity, newTitle: String) {
        val trimmed = newTitle.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch { repository.rename(recording, trimmed) }
    }

    fun deleteSelected() {
        val ids = selectedIds.value
        viewModelScope.launch {
            uiState.value.recordings.filter { it.id in ids }.forEach { repository.delete(it) }
            clearSelection()
        }
    }

    fun delete(recording: RecordingEntity) {
        viewModelScope.launch { repository.delete(recording) }
    }
}
