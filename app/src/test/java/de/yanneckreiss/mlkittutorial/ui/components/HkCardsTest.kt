package de.yanneckreiss.mlkittutorial.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import de.yanneckreiss.mlkittutorial.entry.data.local.UtilityType
import de.yanneckreiss.mlkittutorial.ui.theme.AmberDaylight
import de.yanneckreiss.mlkittutorial.ui.theme.HkElevation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Utility tile states and icon tones must match design/hk.css `.tile` / `.ic` rules. */
class HkCardsTest {

    private val c = AmberDaylight

    private fun contrast(a: Color, b: Color): Double {
        val la = a.luminance().toDouble()
        val lb = b.luminance().toDouble()
        return (maxOf(la, lb) + 0.05) / (minOf(la, lb) + 0.05)
    }

    private fun tile(state: HkTileState = HkTileState.Default, selected: Boolean = false, pressed: Boolean = false) =
        hkTileColors(c, state, selected, pressed)

    @Test
    fun defaultAndPressedTile() {
        assertEquals(HkTileColors(c.surface, c.line, 1.dp, false, c.text2, 0.dp, 1f), tile())
        assertEquals(c.surface2, tile(pressed = true).container)
    }

    @Test
    fun selectedTileHasAmberBorderAndShadow() {
        val t = tile(selected = true)
        assertEquals(c.primary, t.border)
        assertEquals(2.dp, t.borderWidth)
        assertEquals(HkElevation.low, t.elevation)
        assertEquals(c.primaryText, t.supporting)
    }

    @Test
    fun dueNotTrackedAndDisabled() {
        assertEquals(c.warning, tile(HkTileState.Due).supporting)
        assertTrue(tile(HkTileState.NotTracked).dashed)
        assertFalse(tile(HkTileState.Default).dashed)
        val disabled = tile(HkTileState.Disabled, pressed = true)
        assertEquals(0.5f, disabled.alpha)
        assertEquals(c.surface, disabled.container) // pressing a disabled tile does nothing
    }

    @Test
    fun tileSupportingTextIsReadable() {
        listOf(tile(), tile(HkTileState.Due), tile(selected = true)).forEach {
            assertTrue("${it.supporting}", contrast(it.supporting, it.container) >= 4.5)
        }
    }

    @Test
    fun utilityIconsMeetNonTextContrast() {
        HkIconTone.entries.forEach { tone ->
            val t = hkIconToneColors(c, tone)
            assertTrue("$tone icon", contrast(t.content, t.container) >= 3.0)
        }
    }

    @Test
    fun utilityMapping() {
        assertEquals(HkIconTone.Electricity, UtilityType.ELECTRICITY.iconTone())
        assertEquals(HkIconTone.Gas, UtilityType.PROPANE.iconTone())
        assertEquals("Gas", UtilityType.PROPANE.shortName())
        assertEquals("Water", UtilityType.WATER.shortName())
    }
}
