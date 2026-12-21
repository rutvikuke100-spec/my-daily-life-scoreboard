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
import kotlinx.coroutines.flow.first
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
        val STRUCTURE_VERSION = intPreferencesKey("checklist_structure_version")

        fun sectionTitle(section: SectionId) =
            stringPreferencesKey("custom_section_title_${section.code}")
    }

    val userNameFlow: Flow<String> = context.scorecardDataStore.data.map { prefs ->
        prefs[Keys.USER_NAME] ?: ""
    }

    val languageFlow: Flow<AppLanguage> = context.scorecardDataStore.data.map { prefs ->
        AppLanguage.fromCode(prefs[Keys.APP_LANGUAGE] ?: AppLanguage.MR.code)
    }

    val sectionTitlesFlow: Flow<Map<SectionId, String>> = context.scorecardDataStore.data.map { prefs ->
        SectionId.entries.associateWith { sec ->
            prefs[Keys.sectionTitle(sec)].orEmpty()
        }
    }

    val reminderSettingsFlow: Flow<ReminderSettings> = context.scorecardDataStore.data.map { prefs ->
        ReminderSettings(
            enabled = prefs[Keys.REMINDER_ENABLED] ?: false,
            hour = prefs[Keys.REMINDER_HOUR] ?: 21,
            minute = prefs[Keys.REMINDER_MINUTE] ?: 0
        )
    }

    suspend fun getStructureVersion(): Int {
        return context.scorecardDataStore.data.first()[Keys.STRUCTURE_VERSION] ?: 0
    }

    suspend fun setStructureVersion(version: Int) {
        context.scorecardDataStore.edit { prefs ->
            prefs[Keys.STRUCTURE_VERSION] = version
        }
    }

    suspend fun saveSectionTitle(section: SectionId, title: String) {
        context.scorecardDataStore.edit { prefs ->
            prefs[Keys.sectionTitle(section)] = title.trim()
        }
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
