package de.yanneckreiss.mlkittutorial.manual

import de.yanneckreiss.mlkittutorial.entry.data.local.Entry
import de.yanneckreiss.mlkittutorial.entry.data.local.UtilityType
import de.yanneckreiss.mlkittutorial.ui.components.HkFieldStatus
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Type a reading (progress 2.7): sense checks, the saved entry, When. */
class ManualEntryModelsTest {

    private val zone = TimeZone.UTC
    private val today = LocalDate(2026, 12, 2)
    private fun ms(d: Int, h: Int, m: Int = 0) = LocalDateTime(2026, 12, d, h, m).toInstant(zone).toEpochMilliseconds()
    private fun e(date: String, v: Double, ts: Long? = null, u: String = "Electricity") =
        Entry(date = date, meterReading = v, description = "[$u]", timestamp = ts?.toString() ?: "")

    private val prev = PreviousReading(3721.6, LocalDate(2026, 12, 1), ms(1, 18, 30))

    private fun check(text: String, direction: MeterDirection = MeterDirection.Up, perDay: Double? = 11.0, previous: PreviousReading? = prev) =
        senseCheck(text, UtilityType.ELECTRICITY, previous, direction, perDay, today, today, zone)

    @Test
    fun emptyShowsTheLastReadingAndCantSave() {
        val c = check("")
        assertEquals("Last: 3 721.6 kWh · Yesterday 18:30", c.message)
        assertFalse(c.canSave)
        assertEquals("Your first electricity reading. Type the number on the meter.", check("", previous = null).message)
    }

    @Test
    fun lettersAreAnError() {
        val c = check("37a")
        assertEquals(HkFieldStatus.Error, c.status)
        assertEquals("Numbers only, e.g. 3721.6", c.message)
        assertFalse(c.canSave)
    }

    @Test
    fun normalIncrease() {
        val c = check("3732.8")
        assertEquals(HkFieldStatus.Success, c.status)
        assertEquals("+11.2 kWh since yesterday. Looks normal.", c.message)
        assertEquals("Save reading", if (c.saveAnyway) "Save anyway" else "Save reading")
    }

    @Test
    fun lowerOnAMeterThatCountsUpWarnsButSaves() {
        val c = check("3700")
        assertEquals(HkFieldStatus.Warning, c.status)
        assertEquals("Lower than 3 721.6. This meter counts up, so check the digits. You can still save.", c.message)
        assertTrue(c.saveAnyway)
    }

    @Test
    fun higherOnAPrepaidMeterSuggestsATopUp() {
        val c = check("3800", MeterDirection.Down)
        assertEquals("Higher than 3 721.6. If you topped up, log a top-up instead. You can still save.", c.message)
        assertTrue(c.saveAnyway)
        assertEquals("10.6 kWh used since yesterday. Looks normal.", check("3711", MeterDirection.Down).message)
    }

    @Test
    fun farAboveNormalUsesTheRecentRate() {
        // 11 kWh/day × 1 day × 3 = 33 kWh allowed.
        assertEquals("That's 178.4 kWh since last time, far above normal. Check the digits.", check("3900").message)
        assertEquals(HkFieldStatus.Success, check("3750").status)
        // No rate yet: no "far above" check.
        assertEquals(HkFieldStatus.Success, check("3900", perDay = null).status)
    }

    @Test
    fun directionOfTheMeter() {
        assertEquals(MeterDirection.Up, meterDirection(UtilityType.WATER, emptyList()))
        assertEquals(MeterDirection.Unknown, meterDirection(UtilityType.ELECTRICITY, listOf(e("2026-12-01", 50.0))))
        val down = listOf(e("2026-11-28", 90.0), e("2026-11-30", 70.0), e("2026-12-01", 60.0))
        assertEquals(MeterDirection.Down, meterDirection(UtilityType.ELECTRICITY, down))
    }

    @Test
    fun backDatedReadingComparesWithTheOneBefore() {
        val readings = listOf(e("2026-11-28", 100.0, ms(1, 0) - 3 * 86_400_000L), e("2026-12-01", 130.0, ms(1, 18)), e("2026-12-02", 140.0, ms(2, 8)))
        assertEquals(130.0, previousReading(readings, ms(1, 20), zone)!!.value, 0.0)
        assertEquals(100.0, previousReading(readings, ms(1, 17), zone)!!.value, 0.0)
        assertNull(previousReading(readings, ms(1, 0) - 5 * 86_400_000L, zone))
        // A reading without a time counts as taken that day.
        assertEquals(55.0, previousReading(listOf(e("2026-12-01", 55.0)), ms(1, 9), zone)!!.value, 0.0)
    }

    @Test
    fun savedEntryIsTaggedAndCarriesRealChange() {
        val entry = manualEntry(UtilityType.WATER, 1250.0, ms(2, 9, 5), zone, PreviousReading(1200.0, LocalDate(2026, 11, 29), null))
        assertEquals("2026-12-02", entry.date)
        assertEquals(ms(2, 9, 5).toString(), entry.timestamp)
        assertEquals(UtilityType.WATER, entry.detectedUtilityType)
        assertEquals(50.0, entry.unitsConsumedSinceLastVisit, 0.0)
        assertEquals(3, entry.daysElapsedSinceLastReading)
        assertEquals(49, entry.weekNumber)
        assertEquals(0.0, entry.temperatureCelsius, 0.0) // no invented weather
    }

    @Test
    fun parsesLikePeopleType() {
        assertEquals(3733.4, parseReading(" 3 733,4 ")!!, 0.0)
        assertNull(parseReading("-1"))
        assertNull(parseReading("x"))
    }

    @Test
    fun whenRow() {
        val now = ms(2, 18, 42)
        assertEquals("Now · today 18:42", whenCaption(null, now, today, zone))
        assertEquals("Yesterday 07:10", whenCaption(ms(1, 7, 10), now, today, zone))
        assertEquals("Sun 29 Nov, 07:10", whenCaption(ms(1, 7, 10) - 2 * 86_400_000L, now, today, zone))
        assertNull(pickedMillis(today, 23, 0, zone, now)) // future → now
        assertEquals(ms(2, 8), pickedMillis(today, 8, 0, zone, now))
    }
}
