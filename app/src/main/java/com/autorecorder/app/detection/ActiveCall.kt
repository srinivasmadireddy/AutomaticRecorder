package com.autorecorder.app.detection

import com.autorecorder.app.model.CallDirection
import com.autorecorder.app.model.CallSource

/**
 * Process-wide snapshot of the call currently being handled, shared between the
 * detection layer (which sets/clears it) and RecordingService (which reads it
 * when finalizing a recording so the saved row carries contact metadata).
 *
 * Metadata (caller name, number, direction, photo) is populated best-effort:
 * from the notification title for VoIP calls, or from the call log for native
 * calls (resolved at call-end). [end] deliberately keeps the metadata around so
 * an asynchronous finalize can still read it after the call ends; [begin] resets
 * it for the next call.
 */
object ActiveCall {
    @Volatile
    var source: CallSource? = null

    @Volatile
    var callerName: String? = null

    @Volatile
    var phoneNumber: String? = null

    @Volatile
    var contactPhotoUri: String? = null

    @Volatile
    var direction: CallDirection = CallDirection.UNKNOWN

    /** Set when a VoIP app posts a call notification during this session. */
    @Volatile
    var voipSignalSeen: Boolean = false

    val isActive: Boolean get() = source != null

    /** Start tracking a new call, clearing any leftover metadata from the last one. */
    fun begin(source: CallSource, callerName: String? = null) {
        this.source = source
        this.callerName = callerName
        this.phoneNumber = null
        this.contactPhotoUri = null
        this.direction = CallDirection.UNKNOWN
        if (source != CallSource.PHONE && source != CallSource.MANUAL) {
            voipSignalSeen = true
        } else if (source == CallSource.PHONE) {
            voipSignalSeen = false
        }
    }

    /**
     * The call ended. Null out [source] (so isActive is false) but keep the
     * resolved metadata so a pending/async finalize can still label the file.
     */
    fun end() {
        source = null
    }

    /** Fully reset everything (used on disarm/teardown). */
    fun clear() {
        source = null
        callerName = null
        phoneNumber = null
        contactPhotoUri = null
        direction = CallDirection.UNKNOWN
        voipSignalSeen = false
    }
}
