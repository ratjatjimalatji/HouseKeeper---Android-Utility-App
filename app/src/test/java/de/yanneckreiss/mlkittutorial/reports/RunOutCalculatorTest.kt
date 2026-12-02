package de.yanneckreiss.mlkittutorial.reports

import de.yanneckreiss.mlkittutorial.entry.data.local.Entry
import de.yanneckreiss.mlkittutorial.reports.domain.util.DailyUsageCalculator
import de.yanneckreiss.mlkittutorial.reports.domain.util.RunOutCalculator
import de.yanneckreiss.mlkittutorial.reports.domain.util.RunOutOutlook
import de.yanneckreiss.mlkittutorial.reports.domain.util.RunOutUrgency
import de.yanneckreiss.mlkittutorial.topup.data.TopUp
import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RunOutCalculatorTest {

    private val today = LocalDate(2026, 12, 2)
    private var id = 1
    private fun e(date: String, meter: Double) = Entry(id = id++, date = date, meterReading = meter, description = "[Electricity]")

    @Test
    fun needsThreeReadingsOnDifferentDays() {
        assertEquals(RunOutOutlook.NeedsReadings(0), RunOutCalculator.outlook(emptyList(), today))
        val twoDays = listOf(e("2026-11-30", 100.0), e("2026-11-30", 98.0), e("2026-12-01", 90.0))
        assertEquals(RunOutOutlook.NeedsReadings(2), RunOutCalculator.outlook(twoDays, today))
    }

    @Test
    fun countingUpMeterIsNotPrepaid() {
        val up = listOf(e("2026-11-28", 100.0), e("2026-11-30", 120.0), e("2026-12-02", 140.0))
        assertNull(RunOutCalculator.outlook(up, today))
    }

    @Test
    fun prepaidCountdownFromRealReadings() {
        // 12.5 kWh/day over the last 8 days; last reading today at 36.2.
        val r = listOf(e("2026-11-24", 136.2), e("2026-11-28", 86.2), e("2026-12-02", 36.2))
        val o = RunOutCalculator.outlook(r, today) as RunOutOutlook.Estimate
        assertEquals(12.5, o.perDay, 1e-9)
        assertEquals(36.2, o.unitsLeft, 1e-9)
        assertEquals(2.896, o.daysLeft, 1e-3)
        assertEquals(LocalDate(2026, 12, 4), o.emptyOn) // floor(36.2 / 12.5) = 2 days
        assertEquals(RunOutUrgency.Critical, o.urgency)
        assertEquals(4, o.gaugeSegments) // round(2.896 / 14 × 20)
    }

    @Test
    fun usageSinceTheLastReadingIsSubtracted() {
        val r = listOf(e("2026-11-20", 300.0), e("2026-11-25", 250.0), e("2026-11-30", 200.0))
        val o = RunOutCalculator.outlook(r, today) as RunOutOutlook.Estimate
        assertEquals(10.0, o.perDay, 1e-9)
        assertEquals(180.0, o.unitsLeft, 1e-9) // 2 days since the last reading
        assertEquals(18.0, o.daysLeft, 1e-9)
        assertEquals(RunOutUrgency.Ok, o.urgency)
        assertEquals(20, o.gaugeSegments)
    }

    @Test
    fun neverBelowZeroAndAtLeastOneSegment() {
        val r = listOf(e("2026-10-01", 60.0), e("2026-10-03", 40.0), e("2026-10-05", 20.0))
        val o = RunOutCalculator.outlook(r, today) as RunOutOutlook.Estimate
        assertEquals(0.0, o.unitsLeft, 0.0)
        assertEquals(LocalDate(2026, 10, 7), o.emptyOn)
        assertEquals(1, o.gaugeSegments)
    }

    @Test
    fun topUpsAreSkippedAndTheRateUsesTheLastWeek() {
        val r = listOf(
            e("2026-11-01", 400.0), e("2026-11-11", 100.0), // 30/day, older than a week of data
            e("2026-11-12", 300.0),                         // top-up: skipped
            e("2026-11-20", 260.0), e("2026-11-28", 180.0), // 5/day, then 10/day (8 days ≥ a week)
        )
        val o = RunOutCalculator.outlook(r, LocalDate(2026, 11, 28)) as RunOutOutlook.Estimate
        assertEquals(10.0, o.perDay, 1e-9)
        assertEquals(180.0, o.unitsLeft, 1e-9)
    }

    @Test
    fun urgencyThresholds() {
        assertEquals(RunOutUrgency.Critical, RunOutCalculator.urgencyFor(2.99))
        assertEquals(RunOutUrgency.Warning, RunOutCalculator.urgencyFor(3.0))
        assertEquals(RunOutUrgency.Warning, RunOutCalculator.urgencyFor(6.99))
        assertEquals(RunOutUrgency.Ok, RunOutCalculator.urgencyFor(7.0))
    }

    @Test
    fun daysWithoutUseCountTowardsTheRate() {
        val flat = listOf(e("2026-11-28", 50.0), e("2026-11-30", 50.0), e("2026-12-01", 40.0), e("2026-12-02", 40.0))
        // 1 down, 0 up → counts down; 10 kWh over 4 days.
        val o = RunOutCalculator.outlook(flat, today)
        assertTrue(o is RunOutOutlook.Estimate)
        assertEquals(2.5, (o as RunOutOutlook.Estimate).perDay, 1e-9)
    }

    @Test
    fun noUseAtAllMeansNoEstimate() {
        val iv = DailyUsageCalculator.Interval(LocalDate(2026, 11, 28), LocalDate(2026, 12, 2), 0.0)
        assertNull(RunOutCalculator.recentRate(listOf(iv)))
        assertNull(RunOutCalculator.recentRate(emptyList()))
    }

    private fun t(date: String, units: Double, ts: Long = 0) = TopUp(timestamp = ts, date = date, unitsKwh = units)

    @Test
    fun topUpsAfterTheLastReadingAddUnits() {
        // 12.5/day; last reading 36.2 on 2 Dec (today). +120 the same day (reading has no time).
        val r = listOf(e("2026-11-24", 136.2), e("2026-11-28", 86.2), e("2026-12-02", 36.2))
        val o = RunOutCalculator.outlook(r, today, listOf(t("2026-12-02", 120.0))) as RunOutOutlook.Estimate
        assertEquals(156.2, o.unitsLeft, 1e-9)
        assertEquals(RunOutUrgency.Ok, o.urgency)
        assertEquals(LocalDate(2026, 12, 14), o.emptyOn) // floor(156.2 / 12.5) = 12 days
        // Top-ups before the last reading are already in it.
        val old = RunOutCalculator.outlook(r, today, listOf(t("2026-11-25", 120.0))) as RunOutOutlook.Estimate
        assertEquals(36.2, old.unitsLeft, 1e-9)
    }

    @Test
    fun aTopUpAfterRunningOutStartsFromZero() {
        // 10/day; 20 left on 1 Nov → empty on 3 Nov. +100 on 20 Nov, then 12 days to 2 Dec.
        val r = listOf(e("2026-10-28", 60.0), e("2026-10-30", 40.0), e("2026-11-01", 20.0))
        val o = RunOutCalculator.outlook(r, today, listOf(t("2026-11-20", 100.0))) as RunOutOutlook.Estimate
        assertEquals(10.0, o.perDay, 1e-9)
        assertEquals(0.0, o.unitsLeft, 0.0) // 0 + 100 on 20 Nov, minus 12 days × 10 → 0
        assertEquals(LocalDate(2026, 11, 30), o.emptyOn) // 20 Nov + 10 days
    }

    @Test
    fun sameDayTopUpCountsOnlyIfLoggedAfterATimedReading() {
        val readTime = 1_000L
        val r = listOf(
            e("2026-11-24", 136.2), e("2026-11-28", 86.2),
            Entry(id = 99, date = "2026-12-02", meterReading = 36.2, description = "[Electricity]", timestamp = readTime.toString()),
        )
        val before = RunOutCalculator.outlook(r, today, listOf(t("2026-12-02", 120.0, ts = 500))) as RunOutOutlook.Estimate
        assertEquals(36.2, before.unitsLeft, 1e-9)
        val after = RunOutCalculator.outlook(r, today, listOf(t("2026-12-02", 120.0, ts = 2_000))) as RunOutOutlook.Estimate
        assertEquals(156.2, after.unitsLeft, 1e-9)
    }
}
