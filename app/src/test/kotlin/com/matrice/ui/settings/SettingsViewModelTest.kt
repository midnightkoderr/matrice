package com.matrice.ui.settings

import com.matrice.FakeQrRepository
import com.matrice.FakeSettingsRepository
import com.matrice.MainDispatcherRule
import com.matrice.domain.model.HistorySource
import com.matrice.domain.model.QrHistoryItem
import com.matrice.domain.model.ThemeMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class SettingsViewModelTest {
    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private val qrRepository = FakeQrRepository()

    // Created on first use, after the rule has set the dispatcher
    private val viewModel by lazy {
        SettingsViewModel(
            settingsRepository = FakeSettingsRepository(),
            qrRepository = qrRepository,
            exportBackup = { true },
            importBackup = { false },
        )
    }
    private val state get() = viewModel.state.value

    @Test
    fun `a new theme applies right away`() {
        viewModel.onChange { it.copy(theme = ThemeMode.LIGHT) }
        viewModel.onChange { it.copy(pureBlack = false) }
        assertEquals(ThemeMode.LIGHT, state.settings?.theme)
        assertEquals(false, state.settings?.pureBlack)
    }

    @Test
    fun `backups and clearing report their result`() {
        viewModel.onExport("file")
        assertEquals(SettingsMessage.BACKUP_SAVED, state.message)
        viewModel.onImport("file")
        assertEquals(SettingsMessage.RESTORE_FAILED, state.message)
        qrRepository.history.value = listOf(QrHistoryItem("a", HistorySource.SCANNED, 0))
        viewModel.onClearHistory()
        assertEquals(SettingsMessage.HISTORY_CLEARED, state.message)
        assertTrue(qrRepository.history.value.isEmpty())
    }
}
