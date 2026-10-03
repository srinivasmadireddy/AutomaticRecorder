package com.autorecorder.app

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import android.content.Intent
import android.content.IntentFilter
import androidx.core.content.ContextCompat
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import com.autorecorder.app.detection.UnlockRearmReceiver
import com.autorecorder.app.recorder.RearmPolicy
import com.autorecorder.app.repository.SettingsRepository
import com.autorecorder.app.security.LockGate
import com.autorecorder.app.security.SecurityRepository
import com.autorecorder.app.util.AppLog
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import javax.inject.Inject

/**
 * Application entry point. Sets up Hilt, registers notification channels, and
 * wires the app-lock's process-lifecycle observer for background re-locking.
 */
@HiltAndroidApp
class AutoRecorderApp : Application() {

    @Inject lateinit var securityRepository: SecurityRepository
    @Inject lateinit var settingsRepository: SettingsRepository

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onCreate() {
        super.onCreate()
        AppLog.i("App", "Application created")
        createNotificationChannels()
        observeLockSettings()
        registerLockLifecycleObserver()
        observeAutoRecordPolicy()
        if (!BuildConfig.IS_HELPER_APP) {
            registerUnlockRearmReceiver()
        }
    }

    private fun observeLockSettings() {
        securityRepository.reLockOnBackground
            .onEach { LockGate.reLockOnBackground = it }
            .launchIn(appScope)
    }

    /** Mirror the auto-record setting so the unlock receiver can act on it. */
    private fun observeAutoRecordPolicy() {
        settingsRepository.settings
            .map { it.autoRecordEnabled }
            .onEach { RearmPolicy.autoRecordEnabled = it }
            .launchIn(appScope)
    }

    /**
     * Process-wide receiver for device unlock (ACTION_USER_PRESENT). Survives the
     * recording service being stopped when the projection is revoked, so it can
     * auto-launch the one-tap re-arm consent after the user unlocks.
     */
    private fun registerUnlockRearmReceiver() {
        ContextCompat.registerReceiver(
            this,
            UnlockRearmReceiver(),
            IntentFilter(Intent.ACTION_USER_PRESENT),
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
    }

    private fun registerLockLifecycleObserver() {
        ProcessLifecycleOwner.get().lifecycle.addObserver(object : DefaultLifecycleObserver {
            override fun onStop(owner: LifecycleOwner) {
                // App moved to background — re-lock if the user enabled that.
                LockGate.onAppBackgrounded()
            }
        })
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val serviceChannel = NotificationChannel(
            CHANNEL_SERVICE,
            getString(R.string.channel_service_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = getString(R.string.channel_service_desc)
            setShowBadge(false)
        }

        val recordingChannel = NotificationChannel(
            CHANNEL_RECORDING,
            getString(R.string.channel_recording_name),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = getString(R.string.channel_recording_desc)
            setShowBadge(true)
        }

        // High-importance channel required for full-screen intents to launch the
        // over-lock-screen wake activity when a call is detected while locked.
        val callChannel = NotificationChannel(
            CHANNEL_CALL,
            getString(R.string.channel_call_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = getString(R.string.channel_call_desc)
            setShowBadge(false)
        }

        manager.createNotificationChannel(serviceChannel)
        manager.createNotificationChannel(recordingChannel)
        manager.createNotificationChannel(callChannel)
    }

    companion object {
        const val CHANNEL_SERVICE = "auto_recorder_service"
        const val CHANNEL_RECORDING = "auto_recorder_recording"
        const val CHANNEL_CALL = "auto_recorder_call_wake"
    }
}
