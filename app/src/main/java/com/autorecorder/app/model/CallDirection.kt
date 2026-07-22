package com.autorecorder.app.model

/**
 * Direction of a call for the recording history, shown with an icon in the
 * gallery. Only reliably known for native phone calls (resolved from the call
 * log); VoIP calls default to [UNKNOWN] because third-party apps don't expose it.
 */
enum class CallDirection {
    INCOMING,
    OUTGOING,
    MISSED,
    UNKNOWN;

    companion object {
        fun fromName(name: String?): CallDirection =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: UNKNOWN
    }
}
