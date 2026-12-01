package de.yanneckreiss.mlkittutorial.ui.components

import androidx.compose.material3.SnackbarDuration
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import de.yanneckreiss.mlkittutorial.ui.theme.AmberDaylight
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Snackbar, banner and alert colours and timing must match design/hk.css and stay legible. */
class HkFeedbackTest {

    private val c = AmberDaylight

    private fun contrast(a: Color, b: Color): Double {
        val la = a.luminance().toDouble()
        val lb = b.luminance().toDouble()
        return (maxOf(la, lb) + 0.05) / (minOf(la, lb) + 0.05)
    }

    @Test
    fun snackbarTimingFollowsDesign() {
        assertEquals(6_000L, hkSnackbarDurationMs(hasAction = true))
        assertEquals(4_000L, hkSnackbarDurationMs(hasAction = false))
        // The host times it, so M3 must never auto-dismiss.
        assertEquals(SnackbarDuration.Indefinite, HkSnackbarVisuals("Reading saved", "UNDO").duration)
    }

    @Test
    fun snackbarTextActionAndIconsAreLegibleOnInverse() {
        assertTrue(contrast(c.onInverse, c.inverse) >= 4.5)
        assertTrue("action", contrast(c.inversePrimary, c.inverse) >= 4.5)
        HkSnackbarTone.entries.forEach { tone ->
            assertTrue("icon $tone", contrast(hkSnackbarIconColor(c, tone), c.inverse) >= 3.0)
        }
    }

    @Test
    fun bannerTonesMatchDesign() {
        assertEquals(HkToneColors(c.inverse, c.onInverse), hkBannerColors(c, HkBannerTone.Offline))
        assertEquals(HkToneColors(c.infoSoft, c.info), hkBannerColors(c, HkBannerTone.Info))
        assertEquals(HkToneColors(c.dangerSoft, c.danger), hkBannerColors(c, HkBannerTone.Danger))
    }

    @Test
    fun everyBannerIsAA() {
        HkBannerTone.entries.forEach { tone ->
            val t = hkBannerColors(c, tone)
            assertTrue("banner $tone", contrast(t.content, t.container) >= 4.5)
        }
    }

    @Test
    fun alertLabelUsesWarningBecauseElecTextFails() {
        assertTrue(contrast(c.elec, c.elecSoft) < 4.5)
        assertTrue(contrast(c.warning, c.elecSoft) >= 4.5)
        assertTrue(contrast(c.text2, c.elecSoft) >= 4.5)
    }
}
