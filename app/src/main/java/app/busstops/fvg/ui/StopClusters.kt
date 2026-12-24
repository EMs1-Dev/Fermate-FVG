package app.busstops.fvg.ui

import app.busstops.fvg.data.Stop
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.tan

/** Una o più fermate disegnate con un solo simbolo. */
class StopCluster(val stops: List<Stop>) {
    val lat = stops.sumOf { it.lat } / stops.size
    val lon = stops.sumOf { it.lon } / stops.size
}

/** Sotto questo numero di fermate (es. quelle di una linea) si mostrano tutte, senza raggrupparle. */
private const val ALWAYS_SINGLE = 200

/** Da questo zoom in poi le fermate non si raggruppano più. */
private const val SINGLE_ZOOM = 16

/** Raggruppa le fermate vicine su una griglia fissa rispetto alla mappa, così i gruppi non cambiano spostandola. */
fun clusterStops(stops: List<Stop>, zoom: Int): List<StopCluster> {
    val placed = stops.filter { it.hasPosition }
    if (zoom >= SINGLE_ZOOM || placed.size <= ALWAYS_SINGLE) return placed.map { StopCluster(listOf(it)) }
    val cells = 2.0.pow(zoom) * 4 // 4 celle per lato di ogni riquadro della mappa
    return placed.groupBy {
        val lat = Math.toRadians(it.lat)
        val x = (it.lon + 180) / 360
        val y = (1 - ln(tan(lat) + 1 / cos(lat)) / PI) / 2
        floor(x * cells).toLong() to floor(y * cells).toLong()
    }.values.map(::StopCluster)
}
