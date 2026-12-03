package de.yanneckreiss.mlkittutorial.manual

import de.yanneckreiss.mlkittutorial.entry.data.local.Entry
import de.yanneckreiss.mlkittutorial.entry.data.local.UtilityType
import de.yanneckreiss.mlkittutorial.history.historyWhen
import de.yanneckreiss.mlkittutorial.home.formatMeter
import de.yanneckreiss.mlkittutorial.home.shortDate
import de.yanneckreiss.mlkittutorial.reports.domain.util.DailyUsageCalculator
import de.yanneckreiss.mlkittutorial.ui.components.HkFieldStatus
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.daysUntil
import kotlinx.datetime.toLocalDateTime
import java.time.temporal.IsoFields
import kotlin.math.abs

/** Utilities you can type a reading for (prototype `#manual` segmented control). */
val ManualUtilities = listOf(UtilityType.ELECTRICITY, UtilityType.WATER)

/** Which way the meter moves as you use it. Prepaid electricity counts down. */
enum class MeterDirection { Up, Down, Unknown }

/** The reading the new one is compared with. */
data class PreviousReading(val value: Double, val date: LocalDate, val millis: Long?)

/** Sense check under the field (prototype `updateManual`). */
data class ManualCheck(
    val status: HkFieldStatus,
    val message: String?,
    val canSave: Boolean,
) {
    /** Something looks off but it's still allowed: the button says "Save anyway". */
    val saveAnyway: Boolean get() = canSave && status == HkFieldStatus.Warning
}

private fun Entry.day(): LocalDate? = runCatching { LocalDate.parse(date) }.getOrNull()
private fun Entry.millis(): Long? = timestamp.toLongOrNull()

/**
 * Water always counts up. Electricity is inferred from the readings by majority (memory.md);
 * with fewer than 2 reading days nobody can tell yet.
 */
internal fun meterDirection(utility: UtilityType, readings: List<Entry>): MeterDirection {
    if (utility == UtilityType.WATER) return MeterDirection.Up
    val byDay = DailyUsageCalculator.dailyReadings(readings)
    if (byDay.size < 2) return MeterDirection.Unknown
    return if (DailyUsageCalculator.countsDown(byDay)) MeterDirection.Down else MeterDirection.Up
}

/** Latest reading taken at or before [atMillis] (so a back-dated reading compares with the one before it). */
internal fun previousReading(readings: List<Entry>, atMillis: Long, zone: TimeZone): PreviousReading? {
    val atDay = Instant.fromEpochMilliseconds(atMillis).toLocalDateTime(zone).date
    return readings
        .mapNotNull { e -> e.day()?.let { d -> Triple(e, d, e.millis()) } }
        .filter { (_, d, ms) -> if (ms != null) ms <= atMillis else d <= atDay }
        .maxWithOrNull(compareBy<Triple<Entry, LocalDate, Long?>> { it.second }.thenBy { it.third ?: 0L })
        ?.let { (e, d, ms) -> PreviousReading(e.meterReading, d, ms) }
}

/** "today" / "yesterday" / "28 Oct", for "since …". */
internal fun sinceWhen(date: LocalDate, at: LocalDate): String = when (date.daysUntil(at)) {
    0 -> "today"
    1 -> "yesterday"
    else -> shortDate(date)
}

/**
 * Live sense check while typing. Readings can always be saved when they're numbers (the person
 * is looking at the meter; we might be wrong). Usage that is more than 3× the recent daily rate
 * over the days since the last reading counts as "far above normal".
 */
internal fun senseCheck(
    text: String,
    utility: UtilityType,
    previous: PreviousReading?,
    direction: MeterDirection,
    perDay: Double?,
    atDay: LocalDate,
    today: LocalDate,
    zone: TimeZone,
): ManualCheck {
    val unit = utility.defaultUnit
    val trimmed = text.trim().replace(',', '.').replace(" ", "")
    if (trimmed.isEmpty()) {
        val help = previous?.let { "Last: ${formatMeter(it.value)} $unit · ${historyWhen(it.date, it.millis, today, zone)}" }
            ?: "Your first ${utility.displayName.lowercase()} reading. Type the number on the meter."
        return ManualCheck(HkFieldStatus.None, help, canSave = false)
    }
    val v = trimmed.toDoubleOrNull()?.takeIf { it.isFinite() }
        ?: return ManualCheck(HkFieldStatus.Error, "Numbers only, e.g. ${previous?.let { plain(it.value) } ?: "3733.4"}", canSave = false)
    if (v < 0) return ManualCheck(HkFieldStatus.Error, "A meter reading can't be below 0", canSave = false)
    previous ?: return ManualCheck(HkFieldStatus.None, "Your first ${utility.displayName.lowercase()} reading.", canSave = true)

    val delta = v - previous.value
    val since = sinceWhen(previous.date, atDay)
    if (direction == MeterDirection.Up && delta < 0) {
        return ManualCheck(
            HkFieldStatus.Warning,
            "Lower than ${formatMeter(previous.value)}. This meter counts up, so check the digits. You can still save.",
            canSave = true,
        )
    }
    if (direction == MeterDirection.Down && delta > 0) {
        return ManualCheck(
            HkFieldStatus.Warning,
            "Higher than ${formatMeter(previous.value)}. If you topped up, log a top-up instead. You can still save.",
            canSave = true,
        )
    }
    if (delta == 0.0) return ManualCheck(HkFieldStatus.None, "Same as the reading from $since.", canSave = true)

    val used = abs(delta)
    val days = previous.date.daysUntil(atDay).coerceAtLeast(1)
    if (perDay != null && perDay > 0 && used > 3 * perDay * days) {
        return ManualCheck(
            HkFieldStatus.Warning,
            "That's ${formatMeter(used)} $unit since last time, far above normal. Check the digits.",
            canSave = true,
        )
    }
    val change = when (direction) {
        MeterDirection.Down -> "${formatMeter(used)} $unit used"
        else -> (if (delta > 0) "+" else "−") + "${formatMeter(used)} $unit"
    }
    return ManualCheck(HkFieldStatus.Success, "$change since $since. Looks normal.", canSave = true)
}

/** "3733.4" without grouping, for the example in the error message. */
private fun plain(v: Double): String = formatMeter(v).replace(" ", "")

/** Value to save, or null while the text isn't a number ≥ 0. */
internal fun parseReading(text: String): Double? =
    text.trim().replace(',', '.').replace(" ", "").toDoubleOrNull()?.takeIf { it.isFinite() && it >= 0 }

/**
 * The stored reading. Fields the old screens filled with made-up weather are left at 0;
 * the change since the previous reading is real.
 */
internal fun manualEntry(
    utility: UtilityType,
    value: Double,
    atMillis: Long,
    zone: TimeZone,
    previous: PreviousReading?,
): Entry {
    val at = Instant.fromEpochMilliseconds(atMillis).toLocalDateTime(zone)
    return Entry(
        timestamp = atMillis.toString(),
        date = at.date.toString(),
        weekNumber = java.time.LocalDate.of(at.year, at.monthNumber, at.dayOfMonth).get(IsoFields.WEEK_OF_WEEK_BASED_YEAR),
        monthKey = at.monthNumber.toString(),
        meterReading = value,
        previousReadingValue = previous?.value ?: 0.0,
        unitsConsumedSinceLastVisit = previous?.let { abs(value - it.value) } ?: 0.0,
        daysElapsedSinceLastReading = previous?.date?.daysUntil(at.date)?.coerceAtLeast(0) ?: 0,
        description = "[${utility.displayName}] [Actual] ${utility.displayName} Manual Entry",
    )
}

/** Caption of the When row: "Now · today 18:42", or the chosen time ("Yesterday 07:10"). */
internal fun whenCaption(atMillis: Long?, nowMillis: Long, today: LocalDate, zone: TimeZone): String {
    val t = Instant.fromEpochMilliseconds(atMillis ?: nowMillis).toLocalDateTime(zone)
    val label = historyWhen(t.date, atMillis ?: nowMillis, today, zone).let {
        // historyWhen drops the time for older days; the When row always shows it.
        if (t.date.daysUntil(today) >= 2) "$it, %02d:%02d".format(t.hour, t.minute) else it
    }
    return if (atMillis == null) "Now · ${label.replaceFirstChar { it.lowercase() }}" else label
}
