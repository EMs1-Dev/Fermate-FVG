package app.busstops.fvg.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Colori presi dall'icona: blu notte, verde acqua, giallo fermata.
private val Light = lightColorScheme(
    primary = Color(0xFF1B5A8C),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD3E4F7),
    onPrimaryContainer = Color(0xFF0D2E4D),
    secondary = Color(0xFF2A8C97),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFCDEEF1),
    onSecondaryContainer = Color(0xFF07363C),
    tertiary = Color(0xFFB9850B),
    tertiaryContainer = Color(0xFFFFE6A8),
    onTertiaryContainer = Color(0xFF3D2A00),
    background = Color(0xFFF7F9FC),
    surface = Color(0xFFF7F9FC),
    surfaceContainer = Color(0xFFEBEFF4),
    surfaceContainerHigh = Color(0xFFE3E9F0),
    surfaceContainerHighest = Color(0xFFDCE3EB),
)

private val Dark = darkColorScheme(
    primary = Color(0xFF9CC8F0),
    onPrimary = Color(0xFF07304F),
    primaryContainer = Color(0xFF1B4A72),
    onPrimaryContainer = Color(0xFFD3E4F7),
    secondary = Color(0xFF7FD3DC),
    onSecondary = Color(0xFF00363C),
    secondaryContainer = Color(0xFF14505A),
    onSecondaryContainer = Color(0xFFCDEEF1),
    tertiary = Color(0xFFF2C04E),
    tertiaryContainer = Color(0xFF5A4300),
    onTertiaryContainer = Color(0xFFFFE6A8),
    background = Color(0xFF0E1620),
    surface = Color(0xFF0E1620),
    surfaceContainer = Color(0xFF17212C),
    surfaceContainerHigh = Color(0xFF1F2A36),
    surfaceContainerHighest = Color(0xFF283441),
)

@Composable
fun BusStopsTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (isSystemInDarkTheme()) Dark else Light, content = content)
}
