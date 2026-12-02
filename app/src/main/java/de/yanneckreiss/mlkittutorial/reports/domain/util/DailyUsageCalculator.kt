package de.yanneckreiss.mlkittutorial.reports.domain.util

import de.yanneckreiss.mlkittutorial.entry.data.local.Entry
import de.yanneckreiss.mlkittutorial.entry.domain.util.AnomalyDetector
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import kotlinx.datetime.plus
import kotlin.math.pow
import kotlin.math.sqrt

/** What a single day's bar shows. */
enum class DayKind {
    /** Measured: covered by two real readings. */
    Normal,

    /** Measured, and the reading interval was a spike (same thresholds as [AnomalyDetector]). */
    Anomaly,

    /** A future day this month, estimated from the measured average. */
    Projected,

    /** No pair of readings covers this day. No bar, never an invented value. */
    NoData,
}

data class DailyUsageDay(val date: LocalDate, val value: Double?, val kind: DayKind)

data class DailyUsage(
    val days: List<DailyUsageDay>,
    /** Average of the measured days, or null when there are none. */
    val averagePerDay: Double?,
) {
    val measuredDays: Int get() = days.count { it.kind == DayKind.Normal || it.kind == DayKind.Anomaly }
    val hasEnoughData: Boolean get() = measuredDays > 0
}

/**
 * Turns meter readings into one honest value per day for the daily-usage bar chart
 * (design-system.html › Charts: grey normal, gas-red anomaly, hatched projected).
 *
 * Usage between two readings on different dates is the meter change divided evenly over the
 * days between them. This uses the meter readings themselves, because the stored
 * "units since last visit" / "days elapsed" fields aren't reliable (manual saves always store
 * 1 day). Days not covered by a pair of readings get no value.
 *
 * Meter direction isn't recorded yet (meter setup, spec §5). If most changes go down, the meter
 * counts down (prepaid units left) and a rise is a top-up; otherwise it counts up and a fall is
 * a reset. Either way the odd interval is skipped, never charted as usage.
 */
object DailyUsageCalculator {

    fun calculate(
        readings: List<Entry>,
        year: Int,
        month: Int,
        today: LocalDate,
    ): DailyUsage {
        val intervals = intervals(readings)
        val stats = rateStats(intervals.map { it.rate })

        val first = LocalDate(year, month, 1)
        val daysInMonth = first.daysUntil(first.plus(DatePeriod(months = 1)))
        val measured = mutableMapOf<LocalDate, Pair<Double, Boolean>>()
        intervals.forEach { iv ->
            val spike = stats != null && AnomalyDetector.isSpike(iv.rate, stats.first, stats.second)
            var d = iv.start.plus(DatePeriod(days = 1))
            while (d <= iv.end) {
                if (d.year == year && d.monthNumber == month) measured[d] = iv.rate to spike
                d = d.plus(DatePeriod(days = 1))
            }
        }

        val measuredValues = measured.values.map { it.first }
        val average = measuredValues.takeIf { it.isNotEmpty() }?.average()

        val days = (0 until daysInMonth).map { offset ->
            val date = first.plus(DatePeriod(days = offset))
            val m = measured[date]
            when {
                m != null -> DailyUsageDay(date, m.first, if (m.second) DayKind.Anomaly else DayKind.Normal)
                date > today && average != null -> DailyUsageDay(date, average, DayKind.Projected)
                else -> DailyUsageDay(date, null, DayKind.NoData)
            }
        }
        return DailyUsage(days, average)
    }

    internal data class Interval(val start: LocalDate, val end: LocalDate, val rate: Double)

    /** One value per date, oldest first; the last reading of a day wins. Unparseable dates are dropped. */
    internal fun dailyReadings(readings: List<Entry>): List<Pair<LocalDate, Double>> = readings
        .mapNotNull { e -> runCatching { LocalDate.parse(e.date) }.getOrNull()?.let { it to e } }
        .sortedWith(compareBy({ it.first }, { it.second.timestamp }, { it.second.id }))
        .associate { it.first to it.second.meterReading } // later entries on a day overwrite earlier
        .toList()

    /** True when most changes go down (a prepaid meter counting units left). */
    internal fun countsDown(byDay: List<Pair<LocalDate, Double>>): Boolean {
        val pairs = byDay.zipWithNext()
        return pairs.count { (a, b) -> b.second < a.second } > pairs.count { (a, b) -> b.second > a.second }
    }

    /** Usage intervals between consecutive readings on different dates (last reading of a day wins). */
    internal fun intervals(readings: List<Entry>): List<Interval> {
        val byDay = dailyReadings(readings)
        if (byDay.size < 2) return emptyList()
        val countsDown = countsDown(byDay)
        return byDay.zipWithNext().mapNotNull { (a, b) ->
            val days = a.first.daysUntil(b.first)
            val used = if (countsDown) a.second - b.second else b.second - a.second
            if (days <= 0 || used < 0) null else Interval(a.first, b.first, used / days)
        }
    }

    /** Mean and standard deviation of interval rates; null with fewer than 3 intervals. */
    private fun rateStats(rates: List<Double>): Pair<Double, Double>? {
        if (rates.size < 3) return null
        val mean = rates.average()
        val sd = sqrt(rates.map { (it - mean).pow(2) }.average())
        return mean to sd
    }
}
