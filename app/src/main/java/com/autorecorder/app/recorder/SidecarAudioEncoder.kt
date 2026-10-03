package com.autorecorder.app.recorder

import java.io.File

/** AAC sidecar captured in parallel with video-only screen recording. */
interface SidecarAudioEncoder {
    fun start(output: File): Boolean
    fun stop(): Boolean
    fun release()
}
