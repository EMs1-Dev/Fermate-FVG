package app.busstops.fvg.data

import java.io.InputStream

/**
 * Ricava dal GTFS le linee che servono ogni fermata:
 * stop_times.txt (corsa → fermate) + trips.txt (corsa → percorso) + routes.txt (percorso → numero di linea).
 * I file si possono leggere in qualsiasi ordine, così lo zip si elabora in streaming con una sola passata.
 */
class LinesBuilder {
    private val routeLabels = HashMap<String, String>()
    private val tripRoutes = HashMap<String, String>()
    private val tripStops = HashMap<String, MutableSet<String>>()
    private val stopIds = HashMap<String, String>() // una sola copia di ogni codice in memoria

    fun readRoutes(input: InputStream) = forEachRow(input, "route_id", "route_short_name", "route_long_name") { (id, short, long) ->
        // Poche linee (es. le navette) non hanno un numero: si usa il nome.
        routeLabels[id] = short.trim().ifEmpty { long.trim() }
    }

    fun readTrips(input: InputStream) = forEachRow(input, "trip_id", "route_id") { (trip, route) ->
        tripRoutes[trip] = route
    }

    fun readStopTimes(input: InputStream) {
        var lastTrip: String? = null
        var stops: MutableSet<String> = HashSet()
        forEachRow(input, "trip_id", "stop_id") { (trip, stop) ->
            if (trip != lastTrip) {
                lastTrip = trip
                stops = tripStops.getOrPut(trip) { HashSet() }
            }
            stops.add(stopIds.getOrPut(stop) { stop })
        }
    }

    /** Linee di ogni fermata (per stop_id), in ordine crescente. Vuoto se manca uno dei tre file. */
    fun build(): Map<String, List<String>> {
        val byStop = HashMap<String, MutableSet<String>>()
        for ((trip, stops) in tripStops) {
            val label = tripRoutes[trip]?.let(routeLabels::get)?.takeIf { it.isNotEmpty() } ?: continue
            for (stop in stops) byStop.getOrPut(stop) { HashSet() }.add(label)
        }
        return byStop.mapValues { (_, lines) -> lines.sortedWith(LineOrder) }
    }

    /** Legge le sole colonne richieste; una colonna assente vale "". Non chiude [input]. */
    private inline fun forEachRow(input: InputStream, vararg columns: String, action: (Array<String>) -> Unit) {
        val reader = input.bufferedReader(Charsets.UTF_8)
        val header = StopsParser.splitCsv(reader.readLine()?.removePrefix("\uFEFF") ?: return).map { it.trim() }
        val wanted = IntArray(columns.size) { header.indexOf(columns[it]) }
        if (wanted[0] < 0) return
        while (true) {
            val line = reader.readLine() ?: break
            if (line.isBlank()) continue
            val values = Array(columns.size) { "" }
            if ('"' in line) {
                val fields = StopsParser.splitCsv(line)
                for (w in wanted.indices) values[w] = fields.getOrElse(wanted[w]) { "" }
            } else {
                // Percorso veloce: stop_times.txt ha quasi un milione di righe.
                var column = 0
                var start = 0
                while (start <= line.length) {
                    val end = line.indexOf(',', start).let { if (it < 0) line.length else it }
                    for (w in wanted.indices) if (wanted[w] == column) values[w] = line.substring(start, end)
                    column++
                    start = end + 1
                }
            }
            action(values)
        }
    }
}

/** Ordine crescente "naturale": 4, 4/, 8, 17, 100, poi le linee con lettera iniziale (A, G01, P11). */
object LineOrder : Comparator<String> {
    private val PARTS = Regex("\\d+|\\D+")

    override fun compare(a: String, b: String): Int {
        val pa = PARTS.findAll(a).map { it.value }.toList()
        val pb = PARTS.findAll(b).map { it.value }.toList()
        for (i in 0 until minOf(pa.size, pb.size)) {
            val na = pa[i].toLongOrNull()
            val nb = pb[i].toLongOrNull()
            val c = when {
                na != null && nb != null -> na.compareTo(nb)
                na != null -> -1
                nb != null -> 1
                else -> pa[i].compareTo(pb[i])
            }
            if (c != 0) return c
        }
        return (pa.size - pb.size).takeIf { it != 0 } ?: a.compareTo(b)
    }
}

/** File lines.txt: una fermata per riga, "stop_id<TAB>linea<TAB>linea…". */
object LinesFile {
    fun write(lines: Map<String, List<String>>): String = buildString {
        lines.toSortedMap().forEach { (stop, l) -> append(stop).append('\t').append(l.joinToString("\t")).append('\n') }
    }

    fun read(text: String): Map<String, List<String>> = text.lineSequence()
        .filter { it.isNotBlank() }
        .associate { row -> row.split('\t').let { it[0] to it.drop(1) } }
}
