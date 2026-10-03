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
import com.autorecorder.app.BuildConfig
import com.autorecorder.app.R
import com.autorecorder.app.database.RecordingEntity
import com.autorecorder.app.model.CallSource
import com.autorecorder.app.model.RecordingState
import com.autorecorder.app.model.RecordingType
import com.autorecorder.app.model.isVoipApp
import com.autorecorder.app.detection.ActiveCall
import com.autorecorder.app.recorder.AudioRecorder
import com.autorecorder.app.recorder.CallAudioRouteHelper
import com.autorecorder.app.recorder.MicAudioCapture
import com.autorecorder.app.recorder.MicCaptureProfile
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
import com.autorecorder.app.helper.AudioHelperClient
import com.autorecorder.app.helper.DelegatedRecordingSession
import com.autorecorder.app.helper.HelperRecordingNotifier
import androidx.core.content.ContextCompat
import java.util.UUID
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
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
    /** Cube-style VoIP audio-only path (audioAcr product flavor). */
    private var voipMicCapture: MicAudioCapture? = null
    private var voipOutputFile: File? = null
    private var voipStartedAtMillis: Long = 0L
    /** Set when the main app remote-starts VoIP capture on the helper APK. */
    private var remoteControlSessionId: String? = null
    private var remoteCallerName: String? = null
    private var remotePhoneNumber: String? = null
    private var activeSource: CallSource = CallSource.MANUAL
    private var persistentArmed: Boolean = false
    private var wakeLock: PowerManager.WakeLock? = null
    /** Set when VoIP is identified over a mistaken PHONE telephony start (Samsung race). */
    @Volatile private var phoneCaptureSuperseded: Boolean = false

    // DIAGNOSTIC ONLY — runtime receiver for screen on/off/user-present events.
    private var screenStateReceiver: ScreenStateReceiver? = null

    val armed: Boolean get() = recorder?.isArmed == true
    private val recording: Boolean get() =
        recorder?.isRecording == true || voipMicCapture != null || DelegatedRecordingSession.active
    /** True when encoder/mic capture is active (delegation alone does not block a companion screen start). */
    private val localCaptureActive: Boolean get() =
        recorder?.isRecording == true || voipMicCapture != null || audioRecording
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
        runCatching { voipMicCapture?.release() }
        recorder = null
        audioRecorder = null
        voipMicCapture = null
        voipOutputFile = null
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
            ACTION_STOP -> handleStop(discardOutput = false)
            ACTION_STOP_DISCARD -> handleStop(discardOutput = true)
            ACTION_DISARM -> handleDisarm()
            ACTION_VOIP_REMOTE_START -> handleVoipRemoteStart(intent)
            ACTION_VOIP_REMOTE_STOP -> handleVoipRemoteStop(intent)
            else -> AppLog.w("RecordingService", "Unknown action: ${intent?.action}")
        }
        return START_NOT_STICKY
    }

    // --- Public entry points callable from a background context (service is FGS) ---

    fun recordFromExternal(source: CallSource) = handleRecord(source, oneShot = false)

    /** Screen-only capture alongside helper-delegated VoIP audio (no main-app mic). */
    fun recordCompanionScreenFromExternal(source: CallSource) =
        handleRecord(source, oneShot = false, recordScreenAudio = false)
    fun stopFromExternal() = handleStop(discardOutput = false)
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

    private fun handleRecord(source: CallSource, oneShot: Boolean, recordScreenAudio: Boolean = true) {
        if (localCaptureActive) {
            AppLog.w("RecordingService", "Record ignored; already recording")
            return
        }
        if (source == CallSource.PHONE) {
            phoneCaptureSuperseded = false
        }
        startForegroundInternal(recording = true, source = source)
        acquireWakeLock()
        activeSource = source
        lifecycleScope.launch {
            try {
                if (source == CallSource.PHONE && phoneCaptureSuperseded) {
                    AppLog.i("RecordingService", "Phone capture aborted; VoIP took over")
                    releaseWakeLock()
                    stopIfIdle()
                    return@launch
                }
                val settings = settingsRepository.settings.first()

                // audioAcr flavor: WhatsApp/VoIP without MediaProjection (Cube-like).
                if (BuildConfig.VOIP_AUDIO_ONLY && source.isVoipApp &&
                    settings.recordMicrophone && PermissionUtils.hasMicrophone(this@RecordingService)
                ) {
                    if (startVoipAudioOnly(source)) {
                        return@launch
                    }
                    AppLog.w("RecordingService", "VoIP audio-only start failed; falling back to screen path")
                }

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
                if (source == CallSource.PHONE && phoneCaptureSuperseded) {
                    AppLog.i("RecordingService", "Phone capture aborted before encoder start (VoIP takeover)")
                    releaseWakeLock()
                    stopIfIdle()
                    return@launch
                }
                val recordAudio = recordScreenAudio &&
                    settings.recordMicrophone &&
                    PermissionUtils.hasMicrophone(this@RecordingService)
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
                    handleStop(discardOutput = false)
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

    /**
     * Record VoIP calls with mic only (no screen capture). Used by the [audioAcr]
     * product flavor so WhatsApp does not compete with MediaProjection for the mic.
     */
    private suspend fun startVoipAudioOnly(
        source: CallSource,
        remoteSessionId: String? = null,
        callerName: String? = null,
        phoneNumber: String? = null,
        startedAtMillis: Long = System.currentTimeMillis()
    ): Boolean {
        if (voipMicCapture != null || recorder?.isRecording == true) return true
        if (!startForegroundAudio(source)) {
            AppLog.w("RecordingService", "VoIP audio-only blocked (foreground mic service)")
            return false
        }
        acquireWakeLock()
        activeSource = source
        remoteControlSessionId = remoteSessionId
        remoteCallerName = callerName
        remotePhoneNumber = phoneNumber
        CallAudioRouteHelper.prepareForCallRecording(this)
        val outputFile = File(MediaUtils.recordingsDir(this), MediaUtils.newAudioFileName(source))
        val capture = MicAudioCapture(this, MicCaptureProfile.VoipSoftware)
        if (!capture.start(outputFile)) {
            capture.release()
            CallAudioRouteHelper.restore(this)
            remoteControlSessionId = null
            releaseWakeLock()
            stopIfIdle()
            return false
        }
        voipMicCapture = capture
        voipOutputFile = outputFile
        voipStartedAtMillis = startedAtMillis
        _state.value = RecordingState.Recording(
            source = source,
            startedAtMillis = voipStartedAtMillis,
            outputPath = outputFile.absolutePath
        )
        logState("VOIP_AUDIO_ONLY_STARTED")
        val label = if (remoteSessionId != null) "remote session $remoteSessionId" else "local"
        repository.logActivity("VOIP_AUDIO", "Recording ${source.displayName} (audio-only, $label)")
        AppLog.i("RecordingService", "VoIP audio-only -> ${outputFile.name}")
        return true
    }

    private fun handleVoipRemoteStart(intent: Intent?) {
        if (!BuildConfig.IS_HELPER_APP) return
        val sessionId = intent?.getStringExtra(com.autorecorder.app.helper.AudioHelperContract.EXTRA_SESSION_ID)
        val sourceName = intent?.getStringExtra(com.autorecorder.app.helper.AudioHelperContract.EXTRA_SOURCE)
        val source = sourceName?.let { runCatching { CallSource.valueOf(it) }.getOrNull() } ?: return
        val callerName = intent.getStringExtra(com.autorecorder.app.helper.AudioHelperContract.EXTRA_CALLER_NAME)
        val phoneNumber = intent.getStringExtra(com.autorecorder.app.helper.AudioHelperContract.EXTRA_PHONE_NUMBER)
        val startedAt = intent.getLongExtra(
            com.autorecorder.app.helper.AudioHelperContract.EXTRA_STARTED_AT_MILLIS,
            System.currentTimeMillis()
        )
        // startForegroundService() deadline: promote before any async mic setup.
        if (!startForegroundAudio(source)) {
            AppLog.w("RecordingService", "Remote VoIP start blocked (foreground mic service)")
            stopIfIdle()
            return
        }
        lifecycleScope.launch {
            startVoipAudioOnly(
                source = source,
                remoteSessionId = sessionId,
                callerName = callerName,
                phoneNumber = phoneNumber,
                startedAtMillis = startedAt
            )
        }
    }

    private fun handleVoipRemoteStop(intent: Intent?) {
        if (!BuildConfig.IS_HELPER_APP) return
        val sessionId = intent?.getStringExtra(com.autorecorder.app.helper.AudioHelperContract.EXTRA_SESSION_ID)
        if (sessionId != null && remoteControlSessionId != null && sessionId != remoteControlSessionId) {
            AppLog.w("RecordingService", "Remote stop ignored; session mismatch")
            stopIfIdle()
            return
        }
        startForegroundAudio(activeSource)
        handleStop(discardOutput = false)
    }

    private fun hasMisclassifiedPhoneCapture(): Boolean {
        if (DelegatedRecordingSession.active) return false
        if (activeSource != CallSource.PHONE) return false
        return recording || audioRecording || recorder != null
    }

    suspend fun discardMisclassifiedPhoneCaptureAndAwait() {
        phoneCaptureSuperseded = true
        if (!hasMisclassifiedPhoneCapture()) return
        suspendCancellableCoroutine { cont ->
            lifecycleScope.launch {
                try {
                    performStop(discardOutput = true)
                } finally {
                    cont.resume(Unit)
                }
            }
        }
    }

    private fun handleStop(discardOutput: Boolean) {
        if (DelegatedRecordingSession.active && !BuildConfig.IS_HELPER_APP) {
            lifecycleScope.launch {
                if (recorder?.isRecording == true) {
                    stopCompanionScreenForHelperMux()
                }
                val sessionId = DelegatedRecordingSession.sessionId
                if (sessionId != null) {
                    AudioHelperClient.stopVoipRecording(this@RecordingService, sessionId)
                    repository.logActivity("HELPER_STOP", "Stopped Audio Helper session")
                }
                // UI must not wait for HELPER_COMPLETE; import finishes asynchronously.
                onDelegatedRecordingFinished()
            }
            return
        }
        if (discardOutput) {
            lifecycleScope.launch { performStop(discardOutput = true) }
            return
        }
        logState("RECORDING_STOPPING")
        lifecycleScope.launch { performStop(discardOutput = false) }
    }

    /** Stops main-app screen capture and keeps the file for helper-audio mux on import. */
    private suspend fun stopCompanionScreenForHelperMux() {
        val activeVideo = recorder ?: return
        if (!activeVideo.isRecording) return
        logState("RECORDING_STOPPING")
        try {
            val durationMillis = activeVideo.stopRecording()
            val file = activeVideo.currentFile()
            when {
                !activeVideo.lastStopSucceeded -> {
                    AppLog.w("RecordingService", "Companion screen discard (encoder stop failed)")
                    file?.let { runCatching { it.delete() } }
                }
                file != null && file.exists() && file.length() > 0 -> {
                    DelegatedRecordingSession.companionVideoPath = file.absolutePath
                    DelegatedRecordingSession.companionVideoDurationMs = durationMillis
                    AppLog.i(
                        "RecordingService",
                        "Companion screen saved for mux (${file.name}, ${durationMillis}ms)"
                    )
                }
                else -> AppLog.w("RecordingService", "Companion screen missing/empty")
            }
        } catch (t: Throwable) {
            AppLog.e("RecordingService", "Companion screen stop failed", t)
        } finally {
            releaseWakeLock()
            if (persistentArmed && recorder?.isArmed == true) {
                startForegroundInternal(recording = DelegatedRecordingSession.active)
            }
        }
    }

    private suspend fun performStop(discardOutput: Boolean) {
        val activeVideo = recorder
        val activeAudio = audioRecorder
        if (!discardOutput) logState("RECORDING_STOPPING")
        try {
            when {
                // A screen recording is in progress → stop & finalize it as VIDEO.
                activeVideo != null && activeVideo.isRecording -> {
                    val durationMillis = activeVideo.stopRecording()
                    val file = activeVideo.currentFile()
                    when {
                        discardOutput -> {
                            AppLog.i("RecordingService", "Discarding mistaken phone capture (${file?.name})")
                            file?.let { f ->
                                val dir = f.parentFile
                                val base = f.nameWithoutExtension
                                runCatching { f.delete() }
                                if (dir != null) {
                                    runCatching { File(dir, "$base.mic.m4a").delete() }
                                    runCatching { File(dir, "$base.video-only.mp4").delete() }
                                }
                            }
                        }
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
                        discardOutput -> file?.let { runCatching { it.delete() } }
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
                voipMicCapture != null -> {
                        val capture = voipMicCapture
                        val file = voipOutputFile
                        val peak = capture?.lastSessionPeak ?: 0
                        val durationMillis = System.currentTimeMillis() - voipStartedAtMillis
                        val remoteSession = remoteControlSessionId
                        val ok = runCatching { capture?.stop() == true }.getOrDefault(false)
                        capture?.release()
                        CallAudioRouteHelper.restore(this@RecordingService)
                        voipMicCapture = null
                        voipOutputFile = null
                        when {
                            !ok -> {
                                AppLog.w("RecordingService", "Discarding VoIP audio (stop failed)")
                                file?.let { runCatching { it.delete() } }
                            }
                            file != null && file.exists() && file.length() > 0 && remoteSession != null -> {
                                AppLog.i("RecordingService", "VoIP remote complete peak=$peak -> ${file.name}")
                                HelperRecordingNotifier.notifyMainAppRecordingComplete(
                                    context = this@RecordingService,
                                    sessionId = remoteSession,
                                    source = activeSource,
                                    file = file,
                                    durationMillis = durationMillis,
                                    sessionPeak = peak,
                                    callerName = remoteCallerName,
                                    phoneNumber = remotePhoneNumber,
                                    startedAtMillis = voipStartedAtMillis
                                )
                            }
                            file != null && file.exists() && file.length() > 0 -> {
                                AppLog.i("RecordingService", "VoIP audio saved peak=$peak -> ${file.name}")
                                finalizeRecording(file, durationMillis, activeSource, RecordingType.AUDIO)
                            }
                            else -> AppLog.w("RecordingService", "VoIP audio output missing/empty")
                        }
                        remoteControlSessionId = null
                        remoteCallerName = null
                        remotePhoneNumber = null
                    }
                discardOutput && activeVideo != null && !activeVideo.isRecording -> {
                    AppLog.i("RecordingService", "Discarding in-progress phone capture setup")
                    runCatching { activeVideo.stopRecording() }
                    activeVideo.currentFile()?.let { f ->
                        val dir = f.parentFile
                        val base = f.nameWithoutExtension
                        runCatching { f.delete() }
                        if (dir != null) {
                            runCatching { File(dir, "$base.mic.m4a").delete() }
                            runCatching { File(dir, "$base.video-only.mp4").delete() }
                        }
                    }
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
            } else if (!discardOutput) {
                handleDisarm()
            } else if (recorder?.isArmed == true) {
                startForegroundInternal(recording = false)
            } else {
                handleDisarm()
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
        runCatching { voipMicCapture?.release() }
        recorder = null
        audioRecorder = null
        voipMicCapture = null
        voipOutputFile = null
        persistentArmed = false
        armedState.value = false
        _state.value = RecordingState.Idle
        ProjectionToken.clear()
        stopForegroundCompat()
        stopSelf()
        lifecycleScope.launch { repository.logActivity("DISARMED", "Recording session ended") }
    }

    private fun resolvePersistedCallSource(file: File, active: CallSource): CallSource {
        ActiveCall.source?.takeIf { it != CallSource.MANUAL }?.let { return it }
        if (active.isVoipApp) return active
        val haystack = file.name.lowercase()
        CallSource.entries
            .filter { it != CallSource.MANUAL && it != CallSource.PHONE }
            .firstOrNull { haystack.contains("_${it.name.lowercase()}_") }
            ?.let { return it }
        if (active == CallSource.PHONE && ActiveCall.voipSignalSeen) {
            AppLog.w("RecordingService", "Saving phone-tagged file but VoIP was detected; keeping Phone label")
        }
        return active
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
        val resolvedSource = resolvePersistedCallSource(file, source)
        val displayName = when {
            resolvedSource.isVoipApp && !callerName.isNullOrBlank() -> callerName
            else -> callerName ?: phoneNumber ?: resolvedSource.displayName
        }
        val micGranted = PermissionUtils.hasMicrophone(this)
        val audible = when {
            !isVideo -> MediaUtils.recordingHasAudibleAudio(file, minPeakAmplitude = 500)
            !settings.recordMicrophone || !micGranted -> false
            else -> MediaUtils.recordingHasAudibleAudio(file)
        }

        val entity = RecordingEntity(
            title = file.nameWithoutExtension,
            filePath = file.absolutePath,
            thumbnailPath = thumbnail?.absolutePath,
            createdAtMillis = System.currentTimeMillis(),
            durationMillis = durationMillis,
            sizeBytes = file.length(),
            sourceName = resolvedSource.displayName,
            resolutionLabel = if (isVideo) settings.resolution.label else "Audio",
            hasAudio = audible,
            displayName = displayName,
            contactName = callerName,
            phoneNumber = phoneNumber,
            contactPhotoUri = ActiveCall.contactPhotoUri,
            recordingType = type.name,
            callDirection = ActiveCall.direction.name,
            favorite = false,
            videoAvailable = isVideo,
            audioAvailable = audible,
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
        /** Stop and delete in-progress output (VoIP misclassified as phone). */
        const val ACTION_STOP_DISCARD = "com.autorecorder.app.action.STOP_DISCARD"
        const val ACTION_DISARM = "com.autorecorder.app.action.DISARM"
        /** Helper APK only: remote start/stop from [com.autorecorder.app.helper.AudioHelperControlService]. */
        const val ACTION_VOIP_REMOTE_START = "com.autorecorder.app.action.VOIP_REMOTE_START"
        const val ACTION_VOIP_REMOTE_STOP = "com.autorecorder.app.action.VOIP_REMOTE_STOP"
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
            if (BuildConfig.IS_HELPER_APP) return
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

        /** Await teardown of a mistaken phone capture before starting delegated VoIP. */
        suspend fun discardMisclassifiedPhoneCapture(context: Context) {
            instance?.discardMisclassifiedPhoneCaptureAndAwait()
        }

        /** Stop the current recording (call ended). Background-safe. */
        fun stopRecording(context: Context) {
            val live = instance
            if (live != null) {
                live.stopFromExternal()
            } else if (DelegatedRecordingSession.active && !BuildConfig.IS_HELPER_APP) {
                DelegatedRecordingSession.sessionId?.let { AudioHelperClient.stopVoipRecording(context, it) }
                onDelegatedRecordingFinished()
            } else {
                val intent = Intent(context, RecordingService::class.java).apply { action = ACTION_STOP }
                runCatching { context.startService(intent) }
            }
        }

        /**
         * Main app: start VoIP capture in the Audio Helper (no MediaProjection on main).
         * Returns false if the helper is missing or refuses to start.
         */
        fun startDelegatedVoip(context: Context, source: CallSource): Boolean {
            if (BuildConfig.IS_HELPER_APP) return false
            if (DelegatedRecordingSession.active) return true
            val sessionId = UUID.randomUUID().toString()
            val startedAt = System.currentTimeMillis()
            DelegatedRecordingSession.begin(
                sessionId = sessionId,
                source = source,
                callerName = ActiveCall.callerName,
                phoneNumber = ActiveCall.phoneNumber,
                startedAtMillis = startedAt
            )
            val ok = AudioHelperClient.startVoipRecording(
                context = context,
                sessionId = sessionId,
                source = source,
                callerName = ActiveCall.callerName,
                phoneNumber = ActiveCall.phoneNumber,
                startedAtMillis = startedAt
            )
            if (!ok) {
                DelegatedRecordingSession.clear()
                return false
            }
            _state.value = RecordingState.Recording(
                source = source,
                startedAtMillis = startedAt,
                outputPath = "helper:$sessionId"
            )
            val live = instance
            if (live != null && live.armed) {
                live.recordCompanionScreenFromExternal(source)
                AppLog.i("RecordingService", "Companion screen capture started with helper VoIP audio")
            }
            return true
        }

        fun onDelegatedRecordingFinished() {
            _state.value = RecordingState.Idle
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
