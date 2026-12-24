package app.busstops.fvg

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class WhatsNewTest {
    @Test fun bannerAtLaunch() {
        assertEquals(Intro.Welcome, WhatsNew.intro(seen = 0, current = 3, freshInstall = true))
        assertEquals(Intro.WhatsNew, WhatsNew.intro(seen = 0, current = 3, freshInstall = false)) // arrivo dalla 1.0
        assertEquals(Intro.WhatsNew, WhatsNew.intro(seen = 2, current = 3, freshInstall = false)) // arrivo dalla 1.1
        assertEquals(Intro.None, WhatsNew.intro(seen = 3, current = 3, freshInstall = false)) // già visto
    }

    @Test fun textsMatchVersion() {
        assertEquals(BuildConfig.VERSION_NAME, WhatsNew.version)
        val changelog = File("../CHANGELOG.md").readLines()
        assertTrue(changelog.any { it.startsWith("## ${BuildConfig.VERSION_NAME} ") })
    }
}
