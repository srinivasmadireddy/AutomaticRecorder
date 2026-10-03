package com.autorecorder.app.recorder

import android.content.Context
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.ImageReader
import android.media.MediaRecorder
import android.media.projection.MediaProjection
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.util.DisplayMetrics
import android.view.WindowManager
import com.autorecorder.app.model.RecordingResolution
import com.autorecorder.app.util.AppLog
import com.autorecorder.app.util.MediaUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Holds a screen-capture session that is "armed" once (after foreground consent)
 * and can record many times without re-prompting.
 *
 * KEY DESIGN — keep the projection continuously ACTIVE:
 *  - When armed, the single VirtualDisplay renders into a small throwaway
 *    ImageReader (frames are drained and discarded). This keeps the
 *    MediaProjection continuously "in use", so the system does NOT reclaim it
 *    while the device sits locked/idle (which was killing the session ~30s after
 *    each recording and breaking subsequent locked calls).
 *  - A recording is just a surface swap: point the live VirtualDisplay at the
 *    MediaRecorder's input surface, record, then point it back at the ImageReader.
 *    Because the display is already actively mirroring, frames flow immediately,
 *    and we never call createVirtualDisplay more than once (Android 14 forbids a
 *    second call on the same projection).
 *
 * Trade-off: capture runs continuously while armed (the recording indicator
 * stays on, as it must), which uses some battery. That is the cost of surviving
 * the lock screen.
 *
 * Platform honesty (unchanged): records on-screen video + local mic; cannot
 * capture another app's far-end audio on Android 10+, and the secure lock screen
 * itself is captured as black until the call UI is shown.
 */
class ScreenRecorder(
    private val context: Context
) {
    // Serializes startRecording/stopRecording so they can never overlap once the
    // blocking recorder work runs off the main thread.
    private val recorderMutex = Mutex()

    @Volatile private var projection: MediaProjection? = null
    @Volatile private var virtualDisplay: VirtualDisplay? = null
    @Volatile private var mediaRecorder: MediaRecorder? = null
    @Volatile private var keepAliveReader: ImageReader? = null
    private var readerThread: HandlerThread? = null
    @Volatile private var outputFile: File? = null
    /** Video-only temp file while audio is captured in a sidecar and muxed on stop. */
    @Volatile private var videoOnlyFile: File? = null
    @Volatile private var sidecarAudioFile: File? = null
    private var sidecarAudioCapture: SidecarAudioEncoder? = null
    /** True when audio was captured separately (playback or mic) and muxed into the final file. */
    @Volatile var usedSidecarAudioCapture: Boolean = false
        private set
    /** @deprecated use [usedSidecarAudioCapture]; kept for callers that only care about playback. */
    @Volatile var usedPlaybackAudioCapture: Boolean = false
        private set
    /** PCM peak from mic sidecar at stop (0 if unused). */
    @Volatile
    var lastSidecarCapturePeak: Int = 0
        private set
    @Volatile private var startTime: Long = 0L
    @Volatile private var encodeWidth: Int = 1280
    @Volatile private var encodeHeight: Int = 720
    @Volatile private var densityDpi: Int = 320

    @Volatile
    var lastStopSucceeded: Boolean = false
        private set

    /**
     * Invoked when the SYSTEM stops the projection out from under us (e.g. the
     * screen locks on OEMs that end capture at lock). Lets the owner update its
     * armed state so the UI doesn't keep showing "armed" for a dead session.
     * Not called for our own [release] during a normal disarm.
     */
    var onSessionLost: (() -> Unit)? = null

    val isArmed: Boolean get() = projection != null
    val isRecording: Boolean get() = mediaRecorder != null

    private val projectionCallback = object : MediaProjection.Callback() {
        override fun onStop() {
            AppLog.w("ScreenRecorder", "MEDIA_PROJECTION_ONSTOP ${System.currentTimeMillis()}")
            AppLog.w("ScreenRecorder", "MediaProjection stopped by system; releasing")
            runCatching { release() }
            onSessionLost?.invoke()
        }
    }

    /**
     * Arm the session: create the ONE virtual display, rendering into a small
     * ImageReader so the projection stays continuously active.
     */
    fun arm(projection: MediaProjection, resolution: RecordingResolution) {
        check(this.projection == null) { "Already armed" }
        this.projection = projection
        projection.registerCallback(projectionCallback, null)

        val metrics = screenMetrics()
        val (w, h) = fitResolution(resolution, metrics)
        encodeWidth = w
        encodeHeight = h
        densityDpi = metrics.densityDpi

        // Background thread drains the keep-alive frames so the producer never stalls.
        val thread = HandlerThread("keepalive-capture").apply { start() }
        readerThread = thread
        val handler = Handler(thread.looper)
        val reader = ImageReader.newInstance(w, h, PixelFormat.RGBA_8888, 2).apply {
            setOnImageAvailableListener({ r ->
                runCatching { r.acquireLatestImage()?.close() }
            }, handler)
        }
        keepAliveReader = reader

        virtualDisplay = projection.createVirtualDisplay(
            "AutoRecorderCapture",
            w, h, densityDpi,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
            reader.surface, // continuous keep-alive target
            null, null
        )
        current = this
        AppLog.i("ScreenRecorder", "Armed (${w}x$h), capture kept active. Waiting to record.")
    }

    // ---------------------------------------------------------------------------
    // EXPERIMENT ONLY — surface detach/reattach on screen off/on.
    // Tests whether detaching the VirtualDisplay surface before the screen finishes
    // turning off prevents the system from revoking the MediaProjection token.
    // Does NOT touch MediaRecorder, the projection lifecycle, or release().
    // ---------------------------------------------------------------------------

    /** Detach the display surface (idle keep-alive only; never mid-recording). */
    fun detachSurfaceForExperiment() {
        if (mediaRecorder != null) {
            AppLog.w("ScreenRecorder", "SURFACE_DETACH_SKIPPED (recording in progress)")
            return
        }
        val vd = virtualDisplay ?: return
        runCatching { vd.setSurface(null) }
            .onSuccess { AppLog.w("ScreenRecorder", "SURFACE_DETACHED_ON_SCREEN_OFF ${System.currentTimeMillis()}") }
            .onFailure { AppLog.e("ScreenRecorder", "SURFACE_DETACH_FAILED", it) }
    }

    /** Reattach the keep-alive surface (idle keep-alive only; never mid-recording). */
    fun reattachSurfaceForExperiment() {
        if (mediaRecorder != null) return
        val vd = virtualDisplay ?: return
        val reader = keepAliveReader ?: return
        runCatching { vd.setSurface(reader.surface) }
            .onSuccess { AppLog.w("ScreenRecorder", "SURFACE_REATTACHED_ON_SCREEN_ON ${System.currentTimeMillis()}") }
            .onFailure { AppLog.e("ScreenRecorder", "SURFACE_REATTACH_FAILED", it) }
    }

    /**
     * Begin a recording by pointing the live display at the recorder's surface.
     * All blocking MediaRecorder work (prepare/start) runs on Dispatchers.IO;
     * the operation is serialized with stopRecording via [recorderMutex].
     */
    suspend fun startRecording(output: File, bitrate: Int, recordAudio: Boolean) = recorderMutex.withLock {
        withContext(Dispatchers.IO) {
            val vd = virtualDisplay ?: error("Not armed")
            check(mediaRecorder == null) { "Already recording" }

            usedSidecarAudioCapture = false
            usedPlaybackAudioCapture = false
            sidecarAudioCapture?.release()
            sidecarAudioCapture = null
            sidecarAudioFile = null
            videoOnlyFile = null

            var useSidecarAudio = false
            var playbackCaptureBlocked = false
            if (recordAudio && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val proj = projection
                if (proj != null) {
                    val audioSidecar = File(output.parentFile, output.nameWithoutExtension + ".playback.m4a")
                    val capture = PlaybackAudioCapture(proj)
                    val playbackStarted = runCatching { capture.start(audioSidecar) }
                        .getOrElse { t ->
                            AppLog.w("ScreenRecorder", "Playback audio capture failed: ${t.message}")
                            capture.release()
                            false
                        }
                    if (playbackStarted) {
                        sidecarAudioCapture = capture
                        sidecarAudioFile = audioSidecar
                        useSidecarAudio = true
                        usedSidecarAudioCapture = true
                        usedPlaybackAudioCapture = true
                        AppLog.i("ScreenRecorder", "Using playback audio capture (VoIP/system mix)")
                    } else {
                        capture.release()
                        playbackCaptureBlocked = true
                    }
                }
            }

            // Playback capture blocked (typical Samsung): use video-only + parallel mic sidecar
            // (same idea as Cube ACR — audio-only path with VOICE_RECOGNITION / IN_COMMUNICATION).
            if (recordAudio && !useSidecarAudio && playbackCaptureBlocked) {
                val samsung = Build.MANUFACTURER.equals("samsung", ignoreCase = true)
                // Samsung + speaker in WhatsApp: avoid IN_COMMUNICATION routing; use plain mic bleed.
                if (!samsung) {
                    CallAudioRouteHelper.prepareForCallRecording(context)
                }
                val micSidecar = File(output.parentFile, output.nameWithoutExtension + ".mic.m4a")
                val micProfile = if (samsung) MicCaptureProfile.SpeakerBleed else MicCaptureProfile.VoipSoftware
                val mic = MicAudioCapture(context, micProfile)
                if (mic.start(micSidecar)) {
                    sidecarAudioCapture = mic
                    sidecarAudioFile = micSidecar
                    useSidecarAudio = true
                    usedSidecarAudioCapture = true
                    AppLog.i(
                        "ScreenRecorder",
                        "Using mic sidecar while screen records (playback capture blocked on this device)"
                    )
                } else {
                    mic.release()
                    AppLog.w("ScreenRecorder", "Mic sidecar unavailable; screen video will have no call audio")
                }
            }

            // Last resort: one MediaRecorder with mic + video (often silent on Samsung VoIP).
            val useEmbeddedCallAudio = recordAudio && !useSidecarAudio
            if (useEmbeddedCallAudio) {
                CallAudioRouteHelper.prepareForCallRecording(context)
                AppLog.i("ScreenRecorder", "Using embedded MediaRecorder audio")
            }

            val videoOut = if (useSidecarAudio) {
                File(output.parentFile, output.nameWithoutExtension + ".video-only.mp4").also { videoOnlyFile = it }
            } else {
                output
            }
            val recorder = if (useEmbeddedCallAudio) {
                createRecorderWithAudioSource()
            } else {
                createRecorder()
            }
            recorder.setVideoSource(MediaRecorder.VideoSource.SURFACE)
            recorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            recorder.setOutputFile(videoOut.absolutePath)
            recorder.setVideoEncoder(MediaRecorder.VideoEncoder.H264)
            recorder.setVideoSize(encodeWidth, encodeHeight)
            recorder.setVideoFrameRate(30)
            recorder.setVideoEncodingBitRate(bitrate)
            if (useEmbeddedCallAudio) {
                recorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                recorder.setAudioEncodingBitRate(128_000)
                recorder.setAudioSamplingRate(44_100)
            }
            recorder.prepare()

            // Redirect the already-active display from the keep-alive reader to the
            // recorder. Frames flow immediately because the display is already live.
            vd.setSurface(recorder.surface)
            recorder.start()

            mediaRecorder = recorder
            outputFile = output
            startTime = System.currentTimeMillis()
            lastStopSucceeded = false
            AppLog.i("ScreenRecorder", "Recording -> ${output.name}")
        }
    }

    /**
     * Stop recording, swap back to keep-alive, and stay armed. Returns elapsed ms.
     * Runs on Dispatchers.IO under NonCancellable so the encoder is always
     * finalized and released (no leak) even if the calling scope is cancelled;
     * serialized with startRecording via [recorderMutex].
     */
    suspend fun stopRecording(): Long = recorderMutex.withLock {
        withContext(NonCancellable + Dispatchers.IO) {
            val recorder = mediaRecorder ?: return@withContext 0L
            val elapsed = System.currentTimeMillis() - startTime

            lastStopSucceeded = runCatching { recorder.stop() }
                .onFailure { AppLog.e("ScreenRecorder", "recorder.stop() failed (file will be discarded)", it) }
                .isSuccess

            CallAudioRouteHelper.restore(context)
            val sidecar = sidecarAudioCapture
            val sidecarOk = runCatching { sidecar?.stop() == true }.getOrDefault(false)
            lastSidecarCapturePeak = (sidecar as? MicAudioCapture)?.lastSessionPeak ?: 0
            sidecar?.release()
            sidecarAudioCapture = null

            if (lastStopSucceeded && usedSidecarAudioCapture) {
                val videoPart = videoOnlyFile
                val audioPart = sidecarAudioFile
                val finalOut = outputFile
                AppLog.i(
                    "ScreenRecorder",
                    "Stop sidecar sidecarOk=$sidecarOk videoPart=${videoPart?.length()} audioPart=${audioPart?.length()}"
                )
                if (videoPart != null && audioPart != null && finalOut != null && sidecarOk) {
                    lastStopSucceeded = MediaUtils.muxVideoWithAudio(videoPart, audioPart, finalOut)
                    if (!lastStopSucceeded) {
                        AppLog.e("ScreenRecorder", "Mux sidecar audio into video failed")
                    }
                } else if (videoPart != null && finalOut != null) {
                    AppLog.w(
                        "ScreenRecorder",
                        "Sidecar audio missing; saving video-only (sidecarOk=$sidecarOk audioLen=${audioPart?.length()})"
                    )
                    lastStopSucceeded = runCatching {
                        if (finalOut.exists()) finalOut.delete()
                        videoPart.copyTo(finalOut, overwrite = true)
                        true
                    }.getOrDefault(false)
                }
                runCatching { videoPart?.delete() }
                runCatching { audioPart?.delete() }
                videoOnlyFile = null
                sidecarAudioFile = null
            }

            // Point the display back at the keep-alive reader so the projection stays
            // active for the next call, THEN release the recorder.
            runCatching { virtualDisplay?.setSurface(keepAliveReader?.surface) }
            runCatching { recorder.reset() }
            runCatching { recorder.release() }
            mediaRecorder = null

            outputFile?.let { MediaUtils.logRecordingProbe(it) }
            outputFile?.let { file ->
                val muxPeak = MediaUtils.measureDecodedAudioPeakFromFile(file)
                val sidecarPeak = lastSidecarCapturePeak
                val audible = muxPeak >= 800 || sidecarPeak >= 800
                if (!audible) {
                    AppLog.e(
                        "ScreenRecorder",
                        "CALL_AUDIO_LIKELY_SILENT ${file.name} muxPeak=$muxPeak sidecarPeak=$sidecarPeak"
                    )
                    if (MediaUtils.remuxVideoOnlyInPlace(file)) {
                        AppLog.i("ScreenRecorder", "Saved video-only (removed silent AAC track) -> ${file.name}")
                        MediaUtils.logRecordingProbe(file)
                    }
                } else if (sidecarPeak >= 800 && muxPeak < 800) {
                    AppLog.w(
                        "ScreenRecorder",
                        "Keeping muxed audio (sidecarPeak=$sidecarPeak, muxPeak=$muxPeak — heuristic underrun on MP4)"
                    )
                }
            }
            AppLog.i("ScreenRecorder", "Recording stopped (${elapsed}ms, ok=$lastStopSucceeded); still armed & active")
            elapsed
        }
    }

    /**
     * Fully tear down everything. Serialized with [startRecording]/[stopRecording]
     * via [recorderMutex] so teardown can never race an in-flight recorder op
     * (concurrent stop/release on the same MediaRecorder, or freeing the
     * VirtualDisplay / ImageReader while a recording is still using them). The
     * blocking teardown runs on Dispatchers.IO; the (non-coroutine) caller thread
     * waits for the lock, which is only contended in the rare teardown-during-
     * recording case (projection revoked mid-call, or destroy/disarm mid-record).
     */
    fun release(): Unit = runBlocking(Dispatchers.IO) {
        recorderMutex.withLock {
            runCatching { sidecarAudioCapture?.release() }
            sidecarAudioCapture = null
            runCatching { mediaRecorder?.let { it.stop(); it.reset(); it.release() } }
            mediaRecorder = null
            runCatching { videoOnlyFile?.delete() }
            runCatching { sidecarAudioFile?.delete() }
            videoOnlyFile = null
            sidecarAudioFile = null
            runCatching { virtualDisplay?.release() }
            virtualDisplay = null
            runCatching { keepAliveReader?.close() }
            keepAliveReader = null
            runCatching { readerThread?.quitSafely() }
            readerThread = null
            runCatching { projection?.unregisterCallback(projectionCallback) }
            runCatching { projection?.stop() }
            projection = null
            if (current === this@ScreenRecorder) current = null
            AppLog.i("ScreenRecorder", "Session released")
        }
    }

    companion object {
        /** The currently-armed instance, for the screen-off/on surface experiment. */
        @Volatile
        var current: ScreenRecorder? = null
            private set
    }

    fun currentFile(): File? = outputFile

    private fun createRecorder(): MediaRecorder =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) MediaRecorder(context)
        else @Suppress("DEPRECATION") MediaRecorder()

    /** Embedded call audio: VoIP-oriented sources first, then plain MIC. */
    private fun createRecorderWithAudioSource(): MediaRecorder {
        for (source in intArrayOf(
                MediaRecorder.AudioSource.VOICE_RECOGNITION,
                MediaRecorder.AudioSource.VOICE_COMMUNICATION,
                MediaRecorder.AudioSource.MIC
            )) {
            val mr = createRecorder()
            if (runCatching { mr.setAudioSource(source); true }.getOrElse {
                    AppLog.w("ScreenRecorder", "Audio source $source rejected: ${it.message}")
                    runCatching { mr.release() }
                    false
                }
            ) {
                return mr
            }
        }
        error("No usable audio source")
    }

    private fun screenMetrics(): DisplayMetrics {
        val wm = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val metrics = DisplayMetrics()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val bounds = wm.currentWindowMetrics.bounds
            metrics.widthPixels = bounds.width()
            metrics.heightPixels = bounds.height()
            metrics.densityDpi = context.resources.configuration.densityDpi
        } else {
            @Suppress("DEPRECATION")
            wm.defaultDisplay.getRealMetrics(metrics)
        }
        return metrics
    }

    private fun fitResolution(resolution: RecordingResolution, metrics: DisplayMetrics): Pair<Int, Int> {
        val screenRatio = metrics.widthPixels.toFloat() / metrics.heightPixels.toFloat()
        val targetHeight = resolution.height
        var targetWidth = (targetHeight * screenRatio).toInt()
        if (targetWidth % 2 != 0) targetWidth += 1
        val evenHeight = if (targetHeight % 2 != 0) targetHeight + 1 else targetHeight
        return targetWidth to evenHeight
    }
}
