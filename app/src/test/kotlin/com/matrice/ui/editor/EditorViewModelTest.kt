package com.matrice.ui.editor

import com.matrice.core.qr.QrContrast
import com.matrice.core.qr.QrContrastValidator
import com.matrice.domain.model.PixelStyle
import com.matrice.domain.model.QrStyleConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class EditorViewModelTest {
    private val viewModel = EditorViewModel(
        loadLogo = { null },
        saveDesign = { _, _, _ -> false },
        createShareFile = { null },
    )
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
    fun `all presets are different and scan well`() {
        val styles = colorPresets.map { it.applyTo(QrStyleConfig()) }
        assertEquals(28, styles.toSet().size)
        styles.forEach { assertEquals(it.toString(), QrContrast.GOOD, QrContrastValidator.validate(it)) }
    }
}
