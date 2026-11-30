package de.yanneckreiss.mlkittutorial.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import de.yanneckreiss.mlkittutorial.ui.theme.AmberDaylight
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** HkButton state colours must match design/hk.css `.btn-*` rules and stay legible. */
class HkButtonColorsTest {

    private val c = AmberDaylight

    private fun resolve(v: HkButtonVariant, enabled: Boolean = true, pressed: Boolean = false) =
        hkButtonColors(v, c, enabled, pressed)

    private fun contrast(a: Color, b: Color): Double {
        val la = a.luminance().toDouble()
        val lb = b.luminance().toDouble()
        return (maxOf(la, lb) + 0.05) / (minOf(la, lb) + 0.05)
    }

    @Test
    fun primaryIsAmberFillWithDarkInk() {
        assertEquals(HkButtonColors(c.primary, c.onPrimary, null), resolve(HkButtonVariant.Primary))
        assertEquals(c.primaryPressed, resolve(HkButtonVariant.Primary, pressed = true).container)
    }

    @Test
    fun pressedColoursFollowDesign() {
        assertEquals(c.surface2, resolve(HkButtonVariant.Secondary, pressed = true).container)
        assertEquals(c.primarySoftPressed, resolve(HkButtonVariant.Tonal, pressed = true).container)
        assertEquals(c.primarySoft, resolve(HkButtonVariant.Ghost, pressed = true).container)
        assertEquals(c.dangerPressed, resolve(HkButtonVariant.Danger, pressed = true).container)
    }

    @Test
    fun disabledStates() {
        assertEquals(HkButtonColors(c.surface2, c.text3, null), resolve(HkButtonVariant.Primary, enabled = false))
        assertEquals(HkButtonColors(c.surface2, c.text3, null), resolve(HkButtonVariant.Danger, enabled = false))
        // Secondary keeps its white fill and border; ghost stays transparent.
        assertEquals(HkButtonColors(c.surface, c.text3, c.line), resolve(HkButtonVariant.Secondary, enabled = false))
        assertEquals(Color.Transparent, resolve(HkButtonVariant.Ghost, enabled = false).container)
        // Pressing a disabled button changes nothing.
        assertEquals(resolve(HkButtonVariant.Primary, enabled = false), resolve(HkButtonVariant.Primary, enabled = false, pressed = true))
    }

    @Test
    fun onlySecondaryHasABorder() {
        assertEquals(c.line, resolve(HkButtonVariant.Secondary).border)
        listOf(HkButtonVariant.Primary, HkButtonVariant.Tonal, HkButtonVariant.Ghost, HkButtonVariant.Danger)
            .forEach { assertNull(it.name, resolve(it).border) }
    }

    @Test
    fun enabledLabelsMeetAA() {
        HkButtonVariant.entries.forEach { v ->
            listOf(false, true).forEach { pressed ->
                val colors = resolve(v, pressed = pressed)
                // Ghost sits on the page background when not pressed.
                val bg = if (colors.container == Color.Transparent) c.bg else colors.container
                val ratio = contrast(colors.content, bg)
                assertTrue("$v pressed=$pressed contrast $ratio", ratio >= 4.5)
            }
        }
    }
}
