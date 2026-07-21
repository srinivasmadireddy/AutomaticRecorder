package com.autorecorder.app.recorder

import com.autorecorder.app.model.CallSource

/**
 * Holds a recording that was requested while the capture session was NOT armed
 * (projection revoked, e.g. after the device was locked). Set when a call is
 * detected with no live projection; consumed by RecordingService right after the
 * user re-grants consent, so recording can begin with no further interaction.
 *
 * Process-wide singleton (not persisted): a re-arm is only meaningful within the
 * same call, which lives inside one process lifetime.
 */
object PendingRecording {

    data class Request(val source: CallSource, val timestampMillis: Long)

    @Volatile
    var request: Request? = null
        private set

    fun set(source: CallSource, timestampMillis: Long) {
        request = Request(source, timestampMillis)
    }

    fun clear() {
        request = null
    }
}
