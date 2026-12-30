package com.matrice.domain.model

import kotlinx.serialization.Serializable

/** How a QR code looks. Colors are opaque ARGB values. */
@Serializable
data class QrStyleConfig(
    val foreground: Int = 0xFF000000.toInt(),
    val background: Int = 0xFFFFFFFF.toInt(),
    /** `null` follows [foreground]. */
    val eyeColor: Int? = null,
    /** `null` follows the eye color. */
    val pupilColor: Int? = null,
    val pixel: PixelStyle = PixelStyle.SHARP,
    val eye: EyeStyle = EyeStyle.SHARP,
    val pupil: PupilStyle = PupilStyle.SQUARE,
    val frame: FrameStyle = FrameStyle.NONE,
    val errorCorrection: ErrorCorrection = ErrorCorrection.M,
    /** Side of the center logo as a part of the code's side, up to [MAX_LOGO_SCALE]. 0 means no logo. */
    val logoScale: Float = 0f,
    val gradient: Gradient = Gradient.NONE,
    /** The color that the code blends into from [foreground]. */
    val gradientColor: Int? = null,
) {
    /** `null` if the code has a single color. */
    val activeGradientColor: Int? get() = gradientColor.takeIf { gradient != Gradient.NONE }

    val resolvedEyeColor: Int get() = eyeColor ?: foreground
    val resolvedPupilColor: Int get() = pupilColor ?: resolvedEyeColor

    /** A logo hides modules, so it always gets the strongest error correction. */
    val effectiveErrorCorrection: ErrorCorrection
        get() = if (logoScale > 0f) ErrorCorrection.H else errorCorrection

    companion object {
        const val MAX_LOGO_SCALE = 0.25f
    }
}

/** [LINEAR] runs from the top left to the bottom right, [RADIAL] from the center outwards. */
enum class Gradient { NONE, LINEAR, RADIAL }

enum class ErrorCorrection { L, M, Q, H }

enum class PixelStyle {
    SHARP, SOFT, ROUND, DOTS, LIQUID, GLUED, SMOOTH, BLOB, DIAMOND, CROSS, STAR, TRIANGLE, HEX, PLUS,
    HEART, SPARK, CHEVRON, WAVE, PINCH, V_LINE, H_LINE,
}

enum class EyeStyle { SHARP, SOFT, ROUND, PILL, DOT, SHIELD, HEX, OCT }

enum class PupilStyle {
    DOT, SQUARE, DIAMOND, CROSS, HEX, OCT, SHIELD, STAR, HEART, BLOB, DOME, OVAL, PENTA, SCALLOP, CLOUD,
    DROP, GRID,

    /** No shape of its own: repeats the eye's shape, because a code without pupils can't be scanned. */
    NONE,
}

enum class FrameStyle { NONE, THIN, ROUND, THICK, DASH, DOT, DOUBLE }
