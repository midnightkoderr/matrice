package com.matrice.domain.repository

import com.matrice.domain.model.QrHistoryItem
import com.matrice.domain.model.StyleTemplate
import kotlinx.coroutines.flow.Flow

interface QrRepository {
    /** Newest first. */
    val history: Flow<List<QrHistoryItem>>

    /** By name. */
    val templates: Flow<List<StyleTemplate>>

    /** Replaces an older entry with the same content and source. */
    suspend fun addToHistory(item: QrHistoryItem)

    suspend fun deleteFromHistory(id: Long)

    suspend fun clearHistory()

    /** Replaces a template with the same name. */
    suspend fun saveTemplate(template: StyleTemplate)

    suspend fun deleteTemplate(id: Long)

    /** Adds what isn't stored yet and keeps everything else as it is. */
    suspend fun addMissing(history: List<QrHistoryItem>, templates: List<StyleTemplate>)
}
