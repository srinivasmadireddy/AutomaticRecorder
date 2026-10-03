package com.autorecorder.app.ui.recording

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.autorecorder.app.database.RecordingEntity
import java.io.File

fun shareRecording(context: Context, recording: RecordingEntity) =
    shareRecordings(context, listOf(recording))

fun shareRecordings(context: Context, recordings: List<RecordingEntity>) {
    if (recordings.isEmpty()) return
    runCatching {
        val uris = ArrayList(recordings.map { rec ->
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", File(rec.filePath))
        })
        val allAudio = recordings.all { !it.videoAvailable }
        val mime = if (allAudio) "audio/*" else "video/*"
        val intent = if (uris.size == 1) {
            Intent(Intent.ACTION_SEND).apply {
                type = mime
                putExtra(Intent.EXTRA_STREAM, uris.first())
            }
        } else {
            Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                type = mime
                putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
            }
        }.apply { addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION) }
        context.startActivity(Intent.createChooser(intent, "Share recording"))
    }
}
