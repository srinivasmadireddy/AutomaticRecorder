package com.autorecorder.app.recorder

import android.content.Context
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.MediaRecorder
import android.media.projection.MediaProjection
import android.os.Build
import android.util.DisplayMetrics
import android.view.WindowManager
import com.autorecorder.app.model.RecordingResolution
import com.autorecorder.app.util.AppLog
import java.io.File

/**
 * Holds a screen-capture session that is "armed" once (after the user grants
 * MediaProjection consent in the foreground) and can then record many times
 * without re-prompting.
 *
 * Design (important — this is what makes recordings valid AND compliant):
 *  - The MediaProjection is created once and kept alive while armed, so calls
 *    detected in the background record without a new consent dialog.
 *  - The VirtualDisplay is also created only ONCE — bound to the first
 *    recording's real input surface so mirroring starts immediately (creating
 *    it with a null surface delivered no frames on some devices). Android 14
 *    throws a SecurityException if createVirtualDisplay is called more than once
 *    on the same projection, so subsequent recordings REUSE that display and
 *    just retarget its output surface via setSurface().
 *  - stop() is called with the surface still attached, THEN the surface is
 *    detached from the still-alive display. Detaching before stop corrupts the
 *    file; releasing the display would break the next recording.
 *
 * Platform honesty (unchanged): records the on-screen video plus the local mic.
 * It cannot capture another VoIP app's far-end audio stream on Android 10+.
 */
class ScreenRecorder(
    private val context: Context
) {
    private var projection: MediaProjection? = null
    private var virtualDisplay: VirtualDisplay? = null
    private var mediaRecorder: MediaRecorder? = null
    private var outputFile: File? = null
    private var startTime: Long = 0L
    private var encodeWidth: Int = 1280
    private var encodeHeight: Int = 720
    private var densityDpi: Int = 320

    /** True if the last stopRecording() finalized a valid file. */
    var lastStopSucceeded: Boolean = false
        private set

    val isArmed: Boolean get() = projection != null
    val isRecording: Boolean get() = mediaRecorder != null

    private val projectionCallback = object : MediaProjection.Callback() {
        override fun onStop() {
            AppLog.w("ScreenRecorder", "MediaProjection stopped by system; releasing")
            runCatching { release() }
        }
    }

    /** Arm the session: hold the projection and compute the encode size. */
    fun arm(projection: MediaProjection, resolution: RecordingResolution) {
        check(this.projection == null) { "Already armed" }
        this.projection = projection
        // Android 14+ requires a registered callback before createVirtualDisplay.
        projection.registerCallback(projectionCallback, null)

        val metrics = screenMetrics()
        val (w, h) = fitResolution(resolution, metrics)
        encodeWidth = w
        encodeHeight = h
        densityDpi = metrics.densityDpi
        AppLog.i("ScreenRecorder", "Armed (${w}x$h). Waiting to record.")
    }

    /** Begin a recording using the armed projection with a fresh virtual display. */
    fun startRecording(output: File, bitrate: Int, recordAudio: Boolean) {
        val proj = projection ?: error("Not armed")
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

        val existing = virtualDisplay
        if (existing == null) {
            // FIRST recording of this armed session: create the ONE virtual
            // display, bound to a real surface so mirroring starts immediately.
            virtualDisplay = proj.createVirtualDisplay(
                "AutoRecorderCapture",
                encodeWidth, encodeHeight, densityDpi,
                DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
                recorder.surface,
                null, null
            )
        } else {
            // SUBSEQUENT recordings: Android 14 forbids a second
            // createVirtualDisplay on the same projection, so we reuse the live
            // display and just retarget its output to this recording's surface.
            existing.setSurface(recorder.surface)
        }

        recorder.start()
        mediaRecorder = recorder
        outputFile = output
        startTime = System.currentTimeMillis()
        lastStopSucceeded = false
        AppLog.i("ScreenRecorder", "Recording -> ${output.name}")
    }

    /**
     * Stop the current recording but stay armed. Returns elapsed ms. Sets
     * [lastStopSucceeded] so the caller can discard a corrupt file.
     */
    fun stopRecording(): Long {
        val recorder = mediaRecorder ?: return 0L
        val elapsed = System.currentTimeMillis() - startTime

        // Stop FIRST, while the surface is still attached, so the muxer can
        // finalize the file. Then detach the surface from the (still-alive)
        // virtual display so it stops feeding frames until the next recording.
        // The virtual display and projection are intentionally KEPT so the
        // session stays armed — Android 14 forbids creating a second display.
        lastStopSucceeded = runCatching { recorder.stop() }
            .onFailure { AppLog.e("ScreenRecorder", "recorder.stop() failed (file will be discarded)", it) }
            .isSuccess
        runCatching { virtualDisplay?.setSurface(null) }
        runCatching { recorder.reset() }
        runCatching { recorder.release() }
        mediaRecorder = null

        AppLog.i("ScreenRecorder", "Recording stopped (${elapsed}ms, ok=$lastStopSucceeded); still armed")
        return elapsed
    }

    /** Fully tear down: stop any recording, release the display and projection. */
    fun release() {
        runCatching { mediaRecorder?.let { it.stop(); it.reset(); it.release() } }
        mediaRecorder = null
        runCatching { virtualDisplay?.release() }
        virtualDisplay = null
        runCatching { projection?.unregisterCallback(projectionCallback) }
        runCatching { projection?.stop() }
        projection = null
        AppLog.i("ScreenRecorder", "Session released")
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
