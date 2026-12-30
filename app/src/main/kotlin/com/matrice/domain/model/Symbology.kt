package com.matrice.domain.model

/** The kind of code. [linear] ones are rows of bars and hold a short line of text. */
enum class Symbology(val linear: Boolean = false) {
    QR,
    DATA_MATRIX,
    AZTEC,
    PDF_417,
    EAN_13(linear = true),
    EAN_8(linear = true),
    UPC_A(linear = true),
    UPC_E(linear = true),
    CODE_128(linear = true),
    CODE_39(linear = true),
    CODE_93(linear = true),
    CODABAR(linear = true),
    ITF(linear = true),
}
