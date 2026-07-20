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

    @Query("DELETE FROM recordings WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT * FROM recordings ORDER BY createdAtMillis ASC")
    suspend fun getAllOldestFirst(): List<RecordingEntity>
}
