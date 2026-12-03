package de.yanneckreiss.mlkittutorial.reports

import de.yanneckreiss.mlkittutorial.entry.data.local.Entry
import de.yanneckreiss.mlkittutorial.entry.data.local.UtilityType
import de.yanneckreiss.mlkittutorial.export.ReportExporter
import de.yanneckreiss.mlkittutorial.gas.model.GasCylinder
import de.yanneckreiss.mlkittutorial.reports.domain.model.MonthOption
import de.yanneckreiss.mlkittutorial.reports.domain.util.DayKind
import de.yanneckreiss.mlkittutorial.reports.domain.util.GasReportCalculator
import de.yanneckreiss.mlkittutorial.reports.domain.util.PeriodEstimator
import de.yanneckreiss.mlkittutorial.reports.domain.util.PeriodPreset
import de.yanneckreiss.mlkittutorial.reports.domain.util.PeriodRate
import de.yanneckreiss.mlkittutorial.reports.domain.util.PeriodSelection
import de.yanneckreiss.mlkittutorial.reports.domain.util.ReportConfidence
import de.yanneckreiss.mlkittutorial.reports.ui.components.gasStatCells
import de.yanneckreiss.mlkittutorial.reports.ui.components.periodBasis
import de.yanneckreiss.mlkittutorial.reports.ui.components.periodRangeLabel
import de.yanneckreiss.mlkittutorial.reports.viewmodel.buildReportsState
import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Progress 4.1 (tile values), 4.6 (custom period), gas on Reports, 4.7 (export rows / CSV). */
class ReportsTilesPeriodTest {

    private val today = LocalDate(2026, 12, 3)
    private val dec = MonthOption("2026-12", "December 2026", 2026, 12, isCurrentMonth = true)
    private val nov = MonthOption("2026-11", "November 2026", 2026, 11)

    private var id = 1
    private fun e(date: String, meter: Double, tag: String = "[Electricity]") =
        Entry(id = id++, date = date, meterReading = meter, description = tag)

    private fun cyl(id: String, size: Int, start: String, active: Boolean, finished: String? = null) =
        GasCylinder(
            id = id, sizeKg = size, usageStartDate = LocalDate.parse(start), boughtDate = LocalDate.parse(start),
            isActive = active, finishedDate = finished?.let { LocalDate.parse(it) },
        )

    // ---- Gas ----

    @Test
    fun gasNeedsAUsedUpCylinder() {
        val g = GasReportCalculator.calculate(listOf(cyl("a", 9, "2026-11-20", true)), 2026, 12, today, true)
        assertEquals(0, g.finishedCylinders)
        assertNull(g.confidence)
        assertNull(g.monthUse)
        assertFalse(g.daily.hasEnoughData)
    }

    @Test
    fun gasMonthSpreadsEachCylinderEvenly() {
        // a: 9 kg over 30 days (0.3/day), ended 1 Nov by b. b active since 1 Nov.
        val a = cyl("a", 9, "2026-10-02", false)
        val b = cyl("b", 9, "2026-11-01", true)
        val g = GasReportCalculator.calculate(listOf(a, b), 2026, 11, today, isCurrentMonth = false)
        assertEquals(1, g.finishedCylinders)
        assertEquals(ReportConfidence.Low, g.confidence)
        // Every day of November is b's, at the household average (0.3).
        assertEquals(30 * 0.3, g.monthUse!!, 1e-9)
        assertFalse(g.monthUseIsEstimate)
        assertTrue(g.daily.days.all { it.kind == DayKind.Normal })
    }

    @Test
    fun gasCurrentMonthProjectsTheRest() {
        val a = cyl("a", 9, "2026-10-02", false)
        val b = cyl("b", 9, "2026-11-01", true)
        val g = GasReportCalculator.calculate(listOf(a, b), 2026, 12, today, isCurrentMonth = true)
        assertEquals(31 * 0.3, g.monthUse!!, 1e-9)
        assertTrue(g.monthUseIsEstimate)
        assertEquals(2.1, g.next7Days!!, 1e-9)
        assertEquals(3, g.daily.days.count { it.kind == DayKind.Normal })
        assertEquals(28, g.daily.days.count { it.kind == DayKind.Projected })
    }

    @Test
    fun gasStatCellsCountSwaps() {
        val g = GasReportCalculator.calculate(
            listOf(cyl("a", 9, "2026-10-02", false), cyl("b", 9, "2026-11-01", true)), 2026, 12, today, true,
        )
        val cells = gasStatCells(g, dec)
        assertEquals("Next 7 days", cells[0].label)
        assertEquals("2.1", cells[0].value)
        assertEquals("9.3", cells[1].value)
        assertEquals("1", cells[3].value)
        assertEquals("swap", cells[3].unit)
    }

    // ---- Tiles ----

    @Test
    fun tilesShowEachUtilitysMonthUse() {
        val readings = listOf(
            e("2026-11-01", 100.0), e("2026-11-11", 200.0), e("2026-11-21", 300.0),
        )
        val state = buildReportsState(
            UtilityType.WATER, nov, readings, emptyList(), PeriodSelection.Preset(PeriodPreset.Next7), listOf(dec, nov), today,
        )
        // Electricity has 3 readings in Nov: 10/day measured, so a value; water and gas have none.
        assertTrue(state.tileValues[UtilityType.ELECTRICITY] != null)
        assertNull(state.tileValues[UtilityType.WATER])
        assertNull(state.tileValues[UtilityType.PROPANE])
        assertEquals(UtilityType.WATER, state.selectedUtility)
    }

    // ---- Custom period ----

    @Test
    fun presetsStartToday() {
        assertEquals(today to LocalDate(2026, 12, 9), PeriodEstimator.rangeFor(PeriodPreset.Next7, today))
        assertEquals(today to LocalDate(2026, 12, 16), PeriodEstimator.rangeFor(PeriodPreset.Next14, today))
        assertEquals(today to LocalDate(2026, 12, 31), PeriodEstimator.rangeFor(PeriodPreset.UntilMonthEnd, today))
    }

    @Test
    fun estimateIsRateTimesDaysInclusive() {
        val rate = PeriodRate(12.5, measuredDays = 30, cylinders = null, confidence = ReportConfidence.High, until = LocalDate(2026, 12, 2))
        val est = PeriodEstimator.estimate(PeriodSelection.Dates(LocalDate(2026, 12, 15), LocalDate(2026, 12, 31)), today, rate)
        assertEquals(17, est.days)
        assertEquals(212.5, est.use!!, 1e-9)
        assertEquals("17 days at 12.5 kWh/day, your average over 30 days of readings up to 2 Dec.", periodBasis(UtilityType.ELECTRICITY, est))
    }

    @Test
    fun noRateNoNumber() {
        val est = PeriodEstimator.estimate(PeriodSelection.Preset(PeriodPreset.Next14), today, null)
        assertNull(est.use)
        assertEquals("Log a used-up cylinder to estimate gas for a period.", periodBasis(UtilityType.PROPANE, est))
    }

    @Test
    fun rangeLabelAddsYearsOnlyAcrossYears() {
        assertEquals("3 Dec – 16 Dec", periodRangeLabel(today, LocalDate(2026, 12, 16)))
        assertEquals("20 Dec 2026 – 5 Jan 2027", periodRangeLabel(LocalDate(2026, 12, 20), LocalDate(2027, 1, 5)))
    }

    @Test
    fun gasPeriodUsesCylinderRate() {
        val state = buildReportsState(
            UtilityType.PROPANE, dec, emptyList(),
            listOf(cyl("a", 9, "2026-10-02", false), cyl("b", 9, "2026-11-01", true)),
            PeriodSelection.Preset(PeriodPreset.Next7), listOf(dec), today,
        )
        val est = state.periodEstimate!!
        assertEquals(2.1, est.use!!, 1e-9)
        assertEquals("7 days at 0.30 kg/day, the average of 1 used-up cylinder.", periodBasis(UtilityType.PROPANE, est))
    }

    @Test
    fun aReadingRateIsAtLeastLowConfidence() {
        // Two readings 13 days apart in November: a real rate, but only two readings behind it.
        val readings = listOf(e("2026-11-01", 100.0), e("2026-11-14", 230.0))
        val state = buildReportsState(
            UtilityType.ELECTRICITY, dec, readings, emptyList(), PeriodSelection.Preset(PeriodPreset.Next7), listOf(dec), today,
        )
        val rate = state.periodEstimate!!.rate!!
        assertEquals(10.0, rate.perDay, 1e-9)
        assertEquals(ReportConfidence.Low, rate.confidence)
        assertEquals(LocalDate(2026, 11, 14), rate.until)
    }

    // ---- Export ----

    @Test
    fun exportRowsAreTheMonthsReadingsWithChange() {
        val readings = listOf(
            e("2026-10-30", 90.0), e("2026-11-02", 100.0), e("2026-11-05", 130.5),
            e("2026-11-04", 50.0, "[Water]"),
        )
        val rows = ReportExporter.rowsFor(readings, UtilityType.ELECTRICITY, 2026, 11)
        assertEquals(2, rows.size)
        assertEquals(10.0, rows[0].change!!, 1e-9) // from 30 Oct
        assertEquals(30.5, rows[1].change!!, 1e-9)

        val state = buildReportsState(
            UtilityType.ELECTRICITY, nov, readings, emptyList(), PeriodSelection.Preset(PeriodPreset.Next7), listOf(nov), today,
        )
        assertEquals(
            "date,reading,change_since_previous,unit\n2026-11-02,100.0,10.0,kWh\n2026-11-05,130.5,30.5,kWh\n",
            ReportExporter.csv(state.export),
        )
    }
}
