package com.autorecorder.app.recorder

import android.content.Context
import android.media.MediaRecorder
import android.os.Build
import com.autorecorder.app.util.AppLog
import java.io.File

/**
 * Mic-only audio recorder used as the automatic fallback when screen capture is
 * unavailable (MediaProjection revoked, screen locked, vendor restriction, video
 * recorder failure). It records the device microphone to an AAC/.m4a file so a
 * call is never lost entirely.
 *
 * PLATFORM LIMITATION (surfaced to the user in the UI): on Android 10+ a normal
 * app cannot capture the *far-end* call audio stream. This records the local
 * microphone only — your side of the call plus whatever the speaker plays aloud.
 * It never taps a protected/blocked audio source.
 */
class AudioRecorder(private val context: Context) {

    private var recorder: MediaRecorder? = null
    private var outputFile: File? = null
    private var startedAtMillis: Long = 0L

    /** True after [stop] if the encoder finalized the file cleanly. */
    var lastStopSucceeded: Boolean = false
        private set

    val isRecording: Boolean get() = recorder != null

    fun currentFile(): File? = outputFile

    /**
     * Start recording to [output]. Tries VOICE_COMMUNICATION first (tuned for
     * calls), then falls back to the plain MIC source. Returns true on success.
     */
    fun start(output: File): Boolean {
        if (recorder != null) {
            AppLog.w("AudioRecorder", "start ignored; already recording")
            return true
        }
        // Prefer VOICE_COMMUNICATION; some devices reject it, so fall back to MIC.
        for (source in intArrayOf(MediaRecorder.AudioSource.VOICE_COMMUNICATION, MediaRecorder.AudioSource.MIC)) {
            if (tryStart(output, source)) {
                outputFile = output
                startedAtMillis = System.currentTimeMillis()
                lastStopSucceeded = false
                AppLog.i("AudioRecorder", "Recording started (source=$source) -> ${output.name}")
                return true
            }
        }
        AppLog.e("AudioRecorder", "Failed to start audio recorder with any source")
        return false
    }

    private fun tryStart(output: File, audioSource: Int): Boolean {
        val mr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(context)
        } else {
            @Suppress("DEPRECATION") MediaRecorder()
        }
        return try {
            mr.setAudioSource(audioSource)
            mr.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            mr.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            mr.setAudioEncodingBitRate(128_000)
            mr.setAudioSamplingRate(44_100)
            mr.setOutputFile(output.absolutePath)
            mr.prepare()
            mr.start()
            recorder = mr
            true
        } catch (t: Throwable) {
            AppLog.w("AudioRecorder", "Audio source $audioSource failed: ${t.message}")
            runCatching { mr.reset() }
            runCatching { mr.release() }
            false
        }
    }

    /** Stop recording. Returns the elapsed duration in ms (0 if never started). */
    fun stop(): Long {
        val mr = recorder ?: return 0L
        val duration = System.currentTimeMillis() - startedAtMillis
        lastStopSucceeded = try {
            mr.stop()
            true
        } catch (t: Throwable) {
            // stop() throws if it was stopped almost immediately / no valid data.
            AppLog.w("AudioRecorder", "stop() failed: ${t.message}")
            false
        } finally {
            runCatching { mr.reset() }
            runCatching { mr.release() }
            recorder = null
        }
        return duration
    }

    /** Release without finalizing (teardown/error path). */
    fun release() {
        recorder?.let {
            runCatching { it.reset() }
            runCatching { it.release() }
        }
        recorder = null
    }
}
