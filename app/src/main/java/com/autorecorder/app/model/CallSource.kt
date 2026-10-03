package com.autorecorder.app.model

/**
 * The apps/sources whose calls the app can attempt to detect.
 *
 * [packageNames] lists the known Android package ids for each source so the
 * notification listener and accessibility service can map an event back to a
 * source. PHONE is handled separately via the telephony callback, and MANUAL
 * represents a recording the user started by hand.
 */
enum class CallSource(
    val displayName: String,
    val packageNames: List<String>
) {
    PHONE("Phone Call", emptyList()),
    WHATSAPP("WhatsApp", listOf("com.whatsapp")),
    WHATSAPP_BUSINESS("WhatsApp Business", listOf("com.whatsapp.w4b")),
    INSTAGRAM("Instagram", listOf("com.instagram.android")),
    MESSENGER("Messenger", listOf("com.facebook.orca", "com.facebook.mlite")),
    TELEGRAM("Telegram", listOf("org.telegram.messenger", "org.telegram.plus")),
    GOOGLE_MEET("Google Meet", listOf("com.google.android.apps.meetings", "com.google.android.apps.tachyon")),
    ZOOM("Zoom", listOf("us.zoom.videomeetings")),
    TEAMS("Microsoft Teams", listOf("com.microsoft.teams")),
    SIGNAL("Signal", listOf("org.thoughtcrime.securesms")),
    SKYPE("Skype", listOf("com.skype.raider")),
    MANUAL("Manual", emptyList());

    companion object {
        /** Resolve a source from a notifying/foreground package name, if known. */
        fun fromPackage(pkg: String?): CallSource? {
            if (pkg.isNullOrBlank()) return null
            return entries.firstOrNull { source -> source.packageNames.contains(pkg) }
        }

        /** Sources that can be toggled individually in Settings (excludes MANUAL). */
        val toggleable: List<CallSource> = entries.filter { it != CallSource.MANUAL }

        /** Common chat / VoIP apps (quick-select in Settings). Includes phone for mixed use. */
        val messagingPreset: Set<CallSource> = setOf(
            PHONE,
            WHATSAPP,
            WHATSAPP_BUSINESS,
            TELEGRAM,
            MESSENGER,
            SIGNAL,
            INSTAGRAM,
            SKYPE
        )
    }
}

/** VoIP / messenger calls (not cellular dialer, not manual capture). */
val CallSource.isVoipApp: Boolean
    get() = this != CallSource.PHONE && this != CallSource.MANUAL
