package com.matrice.domain.model

/** A look that the user saved, without a logo. Names are unique. */
data class StyleTemplate(val name: String, val style: QrStyleConfig, val id: Long = 0)
