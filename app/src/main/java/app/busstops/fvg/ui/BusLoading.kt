package app.busstops.fvg.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import app.busstops.fvg.data.Mode

val BusTrackSize = DpSize(176.dp, 64.dp)

private const val RUN_MS = 600

/** Caricamento in corso, in tutta l'app: un autobus che fa la spola sulla sua linea. [label] lo descrive per TalkBack. */
@Composable
fun BusLoading(label: String, modifier: Modifier = Modifier) {
    val position = rememberBusShuttle()
    BusTrack({ position.value }, modifier.size(BusTrackSize).describeLoading(label))
}

fun Modifier.describeLoading(label: String): Modifier = semantics {
    contentDescription = label
    liveRegion = LiveRegionMode.Polite
}

/** Posizione dell'autobus, da 0 a 1 e ritorno, partendo da [from]. */
@Composable
fun rememberBusShuttle(from: Float = 0f): State<Float> = rememberInfiniteTransition(label = "bus").animateFloat(
    from, 1f - from, infiniteRepeatable(tween(RUN_MS, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "bus",
)

/** Una linea con le sue fermate e l'autobus al punto [position], da 0 a 1. In spazi bassi si rimpicciolisce. */
@Composable
fun BusTrack(position: () -> Float, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    val icon = rememberVectorPainter(Mode.Bus.icon)
    Canvas(modifier) {
        val unit = minOf(1.dp.toPx(), size.height / 40f) // il cerchio dell'autobus, con il bordo, è alto 38 unità
        val radius = 17 * unit
        val start = radius
        val length = size.width - 2 * radius
        val y = center.y
        val busX = start + length * position()

        drawLine(colors.surfaceContainerHighest, Offset(start, y), Offset(start + length, y), 5 * unit, StrokeCap.Round)
        drawLine(colors.secondary, Offset(start, y), Offset(busX, y), 5 * unit, StrokeCap.Round)
        for (i in 0..3) {
            val stop = Offset(start + length * i / 3, y)
            val reached = busX >= stop.x - 1f
            drawCircle(colors.background, 6 * unit, stop)
            drawCircle(if (reached) colors.secondary else colors.outline, 5 * unit, stop, style = Stroke(2.5f * unit))
        }

        drawCircle(colors.background, radius + 2 * unit, Offset(busX, y))
        drawCircle(colors.primary, radius, Offset(busX, y))
        val side = 20 * unit
        translate(busX - side / 2, y - side / 2) {
            with(icon) { draw(Size(side, side), colorFilter = ColorFilter.tint(colors.onPrimary)) }
        }
    }
}
