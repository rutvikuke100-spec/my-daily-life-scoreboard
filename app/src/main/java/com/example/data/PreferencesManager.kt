package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.scorecardDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "jivansankalp_prefs"
)

class PreferencesManager(private val context: Context) {
    private object Keys {
        val USER_NAME = stringPreferencesKey("user_name")
        val REMINDER_ENABLED = booleanPreferencesKey("reminder_enabled")
        val REMINDER_HOUR = intPreferencesKey("reminder_hour")
        val REMINDER_MINUTE = intPreferencesKey("reminder_minute")
        val APP_LANGUAGE = stringPreferencesKey("app_language")
    }

    val userNameFlow: Flow<String> = context.scorecardDataStore.data.map { prefs ->
        prefs[Keys.USER_NAME] ?: ""
    }

    val languageFlow: Flow<AppLanguage> = context.scorecardDataStore.data.map { prefs ->
        AppLanguage.fromCode(prefs[Keys.APP_LANGUAGE] ?: AppLanguage.MR.code)
    }

    val reminderSettingsFlow: Flow<ReminderSettings> = context.scorecardDataStore.data.map { prefs ->
        ReminderSettings(
            enabled = prefs[Keys.REMINDER_ENABLED] ?: false,
            hour = prefs[Keys.REMINDER_HOUR] ?: 21,
            minute = prefs[Keys.REMINDER_MINUTE] ?: 0
        )
    }

    suspend fun saveUserName(name: String) {
        context.scorecardDataStore.edit { prefs ->
            prefs[Keys.USER_NAME] = name
        }
    }

    suspend fun saveLanguage(language: AppLanguage) {
        context.scorecardDataStore.edit { prefs ->
            prefs[Keys.APP_LANGUAGE] = language.code
        }
    }

    suspend fun saveReminderSettings(settings: ReminderSettings) {
        context.scorecardDataStore.edit { prefs ->
            prefs[Keys.REMINDER_ENABLED] = settings.enabled
            prefs[Keys.REMINDER_HOUR] = settings.hour
            prefs[Keys.REMINDER_MINUTE] = settings.minute
        }
    }
}
