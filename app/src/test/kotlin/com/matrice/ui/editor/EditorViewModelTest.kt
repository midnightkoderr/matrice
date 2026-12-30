package com.matrice.ui.editor

import com.matrice.FakeQrRepository
import com.matrice.MainDispatcherRule
import com.matrice.core.qr.QrContrast
import com.matrice.core.qr.QrContrastValidator
import com.matrice.domain.model.HistorySource
import com.matrice.domain.model.PixelStyle
import com.matrice.domain.model.QrHistoryItem
import com.matrice.domain.model.QrStyleConfig
import com.matrice.domain.model.Symbology
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class EditorViewModelTest {
    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private var saveWorks = false
    private val repository = FakeQrRepository()

    // Created on first use, after the rule has set the dispatcher
    private val viewModel by lazy {
        EditorViewModel(
            loadLogo = { null },
            saveDesign = { _, _, _ -> saveWorks },
            createShareFile = { null },
            repository = repository,
        )
    }
    private val state get() = viewModel.state.value

    @Test
    fun `typing creates and clears the code`() {
        assertNull(state.design)
        viewModel.onFormChange { it.withText(FormField.URL, "example.com") }
        assertEquals("https://example.com", state.content)
        assertNotNull(state.design)
        viewModel.onFormChange { it.withText(FormField.URL, " ") }
        assertNull(state.design)
    }

    @Test
    fun `text that does not fit is reported`() {
        viewModel.onFormChange { it.copy(type = QrType.TEXT).withText(FormField.TEXT, "x".repeat(3000)) }
        assertTrue(state.tooLong)
        assertNull(state.design)
    }

    @Test
    fun `only a logo changes the modules`() {
        viewModel.onFormChange { it.withText(FormField.URL, "example.com") }
        val matrix = state.matrix
        viewModel.onStyleChange { it.copy(pixel = PixelStyle.DOTS, foreground = 0xFF0000FF.toInt()) }
        assertSame(matrix, state.matrix)
        viewModel.onStyleChange { it.copy(logoScale = 0.2f) }
        assertNotSame(matrix, state.matrix)
    }

    @Test
    fun `only codes that were saved go into the history`() {
        viewModel.onFormChange { it.withText(FormField.URL, "example.com") }
        viewModel.onSave("file", ExportFormat.PNG)
        assertEquals(EditorMessage.SAVE_FAILED, state.message)
        assertNull(state.exportedContent)
        assertTrue(repository.history.value.isEmpty())

        saveWorks = true
        viewModel.onSave("file", ExportFormat.PNG)
        assertEquals("https://example.com", state.exportedContent)
        assertEquals("https://example.com", repository.history.value.single().content)
    }

    @Test
    fun `templates keep the size of the logo`() {
        viewModel.onStyleChange { it.copy(pixel = PixelStyle.DOTS, logoScale = 0.2f) }
        viewModel.onTemplateSaved(" Mine ")
        val template = state.templates.single()
        assertEquals("Mine", template.name)
        assertEquals(QrStyleConfig(pixel = PixelStyle.DOTS), template.style)

        viewModel.onStyleChange { it.copy(pixel = PixelStyle.STAR) }
        viewModel.onTemplatePicked(template.style)
        assertEquals(QrStyleConfig(pixel = PixelStyle.DOTS, logoScale = 0.2f), state.style)
    }

    @Test
    fun `a code from the history can be edited again`() {
        val style = QrStyleConfig(pixel = PixelStyle.HEART)
        viewModel.onHistoryItemOpened(QrHistoryItem("tel:123", HistorySource.CREATED, 0, style))
        assertEquals("tel:123", state.content)
        assertEquals(style, state.style)
        viewModel.onHistoryItemOpened(QrHistoryItem("tel:456", HistorySource.SCANNED, 0))
        assertEquals("tel:456", state.content)
        assertEquals(style, state.style)
    }

    @Test
    fun `a barcode needs input that fits its format`() {
        viewModel.onFormChange { it.copy(symbology = Symbology.EAN_13).withText(FormField.BARCODE, "59012341") }
        assertNull(state.design)
        viewModel.onFormChange { it.withText(FormField.BARCODE, "590123412345") }
        assertEquals("5901234123457", state.content)
        assertEquals(Symbology.EAN_13, state.matrix?.symbology)
        viewModel.onFormChange { it.copy(symbology = Symbology.QR).withText(FormField.URL, "example.com") }
        assertEquals("https://example.com", state.content)
    }

    @Test
    fun `a barcode from the history keeps its format`() {
        viewModel.onHistoryItemOpened(
            QrHistoryItem("96385074", HistorySource.SCANNED, 0, symbology = Symbology.EAN_8),
        )
        assertEquals("96385074", state.content)
        assertEquals(Symbology.EAN_8, state.form.symbology)
    }

    @Test
    fun `built-in templates are different and scan well`() {
        val styles = builtInTemplates.map { it.style }
        assertEquals(styles.size, styles.toSet().size)
        styles.forEach { assertEquals(it.toString(), QrContrast.GOOD, QrContrastValidator.validate(it)) }
    }

    @Test
    fun `all presets are different and scan well`() {
        val styles = colorPresets.map { it.applyTo(QrStyleConfig()) }
        assertEquals(28, styles.toSet().size)
        styles.forEach { assertEquals(it.toString(), QrContrast.GOOD, QrContrastValidator.validate(it)) }
    }
}
