package de.yanneckreiss.mlkittutorial.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import de.yanneckreiss.mlkittutorial.ui.theme.AmberDaylight
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Icon button and Scan FAB states must match hk.css `.icon-btn` / `.fab-scan`. */
class HkIconButtonsTest {

    private val c = AmberDaylight

    private fun contrast(a: Color, b: Color): Double {
        val la = a.luminance().toDouble()
        val lb = b.luminance().toDouble()
        return (maxOf(la, lb) + 0.05) / (minOf(la, lb) + 0.05)
    }

    @Test
    fun iconButtonStates() {
        assertEquals(HkIconButtonColors(c.surface, c.line, c.text2), hkIconButtonColors(c, bare = false, enabled = true, pressed = false))
        assertEquals(c.surface2, hkIconButtonColors(c, bare = false, enabled = true, pressed = true).container)
        assertEquals(c.text3, hkIconButtonColors(c, bare = false, enabled = false, pressed = false).content)
        // Pressing a disabled button does nothing.
        assertEquals(c.surface, hkIconButtonColors(c, bare = false, enabled = false, pressed = true).container)
    }

    @Test
    fun bareIconButtonHasNoFillOrBorderUntilPressed() {
        val bare = hkIconButtonColors(c, bare = true, enabled = true, pressed = false)
        assertEquals(Color.Transparent, bare.container)
        assertNull(bare.border)
        assertEquals(c.surface2, hkIconButtonColors(c, bare = true, enabled = true, pressed = true).container)
    }

    @Test
    fun iconsMeetNonTextContrast() {
        listOf(c.surface, c.bg, c.surface2).forEach { bg ->
            assertTrue(contrast(c.text2, bg) >= 3.0)
        }
        val fab = hkScanFabColors(c, enabled = true, pressed = false)
        assertTrue(contrast(fab.content, fab.container) >= 4.5)
        val pressed = hkScanFabColors(c, enabled = true, pressed = true)
        assertTrue(contrast(pressed.content, pressed.container) >= 4.5)
    }

    @Test
    fun scanFabStates() {
        assertEquals(HkScanFabColors(c.primary, c.onPrimary, 4.dp), hkScanFabColors(c, enabled = true, pressed = false))
        assertEquals(c.primaryPressed, hkScanFabColors(c, enabled = true, pressed = true).container)
        assertEquals(HkScanFabColors(c.surface2, c.text3, 0.dp), hkScanFabColors(c, enabled = false, pressed = true))
    }
}
