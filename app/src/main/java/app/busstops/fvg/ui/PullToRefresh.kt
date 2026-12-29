package app.busstops.fvg.ui

import android.view.HapticFeedbackConstants
import android.webkit.WebView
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
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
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
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChangeIgnoreConsumed
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.busstops.fvg.data.Mode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.math.abs

/** Spazio da aprire sopra l'elenco perché al rilascio parta l'aggiornamento; il dito percorre il doppio. */
private val TRIGGER = 72.dp
private val REST = 64.dp
private val MAX = 112.dp

/** L'animazione dura almeno un giro, anche se la posizione arriva subito. */
private const val MIN_REFRESH_MS = 1200L
private const val RUN_MS = 600

/** Da dove parte il trascinamento: un elenco o una pagina web. */
sealed interface PullSource {
    class ListTop(val list: LazyListState) : PullSource {
        val atTop: Boolean get() = list.isScrollInProgress && !list.canScrollBackward
    }

    /** La pagina gestisce il tocco da sé: quando si apre lo spazio il gesto le va tolto. */
    class PageTop(val page: () -> WebView?) : PullSource {
        /** Falso se sotto il dito c'è una parte della pagina già scorsa, o che usa il trascinamento, come una mappa. */
        private var free = true

        val atTop: Boolean get() = free && page()?.canScrollVertically(-1) == false

        fun onDown(at: Offset) {
            free = true
            val page = page()?.takeIf { it.width > 0 && it.height > 0 } ?: return
            page.evaluateJavascript(isFreeAt(at.x / page.width, at.y / page.height)) { if (it == "false") free = false }
        }

        private fun isFreeAt(x: Float, y: Float) = """
            (function() {
              var e = document.elementFromPoint(innerWidth * $x, innerHeight * $y);
              for (; e && e !== document.documentElement; e = e.parentElement)
                if (e.scrollTop > 0 || getComputedStyle(e).touchAction === 'none') return false;
              return true;
            })()
        """.trimIndent()
    }
}

/**
 * Trascinando [content] verso il basso quando è in cima, come indica [source], si apre uno spazio con un autobus che percorre
 * la sua linea: al capolinea, rilasciando, parte [onRefresh] e l'autobus fa la spola finché [busy] è vero.
 * [label] descrive l'aggiornamento per TalkBack.
 */
@Composable
fun PullToRefresh(source: PullSource, busy: Boolean, label: String, onRefresh: () -> Unit, content: @Composable () -> Unit) {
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

    Box(
        Modifier
            .fillMaxSize()
            .clipToBounds()
            .nestedScroll(pull)
            .pointerInput(pull, source) { followFinger(source, pull) },
    ) {
        if (pull.visible) BusLine(pull, label, Modifier.align(Alignment.TopCenter))
        Box(Modifier.fillMaxSize().graphicsLayer { translationY = pull.offset }) { content() }
    }
}

/**
 * Apre lo spazio seguendo direttamente il dito. Non si può usare onPostScroll: da Android 12, appena
 * l'elenco si tende, l'effetto elastico tiene per sé tutto il trascinamento e lì non arriva più nulla.
 */
private suspend fun PointerInputScope.followFinger(source: PullSource, pull: PullState) = awaitEachGesture {
    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
    var finger = down.id
    if (source is PullSource.PageTop) source.onDown(down.position)
    var moved = Offset.Zero
    var taken = false // il gesto è stato tolto alla pagina
    while (true) {
        val event = awaitPointerEvent(PointerEventPass.Initial)
        val change = event.changes.find { it.id == finger } ?: break
        if (change.changedToUpIgnoreConsumed()) {
            finger = event.changes.find { it.pressed }?.id ?: run {
                // Un gesto annullato dal sistema arriva come un rilascio già consumato.
                pull.release(cancelled = change.isConsumed)
                if (taken) change.consume()
                return@awaitEachGesture
            }
            continue
        }
        val step = change.positionChangeIgnoreConsumed()
        when (source) {
            // Con l'elenco in cima e in trascinamento; poi, finché lo spazio è aperto, anche tornando su.
            is PullSource.ListTop -> if (pull.offset > 0f || source.atTop) pull.dragBy(step.y / 2)
            is PullSource.PageTop -> {
                moved += step
                if (!taken && event.changes.size == 1 && source.atTop) {
                    taken = moved.y > viewConfiguration.touchSlop && moved.y > abs(moved.x)
                }
                if (taken) {
                    pull.dragBy(step.y / 2)
                    event.changes.forEach { it.consume() }
                }
            }
        }
    }
    pull.release(cancelled = true)
}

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

    fun dragBy(delta: Float) {
        if (delta == 0f) return
        settling?.cancel()
        val before = offset
        offset = (before + delta).coerceIn(0f, max)
        visible = offset > 0f
        if (!refreshing) {
            bus = (offset / trigger).coerceAtMost(1f)
            if (before < trigger && offset >= trigger) onReady()
        }
    }

    // Tornando indietro col dito prima si richiude lo spazio, poi scorre l'elenco.
    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset =
        if (source == NestedScrollSource.UserInput && available.y < 0 && offset > 0) available.copy(x = 0f) else Offset.Zero

    /** Il dito si è staccato: oltre la soglia parte l'aggiornamento. */
    fun release(cancelled: Boolean) {
        if (offset == 0f) return
        if (!cancelled && !refreshing && offset >= trigger) {
            refreshing = true
            onRefresh()
        }
        settle(if (refreshing) rest else 0f)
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
private fun BusLine(pull: PullState, label: String, modifier: Modifier) {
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
                    contentDescription = label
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
