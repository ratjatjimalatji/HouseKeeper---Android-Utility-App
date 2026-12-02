package de.yanneckreiss.mlkittutorial.history

import de.yanneckreiss.mlkittutorial.entry.data.local.Entry
import de.yanneckreiss.mlkittutorial.entry.data.local.UtilityType
import de.yanneckreiss.mlkittutorial.home.shortDate
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import java.time.format.TextStyle
import java.util.Locale

/** One row of the history list (prototype `readingRow`). */
data class HistoryRow(val id: Int, val value: Double, val whenText: String)

data class ReadingHistoryUiState(
    val loading: Boolean = true,
    val utility: UtilityType = UtilityType.ELECTRICITY,
    val rows: List<HistoryRow> = emptyList(),
)

/** Utilities the history switch offers (prototype: Electricity / Water; gas has its own tracker). */
val HistoryUtilities = listOf(UtilityType.ELECTRICITY, UtilityType.WATER)

/**
 * Prototype times: "Today 16:40", "Yesterday 19:05", "Mon 26 Nov", and the year when it isn't
 * this year ("Mon 26 Nov 2025"). The time is shown only when the app recorded one.
 */
fun historyWhen(date: LocalDate, timestampMillis: Long?, today: LocalDate, zone: TimeZone): String {
    val time = timestampMillis
        ?.let { Instant.fromEpochMilliseconds(it).toLocalDateTime(zone) }
        ?.takeIf { it.date == date }
        ?.let { " %02d:%02d".format(it.hour, it.minute) }
        .orEmpty()
    val days = today.toEpochDays() - date.toEpochDays()
    return when {
        days == 0 -> "Today$time"
        days == 1 -> "Yesterday$time"
        else -> buildString {
            append(date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.ENGLISH)).append(' ').append(shortDate(date))
            if (date.year != today.year) append(' ').append(date.year)
        }
    }
}

/** Pure, so it's unit-tested: this utility's readings, newest first. */
internal fun buildHistoryRows(entries: List<Entry>, utility: UtilityType, today: LocalDate, zone: TimeZone): List<HistoryRow> {
    fun Entry.day(): LocalDate? = runCatching { LocalDate.parse(date) }.getOrNull()
    return entries
        .mapNotNull { e -> e.day()?.takeIf { e.detectedUtilityType == utility }?.let { it to e } }
        .sortedWith(compareByDescending<Pair<LocalDate, Entry>> { it.first }.thenByDescending { it.second.timestamp.toLongOrNull() ?: 0L }.thenByDescending { it.second.id })
        .map { (day, e) -> HistoryRow(e.id, e.meterReading, historyWhen(day, e.timestamp.toLongOrNull(), today, zone)) }
}
