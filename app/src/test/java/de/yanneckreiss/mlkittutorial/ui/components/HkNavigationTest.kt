package de.yanneckreiss.mlkittutorial.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import de.yanneckreiss.mlkittutorial.ui.theme.AmberDaylight
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Nav bar order and colours must match design-system.html › App bar & nav bar. */
class HkNavigationTest {

    private val c = AmberDaylight

    private fun contrast(a: Color, b: Color): Double {
        val la = a.luminance().toDouble()
        val lb = b.luminance().toDouble()
        return (maxOf(la, lb) + 0.05) / (minOf(la, lb) + 0.05)
    }

    @Test
    fun tabsAreInDesignOrder() {
        assertEquals(listOf("Home", "Reports", "Household", "Settings"), HkTab.entries.map { it.label })
    }

    @Test
    fun activeTabIsAmberTextOthersText2() {
        assertEquals(c.primaryText, hkNavItemColor(c, selected = true))
        assertEquals(c.text2, hkNavItemColor(c, selected = false))
    }

    @Test
    fun tabLabelsAreReadableOnTheBar() {
        listOf(true, false).forEach { selected ->
            assertTrue("selected=$selected", contrast(hkNavItemColor(c, selected), c.surface) >= 4.5)
        }
    }
}
