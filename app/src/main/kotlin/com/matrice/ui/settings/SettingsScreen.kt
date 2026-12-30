package com.matrice.ui.settings

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.matrice.R
import com.matrice.domain.model.AppSettings
import com.matrice.domain.model.ThemeMode
import com.matrice.ui.editor.Tile
import com.matrice.ui.icons.MatriceIcons
import com.matrice.ui.theme.isDarkTheme
import org.koin.androidx.compose.koinViewModel

private const val SOURCE_URL = "https://github.com/midnightkoderr/matrice"
private const val BACKUP_TYPE = "application/json"
private const val BACKUP_NAME = "matrice-backup.json"
private const val ICONS_PER_ROW = 3

@Composable
fun SettingsScreen(modifier: Modifier = Modifier, viewModel: SettingsViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }

    val messageText = state.message?.let { stringResource(it.text()) }
    LaunchedEffect(messageText) {
        if (messageText != null) {
            snackbar.showSnackbar(messageText)
            viewModel.onMessageShown()
        }
    }

    Scaffold(modifier = modifier, snackbarHost = { SnackbarHost(snackbar) }) { padding ->
        val settings = state.settings ?: return@Scaffold
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .padding(padding)
                .padding(vertical = 8.dp),
        ) {
            ThemeSection(settings, viewModel::onChange)
            IconSection()
            BehaviorSection(settings, viewModel::onChange)
            DataSection(enabled = !state.busy, viewModel)
            AboutSection()
        }
    }
}

@Composable
private fun ThemeSection(settings: AppSettings, onChange: ((AppSettings) -> AppSettings) -> Unit) {
    SectionTitle(R.string.settings_theme)
    Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .padding(horizontal = 24.dp, vertical = 8.dp)
            .selectableGroup(),
    ) {
        ThemeMode.entries.forEach { mode ->
            Box(Modifier.weight(1f)) {
                Tile(
                    label = stringResource(mode.label),
                    selected = mode == settings.theme,
                    onClick = { onChange { it.copy(theme = mode) } },
                ) {
                    Icon(mode.icon, contentDescription = null, modifier = Modifier.size(28.dp))
                }
            }
        }
    }
    if (settings.theme == ThemeMode.DYNAMIC) {
        Text(
            text = stringResource(R.string.theme_dynamic_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp),
        )
    }
    SwitchRow(
        title = R.string.settings_pure_black,
        hint = R.string.settings_pure_black_hint,
        checked = settings.pureBlack,
        enabled = isDarkTheme(settings.theme),
    ) { value -> onChange { it.copy(pureBlack = value) } }
}

@Composable
private fun IconSection() {
    val context = LocalContext.current
    var selected by remember { mutableStateOf(context.launcherIcon()) }
    val imageSize = with(LocalDensity.current) { 44.dp.roundToPx() }
    SectionTitle(R.string.settings_icon)
    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .padding(horizontal = 24.dp, vertical = 8.dp)
            .selectableGroup(),
    ) {
        LauncherIcon.entries.chunked(ICONS_PER_ROW).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { icon ->
                    // painterResource can't load adaptive icons
                    val image = remember(icon, imageSize) {
                        context.getDrawable(icon.image)!!.toBitmap(imageSize, imageSize).asImageBitmap()
                    }
                    Box(Modifier.weight(1f)) {
                        Tile(
                            label = stringResource(icon.label),
                            selected = icon == selected,
                            onClick = {
                                context.setLauncherIcon(icon)
                                selected = icon
                            },
                        ) {
                            Image(image, contentDescription = null)
                        }
                    }
                }
            }
        }
    }
    Text(
        text = stringResource(R.string.settings_icon_hint),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp),
    )
}

@Composable
private fun BehaviorSection(settings: AppSettings, onChange: ((AppSettings) -> AppSettings) -> Unit) {
    SectionTitle(R.string.settings_behavior)
    SwitchRow(R.string.settings_haptics, R.string.settings_haptics_hint, settings.haptics) { value ->
        onChange { it.copy(haptics = value) }
    }
    SwitchRow(R.string.settings_sound, hint = null, settings.soundOnScan) { value ->
        onChange { it.copy(soundOnScan = value) }
    }
    SwitchRow(R.string.settings_keep_screen_on, hint = null, settings.keepScreenOn) { value ->
        onChange { it.copy(keepScreenOn = value) }
    }
    SwitchRow(R.string.settings_auto_copy, R.string.settings_auto_copy_hint, settings.autoCopy) { value ->
        onChange { it.copy(autoCopy = value) }
    }
}

@Composable
private fun DataSection(enabled: Boolean, viewModel: SettingsViewModel) {
    var confirmClear by rememberSaveable { mutableStateOf(false) }
    val exportFile = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(BACKUP_TYPE)) { uri ->
        if (uri != null) viewModel.onExport(uri.toString())
    }
    val importFile = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) viewModel.onImport(uri.toString())
    }
    SectionTitle(R.string.settings_storage)
    ActionRow(stringResource(R.string.settings_export), stringResource(R.string.settings_export_hint), enabled) {
        exportFile.launch(BACKUP_NAME)
    }
    ActionRow(stringResource(R.string.settings_import), stringResource(R.string.settings_import_hint), enabled) {
        // Some file apps don't know the type of JSON files
        importFile.launch(arrayOf(BACKUP_TYPE, "text/plain", "application/octet-stream"))
    }
    ActionRow(stringResource(R.string.settings_clear_history), hint = null, enabled) { confirmClear = true }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text(stringResource(R.string.settings_clear_history)) },
            text = { Text(stringResource(R.string.settings_clear_question)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmClear = false
                        viewModel.onClearHistory()
                    },
                ) { Text(stringResource(R.string.action_delete)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) { Text(stringResource(R.string.action_cancel)) }
            },
        )
    }
}

@Composable
private fun AboutSection() {
    val context = LocalContext.current
    val version = remember { context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty() }
    SectionTitle(R.string.settings_about)
    ActionRow(stringResource(R.string.settings_app_info), stringResource(R.string.settings_version, version)) {
        context.open(
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null)),
        )
    }
    ActionRow(stringResource(R.string.settings_source), stringResource(R.string.settings_source_hint)) {
        context.open(Intent(Intent.ACTION_VIEW, SOURCE_URL.toUri()))
    }
}

@Composable
private fun SectionTitle(@StringRes title: Int) {
    Text(
        text = stringResource(title),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier
            .padding(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 4.dp)
            .semantics { heading() },
    )
}

@Composable
private fun SwitchRow(
    @StringRes title: Int,
    @StringRes hint: Int?,
    checked: Boolean,
    enabled: Boolean = true,
    onChange: (Boolean) -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(value = checked, enabled = enabled, role = Role.Switch, onValueChange = onChange)
            .padding(horizontal = 24.dp, vertical = 10.dp),
    ) {
        RowText(stringResource(title), hint?.let { stringResource(it) }, enabled, Modifier.weight(1f))
        // The whole row is the switch
        Switch(checked = checked, onCheckedChange = null, enabled = enabled)
    }
}

@Composable
private fun ActionRow(title: String, hint: String?, enabled: Boolean = true, onClick: () -> Unit) {
    RowText(
        title = title,
        hint = hint,
        enabled = enabled,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 14.dp),
    )
}

@Composable
private fun RowText(title: String, hint: String?, enabled: Boolean, modifier: Modifier) {
    Column(modifier.alpha(if (enabled) 1f else 0.4f)) {
        Text(title, style = MaterialTheme.typography.bodyLarge)
        if (hint != null) {
            Text(
                text = hint,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@get:StringRes
private val ThemeMode.label: Int
    get() = when (this) {
        ThemeMode.DARK -> R.string.theme_dark
        ThemeMode.LIGHT -> R.string.theme_light
        ThemeMode.SYSTEM -> R.string.theme_system
        ThemeMode.DYNAMIC -> R.string.theme_dynamic
    }

private val ThemeMode.icon: ImageVector
    get() = when (this) {
        ThemeMode.DARK -> MatriceIcons.Moon
        ThemeMode.LIGHT -> MatriceIcons.Sun
        ThemeMode.SYSTEM -> MatriceIcons.Device
        ThemeMode.DYNAMIC -> MatriceIcons.Wallpaper
    }

@StringRes
private fun SettingsMessage.text(): Int = when (this) {
    SettingsMessage.BACKUP_SAVED -> R.string.message_backup_saved
    SettingsMessage.BACKUP_FAILED -> R.string.message_backup_failed
    SettingsMessage.BACKUP_RESTORED -> R.string.message_backup_restored
    SettingsMessage.RESTORE_FAILED -> R.string.message_restore_failed
    SettingsMessage.HISTORY_CLEARED -> R.string.message_history_cleared
}

private fun Context.open(intent: Intent) {
    try {
        startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        // No browser is installed, so there is nothing to open the page with
    }
}
