package com.autorecorder.app.helper

/** Cross-app contract between the Play Store main app and the Audio Helper APK. */
object AudioHelperContract {
    const val PERMISSION = "com.autorecorder.app.permission.CONTROL_AUDIO_HELPER"

    const val ACTION_PING = "com.autorecorder.app.helper.action.PING"
    const val ACTION_START_VOIP = "com.autorecorder.app.helper.action.START_VOIP"
    const val ACTION_STOP_VOIP = "com.autorecorder.app.helper.action.STOP_VOIP"
    const val ACTION_RECORDING_COMPLETE = "com.autorecorder.app.action.HELPER_RECORDING_COMPLETE"

    const val EXTRA_SESSION_ID = "com.autorecorder.app.extra.SESSION_ID"
    const val EXTRA_SOURCE = "com.autorecorder.app.extra.SOURCE"
    const val EXTRA_CALLER_NAME = "com.autorecorder.app.extra.CALLER_NAME"
    const val EXTRA_PHONE_NUMBER = "com.autorecorder.app.extra.PHONE_NUMBER"
    const val EXTRA_STARTED_AT_MILLIS = "com.autorecorder.app.extra.STARTED_AT_MILLIS"
    const val EXTRA_DURATION_MILLIS = "com.autorecorder.app.extra.DURATION_MILLIS"
    const val EXTRA_FILE_URI = "com.autorecorder.app.extra.FILE_URI"
    const val EXTRA_SESSION_PEAK = "com.autorecorder.app.extra.SESSION_PEAK"
    const val EXTRA_HELPER_VERSION_CODE = "com.autorecorder.app.extra.HELPER_VERSION_CODE"

    const val CONTROL_SERVICE_CLASS = "com.autorecorder.app.helper.AudioHelperControlService"
}
