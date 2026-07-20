package com.autorecorder.app.detection

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.telephony.TelephonyManager
import com.autorecorder.app.model.CallSource
import com.autorecorder.app.util.AppLog
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

/**
 * Detects native phone calls via the PHONE_STATE broadcast (requires
 * READ_PHONE_STATE). This is the officially supported way to observe call
 * state; it does NOT read call audio or the call log.
 *
 *   OFFHOOK -> a call became active  -> start
 *   IDLE    -> call ended            -> stop
 */
@AndroidEntryPoint
class PhoneStateReceiver : BroadcastReceiver() {

    @Inject lateinit var coordinator: CallDetectionCoordinator

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != TelephonyManager.ACTION_PHONE_STATE_CHANGED) return
        val state = intent.getStringExtra(TelephonyManager.EXTRA_STATE)
        AppLog.d("PhoneStateReceiver", "Phone state -> $state")
        when (state) {
            TelephonyManager.EXTRA_STATE_OFFHOOK -> coordinator.onCallStarted(CallSource.PHONE)
            TelephonyManager.EXTRA_STATE_IDLE -> coordinator.onCallEnded(CallSource.PHONE)
            // RINGING is intentionally ignored; we start on OFFHOOK (answered/active).
        }
    }
}
