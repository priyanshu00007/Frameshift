package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.OutputFormat
import com.example.data.model.ThemeMode
import com.example.data.model.UserPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "frameshift_prefs")

class PreferencesRepository(private val context: Context) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val HW_ACCEL = booleanPreferencesKey("hardware_acceleration")
        val PRESERVE_METADATA = booleanPreferencesKey("preserve_metadata")
        val AUTO_SAVE_GALLERY = booleanPreferencesKey("auto_save_gallery")
        val REMOVE_AUDIO_DEFAULT = booleanPreferencesKey("remove_audio_default")
        val DEFAULT_VIDEO_FORMAT = stringPreferencesKey("default_video_format")
        val DEFAULT_IMAGE_FORMAT = stringPreferencesKey("default_image_format")
        val DEFAULT_QUALITY = intPreferencesKey("default_quality")
    }

    val preferences: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        UserPreferences(
            themeMode = ThemeMode.entries.firstOrNull { it.name == prefs[Keys.THEME_MODE] }
                ?: ThemeMode.DARK,
            hardwareAcceleration = prefs[Keys.HW_ACCEL] ?: true,
            preserveMetadata = prefs[Keys.PRESERVE_METADATA] ?: true,
            autoSaveToGallery = prefs[Keys.AUTO_SAVE_GALLERY] ?: false,
            removeAudioDefault = prefs[Keys.REMOVE_AUDIO_DEFAULT] ?: false,
            defaultVideoFormat = prefs[Keys.DEFAULT_VIDEO_FORMAT]
                ?.let { OutputFormat.fromName(it) } ?: OutputFormat.MP4_H264,
            defaultImageFormat = prefs[Keys.DEFAULT_IMAGE_FORMAT]
                ?.let { OutputFormat.fromName(it) } ?: OutputFormat.JPEG,
            defaultQuality = (prefs[Keys.DEFAULT_QUALITY] ?: 92).coerceIn(50, 100),
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setHardwareAcceleration(enabled: Boolean) {
        context.dataStore.edit { it[Keys.HW_ACCEL] = enabled }
    }

    suspend fun setPreserveMetadata(enabled: Boolean) {
        context.dataStore.edit { it[Keys.PRESERVE_METADATA] = enabled }
    }

    suspend fun setAutoSaveToGallery(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_SAVE_GALLERY] = enabled }
    }

    suspend fun setRemoveAudioDefault(enabled: Boolean) {
        context.dataStore.edit { it[Keys.REMOVE_AUDIO_DEFAULT] = enabled }
    }

    suspend fun setDefaultVideoFormat(format: OutputFormat) {
        context.dataStore.edit { it[Keys.DEFAULT_VIDEO_FORMAT] = format.name }
    }

    suspend fun setDefaultImageFormat(format: OutputFormat) {
        context.dataStore.edit { it[Keys.DEFAULT_IMAGE_FORMAT] = format.name }
    }

    suspend fun setDefaultQuality(quality: Int) {
        context.dataStore.edit { it[Keys.DEFAULT_QUALITY] = quality.coerceIn(50, 100) }
    }
}
