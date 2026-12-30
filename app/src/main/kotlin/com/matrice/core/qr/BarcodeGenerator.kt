package com.matrice.core.qr

import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.MultiFormatWriter
import com.google.zxing.WriterException
import com.google.zxing.datamatrix.encoder.SymbolShapeHint
import com.matrice.domain.model.Symbology
import com.matrice.domain.parser.BarcodeText

/** The modules of every code that isn't a QR code. */
internal object BarcodeGenerator {
    /** A linear code has a single row of modules. */
    fun generate(content: String, symbology: Symbology): QrMatrix? {
        val format = when (symbology) {
            Symbology.QR -> return null
            Symbology.DATA_MATRIX -> BarcodeFormat.DATA_MATRIX
            Symbology.AZTEC -> BarcodeFormat.AZTEC
            Symbology.PDF_417 -> BarcodeFormat.PDF_417
            Symbology.EAN_13 -> BarcodeFormat.EAN_13
            Symbology.EAN_8 -> BarcodeFormat.EAN_8
            Symbology.UPC_A -> BarcodeFormat.UPC_A
            Symbology.UPC_E -> BarcodeFormat.UPC_E
            Symbology.CODE_128 -> BarcodeFormat.CODE_128
            Symbology.CODE_39 -> BarcodeFormat.CODE_39
            Symbology.CODE_93 -> BarcodeFormat.CODE_93
            Symbology.CODABAR -> BarcodeFormat.CODABAR
            Symbology.ITF -> BarcodeFormat.ITF
        }
        val text = BarcodeText.normalize(symbology, content) ?: return null
        val hints = buildMap<EncodeHintType, Any> {
            put(EncodeHintType.MARGIN, 0)
            val ascii = text.all { it.code < 0x80 }
            if (!ascii) put(EncodeHintType.CHARACTER_SET, "UTF-8")
            if (symbology == Symbology.DATA_MATRIX) {
                put(EncodeHintType.DATA_MATRIX_SHAPE, SymbolShapeHint.FORCE_SQUARE)
                // Only this encoder can mark the text as UTF-8
                if (!ascii) put(EncodeHintType.DATA_MATRIX_COMPACT, true)
            }
        }
        // Without a requested size, every module is one bit (PDF417 rows are several bits high)
        val bits = try {
            MultiFormatWriter().encode(text, format, 0, 0, hints)
        } catch (_: WriterException) {
            return null
        } catch (_: IllegalArgumentException) {
            return null
        }
        val width = bits.width
        val height = if (symbology.linear) 1 else bits.height
        val dark = BooleanArray(width * height) { bits.get(it % width, it / width) }
        return QrMatrix(width, dark, height, symbology)
    }
}
