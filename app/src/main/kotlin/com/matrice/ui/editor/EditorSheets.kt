package com.matrice.ui.editor

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.matrice.R
import com.matrice.core.qr.QrMatrixGenerator
import com.matrice.core.qr.QrRect
import com.matrice.domain.model.ErrorCorrection
import com.matrice.domain.model.EyeStyle
import com.matrice.domain.model.FrameStyle
import com.matrice.domain.model.Gradient
import com.matrice.domain.model.PixelStyle
import com.matrice.domain.model.PupilStyle
import com.matrice.domain.model.QrStyleConfig
import com.matrice.domain.model.Symbology
import com.matrice.ui.canvas.QrPicture
import com.matrice.ui.icons.MatriceIcons

/** The editor rows, in order. Each one opens the sheet of the same name. */
enum class EditorSheet(@StringRes val title: Int) {
    DATA(R.string.editor_data),
    FORMAT(R.string.editor_format),
    TYPE(R.string.editor_type),
    TEMPLATES(R.string.editor_templates),
    COLOR(R.string.editor_color),
    PIXEL(R.string.editor_pixel),
    EYE(R.string.editor_eye),
    PUPIL(R.string.editor_pupil),
    FRAME(R.string.editor_frame),
    LOGO(R.string.editor_logo),
    CORRECTION(R.string.editor_correction),
}

/** Linear barcodes hold plain text, and only QR codes have the rest. */
internal fun EditorSheet.isAvailable(symbology: Symbology): Boolean = when (this) {
    EditorSheet.DATA, EditorSheet.FORMAT, EditorSheet.COLOR -> true
    EditorSheet.TYPE -> !symbology.linear
    else -> symbology == Symbology.QR
}

internal val EditorSheet.icon: ImageVector
    get() = when (this) {
        EditorSheet.DATA -> MatriceIcons.Data
        EditorSheet.FORMAT -> MatriceIcons.Barcode
        EditorSheet.TYPE -> MatriceIcons.Create
        EditorSheet.TEMPLATES -> MatriceIcons.Template
        EditorSheet.COLOR -> MatriceIcons.Color
        EditorSheet.PIXEL -> MatriceIcons.Pixel
        EditorSheet.EYE -> MatriceIcons.Eye
        EditorSheet.PUPIL -> MatriceIcons.Pupil
        EditorSheet.FRAME -> MatriceIcons.Frame
        EditorSheet.LOGO -> MatriceIcons.Logo
        EditorSheet.CORRECTION -> MatriceIcons.Correction
    }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun EditorSheetHost(
    sheet: EditorSheet,
    state: EditorUiState,
    viewModel: EditorViewModel,
    onOpen: (EditorSheet) -> Unit,
    onDismiss: () -> Unit,
) {
    val windowHeight = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.height.toDp() }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        // The preview above the sheet keeps its true colors
        scrimColor = Color.Transparent,
    ) {
        Column(
            Modifier
                .imePadding()
                .heightIn(max = windowHeight * 0.45f),
        ) {
            SheetHeader(sheet, onDismiss)
            val style = state.style
            when (sheet) {
                EditorSheet.DATA -> DataForm(state.form, viewModel::onFormChange)
                EditorSheet.FORMAT -> TileGrid {
                    items(Symbology.entries) { symbology ->
                        Tile(
                            label = stringResource(symbology.label),
                            selected = symbology == state.form.symbology,
                            onClick = {
                                viewModel.onFormChange { it.copy(symbology = symbology) }
                                onOpen(EditorSheet.DATA)
                            },
                        ) {
                            Icon(symbology.icon, contentDescription = null, modifier = Modifier.size(28.dp))
                        }
                    }
                }
                EditorSheet.TYPE -> TileGrid {
                    items(QrType.entries) { type ->
                        Tile(
                            label = stringResource(type.label),
                            selected = type == state.form.type,
                            onClick = {
                                viewModel.onFormChange { it.copy(type = type) }
                                onOpen(EditorSheet.DATA)
                            },
                        ) {
                            Icon(type.icon, contentDescription = null, modifier = Modifier.size(28.dp))
                        }
                    }
                }
                EditorSheet.TEMPLATES -> TemplateSheet(state, viewModel)
                EditorSheet.COLOR -> ColorSheet(style, state.form.symbology == Symbology.QR, viewModel::onStyleChange)
                EditorSheet.PIXEL -> TileGrid {
                    items(PixelStyle.entries) { pixel ->
                        StyleTile(pixel.label, style.copy(pixel = pixel), pixelRegion, pixel == style.pixel) {
                            viewModel.onStyleChange { it.copy(pixel = pixel) }
                        }
                    }
                }
                EditorSheet.EYE -> TileGrid {
                    items(EyeStyle.entries) { eye ->
                        StyleTile(eye.label, style.copy(eye = eye), eyeRegion, eye == style.eye) {
                            viewModel.onStyleChange { it.copy(eye = eye) }
                        }
                    }
                }
                EditorSheet.PUPIL -> TileGrid {
                    items(PupilStyle.entries) { pupil ->
                        StyleTile(pupil.label, style.copy(pupil = pupil), pupilRegion, pupil == style.pupil) {
                            viewModel.onStyleChange { it.copy(pupil = pupil) }
                        }
                    }
                }
                EditorSheet.FRAME -> TileGrid {
                    items(FrameStyle.entries) { frame ->
                        StyleTile(frame.label, style.copy(frame = frame), region = null, frame == style.frame) {
                            viewModel.onStyleChange { it.copy(frame = frame) }
                        }
                    }
                }
                EditorSheet.LOGO -> LogoSheet(state, viewModel)
                EditorSheet.CORRECTION -> CorrectionSheet(style, viewModel::onStyleChange)
            }
        }
    }
}

@Composable
private fun SheetHeader(sheet: EditorSheet, onClose: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.padding(start = 24.dp, end = 12.dp, bottom = 8.dp),
    ) {
        Icon(sheet.icon, contentDescription = null)
        Text(
            text = stringResource(sheet.title),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier
                .weight(1f)
                .semantics { heading() },
        )
        IconButton(onClick = onClose) {
            Icon(MatriceIcons.Close, contentDescription = stringResource(R.string.action_close))
        }
    }
}

@Composable
internal fun TileGrid(content: LazyGridScope.() -> Unit) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 80.dp),
        contentPadding = PaddingValues(start = 24.dp, end = 24.dp, bottom = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        content = content,
    )
}

@Composable
internal fun Tile(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    enabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    val shape = RoundedCornerShape(18.dp)
    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        border = if (selected) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
        modifier = Modifier
            .alpha(if (enabled) 1f else 0.38f)
            .clip(shape)
            .selectable(selected = selected, enabled = enabled, role = Role.RadioButton, onClick = onClick),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 12.dp),
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(44.dp)) { content() }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

// Parts of the sample code below, which has no frame: 21 modules inside a quiet zone of 4
private val pixelRegion = QrRect(11f, 11f, 7f)
private val eyeRegion = QrRect(3.5f, 3.5f, 8f)
private val pupilRegion = QrRect(5.4f, 5.4f, 4.2f)
internal val sampleMatrix by lazy { checkNotNull(QrMatrixGenerator.generate("MATRICE")) }

/** Shows a part of a sample code drawn with [style], or all of it without a [region]. */
@Composable
private fun StyleTile(
    @StringRes label: Int,
    style: QrStyleConfig,
    region: QrRect?,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val sample = style.copy(
        foreground = MaterialTheme.colorScheme.onSurface.toArgb(),
        background = MaterialTheme.colorScheme.surfaceContainerHighest.toArgb(),
        eyeColor = null,
        pupilColor = null,
        frame = if (region == null) style.frame else FrameStyle.NONE,
        logoScale = 0f,
        gradient = Gradient.NONE,
    )
    val picture = remember(sample) { QrPicture(sampleMatrix, sample) }
    Tile(stringResource(label), selected, onClick) {
        Canvas(Modifier.size(44.dp)) {
            if (region == null) picture.draw(this) else picture.draw(this, region = region)
        }
    }
}

@Composable
private fun CorrectionSheet(style: QrStyleConfig, onStyleChange: ((QrStyleConfig) -> QrStyleConfig) -> Unit) {
    val current = style.effectiveErrorCorrection
    val locked = style.logoScale > 0f
    TileGrid {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Text(
                text = stringResource(if (locked) R.string.correction_locked else R.string.correction_hint),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        items(ErrorCorrection.entries) { level ->
            Tile(
                label = stringResource(level.label),
                selected = level == current,
                enabled = !locked || level == current,
                onClick = { if (!locked) onStyleChange { it.copy(errorCorrection = level) } },
            ) {
                Text(stringResource(level.share), style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

@Composable
private fun LogoSheet(state: EditorUiState, viewModel: EditorViewModel) {
    val pickLogo = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) viewModel.onLogoPicked(uri.toString())
    }
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.padding(start = 24.dp, end = 24.dp, bottom = 24.dp),
    ) {
        Text(stringResource(R.string.logo_hint), style = MaterialTheme.typography.bodyMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            FilledTonalButton(
                onClick = {
                    pickLogo.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                modifier = Modifier.weight(1f),
            ) {
                Text(stringResource(if (state.logo == null) R.string.logo_choose else R.string.logo_replace))
            }
            if (state.logo != null) {
                FilledTonalButton(onClick = viewModel::onLogoRemoved, modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.logo_remove))
                }
            }
        }
        if (state.logo != null) {
            val sizeLabel = stringResource(R.string.logo_size)
            Text(sizeLabel, style = MaterialTheme.typography.labelLarge)
            Slider(
                value = state.style.logoScale,
                onValueChange = { scale -> viewModel.onStyleChange { it.copy(logoScale = scale) } },
                valueRange = 0.1f..QrStyleConfig.MAX_LOGO_SCALE,
                modifier = Modifier.semantics { contentDescription = sizeLabel },
            )
        }
    }
}

/** A round sample of a color. */
@Composable
internal fun ColorDot(color: Int, modifier: Modifier = Modifier) {
    val outline = MaterialTheme.colorScheme.outline
    Canvas(modifier.border(1.dp, outline, RoundedCornerShape(50))) { drawCircle(Color(color)) }
}
