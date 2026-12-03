package de.yanneckreiss.mlkittutorial.ui.components

import de.yanneckreiss.mlkittutorial.ui.theme.AmberDaylight
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Bar colours and hit-testing must match hk.css `.bars`. */
class HkBarChartTest {

    private val c = AmberDaylight

    @Test
    fun barStylesMatchDesign() {
        assertEquals(HkBarStyle(c.bar, false), hkBarStyle(c, HkBarKind.Normal, selected = false))
        assertEquals(HkBarStyle(c.gas, false), hkBarStyle(c, HkBarKind.Anomaly, selected = false))
        assertEquals(HkBarStyle(c.bar, true), hkBarStyle(c, HkBarKind.Projected, selected = false))
        // Selected wins over everything.
        assertEquals(HkBarStyle(c.text, false), hkBarStyle(c, HkBarKind.Anomaly, selected = true))
    }

    @Test
    fun ownColourIsSolidButSelectionStillWins() {
        val cylinder = androidx.compose.ui.graphics.Color(0xFF1976D2)
        assertEquals(HkBarStyle(cylinder, false), hkBarStyle(c, HkBarKind.Projected, selected = false, color = cylinder))
        assertEquals(HkBarStyle(c.text, false), hkBarStyle(c, HkBarKind.Normal, selected = true, color = cylinder))
    }

    @Test
    fun tapMapsToTheRightSlot() {
        assertEquals(0, hkBarIndexAt(0f, 300f, 30))
        assertEquals(14, hkBarIndexAt(145f, 300f, 30))
        assertEquals(29, hkBarIndexAt(300f, 300f, 30))
        assertNull(hkBarIndexAt(-1f, 300f, 30))
        assertNull(hkBarIndexAt(10f, 300f, 0))
    }

    @Test
    fun scaleLeavesHeadroomAndNeverDividesByZero() {
        assertEquals(10.8, hkBarScaleMax(listOf(HkBar(10.0), HkBar(null)), average = 5.0), 1e-9)
        assertEquals(1.0, hkBarScaleMax(listOf(HkBar(null)), average = null), 1e-9)
        assertTrue(hkBarScaleMax(listOf(HkBar(4.0)), average = 6.0) > 6.0)
    }
}
