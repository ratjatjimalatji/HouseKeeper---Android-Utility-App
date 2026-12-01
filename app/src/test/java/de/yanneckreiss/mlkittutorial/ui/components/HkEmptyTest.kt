package de.yanneckreiss.mlkittutorial.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import de.yanneckreiss.mlkittutorial.ui.theme.AmberDaylight
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Empty-state art must match hk.css `.empty .art` and keep its icon visible. */
class HkEmptyTest {

    private val c = AmberDaylight

    private fun contrast(a: Color, b: Color): Double {
        val la = a.luminance().toDouble()
        val lb = b.luminance().toDouble()
        return (maxOf(la, lb) + 0.05) / (minOf(la, lb) + 0.05)
    }

    @Test
    fun artColoursMatchDesign() {
        assertEquals(HkToneColors(c.surface2, c.text2), hkEmptyArtColors(c, HkEmptyArt.Neutral))
        assertEquals(HkToneColors(c.primarySoft, c.primaryText), hkEmptyArtColors(c, HkEmptyArt.Amber))
    }

    @Test
    fun artIconsMeetNonTextContrast() {
        HkEmptyArt.entries.forEach { art ->
            val t = hkEmptyArtColors(c, art)
            assertTrue("$art", contrast(t.content, t.container) >= 3.0)
        }
    }

    @Test
    fun messageIsReadableOnCard() {
        assertTrue(contrast(c.text2, c.surface) >= 4.5)
    }
}
