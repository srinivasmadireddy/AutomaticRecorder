package com.autorecorder.app.recorder

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioPlaybackCaptureConfiguration
import android.media.AudioRecord
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import android.media.projection.MediaProjection
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import com.autorecorder.app.util.AppLog
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Encodes in-app playback audio (VoIP / media) allowed by an active
 * [MediaProjection] into a standalone AAC/.m4a file (API 29+).
 */
class PlaybackAudioCapture(private val projection: MediaProjection) : SidecarAudioEncoder {

    private var worker: HandlerThread? = null
    private var audioRecord: AudioRecord? = null
    private var codec: MediaCodec? = null
    private var muxer: MediaMuxer? = null
    private val running = AtomicBoolean(false)
    private var outputFile: File? = null
    @Volatile private var encodeFailed = false

    val isRunning: Boolean get() = running.get()

    override fun start(output: File): Boolean {
        if (running.get()) return true
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return false

        return runCatching {
            val captureConfig = AudioPlaybackCaptureConfiguration.Builder(projection)
                .addMatchingUsage(AudioAttributes.USAGE_VOICE_COMMUNICATION)
                .addMatchingUsage(AudioAttributes.USAGE_MEDIA)
                .addMatchingUsage(AudioAttributes.USAGE_GAME)
                .addMatchingUsage(AudioAttributes.USAGE_UNKNOWN)
                .build()

            val sampleRate = 44_100
            val channelMask = AudioFormat.CHANNEL_IN_STEREO
            val encoding = AudioFormat.ENCODING_PCM_16BIT
            val minBuf = AudioRecord.getMinBufferSize(sampleRate, channelMask, encoding)
            if (minBuf <= 0) return false

            val record = AudioRecord.Builder()
                .setAudioPlaybackCaptureConfig(captureConfig)
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(encoding)
                        .setSampleRate(sampleRate)
                        .setChannelMask(channelMask)
                        .build()
                )
                .setBufferSizeInBytes(minBuf * 4)
                .build()

            if (record.state != AudioRecord.STATE_INITIALIZED) {
                runCatching { record.release() }
                return false
            }

            val format = MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_AAC, sampleRate, 2).apply {
                setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
                setInteger(MediaFormat.KEY_BIT_RATE, 128_000)
                setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, minBuf * 2)
            }

            val enc = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC)
            enc.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            enc.start()

            val mux = MediaMuxer(output.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            val thread = HandlerThread("playback-audio-capture").apply { start() }

            audioRecord = record
            codec = enc
            muxer = mux
            outputFile = output
            encodeFailed = false
            running.set(true)
            record.startRecording()

            Handler(thread.looper).post {
                encodeLoop(record, enc, mux, minBuf)
            }
            worker = thread
            AppLog.i("PlaybackAudioCapture", "Started -> ${output.name}")
            true
        }.getOrElse { t ->
            AppLog.w("PlaybackAudioCapture", "Playback capture unavailable: ${t.message}")
            releaseResources()
            false
        }
    }

    override fun stop(): Boolean {
        if (!running.getAndSet(false)) return false
        runCatching { audioRecord?.stop() }
        worker?.join(5_000)
        val file = outputFile
        releaseResources()
        val ok = !encodeFailed && file != null && file.exists() && file.length() > 512
        AppLog.i("PlaybackAudioCapture", "Stopped ok=$ok size=${file?.length() ?: 0}")
        return ok
    }

    override fun release() {
        running.set(false)
        releaseResources()
    }

    private fun releaseResources() {
        runCatching { audioRecord?.release() }
        audioRecord = null
        runCatching { codec?.stop() }
        runCatching { codec?.release() }
        codec = null
        runCatching { muxer?.stop() }
        runCatching { muxer?.release() }
        muxer = null
        worker?.quitSafely()
        worker = null
    }

    private fun encodeLoop(
        record: AudioRecord,
        enc: MediaCodec,
        mux: MediaMuxer,
        minBuf: Int
    ) {
        val pcm = ByteArray(minBuf)
        val bufferInfo = MediaCodec.BufferInfo()
        val muxerState = MuxerState()
        val sampleRate = 44_100
        val bytesPerFrame = 4 // stereo PCM16
        var inputPtsUs = 0L

        try {
            while (running.get()) {
                val read = record.read(pcm, 0, pcm.size)
                if (read > 0) {
                    val inIndex = enc.dequeueInputBuffer(5_000)
                    if (inIndex >= 0) {
                        enc.getInputBuffer(inIndex)?.let { buf ->
                            buf.clear()
                            buf.put(pcm, 0, read)
                            enc.queueInputBuffer(inIndex, 0, read, inputPtsUs, 0)
                            inputPtsUs += (read / bytesPerFrame) * 1_000_000L / sampleRate
                        }
                    }
                }
                drainEncoder(enc, mux, bufferInfo, muxerState)
            }

            val inIndex = enc.dequeueInputBuffer(10_000)
            if (inIndex >= 0) {
                enc.queueInputBuffer(
                    inIndex, 0, 0, 0,
                    MediaCodec.BUFFER_FLAG_END_OF_STREAM
                )
            }
            while (true) {
                val outIndex = enc.dequeueOutputBuffer(bufferInfo, 10_000)
                if (outIndex == MediaCodec.INFO_TRY_AGAIN_LATER) break
                if (outIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                    if (muxerState.track < 0) muxerState.track = mux.addTrack(enc.outputFormat)
                    if (!muxerState.started) {
                        mux.start()
                        muxerState.started = true
                    }
                    continue
                }
                if (outIndex >= 0) {
                    if (bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG != 0) {
                        bufferInfo.size = 0
                    }
                    if (bufferInfo.size > 0 && muxerState.started && muxerState.track >= 0) {
                        enc.getOutputBuffer(outIndex)?.let { buf ->
                            buf.position(bufferInfo.offset)
                            buf.limit(bufferInfo.offset + bufferInfo.size)
                            mux.writeSampleData(muxerState.track, buf, bufferInfo)
                        }
                    }
                    enc.releaseOutputBuffer(outIndex, false)
                    if (bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) break
                }
            }
        } catch (t: Throwable) {
            encodeFailed = true
            AppLog.e("PlaybackAudioCapture", "Encode loop failed", t)
        }
    }

    private fun drainEncoder(
        enc: MediaCodec,
        mux: MediaMuxer,
        bufferInfo: MediaCodec.BufferInfo,
        state: MuxerState
    ) {
        while (true) {
            val outIndex = enc.dequeueOutputBuffer(bufferInfo, 0)
            when {
                outIndex == MediaCodec.INFO_TRY_AGAIN_LATER -> return
                outIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                    if (state.track < 0) state.track = mux.addTrack(enc.outputFormat)
                    if (!state.started) {
                        mux.start()
                        state.started = true
                    }
                }
                outIndex >= 0 -> {
                    if (bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG != 0) {
                        bufferInfo.size = 0
                    }
                    if (bufferInfo.size > 0 && state.started && state.track >= 0) {
                        enc.getOutputBuffer(outIndex)?.let { buf ->
                            buf.position(bufferInfo.offset)
                            buf.limit(bufferInfo.offset + bufferInfo.size)
                            mux.writeSampleData(state.track, buf, bufferInfo)
                        }
                    }
                    enc.releaseOutputBuffer(outIndex, false)
                }
            }
        }
    }

    private class MuxerState(var track: Int = -1, var started: Boolean = false)
}
