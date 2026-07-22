package com.autorecorder.app.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface RecordingDao {

    @Query("SELECT * FROM recordings ORDER BY createdAtMillis DESC")
    fun observeAll(): Flow<List<RecordingEntity>>

    /** Video tab: any recording that has a usable picture track. */
    @Query("SELECT * FROM recordings WHERE videoAvailable = 1 ORDER BY createdAtMillis DESC")
    fun observeVideo(): Flow<List<RecordingEntity>>

    /** Audio tab: mic-only recordings (the fallback history). */
    @Query("SELECT * FROM recordings WHERE videoAvailable = 0 ORDER BY createdAtMillis DESC")
    fun observeAudio(): Flow<List<RecordingEntity>>

    /** Favorites filter. */
    @Query("SELECT * FROM recordings WHERE favorite = 1 ORDER BY createdAtMillis DESC")
    fun observeFavorites(): Flow<List<RecordingEntity>>

    @Query("SELECT * FROM recordings WHERE id = :id")
    suspend fun getById(id: Long): RecordingEntity?

    @Query("SELECT * FROM recordings WHERE createdAtMillis >= :sinceMillis ORDER BY createdAtMillis DESC")
    fun observeSince(sinceMillis: Long): Flow<List<RecordingEntity>>

    @Query("SELECT COALESCE(SUM(sizeBytes), 0) FROM recordings")
    fun observeTotalSize(): Flow<Long>

    @Insert
    suspend fun insert(recording: RecordingEntity): Long

    @Update
    suspend fun update(recording: RecordingEntity)

    /** Toggle the favorite flag without rewriting the whole row. */
    @Query("UPDATE recordings SET favorite = :favorite WHERE id = :id")
    suspend fun setFavorite(id: Long, favorite: Boolean)

    /**
     * Rename a recording. Updates the user-facing displayName only; the internal
     * [RecordingEntity.title]/file name is left untouched so file bookkeeping and
     * older rows stay consistent.
     */
    @Query("UPDATE recordings SET displayName = :displayName WHERE id = :id")
    suspend fun rename(id: Long, displayName: String)

    @Query("DELETE FROM recordings WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT * FROM recordings ORDER BY createdAtMillis ASC")
    suspend fun getAllOldestFirst(): List<RecordingEntity>
}
