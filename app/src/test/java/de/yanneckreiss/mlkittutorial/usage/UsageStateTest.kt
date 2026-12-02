package de.yanneckreiss.mlkittutorial.usage

import de.yanneckreiss.mlkittutorial.entry.data.local.Entry
import de.yanneckreiss.mlkittutorial.entry.data.local.UtilityType
import de.yanneckreiss.mlkittutorial.reports.domain.util.RunOutCalculator
import de.yanneckreiss.mlkittutorial.reports.domain.util.RunOutOutlook
import de.yanneckreiss.mlkittutorial.ui.components.HkDeltaDirection
import de.yanneckreiss.mlkittutorial.ui.components.HkStatFooter
import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Usage screens (progress 3.1 / 3.2): what goes on top, chart data, anomaly and latest readings. */
class UsageStateTest {

    private val today = LocalDate(2026, 12, 20)
    private val now = 1_766_200_000_000L
    private var id = 1
    private fun e(date: String, v: Double, desc: String = "[Electricity]") =
        Entry(id = id++, date = date, meterReading = v, description = desc)
    private fun w(date: String, v: Double) = e(date, v, "Water [L]")

    @Test
    fun underThreeReadingsAsksForMore() {
        val s = buildUsageState(listOf(w("2026-12-18", 100.0)), UtilityType.WATER, today, now)
        assertFalse(s.loading)
        assertEquals(UsageTop.NeedsReadings(RunOutOutlook.NeedsReadings(1)), s.top)
        assertFalse(s.dailyUsage!!.hasEnoughData)
        assertEquals(1, s.latest.size)
    }

    @Test
    fun prepaidElectricityGetsTheRunOutHero() {
        val r = listOf(e("2026-12-12", 200.0), e("2026-12-16", 150.0), e("2026-12-20", 100.0))
        val s = buildUsageState(r, UtilityType.ELECTRICITY, today, now)
        val top = s.top as UsageTop.RunOut
        assertEquals(12.5, top.estimate.perDay, 1e-9)
        assertEquals(3, s.latest.size)
        assertEquals(100.0, s.latest.first().value, 0.0) // newest first
    }

    @Test
    fun waterAndCountingUpMetersGetStats() {
        val r = listOf(w("2026-12-01", 1000.0), w("2026-12-05", 1400.0), w("2026-12-10", 1900.0), w("2026-12-15", 2400.0))
        val s = buildUsageState(r + e("2026-12-15", 5.0), UtilityType.WATER, today, now)
        val top = s.top as UsageTop.Stats
        assertEquals(100.0, top.recent!!.perDay, 1e-9) // last 10 days: 1000 L
        assertEquals(10, top.recent!!.days)
        assertEquals(4, top.month.readingsInMonth) // the electricity entry is ignored

        val cells = usageStatCells(top, "L", s.month!!, today)
        assertEquals("Per day", cells[0].label)
        assertEquals("100", cells[0].value)
        assertEquals(HkStatFooter.Note("10 days to 15 Dec"), cells[0].footer) // newest reading 5 days old
        assertEquals("Month-end use", cells[1].label)
        assertEquals(HkStatFooter.Note("No Nov data to compare"), cells[1].footer)
    }

    @Test
    fun monthEndChangeVsLastMonth() {
        val nov = listOf(w("2026-11-01", 0.0), w("2026-11-11", 1000.0), w("2026-11-21", 2000.0), w("2026-11-30", 2900.0))
        val dec = listOf(w("2026-12-05", 3400.0), w("2026-12-10", 3900.0), w("2026-12-20", 4900.0))
        val s = buildUsageState(nov + dec, UtilityType.WATER, today, now)
        val footer = usageStatCells(s.top as UsageTop.Stats, "L", s.month!!, today)[1].footer as HkStatFooter.Delta
        // 100 L/day in both months: 31 Dec days vs 30 Nov days is 3% more.
        assertEquals(HkStatFooter.Delta("3% vs Nov", HkDeltaDirection.Up), footer)
    }

    @Test
    fun biggestSpikeIsExplained() {
        val r = listOf(
            e("2026-12-01", 0.0, "[Electricity] up"), e("2026-12-02", 10.0), e("2026-12-03", 20.0), e("2026-12-04", 30.0),
            e("2026-12-05", 40.0), e("2026-12-06", 50.0), e("2026-12-07", 80.0), e("2026-12-08", 90.0),
        )
        val s = buildUsageState(r, UtilityType.ELECTRICITY, today, now)
        assertTrue(s.top is UsageTop.Stats) // counts up: not prepaid
        val a = s.anomaly!!
        assertEquals(LocalDate(2026, 12, 7), a.date)
        assertEquals(30.0, a.value, 1e-9)
        assertEquals(
            "Higher than usual around Mon 7 Dec: 30.0 kWh a day, ${a.percentAbove}% above your ${"%.1f".format(a.average)} average.",
            anomalyText(a, "kWh"),
        )
    }

    @Test
    fun noAnomalyWithoutSpikes() {
        val r = listOf(e("2026-12-01", 0.0), e("2026-12-05", 40.0), e("2026-12-10", 90.0), e("2026-12-15", 140.0))
        assertNull(buildUsageState(r, UtilityType.ELECTRICITY, today, now).anomaly)
    }

    @Test
    fun monthOptionIsTheCurrentMonth() {
        val m = currentMonthOption(today)
        assertEquals("2026-12", m.monthKey)
        assertEquals("December 2026", m.displayName)
        assertTrue(m.isCurrentMonth)
    }

    @Test
    fun windowAndEmptyChartCopyNameTheDates() {
        val r = RunOutCalculator.RecentRate(13.5, 13, LocalDate(2026, 10, 28))
        assertEquals("13 days to 28 Oct", perDayWindow(r, today))
        assertEquals("Last 1 day", perDayWindow(r.copy(days = 1, until = LocalDate(2026, 12, 19)), today))
        val m = currentMonthOption(today)
        assertEquals("No daily usage yet", emptyChartCopy(null, m).first)
        assertEquals(
            "No readings in December yet" to "Your last reading was 28 Oct. Scan the meter to see December's daily use.",
            emptyChartCopy(LocalDate(2026, 10, 28), m),
        )
    }
}
