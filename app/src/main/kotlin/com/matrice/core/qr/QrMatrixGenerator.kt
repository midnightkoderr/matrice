package com.matrice.core.qr

import com.google.zxing.EncodeHintType
import com.google.zxing.WriterException
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import com.google.zxing.qrcode.encoder.Encoder
import com.matrice.domain.model.ErrorCorrection

/** The modules of a QR code, without a quiet zone. */
class QrMatrix(val size: Int, private val dark: BooleanArray) {
    init {
        require(dark.size == size * size)
    }

    /** `false` outside the code. */
    operator fun get(x: Int, y: Int): Boolean = x in 0 until size && y in 0 until size && dark[y * size + x]

    /** Whether the module belongs to one of the three 7x7 finder patterns. */
    fun isEye(x: Int, y: Int): Boolean =
        (x < EYE_SIZE && y < EYE_SIZE) || (x >= size - EYE_SIZE && y < EYE_SIZE) || (x < EYE_SIZE && y >= size - EYE_SIZE)

    companion object {
        const val EYE_SIZE = 7
    }
}

object QrMatrixGenerator {
    /** Returns `null` if [content] is empty or too long for a QR code. */
    fun generate(content: String, errorCorrection: ErrorCorrection = ErrorCorrection.M): QrMatrix? {
        if (content.isEmpty()) return null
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
