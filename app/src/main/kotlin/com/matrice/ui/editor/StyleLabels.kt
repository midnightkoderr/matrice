package com.matrice.ui.editor

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.vector.ImageVector
import com.matrice.R
import com.matrice.domain.model.ErrorCorrection
import com.matrice.domain.model.EyeStyle
import com.matrice.domain.model.FrameStyle
import com.matrice.domain.model.PixelStyle
import com.matrice.domain.model.PupilStyle
import com.matrice.domain.model.Symbology
import com.matrice.ui.icons.MatriceIcons

internal val QrType.icon: ImageVector
    get() = when (this) {
        QrType.URL -> MatriceIcons.Link
        QrType.TEXT -> MatriceIcons.Text
        QrType.WIFI -> MatriceIcons.Wifi
        QrType.EMAIL -> MatriceIcons.Email
        QrType.PHONE -> MatriceIcons.Phone
        QrType.SMS -> MatriceIcons.Sms
        QrType.CONTACT -> MatriceIcons.Contact
        QrType.LOCATION -> MatriceIcons.Location
        QrType.EVENT -> MatriceIcons.Event
        QrType.OTP -> MatriceIcons.Otp
    }

@get:StringRes
internal val PixelStyle.label: Int
    get() = when (this) {
        PixelStyle.SHARP -> R.string.shape_sharp
        PixelStyle.SOFT -> R.string.shape_soft
        PixelStyle.ROUND -> R.string.shape_round
        PixelStyle.DOTS -> R.string.shape_dots
        PixelStyle.LIQUID -> R.string.shape_liquid
        PixelStyle.GLUED -> R.string.shape_glued
        PixelStyle.SMOOTH -> R.string.shape_smooth
        PixelStyle.BLOB -> R.string.shape_blob
        PixelStyle.DIAMOND -> R.string.shape_diamond
        PixelStyle.CROSS -> R.string.shape_cross
        PixelStyle.STAR -> R.string.shape_star
        PixelStyle.TRIANGLE -> R.string.shape_triangle
        PixelStyle.HEX -> R.string.shape_hex
        PixelStyle.PLUS -> R.string.shape_plus
        PixelStyle.HEART -> R.string.shape_heart
        PixelStyle.SPARK -> R.string.shape_spark
        PixelStyle.CHEVRON -> R.string.shape_chevron
        PixelStyle.WAVE -> R.string.shape_wave
        PixelStyle.PINCH -> R.string.shape_pinch
        PixelStyle.V_LINE -> R.string.shape_v_line
        PixelStyle.H_LINE -> R.string.shape_h_line
    }

@get:StringRes
internal val EyeStyle.label: Int
    get() = when (this) {
        EyeStyle.SHARP -> R.string.shape_sharp
        EyeStyle.SOFT -> R.string.shape_soft
        EyeStyle.ROUND -> R.string.shape_round
        EyeStyle.PILL -> R.string.shape_pill
        EyeStyle.DOT -> R.string.shape_dot
        EyeStyle.SHIELD -> R.string.shape_shield
        EyeStyle.HEX -> R.string.shape_hex
        EyeStyle.OCT -> R.string.shape_oct
    }

@get:StringRes
internal val PupilStyle.label: Int
    get() = when (this) {
        PupilStyle.DOT -> R.string.shape_dot
        PupilStyle.SQUARE -> R.string.shape_square
        PupilStyle.DIAMOND -> R.string.shape_diamond
        PupilStyle.CROSS -> R.string.shape_cross
        PupilStyle.HEX -> R.string.shape_hex
        PupilStyle.OCT -> R.string.shape_oct
        PupilStyle.SHIELD -> R.string.shape_shield
        PupilStyle.STAR -> R.string.shape_star
        PupilStyle.HEART -> R.string.shape_heart
        PupilStyle.BLOB -> R.string.shape_blob
        PupilStyle.DOME -> R.string.shape_dome
        PupilStyle.OVAL -> R.string.shape_oval
        PupilStyle.PENTA -> R.string.shape_penta
        PupilStyle.SCALLOP -> R.string.shape_scallop
        PupilStyle.CLOUD -> R.string.shape_cloud
        PupilStyle.DROP -> R.string.shape_drop
        PupilStyle.GRID -> R.string.shape_grid
        PupilStyle.NONE -> R.string.shape_none
    }

@get:StringRes
internal val FrameStyle.label: Int
    get() = when (this) {
        FrameStyle.NONE -> R.string.shape_none
        FrameStyle.THIN -> R.string.shape_thin
        FrameStyle.ROUND -> R.string.shape_round
        FrameStyle.THICK -> R.string.shape_thick
        FrameStyle.DASH -> R.string.shape_dash
        FrameStyle.DOT -> R.string.shape_dot
        FrameStyle.DOUBLE -> R.string.shape_double
    }

@get:StringRes
internal val ErrorCorrection.label: Int
    get() = when (this) {
        ErrorCorrection.L -> R.string.correction_low
        ErrorCorrection.M -> R.string.correction_medium
        ErrorCorrection.Q -> R.string.correction_quartile
        ErrorCorrection.H -> R.string.correction_high
    }

/** About how much of the code can be damaged. */
@get:StringRes
internal val ErrorCorrection.share: Int
    get() = when (this) {
        ErrorCorrection.L -> R.string.correction_low_share
        ErrorCorrection.M -> R.string.correction_medium_share
        ErrorCorrection.Q -> R.string.correction_quartile_share
        ErrorCorrection.H -> R.string.correction_high_share
    }

@get:StringRes
internal val Symbology.label: Int
    get() = when (this) {
        Symbology.QR -> R.string.format_qr
        Symbology.DATA_MATRIX -> R.string.format_data_matrix
        Symbology.AZTEC -> R.string.format_aztec
        Symbology.PDF_417 -> R.string.format_pdf_417
        Symbology.EAN_13 -> R.string.format_ean_13
        Symbology.EAN_8 -> R.string.format_ean_8
        Symbology.UPC_A -> R.string.format_upc_a
        Symbology.UPC_E -> R.string.format_upc_e
        Symbology.CODE_128 -> R.string.format_code_128
        Symbology.CODE_39 -> R.string.format_code_39
        Symbology.CODE_93 -> R.string.format_code_93
        Symbology.CODABAR -> R.string.format_codabar
        Symbology.ITF -> R.string.format_itf
    }

internal val Symbology.icon: ImageVector
    get() = when (this) {
        Symbology.QR -> MatriceIcons.Create
        Symbology.DATA_MATRIX, Symbology.AZTEC -> MatriceIcons.Pixel
        else -> MatriceIcons.Barcode
    }

/** What to tell the user when the input of a linear barcode can't be used. */
@get:StringRes
internal val Symbology.error: Int
    get() = when (this) {
        Symbology.EAN_13 -> R.string.error_ean_13
        Symbology.EAN_8 -> R.string.error_ean_8
        Symbology.UPC_A -> R.string.error_upc_a
        Symbology.UPC_E -> R.string.error_upc_e
        Symbology.CODE_39 -> R.string.error_code_39
        Symbology.CODABAR -> R.string.error_codabar
        Symbology.ITF -> R.string.error_itf
        // Code 93 takes the same characters
        else -> R.string.error_code_128
    }
