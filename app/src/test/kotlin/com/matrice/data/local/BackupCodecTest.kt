package com.matrice.data.local

import com.matrice.domain.model.HistorySource
import com.matrice.domain.model.PixelStyle
import com.matrice.domain.model.QrHistoryItem
import com.matrice.domain.model.QrStyleConfig
import com.matrice.domain.model.StyleTemplate
import com.matrice.domain.model.Symbology
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BackupCodecTest {
    private val style = QrStyleConfig(foreground = 0xFF102030.toInt(), pixel = PixelStyle.LIQUID)

    @Test
    fun `a backup restores everything but the ids`() {
        val history = listOf(
            QrHistoryItem("WIFI:T:WPA;S:a;P:\"b\";;", HistorySource.CREATED, 5, style, id = 7),
            QrHistoryItem("two\nlines ü", HistorySource.SCANNED, 4, id = 6),
            QrHistoryItem("96385074", HistorySource.SCANNED, 3, id = 5, symbology = Symbology.EAN_8),
        )
        val content = checkNotNull(BackupCodec.decode(BackupCodec.encode(history, listOf(StyleTemplate("Mine", style, id = 3)))))
        assertEquals(history.map { it.copy(id = 0) }, content.history)
        assertEquals(listOf(StyleTemplate("Mine", style)), content.templates)
    }

    @Test
    fun `other files and newer formats are refused`() {
        listOf("", "text", "[]", "{}", """{"history":[]}""", """{"matriceBackup":2}""").forEach {
            assertNull(it, BackupCodec.decode(it))
        }
    }

    @Test
    fun `unknown shapes and see-through colors are repaired`() {
        val json = """{"matriceBackup":1,"templates":[{"name":"A","new":1,
            "style":{"foreground":1,"pixel":"FUTURE","logoScale":9}}]}"""
        val template = checkNotNull(BackupCodec.decode(json)).templates.single()
        assertEquals(QrStyleConfig(foreground = 0xFF000001.toInt()), template.style)
    }
}
