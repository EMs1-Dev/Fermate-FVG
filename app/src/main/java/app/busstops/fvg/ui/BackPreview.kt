package app.busstops.fvg.ui

import androidx.activity.BackEventCompat
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** Falso per l'elenco mentre è coperto da una fermata: il gesto indietro spetta alla fermata. */
val LocalBackEnabled = compositionLocalOf { true }

/** Anteprima del gesto indietro: la schermata si rimpicciolisce seguendo il dito e scopre quella precedente. */
class BackPreview {
    /** Vero durante il gesto: la schermata precedente va disegnata sotto. */
    var active by mutableStateOf(false)
        internal set

    /** Avanzamento del gesto, da 0 a 1. */
    internal var progress by mutableFloatStateOf(0f)

    /** Uscita dopo il rilascio, da 0 a 1. */
    internal var exit by mutableFloatStateOf(0f)
    internal var direction = 1f
    internal var cancelling: Job? = null

    internal fun reset() {
        active = false
        progress = 0f
        exit = 0f
    }
}

private val GestureEasing = CubicBezierEasing(0.1f, 0.1f, 0f, 1f)

/**
 * Gestisce il gesto indietro. Con i tasti o prima di Android 14 non c'è anteprima e [onBack] è immediato.
 * [animateExit] falso se l'uscita dopo il rilascio è già animata da chi chiama.
 */
@Composable
fun rememberBackPreview(enabled: Boolean, animateExit: Boolean = true, onBack: () -> Unit): BackPreview {
    val preview = remember { BackPreview() }
    val scope = rememberCoroutineScope()
    val currentOnBack by rememberUpdatedState(onBack)
    PredictiveBackHandler(enabled && LocalBackEnabled.current) { events ->
        try {
            events.collect { event ->
                preview.cancelling?.cancel()
                preview.direction = if (event.swipeEdge == BackEventCompat.EDGE_RIGHT) -1f else 1f
                preview.progress = event.progress
                preview.active = true
            }
            if (animateExit) {
                if (preview.active) animate(0f, 1f, animationSpec = tween(160)) { value, _ -> preview.exit = value }
                currentOnBack()
                preview.reset()
            } else {
                currentOnBack()
            }
        } catch (e: CancellationException) {
            // Gesto annullato: la schermata torna al suo posto.
            preview.cancelling = scope.launch {
                animate(preview.progress, 0f, animationSpec = tween(200)) { value, _ -> preview.progress = value }
                preview.reset()
            }
            throw e
        }
    }
    return preview
}

/** Da applicare alla schermata che si sta lasciando. */
@Composable
fun Modifier.backPreview(preview: BackPreview): Modifier {
    if (!preview.active) return this
    return graphicsLayer {
        val p = GestureEasing.transform(preview.progress)
        scaleX = 1f - 0.1f * p
        scaleY = scaleX
        translationX = preview.direction * (16.dp.toPx() * p + 64.dp.toPx() * preview.exit)
        alpha = 1f - preview.exit
        shape = RoundedCornerShape(28.dp * p)
        clip = true
    }.background(MaterialTheme.colorScheme.background)
}
