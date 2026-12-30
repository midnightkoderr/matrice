package com.matrice.ui.editor

import androidx.annotation.StringRes
import com.matrice.R
import com.matrice.domain.model.EyeStyle
import com.matrice.domain.model.FrameStyle
import com.matrice.domain.model.PixelStyle
import com.matrice.domain.model.PupilStyle
import com.matrice.domain.model.QrStyleConfig

/** A complete look that comes with the app. */
class BuiltInTemplate(
    @StringRes val label: Int,
    @StringRes colors: Int,
    pixel: PixelStyle,
    eye: EyeStyle,
    pupil: PupilStyle,
    frame: FrameStyle = FrameStyle.NONE,
) {
    val style: QrStyleConfig = colorPresets.first { it.label == colors }
        .applyTo(QrStyleConfig(pixel = pixel, eye = eye, pupil = pupil, frame = frame))
}

val builtInTemplates = listOf(
    BuiltInTemplate(
        R.string.template_midnight, R.string.preset_navy, PixelStyle.ROUND, EyeStyle.ROUND, PupilStyle.DOT, FrameStyle.ROUND,
    ),
    BuiltInTemplate(R.string.template_bubbles, R.string.preset_ocean, PixelStyle.DOTS, EyeStyle.DOT, PupilStyle.DOT),
    BuiltInTemplate(R.string.template_stream, R.string.preset_lagoon, PixelStyle.LIQUID, EyeStyle.SOFT, PupilStyle.BLOB),
    BuiltInTemplate(R.string.template_gem, R.string.preset_violet, PixelStyle.DIAMOND, EyeStyle.OCT, PupilStyle.DIAMOND),
    BuiltInTemplate(R.string.template_sweetheart, R.string.preset_rose, PixelStyle.HEART, EyeStyle.ROUND, PupilStyle.HEART),
    BuiltInTemplate(R.string.template_garden, R.string.preset_forest, PixelStyle.SMOOTH, EyeStyle.SHIELD, PupilStyle.SCALLOP),
    BuiltInTemplate(R.string.template_comb, R.string.preset_honey, PixelStyle.HEX, EyeStyle.HEX, PupilStyle.HEX),
    BuiltInTemplate(
        R.string.template_ticket, R.string.preset_rust, PixelStyle.V_LINE, EyeStyle.SOFT, PupilStyle.SQUARE, FrameStyle.DASH,
    ),
)
