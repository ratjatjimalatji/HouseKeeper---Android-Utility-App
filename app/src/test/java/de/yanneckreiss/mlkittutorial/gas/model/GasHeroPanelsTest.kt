package de.yanneckreiss.mlkittutorial.gas.model

import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GasHeroPanelsTest {

    private val today = LocalDate(2026, 10, 11)

    private fun cyl(id: String, size: Int, start: String, active: Boolean, supplier: String = "") =
        GasCylinder(
            id = id, sizeKg = size, usageStartDate = LocalDate.parse(start),
            boughtDate = LocalDate.parse(start), isActive = active, supplier = supplier,
        )

    @Test
    fun next14DaysFallsAtTheRateAndStopsAtEmpty() {
        val days = GasHeroPanels.next14Days(leftKg = 1.0, kgPerDay = 0.2)
        assertEquals(14, days.size)
        assertEquals(1.0, days[0], 1e-9)
        assertEquals(0.8, days[1], 1e-9)
        assertEquals(0.0, days[5], 1e-9)
        assertEquals(0.0, days[13], 1e-9)
    }

    @Test
    fun next14DaysForAnEmptyCylinderIsAllZero() {
        assertTrue(GasHeroPanels.next14Days(0.0, 0.3).all { it == 0.0 })
    }

    @Test
    fun newCylinderUsesTheDefaultRateWithoutHistory() {
        val draft = cyl("n", 9, "2026-10-11", true)
        val p = GasHeroPanels.panelFor(draft, isNew = true, saved = emptyList(), today = today) as GasHeroPanel.New
        assertFalse(p.fromHistory)
        assertEquals(50, p.daysLeft) // 9 kg ÷ (9/50) kg/day
        assertEquals(LocalDate(2026, 11, 30), p.runsOutOn)
        assertEquals(1.0, p.next14Days[0], 1e-9)
    }

    @Test
    fun newCylinderUsesTheLearnedRate() {
        val saved = listOf(cyl("a", 9, "2026-09-01", false), cyl("b", 9, "2026-10-01", true)) // 0.3 kg/day
        val p = GasHeroPanels.panelFor(cyl("n", 14, "2026-10-11", true), true, saved, today) as GasHeroPanel.New
        assertTrue(p.fromHistory)
        assertEquals(46, p.daysLeft) // 14 ÷ 0.3 = 46.7
    }

    @Test
    fun activeCylinderCountsPastCylinders() {
        val active = cyl("b", 9, "2026-10-01", true)
        val saved = listOf(cyl("a", 9, "2026-09-01", false), active)
        val p = GasHeroPanels.panelFor(active, false, saved, today) as GasHeroPanel.Active
        assertEquals(1, p.pastCylinders)
        assertEquals(20, p.projection.daysLeft)
        assertEquals(1.0, p.next14Days[0], 1e-9)
        assertEquals(1 - 0.3 / 6.0, p.next14Days[1], 1e-9)
    }

    @Test
    fun finishedCylinderLastsUntilTheNextStart() {
        val a = cyl("a", 9, "2026-08-29", false, supplier = "Easigas")
        val saved = listOf(a, cyl("b", 9, "2026-10-16", true))
        val p = GasHeroPanels.panelFor(a, false, saved, today) as GasHeroPanel.Finished
        assertEquals(LocalDate(2026, 10, 16), p.end)
        assertEquals(48, p.lastedDays)
        assertEquals(9.0 / 48, p.kgPerDay!!, 1e-9)
        assertEquals("Easigas", p.supplier)
    }

    @Test
    fun finishedCylinderWithNoLaterCylinderHasNoMadeUpEnd() {
        val a = cyl("a", 9, "2026-08-29", false)
        val p = GasHeroPanels.panelFor(a, false, listOf(a), today) as GasHeroPanel.Finished
        assertNull(p.end)
        assertNull(p.lastedDays)
        assertNull(p.kgPerDay)
    }

    @Test
    fun carouselPutsTheActiveCylinderFirstThenNewest() {
        val order = GasHeroPanels.carouselOrder(
            listOf(cyl("old", 14, "2026-06-07", false), cyl("now", 9, "2026-10-16", true), cyl("mid", 9, "2026-08-29", false)),
        )
        assertEquals(listOf("now", "mid", "old"), order.map { it.id })
    }
}
