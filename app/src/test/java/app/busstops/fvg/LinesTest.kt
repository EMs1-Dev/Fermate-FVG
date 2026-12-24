package app.busstops.fvg

import app.busstops.fvg.data.LineOrder
import app.busstops.fvg.data.LinesBuilder
import app.busstops.fvg.data.LinesFile
import app.busstops.fvg.data.StopsParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class LinesTest {
    private val routes = "route_id,agency_id,route_short_name,route_long_name\nR1,X,17/,Linea\nR2,X,4,\"A, B\"\nR3,X,G01,C\nR4,X,,NAVETTE\n"
    private val trips = "route_id,service_id,trip_id,trip_headsign\nR1,s,t1,\"Via X, 1\"\nR2,s,t2,Y\nR3,s,t3,Z\nR4,s,t4,Z\nR2,s,t5,Y\n"
    private val times = "trip_id,arrival_time,departure_time,stop_id,stop_sequence\n" +
        "t1,1,1,A,1\nt1,1,1,B,2\nt2,1,1,A,1\nt3,1,1,A,1\nt4,1,1,B,1\nt5,1,1,A,1\nsconosciuta,1,1,B,1\nt1,1,1,C,3\n"
    private val expected = mapOf("A" to listOf("4", "17/", "G01"), "B" to listOf("17/", "NAVETTE"), "C" to listOf("17/"))

    @Test fun linesOfEachStopInAnyFileOrder() {
        val a = LinesBuilder().apply {
            readRoutes(routes.byteInputStream()); readTrips(trips.byteInputStream()); readStopTimes(times.byteInputStream())
        }
        val b = LinesBuilder().apply {
            readStopTimes(times.byteInputStream()); readTrips(trips.byteInputStream()); readRoutes(routes.byteInputStream())
        }
        assertEquals(expected, a.build())
        assertEquals(expected, b.build())
        assertEquals(expected, LinesFile.read(LinesFile.write(expected)))
    }

    @Test fun missingFileGivesNoLines() =
        assertTrue(LinesBuilder().apply { readStopTimes(times.byteInputStream()) }.build().isEmpty())

    @Test fun increasingOrder() = assertEquals(
        listOf("1", "3", "3PO", "4", "4/", "4BA", "8", "17", "100", "A", "G01", "G22", "P11"),
        listOf("P11", "G22", "100", "4BA", "8", "17", "3PO", "4/", "A", "1", "G01", "3", "4").sortedWith(LineOrder),
    )

    @Test fun bundledLinesCoverBundledStops() {
        val lines = LinesFile.read(File("src/main/assets/lines.txt").readText())
        val stops = File("src/main/assets/stops.txt").inputStream().use { StopsParser.parse(it) }
        assertTrue(stops.all { lines[it.id].orEmpty().isNotEmpty() })
        assertEquals(listOf("4", "5", "8", "17", "20", "24", "30", "40", "64"), lines["01001"])
        lines.values.forEach { assertEquals(it.sortedWith(LineOrder), it) }
    }
}
