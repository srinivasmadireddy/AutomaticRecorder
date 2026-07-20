package com.autorecorder.app.model

/** Gallery layout mode, persisted in settings so it's restored next launch. */
enum class GalleryViewMode {
    GRID, LIST;

    fun toggled(): GalleryViewMode = if (this == GRID) LIST else GRID

    companion object {
        fun fromName(name: String?): GalleryViewMode =
            entries.firstOrNull { it.name == name } ?: GRID
    }
}
