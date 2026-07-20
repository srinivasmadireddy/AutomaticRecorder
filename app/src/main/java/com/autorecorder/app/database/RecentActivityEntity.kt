package com.autorecorder.app.database

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * An audit row for the dashboard "recent activity" list and the debug log
 * screen: detections, recording start/stop, errors, service lifecycle.
 */
@Entity(tableName = "recent_activity")
data class RecentActivityEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timeMillis: Long,
    val type: String,
    val message: String
)
