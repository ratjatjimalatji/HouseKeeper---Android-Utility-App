package de.yanneckreiss.mlkittutorial.reports

import de.yanneckreiss.mlkittutorial.entry.data.local.Entry
import de.yanneckreiss.mlkittutorial.entry.data.local.UtilityType
import de.yanneckreiss.mlkittutorial.reports.domain.model.MonthOption
import de.yanneckreiss.mlkittutorial.reports.domain.util.ReportConfidence
import de.yanneckreiss.mlkittutorial.reports.domain.util.ReportStatsCalculator
import de.yanneckreiss.mlkittutorial.reports.ui.components.changeFooter
import de.yanneckreiss.mlkittutorial.reports.ui.components.formatAmount
import de.yanneckreiss.mlkittutorial.reports.ui.components.reportStatCells
import de.yanneckreiss.mlkittutorial.ui.components.HkDeltaDirection
import de.yanneckreiss.mlkittutorial.ui.components.HkStatFooter
import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReportStatsTest {

    private var id = 1
    private fun r(date: String, meter: Double) = Entry(id = id++, date = date, meterReading = meter, description = "[Electricity]")

    /** 10 kWh/day readings on the given November days, starting at 1000 on Nov 1. */
    private fun nov(vararg days: Int) = (listOf(1) + days.toList()).distinct().map { d -> r("2026-11-%02d".format(d), 1000.0 + (d - 1) * 10) }

    private val nov2026 = MonthOption("2026-11", "November 2026", 2026, 11, isCurrentMonth = true)

    @Test
    fun confidenceThresholds() {
        assertNull(ReportStatsCalculator.confidenceFor(2))
        assertEquals(ReportConfidence.Low, ReportStatsCalculator.confidenceFor(3))
        assertEquals(ReportConfidence.Low, ReportStatsCalculator.confidenceFor(5))
        assertEquals(ReportConfidence.Medium, ReportStatsCalculator.confidenceFor(6))
        assertEquals(ReportConfidence.High, ReportStatsCalculator.confidenceFor(10))
    }

    @Test
    fun tooFewReadingsGiveNoEstimates() {
        val s = ReportStatsCalculator.calculate(nov(5), 2026, 11, LocalDate(2026, 11, 10), isCurrentMonth = true)
        assertEquals(2, s.readingsInMonth)
        assertFalse(s.hasEnoughData)
        assertNull(s.next7Days)
        assertNull(s.monthUse)
        assertNull(s.changeVsPrevious)
    }

    @Test
    fun estimatesFromRealDailyUsage() {
        val s = ReportStatsCalculator.calculate(nov(4, 7, 10), 2026, 11, LocalDate(2026, 11, 10), isCurrentMonth = true)
        assertEquals(4, s.readingsInMonth)
        assertEquals(ReportConfidence.Low, s.confidence)
        assertEquals(70.0, s.next7Days!!, 1e-9)
        // 30 days at 10/day (9 measured + 21 estimated).
        assertEquals(300.0, s.monthUse!!, 1e-9)
        assertTrue(s.monthUseIsEstimate)
        assertEquals(LocalDate(2026, 11, 10), s.lastReading)
    }

    @Test
    fun pastMonthsHaveNoNext7Days() {
        val s = ReportStatsCalculator.calculate(nov(4, 7, 10), 2026, 11, LocalDate(2026, 12, 5), isCurrentMonth = false)
        assertNull(s.next7Days)
        assertEquals(10.0, s.averagePerDay!!, 1e-9)
    }

    @Test
    fun changeNeedsEnoughDataInBothMonths() {
        val oct = listOf(r("2026-10-01", 0.0), r("2026-10-11", 50.0), r("2026-10-21", 100.0), r("2026-10-31", 150.0)) // 5/day
        val s = ReportStatsCalculator.calculate(oct + nov(4, 7, 10).map { it.copy(meterReading = it.meterReading - 850) }, 2026, 11, LocalDate(2026, 11, 10), true)
        // Oct 5/day → 155. Nov 1 is a real 0-use day (Oct 31 and Nov 1 both read 150), the rest
        // 10/day → average 9 → 270. So about +74%: clearly up, never made up.
        assertEquals(74.2, s.changeVsPrevious!!, 0.1)
        val alone = ReportStatsCalculator.calculate(nov(4, 7, 10), 2026, 11, LocalDate(2026, 11, 10), true)
        assertNull(alone.changeVsPrevious)
    }

    @Test
    fun cellsShowDashesAndNotesWithoutData() {
        val s = ReportStatsCalculator.calculate(nov(5), 2026, 11, LocalDate(2026, 11, 10), true)
        val cells = reportStatCells(s, UtilityType.ELECTRICITY, nov2026)
        assertEquals(listOf("Next 7 days", "Month-end use", "Month-end cost", "Based on"), cells.map { it.label })
        assertNull(cells[0].value)
        assertNull(cells[1].value)
        assertEquals(HkStatFooter.Note("Needs 1 more reading"), cells[1].footer)
        assertEquals(HkStatFooter.Note("Set a tariff"), cells[2].footer)
        assertEquals("2", cells[3].value)
        assertEquals(HkStatFooter.Note("Last: 5 Nov"), cells[3].footer)
    }

    @Test
    fun changeCopyAndDirection() {
        assertEquals(HkStatFooter.Delta("4% vs Oct", HkDeltaDirection.Up), changeFooter(4.2, "Oct"))
        assertEquals(HkStatFooter.Delta("3% vs Oct", HkDeltaDirection.Down), changeFooter(-3.4, "Oct"))
        assertEquals(HkStatFooter.Delta("Same as Oct", HkDeltaDirection.Flat), changeFooter(0.3, "Oct"))
    }

    @Test
    fun amountsMatchPrototypeFormat() {
        assertEquals("87.5", formatAmount(87.5))
        assertEquals("386", formatAmount(386.2))
    }
}
