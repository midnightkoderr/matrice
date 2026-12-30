package com.matrice.data.local

import android.content.ContentResolver
import androidx.core.net.toUri
import com.matrice.domain.model.HistorySource
import com.matrice.domain.model.QrHistoryItem
import com.matrice.domain.model.QrStyleConfig
import com.matrice.domain.model.StyleTemplate
import com.matrice.domain.model.Symbology
import com.matrice.domain.repository.QrRepository
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable

/** Writes the history and the templates to a file that the user picked, and reads them back. */
class JsonBackupManager(private val resolver: ContentResolver, private val repository: QrRepository) {
    /** Returns `false` if the file can't be written. */
    suspend fun exportTo(uri: String): Boolean = withContext(Dispatchers.IO) {
        val json = BackupCodec.encode(repository.history.first(), repository.templates.first())
        try {
            val output = resolver.openOutputStream(uri.toUri(), "wt") ?: return@withContext false
            output.use { it.write(json.toByteArray()) }
            true
        } catch (_: IOException) {
            false
        } catch (_: SecurityException) {
            false
        }
    }

    /** Returns `false`, without changing anything, if the file can't be read or isn't a backup. */
    suspend fun importFrom(uri: String): Boolean = withContext(Dispatchers.IO) {
        val bytes = try {
            resolver.openInputStream(uri.toUri())?.use { it.readNBytes(MAX_BYTES + 1) }
        } catch (_: IOException) {
            null
        } catch (_: SecurityException) {
            null
        }
        // Any file can be picked, even one that doesn't fit into memory
        if (bytes == null || bytes.size > MAX_BYTES) return@withContext false
        val content = BackupCodec.decode(bytes.decodeToString()) ?: return@withContext false
        repository.addMissing(content.history, content.templates)
        true
    }

    private companion object {
        const val MAX_BYTES = 32 * 1024 * 1024
    }
}

class BackupContent(val history: List<QrHistoryItem>, val templates: List<StyleTemplate>)

object BackupCodec {
    private const val VERSION = 1

    // The first property has no default, so that other JSON files are refused
    @Serializable
    private class Backup(
        val matriceBackup: Int,
        val history: List<HistoryEntry> = emptyList(),
        val templates: List<TemplateEntry> = emptyList(),
    )

    @Serializable
    private class HistoryEntry(
        val content: String,
        val source: HistorySource = HistorySource.SCANNED,
        val createdAt: Long,
        val style: QrStyleConfig? = null,
        val symbology: Symbology = Symbology.QR,
    )

    @Serializable
    private class TemplateEntry(val name: String, val style: QrStyleConfig)

    fun encode(history: List<QrHistoryItem>, templates: List<StyleTemplate>): String = styleJson.encodeToString(
        Backup(
            matriceBackup = VERSION,
            history = history.map { HistoryEntry(it.content, it.source, it.createdAt, it.style, it.symbology) },
            templates = templates.map { TemplateEntry(it.name, it.style) },
        ),
    )

    /** Returns `null` if [json] isn't a backup or comes from a newer format. */
    fun decode(json: String): BackupContent? {
        val backup = try {
            styleJson.decodeFromString<Backup>(json)
        } catch (_: IllegalArgumentException) {
            return null
        }
        if (backup.matriceBackup !in 1..VERSION) return null
        return BackupContent(
            history = backup.history
                .filter { it.content.isNotEmpty() }
                .map { QrHistoryItem(it.content, it.source, it.createdAt, it.style?.cleaned(), symbology = it.symbology) },
            templates = backup.templates
                .filter { it.name.isNotBlank() }
                .map { StyleTemplate(it.name.trim(), it.style.cleaned()) },
        )
    }

    /** The file may have been edited: colors must be opaque, and logos aren't part of a backup. */
    private fun QrStyleConfig.cleaned() = copy(
        foreground = foreground or OPAQUE,
        background = background or OPAQUE,
        eyeColor = eyeColor?.or(OPAQUE),
        pupilColor = pupilColor?.or(OPAQUE),
        logoScale = 0f,
        gradientColor = gradientColor?.or(OPAQUE),
    )

    private const val OPAQUE = 0xFF000000.toInt()
}
