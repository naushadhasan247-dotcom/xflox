package com.arshfaris.xflox.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.arshfaris.xflox.model.UserAppPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

private val Context.xfloxDataStore by preferencesDataStore(name = "xflox_user_prefs")

class UserPreferencesStore(private val context: Context) {

    private object Keys {
        val HIDDEN_WORDS = stringSetPreferencesKey("hidden_words")
        val FAVORITES_UIDS = stringSetPreferencesKey("favorites_uids")
        val MUTED_UIDS = stringSetPreferencesKey("muted_uids")
        val SHOW_LIKE_SHARE_COUNTS = booleanPreferencesKey("show_like_share_counts")
        val DATA_SAVER = booleanPreferencesKey("data_saver_enabled")
        val ALLOW_DOWNLOADS = booleanPreferencesKey("allow_downloads")
        val HIGH_CONTRAST_CAPTIONS = booleanPreferencesKey("high_contrast_captions")
        val LANGUAGE_LABEL = stringPreferencesKey("language_label")
        val TEEN_SUPERVISION = booleanPreferencesKey("teen_supervision_enabled")
        val CONTENT_PREF = stringPreferencesKey("content_preference_mode")
        val ACCOUNT_TYPE = stringPreferencesKey("account_type")
    }

    val preferences: Flow<UserAppPreferences> = context.xfloxDataStore.data
        .catch { emit(androidx.datastore.preferences.core.emptyPreferences()) }
        .map { prefs ->
            UserAppPreferences(
                hiddenWords = prefs[Keys.HIDDEN_WORDS]?.sorted().orEmpty(),
                favoritesUids = prefs[Keys.FAVORITES_UIDS].orEmpty(),
                mutedUids = prefs[Keys.MUTED_UIDS].orEmpty(),
                showLikeShareCounts = prefs[Keys.SHOW_LIKE_SHARE_COUNTS] ?: true,
                dataSaverEnabled = prefs[Keys.DATA_SAVER] ?: false,
                allowDownloads = prefs[Keys.ALLOW_DOWNLOADS] ?: true,
                highContrastCaptions = prefs[Keys.HIGH_CONTRAST_CAPTIONS] ?: false,
                languageLabel = prefs[Keys.LANGUAGE_LABEL] ?: "English (Auto-Translate)",
                teenSupervisionEnabled = prefs[Keys.TEEN_SUPERVISION] ?: false,
                contentPreferenceMode = prefs[Keys.CONTENT_PREF] ?: "Balanced",
                accountType = prefs[Keys.ACCOUNT_TYPE] ?: "Personal"
            )
        }

    suspend fun addHiddenWord(word: String) {
        val clean = word.trim().lowercase()
        if (clean.isBlank()) return
        context.xfloxDataStore.edit { prefs ->
            val current = prefs[Keys.HIDDEN_WORDS].orEmpty()
            prefs[Keys.HIDDEN_WORDS] = current + clean
        }
    }

    suspend fun removeHiddenWord(word: String) {
        context.xfloxDataStore.edit { prefs ->
            val current = prefs[Keys.HIDDEN_WORDS].orEmpty()
            prefs[Keys.HIDDEN_WORDS] = current - word
        }
    }

    suspend fun toggleFavorite(uid: String) {
        context.xfloxDataStore.edit { prefs ->
            val current = prefs[Keys.FAVORITES_UIDS].orEmpty()
            prefs[Keys.FAVORITES_UIDS] = if (uid in current) current - uid else current + uid
        }
    }

    suspend fun toggleMuted(uid: String) {
        context.xfloxDataStore.edit { prefs ->
            val current = prefs[Keys.MUTED_UIDS].orEmpty()
            prefs[Keys.MUTED_UIDS] = if (uid in current) current - uid else current + uid
        }
    }

    suspend fun setShowLikeShareCounts(show: Boolean) {
        context.xfloxDataStore.edit { it[Keys.SHOW_LIKE_SHARE_COUNTS] = show }
    }

    suspend fun setDataSaver(enabled: Boolean) {
        context.xfloxDataStore.edit { it[Keys.DATA_SAVER] = enabled }
    }

    suspend fun setAllowDownloads(allowed: Boolean) {
        context.xfloxDataStore.edit { it[Keys.ALLOW_DOWNLOADS] = allowed }
    }

    suspend fun setHighContrastCaptions(enabled: Boolean) {
        context.xfloxDataStore.edit { it[Keys.HIGH_CONTRAST_CAPTIONS] = enabled }
    }

    suspend fun setLanguageLabel(label: String) {
        context.xfloxDataStore.edit { it[Keys.LANGUAGE_LABEL] = label }
    }

    suspend fun setTeenSupervision(enabled: Boolean) {
        context.xfloxDataStore.edit { it[Keys.TEEN_SUPERVISION] = enabled }
    }

    suspend fun setContentPreferenceMode(mode: String) {
        context.xfloxDataStore.edit { it[Keys.CONTENT_PREF] = mode }
    }

    suspend fun setAccountType(type: String) {
        context.xfloxDataStore.edit { it[Keys.ACCOUNT_TYPE] = type }
    }
}
