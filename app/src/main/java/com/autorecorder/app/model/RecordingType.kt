package com.autorecorder.app.model

/**
 * What kind of media a recording row holds. Stored as a String in Room so the
 * schema stays stable if the enum grows.
 *
 *  - [VIDEO]  : a screen-capture recording (has picture + optional mic audio).
 *  - [AUDIO]  : a mic-only recording, used as the automatic fallback when screen
 *               capture is unavailable (projection revoked, screen locked, etc.)
 *               so a call is never lost entirely.
 *  - [MANUAL] : a recording the user started by hand ("quick record").
 */
enum class RecordingType {
    VIDEO,
    AUDIO,
    MANUAL;

    companion object {
        /** Parse a stored name back to the enum, defaulting to [VIDEO] for old rows. */
        fun fromName(name: String?): RecordingType =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: VIDEO
    }
}
