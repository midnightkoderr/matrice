package com.matrice

import com.matrice.domain.model.AppSettings
import com.matrice.domain.model.QrHistoryItem
import com.matrice.domain.model.StyleTemplate
import com.matrice.domain.repository.QrRepository
import com.matrice.domain.repository.SettingsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.rules.TestWatcher
import org.junit.runner.Description

/** Runs view model coroutines right away. */
@OptIn(ExperimentalCoroutinesApi::class)
class MainDispatcherRule : TestWatcher() {
    override fun starting(description: Description) = Dispatchers.setMain(UnconfinedTestDispatcher())

    override fun finished(description: Description) = Dispatchers.resetMain()
}

class FakeQrRepository : QrRepository {
    override val history = MutableStateFlow(emptyList<QrHistoryItem>())
    override val templates = MutableStateFlow(emptyList<StyleTemplate>())

    override suspend fun addToHistory(item: QrHistoryItem) = history.update { listOf(item) + it }

    override suspend fun deleteFromHistory(id: Long) = history.update { items -> items.filter { it.id != id } }

    override suspend fun clearHistory() = history.update { emptyList() }

    override suspend fun saveTemplate(template: StyleTemplate) = templates.update { it + template }

    override suspend fun deleteTemplate(id: Long) = templates.update { items -> items.filter { it.id != id } }

    override suspend fun addMissing(history: List<QrHistoryItem>, templates: List<StyleTemplate>) = Unit
}

class FakeSettingsRepository : SettingsRepository {
    override val settings = MutableStateFlow(AppSettings())

    override suspend fun update(change: (AppSettings) -> AppSettings) = settings.update(change)
}
