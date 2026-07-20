package com.autorecorder.app.recorder

import android.content.Intent

/**
 * Holds the most recent MediaProjection consent result in memory so the service
 * can start a capture without re-prompting on every call.
 *
 * IMPORTANT: This token is obtained ONLY through the system MediaProjection
 * consent dialog (see [ProjectionRequestActivity]). The app never fabricates or
 * persists it across process death — Android intentionally scopes the grant to
 * a single session, and we respect that. If the token is gone, we re-ask.
 */
object ProjectionToken {
    @Volatile var resultCode: Int = 0
        private set
    @Volatile var data: Intent? = null
        private set

    val isAvailable: Boolean
        get() = data != null && resultCode != 0

    fun store(resultCode: Int, data: Intent) {
        this.resultCode = resultCode
        this.data = data
    }

    fun clear() {
        resultCode = 0
        data = null
    }
}
