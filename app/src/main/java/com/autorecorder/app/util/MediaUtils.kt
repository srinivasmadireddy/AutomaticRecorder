package com.autorecorder.app.util

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import com.autorecorder.app.model.CallSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

/** File-system and media helpers for recordings, kept off the main thread. */
object MediaUtils {

    private val FILE_STAMP = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US)

    /** App-private recordings directory (scoped storage, no permission needed). */
    fun recordingsDir(context: Context): File {
        val dir = File(context.getExternalFilesDir(null), "recordings")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun thumbnailsDir(context: Context): File {
        val dir = File(context.getExternalFilesDir(null), "thumbnails")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun newFileName(source: CallSource): String {
        val stamp = FILE_STAMP.format(Date())
        val tag = source.name.lowercase(Locale.US)
        return "rec_${tag}_$stamp.mp4"
    }

    /** File name for a mic-only fallback recording (.m4a / AAC in an MP4 container). */
    fun newAudioFileName(source: CallSource): String {
        val stamp = FILE_STAMP.format(Date())
        val tag = source.name.lowercase(Locale.US)
        return "aud_${tag}_$stamp.m4a"
    }

    /**
     * Extract a single frame as a JPEG thumbnail. Returns null on failure.
     *
     * Runs entirely on [Dispatchers.IO]: MediaMetadataRetriever frame decoding,
     * bitmap compression, and the thumbnail file write can each take hundreds of
     * ms on long recordings, so this must never run on the main thread (it would
     * jank the UI or ANR). The caller (finalizeRecording) awaits the result, so
     * the DB row is still written only after the thumbnail is created or skipped.
     */
    suspend fun generateThumbnail(context: Context, videoFile: File): File? = withContext(Dispatchers.IO) {
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(videoFile.absolutePath)
            val frame: Bitmap = retriever.getFrameAtTime(1_000_000, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                ?: retriever.frameAtTimeFallback() ?: return@withContext null
            val out = File(thumbnailsDir(context), videoFile.nameWithoutExtension + ".jpg")
            FileOutputStream(out).use { stream ->
                frame.compress(Bitmap.CompressFormat.JPEG, 80, stream)
            }
            frame.recycle()
            AppLog.d("MediaUtils", "Thumbnail generated off-main for ${videoFile.name}")
            out
        } catch (t: Throwable) {
            AppLog.e("MediaUtils", "Thumbnail failed for ${videoFile.name}", t)
            null
        } finally {
            runCatching { retriever.release() }
        }
    }

    private fun MediaMetadataRetriever.frameAtTimeFallback(): Bitmap? =
        runCatching { getFrameAtTime(0) }.getOrNull()

    fun formatDuration(millis: Long): String {
        val hours = TimeUnit.MILLISECONDS.toHours(millis)
        val minutes = TimeUnit.MILLISECONDS.toMinutes(millis) % 60
        val seconds = TimeUnit.MILLISECONDS.toSeconds(millis) % 60
        return if (hours > 0) String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
        else String.format(Locale.US, "%d:%02d", minutes, seconds)
    }

    fun formatSize(bytes: Long): String {
        if (bytes <= 0) return "0 B"
        val units = arrayOf("B", "KB", "MB", "GB")
        var value = bytes.toDouble()
        var unit = 0
        while (value >= 1024 && unit < units.lastIndex) {
            value /= 1024
            unit++
        }
        return String.format(Locale.US, "%.1f %s", value, units[unit])
    }

    // Per-thread cached date formatter. SimpleDateFormat is not thread-safe, so
    // each thread reuses its own instance instead of allocating one per call --
    // the gallery search formats every row on every keystroke. The formatter is
    // rebuilt only if the system default locale actually changes, so the output
    // is byte-for-byte identical to the previous per-call construction.
    private val dateTimeFormatCache: ThreadLocal<Pair<Locale, SimpleDateFormat>> =
        ThreadLocal.withInitial {
            val loc = Locale.getDefault()
            loc to SimpleDateFormat("MMM d, yyyy · h:mm a", loc)
        }

    fun formatDateTime(millis: Long): String {
        val current = Locale.getDefault()
        var cached = dateTimeFormatCache.get()!!
        if (cached.first != current) {
            cached = current to SimpleDateFormat("MMM d, yyyy · h:mm a", current)
            dateTimeFormatCache.set(cached)
        }
        return cached.second.format(Date(millis))
    }
}
