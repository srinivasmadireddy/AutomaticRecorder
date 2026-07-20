package com.autorecorder.app.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface RecentActivityDao {

    @Query("SELECT * FROM recent_activity ORDER BY timeMillis DESC LIMIT :limit")
    fun observeRecent(limit: Int = 50): Flow<List<RecentActivityEntity>>

    @Insert
    suspend fun insert(activity: RecentActivityEntity)

    @Query("DELETE FROM recent_activity WHERE timeMillis < :beforeMillis")
    suspend fun pruneBefore(beforeMillis: Long)
}
