package com.matrice.data.local

import com.matrice.domain.model.HistorySource
import com.matrice.domain.model.QrHistoryItem
import com.matrice.domain.model.QrStyleConfig
import com.matrice.domain.model.StyleTemplate
import com.matrice.domain.model.Symbology
import com.matrice.domain.repository.QrRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/** Reads styles from other app versions: unknown values become the defaults. */
internal val styleJson = Json {
    ignoreUnknownKeys = true
    coerceInputValues = true
    encodeDefaults = true
}

class QrRepositoryImpl(private val dao: QrDao) : QrRepository {
    override val history: Flow<List<QrHistoryItem>> = dao.history().map { items -> items.map { it.toModel() } }

    override val templates: Flow<List<StyleTemplate>> = dao.templates().map { items ->
        items.map { StyleTemplate(it.name, decodeStyle(it.style) ?: QrStyleConfig(), it.id) }
    }

    override suspend fun addToHistory(item: QrHistoryItem) = dao.putHistory(item.toEntity())

    override suspend fun deleteFromHistory(id: Long) = dao.deleteHistory(id)

    override suspend fun clearHistory() = dao.clearHistory()

    override suspend fun saveTemplate(template: StyleTemplate) = dao.putTemplate(template.toEntity())

    override suspend fun deleteTemplate(id: Long) = dao.deleteTemplate(id)

    override suspend fun addMissing(history: List<QrHistoryItem>, templates: List<StyleTemplate>) {
        dao.addMissingHistory(history.map { it.toEntity() })
        dao.addMissingTemplates(templates.map { it.toEntity() })
    }

    // Entities get a new id: the names and contents decide what is replaced

    private fun QrHistoryItem.toEntity() = HistoryEntity(
        content, source.name, createdAt, style?.let(::encodeStyle), symbology.name,
    )

    private fun StyleTemplate.toEntity() = TemplateEntity(name, encodeStyle(style))

    private fun HistoryEntity.toModel() = QrHistoryItem(
        content = content,
        source = HistorySource.entries.find { it.name == source } ?: HistorySource.SCANNED,
        createdAt = createdAt,
        style = style?.let(::decodeStyle),
        id = id,
        symbology = Symbology.entries.find { it.name == symbology } ?: Symbology.QR,
    )

    private fun encodeStyle(style: QrStyleConfig): String = styleJson.encodeToString(style)

    private fun decodeStyle(json: String): QrStyleConfig? = try {
        styleJson.decodeFromString<QrStyleConfig>(json)
    } catch (_: SerializationException) {
        null
    }
}
