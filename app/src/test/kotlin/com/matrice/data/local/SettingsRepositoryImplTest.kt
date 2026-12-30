package com.matrice.data.local

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.matrice.domain.model.AppSettings
import com.matrice.domain.model.ThemeMode
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class SettingsRepositoryImplTest {
    @get:Rule
    val folder = TemporaryFolder()

    @Test
    fun `settings start with the defaults and are all stored`() = runBlocking {
        val repository = SettingsRepositoryImpl(
            PreferenceDataStoreFactory.create { folder.root.resolve("settings.preferences_pb") },
        )
        assertEquals(AppSettings(), repository.settings.first())

        val changed = AppSettings(
            theme = ThemeMode.LIGHT,
            pureBlack = false,
            haptics = false,
            soundOnScan = true,
            keepScreenOn = true,
            autoCopy = true,
        )
        repository.update { changed }
        assertEquals(changed, repository.settings.first())
    }
}
