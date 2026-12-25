package app.busstops.fvg

import androidx.compose.ui.unit.dp
import app.busstops.fvg.ui.Tab
import app.busstops.fvg.ui.useTwoPanes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LayoutTest {
    @Test fun twoPanesOnlyOnLargeScreens() {
        assertTrue(useTwoPanes(1280.dp, 800.dp)) // tablet orizzontale
        assertTrue(useTwoPanes(841.dp, 673.dp)) // pieghevole aperto, orizzontale
        assertFalse(useTwoPanes(800.dp, 1280.dp)) // tablet verticale
        assertFalse(useTwoPanes(915.dp, 412.dp)) // telefono orizzontale
        assertFalse(useTwoPanes(412.dp, 915.dp)) // telefono verticale
    }

    @Test fun toolbarStartsWithChosenTab() {
        assertEquals(listOf(Tab.Favorites, Tab.Nearby, Tab.Search, Tab.Map, Tab.Settings), Tab.ordered(Tab.Favorites))
        assertEquals(listOf(Tab.Nearby, Tab.Favorites, Tab.Search, Tab.Map, Tab.Settings), Tab.ordered(Tab.Nearby))
    }
}
