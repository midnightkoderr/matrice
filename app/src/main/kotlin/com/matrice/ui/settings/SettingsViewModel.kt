package com.matrice.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.matrice.domain.model.AppSettings
import com.matrice.domain.repository.QrRepository
import com.matrice.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class SettingsMessage { BACKUP_SAVED, BACKUP_FAILED, BACKUP_RESTORED, RESTORE_FAILED, HISTORY_CLEARED }

data class SettingsUiState(
    /** `null` until the settings are loaded. */
    val settings: AppSettings? = null,
    /** A backup is being written or read. */
    val busy: Boolean = false,
    val message: SettingsMessage? = null,
)

/** Call all functions on the main thread. */
class SettingsViewModel(
    private val settingsRepository: SettingsRepository,
    private val qrRepository: QrRepository,
    private val exportBackup: suspend (uri: String) -> Boolean,
    private val importBackup: suspend (uri: String) -> Boolean,
) : ViewModel() {
    private val _state = MutableStateFlow(SettingsUiState())
    val state: StateFlow<SettingsUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            settingsRepository.settings.collect { settings -> _state.update { it.copy(settings = settings) } }
        }
    }

    fun onChange(change: (AppSettings) -> AppSettings) {
        viewModelScope.launch { settingsRepository.update(change) }
    }

    fun onExport(uri: String) = work {
        if (exportBackup(uri)) SettingsMessage.BACKUP_SAVED else SettingsMessage.BACKUP_FAILED
    }

    fun onImport(uri: String) = work {
        if (importBackup(uri)) SettingsMessage.BACKUP_RESTORED else SettingsMessage.RESTORE_FAILED
    }

    fun onClearHistory() = work {
        qrRepository.clearHistory()
        SettingsMessage.HISTORY_CLEARED
    }

    fun onMessageShown() = _state.update { it.copy(message = null) }

    private fun work(action: suspend () -> SettingsMessage) {
        if (_state.value.busy) return
        _state.update { it.copy(busy = true) }
        viewModelScope.launch {
            val message = action()
            _state.update { it.copy(busy = false, message = message) }
        }
    }
}
