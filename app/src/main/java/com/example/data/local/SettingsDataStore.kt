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
import kotlinx.coroutines.flow.first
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
        val RECENT_SEARCHES = stringPreferencesKey("recent_searches")
        val ADMIN_SALT = stringPreferencesKey("admin_credential_salt")
        val ADMIN_HASH = stringPreferencesKey("admin_credential_hash")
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

    val recentSearchesFlow: Flow<List<String>> = context.dataStore.data.map { prefs ->
        val raw = prefs[Keys.RECENT_SEARCHES].orEmpty()
        if (raw.isBlank()) emptyList()
        else raw.split("|||").filter { it.isNotBlank() }
    }

    suspend fun addRecentSearch(query: String) {
        val cleaned = query.trim().replace("|||", " ")
        if (cleaned.length < 2) return
        context.dataStore.edit { prefs ->
            val existing = prefs[Keys.RECENT_SEARCHES].orEmpty()
                .split("|||")
                .filter { it.isNotBlank() && !it.equals(cleaned, ignoreCase = true) }
            val updated = (listOf(cleaned) + existing).take(10)
            prefs[Keys.RECENT_SEARCHES] = updated.joinToString("|||")
        }
    }

    suspend fun removeRecentSearch(query: String) {
        context.dataStore.edit { prefs ->
            val existing = prefs[Keys.RECENT_SEARCHES].orEmpty()
                .split("|||")
                .filter { it.isNotBlank() && !it.equals(query, ignoreCase = true) }
            prefs[Keys.RECENT_SEARCHES] = existing.joinToString("|||")
        }
    }

    suspend fun clearRecentSearches() {
        context.dataStore.edit { it.remove(Keys.RECENT_SEARCHES) }
    }

    val hasAdminCredentialFlow: Flow<Boolean> = context.dataStore.data.map { prefs ->
        !prefs[Keys.ADMIN_SALT].isNullOrBlank() && !prefs[Keys.ADMIN_HASH].isNullOrBlank()
    }

    suspend fun saveAdminCredential(secret: String) {
        val (salt, hash) = AdminCrypto.hashSecret(secret)
        context.dataStore.edit { prefs ->
            prefs[Keys.ADMIN_SALT] = salt
            prefs[Keys.ADMIN_HASH] = hash
        }
    }

    suspend fun verifyAdminCredential(secret: String): Boolean {
        val prefs = context.dataStore.data.first()
        val salt = prefs[Keys.ADMIN_SALT].orEmpty()
        val hash = prefs[Keys.ADMIN_HASH].orEmpty()
        return AdminCrypto.verifySecret(secret, salt, hash)
    }
}
