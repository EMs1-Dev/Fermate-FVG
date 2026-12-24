package app.busstops.fvg.data

import android.content.Context
import java.io.File
import java.io.InputStream
import java.text.Normalizer
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

data class Stop(
    val id: String,
    val code: String,
    val name: String,
    val lat: Double,
    val lon: Double,
    /** Linee che fermano qui, in ordine crescente. */
    val lines: List<String> = emptyList(),
) {
    /** Nome normalizzato (minuscolo, senza accenti) per la ricerca. */
    val searchKey: String = normalize(name)

    val hasPosition: Boolean get() = !lat.isNaN() && !lon.isNaN()
}

data class NearbyStop(val stop: Stop, val distanceMeters: Double)

fun normalize(s: String): String =
    Normalizer.normalize(s, Normalizer.Form.NFD)
        .replace(Regex("\\p{Mn}+"), "")
        .lowercase()

/** Distanza in metri tra due coordinate (formula dell'emisenoverso). */
fun haversine(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
    val r = 6_371_000.0
    val dLat = Math.toRadians(lat2 - lat1)
    val dLon = Math.toRadians(lon2 - lon1)
    val a = sin(dLat / 2).pow(2) +
        cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2)
    return 2 * r * asin(sqrt(a))
}

object StopsParser {
    /** Divide una riga CSV rispettando i campi tra virgolette (e le "" di escape). */
    fun splitCsv(line: String): List<String> {
        val out = ArrayList<String>(5)
        val sb = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val c = line[i]
            when {
                inQuotes && c == '"' && i + 1 < line.length && line[i + 1] == '"' -> { sb.append('"'); i++ }
                c == '"' -> inQuotes = !inQuotes
                c == ',' && !inQuotes -> { out.add(sb.toString()); sb.setLength(0) }
                else -> sb.append(c)
            }
            i++
        }
        out.add(sb.toString())
        return out
    }

    fun parse(input: InputStream): List<Stop> {
        val lines = input.bufferedReader(Charsets.UTF_8).readLines()
        if (lines.isEmpty()) return emptyList()
        val header = splitCsv(lines[0].removePrefix("\uFEFF")).map { it.trim() }
        fun idx(name: String, fallback: Int) = header.indexOf(name).takeIf { it >= 0 } ?: fallback
        val iId = idx("stop_id", 0)
        val iCode = idx("stop_code", 1)
        val iName = idx("stop_name", 2)
        val iLat = idx("stop_lat", 3)
        val iLon = idx("stop_lon", 4)
        val stops = ArrayList<Stop>(lines.size)
        for (k in 1 until lines.size) {
            val line = lines[k].trimEnd('\r')
            if (line.isBlank()) continue
            val f = splitCsv(line)
            if (f.size <= maxOf(iId, iCode, iName, iLat, iLon)) continue
            val lat = f[iLat].trim().toDoubleOrNull() ?: continue
            val lon = f[iLon].trim().toDoubleOrNull() ?: continue
            val code = f[iCode].trim().ifEmpty { f[iId].trim() }
            stops.add(Stop(f[iId].trim(), code, f[iName].trim(), lat, lon))
        }
        return stops
    }
}

class StopsRepository(private val context: Context) {
    val stopsFile: File get() = File(context.filesDir, "stops.txt")
    val linesFile: File get() = File(context.filesDir, "lines.txt")

    /** Per ogni file usa la copia scaricata se presente, altrimenti quella inclusa nell'app. */
    fun load(): List<Stop> {
        val lines = LinesFile.read(linesText())
        val stops = runCatching { openStops().use { StopsParser.parse(it) } }.getOrNull()?.takeIf { it.isNotEmpty() }
            ?: context.assets.open("stops.txt").use { StopsParser.parse(it) }
        return stops.map { it.copy(lines = lines[it.id].orEmpty()) }
    }

    fun openStops(): InputStream = open(stopsFile)
    fun linesText(): String = open(linesFile).use { it.bufferedReader().readText() }

    private fun open(file: File): InputStream =
        if (file.length() > 0) file.inputStream() else context.assets.open(file.name)
}
