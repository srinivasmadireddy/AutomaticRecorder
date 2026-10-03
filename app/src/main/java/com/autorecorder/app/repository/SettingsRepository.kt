package com.autorecorder.app.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.autorecorder.app.model.CallSource
import com.autorecorder.app.model.GallerySortOrder
import com.autorecorder.app.model.GalleryViewMode
import com.autorecorder.app.model.RecordingResolution
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

/** User-facing app configuration. Immutable snapshot exposed to the UI. */
data class AppSettings(
    val autoRecordEnabled: Boolean = false,
    val recordMicrophone: Boolean = true,
    /** Main app: delegate WhatsApp/VoIP to the separately installed Audio Helper. */
    val useVoipAudioHelper: Boolean = true,
    /** Helper app: do not auto-record VoIP when the main app is installed (main orchestrates). */
    val helperPassiveWhenMainInstalled: Boolean = true,
    val enabledSources: Set<CallSource> = setOf(CallSource.PHONE),
    val resolution: RecordingResolution = RecordingResolution.P720,
    val bitrate: Int = RecordingResolution.P720.defaultBitrate,
    val maxStorageMb: Int = 4096,
    val deleteOldWhenFull: Boolean = true,
    val darkMode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColor: Boolean = true,
    val galleryViewMode: GalleryViewMode = GalleryViewMode.GRID,
    val gallerySortOrder: GallerySortOrder = GallerySortOrder.NEWEST
)

enum class ThemeMode { LIGHT, DARK, SYSTEM }

/**
 * Persists [AppSettings] with Jetpack DataStore. Reads are exposed as a Flow so
 * the whole app reacts to setting changes.
 */
@Singleton
class SettingsRepository @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private object Keys {
        val AUTO_RECORD = booleanPreferencesKey("auto_record")
        val RECORD_MIC = booleanPreferencesKey("record_mic")
        val USE_VOIP_AUDIO_HELPER = booleanPreferencesKey("use_voip_audio_helper")
        val HELPER_PASSIVE = booleanPreferencesKey("helper_passive_when_main")
        val ENABLED_SOURCES = stringPreferencesKey("enabled_sources")
        val RESOLUTION = stringPreferencesKey("resolution")
        val BITRATE = intPreferencesKey("bitrate")
        val MAX_STORAGE = intPreferencesKey("max_storage_mb")
        val DELETE_OLD = booleanPreferencesKey("delete_old")
        val DARK_MODE = stringPreferencesKey("dark_mode")
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        val GALLERY_VIEW = stringPreferencesKey("gallery_view")
        val GALLERY_SORT = stringPreferencesKey("gallery_sort")
    }

    val settings: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        AppSettings(
            autoRecordEnabled = prefs[Keys.AUTO_RECORD] ?: false,
            recordMicrophone = prefs[Keys.RECORD_MIC] ?: true,
            useVoipAudioHelper = prefs[Keys.USE_VOIP_AUDIO_HELPER] ?: true,
            helperPassiveWhenMainInstalled = prefs[Keys.HELPER_PASSIVE] ?: true,
            enabledSources = decodeSources(prefs[Keys.ENABLED_SOURCES]),
            resolution = RecordingResolution.fromLabel(prefs[Keys.RESOLUTION]),
            bitrate = prefs[Keys.BITRATE] ?: RecordingResolution.fromLabel(prefs[Keys.RESOLUTION]).defaultBitrate,
            maxStorageMb = prefs[Keys.MAX_STORAGE] ?: 4096,
            deleteOldWhenFull = prefs[Keys.DELETE_OLD] ?: true,
            darkMode = runCatching { ThemeMode.valueOf(prefs[Keys.DARK_MODE] ?: "SYSTEM") }.getOrDefault(ThemeMode.SYSTEM),
            dynamicColor = prefs[Keys.DYNAMIC_COLOR] ?: true,
            galleryViewMode = GalleryViewMode.fromName(prefs[Keys.GALLERY_VIEW]),
            gallerySortOrder = GallerySortOrder.fromName(prefs[Keys.GALLERY_SORT])
        )
    }

    suspend fun setAutoRecord(enabled: Boolean) = edit { it[Keys.AUTO_RECORD] = enabled }
    suspend fun setRecordMic(enabled: Boolean) = edit { it[Keys.RECORD_MIC] = enabled }
    suspend fun setUseVoipAudioHelper(enabled: Boolean) = edit { it[Keys.USE_VOIP_AUDIO_HELPER] = enabled }
    suspend fun setHelperPassiveWhenMainInstalled(enabled: Boolean) = edit { it[Keys.HELPER_PASSIVE] = enabled }
    suspend fun setResolution(resolution: RecordingResolution) = edit {
        it[Keys.RESOLUTION] = resolution.label
        // Reset bitrate to the sensible default for the chosen resolution.
        it[Keys.BITRATE] = resolution.defaultBitrate
    }
    suspend fun setBitrate(bitrate: Int) = edit { it[Keys.BITRATE] = bitrate }
    suspend fun setMaxStorage(mb: Int) = edit { it[Keys.MAX_STORAGE] = mb }
    suspend fun setDeleteOld(enabled: Boolean) = edit { it[Keys.DELETE_OLD] = enabled }
    suspend fun setDarkMode(mode: ThemeMode) = edit { it[Keys.DARK_MODE] = mode.name }
    suspend fun setDynamicColor(enabled: Boolean) = edit { it[Keys.DYNAMIC_COLOR] = enabled }
    suspend fun setGalleryViewMode(mode: GalleryViewMode) = edit { it[Keys.GALLERY_VIEW] = mode.name }
    suspend fun setGallerySortOrder(order: GallerySortOrder) = edit { it[Keys.GALLERY_SORT] = order.name }

    suspend fun setSourceEnabled(source: CallSource, enabled: Boolean) = edit { prefs ->
        val current = decodeSources(prefs[Keys.ENABLED_SOURCES]).toMutableSet()
        if (enabled) current.add(source) else current.remove(source)
        prefs[Keys.ENABLED_SOURCES] = current.joinToString(",") { it.name }
    }

    suspend fun setEnabledSources(sources: Set<CallSource>) = edit { prefs ->
        prefs[Keys.ENABLED_SOURCES] = sources.joinToString(",") { it.name }
    }

    private suspend fun edit(block: (androidx.datastore.preferences.core.MutablePreferences) -> Unit) {
        context.dataStore.edit(block)
    }

    private fun decodeSources(raw: String?): Set<CallSource> {
        if (raw.isNullOrBlank()) return setOf(CallSource.PHONE)
        return raw.split(",").mapNotNull { name ->
            runCatching { CallSource.valueOf(name) }.getOrNull()
        }.toSet()
    }
}
