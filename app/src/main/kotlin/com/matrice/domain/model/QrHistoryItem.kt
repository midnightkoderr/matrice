package com.matrice.domain.model

enum class HistorySource { CREATED, SCANNED }

data class QrHistoryItem(
    /** The exact text in the code. */
    val content: String,
    val source: HistorySource,
    /** Milliseconds since 1970. */
    val createdAt: Long,
    /** `null` for scanned codes. Logos aren't stored. */
    val style: QrStyleConfig? = null,
    /** 0 until it is stored. */
    val id: Long = 0,
    val symbology: Symbology = Symbology.QR,
)
