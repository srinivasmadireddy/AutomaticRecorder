package com.autorecorder.app.detection

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.autorecorder.app.model.CallSource
import com.autorecorder.app.util.AppLog
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

/**
 * Detects VoIP app calls by watching ongoing-call notifications.
 *
 * Most calling apps (WhatsApp, Telegram, Meet, etc.) post an ongoing
 * "call in progress" notification with CATEGORY_CALL. We use that as the start
 * signal and its removal as the end signal. This is user-enabled via the system
 * Notification Access screen and reads only notifications, not their content.
 *
 * Reliability caveat (documented for the user): apps change notification
 * formats, and some don't set CATEGORY_CALL. When detection is unreliable, the
 * user can fall back to manual recording or the accessibility detector.
 */
@AndroidEntryPoint
class CallNotificationListener : NotificationListenerService() {

    @Inject lateinit var coordinator: CallDetectionCoordinator

    // Track packages we've flagged as "in call" so we can pair start/end.
    private val activePackages = mutableSetOf<String>()

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        sbn ?: return
        val source = CallSource.fromPackage(sbn.packageName) ?: return
        if (!isCallNotification(sbn)) return
        if (activePackages.add(sbn.packageName)) {
            val callerName = extractCallerName(sbn)
            AppLog.i("NotifListener", "Call notification from ${source.displayName}${callerName?.let { " · $it" } ?: ""}")
            coordinator.onVoipIncoming(source, callerName)
        }
    }

    /**
     * Best-effort caller name from the ongoing-call notification. VoIP apps
     * usually put the contact/caller name in the notification title; strip common
     * call-status suffixes so we get "Sunny" not "Sunny · Ongoing call". Returns
     * null for generic titles that aren't a name.
     */
    private fun extractCallerName(sbn: StatusBarNotification): String? {
        val extras = sbn.notification?.extras ?: return null
        val title = extras.getCharSequence(android.app.Notification.EXTRA_TITLE)?.toString()?.trim()
        if (title.isNullOrBlank()) return null
        val cleaned = title.substringBefore(" · ").substringBefore(" — ").trim()
        val lower = cleaned.lowercase()
        if (lower.contains("ongoing") || lower.contains("call in progress") ||
            lower.contains("incoming") || lower.contains("outgoing") || lower.contains("calling")
        ) return null
        return cleaned.ifBlank { null }
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        sbn ?: return
        val source = CallSource.fromPackage(sbn.packageName) ?: return
        if (activePackages.remove(sbn.packageName)) {
            // NOTE: notification removal is a FALSE end signal — it fires mid-call
            // when the call UI changes. The coordinator ignores it; only
            // PhoneState IDLE ends the call.
            AppLog.i("NotifListener", "Call notification removed for ${source.displayName}")
            coordinator.onVoipNotificationRemoved(source)
        }
    }

    override fun onListenerConnected() {
        AppLog.i("NotifListener", "Notification access connected")
    }

    /**
     * Heuristic for "is this an ongoing call notification". We check the call
     * category first (most reliable), then fall back to ongoing + keyword match
     * on the notification title/text for apps that don't set the category.
     */
    private fun isCallNotification(sbn: StatusBarNotification): Boolean {
        val n = sbn.notification ?: return false
        if (n.category == android.app.Notification.CATEGORY_CALL) return true
        if (!sbn.isOngoing) return false
        val extras = n.extras ?: return false
        val text = buildString {
            append(extras.getCharSequence(android.app.Notification.EXTRA_TITLE) ?: "")
            append(" ")
            append(extras.getCharSequence(android.app.Notification.EXTRA_TEXT) ?: "")
        }.lowercase()
        return CALL_KEYWORDS.any { text.contains(it) }
    }

    companion object {
        private val CALL_KEYWORDS = listOf(
            "ongoing call", "call in progress", "voice call", "video call",
            "ongoing video", "calling", "on call"
        )
    }
}
