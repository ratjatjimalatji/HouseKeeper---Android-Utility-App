package de.yanneckreiss.mlkittutorial.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import de.yanneckreiss.mlkittutorial.ui.theme.AmberDaylight
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** hk.css `.c-up` = danger, `.c-down` = success (usage going up is bad). */
class HkStatsTest {

    private val c = AmberDaylight

    private fun contrast(a: Color, b: Color): Double {
        val la = a.luminance().toDouble()
        val lb = b.luminance().toDouble()
        return (maxOf(la, lb) + 0.05) / (minOf(la, lb) + 0.05)
    }

    @Test
    fun deltaColours() {
        assertEquals(c.danger, hkDeltaColor(c, HkDeltaDirection.Up, upIsGood = false))
        assertEquals(c.success, hkDeltaColor(c, HkDeltaDirection.Down, upIsGood = false))
        assertEquals(c.success, hkDeltaColor(c, HkDeltaDirection.Up, upIsGood = true))
        assertEquals(c.text2, hkDeltaColor(c, HkDeltaDirection.Flat, upIsGood = false))
    }

    @Test
    fun deltaTextIsReadableOnCells() {
        HkDeltaDirection.entries.forEach { d ->
            assertTrue("$d", contrast(hkDeltaColor(c, d, false), c.surface) >= 4.5)
        }
    }
}
