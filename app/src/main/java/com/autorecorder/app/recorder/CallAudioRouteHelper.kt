package com.autorecorder.app.recorder

import android.content.Context
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import com.autorecorder.app.util.AppLog
import java.util.Locale

/**
 * Best-effort routing so the microphone can pick up speaker output during VoIP
 * calls when internal playback capture is blocked (Samsung).
 */
object CallAudioRouteHelper {

    private var savedMode: Int? = null
    private var appliedSpeakerRoute = false

    fun prepareForCallRecording(context: Context) {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        savedMode = am.mode
        AppLog.i("CallAudioRoute", "prepare mode=${am.mode} micMuted=${am.isMicrophoneMute}")
        // Samsung: avoid setCommunicationDevice() (zeros PCM with WhatsApp) but do force
        // in-communication mode like dedicated call recorders (Cube ACR, etc.).
        if (Build.MANUFACTURER.lowercase(Locale.US) == "samsung") {
            if (am.mode != AudioManager.MODE_IN_COMMUNICATION) {
                am.mode = AudioManager.MODE_IN_COMMUNICATION
                AppLog.i("CallAudioRoute", "Samsung: mode -> IN_COMMUNICATION (no communication-device override)")
            } else {
                AppLog.i("CallAudioRoute", "Samsung: already IN_COMMUNICATION")
            }
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val speaker = am.availableCommunicationDevices.firstOrNull {
                it.type == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER
            }
            if (speaker != null && am.setCommunicationDevice(speaker)) {
                appliedSpeakerRoute = true
                AppLog.i("CallAudioRoute", "Communication device -> speaker")
            }
        } else {
            @Suppress("DEPRECATION")
            if (!am.isSpeakerphoneOn) {
                am.isSpeakerphoneOn = true
                appliedSpeakerRoute = true
                AppLog.i("CallAudioRoute", "Speakerphone on")
            }
        }
    }

    fun restore(context: Context) {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && appliedSpeakerRoute) {
            runCatching { am.clearCommunicationDevice() }
        }
        savedMode?.let { am.mode = it }
        savedMode = null
        appliedSpeakerRoute = false
        AppLog.i("CallAudioRoute", "restore mode=${am.mode}")
    }
}
