package com.matrice.domain.parser

import com.matrice.domain.model.Symbology
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BarcodeTextTest {
    private fun normalize(symbology: Symbology, input: String) = BarcodeText.normalize(symbology, input)

    @Test
    fun `missing check digits are added`() {
        assertEquals("5901234123457", normalize(Symbology.EAN_13, "590123412345"))
        assertEquals("96385074", normalize(Symbology.EAN_8, "9638507"))
        assertEquals("036000291452", normalize(Symbology.UPC_A, "03600029145"))
        assertEquals("04252614", normalize(Symbology.UPC_E, "0425261"))
    }

    @Test
    fun `wrong input is refused`() {
        assertNull(normalize(Symbology.EAN_13, "5901234123450"))
        assertNull(normalize(Symbology.EAN_8, "123456"))
        assertNull(normalize(Symbology.UPC_A, "03600029145a"))
        assertNull(normalize(Symbology.UPC_E, "24252614"))
        assertNull(normalize(Symbology.CODE_128, "Grüße"))
        assertNull(normalize(Symbology.CODE_128, "x".repeat(81)))
    }
}
