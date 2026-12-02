package de.yanneckreiss.mlkittutorial.home

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import de.yanneckreiss.mlkittutorial.entry.data.local.Entry
import de.yanneckreiss.mlkittutorial.reports.domain.util.RunOutOutlook
import de.yanneckreiss.mlkittutorial.reports.domain.util.RunOutUrgency
import de.yanneckreiss.mlkittutorial.ui.theme.AmberDaylight
import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Electricity run-out hero (progress 1.2): copy, colours and where it shows on Home. */
class RunOutCardTest {

    private val c = AmberDaylight
    private val today = LocalDate(2026, 11, 30)
    private val now = 1_764_670_000_000L

    private fun contrast(a: Color, b: Color): Double {
        val la = a.luminance().toDouble()
        val lb = b.luminance().toDouble()
        return (maxOf(la, lb) + 0.05) / (minOf(la, lb) + 0.05)
    }

    private fun est(left: Double, urgency: RunOutUrgency, lastOn: LocalDate = today) = RunOutOutlook.Estimate(
        unitsLeft = left, perDay = 12.5, daysLeft = left / 12.5,
        emptyOn = LocalDate(2026, 12, 3), lastReadingOn = lastOn, urgency = urgency,
    )

    @Test
    fun captionsMatchThePrototype() {
        assertEquals("Thu 3 Dec", weekdayDate(LocalDate(2026, 12, 3)))
        assertEquals(
            "36.2 kWh at 12.5 kWh/day · empty around ${weekdayDate(LocalDate(2026, 12, 3))}",
            runOutCaption(est(36.2, RunOutUrgency.Critical), "kWh"),
        )
        assertEquals(
            "62.5 kWh at 12.5 kWh/day · lasts until about ${weekdayDate(LocalDate(2026, 12, 3))}",
            runOutCaption(est(62.5, RunOutUrgency.Warning), "kWh"),
        )
        assertTrue(runOutCaption(est(0.0, RunOutUrgency.Critical), "kWh").startsWith("Probably ran out around"))
    }

    @Test
    fun staleNoteOnlyForOldReadings() {
        assertNull(runOutStaleNote(est(50.0, RunOutUrgency.Warning, today), today))
        assertNull(runOutStaleNote(est(50.0, RunOutUrgency.Warning, LocalDate(2026, 11, 29)), today))
        assertEquals(
            "Estimated from your 28 Oct reading · scan to update",
            runOutStaleNote(est(50.0, RunOutUrgency.Warning, LocalDate(2026, 10, 28)), today),
        )
    }

    @Test
    fun coloursFollowUrgencyAndAreLegible() {
        assertEquals(c.danger, runOutDisplayColor(c, RunOutUrgency.Critical))
        assertEquals(c.elec, runOutDisplayColor(c, RunOutUrgency.Warning))
        assertEquals(c.success, runOutDisplayColor(c, RunOutUrgency.Ok))
        assertEquals(c.gas, runOutGaugeColor(c, RunOutUrgency.Critical))
        // 52 sp display text is large text: 3:1 on the card surface.
        RunOutUrgency.values().forEach { u ->
            assertTrue("$u number", contrast(runOutDisplayColor(c, u), c.surface) >= 3.0)
            assertTrue("$u gauge", contrast(runOutGaugeColor(c, u), c.surface2) >= 3.0)
        }
    }

    @Test
    fun heroReplacesTheElectricityRowForPrepaidMeters() {
        var id = 1
        fun e(date: String, v: Double) = Entry(id = id++, date = date, meterReading = v, description = "[Electricity]")
        val prepaid = listOf(e("2026-11-22", 136.2), e("2026-11-26", 86.2), e("2026-11-30", 36.2))
        val s = buildHomeState(prepaid, emptyList(), today, now)
        assertTrue(s.electricityRunOut is RunOutOutlook.Estimate)
        assertEquals(today, s.today)

        val one = buildHomeState(listOf(e("2026-11-30", 50.0)), emptyList(), today, now)
        assertEquals(RunOutOutlook.NeedsReadings(1), one.electricityRunOut)

        val countingUp = listOf(e("2026-11-22", 100.0), e("2026-11-26", 150.0), e("2026-11-30", 200.0))
        assertNull(buildHomeState(countingUp, emptyList(), today, now).electricityRunOut)

        assertNull(buildHomeState(emptyList(), emptyList(), today, now).electricityRunOut)
    }
}
