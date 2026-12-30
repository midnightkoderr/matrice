package com.matrice.domain.parser

import com.google.zxing.oned.UPCEReader
import com.matrice.domain.model.Symbology

/** What a linear barcode can hold. */
object BarcodeText {
    const val MAX_CODE_128_LENGTH = 80

    /**
     * Returns the text to put into the code, with the check digit added if it was left out,
     * or `null` if [symbology] can't hold [input]. Codes that aren't [Symbology.linear] take any text.
     */
    fun normalize(symbology: Symbology, input: String): String? = when (symbology) {
        Symbology.QR, Symbology.DATA_MATRIX, Symbology.AZTEC -> input.ifEmpty { null }
        Symbology.EAN_13 -> digits(input.trim(), 13)
        Symbology.EAN_8 -> digits(input.trim(), 8)
        Symbology.UPC_A -> digits(input.trim(), 12)
        Symbology.UPC_E -> upcE(input.trim())
        Symbology.CODE_128 -> input.takeIf {
            it.length in 1..MAX_CODE_128_LENGTH && it.all { char -> char.code in 32..126 }
        }
    }

    private fun digits(text: String, length: Int): String? {
        if (text.any { it !in '0'..'9' }) return null
        return when (text.length) {
            length - 1 -> text + checkDigit(text)
            length -> text.takeIf { checkDigit(it.dropLast(1)) == it.last() }
            else -> null
        }
    }

    /** UPC-E is a short form of UPC-A and has that code's check digit. */
    private fun upcE(text: String): String? {
        if (text.length !in 7..8 || text.any { it !in '0'..'9' } || text[0] !in "01") return null
        val check = checkDigit(UPCEReader.convertUPCEtoUPCA(text.take(7)).take(11))
        return (text.take(7) + check).takeIf { text.length == 7 || text == it }
    }

    private fun checkDigit(data: String): Char {
        val sum = data.reversed().withIndex().sumOf { (index, char) -> (char - '0') * if (index % 2 == 0) 3 else 1 }
        return '0' + (10 - sum % 10) % 10
    }
}
