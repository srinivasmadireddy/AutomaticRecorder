package com.autorecorder.app.repository

import com.autorecorder.app.database.RecentActivityDao
import com.autorecorder.app.database.RecentActivityEntity
import com.autorecorder.app.database.RecordingDao
import com.autorecorder.app.database.RecordingEntity
import com.autorecorder.app.util.AppLog
import kotlinx.coroutines.flow.Flow
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Single source of truth for recordings and activity history. Wraps the DAOs
 * and keeps the on-disk files consistent with the database rows.
 */
@Singleton
class RecordingRepository @Inject constructor(
    private val recordingDao: RecordingDao,
    private val activityDao: RecentActivityDao
) {
    fun observeRecordings(): Flow<List<RecordingEntity>> = recordingDao.observeAll()
    fun observeVideoRecordings(): Flow<List<RecordingEntity>> = recordingDao.observeVideo()
    fun observeAudioRecordings(): Flow<List<RecordingEntity>> = recordingDao.observeAudio()
    fun observeFavoriteRecordings(): Flow<List<RecordingEntity>> = recordingDao.observeFavorites()
    fun observeRecordingsSince(sinceMillis: Long): Flow<List<RecordingEntity>> =
        recordingDao.observeSince(sinceMillis)
    fun observeTotalSize(): Flow<Long> = recordingDao.observeTotalSize()
    fun observeRecentActivity(): Flow<List<RecentActivityEntity>> = activityDao.observeRecent()

    suspend fun getById(id: Long): RecordingEntity? = recordingDao.getById(id)

    suspend fun add(recording: RecordingEntity): Long {
        val id = recordingDao.insert(recording)
        logActivity("RECORDING_SAVED", "Saved '${recording.title}' (${recording.sourceName})")
        return id
    }

    /** Rename = change the user-facing display name; the file/title is unchanged. */
    suspend fun rename(recording: RecordingEntity, newName: String) {
        recordingDao.rename(recording.id, newName)
    }

    suspend fun setFavorite(recording: RecordingEntity, favorite: Boolean) {
        recordingDao.setFavorite(recording.id, favorite)
    }

    suspend fun delete(recording: RecordingEntity) {
        deleteFileQuietly(recording.filePath)
        recording.thumbnailPath?.let { deleteFileQuietly(it) }
        recordingDao.deleteById(recording.id)
        logActivity("RECORDING_DELETED", "Deleted '${recording.title}'")
    }

    /**
     * Enforce the storage cap by deleting the oldest recordings until the total
     * on-disk size is under [maxBytes]. Returns the number of files removed.
     */
    suspend fun enforceStorageCap(maxBytes: Long): Int {
        val all = recordingDao.getAllOldestFirst()
        var total = all.sumOf { it.sizeBytes }
        var removed = 0
        val iterator = all.iterator()
        while (total > maxBytes && iterator.hasNext()) {
            val oldest = iterator.next()
            delete(oldest)
            total -= oldest.sizeBytes
            removed++
        }
        if (removed > 0) {
            logActivity("STORAGE_PRUNE", "Removed $removed old recording(s) to stay under cap")
        }
        return removed
    }

    suspend fun logActivity(type: String, message: String) {
        activityDao.insert(
            RecentActivityEntity(
                timeMillis = System.currentTimeMillis(),
                type = type,
                message = message
            )
        )
    }

    private fun deleteFileQuietly(path: String) {
        runCatching {
            val file = File(path)
            if (file.exists() && !file.delete()) {
                AppLog.w("Repo", "Could not delete file: $path")
            }
        }.onFailure { AppLog.e("Repo", "Error deleting $path", it) }
    }
}
