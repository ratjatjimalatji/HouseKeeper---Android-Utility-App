package de.yanneckreiss.mlkittutorial.gas.model

import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** The "Finished" date on used-up cylinders and how it feeds the gas maths. */
class GasFinishedDateTest {

    private val today = LocalDate(2026, 12, 3)

    private fun cyl(id: String, size: Int, start: String, active: Boolean, finished: String? = null) =
        GasCylinder(
            id = id, sizeKg = size, usageStartDate = LocalDate.parse(start), boughtDate = LocalDate.parse(start),
            isActive = active, finishedDate = finished?.let { LocalDate.parse(it) },
        )

    @Test
    fun finishedDateWinsOverTheNextStart() {
        // Ran out after 30 days, then a gap before the next cylinder started.
        val a = cyl("a", 9, "2026-09-01", false, finished = "2026-10-01")
        val b = cyl("b", 9, "2026-10-20", true)
        assertEquals(LocalDate(2026, 10, 1), GasProjection.endOf(a, listOf(a, b)))
        assertEquals(0.3, GasProjection.kgPerDay(listOf(a, b))!!, 1e-9)
    }

    @Test
    fun withoutAFinishedDateTheNextStartEndsIt() {
        val a = cyl("a", 9, "2026-09-01", false)
        val b = cyl("b", 9, "2026-10-16", true)
        assertEquals(LocalDate(2026, 10, 16), GasProjection.endOf(a, listOf(a, b)))
        assertEquals(9.0 / 45, GasProjection.kgPerDay(listOf(a, b))!!, 1e-9)
    }

    @Test
    fun aFinishedDateCountsEvenWithNoLaterCylinder() {
        val a = cyl("a", 14, "2026-06-07", false, finished = "2026-08-16") // 70 days
        assertEquals(0.2, GasProjection.kgPerDay(listOf(a))!!, 1e-9)
        val p = GasHeroPanels.panelFor(a, isNew = false, saved = listOf(a), today = today) as GasHeroPanel.Finished
        assertEquals(70, p.lastedDays)
    }

    @Test
    fun usedUpDatesItTodayAndActiveClearsIt() {
        val c = cyl("c", 9, "2026-11-01", true)
        val used = c.withStatus(active = false, today = today)
        assertEquals(today, used.finishedDate)
        assertNull(used.withStatus(active = true, today = today).finishedDate)
        // An existing date is kept.
        val dated = c.copy(isActive = false, finishedDate = LocalDate(2026, 11, 20))
        assertEquals(LocalDate(2026, 11, 20), dated.withStatus(active = false, today = today).finishedDate)
    }

    @Test
    fun finishedDateStaysBetweenStartAndToday() {
        val c = cyl("c", 9, "2026-11-01", false, finished = "2026-11-20")
        assertEquals(LocalDate(2026, 11, 1), c.withFinishedDate(LocalDate(2026, 10, 1), today).finishedDate)
        assertEquals(today, c.withFinishedDate(LocalDate(2027, 1, 1), today).finishedDate)
        // Moving the start past the finished date pulls the finished date along.
        assertEquals(LocalDate(2026, 11, 25), c.withUsageStart(LocalDate(2026, 11, 25)).finishedDate)
    }

    @Test
    fun daysInUseStopsAtTheFinishedDate() {
        assertEquals(30, cyl("a", 9, "2026-09-01", false, finished = "2026-10-01").daysInUse)
    }
}
