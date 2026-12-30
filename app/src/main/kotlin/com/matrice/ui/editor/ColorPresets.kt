package com.matrice.ui.editor

import androidx.annotation.StringRes
import com.matrice.R
import com.matrice.domain.model.Gradient
import com.matrice.domain.model.QrStyleConfig

/** Colors that go well together and scan reliably. */
class ColorPreset(
    @StringRes val label: Int,
    foreground: Long,
    background: Long,
    eye: Long? = null,
    pupil: Long? = null,
) {
    private val foreground = foreground.toInt()
    private val background = background.toInt()
    private val eye = eye?.toInt()
    private val pupil = pupil?.toInt()

    fun applyTo(style: QrStyleConfig): QrStyleConfig =
        style.copy(
            foreground = foreground,
            background = background,
            eyeColor = eye,
            pupilColor = pupil,
            gradient = Gradient.NONE,
            gradientColor = null,
        )
}

val colorPresets = listOf(
    ColorPreset(R.string.preset_classic, 0xFF000000, 0xFFFFFFFF),
    ColorPreset(R.string.preset_graphite, 0xFF2B2B2B, 0xFFF2F2F2),
    ColorPreset(R.string.preset_paper, 0xFF3B2F2A, 0xFFFAF3E3),
    ColorPreset(R.string.preset_coffee, 0xFF4E342E, 0xFFF3E5D8, eye = 0xFF2E1B16),
    ColorPreset(R.string.preset_navy, 0xFF0D1B4C, 0xFFFFFFFF),
    ColorPreset(R.string.preset_ocean, 0xFF01497C, 0xFFE8F6FC, eye = 0xFF012A4A),
    ColorPreset(R.string.preset_sky, 0xFF0B5CAD, 0xFFEAF4FF),
    ColorPreset(R.string.preset_teal, 0xFF00565B, 0xFFE3F7F5, pupil = 0xFFB3261E),
    ColorPreset(R.string.preset_mint, 0xFF0B5D43, 0xFFDFF7EA),
    ColorPreset(R.string.preset_forest, 0xFF1B4332, 0xFFFFFFFF, eye = 0xFF081C15),
    ColorPreset(R.string.preset_olive, 0xFF4B5320, 0xFFF7F6E4),
    ColorPreset(R.string.preset_moss, 0xFF33501F, 0xFFECF3DC, pupil = 0xFF7A3E00),
    ColorPreset(R.string.preset_honey, 0xFF5C3B00, 0xFFFFE9A8),
    ColorPreset(R.string.preset_amber, 0xFF7A3E00, 0xFFFFF3DC, eye = 0xFF4A2500),
    ColorPreset(R.string.preset_rust, 0xFF8A2D0C, 0xFFFFF1EA),
    ColorPreset(R.string.preset_brick, 0xFF7B241C, 0xFFFFFFFF, eye = 0xFF2B2B2B),
    ColorPreset(R.string.preset_cherry, 0xFF9B0F2E, 0xFFFFF0F3),
    ColorPreset(R.string.preset_wine, 0xFF5B0E2D, 0xFFFBEAF0),
    ColorPreset(R.string.preset_rose, 0xFF9C1C5B, 0xFFFFEAF4, eye = 0xFF5E0F37),
    ColorPreset(R.string.preset_plum, 0xFF4A1C54, 0xFFF9EEFC),
    ColorPreset(R.string.preset_violet, 0xFF4B2A9B, 0xFFF1ECFF),
    ColorPreset(R.string.preset_indigo, 0xFF2C2F8F, 0xFFFFFFFF, pupil = 0xFF9B0F2E),
    ColorPreset(R.string.preset_lavender, 0xFF3F3470, 0xFFE4DEFA),
    ColorPreset(R.string.preset_slate, 0xFF33415C, 0xFFEFF2F7),
    ColorPreset(R.string.preset_steel, 0xFF263238, 0xFFCFD8DC),
    ColorPreset(R.string.preset_sunset, 0xFF6A1B4D, 0xFFFFE3CC, eye = 0xFF8A2D0C),
    ColorPreset(R.string.preset_berry, 0xFF3D1A78, 0xFFFFFFFF, eye = 0xFF9C1C5B),
    ColorPreset(R.string.preset_lagoon, 0xFF064663, 0xFFDDF5EC, eye = 0xFF0B5D43),
)
