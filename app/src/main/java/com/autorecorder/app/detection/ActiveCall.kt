package com.autorecorder.app.detection

import com.autorecorder.app.model.CallSource

/**
 * Tracks whether a monitored call is currently active, shared between the
 * detection layer (which sets/clears it) and RecordingService (which checks it
 * after a re-arm to decide whether the call is still live). Process-wide.
 */
object ActiveCall {
    @Volatile
    var source: CallSource? = null

    val isActive: Boolean get() = source != null
}
