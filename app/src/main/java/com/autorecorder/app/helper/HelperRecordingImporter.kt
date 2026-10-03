package com.autorecorder.app.helper

import android.content.Context
import android.net.Uri
import com.autorecorder.app.database.RecordingEntity
import com.autorecorder.app.model.CallDirection
import com.autorecorder.app.model.CallSource
import com.autorecorder.app.model.RecordingType
import com.autorecorder.app.repository.RecordingRepository
import com.autorecorder.app.repository.SettingsRepository
import com.autorecorder.app.util.AppLog
import com.autorecorder.app.util.MediaUtils
import kotlinx.coroutines.flow.first
import java.io.File
import java.io.FileOutputStream
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class HelperRecordingImporter @Inject constructor(
    private val recordingRepository: RecordingRepository,
    private val settingsRepository: SettingsRepository
) {

    suspend fun importFromHelperUri(
        context: Context,
        uri: Uri,
        source: CallSource,
        durationMillis: Long,
        callerName: String?,
        phoneNumber: String?,
        sessionPeak: Int
    ): File? {
        val dir = MediaUtils.recordingsDir(context)
        val helperAudio = File(dir, ".import-${System.currentTimeMillis()}.m4a")
        val copied = runCatching {
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(helperAudio).use { output -> input.copyTo(output) }
            } ?: error("Cannot open helper URI")
            helperAudio
        }.getOrElse { return null }

        if (!copied.exists() || copied.length() <= 0L) {
            runCatching { copied.delete() }
            return null
        }

        val settings = settingsRepository.settings.first()
        val displayName = callerName ?: phoneNumber ?: source.displayName
        val audible = sessionPeak >= 500 ||
            MediaUtils.recordingHasAudibleAudio(copied, minPeakAmplitude = 500)

        val companionPath = DelegatedRecordingSession.companionVideoPath
        val companionVideo = companionPath?.let { File(it) }?.takeIf { it.exists() && it.length() > 0L }
        if (companionVideo != null) {
            val videoOut = File(dir, MediaUtils.newFileName(source))
            val muxOk = MediaUtils.muxVideoWithAudio(companionVideo, copied, videoOut)
            runCatching { companionVideo.delete() }
            runCatching { copied.delete() }
            if (!muxOk || !videoOut.exists() || videoOut.length() <= 0L) {
                AppLog.w("AudioHelper", "Mux helper audio + screen failed; keeping audio only")
            } else {
                val durationMs = DelegatedRecordingSession.companionVideoDurationMs
                    .takeIf { it > 0L } ?: durationMillis
                val thumbnail = MediaUtils.generateThumbnail(context, videoOut)
                val entity = RecordingEntity(
                    title = videoOut.nameWithoutExtension,
                    filePath = videoOut.absolutePath,
                    thumbnailPath = thumbnail?.absolutePath,
                    createdAtMillis = System.currentTimeMillis(),
                    durationMillis = durationMs,
                    sizeBytes = videoOut.length(),
                    sourceName = source.displayName,
                    resolutionLabel = settings.resolution.label,
                    hasAudio = audible,
                    displayName = displayName,
                    contactName = callerName,
                    phoneNumber = phoneNumber,
                    contactPhotoUri = null,
                    recordingType = RecordingType.VIDEO.name,
                    callDirection = CallDirection.UNKNOWN.name,
                    favorite = false,
                    videoAvailable = true,
                    audioAvailable = audible,
                    waveformPath = null
                )
                recordingRepository.add(entity)
                if (settings.deleteOldWhenFull) {
                    recordingRepository.enforceStorageCap(settings.maxStorageMb.toLong() * 1024L * 1024L)
                }
                AppLog.i("AudioHelper", "Imported muxed video+audio -> ${videoOut.name}")
                return videoOut
            }
        }

        val dest = File(dir, MediaUtils.newAudioFileName(source))
        if (!copied.renameTo(dest)) {
            runCatching {
                copied.copyTo(dest, overwrite = true)
                copied.delete()
            }.getOrElse {
                runCatching { copied.delete() }
                return null
            }
        }

        val entity = RecordingEntity(
            title = dest.nameWithoutExtension,
            filePath = dest.absolutePath,
            thumbnailPath = null,
            createdAtMillis = System.currentTimeMillis(),
            durationMillis = durationMillis,
            sizeBytes = dest.length(),
            sourceName = source.displayName,
            resolutionLabel = "Audio (helper)",
            hasAudio = audible,
            displayName = displayName,
            contactName = callerName,
            phoneNumber = phoneNumber,
            contactPhotoUri = null,
            recordingType = RecordingType.AUDIO.name,
            callDirection = CallDirection.UNKNOWN.name,
            favorite = false,
            videoAvailable = false,
            audioAvailable = audible,
            waveformPath = null
        )
        recordingRepository.add(entity)
        if (settings.deleteOldWhenFull) {
            recordingRepository.enforceStorageCap(settings.maxStorageMb.toLong() * 1024L * 1024L)
        }
        return dest
    }
}
