package de.yanneckreiss.mlkittutorial.history

import de.yanneckreiss.mlkittutorial.entry.data.local.Entry
import de.yanneckreiss.mlkittutorial.entry.data.local.UtilityType
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import org.junit.Assert.assertEquals
import org.junit.Test

/** Reading history (progress 2.10): prototype times and newest-first rows per utility. */
class ReadingHistoryTest {

    private val zone = TimeZone.of("Africa/Johannesburg")
    private val today = LocalDate(2026, 11, 28)
    private fun millis(d: LocalDate, h: Int, m: Int) = LocalDateTime(d.year, d.monthNumber, d.dayOfMonth, h, m).toInstant(zone).toEpochMilliseconds()

    @Test
    fun timesMatchThePrototype() {
        assertEquals("Today 16:40", historyWhen(today, millis(today, 16, 40), today, zone))
        val yesterday = LocalDate(2026, 11, 27)
        assertEquals("Yesterday 19:05", historyWhen(yesterday, millis(yesterday, 19, 5), today, zone))
        assertEquals("Today", historyWhen(today, null, today, zone))
        assertEquals("Thu 26 Nov", historyWhen(LocalDate(2026, 11, 26), null, today, zone))
        assertEquals("Wed 26 Nov 2025", historyWhen(LocalDate(2025, 11, 26), null, today, zone))
        // A timestamp from another day than the entry's date isn't shown as its time.
        assertEquals("Today", historyWhen(today, millis(LocalDate(2026, 11, 20), 9, 0), today, zone))
    }

    @Test
    fun rowsAreOneUtilityNewestFirst() {
        val entries = listOf(
            Entry(id = 1, date = "2026-11-20", meterReading = 100.0, description = "[Electricity]"),
            Entry(id = 2, date = "2026-11-28", meterReading = 90.0, description = "[Electricity]", timestamp = millis(today, 8, 0).toString()),
            Entry(id = 3, date = "2026-11-28", meterReading = 88.0, description = "[Electricity]", timestamp = millis(today, 18, 0).toString()),
            Entry(id = 4, date = "2026-11-25", meterReading = 5.0, description = "Water [L]"),
            Entry(id = 5, date = "not a date", meterReading = 1.0, description = "[Electricity]"),
        )
        val rows = buildHistoryRows(entries, UtilityType.ELECTRICITY, today, zone)
        assertEquals(listOf(3, 2, 1), rows.map { it.id })
        assertEquals("Today 18:00", rows.first().whenText)
        assertEquals(listOf(4), buildHistoryRows(entries, UtilityType.WATER, today, zone).map { it.id })
    }

    @Test
    fun deleteMessageKeepsDateCapitals() {
        assertEquals(
            "3 733.4 kWh from today 16:40 will be removed. This can't be undone.",
            deleteMessage(HistoryRow(1, 3733.4, "Today 16:40"), "kWh"),
        )
        assertEquals(
            "3 732.8 kWh from Wed 28 Oct will be removed. This can't be undone.",
            deleteMessage(HistoryRow(2, 3732.8, "Wed 28 Oct"), "kWh"),
        )
    }
}
