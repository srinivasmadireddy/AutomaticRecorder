package com.autorecorder.app.helper

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.autorecorder.app.BuildConfig
import com.autorecorder.app.model.CallSource
import android.net.Uri
import android.os.Build
import com.autorecorder.app.repository.RecordingRepository
import com.autorecorder.app.service.RecordingService
import com.autorecorder.app.util.AppLog
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class HelperRecordingCompleteReceiver : BroadcastReceiver() {

    @Inject lateinit var importer: HelperRecordingImporter
    @Inject lateinit var recordingRepository: RecordingRepository

    override fun onReceive(context: Context, intent: Intent?) {
        if (BuildConfig.IS_HELPER_APP) return
        if (intent?.action != AudioHelperContract.ACTION_RECORDING_COMPLETE) return

        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                handleComplete(context, intent)
            } finally {
                pending.finish()
            }
        }
    }

    private suspend fun handleComplete(context: Context, intent: Intent) {
        val sessionId = intent.getStringExtra(AudioHelperContract.EXTRA_SESSION_ID)
        val sourceName = intent.getStringExtra(AudioHelperContract.EXTRA_SOURCE)
        val uri: Uri? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(AudioHelperContract.EXTRA_FILE_URI, Uri::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(AudioHelperContract.EXTRA_FILE_URI)
        }
        val duration = intent.getLongExtra(AudioHelperContract.EXTRA_DURATION_MILLIS, 0L)
        val peak = intent.getIntExtra(AudioHelperContract.EXTRA_SESSION_PEAK, 0)
        val callerName = intent.getStringExtra(AudioHelperContract.EXTRA_CALLER_NAME)
        val phoneNumber = intent.getStringExtra(AudioHelperContract.EXTRA_PHONE_NUMBER)

        val source = sourceName?.let { runCatching { CallSource.valueOf(it) }.getOrNull() }
            ?: DelegatedRecordingSession.source
            ?: CallSource.MANUAL

        AppLog.i("AudioHelper", "HELPER_RECORDING_COMPLETE received session=$sessionId")
        if (uri == null) {
            AppLog.w("AudioHelper", "Complete broadcast missing file URI")
            DelegatedRecordingSession.clear()
            RecordingService.onDelegatedRecordingFinished()
            return
        }

        val file = importer.importFromHelperUri(
            context = context,
            uri = uri,
            source = source,
            durationMillis = duration,
            callerName = callerName ?: DelegatedRecordingSession.callerName,
            phoneNumber = phoneNumber ?: DelegatedRecordingSession.phoneNumber,
            sessionPeak = peak
        )

        if (file != null) {
            val kind = if (file.extension.equals("mp4", ignoreCase = true)) "video" else "audio"
            recordingRepository.logActivity(
                "HELPER_COMPLETE",
                "Imported ${source.displayName} $kind from helper (${file.name})"
            )
            AppLog.i("AudioHelper", "Imported helper recording session=$sessionId -> ${file.name}")
        } else {
            recordingRepository.logActivity("HELPER_IMPORT_FAILED", "Could not import helper audio for $sessionId")
            AppLog.w("AudioHelper", "Import failed for session=$sessionId")
        }

        DelegatedRecordingSession.clear()
        RecordingService.onDelegatedRecordingFinished()
    }
}
