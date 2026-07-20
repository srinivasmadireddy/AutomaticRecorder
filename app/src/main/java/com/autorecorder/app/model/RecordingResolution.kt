package com.autorecorder.app.model

/**
 * Supported capture resolutions. Width/height are the target encoded size; the
 * recorder scales the virtual display to match. Bitrate defaults scale with
 * resolution but can be overridden in Settings.
 */
enum class RecordingResolution(
    val label: String,
    val width: Int,
    val height: Int,
    val defaultBitrate: Int
) {
    P480("480p", 854, 480, 2_500_000),
    P720("720p", 1280, 720, 5_000_000),
    P1080("1080p", 1920, 1080, 8_000_000);

    companion object {
        fun fromLabel(label: String?): RecordingResolution =
            entries.firstOrNull { it.label == label } ?: P720
    }
}
