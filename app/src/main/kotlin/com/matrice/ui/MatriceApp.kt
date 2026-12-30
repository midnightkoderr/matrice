package com.matrice.ui

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import com.matrice.R
import com.matrice.domain.model.AppSettings
import com.matrice.ui.editor.EditorScreen
import com.matrice.ui.editor.EditorViewModel
import com.matrice.ui.history.HistoryScreen
import com.matrice.ui.icons.MatriceIcons
import com.matrice.ui.scanner.ScannerScreen
import com.matrice.ui.settings.SettingsScreen
import org.koin.androidx.compose.koinViewModel

private enum class Destination(@StringRes val label: Int, val icon: ImageVector) {
    CREATE(R.string.nav_create, MatriceIcons.Create),
    SCAN(R.string.nav_scan, MatriceIcons.Scan),
    HISTORY(R.string.nav_history, MatriceIcons.History),
    SETTINGS(R.string.nav_settings, MatriceIcons.Settings),
}

private object NoHaptics : HapticFeedback {
    override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) = Unit
}

@Composable
fun MatriceApp(settings: AppSettings) {
    val haptics = if (settings.haptics) LocalHapticFeedback.current else NoHaptics
    CompositionLocalProvider(LocalHapticFeedback provides haptics) { Destinations(settings) }
}

@Composable
private fun Destinations(settings: AppSettings) {
    // The same instance as in the editor, which can be filled from the history
    val editor = koinViewModel<EditorViewModel>()
    var destination by rememberSaveable { mutableStateOf(Destination.CREATE) }
    val savedStates = rememberSaveableStateHolder()
    BackHandler(enabled = destination != Destination.CREATE) { destination = Destination.CREATE }

    Scaffold(
        bottomBar = {
            NavigationBar {
                Destination.entries.forEach { item ->
                    NavigationBarItem(
                        selected = item == destination,
                        onClick = { destination = item },
                        icon = {
                            Icon(item.icon, contentDescription = null)
                        },
                        label = { Text(stringResource(item.label)) },
                    )
                }
            }
        },
    ) { padding ->
        // Only the bar at the bottom: each screen handles the other edges itself
        val bottom = PaddingValues(bottom = padding.calculateBottomPadding())
        val modifier = Modifier
            .padding(bottom)
            .consumeWindowInsets(bottom)
        savedStates.SaveableStateProvider(destination) {
            when (destination) {
                Destination.CREATE -> EditorScreen(settings.autoCopy, modifier, editor)
                Destination.SCAN -> ScannerScreen(settings.soundOnScan, modifier)
                Destination.HISTORY -> HistoryScreen(
                    onEdit = {
                        editor.onHistoryItemOpened(it)
                        destination = Destination.CREATE
                    },
                    modifier = modifier,
                )
                Destination.SETTINGS -> SettingsScreen(modifier)
            }
        }
    }
}
