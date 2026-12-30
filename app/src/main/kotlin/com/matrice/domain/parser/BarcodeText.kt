package com.matrice.domain.parser

import com.google.zxing.oned.UPCEReader
import com.matrice.domain.model.Symbology

/** What a linear barcode can hold. */
object BarcodeText {
    /** For the formats without a fixed length. */
    const val MAX_LENGTH = 80
    private const val MIN_ITF_LENGTH = 6

    private val code39 = Regex("[0-9A-Z .$/+%-]+")
    private val codabar = Regex("([A-D]?)([0-9$:/.+-]{2,})([A-D]?)")

    /**
     * Returns the text to put into the code, or `null` if [symbology] can't hold [input].
     * A missing check digit is added, and so are missing start and stop letters.
     * Codes that aren't [Symbology.linear] take any text.
     */
    fun normalize(symbology: Symbology, input: String): String? = when (symbology) {
        Symbology.QR, Symbology.DATA_MATRIX, Symbology.AZTEC, Symbology.PDF_417 -> input.ifEmpty { null }
        Symbology.EAN_13 -> digits(input.trim(), 13)
        Symbology.EAN_8 -> digits(input.trim(), 8)
        Symbology.UPC_A -> digits(input.trim(), 12)
        Symbology.UPC_E -> upcE(input.trim())
        Symbology.CODE_128, Symbology.CODE_93 -> input.takeIf {
            it.length in 1..MAX_LENGTH && it.all { char -> char.code in 32..126 }
        }
        Symbology.CODE_39 -> upperCase(input).takeIf { it.length <= MAX_LENGTH && code39.matches(it) }
        Symbology.CODABAR -> codabar(upperCase(input.trim()))
        // Two digits share each group of bars
        Symbology.ITF -> input.trim().takeIf {
            it.length in MIN_ITF_LENGTH..MAX_LENGTH && it.length % 2 == 0 && it.all { char -> char in '0'..'9' }
        }
    }

    /** Only touches a to z, because other letters can turn into valid ones. */
    private fun upperCase(text: String) = text.map { if (it in 'a'..'z') it - 32 else it }.joinToString("")

    /** Scanners return the start and stop letters, so they are part of the text. A is the usual one. */
    private fun codabar(text: String): String? {
        val (start, data, stop) = codabar.matchEntire(text)?.destructured ?: return null
        if (start.isEmpty() != stop.isEmpty()) return null
        return (if (start.isEmpty()) "A${data}A" else text).takeIf { it.length <= MAX_LENGTH }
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
