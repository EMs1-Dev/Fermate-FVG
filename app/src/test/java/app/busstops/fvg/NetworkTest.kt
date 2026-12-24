package app.busstops.fvg

import app.busstops.fvg.data.Line
import app.busstops.fvg.data.LineOrder
import app.busstops.fvg.data.Mode
import app.busstops.fvg.data.Network
import app.busstops.fvg.data.NetworkBuilder
import app.busstops.fvg.data.NetworkFile
import app.busstops.fvg.data.Operator
import app.busstops.fvg.data.Stop
import app.busstops.fvg.data.StopFilter
import app.busstops.fvg.data.StopsParser
import app.busstops.fvg.data.byOperator
import app.busstops.fvg.ui.clusterStops
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class NetworkTest {
    private val routes = "route_id,agency_id,route_short_name,route_long_name,route_type,route_color\n" +
        "F#1:T17/A,X,17/,Linea,3,ED9B33\nF#1:X04A,X,4,\"A, B\",3,ED9B33\nF#1:G01A,X,G01,C,3,00AA13\n" +
        "F#1:G27A,X,,NAVETTE,3,00AA13\nF#1:T02A,X,2,Tram,0,00358E\n"
    private val trips = "route_id,service_id,trip_id,trip_headsign\nF#1:T17/A,s,t1,\"Via X, 1\"\nF#1:X04A,s,t2,Y\n" +
        "F#1:G01A,s,t3,Z\nF#1:G27A,s,t4,Z\nF#1:X04A,s,t5,Y\nF#1:T02A,s,t6,Y\n"
    private val times = "trip_id,arrival_time,departure_time,stop_id,stop_sequence\n" +
        "t1,1,1,A,1\nt1,1,1,B,2\nt2,1,1,A,1\nt3,1,1,A,1\nt4,1,1,B,1\nt5,1,1,A,1\nsconosciuta,1,1,B,1\nt1,1,1,C,3\nt6,1,1,D,1\n"
    private val expected = mapOf(
        "A" to listOf("X4", "T17/", "GG01"), "B" to listOf("T17/", "GNAVETTE"), "C" to listOf("T17/"), "D" to listOf("T2"),
    )

    private fun Network.ids() = byStop.mapValues { (_, l) -> l.map { it.id } }

    @Test fun linesOfEachStopInAnyFileOrder() {
        val a = NetworkBuilder().apply {
            readRoutes(routes.byteInputStream()); readTrips(trips.byteInputStream()); readStopTimes(times.byteInputStream())
        }.build()!!
        val b = NetworkBuilder().apply {
            readStopTimes(times.byteInputStream()); readTrips(trips.byteInputStream()); readRoutes(routes.byteInputStream())
        }.build()!!
        assertEquals(expected, a.ids())
        assertEquals(a, b)
        assertEquals(a, NetworkFile.read(NetworkFile.write(a)))
        assertEquals(Line("T2", "Tram", urban = true, Mode.Tram), a.byStop["D"]!!.single())
        assertEquals(Operator.Gorizia, a.byStop["A"]!!.last().operator)
        assertFalse(a.byStop["A"]!!.last().urban)
    }

    @Test fun missingFileGivesNothing() =
        assertNull(NetworkBuilder().apply { readStopTimes(times.byteInputStream()) }.build())

    @Test fun increasingOrder() = assertEquals(
        listOf("1", "3", "3PO", "4", "4/", "4BA", "8", "17", "100", "A", "G01", "G22", "P11"),
        listOf("P11", "G22", "100", "4BA", "8", "17", "3PO", "4/", "A", "1", "G01", "3", "4").sortedWith(LineOrder::compareLabels),
    )

    @Test fun filterNeedsOneLineMatchingEverything() {
        val stop = Stop("A", "A", "a", 45.0, 13.0, NetworkFile.read("L\tT8\tU\tBus\tx\nL\tG01\tE\tBus\ty\nS\tA\tT8\tG01").byStop["A"]!!)
        assertTrue(StopFilter().matches(stop))
        assertTrue(StopFilter(operator = Operator.Trieste, urban = true).matches(stop))
        assertFalse(StopFilter(operator = Operator.Trieste, urban = false).matches(stop)) // l'extraurbana è di Gorizia
        assertFalse(StopFilter(mode = Mode.Tram).matches(stop))
        assertTrue(StopFilter(line = "T8").matches(stop))
        assertFalse(StopFilter(line = "X8").matches(stop)) // stesso numero, altra città
    }

    private val bundled by lazy {
        val network = NetworkFile.read(File("src/main/assets/network.txt").readText())
        network to File("src/main/assets/stops.txt").inputStream().use { StopsParser.parse(it) }
            .map { it.copy(lines = network.byStop[it.id].orEmpty()) }
    }

    @Test fun bundledData() {
        val (network, stops) = bundled
        assertTrue(stops.all { it.lines.isNotEmpty() })
        assertEquals(listOf("4", "5", "8", "17", "20", "24", "30", "40", "64"), stops.first { it.code == "01001" }.lineLabels)
        assertTrue(network.lines.all { it.operator != null })
        // Tutte e sole le fermate della tramvia di Opicina.
        val tram = stops.filter { it.mode == Mode.Tram }
        assertEquals(24, tram.size)
        assertEquals(stops.filter { it.name.endsWith("- tramvia") }, tram)
        assertTrue(tram.all { it.code.startsWith("TR") && it.lineLabels == listOf("2") })
        assertEquals(2, stops.count { it.mode == Mode.Boat })
    }

    @Test fun mapGroupsStopsOnlyFromFarAway() {
        val stops = bundled.second
        for (zoom in 7..19) {
            val clusters = clusterStops(stops, zoom)
            assertEquals(stops.size, clusters.sumOf { it.stops.size })
            if (zoom >= 16) assertEquals(stops.size, clusters.size) else assertTrue(clusters.size < stops.size)
        }
        assertTrue(clusterStops(stops, 8).size < 100)
        assertEquals(24, clusterStops(stops.filter { it.mode == Mode.Tram }, 8).size)
    }

    @Test
    fun `linee divise per gestore in ordine alfabetico, sconosciuti in fondo`() {
        fun line(id: String) = Line(id, "", true, Mode.Bus)
        val groups = listOf("Z9", "T2", "X1", "G1", "T10", "P1").map(::line).byOperator()
        assertEquals(listOf(Operator.Gorizia, Operator.Udine, Operator.Pordenone, Operator.Trieste, null), groups.keys.toList())
        assertEquals(listOf("T2", "T10"), groups[Operator.Trieste]!!.map { it.id })
    }
}
