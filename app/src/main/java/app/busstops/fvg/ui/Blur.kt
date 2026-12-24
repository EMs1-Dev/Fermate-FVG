package app.busstops.fvg.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeProgressive
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect

// La sfocatura richiede Android 12L (API 32): sulle versioni precedenti restano la sfumatura e la toolbar a tinta unita.

/** Sfocatura progressiva in fondo allo schermo: il contenuto svanisce gradualmente dietro la toolbar. */
@Composable
fun BottomBlur(content: HazeState, modifier: Modifier = Modifier) {
    val background = MaterialTheme.colorScheme.background
    Box(
        modifier
            .fillMaxWidth()
            .height(listBottomPadding().calculateBottomPadding())
            .hazeEffect(
                content,
                HazeStyle(background, tint = null, blurRadius = 14.dp, noiseFactor = 0f, fallbackTint = HazeTint(Color.Transparent)),
            ) {
                progressive = HazeProgressive.verticalGradient(startIntensity = 0f, endIntensity = 1f, preferPerformance = true)
            }
            .background(Brush.verticalGradient(listOf(background.copy(alpha = 0f), background.copy(alpha = 0.85f)))),
    )
}

/** Vetro smerigliato del colore della toolbar. */
@Composable
fun Modifier.frostedGlass(content: HazeState): Modifier {
    val color = MaterialTheme.colorScheme.surfaceContainerHighest
    return hazeEffect(
        content,
        HazeStyle(
            MaterialTheme.colorScheme.background,
            tint = HazeTint(color.copy(alpha = 0.72f)),
            blurRadius = 24.dp,
            noiseFactor = 0f,
            fallbackTint = HazeTint(color),
        ),
    )
}
