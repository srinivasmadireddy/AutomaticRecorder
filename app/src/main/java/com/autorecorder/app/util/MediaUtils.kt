package com.autorecorder.app.util

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.media.MediaMuxer
import com.autorecorder.app.model.CallSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.nio.ByteBuffer
import java.util.concurrent.TimeUnit
import kotlin.math.abs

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

    /**
     * Mux the video track from [videoFile] and the audio track from [audioFile]
     * into [output]. Returns true on success; leaves [output] untouched on failure.
     */
    fun muxVideoWithAudio(videoFile: File, audioFile: File, output: File): Boolean {
        if (!videoFile.exists() || !audioFile.exists()) {
            AppLog.e("MediaUtils", "muxVideoWithAudio missing input video=${videoFile.length()} audio=${audioFile.length()}")
            return false
        }
        val videoExtractor = MediaExtractor()
        val audioExtractor = MediaExtractor()
        var muxer: MediaMuxer? = null
        return try {
            videoExtractor.setDataSource(videoFile.absolutePath)
            audioExtractor.setDataSource(audioFile.absolutePath)
            val videoTrack = selectTrack(videoExtractor, "video/")
                ?: return false.also { AppLog.e("MediaUtils", "mux: no video track in ${videoFile.name}") }
            val audioTrack = selectTrack(audioExtractor, "audio/")
                ?: return false.also { AppLog.e("MediaUtils", "mux: no audio track in ${audioFile.name}") }
            videoExtractor.selectTrack(videoTrack)
            audioExtractor.selectTrack(audioTrack)
            val videoFirstUs = firstSampleTimeUs(videoExtractor)
            val audioFirstUs = firstSampleTimeUs(audioExtractor)
            val syncOriginUs = maxOf(videoFirstUs, audioFirstUs)
            AppLog.i(
                "MediaUtils",
                "Mux start video=${videoFile.name}(${videoFile.length()}b) audio=${audioFile.name}(${audioFile.length()}b) " +
                    "firstUs video=$videoFirstUs audio=$audioFirstUs syncOrigin=$syncOriginUs"
            )
            val out = File(output.parentFile, output.name + ".muxing")
            muxer = MediaMuxer(out.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            val outVideo = muxer.addTrack(videoExtractor.getTrackFormat(videoTrack))
            val outAudio = muxer.addTrack(audioExtractor.getTrackFormat(audioTrack))
            muxer.start()
            val vStats = copySamplesAligned(videoExtractor, muxer, outVideo, syncOriginUs)
            val aStats = copySamplesAligned(audioExtractor, muxer, outAudio, syncOriginUs)
            muxer.stop()
            muxer.release()
            muxer = null
            if (output.exists()) output.delete()
            if (!out.renameTo(output)) {
                out.copyTo(output, overwrite = true)
                out.delete()
            }
            AppLog.i(
                "MediaUtils",
                "Mux ok -> ${output.name} (${output.length()}b) " +
                    "videoSamples=${vStats.count} audioSamples=${aStats.count} " +
                    "outDurUs video=${vStats.durationUs()} audio=${aStats.durationUs()}"
            )
            logRecordingProbe(output)
            vStats.count > 0 && aStats.count > 0
        } catch (t: Throwable) {
            AppLog.e("MediaUtils", "muxVideoWithAudio failed", t)
            false
        } finally {
            runCatching { muxer?.release() }
            runCatching { videoExtractor.release() }
            runCatching { audioExtractor.release() }
        }
    }

    /** True if the container has at least one audio track. */
    fun hasAudioTrack(file: File): Boolean {
        if (!file.exists()) return false
        val extractor = MediaExtractor()
        return try {
            extractor.setDataSource(file.absolutePath)
            (0 until extractor.trackCount).any { i ->
                extractor.getTrackFormat(i).getString(MediaFormat.KEY_MIME)?.startsWith("audio/") == true
            }
        } catch (_: Throwable) {
            false
        } finally {
            runCatching { extractor.release() }
        }
    }

    /**
     * True if decoded PCM from the audio track has non-trivial amplitude.
     * AAC at 128 kb/s still produces full-sized frames when the call is silent,
     * so byte-rate heuristics falsely report "audible".
     */
    fun recordingHasAudibleAudio(file: File, minPeakAmplitude: Int = 800): Boolean {
        if (!file.exists()) return false
        if (!hasAudioTrack(file)) return false
        return try {
            val peak = measureDecodedAudioPeak(file)
            AppLog.i(
                "MediaUtils",
                "Audio heuristic ${file.name}: peak=$peak (minPeak=$minPeakAmplitude)"
            )
            peak >= minPeakAmplitude
        } catch (t: Throwable) {
            AppLog.e("MediaUtils", "recordingHasAudibleAudio failed", t)
            false
        }
    }

    /**
     * Rewrites [input] in place, keeping only the video track. Used when the AAC
     * track is present but decoded silence (Samsung VoIP mic block).
     */
    fun remuxVideoOnlyInPlace(input: File): Boolean {
        if (!input.exists()) return false
        val videoExtractor = MediaExtractor()
        var muxer: MediaMuxer? = null
        val temp = File(input.parentFile, input.nameWithoutExtension + ".videoonly.tmp.mp4")
        return try {
            videoExtractor.setDataSource(input.absolutePath)
            val videoTrack = selectTrack(videoExtractor, "video/")
                ?: return false.also { AppLog.w("MediaUtils", "remuxVideoOnly: no video in ${input.name}") }
            videoExtractor.selectTrack(videoTrack)
            muxer = MediaMuxer(temp.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            val outVideo = muxer.addTrack(videoExtractor.getTrackFormat(videoTrack))
            muxer.start()
            copySamplesAligned(videoExtractor, muxer, outVideo, syncOriginUs = 0L)
            muxer.stop()
            muxer.release()
            muxer = null
            if (!temp.renameTo(input)) {
                temp.copyTo(input, overwrite = true)
                temp.delete()
            }
            true
        } catch (t: Throwable) {
            AppLog.e("MediaUtils", "remuxVideoOnlyInPlace failed for ${input.name}", t)
            runCatching { temp.delete() }
            false
        } finally {
            runCatching { muxer?.release() }
            runCatching { videoExtractor.release() }
        }
    }

    /** Decode peak from a standalone AAC/M4A (used when muxed MP4 seek heuristics lie). */
    fun measureDecodedAudioPeakFromFile(file: File): Int = measureDecodedAudioPeak(file, samplePoints = 12)

    /** Max absolute 16-bit PCM sample after decoding AAC, sampled at several timestamps. */
    private fun measureDecodedAudioPeak(file: File, samplePoints: Int = 12): Int {
        val extractor = MediaExtractor()
        var codec: MediaCodec? = null
        try {
            extractor.setDataSource(file.absolutePath)
            var audioTrack = -1
            var format: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val fmt = extractor.getTrackFormat(i)
                val mime = fmt.getString(MediaFormat.KEY_MIME) ?: continue
                if (mime.startsWith("audio/")) {
                    audioTrack = i
                    format = fmt
                    break
                }
            }
            if (audioTrack < 0 || format == null) return 0
            val mime = format.getString(MediaFormat.KEY_MIME) ?: return 0
            extractor.selectTrack(audioTrack)
            codec = MediaCodec.createDecoderByType(mime)
            codec.configure(format, null, null, 0)
            codec.start()

            val durationUs = when {
                format.containsKey(MediaFormat.KEY_DURATION) -> format.getLong(MediaFormat.KEY_DURATION)
                else -> runCatching {
                    MediaMetadataRetriever().use {
                        it.setDataSource(file.absolutePath)
                        (it.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                            ?.toLongOrNull() ?: 0L) * 1000L
                    }
                }.getOrDefault(0L)
            }
            val points = samplePoints.coerceAtLeast(1)
            var peak = 0
            for (p in 0 until points) {
                // Bias toward the end — VoIP mic often wakes only late in the call.
                val fraction = when {
                    durationUs <= 0 -> 0f
                    p == points - 1 -> 0.98f
                    p == points - 2 -> 0.85f
                    else -> p.toFloat() / (points + 1)
                }
                val timeUs = if (durationUs > 0) (durationUs * fraction).toLong() else 0L
                extractor.seekTo(timeUs, MediaExtractor.SEEK_TO_CLOSEST_SYNC)
                codec.flush()
                peak = maxOf(peak, decodeAudioPeakChunk(extractor, codec))
            }
            return peak
        } finally {
            runCatching { codec?.stop() }
            runCatching { codec?.release() }
            runCatching { extractor.release() }
        }
    }

    private fun decodeAudioPeakChunk(extractor: MediaExtractor, codec: MediaCodec): Int {
        var peak = 0
        var inputDone = false
        var outputDone = false
        val info = MediaCodec.BufferInfo()
        var fed = 0
        val maxInputBuffers = 48
        val timeoutUs = 10_000L
        while (!outputDone && fed < maxInputBuffers) {
            if (!inputDone) {
                val inIndex = codec.dequeueInputBuffer(timeoutUs)
                if (inIndex >= 0) {
                    val inBuf = codec.getInputBuffer(inIndex) ?: continue
                    val size = extractor.readSampleData(inBuf, 0)
                    if (size < 0) {
                        codec.queueInputBuffer(
                            inIndex,
                            0,
                            0,
                            0,
                            MediaCodec.BUFFER_FLAG_END_OF_STREAM
                        )
                        inputDone = true
                    } else {
                        codec.queueInputBuffer(inIndex, 0, size, extractor.sampleTime, 0)
                        extractor.advance()
                        fed++
                    }
                }
            }
            val outIndex = codec.dequeueOutputBuffer(info, timeoutUs)
            when {
                outIndex >= 0 -> {
                    codec.getOutputBuffer(outIndex)?.let { out ->
                        if (info.size > 0) {
                            peak = maxOf(peak, pcmPeak16Le(out, info.offset, info.size))
                        }
                    }
                    codec.releaseOutputBuffer(outIndex, false)
                    if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) {
                        outputDone = true
                    }
                }
                outIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> Unit
            }
        }
        return peak
    }

    private fun pcmPeak16Le(buffer: ByteBuffer, offset: Int, size: Int): Int {
        var peak = 0
        val start = buffer.position()
        val end = (offset + size).coerceAtMost(buffer.limit())
        var i = offset
        while (i + 1 < end) {
            val sample = buffer.getShort(i).toInt()
            peak = maxOf(peak, abs(sample))
            i += 2
        }
        buffer.position(start)
        return peak
    }

    /** Logs track layout and duration for debugging playback issues (filter logcat: AutoRec/MediaProbe). */
    fun logRecordingProbe(file: File) {
        if (!file.exists()) {
            AppLog.w("MediaProbe", "${file.name}: missing")
            return
        }
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(file.absolutePath)
            val durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
            val hasVideo = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_VIDEO)
            val hasAudio = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_AUDIO)
            AppLog.i(
                "MediaProbe",
                "${file.name} size=${file.length()} durationMs=$durationMs hasVideo=$hasVideo hasAudio=$hasAudio"
            )
        } catch (t: Throwable) {
            AppLog.e("MediaProbe", "probe failed for ${file.name}", t)
        } finally {
            runCatching { retriever.release() }
        }
        val extractor = MediaExtractor()
        try {
            extractor.setDataSource(file.absolutePath)
            for (i in 0 until extractor.trackCount) {
                val fmt = extractor.getTrackFormat(i)
                val mime = fmt.getString(MediaFormat.KEY_MIME) ?: "?"
                val dur = if (fmt.containsKey(MediaFormat.KEY_DURATION)) fmt.getLong(MediaFormat.KEY_DURATION) else -1L
                AppLog.d("MediaProbe", "  track[$i] mime=$mime durationUs=$dur")
            }
        } catch (t: Throwable) {
            AppLog.e("MediaProbe", "extractor probe failed", t)
        } finally {
            runCatching { extractor.release() }
        }
    }

    private fun selectTrack(extractor: MediaExtractor, mimePrefix: String): Int? {
        for (i in 0 until extractor.trackCount) {
            val mime = extractor.getTrackFormat(i).getString(MediaFormat.KEY_MIME) ?: continue
            if (mime.startsWith(mimePrefix)) return i
        }
        return null
    }

    private data class SampleCopyStats(
        var count: Int = 0,
        var firstOutUs: Long = -1L,
        var lastOutUs: Long = -1L
    ) {
        fun durationUs(): Long =
            if (firstOutUs < 0 || lastOutUs < 0) 0L else (lastOutUs - firstOutUs).coerceAtLeast(0L)
    }

    private fun firstSampleTimeUs(extractor: MediaExtractor): Long {
        extractor.seekTo(0, MediaExtractor.SEEK_TO_CLOSEST_SYNC)
        return if (extractor.sampleTime >= 0) extractor.sampleTime else 0L
    }

    /** Rewrites PTS so both tracks share [syncOriginUs] as timeline zero (trims early audio/video). */
    private fun copySamplesAligned(
        extractor: MediaExtractor,
        muxer: MediaMuxer,
        trackIndex: Int,
        syncOriginUs: Long
    ): SampleCopyStats {
        val buffer = java.nio.ByteBuffer.allocate(256 * 1024)
        val info = MediaCodec.BufferInfo()
        val stats = SampleCopyStats()
        extractor.seekTo(0, MediaExtractor.SEEK_TO_CLOSEST_SYNC)
        var lastWrittenUs = -1L
        while (true) {
            info.offset = 0
            info.size = extractor.readSampleData(buffer, 0)
            if (info.size < 0) break
            val outPts = extractor.sampleTime - syncOriginUs
            if (outPts < 0) {
                extractor.advance()
                continue
            }
            if (lastWrittenUs >= 0 && outPts < lastWrittenUs) {
                AppLog.w("MediaUtils", "Mux PTS regression ${lastWrittenUs}us -> ${outPts}us; clamping")
            }
            info.presentationTimeUs = if (lastWrittenUs >= 0) maxOf(outPts, lastWrittenUs) else outPts
            lastWrittenUs = info.presentationTimeUs
            info.flags = extractor.sampleFlags
            muxer.writeSampleData(trackIndex, buffer, info)
            if (stats.firstOutUs < 0) stats.firstOutUs = info.presentationTimeUs
            stats.lastOutUs = info.presentationTimeUs
            stats.count++
            extractor.advance()
        }
        return stats
    }
}
