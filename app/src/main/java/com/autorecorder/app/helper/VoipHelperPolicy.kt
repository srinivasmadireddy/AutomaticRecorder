package com.autorecorder.app.helper

import android.content.Context
import com.autorecorder.app.BuildConfig
import com.autorecorder.app.model.CallSource
import com.autorecorder.app.model.isVoipApp
import com.autorecorder.app.repository.AppSettings

object VoipHelperPolicy {

    fun shouldDelegateVoipToHelper(context: Context, settings: AppSettings, source: CallSource): Boolean {
        if (BuildConfig.IS_HELPER_APP) return false
        if (!source.isVoipApp) return false
        if (!settings.useVoipAudioHelper) return false
        if (!settings.recordMicrophone) return false
        return AudioHelperClient.isHelperReady(context)
    }

    /** Helper app: skip local VoIP auto-record when the main app is installed and passive mode is on. */
    fun shouldSkipLocalVoipAutoRecord(context: Context, settings: AppSettings, source: CallSource): Boolean {
        if (!BuildConfig.IS_HELPER_APP) return false
        if (!source.isVoipApp) return false
        if (!settings.helperPassiveWhenMainInstalled) return false
        return AudioHelperClient.isMainAppInstalled(context)
    }
}
