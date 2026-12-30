package com.matrice.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

enum class ThemeMode { DARK, LIGHT, SYSTEM, DYNAMIC }

internal val MatriceDarkColors = darkColorScheme(
    primary = Color(0xFFF5F2EA),
    onPrimary = Color(0xFF1C1B18),
    primaryContainer = Color(0xFF33322E),
    onPrimaryContainer = Color(0xFFF5F2EA),
    secondary = Color(0xFFCAC6BC),
    onSecondary = Color(0xFF32302A),
    secondaryContainer = Color(0xFF2A2925),
    onSecondaryContainer = Color(0xFFE7E2D8),
    tertiary = Color(0xFFB9CBB9),
    onTertiary = Color(0xFF243427),
    background = Color(0xFF121210),
    onBackground = Color(0xFFEAE7DF),
    surface = Color(0xFF121210),
    onSurface = Color(0xFFEAE7DF),
    surfaceVariant = Color(0xFF2A2925),
    onSurfaceVariant = Color(0xFFB0ACA2),
    surfaceContainerLowest = Color(0xFF0C0C0B),
    surfaceContainerLow = Color(0xFF181816),
    surfaceContainer = Color(0xFF1D1D1A),
    surfaceContainerHigh = Color(0xFF272724),
    surfaceContainerHighest = Color(0xFF32322E),
    outline = Color(0xFF7D7A72),
    outlineVariant = Color(0xFF3A3934),
)

internal val MatriceLightColors = lightColorScheme(
    primary = Color(0xFF2B2A26),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE6E2D8),
    onPrimaryContainer = Color(0xFF1C1B18),
    secondary = Color(0xFF5F5C54),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE9E5DB),
    onSecondaryContainer = Color(0xFF1F1D18),
    tertiary = Color(0xFF45604A),
    onTertiary = Color(0xFFFFFFFF),
    background = Color(0xFFFBF9F4),
    onBackground = Color(0xFF1C1B18),
    surface = Color(0xFFFBF9F4),
    onSurface = Color(0xFF1C1B18),
    surfaceVariant = Color(0xFFE6E2D8),
    onSurfaceVariant = Color(0xFF4C4A43),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF5F3ED),
    surfaceContainer = Color(0xFFF0EDE6),
    surfaceContainerHigh = Color(0xFFEAE7E0),
    surfaceContainerHighest = Color(0xFFE4E1DA),
    outline = Color(0xFF7D7A72),
    outlineVariant = Color(0xFFCFCBC1),
)

/** Makes the page background fully black and keeps raised surfaces just visible on OLED screens. */
internal fun ColorScheme.toPureBlack(): ColorScheme = copy(
    background = Color.Black,
    surface = Color.Black,
    surfaceDim = Color.Black,
    surfaceContainerLowest = Color.Black,
    surfaceContainerLow = Color(0xFF0A0A0A),
    surfaceContainer = Color(0xFF101010),
    surfaceContainerHigh = Color(0xFF181818),
    surfaceContainerHighest = Color(0xFF202020),
)

@Composable
fun isDarkTheme(mode: ThemeMode): Boolean = when (mode) {
    ThemeMode.DARK -> true
    ThemeMode.LIGHT -> false
    ThemeMode.SYSTEM, ThemeMode.DYNAMIC -> isSystemInDarkTheme()
}

/** [ThemeMode.DYNAMIC] uses the wallpaper colors on Android 12+ and the Matrice colors below that. */
@Composable
fun MatriceTheme(
    mode: ThemeMode = ThemeMode.SYSTEM,
    pureBlack: Boolean = true,
    content: @Composable () -> Unit,
) {
    val dark = isDarkTheme(mode)
    val base = if (mode == ThemeMode.DYNAMIC && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val context = LocalContext.current
        if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else {
        if (dark) MatriceDarkColors else MatriceLightColors
    }
    MaterialTheme(
        colorScheme = if (dark && pureBlack) base.toPureBlack() else base,
        content = content,
    )
}
