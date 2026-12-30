package com.matrice.core.qr

import com.matrice.domain.model.QrStyleConfig
import kotlin.math.pow

enum class QrContrast {
    GOOD,

    /** The code is lighter than its background, which some scanners can't read. */
    INVERTED,

    /** Too little contrast to scan reliably. */
    LOW,
}

object QrContrastValidator {
    const val MIN_RATIO = 3.0

    /** Rates the weakest of the pixel, gradient, eye and pupil colors against the background. */
    fun validate(style: QrStyleConfig): QrContrast {
        val colors = listOfNotNull(
            style.foreground, style.activeGradientColor, style.resolvedEyeColor, style.resolvedPupilColor,
        )
        val background = luminance(style.background)
        val lighter = colors.count { luminance(it) > background }
        return when {
            colors.any { contrastRatio(it, style.background) < MIN_RATIO } -> QrContrast.LOW
            lighter == 0 -> QrContrast.GOOD
            lighter == colors.size -> QrContrast.INVERTED
            // Some parts lighter and some darker than the background: no scanner can read that
            else -> QrContrast.LOW
        }
    }

    /** WCAG contrast ratio, from 1 to 21. */
    fun contrastRatio(first: Int, second: Int): Double {
        val a = luminance(first)
        val b = luminance(second)
        return (maxOf(a, b) + 0.05) / (minOf(a, b) + 0.05)
    }

    private fun luminance(argb: Int): Double {
        fun channel(shift: Int): Double {
            val value = (argb shr shift and 0xFF) / 255.0
            return if (value <= 0.04045) value / 12.92 else ((value + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * channel(16) + 0.7152 * channel(8) + 0.0722 * channel(0)
    }
}
