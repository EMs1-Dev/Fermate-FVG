package app.busstops.fvg.ui

import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import app.busstops.fvg.data.Mode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Spazio da aprire sopra l'elenco perché al rilascio parta l'aggiornamento; il dito percorre il doppio. */
private val TRIGGER = 72.dp
private val REST = 64.dp
private val MAX = 112.dp

/** L'animazione dura almeno un giro, anche se la posizione arriva subito. */
private const val MIN_REFRESH_MS = 1200L
private const val RUN_MS = 600

/**
 * Trascinando [content] verso il basso si apre uno spazio con un autobus che percorre la sua linea:
 * al capolinea, rilasciando, parte [onRefresh] e l'autobus fa la spola finché [busy] è vero.
 */
@Composable
fun PullToRefresh(busy: Boolean, onRefresh: () -> Unit, content: @Composable () -> Unit) {
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val view = LocalView.current
    val currentBusy by rememberUpdatedState(busy)
    val pull = remember(density) {
        with(density) { PullState(scope, TRIGGER.toPx(), REST.toPx(), MAX.toPx()) }
    }
    pull.onRefresh = onRefresh
    pull.onReady = { view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK) }

    LaunchedEffect(pull.refreshing) {
        if (pull.refreshing) {
            delay(MIN_REFRESH_MS)
            snapshotFlow { currentBusy }.first { !it }
            pull.finish()
        }
    }

    Box(Modifier.fillMaxSize().clipToBounds().nestedScroll(pull)) {
        if (pull.visible) BusLine(pull, Modifier.align(Alignment.TopCenter))
        Box(Modifier.fillMaxSize().graphicsLayer { translationY = pull.offset }) { content() }
    }
}

/**
 * Prende solo metà del trascinamento in eccesso: l'altra metà resta all'elenco, che conserva così
 * il suo effetto elastico.
 */
private class PullState(
    private val scope: CoroutineScope,
    private val trigger: Float,
    private val rest: Float,
    private val max: Float,
) : NestedScrollConnection {
    var onRefresh: () -> Unit = {}
    var onReady: () -> Unit = {}

    var offset by mutableFloatStateOf(0f)
        private set
    var refreshing by mutableStateOf(false)
        private set
    var visible by mutableStateOf(false)
        private set

    /** Posizione dell'autobus sulla linea, da 0 a 1. */
    var bus by mutableFloatStateOf(0f)

    /** Quanto è aperto lo spazio, da 0 a 1. */
    val openness: Float get() = (offset / rest).coerceIn(0f, 1f)

    private var settling: Job? = null

    private fun dragBy(delta: Float): Offset {
        settling?.cancel()
        val before = offset
        offset = (before + delta).coerceIn(0f, max)
        visible = offset > 0f
        if (!refreshing) {
            bus = (offset / trigger).coerceAtMost(1f)
            if (before < trigger && offset >= trigger) onReady()
        }
        return Offset(0f, offset - before)
    }

    // Tornando indietro col dito prima si richiude lo spazio, poi scorre l'elenco.
    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset =
        if (source == NestedScrollSource.UserInput && available.y < 0 && offset > 0) dragBy(available.y) else Offset.Zero

    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset =
        if (source == NestedScrollSource.UserInput && available.y > 0) dragBy(available.y / 2) else Offset.Zero

    override suspend fun onPreFling(available: Velocity): Velocity {
        if (offset > 0) {
            if (!refreshing && offset >= trigger) {
                refreshing = true
                onRefresh()
            }
            settle(if (refreshing) rest else 0f)
        }
        return Velocity.Zero
    }

    fun finish() {
        refreshing = false
        settle(0f, moveBus = false)
    }

    private fun settle(target: Float, moveBus: Boolean = !refreshing) {
        settling?.cancel()
        settling = scope.launch {
            animate(offset, target, animationSpec = spring(Spring.DampingRatioLowBouncy, Spring.StiffnessMediumLow)) { value, _ ->
                offset = value.coerceAtLeast(0f)
                if (moveBus) bus = (offset / trigger).coerceAtMost(1f)
            }
            visible = target > 0f
        }
    }
}

/** Una linea con le sue fermate e l'autobus che la percorre. */
@Composable
private fun BusLine(pull: PullState, modifier: Modifier) {
    if (pull.refreshing) {
        // Parte dal capolinea, dove l'ha lasciato il trascinamento.
        val position by rememberInfiniteTransition(label = "bus").animateFloat(
            1f, 0f, infiniteRepeatable(tween(RUN_MS, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "bus",
        )
        LaunchedEffect(Unit) { snapshotFlow { position }.collect { pull.bus = it } }
    }

    val colors = MaterialTheme.colorScheme
    val icon = rememberVectorPainter(Mode.Bus.icon)
    Canvas(
        modifier
            .width(176.dp)
            .height(REST)
            .graphicsLayer {
                // Compare al centro dello spazio che si apre.
                translationY = (pull.offset - size.height) / 2
                alpha = ((pull.openness - 0.3f) / 0.7f).coerceIn(0f, 1f)
            }
            .semantics {
                if (pull.refreshing) {
                    contentDescription = "Aggiorno le fermate vicine"
                    liveRegion = LiveRegionMode.Polite
                }
            },
    ) {
        val radius = 17.dp.toPx()
        val start = radius
        val length = size.width - 2 * radius
        val y = center.y
        val busX = start + length * pull.bus

        drawLine(colors.surfaceContainerHighest, Offset(start, y), Offset(start + length, y), 5.dp.toPx(), StrokeCap.Round)
        drawLine(colors.secondary, Offset(start, y), Offset(busX, y), 5.dp.toPx(), StrokeCap.Round)
        for (i in 0..3) {
            val stop = Offset(start + length * i / 3, y)
            val reached = busX >= stop.x - 1f
            drawCircle(colors.background, 6.dp.toPx(), stop)
            drawCircle(if (reached) colors.secondary else colors.outline, 5.dp.toPx(), stop, style = Stroke(2.5.dp.toPx()))
        }

        drawCircle(colors.background, radius + 2.dp.toPx(), Offset(busX, y))
        drawCircle(colors.primary, radius, Offset(busX, y))
        val side = 20.dp.toPx()
        translate(busX - side / 2, y - side / 2) {
            with(icon) { draw(Size(side, side), colorFilter = ColorFilter.tint(colors.onPrimary)) }
        }
    }
}
