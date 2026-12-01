package de.yanneckreiss.mlkittutorial.reports

import de.yanneckreiss.mlkittutorial.entry.data.local.Entry
import de.yanneckreiss.mlkittutorial.reports.domain.util.DailyUsageCalculator
import de.yanneckreiss.mlkittutorial.reports.domain.util.DayKind
import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DailyUsageCalculatorTest {

    private var id = 1
    private fun r(date: String, meter: Double) =
        Entry(id = id++, date = date, meterReading = meter, description = "[Electricity] [Actual]")

    private val pastMonthToday = LocalDate(2026, 12, 1)

    @Test
    fun spreadsUsageEvenlyBetweenReadings() {
        // 30 kWh over 3 days = 10/day on Nov 2, 3, 4.
        val u = DailyUsageCalculator.calculate(listOf(r("2026-11-01", 100.0), r("2026-11-04", 130.0)), 2026, 11, pastMonthToday)
        assertEquals(30, u.days.size)
        assertNull(u.days[0].value) // Nov 1 itself isn't covered
        (1..3).forEach { assertEquals(10.0, u.days[it].value!!, 1e-9) }
        assertEquals(DayKind.NoData, u.days[4].kind)
        assertEquals(10.0, u.averagePerDay!!, 1e-9)
        assertEquals(3, u.measuredDays)
    }

    @Test
    fun daysWithoutReadingsHaveNoInventedValue() {
        val u = DailyUsageCalculator.calculate(listOf(r("2026-11-10", 100.0)), 2026, 11, pastMonthToday)
        assertFalse(u.hasEnoughData)
        assertTrue(u.days.all { it.value == null && it.kind == DayKind.NoData })
        assertNull(u.averagePerDay)
    }

    @Test
    fun prepaidCountdownTreatsATopUpAsAGapNotUsage() {
        // Units left fall 5/day, then a top-up (+200), then fall again.
        val readings = listOf(
            r("2026-11-01", 100.0), r("2026-11-03", 90.0), r("2026-11-05", 80.0),
            r("2026-11-06", 280.0), r("2026-11-08", 270.0),
        )
        val u = DailyUsageCalculator.calculate(readings, 2026, 11, pastMonthToday)
        assertEquals(5.0, u.days[1].value!!, 1e-9) // Nov 2
        assertNull(u.days[5].value) // Nov 6: the top-up interval
        assertEquals(5.0, u.days[7].value!!, 1e-9) // Nov 8
    }

    @Test
    fun lastReadingOfADayWins() {
        val readings = listOf(r("2026-11-01", 100.0), r("2026-11-02", 105.0), r("2026-11-02", 112.0))
        val u = DailyUsageCalculator.calculate(readings, 2026, 11, pastMonthToday)
        assertEquals(12.0, u.days[1].value!!, 1e-9)
    }

    @Test
    fun spikeIntervalsAreAnomalies() {
        val readings = listOf(
            r("2026-11-01", 0.0), r("2026-11-02", 10.0), r("2026-11-03", 20.0), r("2026-11-04", 30.0),
            r("2026-11-05", 40.0), r("2026-11-06", 50.0), r("2026-11-07", 90.0), r("2026-11-08", 100.0),
        )
        val u = DailyUsageCalculator.calculate(readings, 2026, 11, pastMonthToday)
        assertEquals(DayKind.Anomaly, u.days[6].kind) // Nov 7: 40 in a day
        assertEquals(DayKind.Normal, u.days[5].kind)
    }

    @Test
    fun futureDaysThisMonthAreProjectedFromTheMeasuredAverage() {
        val today = LocalDate(2026, 11, 4)
        val u = DailyUsageCalculator.calculate(listOf(r("2026-11-01", 100.0), r("2026-11-04", 130.0)), 2026, 11, today)
        assertEquals(DayKind.Projected, u.days[4].kind) // Nov 5
        assertEquals(10.0, u.days[29].value!!, 1e-9)
        assertEquals(3, u.measuredDays) // projections don't count as measured
    }

    @Test
    fun noProjectionWithoutMeasuredDays() {
        val u = DailyUsageCalculator.calculate(emptyList(), 2026, 11, LocalDate(2026, 11, 4))
        assertTrue(u.days.none { it.kind == DayKind.Projected })
    }
}
