package app.busstops.fvg

import app.busstops.fvg.data.StopsParser
import app.busstops.fvg.data.haversine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class StopsParserTest {
    @Test fun quotedNameWithComma() {
        val f = StopsParser.splitCsv("01001,01001,\"via Filzi 3 (Sant'Antonio, Ponte Rosso)\",45.652225,13.773494")
        assertEquals(listOf("01001", "01001", "via Filzi 3 (Sant'Antonio, Ponte Rosso)", "45.652225", "13.773494"), f)
    }

    @Test fun bundledFileParses() {
        val stops = File("src/main/assets/stops.txt").inputStream().use { StopsParser.parse(it) }
        assertTrue(stops.size > 7000)
        val s = stops.first { it.code == "01001" }
        assertEquals("via Filzi 3 (Sant'Antonio, Ponte Rosso)", s.name)
        assertTrue(stops.none { it.name.contains('"') })
    }

    @Test fun distance() {
        val d = haversine(45.652225, 13.773494, 45.652559, 13.772342)
        assertTrue(d in 90.0..110.0)
    }
}
