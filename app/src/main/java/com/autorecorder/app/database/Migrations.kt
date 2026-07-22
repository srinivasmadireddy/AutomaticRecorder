package com.autorecorder.app.database

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Schema v1 -> v2: add the contact/metadata columns the redesigned gallery reads,
 * without destroying existing recordings.
 *
 * Every new column is added with a default so existing rows stay valid, then the
 * backfill maps old data onto the new fields (displayName = title, audioAvailable
 * = hasAudio). Indexes are created with the exact names Room expects
 * (index_<table>_<column>) so Room's schema validation passes on open.
 */
val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        // New metadata columns (all with safe defaults for existing rows).
        db.execSQL("ALTER TABLE recordings ADD COLUMN displayName TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE recordings ADD COLUMN contactName TEXT")
        db.execSQL("ALTER TABLE recordings ADD COLUMN phoneNumber TEXT")
        db.execSQL("ALTER TABLE recordings ADD COLUMN contactPhotoUri TEXT")
        db.execSQL("ALTER TABLE recordings ADD COLUMN recordingType TEXT NOT NULL DEFAULT 'VIDEO'")
        db.execSQL("ALTER TABLE recordings ADD COLUMN callDirection TEXT NOT NULL DEFAULT 'UNKNOWN'")
        db.execSQL("ALTER TABLE recordings ADD COLUMN favorite INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE recordings ADD COLUMN videoAvailable INTEGER NOT NULL DEFAULT 1")
        db.execSQL("ALTER TABLE recordings ADD COLUMN audioAvailable INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE recordings ADD COLUMN waveformPath TEXT")

        // Backfill: old rows are screen recordings; show the old title, and mark
        // audio availability from the legacy hasAudio flag.
        db.execSQL("UPDATE recordings SET displayName = title WHERE displayName = ''")
        db.execSQL("UPDATE recordings SET audioAvailable = hasAudio")

        // Indexes for fast tab/filter/sort over large libraries (10k+ rows).
        db.execSQL("CREATE INDEX IF NOT EXISTS index_recordings_createdAtMillis ON recordings(createdAtMillis)")
        db.execSQL("CREATE INDEX IF NOT EXISTS index_recordings_recordingType ON recordings(recordingType)")
        db.execSQL("CREATE INDEX IF NOT EXISTS index_recordings_favorite ON recordings(favorite)")
    }
}
