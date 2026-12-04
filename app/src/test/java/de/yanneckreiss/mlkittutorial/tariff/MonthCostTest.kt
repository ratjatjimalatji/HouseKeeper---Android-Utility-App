package de.yanneckreiss.mlkittutorial.tariff

import de.yanneckreiss.mlkittutorial.entry.data.local.Entry
import de.yanneckreiss.mlkittutorial.home.monthCostCaption
import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class MonthCostTest {

    private val today = LocalDate(2026, 11, 20)

    /** A water meter counting up 100 L a day from 1 Oct to today. */
    private val water = (0..50).map { i ->
        val d = LocalDate(2026, 10, 1).toEpochDays() + i
        Entry(id = i + 1, date = LocalDate.fromEpochDays(d).toString(), meterReading = 1000.0 + i * 100, description = "Water [L]")
    }

    @Test fun `no tariff means no month cost row`() {
        assertNull(MonthCostCalculator.calculate(water, emptyList(), Tariffs(), emptyList(), today))
    }

    @Test fun `water is priced per kL and compared with last month`() {
        val c = MonthCostCalculator.calculate(water, emptyList(), Tariffs(waterPerKl = 30.0), emptyList(), today)
        assertNotNull(c)
        c!!
        assertEquals("November", c.monthName)
        // 100 L/day × 30 days = 3 kL → R90
        assertEquals(90.0, c.monthEnd, 1.0)
        assertNotNull(c.soFar)
        assertEquals("Oct", c.previousMonthShort)
    }

    @Test fun `caption shows the change, else so far`() {
        assertEquals("+4% vs Oct", monthCostCaption(MonthCost("November", 1080.0, 642.0, 4.2, "Oct")))
        assertEquals("−3% vs Oct", monthCostCaption(MonthCost("November", 1080.0, 642.0, -3.0, "Oct")))
        assertEquals("so far", monthCostCaption(MonthCost("November", 1080.0, 642.0, null, "Oct")))
    }
}
