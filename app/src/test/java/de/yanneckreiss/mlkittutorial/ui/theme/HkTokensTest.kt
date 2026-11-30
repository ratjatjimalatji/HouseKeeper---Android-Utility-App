package de.yanneckreiss.mlkittutorial.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.sp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Guards the Amber Daylight tokens: exact values from design/hk.css, the Material mapping rules,
 * and WCAG contrast for every text pairing the design system uses.
 */
class HkTokensTest {

    private val c = AmberDaylight

    private fun contrast(a: Color, b: Color): Double {
        val la = a.luminance().toDouble()
        val lb = b.luminance().toDouble()
        return (maxOf(la, lb) + 0.05) / (minOf(la, lb) + 0.05)
    }

    private fun assertContrast(name: String, fg: Color, bg: Color, min: Double) {
        val ratio = contrast(fg, bg)
        assertTrue("$name contrast was ${"%.2f".format(ratio)}, needs $min", ratio >= min)
    }

    @Test
    fun brandValuesMatchDesign() {
        assertEquals(Color(0xFFFFB020), c.primary)
        assertEquals(Color(0xFF241800), c.onPrimary)
        assertEquals(Color(0xFF8F5600), c.primaryText)
        assertEquals(Color(0xFFF5F6F7), c.bg)
        assertEquals(Color(0xFF15191C), c.text)
        assertEquals(Color(0xFF1C7943), c.success)
    }

    @Test
    fun smallTextPairsMeetAA() {
        val aa = 4.5
        assertContrast("text/surface", c.text, c.surface, aa)
        assertContrast("text2/surface", c.text2, c.surface, aa)
        assertContrast("text2/bg", c.text2, c.bg, aa)
        assertContrast("text2/surface2", c.text2, c.surface2, aa)
        assertContrast("onPrimary/primary", c.onPrimary, c.primary, aa)
        assertContrast("onPrimary/primaryPressed", c.onPrimary, c.primaryPressed, aa)
        assertContrast("primaryText/surface", c.primaryText, c.surface, aa)
        assertContrast("primaryText/primarySoft", c.primaryText, c.primarySoft, aa)
        assertContrast("primaryText/bg", c.primaryText, c.bg, aa)
        assertContrast("success/successSoft", c.success, c.successSoft, aa)
        assertContrast("warning/warningSoft", c.warning, c.warningSoft, aa)
        assertContrast("danger/dangerSoft", c.danger, c.dangerSoft, aa)
        assertContrast("danger/surface", c.danger, c.surface, aa)
        assertContrast("info/infoSoft", c.info, c.infoSoft, aa)
        assertContrast("onInverse/inverse", c.onInverse, c.inverse, aa)
        assertContrast("white/danger", Color.White, c.danger, aa)
    }

    @Test
    fun utilityColoursMeetNonTextContrast() {
        // Icons, chart bars and large numbers need 3:1.
        assertContrast("elec/surface", c.elec, c.surface, 3.0)
        assertContrast("elec/elecSoft", c.elec, c.elecSoft, 3.0)
        assertContrast("water/waterSoft", c.water, c.waterSoft, 3.0)
        assertContrast("gas/gasSoft", c.gas, c.gasSoft, 3.0)
    }

    @Test
    fun amberFillIsNeverUsedAsMaterialTextColour() {
        val scheme = c.toMaterialColorScheme()
        // Material "primary" tints text/icons app-wide, so it must be the legible amber text.
        assertEquals(c.primaryText, scheme.primary)
        assertEquals(c.primary, scheme.primaryContainer)
        assertEquals(c.onPrimary, scheme.onPrimaryContainer)
        assertEquals(c.surface, scheme.surfaceTint)
        assertEquals(c.bg, scheme.background)
        assertEquals(c.danger, scheme.error)
    }

    @Test
    fun typeScaleMatchesDesign() {
        val t = AmberDaylightType
        assertEquals(RobotoMono, t.display.fontFamily)
        assertEquals(52.sp, t.display.fontSize)
        assertEquals(RobotoMono, t.label.fontFamily)
        assertEquals(11.sp, t.label.fontSize)
        assertEquals(RobotoMono, t.numberLarge.fontFamily)
        assertEquals(Roboto, t.body.fontFamily)
        assertEquals(14.sp, t.body.fontSize)
        assertEquals(t.title, t.toMaterialTypography().titleMedium)
    }
}
