package de.yanneckreiss.mlkittutorial.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import de.yanneckreiss.mlkittutorial.ui.theme.AmberDaylight
import de.yanneckreiss.mlkittutorial.ui.theme.HkElevation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Chip, segment, switch and radio colours must match design/hk.css and stay legible. */
class HkSelectionColorsTest {

    private val c = AmberDaylight

    private fun contrast(a: Color, b: Color): Double {
        val la = a.luminance().toDouble()
        val lb = b.luminance().toDouble()
        return (maxOf(la, lb) + 0.05) / (minOf(la, lb) + 0.05)
    }

    @Test
    fun chipStates() {
        assertEquals(HkChipColors(c.surface, c.line, c.text), hkChipColors(c, selected = false, enabled = true))
        assertEquals(HkChipColors(c.primarySoft, c.primary, c.primaryText), hkChipColors(c, selected = true, enabled = true))
        assertEquals(HkChipColors(c.surface2, Color.Transparent, c.text3), hkChipColors(c, selected = true, enabled = false))
    }

    @Test
    fun segmentStates() {
        assertEquals(HkSegmentColors(c.surface, c.text, HkElevation.low), hkSegmentColors(c, selected = true, enabled = true))
        assertEquals(HkSegmentColors(Color.Transparent, c.text2, 0.dp), hkSegmentColors(c, selected = false, enabled = true))
        assertEquals(c.text3, hkSegmentColors(c, selected = true, enabled = false).content)
    }

    @Test
    fun switchAndRadioStates() {
        assertEquals(c.primary, hkSwitchColors(c, checked = true, enabled = true).track)
        assertEquals(c.lineStrong, hkSwitchColors(c, checked = false, enabled = true).track)
        assertEquals(0.4f, hkSwitchColors(c, checked = true, enabled = false).alpha)
        assertEquals(c.primaryText, hkRadioColors(c, selected = true, enabled = true).dot)
        assertNull(hkRadioColors(c, selected = false, enabled = true).dot)
        assertEquals(c.lineStrong, hkRadioColors(c, selected = false, enabled = true).ring)
    }

    @Test
    fun enabledLabelsMeetAA() {
        listOf(true, false).forEach { selected ->
            val chip = hkChipColors(c, selected, enabled = true)
            assertTrue("chip selected=$selected", contrast(chip.content, chip.container) >= 4.5)
            // Unselected segments sit on the surface2 track.
            val seg = hkSegmentColors(c, selected, enabled = true)
            val segBg = if (seg.container == Color.Transparent) c.surface2 else seg.container
            assertTrue("segment selected=$selected", contrast(seg.content, segBg) >= 4.5)
        }
    }

    @Test
    fun selectedRadioIsVisible() {
        // Non-text control state: 3:1 against the row.
        assertTrue(contrast(hkRadioColors(c, selected = true, enabled = true).ring, c.surface) >= 3.0)
    }
}
