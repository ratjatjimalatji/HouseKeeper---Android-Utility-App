package de.yanneckreiss.mlkittutorial.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import de.yanneckreiss.mlkittutorial.ui.theme.AmberDaylight
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Badge, tag and avatar colours, contrast, and the initials/tone helpers. */
class HkBadgesTest {

    private val c = AmberDaylight

    private fun contrast(a: Color, b: Color): Double {
        val la = a.luminance().toDouble()
        val lb = b.luminance().toDouble()
        return (maxOf(la, lb) + 0.05) / (minOf(la, lb) + 0.05)
    }

    @Test
    fun badgeTonesMatchDesign() {
        assertEquals(HkToneColors(c.successSoft, c.success), hkBadgeColors(c, HkBadgeTone.Success))
        assertEquals(HkToneColors(c.dangerSoft, c.danger), hkBadgeColors(c, HkBadgeTone.Danger))
        assertEquals(HkToneColors(c.surface2, c.text2), hkBadgeColors(c, HkBadgeTone.Neutral))
    }

    @Test
    fun everyBadgeAvatarAndTagIsAA() {
        HkBadgeTone.entries.forEach { tone ->
            val t = hkBadgeColors(c, tone)
            assertTrue("badge $tone", contrast(t.content, t.container) >= 4.5)
        }
        HkAvatarTone.entries.forEach { tone ->
            val t = hkAvatarColors(c, tone)
            assertTrue("avatar $tone ${contrast(t.content, t.container)}", contrast(t.content, t.container) >= 4.5)
        }
        HkTagStyle.entries.forEach { style ->
            val t = hkTagColors(c, style)
            val bg = if (t.container == Color.Transparent) c.surface else t.container
            assertTrue("tag $style", contrast(t.content, bg) >= 4.5)
        }
    }

    @Test
    fun waterAndGasAvatarsUseInkShades() {
        assertEquals(c.waterInk, hkAvatarColors(c, HkAvatarTone.Water).content)
        assertEquals(c.gasInk, hkAvatarColors(c, HkAvatarTone.Gas).content)
    }

    @Test
    fun initials() {
        assertEquals("NM", initialsOf("Naledi Mokoena"))
        assertEquals("G", initialsOf("Gogo"))
        assertEquals("LM", initialsOf("  Lerato   M  "))
        assertEquals("L", initialsOf("Lerato (you)"))
        assertEquals("", initialsOf(""))
    }

    @Test
    fun avatarToneIsStablePerMember() {
        assertEquals(avatarToneFor("member-42"), avatarToneFor("member-42"))
        // Works for any hash, including negative ones.
        listOf("a", "zz", "Naledi", "\u0000", "member-${Int.MIN_VALUE}").forEach { avatarToneFor(it) }
    }
}
