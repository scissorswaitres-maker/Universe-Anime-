package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.PlayerQuality
import com.example.data.model.UserSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "kiroanime_settings")

class SettingsDataStore(private val context: Context) {
    private object Keys {
        val AUTO_NEXT = booleanPreferencesKey("auto_next_episode")
        val SHOW_SUBTITLES = booleanPreferencesKey("show_subtitles")
        val DEFAULT_QUALITY = stringPreferencesKey("default_quality")
        val SKIP_INTRO_SEC = intPreferencesKey("skip_intro_seconds")
        val AMOLED_BLACK = booleanPreferencesKey("amoled_black")
        val DARK_THEME = booleanPreferencesKey("dark_theme")
    }

    val settingsFlow: Flow<UserSettings> = context.dataStore.data.map { prefs ->
        val qualityName = prefs[Keys.DEFAULT_QUALITY] ?: PlayerQuality.HD_720.name
        val quality = runCatching { PlayerQuality.valueOf(qualityName) }.getOrDefault(PlayerQuality.HD_720)
        UserSettings(
            autoNextEpisode = prefs[Keys.AUTO_NEXT] ?: true,
            showSubtitles = prefs[Keys.SHOW_SUBTITLES] ?: true,
            defaultQuality = quality,
            skipIntroSeconds = prefs[Keys.SKIP_INTRO_SEC] ?: 85,
            amoledBlack = prefs[Keys.AMOLED_BLACK] ?: false,
            darkTheme = prefs[Keys.DARK_THEME] ?: true,
        )
    }

    suspend fun setAutoNext(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_NEXT] = enabled }
    }

    suspend fun setShowSubtitles(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SHOW_SUBTITLES] = enabled }
    }

    suspend fun setDefaultQuality(quality: PlayerQuality) {
        context.dataStore.edit { it[Keys.DEFAULT_QUALITY] = quality.name }
    }

    suspend fun setSkipIntroSeconds(seconds: Int) {
        context.dataStore.edit { it[Keys.SKIP_INTRO_SEC] = seconds }
    }

    suspend fun setAmoledBlack(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AMOLED_BLACK] = enabled }
    }

    suspend fun setDarkTheme(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DARK_THEME] = enabled }
    }
}
