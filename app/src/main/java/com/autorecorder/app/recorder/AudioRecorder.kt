package com.autorecorder.app.recorder

import android.content.Context
import android.media.MediaRecorder
import android.os.Build
import com.autorecorder.app.util.AppLog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Mic-only audio recorder used as the automatic fallback when screen capture is
 * unavailable (MediaProjection revoked, screen locked, vendor restriction, video
 * recorder failure). It records the device microphone to an AAC/.m4a file so a
 * call is never lost entirely.
 *
 * PLATFORM LIMITATION (surfaced to the user in the UI): on Android 10+ a normal
 * app cannot capture the *far-end* call audio stream. This records the local
 * microphone only -- your side of the call plus whatever the speaker plays aloud.
 * It never taps a protected/blocked audio source.
 *
 * THREADING: all blocking MediaRecorder work (prepare/start/stop/reset/release)
 * runs on [Dispatchers.IO]; [start] and [stop] are suspend and serialized by a
 * Mutex so a start and a stop can never overlap (they used to be serialized only
 * by both running on the main thread). [stop] runs under NonCancellable so an
 * in-flight finalize always completes and never leaks a recorder even if the
 * calling scope is cancelled. Fields shared across threads are @Volatile.
 */
class AudioRecorder(private val context: Context) {

    // Serializes start/stop so they can never run concurrently once off the main thread.
    private val opMutex = Mutex()

    @Volatile private var recorder: MediaRecorder? = null
    @Volatile private var outputFile: File? = null
    @Volatile private var startedAtMillis: Long = 0L

    /** True after [stop] if the encoder finalized the file cleanly. */
    @Volatile
    var lastStopSucceeded: Boolean = false
        private set

    val isRecording: Boolean get() = recorder != null

    fun currentFile(): File? = outputFile

    /**
     * Start recording to [output]. Tries VOICE_COMMUNICATION first (tuned for
     * calls), then falls back to the plain MIC source. Returns true on success.
     * Runs entirely on Dispatchers.IO.
     */
    suspend fun start(output: File): Boolean = opMutex.withLock {
        withContext(Dispatchers.IO) {
            if (recorder != null) {
                AppLog.w("AudioRecorder", "start ignored; already recording")
                return@withContext true
            }
            // Prefer VOICE_COMMUNICATION; some devices reject it, so fall back to MIC.
            for (source in intArrayOf(MediaRecorder.AudioSource.VOICE_COMMUNICATION, MediaRecorder.AudioSource.MIC)) {
                if (tryStart(output, source)) {
                    outputFile = output
                    startedAtMillis = System.currentTimeMillis()
                    lastStopSucceeded = false
                    AppLog.i("AudioRecorder", "Recording started off-main (source=$source) -> ${output.name}")
                    return@withContext true
                }
            }
            AppLog.e("AudioRecorder", "Failed to start audio recorder with any source")
            false
        }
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

    /**
     * Stop recording. Returns the elapsed duration in ms (0 if never started).
     * Runs on Dispatchers.IO under NonCancellable so teardown always completes.
     */
    suspend fun stop(): Long = opMutex.withLock {
        withContext(NonCancellable + Dispatchers.IO) {
            val mr = recorder ?: return@withContext 0L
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
            duration
        }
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
