package com.autorecorder.app.ui.player

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.autorecorder.app.database.RecordingEntity
import com.autorecorder.app.repository.RecordingRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class PlayerViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: RecordingRepository
) : ViewModel() {

    private val recordingId: Long = savedStateHandle.get<Long>("recordingId") ?: -1L

    private val _recording = MutableStateFlow<RecordingEntity?>(null)
    val recording: StateFlow<RecordingEntity?> = _recording

    init {
        reload()
    }

    private fun reload() {
        viewModelScope.launch { _recording.value = repository.getById(recordingId) }
    }

    fun toggleFavorite() {
        val rec = _recording.value ?: return
        viewModelScope.launch {
            repository.setFavorite(rec, !rec.favorite)
            reload()
        }
    }

    fun rename(newName: String) {
        val trimmed = newName.trim()
        if (trimmed.isEmpty()) return
        val rec = _recording.value ?: return
        viewModelScope.launch {
            repository.rename(rec, trimmed)
            reload()
        }
    }

    fun delete(onDeleted: () -> Unit) {
        val rec = _recording.value ?: return
        viewModelScope.launch {
            repository.delete(rec)
            onDeleted()
        }
    }
}
