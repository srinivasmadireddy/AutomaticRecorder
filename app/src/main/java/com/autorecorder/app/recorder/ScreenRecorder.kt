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

            val recorder = createRecorder()
            if (recordAudio) recorder.setAudioSource(MediaRecorder.AudioSource.MIC)
            recorder.setVideoSource(MediaRecorder.VideoSource.SURFACE)
            recorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            recorder.setOutputFile(output.absolutePath)
            recorder.setVideoEncoder(MediaRecorder.VideoEncoder.H264)
            recorder.setVideoSize(encodeWidth, encodeHeight)
            recorder.setVideoFrameRate(30)
            recorder.setVideoEncodingBitRate(bitrate)
            if (recordAudio) {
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
            // Point the display back at the keep-alive reader so the projection stays
            // active for the next call, THEN release the recorder.
            runCatching { virtualDisplay?.setSurface(keepAliveReader?.surface) }
            runCatching { recorder.reset() }
            runCatching { recorder.release() }
            mediaRecorder = null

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
            runCatching { mediaRecorder?.let { it.stop(); it.reset(); it.release() } }
            mediaRecorder = null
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
