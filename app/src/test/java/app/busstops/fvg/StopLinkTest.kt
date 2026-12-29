package app.busstops.fvg

import app.busstops.fvg.data.Stop
import app.busstops.fvg.data.StopLink
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class StopLinkTest {
    @Test fun validStopLinks() {
        assertEquals("01001", StopLink.parse("https://realtime.tplfvg.it/?stopcode=01001"))
        assertEquals("30I02", StopLink.parse(" http://REALTIME.tplfvg.it?stopcode=30i02 "))
        assertEquals("01001", StopLink.parse("https://realtime.tplfvg.it/?lang=it&stopcode=01001#x"))
        assertEquals("30I02", StopLink.parse(StopLink.url("30I02")))
    }

    @Test fun invalidStopLinks() {
        listOf(
            "", "01001", "ciao mondo", "https://tplfvg.it/?stopcode=01001",
            "https://realtime.tplfvg.it/", "https://realtime.tplfvg.it/?stopcode=",
            "https://realtime.tplfvg.it/?groupcode=01001", "https://realtime.tplfvg.it/?stopcode=../x",
            "https://realtime.tplfvg.it.evil.example/?stopcode=01001", "https://realtime.tplfvg.it@evil.example/?stopcode=01001",
            "javascript://realtime.tplfvg.it/?stopcode=01001",
        ).forEach { assertNull(it, StopLink.parse(it)) }
    }

    @Test fun sharedText() {
        val oberdan = Stop("1", "01001", "piazza Oberdan", 45.65, 13.77)
        val unknown = Stop("ZZ9", "ZZ9", "Fermata", Double.NaN, Double.NaN) // aperta da un QR, non in elenco
        assertEquals(
            "piazza Oberdan - https://realtime.tplfvg.it/?stopcode=01001\nFermata ZZ9 - https://realtime.tplfvg.it/?stopcode=ZZ9",
            StopLink.shareText(listOf(oberdan, unknown)),
        )
    }
}
