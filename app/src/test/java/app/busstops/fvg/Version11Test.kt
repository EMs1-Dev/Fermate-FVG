package app.busstops.fvg

import app.busstops.fvg.data.StopLink
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Version11Test {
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

    @Test fun whatsNewOnlyAfterAnUpdate() {
        assertFalse(WhatsNew.shouldShow(seen = 0, current = 2, usedBefore = false)) // prima installazione
        assertTrue(WhatsNew.shouldShow(seen = 0, current = 2, usedBefore = true)) // arrivo dalla 1.0
        assertFalse(WhatsNew.shouldShow(seen = 2, current = 2, usedBefore = true)) // già viste
        assertTrue(WhatsNew.shouldShow(seen = 2, current = 3, usedBefore = true)) // versione successiva
    }

    @Test fun whatsNewMatchesVersion() = assertEquals(BuildConfig.VERSION_NAME, WhatsNew.version)
}
