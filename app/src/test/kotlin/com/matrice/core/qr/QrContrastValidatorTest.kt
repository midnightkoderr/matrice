package com.matrice.core.qr

import com.matrice.domain.model.QrStyleConfig
import org.junit.Assert.assertEquals
import org.junit.Test

class QrContrastValidatorTest {
    private val black = 0xFF000000.toInt()
    private val white = 0xFFFFFFFF.toInt()
    private val yellow = 0xFFFFFF00.toInt()
    private val gray = 0xFF777777.toInt()

    @Test
    fun `contrast is rated by the weakest color`() {
        assertEquals(21.0, QrContrastValidator.contrastRatio(black, white), 0.01)
        assertEquals(QrContrast.GOOD, QrContrastValidator.validate(QrStyleConfig(black, white)))
        assertEquals(QrContrast.INVERTED, QrContrastValidator.validate(QrStyleConfig(white, black)))
        assertEquals(QrContrast.LOW, QrContrastValidator.validate(QrStyleConfig(yellow, white)))
        assertEquals(QrContrast.LOW, QrContrastValidator.validate(QrStyleConfig(black, white, pupilColor = yellow)))
        assertEquals(QrContrast.LOW, QrContrastValidator.validate(QrStyleConfig(black, gray, eyeColor = white)))
    }
}
