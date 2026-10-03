package com.autorecorder.app.ui.gallery

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.autorecorder.app.database.RecordingEntity
import com.autorecorder.app.model.GallerySortOrder
import com.autorecorder.app.model.GalleryViewMode
import com.autorecorder.app.repository.RecordingRepository
import com.autorecorder.app.repository.SettingsRepository
import com.autorecorder.app.util.MediaUtils
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar
import javax.inject.Inject

/** The three top-level tabs of the recording history. */
enum class GalleryTab(val label: String) {
    ALL("All"),
    VIDEO("Video"),
    AUDIO("Audio")
}

/** Quick "smart" filters applied on top of the current tab. */
enum class GalleryFilter(val label: String) {
    ALL("All"),
    TODAY("Today"),
    THIS_WEEK("This week"),
    FAVORITES("Favorites")
}

/** Best display label for a row: contact/display name, falling back to the file title. */
val RecordingEntity.displayLabel: String
    get() = displayName.ifBlank { title }

/**
 * Immutable UI state for the gallery. View mode and sort come from persisted
 * settings; query, tab, filter and selection are transient (in-memory) state.
 */
data class GalleryUiState(
    val isLoading: Boolean = true,
    val recordings: List<RecordingEntity> = emptyList(),
    val query: String = "",
    val tab: GalleryTab = GalleryTab.ALL,
    val filter: GalleryFilter = GalleryFilter.ALL,
    val sortOrder: GallerySortOrder = GallerySortOrder.NEWEST,
    val viewMode: GalleryViewMode = GalleryViewMode.GRID,
    val selectedIds: Set<Long> = emptySet(),
    val allCount: Int = 0,
    val videoCount: Int = 0,
    val audioCount: Int = 0
) {
    val inSelectionMode: Boolean get() = selectedIds.isNotEmpty()
    val isEmpty: Boolean get() = !isLoading && recordings.isEmpty()
}

/** Transient (non-persisted) filters combined into one flow to stay under combine's arity. */
private data class Transient(
    val query: String,
    val selectedIds: Set<Long>,
    val tab: GalleryTab,
    val filter: GalleryFilter
)

@HiltViewModel
class GalleryViewModel @Inject constructor(
    @ApplicationContext context: Context,
    private val repository: RecordingRepository,
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    private val _playbackState = MutableStateFlow(GalleryInlinePlaybackState())
    val playbackState: StateFlow<GalleryInlinePlaybackState> = _playbackState.asStateFlow()

    private val inlineAudio = GalleryInlineAudioController(context, viewModelScope) { updated ->
        _playbackState.value = updated
    }

    private val query = MutableStateFlow("")
    private val selectedIds = MutableStateFlow<Set<Long>>(emptySet())
    private val tab = MutableStateFlow(GalleryTab.ALL)
    private val filter = MutableStateFlow(GalleryFilter.ALL)

    private val transient = combine(query, selectedIds, tab, filter) { q, sel, t, f ->
        Transient(q, sel, t, f)
    }

    val uiState: StateFlow<GalleryUiState> = combine(
        repository.observeRecordings(),
        transient,
        settingsRepository.settings
    ) { all, tr, settings ->
        val searched = applySearch(all, tr.query)
        val smartFiltered = applyFilter(searched, tr.filter)
        val tabFiltered = applyTab(smartFiltered, tr.tab)
        val sorted = sort(tabFiltered, settings.gallerySortOrder)
        GalleryUiState(
            isLoading = false,
            recordings = sorted,
            query = tr.query,
            tab = tr.tab,
            filter = tr.filter,
            sortOrder = settings.gallerySortOrder,
            viewMode = settings.galleryViewMode,
            selectedIds = tr.selectedIds,
            allCount = all.size,
            videoCount = all.count { it.videoAvailable },
            audioCount = all.count { !it.videoAvailable }
        )
    }
        // Run the CPU-heavy search/filter/tab/sort off the main thread. Only
        // this list processing moves to Default; Room still runs its query on
        // its own executor, and stateIn still collects (and emits to Compose)
        // on the main thread.
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), GalleryUiState())

    private fun applySearch(list: List<RecordingEntity>, q: String): List<RecordingEntity> {
        if (q.isBlank()) return list
        return list.filter { rec ->
            rec.displayLabel.contains(q, ignoreCase = true) ||
                rec.title.contains(q, ignoreCase = true) ||
                rec.sourceName.contains(q, ignoreCase = true) ||
                (rec.contactName?.contains(q, ignoreCase = true) == true) ||
                (rec.phoneNumber?.contains(q, ignoreCase = true) == true) ||
                MediaUtils.formatDateTime(rec.createdAtMillis).contains(q, ignoreCase = true)
        }
    }

    private fun applyFilter(list: List<RecordingEntity>, f: GalleryFilter): List<RecordingEntity> =
        when (f) {
            GalleryFilter.ALL -> list
            GalleryFilter.FAVORITES -> list.filter { it.favorite }
            GalleryFilter.TODAY -> list.filter { it.createdAtMillis >= startOfToday() }
            GalleryFilter.THIS_WEEK -> list.filter { it.createdAtMillis >= sevenDaysAgo() }
        }

    private fun applyTab(list: List<RecordingEntity>, t: GalleryTab): List<RecordingEntity> =
        when (t) {
            GalleryTab.ALL -> list
            GalleryTab.VIDEO -> list.filter { it.videoAvailable }
            GalleryTab.AUDIO -> list.filter { !it.videoAvailable }
        }

    private fun startOfToday(): Long = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    private fun sevenDaysAgo(): Long = System.currentTimeMillis() - 7L * 24 * 60 * 60 * 1000

    private fun sort(list: List<RecordingEntity>, order: GallerySortOrder): List<RecordingEntity> =
        when (order) {
            GallerySortOrder.NEWEST -> list.sortedByDescending { it.createdAtMillis }
            GallerySortOrder.OLDEST -> list.sortedBy { it.createdAtMillis }
            GallerySortOrder.NAME_AZ -> list.sortedBy { it.displayLabel.lowercase() }
            GallerySortOrder.NAME_ZA -> list.sortedByDescending { it.displayLabel.lowercase() }
            GallerySortOrder.LARGEST -> list.sortedByDescending { it.sizeBytes }
            GallerySortOrder.SMALLEST -> list.sortedBy { it.sizeBytes }
            GallerySortOrder.LONGEST -> list.sortedByDescending { it.durationMillis }
            GallerySortOrder.SHORTEST -> list.sortedBy { it.durationMillis }
        }

    fun setQuery(value: String) { query.value = value }
    fun setTab(value: GalleryTab) { tab.value = value }

    /** Toggle a smart filter chip; tapping the active one clears it back to ALL. */
    fun setFilter(value: GalleryFilter) {
        filter.value = if (filter.value == value) GalleryFilter.ALL else value
    }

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

    fun toggleFavorite(recording: RecordingEntity) {
        viewModelScope.launch { repository.setFavorite(recording, !recording.favorite) }
    }

    fun rename(recording: RecordingEntity, newName: String) {
        val trimmed = newName.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch { repository.rename(recording, trimmed) }
    }

    fun deleteSelected() {
        val ids = selectedIds.value
        viewModelScope.launch {
            uiState.value.recordings.filter { it.id in ids }.forEach {
                inlineAudio.stopIfActive(it.id)
                repository.delete(it)
            }
            clearSelection()
        }
    }

    fun delete(recording: RecordingEntity) {
        inlineAudio.stopIfActive(recording.id)
        viewModelScope.launch { repository.delete(recording) }
    }

    fun toggleInlineAudioPlayPause(recording: RecordingEntity) {
        inlineAudio.togglePlayPause(recording)
    }

    fun seekInlineAudio(recording: RecordingEntity, fraction: Float) {
        inlineAudio.seekTo(recording, fraction)
    }

    override fun onCleared() {
        inlineAudio.release()
        super.onCleared()
    }
}
