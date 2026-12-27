package com.wenbo.dailyquestions.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

data class AppSettings(
    val reminderEnabled: Boolean = false,
    val reminderHour: Int = 21,
    val reminderMinute: Int = 0,
)

private val android.content.Context.dataStore: DataStore<Preferences> by
    preferencesDataStore(name = "settings")

/**
 * 应用设置。除提醒外，还保存“默认问题是否已初始化”的一次性标志：
 * 初始化后即使用户删光问题，也不会被自动“复活”。
 */
class SettingsRepository(private val context: android.content.Context) {

    private object Keys {
        val REMINDER_ENABLED = booleanPreferencesKey("reminder_enabled")
        val REMINDER_HOUR = intPreferencesKey("reminder_hour")
        val REMINDER_MINUTE = intPreferencesKey("reminder_minute")
        val QUESTIONS_SEEDED = booleanPreferencesKey("questions_seeded")
    }

    val settings: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        AppSettings(
            reminderEnabled = prefs[Keys.REMINDER_ENABLED] ?: false,
            reminderHour = (prefs[Keys.REMINDER_HOUR] ?: 21).coerceIn(0, 23),
            reminderMinute = (prefs[Keys.REMINDER_MINUTE] ?: 0).coerceIn(0, 59),
        )
    }

    suspend fun setReminder(enabled: Boolean, hour: Int, minute: Int) {
        context.dataStore.edit {
            it[Keys.REMINDER_ENABLED] = enabled
            it[Keys.REMINDER_HOUR] = hour.coerceIn(0, 23)
            it[Keys.REMINDER_MINUTE] = minute.coerceIn(0, 59)
        }
    }

    suspend fun isQuestionsSeeded(): Boolean =
        context.dataStore.data.map { it[Keys.QUESTIONS_SEEDED] ?: false }.first()

    suspend fun markQuestionsSeeded() {
        context.dataStore.edit { it[Keys.QUESTIONS_SEEDED] = true }
    }
}
