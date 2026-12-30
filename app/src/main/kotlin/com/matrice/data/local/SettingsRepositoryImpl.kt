package com.matrice.data.local

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import com.matrice.domain.model.AppSettings
import com.matrice.domain.model.ThemeMode
import com.matrice.domain.repository.SettingsRepository
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

class SettingsRepositoryImpl(private val store: DataStore<Preferences>) : SettingsRepository {
    override val settings: Flow<AppSettings> = store.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { it.toSettings() }

    override suspend fun update(change: (AppSettings) -> AppSettings) {
        try {
            store.edit { preferences ->
                val new = change(preferences.toSettings())
                preferences[THEME] = new.theme.name
                preferences[PURE_BLACK] = new.pureBlack
                preferences[HAPTICS] = new.haptics
                preferences[SOUND_ON_SCAN] = new.soundOnScan
                preferences[KEEP_SCREEN_ON] = new.keepScreenOn
                preferences[AUTO_COPY] = new.autoCopy
            }
        } catch (_: IOException) {
            // The storage is full or broken: the old value stays, which the switch shows as well
        }
    }

    private fun Preferences.toSettings(): AppSettings {
        val default = AppSettings()
        return AppSettings(
            theme = ThemeMode.entries.find { it.name == this[THEME] } ?: default.theme,
            pureBlack = this[PURE_BLACK] ?: default.pureBlack,
            haptics = this[HAPTICS] ?: default.haptics,
            soundOnScan = this[SOUND_ON_SCAN] ?: default.soundOnScan,
            keepScreenOn = this[KEEP_SCREEN_ON] ?: default.keepScreenOn,
            autoCopy = this[AUTO_COPY] ?: default.autoCopy,
        )
    }

    private companion object {
        val THEME = stringPreferencesKey("theme")
        val PURE_BLACK = booleanPreferencesKey("pure_black")
        val HAPTICS = booleanPreferencesKey("haptics")
        val SOUND_ON_SCAN = booleanPreferencesKey("sound_on_scan")
        val KEEP_SCREEN_ON = booleanPreferencesKey("keep_screen_on")
        val AUTO_COPY = booleanPreferencesKey("auto_copy")
    }
}
