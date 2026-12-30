package com.matrice.ui.scanner

import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import zxingcpp.BarcodeReader

internal fun qrReader() = BarcodeReader(
    BarcodeReader.Options(
        formats = setOf(BarcodeReader.Format.QR_CODE),
        tryHarder = true,
        tryRotate = true,
        tryInvert = true,
        tryDownscale = true,
        maxNumberOfSymbols = 1,
        textMode = BarcodeReader.TextMode.PLAIN,
    ),
)

internal fun List<BarcodeReader.Result>.firstText(): String? = firstNotNullOfOrNull { result ->
    result.text?.takeIf { it.isNotEmpty() }
}

/** Reports the text of each camera frame that shows a QR code, on the analysis thread. */
class ZxingAnalyzer(private val onResult: (String) -> Unit) : ImageAnalysis.Analyzer {
    private val reader = qrReader()

    override fun analyze(image: ImageProxy) {
        val text = image.use { reader.read(it).firstText() }
        if (text != null) onResult(text)
    }
}
