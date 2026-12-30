package com.matrice.ui.editor

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.matrice.R
import com.matrice.core.qr.QrContrastValidator
import com.matrice.domain.model.Gradient
import com.matrice.domain.model.QrStyleConfig

private enum class ColorTarget(@StringRes val label: Int) {
    CODE(R.string.color_code),
    GRADIENT(R.string.color_gradient_end),
    BACKGROUND(R.string.color_background),
    EYE(R.string.color_eye),
    PUPIL(R.string.color_pupil),
    ;

    fun colorIn(style: QrStyleConfig): Int = when (this) {
        CODE -> style.foreground
        GRADIENT -> style.gradientColor ?: style.foreground
        BACKGROUND -> style.background
        EYE -> style.resolvedEyeColor
        PUPIL -> style.resolvedPupilColor
    }

    fun applyTo(style: QrStyleConfig, color: Int): QrStyleConfig = when (this) {
        CODE -> style.copy(foreground = color)
        GRADIENT -> style.copy(gradientColor = color)
        BACKGROUND -> style.copy(background = color)
        EYE -> style.copy(eyeColor = color)
        PUPIL -> style.copy(pupilColor = color)
    }

    /** Makes the color follow another one again, or returns `null` if this color never does. */
    fun reset(style: QrStyleConfig): QrStyleConfig? = when (this) {
        CODE, GRADIENT, BACKGROUND -> null
        EYE -> style.copy(eyeColor = null)
        PUPIL -> style.copy(pupilColor = null)
    }
}

/** Turns the gradient on or off. A new one gets an end color that stands out from the background. */
private fun QrStyleConfig.withGradient(type: Gradient): QrStyleConfig {
    val darkCode = QrContrastValidator.contrastRatio(background, BLACK) >
        QrContrastValidator.contrastRatio(background, WHITE)
    val end = if (darkCode) 0xFF6A1B9A.toInt() else 0xFF80DEEA.toInt()
    return copy(gradient = type, gradientColor = gradientColor ?: end.takeIf { type != Gradient.NONE })
}

private const val BLACK = 0xFF000000.toInt()
private const val WHITE = 0xFFFFFFFF.toInt()

/**
 * Presets, the gradient and the single colors. Choosing one of those replaces the grid with a color picker.
 * Without [hasEyes], the colors of eyes and pupils are left out.
 */
@Composable
internal fun ColorSheet(
    style: QrStyleConfig,
    hasEyes: Boolean,
    onChange: ((QrStyleConfig) -> QrStyleConfig) -> Unit,
) {
    var target by rememberSaveable { mutableStateOf<ColorTarget?>(null) }
    val current = target
    if (current != null) {
        ColorPicker(current, style, onChange, onBack = { target = null })
        return
    }
    TileGrid {
        val targets = ColorTarget.entries.filter {
            when (it) {
                ColorTarget.GRADIENT -> style.gradient != Gradient.NONE
                ColorTarget.EYE, ColorTarget.PUPIL -> hasEyes
                else -> true
            }
        }
        items(targets) { item ->
            Tile(stringResource(item.label), selected = false, onClick = { target = item }) {
                ColorDot(item.colorIn(style), Modifier.size(36.dp))
            }
        }
        item(span = { GridItemSpan(maxLineSpan) }) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(stringResource(R.string.color_gradient), style = MaterialTheme.typography.titleSmall)
                Gradient.entries.forEach { type ->
                    FilterChip(
                        selected = type == style.gradient,
                        onClick = { onChange { it.withGradient(type) } },
                        label = { Text(stringResource(type.label)) },
                    )
                }
            }
        }
        item(span = { GridItemSpan(maxLineSpan) }) {
            Text(stringResource(R.string.color_presets), style = MaterialTheme.typography.titleSmall)
        }
        items(colorPresets) { preset ->
            val colors = preset.applyTo(style)
            Tile(stringResource(preset.label), selected = colors == style, onClick = { onChange(preset::applyTo) }) {
                Row(horizontalArrangement = Arrangement.spacedBy((-8).dp)) {
                    ColorDot(colors.background, Modifier.size(26.dp))
                    ColorDot(colors.foreground, Modifier.size(26.dp))
                }
            }
        }
    }
}

@get:StringRes
private val Gradient.label: Int
    get() = when (this) {
        Gradient.NONE -> R.string.shape_none
        Gradient.LINEAR -> R.string.gradient_linear
        Gradient.RADIAL -> R.string.gradient_radial
    }

@Composable
private fun ColorPicker(
    target: ColorTarget,
    style: QrStyleConfig,
    onChange: ((QrStyleConfig) -> QrStyleConfig) -> Unit,
    onBack: () -> Unit,
) {
    // Kept here because grays and black have no hue of their own to read back
    var hsv by remember(target) { mutableStateOf(target.colorIn(style).toHsv()) }
    var hex by remember(target) { mutableStateOf(target.colorIn(style).toHex()) }

    fun pick(newHsv: Hsv) {
        hsv = newHsv
        val color = newHsv.toColor()
        hex = color.toHex()
        onChange { target.applyTo(it, color) }
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier
            .verticalScroll(rememberScrollState())
            .padding(start = 24.dp, end = 24.dp, bottom = 24.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            ColorDot(hsv.toColor(), Modifier.size(44.dp))
            OutlinedTextField(
                value = hex,
                onValueChange = { text ->
                    hex = text.removePrefix("#").take(6)
                    parseHex(hex)?.let { color ->
                        hsv = color.toHsv()
                        onChange { target.applyTo(it, color) }
                    }
                },
                label = { Text(stringResource(target.label)) },
                prefix = { Text("#") },
                isError = parseHex(hex) == null,
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Characters,
                    autoCorrectEnabled = false,
                ),
                modifier = Modifier.weight(1f),
            )
        }
        LabeledSlider(R.string.color_hue, hsv.hue, 0f..360f) { pick(hsv.copy(hue = it)) }
        LabeledSlider(R.string.color_saturation, hsv.saturation, 0f..1f) { pick(hsv.copy(saturation = it)) }
        LabeledSlider(R.string.color_brightness, hsv.value, 0f..1f) { pick(hsv.copy(value = it)) }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = onBack) { Text(stringResource(R.string.color_all)) }
            val reset = target.reset(style)
            if (reset != null) {
                TextButton(
                    onClick = {
                        val color = target.colorIn(reset)
                        hsv = color.toHsv()
                        hex = color.toHex()
                        onChange { target.reset(it) ?: it }
                    },
                ) {
                    Text(stringResource(if (target == ColorTarget.EYE) R.string.color_match_code else R.string.color_match_eye))
                }
            }
        }
    }
}

@Composable
private fun LabeledSlider(
    @StringRes label: Int,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit,
) {
    val text = stringResource(label)
    Text(text, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 8.dp))
    Slider(
        value = value,
        onValueChange = onChange,
        valueRange = range,
        modifier = Modifier.semantics { contentDescription = text },
    )
}

private data class Hsv(val hue: Float, val saturation: Float, val value: Float) {
    fun toColor(): Int = android.graphics.Color.HSVToColor(floatArrayOf(hue, saturation, value))
}

private fun Int.toHsv(): Hsv {
    val parts = FloatArray(3)
    android.graphics.Color.colorToHSV(this, parts)
    return Hsv(parts[0], parts[1], parts[2])
}

private fun Int.toHex(): String = (this and 0xFFFFFF).toString(16).padStart(6, '0').uppercase()

private fun parseHex(text: String): Int? =
    if (text.length == 6) text.toUIntOrNull(16)?.let { it.toInt() or 0xFF000000.toInt() } else null
