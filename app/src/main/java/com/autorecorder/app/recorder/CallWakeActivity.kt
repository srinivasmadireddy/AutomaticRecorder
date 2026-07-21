package com.autorecorder.app.recorder

/*
 * RETIRED — intentionally left empty.
 *
 * This used to be a transparent, show-when-locked activity launched via a
 * full-screen intent to "wake the screen" when a call was detected while locked.
 * It was removed because:
 *   1. It was unreliable to launch (Android 14 restricts USE_FULL_SCREEN_INTENT).
 *   2. When it did launch it sat on top of the calling app's answer button,
 *      pushing the user to unlock — and the secure unlock (bouncer) screen is
 *      exactly what revokes the MediaProjection.
 *
 * The MediaProjection stays alive while the phone is locked, so no wake activity
 * is needed: CallDetectionCoordinator now calls RecordingService.recordNow()
 * directly (a background-safe, in-process call that never touches the keyguard).
 * The calling app turns the screen on for its own incoming-call UI, providing
 * content to capture when the user answers from the lock screen.
 *
 * This file is safe to delete; it is kept empty only because the on-device build
 * folder cannot have files removed remotely.
 */
