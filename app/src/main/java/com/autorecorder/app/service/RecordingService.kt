package com.autorecorder.app.service

import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.lifecycle.LifecycleService
import androidx.lifecycle.lifecycleScope
import com.autorecorder.app.AutoRecorderApp
import com.autorecorder.app.R
import com.autorecorder.app.database.RecordingEntity
import com.autorecorder.app.model.CallSource
import com.autorecorder.app.model.RecordingState
import com.autorecorder.app.model.RecordingType
import com.autorecorder.app.detection.ActiveCall
import com.autorecorder.app.recorder.AudioRecorder
import com.autorecorder.app.recorder.PendingRecording
import com.autorecorder.app.recorder.ProjectionToken
import com.autorecorder.app.recorder.ScreenRecorder
import com.autorecorder.app.repository.RecordingRepository
import com.autorecorder.app.repository.SettingsRepository
import com.autorecorder.app.ui.MainActivity
import com.autorecorder.app.detection.ScreenStateReceiver
import com.autorecorder.app.util.AppLog
import com.autorecorder.app.util.MediaUtils
import com.autorecorder.app.util.PermissionUtils
import androidx.core.content.ContextCompat
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.io.File
import javax.inject.Inject

/**
 * Foreground service that owns the screen-capture session.
 *
 * Modes:
 *  - ARMED (persistent): projection held open, waiting for calls. Enabled when
 *    the user turns on auto-record and grants consent once in the foreground.
 *    The recording indicator stays visible while armed.
 *  - RECORDING: a call (or manual capture) is being recorded, reusing the armed
 *    projection — no new consent dialog needed.
 *  - ONE-SHOT: a manual "quick record" when auto-record is off; records, then
 *    tears the session down.
 */
@AndroidEntryPoint
class RecordingService : LifecycleService() {

    @Inject lateinit var repository: RecordingRepository
    @Inject lateinit var settingsRepository: SettingsRepository

    private var recorder: ScreenRecorder? = null
    /** Mic-only fallback recorder, used when screen capture is unavailable. */
    private var audioRecorder: AudioRecorder? = null
    private var activeSource: CallSource = CallSource.MANUAL
    private var persistentArmed: Boolean = false
    private var wakeLock: PowerManager.WakeLock? = null

    // DIAGNOSTIC ONLY — runtime receiver for screen on/off/user-present events.
    private var screenStateReceiver: ScreenStateReceiver? = null

    val armed: Boolean get() = recorder?.isArmed == true
    private val recording: Boolean get() = recorder?.isRecording == true
    private val audioRecording: Boolean get() = audioRecorder?.isRecording == true

    override fun onCreate() {
        super.onCreate()
        instance = this
        registerScreenStateReceiver()
    }

    override fun onDestroy() {
        unregisterScreenStateReceiver()
        releaseWakeLock()
        runCatching { recorder?.release() }
        runCatching { audioRecorder?.release() }
        recorder = null
        audioRecorder = null
        instance = null
        armedState.value = false
        super.onDestroy()
    }

    /**
     * After a (re-)arm, if a recording was pending (a call was detected while the
     * projection was revoked), start it automatically — but only if the call is
     * still active. Runs inside the arming coroutine.
     */
    private suspend fun checkPendingRecording() {
        val pending = PendingRecording.request ?: return
        PendingRecording.clear()
        AppLog.i("Rearm", "PENDING_RECORDING_FOUND ${pending.source.displayName}")
        repository.logActivity("PENDING_RECORDING_FOUND", "Pending ${pending.source.displayName}")
        if (com.autorecorder.app.detection.ActiveCall.isActive) {
            AppLog.i("Rearm", "CALL_STILL_ACTIVE")
            AppLog.i("Rearm", "START_RECORDING_AFTER_REARM")
            repository.logActivity("START_RECORDING_AFTER_REARM", "Recording ${pending.source.displayName} after re-arm")
            handleRecord(pending.source, oneShot = false)
        } else {
            AppLog.i("Rearm", "CALL_ALREADY_ENDED")
            repository.logActivity("CALL_ALREADY_ENDED", "Armed; call ended before consent finished")
        }
    }

    /** DIAGNOSTIC ONLY — log the interactive/keyguard state with an epoch-ms stamp. */
    private fun logState(event: String) {
        val now = System.currentTimeMillis()
        val interactive = runCatching {
            (getSystemService(Context.POWER_SERVICE) as PowerManager).isInteractive
        }.getOrDefault(true)
        val locked = runCatching {
            (getSystemService(Context.KEYGUARD_SERVICE) as android.app.KeyguardManager).isKeyguardLocked
        }.getOrDefault(false)
        AppLog.w("Diag", "$now  $event  interactive=$interactive keyguardLocked=$locked")
    }

    private fun registerScreenStateReceiver() {
        if (screenStateReceiver != null) return
        val receiver = ScreenStateReceiver()
        screenStateReceiver = receiver
        // System (protected) broadcasts; NOT_EXPORTED is correct and required on API 34+.
        ContextCompat.registerReceiver(
            this, receiver, ScreenStateReceiver.filter(), ContextCompat.RECEIVER_NOT_EXPORTED
        )
    }

    private fun unregisterScreenStateReceiver() {
        screenStateReceiver?.let { runCatching { unregisterReceiver(it) } }
        screenStateReceiver = null
    }

    override fun onBind(intent: Intent): IBinder? {
        super.onBind(intent)
        return null
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)
        when (intent?.action) {
            ACTION_ARM -> handleArm()
            ACTION_RECORD_ONESHOT -> handleRecord(CallSource.MANUAL, oneShot = true)
            ACTION_AUDIO_FALLBACK -> {
                val source = intent.getStringExtra(EXTRA_SOURCE)
                    ?.let { runCatching { CallSource.valueOf(it) }.getOrNull() }
                    ?: CallSource.MANUAL
                lifecycleScope.launch { startAudioFallback(source, reason = "external request") }
            }
            ACTION_STOP -> handleStop()
            ACTION_DISARM -> handleDisarm()
            else -> AppLog.w("RecordingService", "Unknown action: ${intent?.action}")
        }
        return START_NOT_STICKY
    }

    // --- Public entry points callable from a background context (service is FGS) ---

    fun recordFromExternal(source: CallSource) = handleRecord(source, oneShot = false)
    fun stopFromExternal() = handleStop()
    fun disarmFromExternal() = handleDisarm()

    // --- Handlers ---

    private fun handleArm() {
        startForegroundInternal(recording = false)
        if (armed) {
            AppLog.d("RecordingService", "Already armed")
            return
        }
        persistentArmed = true
        lifecycleScope.launch {
            try {
                val settings = settingsRepository.settings.first()
                val projection = createProjection() ?: error("No projection (consent missing)")
                val screenRecorder = ScreenRecorder(this@RecordingService)
                screenRecorder.onSessionLost = { onSessionLostInternal() }
                screenRecorder.arm(projection, settings.resolution)
                recorder = screenRecorder
                armedState.value = true
                // Token is single-use; the live projection now carries the session.
                ProjectionToken.clear()
                logState("SESSION_ARMED")
                repository.logActivity("ARMED", "Auto-record armed; waiting for calls")
                checkPendingRecording()
            } catch (t: Throwable) {
                AppLog.e("RecordingService", "Arm failed", t)
                _state.value = RecordingState.Error(t.message ?: "Arm failed")
                handleDisarm()
            }
        }
    }

    private fun handleRecord(source: CallSource, oneShot: Boolean) {
        if (recording) {
            AppLog.w("RecordingService", "Record ignored; already recording")
            return
        }
        startForegroundInternal(recording = true, source = source)
        acquireWakeLock()
        activeSource = source
        lifecycleScope.launch {
            try {
                val settings = settingsRepository.settings.first()

                // If not armed yet (one-shot manual), arm now from the token.
                if (recorder?.isArmed != true) {
                    val projection = createProjection() ?: error("No projection (consent missing)")
                    val sr = ScreenRecorder(this@RecordingService)
                    sr.onSessionLost = { onSessionLostInternal() }
                    sr.arm(projection, settings.resolution)
                    recorder = sr
                    armedState.value = true
                    ProjectionToken.clear()
                    if (oneShot) persistentArmed = false
                }

                val outputDir = MediaUtils.recordingsDir(this@RecordingService)
                val outputFile = File(outputDir, MediaUtils.newFileName(source))
                // Only capture audio if the user enabled it AND granted the mic
                // permission; otherwise MediaRecorder.setAudioSource(MIC) fails.
                val recordAudio = settings.recordMicrophone && PermissionUtils.hasMicrophone(this@RecordingService)
                recorder!!.startRecording(
                    output = outputFile,
                    bitrate = settings.bitrate,
                    recordAudio = recordAudio
                )
                _state.value = RecordingState.Recording(
                    source = source,
                    startedAtMillis = System.currentTimeMillis(),
                    outputPath = outputFile.absolutePath
                )
                logState("RECORDING_STARTED")
                repository.logActivity("RECORDING_STARTED", "Recording ${source.displayName}")
            } catch (t: Throwable) {
                // Video capture couldn't start (no projection, vendor block, etc.).
                // Don't lose the call — fall back to a mic-only audio recording.
                AppLog.e("RecordingService", "Video start failed; trying audio fallback", t)
                repository.logActivity("VIDEO_FALLBACK", "Video failed (${t.message}); recording audio instead")
                if (!startAudioFallback(source, reason = "video start failed")) {
                    _state.value = RecordingState.Error(t.message ?: "Start failed")
                    handleStop()
                }
            }
        }
    }

    /**
     * Start a mic-only recording as the automatic fallback when screen capture is
     * unavailable. Foreground type is MICROPHONE only (no active projection), so
     * it requires RECORD_AUDIO. Returns true if recording actually started.
     */
    private suspend fun startAudioFallback(source: CallSource, reason: String): Boolean {
        if (audioRecording) {
            AppLog.d("RecordingService", "Audio fallback ignored; already recording audio")
            return true
        }
        if (!PermissionUtils.hasMicrophone(this)) {
            AppLog.w("RecordingService", "Audio fallback impossible; RECORD_AUDIO not granted")
            return false
        }
        activeSource = source
        // Enter the foreground with the mic FGS type. If the OS blocks it (a
        // background start on Android 14+), degrade gracefully instead of crashing.
        if (!startForegroundAudio(source)) {
            AppLog.w("RecordingService", "Audio fallback blocked by OS (cannot start mic service from background)")
            lifecycleScope.launch {
                repository.logActivity(
                    "AUDIO_FALLBACK_BLOCKED",
                    "Android blocked background microphone recording for this call. Keep the app open during the call to record audio."
                )
            }
            stopIfIdle()
            return false
        }
        acquireWakeLock()
        val ar = AudioRecorder(this)
        val outputFile = File(MediaUtils.recordingsDir(this), MediaUtils.newAudioFileName(source))
        val started = try {
            ar.start(outputFile)
        } catch (t: Throwable) {
            AppLog.e("RecordingService", "AudioRecorder.start threw: ${t.message}")
            false
        }
        if (!started) {
            AppLog.e("RecordingService", "Audio fallback failed to start")
            releaseWakeLock()
            stopIfIdle()
            return false
        }
        audioRecorder = ar
        _state.value = RecordingState.Recording(
            source = source,
            startedAtMillis = System.currentTimeMillis(),
            outputPath = outputFile.absolutePath
        )
        logState("AUDIO_FALLBACK_STARTED")
        lifecycleScope.launch {
            repository.logActivity("AUDIO_FALLBACK_STARTED", "Recording ${source.displayName} audio ($reason)")
        }
        return true
    }

    private fun handleStop() {
        val activeVideo = recorder
        val activeAudio = audioRecorder
        logState("RECORDING_STOPPING")
        lifecycleScope.launch {
            try {
                when {
                    // A screen recording is in progress → stop & finalize it as VIDEO.
                    activeVideo != null && activeVideo.isRecording -> {
                        val durationMillis = activeVideo.stopRecording()
                        val file = activeVideo.currentFile()
                        when {
                            !activeVideo.lastStopSucceeded -> {
                                AppLog.w("RecordingService", "Discarding corrupt recording (stop failed)")
                                file?.let { runCatching { it.delete() } }
                                repository.logActivity("RECORDING_ERROR", "Recording discarded: encoder stop failed")
                            }
                            file != null && file.exists() && file.length() > 0 ->
                                finalizeRecording(file, durationMillis, activeSource, RecordingType.VIDEO)
                            else ->
                                AppLog.w("RecordingService", "Output missing/empty; nothing saved")
                        }
                    }
                    // A mic-only fallback is in progress → stop & finalize it as AUDIO.
                    activeAudio != null && activeAudio.isRecording -> {
                        val durationMillis = activeAudio.stop()
                        val file = activeAudio.currentFile()
                        when {
                            !activeAudio.lastStopSucceeded ->
                                AppLog.w("RecordingService", "Discarding audio (stop failed)").also {
                                    file?.let { f -> runCatching { f.delete() } }
                                }
                            file != null && file.exists() && file.length() > 0 ->
                                finalizeRecording(file, durationMillis, activeSource, RecordingType.AUDIO)
                            else ->
                                AppLog.w("RecordingService", "Audio output missing/empty; nothing saved")
                        }
                        audioRecorder = null
                    }
                }
            } catch (t: Throwable) {
                AppLog.e("RecordingService", "Error while stopping", t)
            } finally {
                releaseWakeLock()
                _state.value = RecordingState.Idle
                if (persistentArmed && recorder?.isArmed == true) {
                    // Stay armed for the next call; refresh the standby notification.
                    startForegroundInternal(recording = false)
                } else {
                    handleDisarm()
                }
            }
        }
    }

    /**
     * The system stopped our projection (e.g. the screen locked on an OEM that
     * ends capture at lock). The ScreenRecorder already tore itself down; here we
     * sync the service/UI state so Home stops showing "armed" and offers re-arm.
     */
    private fun onSessionLostInternal() {
        // Diagnostic: state at the exact moment the system revoked the projection
        // (this fires from MediaProjection.Callback.onStop → onSessionLost).
        logState("PROJECTION_ONSTOP")
        val wasRecording = recording
        lifecycleScope.launch {
            AppLog.w("RecordingService", "Capture session lost (wasRecording=$wasRecording)")
            recorder = null
            armedState.value = false

            // If a call is still live and we were mid-recording, don't lose it —
            // switch to a mic-only audio recording for the rest of the call.
            if (wasRecording && ActiveCall.isActive && startAudioFallback(activeSource, reason = "projection lost mid-call")) {
                AppLog.i("RecordingService", "Switched to audio fallback after projection loss")
                runCatching {
                    repository.logActivity("SESSION_LOST", "Screen capture stopped by the system mid-call; continuing as audio.")
                }
                return@launch
            }

            persistentArmed = false
            _state.value = RecordingState.Idle
            releaseWakeLock()
            runCatching {
                repository.logActivity(
                    "SESSION_LOST",
                    "Screen capture was stopped by the system (e.g. the screen locked). Re-arm from the app."
                )
            }
            stopForegroundCompat()
            stopSelf()
        }
    }

    private fun acquireWakeLock() {
        if (wakeLock?.isHeld == true) return
        val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
        // PARTIAL_WAKE_LOCK keeps the CPU/encoder running with the screen off so a
        // recording started while the phone is locked isn't starved by Doze.
        wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "AutoRecorder::recording").apply {
            setReferenceCounted(false)
            // Safety timeout so a stuck recording can never hold the CPU forever.
            runCatching { acquire(2 * 60 * 60 * 1000L) }
        }
        AppLog.d("RecordingService", "Wake lock acquired")
    }

    private fun releaseWakeLock() {
        runCatching { if (wakeLock?.isHeld == true) wakeLock?.release() }
        wakeLock = null
    }

    private fun handleDisarm() {
        releaseWakeLock()
        runCatching { recorder?.release() }
        runCatching { audioRecorder?.release() }
        recorder = null
        audioRecorder = null
        persistentArmed = false
        armedState.value = false
        _state.value = RecordingState.Idle
        ProjectionToken.clear()
        stopForegroundCompat()
        stopSelf()
        lifecycleScope.launch { repository.logActivity("DISARMED", "Recording session ended") }
    }

    private suspend fun finalizeRecording(
        file: File,
        durationMillis: Long,
        source: CallSource,
        type: RecordingType
    ) {
        val settings = settingsRepository.settings.first()
        val isVideo = type == RecordingType.VIDEO
        // Only videos have a frame to thumbnail.
        val thumbnail = if (isVideo) MediaUtils.generateThumbnail(this, file) else null

        // Contact metadata resolved by the detection layer for this call (if any).
        val callerName = ActiveCall.callerName
        val phoneNumber = ActiveCall.phoneNumber
        val displayName = callerName ?: phoneNumber ?: source.displayName
        val micGranted = PermissionUtils.hasMicrophone(this)

        val entity = RecordingEntity(
            title = file.nameWithoutExtension,
            filePath = file.absolutePath,
            thumbnailPath = thumbnail?.absolutePath,
            createdAtMillis = System.currentTimeMillis(),
            durationMillis = durationMillis,
            sizeBytes = file.length(),
            sourceName = source.displayName,
            resolutionLabel = if (isVideo) settings.resolution.label else "Audio",
            hasAudio = if (isVideo) settings.recordMicrophone && micGranted else true,
            displayName = displayName,
            contactName = callerName,
            phoneNumber = phoneNumber,
            contactPhotoUri = ActiveCall.contactPhotoUri,
            recordingType = type.name,
            callDirection = ActiveCall.direction.name,
            favorite = false,
            videoAvailable = isVideo,
            audioAvailable = if (isVideo) settings.recordMicrophone && micGranted else true,
            waveformPath = null
        )
        repository.add(entity)
        if (settings.deleteOldWhenFull) {
            repository.enforceStorageCap(settings.maxStorageMb.toLong() * 1024L * 1024L)
        }
    }

    /**
     * Enter the foreground with the MICROPHONE service type ONLY (no active
     * projection during an audio fallback). Requires RECORD_AUDIO to be granted,
     * which the caller checks first.
     */
    private fun startForegroundAudio(source: CallSource): Boolean {
        val notification = buildNotification(recording = true, source = source)
        // On Android 14+ the microphone FGS type is a "while-in-use" permission:
        // starting it from the background (e.g. a call detected while the app was
        // killed or not armed) throws SecurityException. Catch it and report
        // failure instead of crashing the whole app.
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE)
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
            true
        } catch (t: Throwable) {
            AppLog.e("RecordingService", "startForeground(microphone) failed: ${t.message}")
            false
        }
    }

    /**
     * If nothing is recording or armed, stop the service. A service cold-started
     * with startForegroundService() MUST either become foreground or stop
     * promptly, otherwise the system crashes it. Used when an audio fallback is
     * blocked by the OS so we exit cleanly.
     */
    private fun stopIfIdle() {
        if (!recording && !audioRecording && recorder?.isArmed != true) {
            runCatching { stopForegroundCompat() }
            stopSelf()
        }
    }

    private fun createProjection(): MediaProjection? {
        val manager = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        val data = ProjectionToken.data ?: return null
        return manager.getMediaProjection(ProjectionToken.resultCode, data)
    }

    private fun startForegroundInternal(recording: Boolean, source: CallSource = activeSource) {
        val notification = buildNotification(recording, source)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            // The MICROPHONE foreground-service type may ONLY be declared when
            // RECORD_AUDIO is actually granted — otherwise Android 14+ throws a
            // SecurityException and the service crashes. Add it conditionally.
            var type = ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION
            if (PermissionUtils.hasMicrophone(this)) {
                type = type or ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
            }
            startForeground(NOTIFICATION_ID, notification, type)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun buildNotification(recording: Boolean, source: CallSource): Notification {
        val openIntent = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val stopIntent = PendingIntent.getService(
            this, 1,
            Intent(this, RecordingService::class.java).apply {
                action = if (recording) ACTION_STOP else ACTION_DISARM
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val title = if (recording) getString(R.string.notif_recording_title)
        else getString(R.string.notif_armed_title)
        val text = if (recording) getString(R.string.notif_recording_text, source.displayName)
        else getString(R.string.notif_armed_text)
        val actionLabel = if (recording) getString(R.string.action_stop) else getString(R.string.action_disarm)

        return NotificationCompat.Builder(this, AutoRecorderApp.CHANNEL_RECORDING)
            .setContentTitle(title)
            .setContentText(text)
            .setSmallIcon(R.drawable.ic_record)
            .setContentIntent(openIntent)
            .setOngoing(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .addAction(if (recording) R.drawable.ic_stop else R.drawable.ic_record, actionLabel, stopIntent)
            .build()
    }

    private fun stopForegroundCompat() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } else {
            @Suppress("DEPRECATION") stopForeground(true)
        }
    }

    companion object {
        const val ACTION_ARM = "com.autorecorder.app.action.ARM"
        const val ACTION_RECORD_ONESHOT = "com.autorecorder.app.action.RECORD_ONESHOT"
        const val ACTION_AUDIO_FALLBACK = "com.autorecorder.app.action.AUDIO_FALLBACK"
        const val ACTION_STOP = "com.autorecorder.app.action.STOP"
        const val ACTION_DISARM = "com.autorecorder.app.action.DISARM"
        const val EXTRA_SOURCE = "com.autorecorder.app.extra.SOURCE"
        private const val NOTIFICATION_ID = 1001
        const val REARM_NOTIFICATION_ID = 1003

        @Volatile private var instance: RecordingService? = null

        private val _state = MutableStateFlow<RecordingState>(RecordingState.Idle)
        val state: StateFlow<RecordingState> = _state

        /** True while a capture session is armed (or recording). */
        val armedState = MutableStateFlow(false)

        val isArmed: Boolean get() = instance?.armed == true

        /** Arm the session after foreground consent (auto-record ON). */
        fun arm(context: Context) {
            val intent = Intent(context, RecordingService::class.java).apply { action = ACTION_ARM }
            startService(context, intent)
        }

        /** One-shot manual capture after foreground consent (auto-record OFF). */
        fun recordOneShot(context: Context) {
            val intent = Intent(context, RecordingService::class.java).apply { action = ACTION_RECORD_ONESHOT }
            startService(context, intent)
        }

        /** Start recording NOW using the armed session (call detected). Background-safe. */
        fun recordNow(context: Context, source: CallSource) {
            val live = instance
            if (live != null && live.armed) {
                live.recordFromExternal(source)
            } else {
                AppLog.w("RecordingService", "recordNow ignored: session not armed")
            }
        }

        /**
         * A call was detected while the capture session was NOT armed (projection
         * unavailable — e.g. the screen was locked). Instead of losing the call,
         * start a mic-only audio recording. Background-safe: routed through the
         * foreground service so it can start from a receiver/listener.
         */
        fun recordAudioFallback(context: Context, source: CallSource) {
            val live = instance
            if (live != null) {
                live.lifecycleScope.launch { live.startAudioFallback(source, reason = "not armed at call start") }
            } else {
                val intent = Intent(context, RecordingService::class.java).apply {
                    action = ACTION_AUDIO_FALLBACK
                    putExtra(EXTRA_SOURCE, source.name)
                }
                startService(context, intent)
            }
        }

        /**
         * A call was detected while NOT armed (projection revoked). Post a
         * full-screen-intent notification that launches [ProjectionRearmActivity]
         * over the lock screen, where the user taps the system "Start now" button
         * to re-grant capture. Full-screen intents are the Android-sanctioned way
         * to surface call UI over the keyguard from the background.
         */
        fun launchRearm(context: Context, source: CallSource) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
            val fullScreen = PendingIntent.getActivity(
                context, 3,
                com.autorecorder.app.recorder.ProjectionRearmActivity.intent(context, source),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            val notification = NotificationCompat.Builder(context, AutoRecorderApp.CHANNEL_CALL)
                .setSmallIcon(R.drawable.ic_record)
                .setContentTitle("Record incoming call?")
                .setContentText("Tap to grant screen capture and record ${source.displayName}")
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_CALL)
                .setFullScreenIntent(fullScreen, true)
                .setAutoCancel(true)
                .build()
            manager.notify(REARM_NOTIFICATION_ID, notification)
            AppLog.i("Rearm", "PROJECTION_DIALOG_SHOWN (full-screen intent posted for ${source.displayName})")
        }

        /** Stop the current recording (call ended). Background-safe. */
        fun stopRecording(context: Context) {
            val live = instance
            if (live != null) {
                live.stopFromExternal()
            } else {
                val intent = Intent(context, RecordingService::class.java).apply { action = ACTION_STOP }
                runCatching { context.startService(intent) }
            }
        }

        /** Tear the session down entirely (auto-record OFF / user stop). */
        fun disarm(context: Context) {
            val live = instance
            if (live != null) {
                live.disarmFromExternal()
            } else {
                val intent = Intent(context, RecordingService::class.java).apply { action = ACTION_DISARM }
                runCatching { context.startService(intent) }
            }
        }

        private fun startService(context: Context, intent: Intent) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }
    }
}
