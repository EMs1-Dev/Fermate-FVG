package app.busstops.fvg.data

import java.io.InputStream

/** Azienda del consorzio TPL FVG che gestisce la linea: è la lettera iniziale dei percorsi nel GTFS (es. T17). */
enum class Operator(val code: Char, val label: String, val area: String) {
    Gorizia('G', "APT Gorizia", "Zona di Gorizia"),
    Udine('X', "Arriva Udine", "Zona di Udine"),
    Pordenone('P', "ATAP Pordenone", "Zona di Pordenone"),
    Trieste('T', "Trieste Trasporti", "Zona di Trieste"),
}

enum class Mode { Bus, Tram, Boat }

data class Line(
    /** Lettera del gestore + numero, es. "T17/": lo stesso numero esiste in più città. */
    val id: String,
    /** Percorso, es. "SAN CILINO - STAZIONE FERROVIARIA". */
    val name: String,
    val urban: Boolean,
    val mode: Mode,
) {
    val label: String get() = id.drop(1)
    val operator: Operator? get() = Operator.entries.find { it.code == id.first() }
}

/** Linee divise per gestore, nell'ordine di [Operator]; in fondo quelle di un gestore sconosciuto (null). */
fun List<Line>.byOperator(): Map<Operator?, List<Line>> =
    groupBy { it.operator }.toSortedMap(compareBy { it?.ordinal ?: Int.MAX_VALUE })

/** Linee della rete e linee che servono ogni fermata (per stop_id, in ordine crescente). */
data class Network(val lines: List<Line>, val byStop: Map<String, List<Line>>)

/**
 * Ricava dal GTFS le linee che servono ogni fermata:
 * stop_times.txt (corsa → fermate) + trips.txt (corsa → percorso) + routes.txt (percorso → linea).
 * I file si possono leggere in qualsiasi ordine, così lo zip si elabora in streaming con una sola passata.
 */
class NetworkBuilder {
    private val lines = HashMap<String, Line>()
    private val routeLines = HashMap<String, String>()
    private val tripRoutes = HashMap<String, String>()
    private val tripStops = HashMap<String, MutableSet<String>>()
    private val stopIds = HashMap<String, String>() // una sola copia di ogni codice in memoria

    fun readRoutes(input: InputStream) = forEachRow(
        input, "route_id", "route_short_name", "route_long_name", "route_type", "route_color",
    ) { (route, short, long, type, color) ->
        val name = long.trim()
        // Poche linee (es. le navette) non hanno un numero: si usa il nome.
        val label = short.trim().ifEmpty { name }
        val operator = route.substringAfterLast(':').firstOrNull()
        if (label.isNotEmpty() && operator != null) {
            val mode = when (type) {
                "0" -> Mode.Tram
                "4" -> Mode.Boat
                else -> Mode.Bus
            }
            // Il tipo è nel colore: arancio urbane, verde extraurbane; le poche altre si riconoscono da mezzo e nome.
            val urban = when (color.uppercase()) {
                "ED9B33" -> true
                "00AA13" -> false
                else -> mode == Mode.Tram || name.contains("LINEA URBANA", ignoreCase = true)
            }
            val id = operator + label
            lines.getOrPut(id) { Line(id, name, urban, mode) }
            routeLines[route] = id
        }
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

    /** Null se manca uno dei tre file. */
    fun build(): Network? {
        val byStop = HashMap<String, MutableSet<Line>>()
        for ((trip, stops) in tripStops) {
            val line = tripRoutes[trip]?.let(routeLines::get)?.let(lines::get) ?: continue
            for (stop in stops) byStop.getOrPut(stop) { HashSet() }.add(line)
        }
        if (byStop.isEmpty()) return null
        val used = byStop.values.flatMapTo(HashSet()) { it }
        return Network(used.sortedWith(LineOrder), byStop.mapValues { (_, l) -> l.sortedWith(LineOrder) })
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
object LineOrder : Comparator<Line> {
    private val PARTS = Regex("\\d+|\\D+")

    override fun compare(a: Line, b: Line): Int =
        compareLabels(a.label, b.label).takeIf { it != 0 } ?: a.id.compareTo(b.id)

    fun compareLabels(a: String, b: String): Int {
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

/**
 * File network.txt, con i campi separati da tabulazioni:
 * "L  id  U|E  mezzo  nome" per ogni linea, poi "S  stop_id  linea  linea…" per ogni fermata.
 */
object NetworkFile {
    fun write(network: Network): String = buildString {
        network.lines.forEach { l ->
            appendLine(listOf("L", l.id, if (l.urban) "U" else "E", l.mode.name, l.name.replace('\t', ' ')).joinToString("\t"))
        }
        network.byStop.toSortedMap().forEach { (stop, lines) ->
            appendLine((listOf("S", stop) + lines.map { it.id }).joinToString("\t"))
        }
    }

    fun read(text: String): Network {
        val lines = LinkedHashMap<String, Line>()
        val byStop = HashMap<String, List<Line>>()
        text.lineSequence().filter { it.isNotBlank() }.forEach { row ->
            val f = row.split('\t')
            if (f[0] == "L") lines[f[1]] = Line(f[1], f[4], f[2] == "U", Mode.valueOf(f[3]))
            else byStop[f[1]] = f.drop(2).mapNotNull(lines::get)
        }
        return Network(lines.values.toList(), byStop)
    }
}
