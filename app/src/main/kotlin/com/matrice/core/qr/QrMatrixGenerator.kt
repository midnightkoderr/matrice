package com.matrice.core.qr

import com.google.zxing.EncodeHintType
import com.google.zxing.WriterException
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import com.google.zxing.qrcode.encoder.Encoder
import com.matrice.domain.model.ErrorCorrection
import com.matrice.domain.model.Symbology

/** The modules of a code, without a quiet zone. [size] is the width; linear barcodes and PDF417 aren't square. */
class QrMatrix(
    val size: Int,
    private val dark: BooleanArray,
    val height: Int = size,
    val symbology: Symbology = Symbology.QR,
) {
    init {
        require(dark.size == size * height)
    }

    /** `false` outside the code. */
    operator fun get(x: Int, y: Int): Boolean = x in 0 until size && y in 0 until height && dark[y * size + x]

    /** Whether the module belongs to one of the three 7x7 finder patterns. */
    fun isEye(x: Int, y: Int): Boolean = symbology == Symbology.QR &&
        ((x < EYE_SIZE && y < EYE_SIZE) || (x >= size - EYE_SIZE && y < EYE_SIZE) || (x < EYE_SIZE && y >= size - EYE_SIZE))

    companion object {
        const val EYE_SIZE = 7
    }
}

object QrMatrixGenerator {
    /**
     * Returns `null` if [content] is empty or doesn't fit into a code of this [symbology].
     * [errorCorrection] only applies to QR codes.
     */
    fun generate(
        content: String,
        errorCorrection: ErrorCorrection = ErrorCorrection.M,
        symbology: Symbology = Symbology.QR,
    ): QrMatrix? {
        if (content.isEmpty()) return null
        if (symbology != Symbology.QR) return BarcodeGenerator.generate(content, symbology)
        // Naming the charset adds a header that some readers don't know, so plain ASCII goes without
        val hints: Map<EncodeHintType, String> =
            if (content.all { it.code < 0x80 }) emptyMap() else mapOf(EncodeHintType.CHARACTER_SET to "UTF-8")
        val code = try {
            Encoder.encode(content, errorCorrection.toZxing(), hints)
        } catch (_: WriterException) {
            return null
        }
        val modules = code.matrix
        val size = modules.width
        return QrMatrix(size, BooleanArray(size * size) { modules.get(it % size, it / size).toInt() == 1 })
    }

    private fun ErrorCorrection.toZxing() = when (this) {
        ErrorCorrection.L -> ErrorCorrectionLevel.L
        ErrorCorrection.M -> ErrorCorrectionLevel.M
        ErrorCorrection.Q -> ErrorCorrectionLevel.Q
        ErrorCorrection.H -> ErrorCorrectionLevel.H
    }
}
