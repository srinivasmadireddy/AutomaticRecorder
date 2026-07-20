package com.autorecorder.app.model

/** High-level state of the recording engine, surfaced to the UI via StateFlow. */
sealed interface RecordingState {
    data object Idle : RecordingState
    data class Recording(
        val source: CallSource,
        val startedAtMillis: Long,
        val outputPath: String
    ) : RecordingState
    data class Error(val message: String) : RecordingState
}
