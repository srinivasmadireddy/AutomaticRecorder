package com.autorecorder.app.detection

import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.CallLog
import android.provider.ContactsContract
import androidx.core.content.ContextCompat
import com.autorecorder.app.model.CallDirection
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Resolves native phone-call metadata (number, contact name, photo, direction)
 * from the call log + contacts, and writes it into [ActiveCall].
 *
 * Native only: VoIP apps (WhatsApp, etc.) don't expose numbers to third-party
 * apps, so their caller name comes from the notification title instead. The call
 * log entry for the current call is only written when the call ends, so this is
 * called at CALL_STATE_ENDED.
 */
@Singleton
class ContactResolver @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private fun hasPermission(perm: String) =
        ContextCompat.checkSelfPermission(context, perm) == PackageManager.PERMISSION_GRANTED

    /** Read the most recent call-log row and populate ActiveCall (best-effort). */
    suspend fun resolveLatestNativeCall() = withContext(Dispatchers.IO) {
        if (!hasPermission(android.Manifest.permission.READ_CALL_LOG)) return@withContext
        runCatching {
            context.contentResolver.query(
                CallLog.Calls.CONTENT_URI,
                arrayOf(CallLog.Calls.NUMBER, CallLog.Calls.TYPE, CallLog.Calls.CACHED_NAME),
                null, null,
                "${CallLog.Calls.DATE} DESC"
            )?.use { cursor ->
                if (!cursor.moveToFirst()) return@use
                val number = cursor.getString(cursor.getColumnIndexOrThrow(CallLog.Calls.NUMBER))
                val type = cursor.getInt(cursor.getColumnIndexOrThrow(CallLog.Calls.TYPE))
                val cachedName = cursor.getString(cursor.getColumnIndexOrThrow(CallLog.Calls.CACHED_NAME))

                ActiveCall.phoneNumber = number
                ActiveCall.direction = when (type) {
                    CallLog.Calls.INCOMING_TYPE -> CallDirection.INCOMING
                    CallLog.Calls.OUTGOING_TYPE -> CallDirection.OUTGOING
                    CallLog.Calls.MISSED_TYPE, CallLog.Calls.REJECTED_TYPE -> CallDirection.MISSED
                    else -> CallDirection.UNKNOWN
                }

                val (contactName, photoUri) = lookupContact(number)
                ActiveCall.callerName = contactName ?: cachedName ?: number
                ActiveCall.contactPhotoUri = photoUri
            }
        }
        Unit
    }

    /** Resolve a number to a saved contact name + photo URI, if permitted and found. */
    private fun lookupContact(number: String?): Pair<String?, String?> {
        if (number.isNullOrBlank()) return null to null
        if (!hasPermission(android.Manifest.permission.READ_CONTACTS)) return null to null
        return runCatching {
            val uri = Uri.withAppendedPath(
                ContactsContract.PhoneLookup.CONTENT_FILTER_URI, Uri.encode(number)
            )
            context.contentResolver.query(
                uri,
                arrayOf(
                    ContactsContract.PhoneLookup.DISPLAY_NAME,
                    ContactsContract.PhoneLookup.PHOTO_URI
                ),
                null, null, null
            )?.use { c ->
                if (c.moveToFirst()) {
                    val name = c.getString(c.getColumnIndexOrThrow(ContactsContract.PhoneLookup.DISPLAY_NAME))
                    val photo = c.getString(c.getColumnIndexOrThrow(ContactsContract.PhoneLookup.PHOTO_URI))
                    name to photo
                } else null to null
            } ?: (null to null)
        }.getOrDefault(null to null)
    }
}
