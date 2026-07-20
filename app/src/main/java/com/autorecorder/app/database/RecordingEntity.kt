package com.autorecorder.app.database

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * A single saved recording. File bytes live on disk; this row is the metadata
 * index the gallery reads from.
 */
@Entity(tableName = "recordings")
data class RecordingEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val filePath: String,
    val thumbnailPath: String?,
    val createdAtMillis: Long,
    val durationMillis: Long,
    val sizeBytes: Long,
    val sourceName: String,
    val resolutionLabel: String,
    val hasAudio: Boolean
)
