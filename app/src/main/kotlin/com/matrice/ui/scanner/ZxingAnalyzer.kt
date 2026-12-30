package com.matrice.ui.scanner

import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.matrice.domain.model.Symbology
import zxingcpp.BarcodeReader

/** A code as it was read, with its text in the form that the editor and the history use. */
data class ScannedCode(val text: String, val symbology: Symbology = Symbology.QR)

internal fun codeReader() = BarcodeReader(
    BarcodeReader.Options(
        formats = setOf(
            BarcodeReader.Format.QR_CODE,
            BarcodeReader.Format.DATA_MATRIX,
            BarcodeReader.Format.AZTEC,
            BarcodeReader.Format.PDF_417,
            BarcodeReader.Format.EAN_13,
            BarcodeReader.Format.EAN_8,
            BarcodeReader.Format.UPC_A,
            BarcodeReader.Format.UPC_E,
            BarcodeReader.Format.CODE_128,
            // The extended variant would read "A+B" as "Ab"
            BarcodeReader.Format.CODE_39_STD,
            BarcodeReader.Format.CODE_93,
            BarcodeReader.Format.CODABAR,
            BarcodeReader.Format.ITF,
        ),
        tryHarder = true,
        tryRotate = true,
        tryInvert = true,
        tryDownscale = true,
        maxNumberOfSymbols = 1,
        textMode = BarcodeReader.TextMode.PLAIN,
    ),
)

internal fun List<BarcodeReader.Result>.firstCode(): ScannedCode? = firstNotNullOfOrNull { it.toCode() }

private fun BarcodeReader.Result.toCode(): ScannedCode? {
    val text = text?.takeIf { it.isNotEmpty() } ?: return null
    return when (format) {
        BarcodeReader.Format.DATA_MATRIX -> ScannedCode(text, Symbology.DATA_MATRIX)
        BarcodeReader.Format.AZTEC -> ScannedCode(text, Symbology.AZTEC)
        BarcodeReader.Format.PDF_417 -> ScannedCode(text, Symbology.PDF_417)
        BarcodeReader.Format.EAN_8 -> ScannedCode(text, Symbology.EAN_8)
        BarcodeReader.Format.CODE_128 -> ScannedCode(text, Symbology.CODE_128)
        BarcodeReader.Format.CODE_39, BarcodeReader.Format.CODE_39_STD -> ScannedCode(text, Symbology.CODE_39)
        BarcodeReader.Format.CODE_93 -> ScannedCode(text, Symbology.CODE_93)
        BarcodeReader.Format.CODABAR -> ScannedCode(text, Symbology.CODABAR)
        BarcodeReader.Format.ITF, BarcodeReader.Format.ITF_14 -> ScannedCode(text, Symbology.ITF)
        // The reader reports UPC-A as the EAN-13 that starts with 0, which it is the same as
        BarcodeReader.Format.EAN_13, BarcodeReader.Format.UPC_A ->
            if (text.length == 13 && text.startsWith('0')) {
                ScannedCode(text.drop(1), Symbology.UPC_A)
            } else {
                ScannedCode(text, if (text.length == 12) Symbology.UPC_A else Symbology.EAN_13)
            }
        // The text is the long UPC-A form, and the short one comes separately
        BarcodeReader.Format.UPC_E -> (extra["UPCE"] as? String)?.let { ScannedCode(it, Symbology.UPC_E) }
            ?: ScannedCode(text.takeLast(12), Symbology.UPC_A)
        else -> ScannedCode(text)
    }
}

/** Reports the code of each camera frame that shows one, on the analysis thread. */
class ZxingAnalyzer(private val onResult: (ScannedCode) -> Unit) : ImageAnalysis.Analyzer {
    private val reader = codeReader()

    override fun analyze(image: ImageProxy) {
        val code = image.use { reader.read(it).firstCode() }
        if (code != null) onResult(code)
    }
}
