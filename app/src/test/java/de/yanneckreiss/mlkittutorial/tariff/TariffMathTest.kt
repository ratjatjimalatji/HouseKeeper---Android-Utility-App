package de.yanneckreiss.mlkittutorial.tariff

import de.yanneckreiss.mlkittutorial.entry.data.local.UtilityType
import de.yanneckreiss.mlkittutorial.reports.domain.model.MonthOption
import de.yanneckreiss.mlkittutorial.reports.ui.components.costCell
import de.yanneckreiss.mlkittutorial.reports.ui.components.periodStatCells
import de.yanneckreiss.mlkittutorial.settings.ui.tariffSummary
import de.yanneckreiss.mlkittutorial.topup.data.TopUp
import de.yanneckreiss.mlkittutorial.ui.components.HkStatFooter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TariffMathTest {

    private fun topUp(ts: Long, kwh: Double, rand: Double?) = TopUp(timestamp = ts, date = "2026-11-01", unitsKwh = kwh, amountRand = rand)
    private val nov = MonthOption("2026-11", "November 2026", 2026, 11, isCurrentMonth = true)
    private val oct = MonthOption("2026-10", "October 2026", 2026, 10, isCurrentMonth = false)

    @Test fun `electricity uses the latest top-up with an amount`() {
        val tops = listOf(topUp(1, 100.0, 250.0), topUp(3, 50.0, null), topUp(2, 104.0, 300.0))
        val r = TariffMath.rateFor(UtilityType.ELECTRICITY, Tariffs(), tops, null)!!
        assertEquals(300.0 / 104.0, r.perUnit, 1e-9)
        assertEquals("R2.88 / kWh", r.label)
        assertEquals(RateSource.TopUp, r.source)
    }

    @Test fun `a typed electricity rate overrides top-ups`() {
        val r = TariffMath.rateFor(UtilityType.ELECTRICITY, Tariffs(electricityPerKwh = 3.1), listOf(topUp(1, 100.0, 250.0)), null)!!
        assertEquals(3.1, r.perUnit, 1e-9)
        assertEquals(RateSource.Typed, r.source)
    }

    @Test fun `no tariff and no priced top-up means no rate`() {
        assertNull(TariffMath.rateFor(UtilityType.ELECTRICITY, Tariffs(), listOf(topUp(1, 100.0, null)), null))
        assertNull(TariffMath.rateFor(UtilityType.WATER, Tariffs(), emptyList(), null))
        assertNull(TariffMath.rateFor(UtilityType.PROPANE, Tariffs(), emptyList(), 9))
    }

    @Test fun `water is priced per kL but used in litres`() {
        val r = TariffMath.rateFor(UtilityType.WATER, Tariffs(waterPerKl = 32.1), emptyList(), null)!!
        assertEquals(0.0321, r.perUnit, 1e-9)
        assertEquals("R32.10 / kL", r.label)
    }

    @Test fun `gas prices the active size, else the smallest priced size`() {
        val t = Tariffs(gasRefills = mapOf(9 to 329.0, 48 to 1500.0))
        val active = TariffMath.rateFor(UtilityType.PROPANE, t, emptyList(), 48)!!
        assertEquals(1500.0 / 48, active.perUnit, 1e-9)
        assertEquals("Per 48 kg: R1 500", active.note)
        val fallback = TariffMath.rateFor(UtilityType.PROPANE, t, emptyList(), 14)!!
        assertEquals("R36.56 / kg", fallback.label)
    }

    @Test fun `prices parse with commas and reject nonsense`() {
        assertEquals(2.89, TariffMath.parsePrice(" 2,89 ")!!, 1e-9)
        assertNull(TariffMath.parsePrice("abc"))
        assertNull(TariffMath.parsePrice("0"))
        assertNull(TariffMath.parsePrice("-3"))
    }

    @Test fun `rand formatting follows the prototype`() {
        assertEquals("R1 080", formatRand(1080.4))
        assertEquals("R642", formatRand(642.0))
        assertEquals("R42.50", formatRand(42.5))
        assertEquals("R2.89", formatRate(2.888))
    }

    @Test fun `set count and Settings caption`() {
        assertEquals(1, TariffMath.setCount(Tariffs(), listOf(topUp(1, 10.0, 30.0))))
        assertEquals(3, TariffMath.setCount(Tariffs(waterPerKl = 30.0, gasRefills = mapOf(9 to 329.0)), listOf(topUp(1, 10.0, 30.0))))
        assertEquals("Set prices to see costs in rand", tariffSummary(0))
        assertEquals("3 of 3 set · costs in rand", tariffSummary(3))
    }

    @Test fun `cost cell without a tariff links to the sheet`() {
        val c = costCell(372.0, 220.0, nov, null, onTariff = {})
        assertNull(c.value)
        assertEquals(HkStatFooter.Link("Set a tariff"), c.footer)
    }

    @Test fun `cost cell shows month-end cost and so far`() {
        val rate = TariffMath.rateFor(UtilityType.ELECTRICITY, Tariffs(electricityPerKwh = 2.9), emptyList(), null)
        val c = costCell(372.0, 220.0, nov, rate, null)
        assertEquals("Month-end cost", c.label)
        assertEquals("R1 079", c.value)
        assertEquals(HkStatFooter.Note("R638 so far"), c.footer)
        val past = costCell(300.0, 300.0, oct, rate, null)
        assertEquals("Month cost", past.label)
        assertEquals(HkStatFooter.Note("At R2.90 / kWh"), past.footer)
    }

    @Test fun `period sheet prices the expected use`() {
        val rate = TariffMath.rateFor(UtilityType.ELECTRICITY, Tariffs(electricityPerKwh = 2.89), emptyList(), null)
        val cells = periodStatCells(UtilityType.ELECTRICITY, null, rate)
        assertEquals(HkStatFooter.Note("at R2.89 / kWh"), cells[1].footer)
        assertNull(cells[1].value)
    }
}
