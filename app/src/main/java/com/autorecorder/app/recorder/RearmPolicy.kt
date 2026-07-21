package com.autorecorder.app.recorder

/**
 * Small process-wide holder mirroring whether auto-record is enabled, so the
 * unlock receiver can decide (without a suspend DataStore read) whether to
 * auto-launch the re-arm consent when the device is unlocked.
 */
object RearmPolicy {
    @Volatile
    var autoRecordEnabled: Boolean = false
}
