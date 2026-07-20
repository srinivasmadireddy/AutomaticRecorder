package com.autorecorder.app.model

/** Sort options for the gallery, persisted so the last choice is remembered. */
enum class GallerySortOrder(val label: String) {
    NEWEST("Newest first"),
    OLDEST("Oldest first"),
    NAME_AZ("Name A–Z"),
    NAME_ZA("Name Z–A"),
    LARGEST("Largest size"),
    SMALLEST("Smallest size"),
    LONGEST("Longest duration"),
    SHORTEST("Shortest duration");

    companion object {
        fun fromName(name: String?): GallerySortOrder =
            entries.firstOrNull { it.name == name } ?: NEWEST
    }
}
