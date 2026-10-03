package com.autorecorder.app.model

import com.autorecorder.app.database.RecordingEntity

/** Best display label for a row: contact/display name, falling back to the file title. */
val RecordingEntity.displayLabel: String
    get() = displayName.ifBlank { title }

/**
 * Resolves the call/source app for a saved recording. Prefers the persisted
 * [RecordingEntity.sourceName], but falls back to the file name tag (`rec_whatsapp_…`)
 * when telephony briefly mislabeled a VoIP capture as "Phone Call".
 */
fun RecordingEntity.resolvedCallSource(): CallSource {
    CallSource.entries.firstOrNull { it.displayName.equals(sourceName, ignoreCase = true) }
        ?.takeIf { it != CallSource.PHONE }
        ?.let { return it }

    val haystack = "${title.lowercase()} ${filePath.lowercase()}"
    CallSource.entries
        .filter { it != CallSource.MANUAL && it != CallSource.PHONE }
        .firstOrNull { src ->
            val tag = src.name.lowercase()
            haystack.contains("rec_${tag}_") || haystack.contains("aud_${tag}_")
        }
        ?.let { return it }

    return CallSource.entries.firstOrNull { it.displayName.equals(sourceName, ignoreCase = true) }
        ?: CallSource.MANUAL
}

fun RecordingEntity.resolvedSourceLabel(): String = resolvedCallSource().displayName

/** Primary row title — prefer contact name over a stale telephony number on VoIP rows. */
fun RecordingEntity.galleryDisplayLabel(): String {
    val source = resolvedCallSource()
    val primary = displayLabel.trim().ifBlank { title }
    if (source.isVoipApp && primary.looksLikePhoneNumber()) {
        contactName?.trim()?.takeIf { it.isNotEmpty() }?.let { return it }
    }
    return primary
}

private fun String.looksLikePhoneNumber(): Boolean {
    if (isBlank()) return false
    val digits = count { it.isDigit() }
    if (digits < 7) return false
    return trimStart().startsWith("+") || digits.toFloat() / length > 0.5f
}
