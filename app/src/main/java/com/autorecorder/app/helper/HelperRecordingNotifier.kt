package com.autorecorder.app.helper

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.autorecorder.app.BuildConfig
import com.autorecorder.app.model.CallSource
import com.autorecorder.app.util.AppLog
import java.io.File

object HelperRecordingNotifier {

    fun notifyMainAppRecordingComplete(
        context: Context,
        sessionId: String,
        source: CallSource,
        file: File,
        durationMillis: Long,
        sessionPeak: Int,
        callerName: String?,
        phoneNumber: String?,
        startedAtMillis: Long
    ) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(AudioHelperContract.ACTION_RECORDING_COMPLETE).apply {
            component = ComponentName(
                BuildConfig.MAIN_APP_PACKAGE,
                "com.autorecorder.app.helper.HelperRecordingCompleteReceiver"
            )
            putExtra(AudioHelperContract.EXTRA_SESSION_ID, sessionId)
            putExtra(AudioHelperContract.EXTRA_SOURCE, source.name)
            putExtra(AudioHelperContract.EXTRA_FILE_URI, uri)
            putExtra(AudioHelperContract.EXTRA_DURATION_MILLIS, durationMillis)
            putExtra(AudioHelperContract.EXTRA_SESSION_PEAK, sessionPeak)
            putExtra(AudioHelperContract.EXTRA_CALLER_NAME, callerName)
            putExtra(AudioHelperContract.EXTRA_PHONE_NUMBER, phoneNumber)
            putExtra(AudioHelperContract.EXTRA_STARTED_AT_MILLIS, startedAtMillis)
            putExtra(AudioHelperContract.EXTRA_HELPER_VERSION_CODE, BuildConfig.VERSION_CODE)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.grantUriPermission(
            BuildConfig.MAIN_APP_PACKAGE,
            uri,
            Intent.FLAG_GRANT_READ_URI_PERMISSION
        )
        context.sendBroadcast(intent, AudioHelperContract.PERMISSION)
        AppLog.i("AudioHelper", "Sent HELPER_RECORDING_COMPLETE session=$sessionId file=${file.name}")
    }
}
