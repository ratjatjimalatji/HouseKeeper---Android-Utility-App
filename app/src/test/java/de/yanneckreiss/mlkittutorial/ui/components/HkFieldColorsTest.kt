package de.yanneckreiss.mlkittutorial.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import de.yanneckreiss.mlkittutorial.ui.theme.AmberDaylight
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** HkTextField state colours must match design/hk.css `.input` / `.field-*` rules. */
class HkFieldColorsTest {

    private val c = AmberDaylight

    private fun resolve(status: HkFieldStatus = HkFieldStatus.None, focused: Boolean = false, enabled: Boolean = true) =
        hkFieldColors(c, status, focused, enabled)

    private fun contrast(a: Color, b: Color): Double {
        val la = a.luminance().toDouble()
        val lb = b.luminance().toDouble()
        return (maxOf(la, lb) + 0.05) / (minOf(la, lb) + 0.05)
    }

    @Test
    fun defaultAndFocusedBorders() {
        assertEquals(HkFieldColors(c.surface, c.lineStrong, 1.dp, c.text, c.text2), resolve())
        val focused = resolve(focused = true)
        assertEquals(c.focus, focused.border)
        assertEquals(2.dp, focused.borderWidth)
    }

    @Test
    fun errorAndWarningOverrideFocus() {
        listOf(false, true).forEach { focused ->
            assertEquals(c.danger, resolve(HkFieldStatus.Error, focused).border)
            assertEquals(c.elec, resolve(HkFieldStatus.Warning, focused).border)
            assertEquals(2.dp, resolve(HkFieldStatus.Error, focused).borderWidth)
        }
        assertEquals(c.danger, resolve(HkFieldStatus.Error).message)
        // Warning text uses the darker warning colour, not electricity amber (3.99:1 on white).
        assertEquals(c.warning, resolve(HkFieldStatus.Warning).message)
    }

    @Test
    fun successOnlyChangesTheMessage() {
        val success = resolve(HkFieldStatus.Success)
        assertEquals(c.lineStrong, success.border)
        assertEquals(c.success, success.message)
    }

    @Test
    fun disabledIgnoresStatusAndFocus() {
        val expected = HkFieldColors(c.surface2, c.line, 1.dp, c.text3, c.text2)
        assertEquals(expected, resolve(enabled = false))
        assertEquals(expected, resolve(HkFieldStatus.Error, focused = true, enabled = false))
    }

    @Test
    fun messagesAndValuesMeetAAOnPageAndField() {
        HkFieldStatus.entries.forEach { status ->
            val colors = resolve(status)
            listOf(c.bg, c.surface).forEach { bg ->
                assertTrue("$status message on $bg", contrast(colors.message, bg) >= 4.5)
            }
            assertTrue("$status value", contrast(colors.text, colors.container) >= 4.5)
        }
    }

    @Test
    fun fieldBorderIsVisibleAgainstThePage() {
        // Non-text UI boundary: 3:1 is the WCAG target for the focused/error/warning borders.
        listOf(resolve(focused = true), resolve(HkFieldStatus.Error), resolve(HkFieldStatus.Warning)).forEach {
            assertTrue("border ${it.border}", contrast(it.border, c.surface) >= 3.0)
        }
    }
}
