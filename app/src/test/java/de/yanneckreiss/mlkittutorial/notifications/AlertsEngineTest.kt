package de.yanneckreiss.mlkittutorial.notifications

import de.yanneckreiss.mlkittutorial.entry.data.local.Entry
import de.yanneckreiss.mlkittutorial.gas.model.GasCylinder
import de.yanneckreiss.mlkittutorial.notifications.domain.AlertTarget
import de.yanneckreiss.mlkittutorial.notifications.domain.AlertType
import de.yanneckreiss.mlkittutorial.notifications.domain.AlertsEngine
import de.yanneckreiss.mlkittutorial.notifications.domain.HkAlert
import de.yanneckreiss.mlkittutorial.notifications.domain.NotificationSettings
import de.yanneckreiss.mlkittutorial.notifications.ui.groupAlerts
import de.yanneckreiss.mlkittutorial.notifications.ui.notificationSummary
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Progress 7.1 / 7.2: which alerts the data calls for, switches, quiet hours, grouping. */
class AlertsEngineTest {

    private val today = LocalDate(2026, 12, 10)
    private val now = 1_000L
    private val allOn = NotificationSettings(AlertType.entries.associateWith { true })

    private var id = 1
    private fun e(date: String, meter: Double, tag: String = "[Electricity]") =
        Entry(id = id++, date = date, meterReading = meter, description = tag)

    private fun check(
        entries: List<Entry> = emptyList(),
        cylinders: List<GasCylinder> = emptyList(),
        settings: NotificationSettings = allOn,
        day: LocalDate = today,
    ) = AlertsEngine.check(entries, cylinders, emptyList(), day, now, settings)

    @Test
    fun nothingToSayWithNoData() {
        assertTrue(check().isEmpty())
    }

    @Test
    fun prepaidCloseToEmptyAsksToBuyOncePerDay() {
        // Counting down 10 kWh a day; 25 left on the 10th → 2.5 days.
        val readings = listOf(e("2026-12-08", 45.0), e("2026-12-09", 35.0), e("2026-12-10", 25.0))
        val buy = check(readings).single { it.type == AlertType.BuyElectricity }
        assertEquals("buy-2026-12-10", buy.id)
        assertEquals("Electricity runs out in about 3 days", buy.title)
        assertEquals(AlertTarget.UsageElectricity, buy.target)
    }

    @Test
    fun aSwitchedOffAlertIsNeverCreated() {
        val readings = listOf(e("2026-12-08", 45.0), e("2026-12-09", 35.0), e("2026-12-10", 25.0))
        val off = NotificationSettings(allOn.enabled + (AlertType.BuyElectricity to false))
        assertFalse(check(readings, settings = off).any { it.type == AlertType.BuyElectricity })
    }

    @Test
    fun nudgeAfterFourDaysWithoutAReading() {
        val readings = listOf(e("2026-12-05", 900.0, "[Water]"), e("2026-12-06", 905.0, "[Water]"))
        val nudge = check(readings).single { it.type == AlertType.LogNudge }
        assertEquals("nudge-water-2026-12-06", nudge.id)
        assertEquals("Time for a water reading", nudge.title)
        assertEquals(AlertTarget.UsageWater, nudge.target)
        val elec = check(listOf(e("2026-12-01", 100.0))).single { it.type == AlertType.LogNudge }
        assertEquals("Time for an electricity reading", elec.title)
        // Three days isn't enough.
        assertTrue(check(readings, day = LocalDate(2026, 12, 9)).none { it.type == AlertType.LogNudge })
    }

    @Test
    fun gasLowWithinFiveDaysOncePerCylinder() {
        // 9 kg at 0.3 kg/day from a finished 9 kg cylinder that lasted 30 days; started 30 Nov → empty 30 Dec.
        val old = GasCylinder(id = "a", sizeKg = 9, usageStartDate = LocalDate(2026, 10, 31), boughtDate = LocalDate(2026, 10, 31), isActive = false)
        val active = GasCylinder(id = "b", sizeKg = 9, usageStartDate = LocalDate(2026, 11, 30), boughtDate = LocalDate(2026, 11, 30), isActive = true)
        assertTrue(check(cylinders = listOf(old, active)).none { it.type == AlertType.GasLow })
        val late = check(cylinders = listOf(old, active), day = LocalDate(2026, 12, 27)).single { it.type == AlertType.GasLow }
        assertEquals("gas-b", late.id)
        assertEquals(AlertTarget.Gas, late.target)
    }

    @Test
    fun monthlySummaryInTheFirstWeekOnly() {
        val nov = listOf(e("2026-11-01", 100.0), e("2026-11-11", 200.0), e("2026-11-21", 300.0), e("2026-12-01", 400.0))
        val s = check(nov, day = LocalDate(2026, 12, 2)).single { it.type == AlertType.MonthlySummary }
        assertEquals("summary-2026-11", s.id)
        assertEquals("November summary", s.title)
        assertTrue(s.body.startsWith("Electricity 300 kWh"))
        assertTrue(check(nov, day = LocalDate(2026, 12, 8)).none { it.type == AlertType.MonthlySummary })
    }

    @Test
    fun quietHoursCrossMidnight() {
        val s = NotificationSettings() // 22:00–06:30
        assertTrue(s.isQuiet(23 * 60))
        assertTrue(s.isQuiet(3 * 60))
        assertFalse(s.isQuiet(6 * 60 + 30))
        assertFalse(s.isQuiet(12 * 60))
        assertFalse(NotificationSettings(quietStart = 0, quietEnd = 0).isQuiet(0))
    }

    @Test
    fun defaultsMatchThePrototype() {
        val s = NotificationSettings()
        assertEquals(4, s.onCount)
        assertFalse(s.isOn(AlertType.LogNudge))
        assertEquals("4 of 5 on · quiet 22:00–06:30", notificationSummary(s.onCount, s.quietStart, s.quietEnd))
    }

    @Test
    fun centreGroupsByDayWithTimeLabels() {
        val zone = TimeZone.UTC
        fun at(y: Int, m: Int, d: Int, h: Int, min: Int) = LocalDateTime(y, m, d, h, min).toInstant(zone).toEpochMilliseconds()
        fun a(id: String, millis: Long) = HkAlert(id, AlertType.Unusual, id, "", AlertTarget.Reports, millis)
        val nowMillis = at(2026, 12, 10, 20, 0)
        val groups = groupAlerts(
            listOf(a("old", at(2026, 11, 1, 9, 0)), a("today", at(2026, 12, 10, 18, 5)), a("tue", at(2026, 12, 8, 7, 0))),
            nowMillis, zone,
        )
        assertEquals(listOf("Today", "This week", "Earlier"), groups.map { it.label })
        assertEquals("18:05", groups[0].rows.single().second)
        assertEquals("Tue", groups[1].rows.single().second)
        assertEquals("1 Nov", groups[2].rows.single().second)
    }
}
