package com.autorecorder.app.database

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * A single saved recording. File bytes live on disk; this row is the metadata
 * index the gallery reads from.
 *
 * The gallery UI reads the metadata columns below (displayName, recordingType,
 * callDirection, contact fields, …) instead of parsing the on-disk file name, so
 * cards can show "Sunny · WhatsApp Video Call · Incoming" rather than
 * "rec_whatsapp_20260721_...". Rows created before this metadata existed are
 * backfilled by MIGRATION_1_2 (displayName = title, recordingType = VIDEO), and
 * the UI falls back to [title] whenever [displayName] is blank.
 */
@Entity(
    tableName = "recordings",
    indices = [
        Index("createdAtMillis"),
        Index("recordingType"),
        Index("favorite")
    ]
)
data class RecordingEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,

    // --- Original columns (kept for backward compatibility) ---
    /** Internal file name / legacy title. Shown only in Recording Details. */
    val title: String,
    val filePath: String,
    val thumbnailPath: String?,
    val createdAtMillis: Long,
    val durationMillis: Long,
    val sizeBytes: Long,
    /** Human-readable source label, e.g. "WhatsApp" (from CallSource.displayName). */
    val sourceName: String,
    val resolutionLabel: String,
    val hasAudio: Boolean,

    // --- Metadata added in schema v2 (contact-based history) ---
    /** Primary display label for the card (contact name, number, or "Unknown"). */
    val displayName: String = "",
    /** Saved contact name, if resolved. */
    val contactName: String? = null,
    /** Phone number for native calls (VoIP apps don't expose numbers). */
    val phoneNumber: String? = null,
    /** URI of the contact photo, if any. */
    val contactPhotoUri: String? = null,
    /** VIDEO / AUDIO / MANUAL — see [com.autorecorder.app.model.RecordingType]. */
    val recordingType: String = "VIDEO",
    /** INCOMING / OUTGOING / MISSED / UNKNOWN — see [com.autorecorder.app.model.CallDirection]. */
    val callDirection: String = "UNKNOWN",
    /** User-flagged favorite. */
    val favorite: Boolean = false,
    /** Whether a usable video track was captured. */
    val videoAvailable: Boolean = true,
    /** Whether a usable audio track was captured. */
    val audioAvailable: Boolean = false,
    /** Optional cached waveform image path for audio recordings. */
    val waveformPath: String? = null
)
