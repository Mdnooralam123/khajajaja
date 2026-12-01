package com.myra.ai.settings

import android.content.Context
import androidx.datastore.core.IOException
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.myra.ai.smart.ModeId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

private val Context.myraDataStore by preferencesDataStore(name = "myra_settings")

class SettingsStore(context: Context) {

    private val dataStore = context.applicationContext.myraDataStore

    object Keys {
        val LANGUAGE = stringPreferencesKey("language")
        val SPEECH_RATE = floatPreferencesKey("speech_rate")
        val PITCH = floatPreferencesKey("pitch")
        val READ_NOTIFICATIONS = booleanPreferencesKey("read_notifications")
        val READ_WHATSAPP = booleanPreferencesKey("read_whatsapp")
        val READ_TELEGRAM = booleanPreferencesKey("read_telegram")
        val READ_GMAIL = booleanPreferencesKey("read_gmail")
        val READ_OTHER = booleanPreferencesKey("read_other")
        val PRIVATE_MODE = booleanPreferencesKey("private_mode")
        val ACTIVE_MODE = stringPreferencesKey("active_mode")
        val FAVORITES = stringSetPreferencesKey("favorites")
    }

    val settings: Flow<MyraSettings> = dataStore.data
        .catch { error ->
            // Unreadable preferences fall back to defaults instead of crashing the app.
            if (error is IOException) emit(emptyPreferences()) else throw error
        }
        .map { p -> p.toSettings() }

    suspend fun <T> put(key: Preferences.Key<T>, value: T) {
        dataStore.edit { it[key] = value }
    }

    suspend fun setActiveMode(mode: ModeId?) {
        dataStore.edit { prefs ->
            if (mode == null) prefs.remove(Keys.ACTIVE_MODE) else prefs.set(Keys.ACTIVE_MODE, mode.name)
        }
    }

    suspend fun toggleFavorite(packageName: String) {
        dataStore.edit { prefs ->
            val current = prefs[Keys.FAVORITES] ?: emptySet()
            prefs[Keys.FAVORITES] = if (packageName in current) current - packageName else current + packageName
        }
    }

    private fun Preferences.toSettings() = MyraSettings(
        language = this[Keys.LANGUAGE] ?: "en-IN",
        speechRate = this[Keys.SPEECH_RATE] ?: 1.0f,
        pitch = this[Keys.PITCH] ?: 1.0f,
        readNotifications = this[Keys.READ_NOTIFICATIONS] ?: false,
        readWhatsApp = this[Keys.READ_WHATSAPP] ?: true,
        readTelegram = this[Keys.READ_TELEGRAM] ?: true,
        readGmail = this[Keys.READ_GMAIL] ?: true,
        readOtherApps = this[Keys.READ_OTHER] ?: false,
        privateNotificationMode = this[Keys.PRIVATE_MODE] ?: true,
        activeMode = ModeId.fromName(this[Keys.ACTIVE_MODE]),
        favorites = this[Keys.FAVORITES] ?: emptySet(),
    )
}
