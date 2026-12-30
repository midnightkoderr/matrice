package com.matrice.domain.repository

import com.matrice.domain.model.AppSettings
import kotlinx.coroutines.flow.Flow

interface SettingsRepository {
    val settings: Flow<AppSettings>

    suspend fun update(change: (AppSettings) -> AppSettings)
}
