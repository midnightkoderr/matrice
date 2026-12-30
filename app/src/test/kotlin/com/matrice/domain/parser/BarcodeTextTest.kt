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
        assertNull(normalize(Symbology.CODE_93, "Grüße"))
        listOf("", "A*B", "Straße", "A".repeat(81)).forEach { assertNull(it, normalize(Symbology.CODE_39, it)) }
        listOf("1", "A12", "12B", "E12E", "1A2").forEach { assertNull(it, normalize(Symbology.CODABAR, it)) }
        listOf("1234", "1234567", "12345a", "1".repeat(82)).forEach { assertNull(it, normalize(Symbology.ITF, it)) }
    }

    @Test
    fun `input is turned into what the format can hold`() {
        assertEquals("AB-12 +", normalize(Symbology.CODE_39, "ab-12 +"))
        assertEquals("A12-34A", normalize(Symbology.CODABAR, "12-34"))
        assertEquals("B12-34D", normalize(Symbology.CODABAR, " b12-34d "))
        assertEquals("00012345678905", normalize(Symbology.ITF, "00012345678905"))
    }
}
