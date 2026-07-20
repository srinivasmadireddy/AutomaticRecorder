package com.autorecorder.app.database

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [RecordingEntity::class, RecentActivityEntity::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun recordingDao(): RecordingDao
    abstract fun recentActivityDao(): RecentActivityDao

    companion object {
        const val NAME = "auto_recorder.db"
    }
}
