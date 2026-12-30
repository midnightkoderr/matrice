package com.matrice.ui.editor

import android.content.ClipData
import android.content.Context
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.matrice.R
import com.matrice.core.qr.QrContrast
import com.matrice.core.qr.QrMatrix
import com.matrice.core.qr.QrMatrixGenerator
import com.matrice.domain.model.Symbology
import com.matrice.domain.parser.QrPayloadCodec
import com.matrice.ui.canvas.CustomQrCanvas
import com.matrice.ui.icons.MatriceIcons
import com.matrice.ui.scanner.copyText
import com.matrice.ui.scanner.isSecret
import org.koin.androidx.compose.koinViewModel

@Composable
fun EditorScreen(
    autoCopy: Boolean,
    modifier: Modifier = Modifier,
    viewModel: EditorViewModel = koinViewModel(),
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    var sheet by rememberSaveable { mutableStateOf<EditorSheet?>(null) }

    val messageText = state.message?.let { stringResource(it.text()) }
    LaunchedEffect(messageText) {
        if (messageText != null) {
            snackbar.showSnackbar(messageText)
            viewModel.onMessageShown()
        }
    }
    LaunchedEffect(state.exportedContent) {
        state.exportedContent?.let { content ->
            haptics.performHapticFeedback(HapticFeedbackType.Confirm)
            if (autoCopy) {
                val payload = QrPayloadCodec.decode(content)
                context.copyText(content, sensitive = payload.isSecret)
            }
            viewModel.onExportHandled()
        }
    }
    LaunchedEffect(state.shareUri) {
        state.shareUri?.let {
            context.shareImage(it)
            viewModel.onShareStarted()
        }
    }

    Scaffold(modifier = modifier, snackbarHost = { SnackbarHost(snackbar) }) { padding ->
        BoxWithConstraints(
            Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            val wide = maxWidth > maxHeight
            val codeModifier = Modifier.heightIn(max = maxHeight * if (wide) 0.75f else 0.42f)
            if (wide) {
                Row {
                    Preview(
                        state = state,
                        codeModifier = codeModifier,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState()),
                    )
                    Rows(state, viewModel, onOpen = { sheet = it }, modifier = Modifier.weight(1f))
                }
            } else {
                // The preview stays in place, so that it is visible above every sheet
                Column {
                    Preview(state, codeModifier = codeModifier)
                    Rows(state, viewModel, onOpen = { sheet = it }, modifier = Modifier.weight(1f))
                }
            }
        }
    }

    sheet?.let {
        EditorSheetHost(it, state, viewModel, onOpen = { next -> sheet = next }, onDismiss = { sheet = null })
    }
}

/** A valid code of each kind, to show while there is nothing to encode. */
private fun placeholder(symbology: Symbology): QrMatrix {
    val sample = when (symbology) {
        Symbology.QR, Symbology.DATA_MATRIX, Symbology.AZTEC, Symbology.PDF_417 -> "https://example.com"
        Symbology.EAN_13 -> "5901234123457"
        Symbology.EAN_8 -> "96385074"
        Symbology.UPC_A -> "036000291452"
        Symbology.UPC_E -> "04252614"
        Symbology.CODE_128, Symbology.CODE_39, Symbology.CODE_93 -> "MATRICE"
        Symbology.CODABAR -> "A123456A"
        Symbology.ITF -> "00012345678905"
    }
    return checkNotNull(QrMatrixGenerator.generate(sample, symbology = symbology))
}

@Composable
private fun Preview(state: EditorUiState, modifier: Modifier = Modifier, codeModifier: Modifier = Modifier) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 12.dp),
    ) {
        val matrix = state.matrix
        val symbology = state.form.symbology
        CustomQrCanvas(
            matrix = matrix ?: remember(symbology) { placeholder(symbology) },
            style = state.style,
            contentDescription = stringResource(if (matrix == null) R.string.preview_placeholder else R.string.preview_code),
            logo = state.logo,
            // The faint sample shows the style until there is something to encode
            modifier = codeModifier
                .alpha(if (matrix == null) 0.25f else 1f)
                .clip(RoundedCornerShape(16.dp)),
        )
        val hint = when {
            state.tooLong -> R.string.preview_too_long
            state.contrast == QrContrast.LOW -> R.string.preview_low_contrast
            matrix == null -> R.string.preview_empty
            state.unreadable -> R.string.preview_unreadable
            state.contrast == QrContrast.INVERTED -> R.string.preview_inverted
            else -> null
        }
        val problem = state.tooLong || state.contrast == QrContrast.LOW || (matrix != null && state.unreadable)
        if (hint != null) {
            Text(
                text = stringResource(hint),
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                color = if (problem) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
    }
}

@Composable
private fun Rows(
    state: EditorUiState,
    viewModel: EditorViewModel,
    onOpen: (EditorSheet) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.verticalScroll(rememberScrollState())) {
        ExportButtons(enabled = state.design != null && !state.exporting, viewModel)
        EditorSheet.entries.filter { it.isAvailable(state.form.symbology) }.forEach { sheet ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(role = Role.Button) { onOpen(sheet) }
                    .padding(horizontal = 24.dp, vertical = 16.dp),
            ) {
                Icon(sheet.icon, contentDescription = null)
                Text(stringResource(sheet.title), style = MaterialTheme.typography.bodyLarge)
                Text(
                    text = sheet.value(state),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.End,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Icon(
                    MatriceIcons.Chevron,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun EditorSheet.value(state: EditorUiState): String = when (this) {
    EditorSheet.DATA -> state.form.summary.replace('\n', ' ').ifEmpty { stringResource(R.string.value_empty) }
    EditorSheet.FORMAT -> stringResource(state.form.symbology.label)
    EditorSheet.TYPE -> stringResource(state.form.type.label)
    EditorSheet.TEMPLATES -> state.templates.find { it.style == state.templateStyle }?.name
        ?: builtInTemplates.find { it.style == state.templateStyle }?.let { stringResource(it.label) }
        ?: stringResource(R.string.value_custom)
    EditorSheet.COLOR -> colorPresets.find { it.applyTo(state.style) == state.style }
        ?.let { stringResource(it.label) } ?: stringResource(R.string.value_custom)
    EditorSheet.PIXEL -> stringResource(state.style.pixel.label)
    EditorSheet.EYE -> stringResource(state.style.eye.label)
    EditorSheet.PUPIL -> stringResource(state.style.pupil.label)
    EditorSheet.FRAME -> stringResource(state.style.frame.label)
    EditorSheet.CORRECTION -> stringResource(state.style.effectiveErrorCorrection.label)
    EditorSheet.LOGO -> stringResource(if (state.logo == null) R.string.shape_none else R.string.value_custom)
}

@Composable
private fun ExportButtons(enabled: Boolean, viewModel: EditorViewModel) {
    val savePng = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument(ExportFormat.PNG.mimeType),
    ) { uri -> if (uri != null) viewModel.onSave(uri.toString(), ExportFormat.PNG) }
    val saveSvg = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument(ExportFormat.SVG.mimeType),
    ) { uri -> if (uri != null) viewModel.onSave(uri.toString(), ExportFormat.SVG) }
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
    ) {
        val buttonModifier = Modifier.weight(1f)
        ExportButton(R.string.action_save_png, enabled, buttonModifier) { savePng.launch(ExportFormat.PNG.fileName) }
        ExportButton(R.string.action_save_svg, enabled, buttonModifier) { saveSvg.launch(ExportFormat.SVG.fileName) }
        ExportButton(R.string.action_share, enabled, buttonModifier, viewModel::onShare)
    }
}

@Composable
private fun ExportButton(@StringRes label: Int, enabled: Boolean, modifier: Modifier, onClick: () -> Unit) {
    FilledTonalButton(
        onClick = onClick,
        enabled = enabled,
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
        modifier = modifier,
    ) {
        Text(stringResource(label), maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@StringRes
private fun EditorMessage.text(): Int = when (this) {
    EditorMessage.SAVED -> R.string.message_saved
    EditorMessage.SAVE_FAILED -> R.string.message_save_failed
    EditorMessage.SHARE_FAILED -> R.string.message_share_failed
    EditorMessage.LOGO_FAILED -> R.string.message_logo_failed
}

private fun Context.shareImage(uri: String) {
    val image = uri.toUri()
    val intent = Intent(Intent.ACTION_SEND)
        .setType(ExportFormat.PNG.mimeType)
        .putExtra(Intent.EXTRA_STREAM, image)
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    // The read permission is only passed on for addresses in the clip
    intent.clipData = ClipData.newRawUri(null, image)
    startActivity(Intent.createChooser(intent, null))
}
