package com.matrice.ui.history

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.matrice.R
import com.matrice.domain.model.HistorySource
import com.matrice.domain.model.QrHistoryItem
import com.matrice.domain.model.Symbology
import com.matrice.ui.editor.icon
import com.matrice.ui.editor.label
import com.matrice.ui.editor.type
import com.matrice.ui.scanner.ResultSheet
import com.matrice.ui.scanner.ScanResult
import com.matrice.ui.scanner.typeLabel
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import org.koin.androidx.compose.koinViewModel

@Composable
fun HistoryScreen(
    onEdit: (QrHistoryItem) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HistoryViewModel = koinViewModel(),
) {
    val entries by viewModel.entries.collectAsStateWithLifecycle()
    var openId by rememberSaveable { mutableStateOf<Long?>(null) }

    Scaffold(modifier = modifier) { padding ->
        val loaded = entries ?: return@Scaffold
        if (loaded.isEmpty()) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(32.dp),
            ) {
                Text(
                    text = stringResource(R.string.history_empty),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        } else {
            LazyColumn(contentPadding = padding, modifier = Modifier.fillMaxSize()) {
                items(loaded, key = { it.item.id }) { entry -> HistoryRow(entry, onClick = { openId = entry.item.id }) }
            }
        }
    }

    entries?.find { it.item.id == openId }?.let { entry ->
        ResultSheet(
            result = ScanResult(entry.item.content, entry.payload, entry.item.symbology),
            onDismiss = { openId = null },
        ) {
            FilledTonalButton(
                onClick = {
                    openId = null
                    onEdit(entry.item)
                },
                modifier = Modifier.weight(1f),
            ) {
                Text(stringResource(R.string.action_edit))
            }
            FilledTonalButton(
                onClick = {
                    openId = null
                    viewModel.onDelete(entry.item.id)
                },
                modifier = Modifier.weight(1f),
            ) {
                Text(stringResource(R.string.action_delete))
            }
        }
    }
}

@Composable
private fun HistoryRow(entry: HistoryEntry, onClick: () -> Unit) {
    val symbology = entry.item.symbology
    val type = stringResource(if (symbology.linear) symbology.label else entry.payload.typeLabel())
    val format = if (symbology == Symbology.QR || symbology.linear) "" else " · ${stringResource(symbology.label)}"
    val source = stringResource(
        if (entry.item.source == HistorySource.CREATED) R.string.history_created else R.string.history_scanned,
    )
    val time = remember(entry.item.createdAt) {
        DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT)
            .format(Instant.ofEpochMilli(entry.item.createdAt).atZone(ZoneId.systemDefault()))
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 12.dp),
    ) {
        Icon(if (symbology.linear) symbology.icon else entry.payload.type.icon, contentDescription = type)
        Column {
            Text(
                text = entry.title.ifEmpty { type },
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "$source · $time$format",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
