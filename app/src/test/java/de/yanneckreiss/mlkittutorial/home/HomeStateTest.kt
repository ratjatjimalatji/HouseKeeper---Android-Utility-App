package de.yanneckreiss.mlkittutorial.home

import de.yanneckreiss.mlkittutorial.entry.data.local.Entry
import de.yanneckreiss.mlkittutorial.entry.data.local.UtilityType
import de.yanneckreiss.mlkittutorial.gas.model.GasCylinder
import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeStateTest {

    private val today = LocalDate(2026, 12, 2)
    private val now = 1_764_670_000_000L // any fixed instant
    private var id = 1
    private fun e(date: String, meter: Double, desc: String = "[Electricity]", ts: String = "") =
        Entry(id = id++, date = date, meterReading = meter, description = desc, timestamp = ts)

    @Test
    fun relativeTimes() {
        assertEquals("Just now", relativeWhen(today, now - 30_000, today, now))
        assertEquals("12 min ago", relativeWhen(today, now - 12 * 60_000, today, now))
        assertEquals("3 h ago", relativeWhen(today, now - 3 * 3_600_000, today, now))
        assertEquals("Today", relativeWhen(today, null, today, now))
        assertEquals("Yesterday", relativeWhen(LocalDate(2026, 12, 1), null, today, now))
        assertEquals("3 days ago", relativeWhen(LocalDate(2026, 11, 29), null, today, now))
        assertEquals("12 Nov", relativeWhen(LocalDate(2026, 11, 12), null, today, now))
    }

    @Test
    fun meterNumbersAreSpaceGrouped() {
        assertEquals("3 733.4", formatMeter(3733.44))
        assertEquals("12.0", formatMeter(12.0))
        assertEquals("1 284 600.0", formatMeter(1_284_600.0))
    }

    @Test
    fun firstRunOnlyWhenNothingIsLogged() {
        val s = buildHomeState(emptyList(), emptyList(), today, now)
        assertTrue(s.isFirstRun)
        assertNull(s.gas)
        val withGas = buildHomeState(emptyList(), listOf(GasCylinder(isActive = true, usageStartDate = today, boughtDate = today)), today, now)
        assertFalse(withGas.isFirstRun)
    }

    @Test
    fun summariesUseTheLatestReadingAndRealRates() {
        val entries = listOf(
            e("2026-11-28", 100.0), e("2026-11-30", 120.0), e("2026-12-01", 130.0),
            e("2026-11-20", 5000.0, "Water [L]"),
        )
        val s = buildHomeState(entries, emptyList(), today, now)
        assertEquals(130.0, s.electricity!!.lastReading.meterReading, 1e-9)
        assertEquals("Yesterday", s.electricity!!.lastLogged)
        assertEquals(10.0, s.electricity!!.perDay!!, 1e-9) // (10 + 10) / 2
        assertNull(s.water!!.perDay) // one water reading: no rate
    }

    @Test
    fun recentActivityIsNewestFirstAndSkipsGas() {
        val entries = listOf(
            e("2026-11-28", 100.0), e("2026-12-01", 130.0), e("2026-11-30", 9.0, "Propane Gas [kg]"),
            e("2026-11-30", 5000.0, "Water [L]"), e("2026-11-29", 110.0),
        )
        val recent = buildHomeState(entries, emptyList(), today, now).recent
        assertEquals(listOf(130.0, 5000.0, 110.0), recent.map { it.value })
        assertTrue(recent.none { it.utility == UtilityType.PROPANE })
    }
}
