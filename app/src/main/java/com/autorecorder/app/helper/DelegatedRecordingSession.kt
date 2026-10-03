package com.autorecorder.app.helper

import com.autorecorder.app.model.CallSource

/** In-memory session while the main app delegates VoIP capture to the Audio Helper. */
object DelegatedRecordingSession {
    @Volatile var active: Boolean = false
    @Volatile var sessionId: String? = null
    @Volatile var source: CallSource? = null
    @Volatile var callerName: String? = null
    @Volatile var phoneNumber: String? = null
    @Volatile var startedAtMillis: Long = 0L
    /** Main-app screen capture while helper records VoIP audio (muxed on import). */
    @Volatile var companionVideoPath: String? = null
    @Volatile var companionVideoDurationMs: Long = 0L

    fun begin(
        sessionId: String,
        source: CallSource,
        callerName: String?,
        phoneNumber: String?,
        startedAtMillis: Long
    ) {
        this.active = true
        this.sessionId = sessionId
        this.source = source
        this.callerName = callerName
        this.phoneNumber = phoneNumber
        this.startedAtMillis = startedAtMillis
        companionVideoPath = null
        companionVideoDurationMs = 0L
    }

    fun clear() {
        active = false
        sessionId = null
        source = null
        callerName = null
        phoneNumber = null
        startedAtMillis = 0L
        companionVideoPath = null
        companionVideoDurationMs = 0L
    }
}
