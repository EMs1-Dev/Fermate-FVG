package app.busstops.fvg

import app.busstops.fvg.data.Mode
import app.busstops.fvg.data.WidgetStop
import app.busstops.fvg.widget.WidgetGrid
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetTest {
    private fun grid(width: Int, height: Int, count: Int, iconsOnly: Boolean = false, fontScale: Float = 1f) =
        WidgetGrid.of(width.toFloat(), height.toFloat(), count, iconsOnly, fontScale)

    @Test fun nameAppearsWhenThereIsRoom() {
        assertEquals(WidgetGrid(1, 1, names = false), grid(70, 90, 1))
        assertEquals(WidgetGrid(1, 1, names = true), grid(150, 90, 1))
        // Con il testo ingrandito nello stesso spazio il nome non si leggerebbe.
        assertFalse(grid(150, 90, 1, fontScale = 2f).names)
    }

    @Test fun namesUseMoreColumnsOnlyWhenNeeded() {
        assertEquals(WidgetGrid(1, 3, names = true), grid(320, 200, 3))
        assertEquals(WidgetGrid(2, 3, names = true), grid(320, 150, 5))
        assertEquals("se non ci stanno si vedono le prime", 6, grid(320, 150, 9).size)
    }

    @Test fun iconsWidgetNeverShowsNames() {
        assertFalse(grid(400, 400, 1, iconsOnly = true).names)
    }

    @Test fun widerIconsWidgetShowsMore() {
        val sizes = listOf(70, 140, 210, 280, 350).map { grid(it, 90, 20, iconsOnly = true).size }
        assertEquals(sizes.sorted().distinct(), sizes)
    }

    @Test fun iconsFillTheWidget() {
        assertEquals(WidgetGrid(3, 1, names = false), grid(300, 90, 3, iconsOnly = true))
        assertEquals(WidgetGrid(2, 2, names = false), grid(200, 200, 4, iconsOnly = true))
        assertEquals(WidgetGrid(1, 3, names = false), grid(70, 300, 3, iconsOnly = true))
    }

    @Test fun everyStopFitsUpToTheLimit() {
        for (icons in listOf(true, false)) for (w in 40..420 step 20) for (h in 40..420 step 20) {
            val max = grid(w, h, 100, icons).size
            for (count in 1..max) assertTrue("$w x $h, $count", grid(w, h, count, icons).size >= count)
        }
    }

    @Test fun savedStopSurvives() {
        val stop = WidgetStop("01001", "via Filzi 3 (Sant'Antonio, Ponte Rosso)", Mode.Tram)
        assertEquals(stop, WidgetStop.decode(stop.encode()))
        assertEquals("a b", WidgetStop.decode(WidgetStop("1", "a\tb", Mode.Bus).encode())?.name)
        assertEquals(null, WidgetStop.decode(""))
    }
}
