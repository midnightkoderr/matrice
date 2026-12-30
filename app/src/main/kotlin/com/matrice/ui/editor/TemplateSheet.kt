package com.matrice.ui.editor

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.matrice.R
import com.matrice.domain.model.QrStyleConfig
import com.matrice.ui.canvas.QrPicture
import com.matrice.ui.icons.MatriceIcons

private const val MAX_NAME_LENGTH = 40

/** The user's own templates first, then the ones that come with the app. */
@Composable
internal fun TemplateSheet(state: EditorUiState, viewModel: EditorViewModel) {
    var naming by rememberSaveable { mutableStateOf(false) }
    val current = state.templateStyle
    TileGrid {
        item {
            Tile(stringResource(R.string.template_save), selected = false, onClick = { naming = true }) {
                Icon(MatriceIcons.Add, contentDescription = null, modifier = Modifier.size(28.dp))
            }
        }
        items(state.templates) { template ->
            TemplateTile(template.name, template.style, selected = template.style == current) {
                viewModel.onTemplatePicked(template.style)
            }
        }
        items(builtInTemplates) { template ->
            TemplateTile(stringResource(template.label), template.style, selected = template.style == current) {
                viewModel.onTemplatePicked(template.style)
            }
        }
        // Only the selected templates can be deleted, so that it doesn't happen by accident
        items(state.templates.filter { it.style == current }, span = { GridItemSpan(maxLineSpan) }) { template ->
            TextButton(onClick = { viewModel.onTemplateDeleted(template.id) }) {
                Text(stringResource(R.string.template_delete, template.name))
            }
        }
    }
    if (naming) {
        NameDialog(
            taken = state.templates.map { it.name },
            onSave = {
                viewModel.onTemplateSaved(it)
                naming = false
            },
            onDismiss = { naming = false },
        )
    }
}

@Composable
private fun TemplateTile(label: String, style: QrStyleConfig, selected: Boolean, onClick: () -> Unit) {
    val picture = remember(style) { QrPicture(sampleMatrix, style) }
    Tile(label, selected, onClick) {
        Canvas(
            Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(6.dp)),
        ) { picture.draw(this) }
    }
}

@Composable
private fun NameDialog(taken: List<String>, onSave: (String) -> Unit, onDismiss: () -> Unit) {
    var name by rememberSaveable { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.template_save_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.template_no_logo))
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(MAX_NAME_LENGTH) },
                    label = { Text(stringResource(R.string.template_name)) },
                    supportingText = if (name.trim() in taken) {
                        { Text(stringResource(R.string.template_replaces)) }
                    } else {
                        null
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(name) }, enabled = name.isNotBlank()) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    )
}
