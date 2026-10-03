package com.autorecorder.app.recorder

import android.content.Context
import android.media.AudioDeviceInfo
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioRecord
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import android.media.MediaRecorder
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import com.autorecorder.app.util.AppLog
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean

/** How the sidecar mic should behave during VoIP + screen capture. */
enum class MicCaptureProfile {
    /** Cube-style: IN_COMMUNICATION + voice-recognition / VoIP sources. */
    VoipSoftware,
    /**
     * User already on speaker in WhatsApp: pick up room audio via plain MIC.
     * Does not force IN_COMMUNICATION (WhatsApp often keeps the VoIP mic exclusive).
     */
    SpeakerBleed
}

/**
 * Encodes the device microphone into a standalone AAC/.m4a while video is
 * recorded without an audio track. Used when playback capture is unavailable
 * (common on Samsung).
 */
class MicAudioCapture(
    private val context: Context,
    private val profile: MicCaptureProfile = MicCaptureProfile.VoipSoftware
) : SidecarAudioEncoder {

    private var worker: HandlerThread? = null
    private var audioRecord: AudioRecord? = null
    private var codec: MediaCodec? = null
    private var muxer: MediaMuxer? = null
    private val running = AtomicBoolean(false)
    private var outputFile: File? = null
    @Volatile private var encodeFailed = false
    @Volatile private var sessionPeak = 0
    @Volatile private var activeSource: Int = MediaRecorder.AudioSource.DEFAULT
    private var savedAudioMode: Int? = null
    private var boostedSpeakerRoute = false

    /** Largest PCM sample amplitude seen this session (0 = likely silent capture). */
    val lastSessionPeak: Int get() = sessionPeak

    override fun start(output: File): Boolean {
        if (running.get()) return true
        sessionPeak = 0
        encodeFailed = false

        val sampleRate = 44_100
        val channelMask = AudioFormat.CHANNEL_IN_MONO
        val encoding = AudioFormat.ENCODING_PCM_16BIT
        val minBuf = AudioRecord.getMinBufferSize(sampleRate, channelMask, encoding)
        if (minBuf <= 0) return false

        enterCaptureMode()

        val sources = when (profile) {
            MicCaptureProfile.SpeakerBleed -> buildList {
                add(MediaRecorder.AudioSource.MIC)
                add(MediaRecorder.AudioSource.CAMCORDER)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                    add(MediaRecorder.AudioSource.UNPROCESSED)
                }
                add(MediaRecorder.AudioSource.VOICE_RECOGNITION)
                add(MediaRecorder.AudioSource.VOICE_COMMUNICATION)
            }
            MicCaptureProfile.VoipSoftware -> buildList {
                add(MediaRecorder.AudioSource.VOICE_RECOGNITION)
                add(MediaRecorder.AudioSource.VOICE_COMMUNICATION)
                add(MediaRecorder.AudioSource.MIC)
                add(MediaRecorder.AudioSource.CAMCORDER)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                    add(MediaRecorder.AudioSource.UNPROCESSED)
                }
            }
        }

        for (source in sources) {
            val started = runCatching {
                startWithSource(output, source, sampleRate, channelMask, encoding, minBuf)
            }.getOrElse { t ->
                AppLog.w("MicAudioCapture", "Source $source failed: ${t.message}")
                false
            }
            if (started) return true
            releaseResources()
        }
        exitCaptureMode()
        AppLog.w("MicAudioCapture", "Mic sidecar unavailable with any source")
        return false
    }

    private fun enterCaptureMode() {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        savedAudioMode = am.mode
        when (profile) {
            MicCaptureProfile.VoipSoftware -> {
                am.mode = AudioManager.MODE_IN_COMMUNICATION
                AppLog.i("MicAudioCapture", "VoipSoftware: mode -> IN_COMMUNICATION (was=$savedAudioMode)")
            }
            MicCaptureProfile.SpeakerBleed -> {
                AppLog.i(
                    "MicAudioCapture",
                    "SpeakerBleed: leave mode=$savedAudioMode (capture speaker output from built-in mic)"
                )
            }
        }
    }

    private fun maybeBoostSpeakerRoute() {
        if (profile == MicCaptureProfile.SpeakerBleed) return
        if (boostedSpeakerRoute) return
        boostedSpeakerRoute = true
        val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val speaker = am.availableCommunicationDevices.firstOrNull {
                it.type == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER
            }
            if (speaker != null && am.setCommunicationDevice(speaker)) {
                AppLog.w("MicAudioCapture", "Boost: routed communication audio to speaker (mic may pick up call audio)")
            }
        } else {
            @Suppress("DEPRECATION")
            am.isSpeakerphoneOn = true
            AppLog.w("MicAudioCapture", "Boost: speakerphone on (mic may pick up call audio)")
        }
    }

    private fun exitCaptureMode() {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            runCatching { am.clearCommunicationDevice() }
        }
        savedAudioMode?.let { am.mode = it }
        savedAudioMode = null
        boostedSpeakerRoute = false
    }

    private fun startWithSource(
        output: File,
        source: Int,
        sampleRate: Int,
        channelMask: Int,
        encoding: Int,
        minBuf: Int
    ): Boolean {
        val record = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            AudioRecord.Builder()
                .setAudioSource(source)
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(encoding)
                        .setSampleRate(sampleRate)
                        .setChannelMask(channelMask)
                        .build()
                )
                .setBufferSizeInBytes(minBuf * 4)
                .build()
        } else {
            @Suppress("DEPRECATION")
            AudioRecord(source, sampleRate, channelMask, encoding, minBuf * 4)
        }

        if (record.state != AudioRecord.STATE_INITIALIZED) {
            runCatching { record.release() }
            return false
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            val builtInMic = am.getDevices(AudioManager.GET_DEVICES_INPUTS).firstOrNull {
                it.type == AudioDeviceInfo.TYPE_BUILTIN_MIC
            }
            if (builtInMic != null) {
                runCatching { record.preferredDevice = builtInMic }
            }
        }

        val format = MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_AAC, sampleRate, 1).apply {
            setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
            setInteger(MediaFormat.KEY_BIT_RATE, 128_000)
            setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, minBuf * 2)
        }

        val enc = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC)
        enc.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
        enc.start()

        val mux = MediaMuxer(output.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        val thread = HandlerThread("mic-audio-capture").apply { start() }

        audioRecord = record
        codec = enc
        muxer = mux
        outputFile = output
        activeSource = source
        running.set(true)
        record.startRecording()

        Handler(thread.looper).post {
            encodeLoop(record, enc, mux, minBuf, sampleRate)
        }
        worker = thread
        AppLog.i("MicAudioCapture", "Started profile=$profile source=$source -> ${output.name}")
        return true
    }

    override fun stop(): Boolean {
        if (!running.getAndSet(false)) return false
        runCatching { audioRecord?.stop() }
        worker?.join(5_000)
        val file = outputFile
        val peak = sessionPeak
        releaseResources()
        exitCaptureMode()
        val ok = !encodeFailed && file != null && file.exists() && file.length() > 512
        AppLog.i("MicAudioCapture", "Stopped ok=$ok size=${file?.length() ?: 0} peak=$peak source=$activeSource profile=$profile")
        if (ok && peak < 500) {
            val hint = when (profile) {
                MicCaptureProfile.SpeakerBleed ->
                    "SILENT_CAPTURE peak=$peak — WhatsApp may block the mic while screen recording even on speaker. " +
                        "Cube ACR often records audio-only (no screen capture) or uses its Helper app."
                MicCaptureProfile.VoipSoftware ->
                    "SILENT_CAPTURE peak=$peak — VoIP software capture got no signal on this device."
            }
            AppLog.e("MicAudioCapture", hint)
        }
        return ok
    }

    override fun release() {
        running.set(false)
        releaseResources()
        exitCaptureMode()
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
        minBuf: Int,
        sampleRate: Int
    ) {
        val pcm = ByteArray(minBuf)
        val bufferInfo = MediaCodec.BufferInfo()
        val muxerState = MuxerState()
        val bytesPerSample = 2
        var inputPtsUs = 0L
        var pcmBytes = 0L
        var zeroReads = 0
        var errorReads = 0
        var lastDiagMs = System.currentTimeMillis()
        val startMs = lastDiagMs
        var speakerBoostAttempted = false

        try {
            while (running.get()) {
                val read = record.read(pcm, 0, pcm.size)
                when {
                    read > 0 -> {
                        pcmBytes += read
                        val peak = peakAmplitude16(pcm, read)
                        if (peak > sessionPeak) sessionPeak = peak
                        val inIndex = enc.dequeueInputBuffer(5_000)
                        if (inIndex >= 0) {
                            enc.getInputBuffer(inIndex)?.let { buf ->
                                buf.clear()
                                buf.put(pcm, 0, read)
                                enc.queueInputBuffer(inIndex, 0, read, inputPtsUs, 0)
                                inputPtsUs += (read / bytesPerSample) * 1_000_000L / sampleRate
                            }
                        }
                    }
                    read == 0 -> zeroReads++
                    else -> {
                        errorReads++
                        AppLog.w("MicAudioCapture", "AudioRecord.read error=$read")
                    }
                }
                val now = System.currentTimeMillis()
                if (!speakerBoostAttempted && now - startMs > 2_500 && sessionPeak < 200) {
                    speakerBoostAttempted = true
                    maybeBoostSpeakerRoute()
                }
                if (now - lastDiagMs >= 3_000) {
                    lastDiagMs = now
                    AppLog.d(
                        "MicAudioCapture",
                        "Diag pcmBytes=$pcmBytes ptsUs=$inputPtsUs peak=$sessionPeak lastPeak=${
                            if (read > 0) peakAmplitude16(pcm, read) else 0
                        } zeroReads=$zeroReads errorReads=$errorReads recState=${record.recordingState} src=$activeSource"
                    )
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
            AppLog.i(
                "MicAudioCapture",
                "Encode loop done pcmBytes=$pcmBytes encodedPtsUs=$inputPtsUs sessionPeak=$sessionPeak " +
                    "zeroReads=$zeroReads errorReads=$errorReads"
            )
        } catch (t: Throwable) {
            encodeFailed = true
            AppLog.e("MicAudioCapture", "Encode loop failed", t)
        }
    }

    private fun peakAmplitude16(pcm: ByteArray, length: Int): Int {
        if (length <= 0) return 0
        var peak = 0
        var i = 0
        while (i + 1 < length) {
            val sample = (pcm[i].toInt() and 0xff) or (pcm[i + 1].toInt() shl 8)
            val amp = kotlin.math.abs(sample.toShort().toInt())
            if (amp > peak) peak = amp
            i += 2
        }
        return peak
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
