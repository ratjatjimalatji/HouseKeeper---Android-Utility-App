package de.yanneckreiss.mlkittutorial.gas.model

import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GasProjectionTest {

    private fun cyl(id: String, size: Int, start: String, active: Boolean) =
        GasCylinder(id = id, sizeKg = size, usageStartDate = LocalDate.parse(start), boughtDate = LocalDate.parse(start), isActive = active)

    @Test
    fun rateIsAverageOfFinishedCylindersUntilTheNextSwap() {
        val list = listOf(
            cyl("a", 9, "2026-08-01", false), // lasted 45 days → 0.2 kg/day
            cyl("b", 9, "2026-09-15", false), // lasted 30 days → 0.3 kg/day
            cyl("c", 9, "2026-10-15", true),
        )
        assertEquals(0.25, GasProjection.kgPerDay(list)!!, 1e-9)
    }

    @Test
    fun noFinishedCylindersMeansNoLearnedRate() {
        assertNull(GasProjection.kgPerDay(listOf(cyl("c", 9, "2026-10-15", true))))
        assertEquals(9.0 / 50, GasProjection.defaultKgPerDay(9), 1e-9)
    }

    @Test
    fun projectionFollowsThePrototypeMaths() {
        val active = cyl("c", 9, "2026-10-01", true)
        val list = listOf(cyl("a", 9, "2026-09-01", false), active) // lasted 30 days → 0.3 kg/day
        val p = GasProjection.project(active, list, LocalDate(2026, 10, 11)) // 10 days in use
        assertTrue(p.fromHistory)
        assertEquals(6.0, p.leftKg, 1e-9)
        assertEquals(6.0 / 9, p.level, 1e-9)
        assertEquals(20, p.daysLeft)
        assertEquals(LocalDate(2026, 10, 31), p.emptyOn)
        assertEquals(LocalDate(2026, 10, 29), p.orderBy)
    }

    @Test
    fun emptyCylinderNeverGoesNegative() {
        val active = cyl("c", 4, "2026-01-01", true)
        val p = GasProjection.project(active, listOf(active), LocalDate(2026, 11, 11))
        assertFalse(p.fromHistory)
        assertEquals(0.0, p.leftKg, 1e-9)
        assertEquals(0, p.daysLeft)
        assertEquals(LocalDate(2026, 11, 11), p.orderBy)
    }

    @Test
    fun colourNames() {
        assertEquals("Propane Red", gasColorName(DefaultGasCylinderColors[0]))
        assertEquals("Plum Purple", gasColorName(DefaultGasCylinderColors[8]))
    }
}
