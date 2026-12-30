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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.matrice.R
import com.matrice.ui.editor.EditorScreen
import com.matrice.ui.icons.MatriceIcons
import com.matrice.ui.scanner.ScannerScreen

private enum class Destination(@StringRes val label: Int) {
    CREATE(R.string.nav_create),
    SCAN(R.string.nav_scan),
}

@Composable
fun MatriceApp() {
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
                            Icon(
                                imageVector = if (item == Destination.CREATE) MatriceIcons.Create else MatriceIcons.Scan,
                                contentDescription = null,
                            )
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
                Destination.CREATE -> EditorScreen(modifier)
                Destination.SCAN -> ScannerScreen(modifier)
            }
        }
    }
}
