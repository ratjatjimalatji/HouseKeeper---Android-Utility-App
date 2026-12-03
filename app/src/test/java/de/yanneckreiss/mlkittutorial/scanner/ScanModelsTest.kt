package de.yanneckreiss.mlkittutorial.scanner

import de.yanneckreiss.mlkittutorial.entry.data.local.UtilityType
import de.yanneckreiss.mlkittutorial.manual.MeterDirection
import de.yanneckreiss.mlkittutorial.manual.PreviousReading
import de.yanneckreiss.mlkittutorial.ui.camera.DigitEdits
import de.yanneckreiss.mlkittutorial.ui.components.DigitLook
import de.yanneckreiss.mlkittutorial.ui.camera.ScanConsensus
import de.yanneckreiss.mlkittutorial.ui.camera.modelPillLabel
import de.yanneckreiss.mlkittutorial.ui.camera.scanCheck
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Progress 2.4–2.6: agreed digits, the unsure digit, fixing a digit, the sense check. */
class ScanModelsTest {

    @Test
    fun normaliseDropsLeadingZerosOnly() {
        assertEquals("3745.6", ScanConsensus.normalise("03745.6"))
        assertEquals("0.5", ScanConsensus.normalise("00.5"))
        assertEquals("1285.9", ScanConsensus.normalise("1285,9"))
        assertEquals("", ScanConsensus.normalise("12.3.4"))
        assertEquals("", ScanConsensus.normalise("abc"))
    }

    @Test
    fun oneFrameIsNotEnough() {
        assertNull(ScanConsensus.result(listOf("3745.6")))
        assertNull(ScanConsensus.result(listOf("3745.6", "3785.6")))
    }

    @Test
    fun agreedReadingWithTheDisputedDigitMarkedUnsure() {
        val r = ScanConsensus.result(listOf("3785.6", "3745.6", "03745.6"))!!
        assertEquals("3745.6", r.text)
        assertEquals(2, r.unsureIndex)
    }

    @Test
    fun steadyFramesHaveNoUnsureDigit() {
        val r = ScanConsensus.result(listOf("3745.6", "3745.6"))!!
        assertNull(r.unsureIndex)
    }

    @Test
    fun onlyRecentFramesCount() {
        val old = List(5) { "1111.1" }
        val r = ScanConsensus.result(old + listOf("2222.2", "2222.2", "2222.2"))!!
        assertEquals("2222.2", r.text)
    }

    @Test
    fun fixingADigitClearsTheQuestionMark() {
        var e = DigitEdits("3745.6".toList(), unsureIndex = 2)
        assertEquals(DigitLook.Unsure, e.look(2))
        assertEquals("Not sure about one digit. Tap it to change.", e.caption)
        e = e.startEditing(2)
        assertEquals(DigitLook.Editing, e.look(2))
        e = e.set(8)
        assertEquals("3785.6", e.text)
        assertEquals(DigitLook.Edited, e.look(2))
        assertEquals(DigitLook.Normal, e.look(0))
        assertEquals("Digit checked. Tap any digit to change it.", e.caption)
        // The decimal point can't be edited.
        assertNull(e.startEditing(4).editing)
    }

    private val today = LocalDate(2026, 12, 10)
    private val zone = TimeZone.UTC
    private fun prev(v: Double, d: LocalDate = LocalDate(2026, 12, 9)) = PreviousReading(v, d, null)

    @Test
    fun senseCheckInThePrototypesShortForm() {
        val up = scanCheck(3745.6, UtilityType.ELECTRICITY, prev(3734.4), MeterDirection.Up, 12.0, today, zone)
        assertTrue(up.ok)
        assertEquals("since yesterday", up.since)
        assertEquals("+11.2 kWh · normal", up.text)

        val lower = scanCheck(3700.0, UtilityType.ELECTRICITY, prev(3734.4), MeterDirection.Up, 12.0, today, zone)
        assertFalse(lower.ok)
        assertEquals("Lower than last · check digits", lower.text)

        val prepaid = scanCheck(90.0, UtilityType.ELECTRICITY, prev(100.0), MeterDirection.Down, 10.0, today, zone)
        assertEquals("10.0 kWh used · normal", prepaid.text)
        val topUp = scanCheck(150.0, UtilityType.ELECTRICITY, prev(100.0), MeterDirection.Down, 10.0, today, zone)
        assertEquals("Higher than last · top-up?", topUp.text)

        val spike = scanCheck(1300.0, UtilityType.WATER, prev(1285.9), MeterDirection.Up, 0.5, today, zone)
        assertFalse(spike.ok)
        assertTrue(spike.text.endsWith("far above normal"))

        assertEquals("Nothing to compare yet", scanCheck(5.0, UtilityType.WATER, null, MeterDirection.Up, null, today, zone).text)
    }

    @Test
    fun modelPill() {
        assertEquals("7-SEGMENT MODEL", modelPillLabel("DIGITAL_SEGMENT_OCR"))
        assertEquals("ML KIT MODEL", modelPillLabel("DEFAULT_MLKIT"))
    }
}
