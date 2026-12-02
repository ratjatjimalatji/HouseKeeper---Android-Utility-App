package de.yanneckreiss.mlkittutorial.reports.domain.util

import de.yanneckreiss.mlkittutorial.entry.data.local.Entry
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import kotlinx.datetime.plus
import kotlin.math.floor
import kotlin.math.roundToInt

/** Prototype `.hero`: under 3 days critical (danger), 7+ ok (success), otherwise electricity amber. */
enum class RunOutUrgency { Critical, Warning, Ok }

/** What the electricity hero can honestly say. */
sealed interface RunOutOutlook {
    /** Fewer than [RunOutCalculator.MIN_READINGS] readings on different days. */
    data class NeedsReadings(val have: Int, val need: Int = RunOutCalculator.MIN_READINGS) : RunOutOutlook

    data class Estimate(
        /** Units left today: the last reading minus the usage since it was taken (never below 0). */
        val unitsLeft: Double,
        val perDay: Double,
        val daysLeft: Double,
        /** When the last reading runs out at [perDay]; can be in the past if no one has logged since. */
        val emptyOn: LocalDate,
        val lastReadingOn: LocalDate,
        val urgency: RunOutUrgency,
    ) : RunOutOutlook {
        /** Lit segments of the 20-segment gauge: 14 days fills it, at least 1 stays lit (prototype). */
        val gaugeSegments: Int get() = (daysLeft / 14 * 20).roundToInt().coerceIn(1, 20)
    }
}

/**
 * Prepaid run-out from real readings (progress 1.2, spec 4.4 "Run-out prediction").
 *
 * - Needs 3 readings on different days (the first-run copy promises "after 3 readings").
 * - Only for a meter that counts down (units left). A meter that counts up isn't prepaid:
 *   [outlook] returns null and Home shows the plain meter row instead.
 * - Rate = usage over the most recent intervals adding up to at least a week (all of them if
 *   there's less), skipping top-ups ([DailyUsageCalculator.intervals]).
 * - Units left today = last reading − rate × days since it; nothing is invented between readings.
 */
object RunOutCalculator {

    const val MIN_READINGS = 3
    private const val RATE_WINDOW_DAYS = 7

    fun outlook(readings: List<Entry>, today: LocalDate): RunOutOutlook? {
        val byDay = DailyUsageCalculator.dailyReadings(readings)
        if (byDay.size < MIN_READINGS) return RunOutOutlook.NeedsReadings(byDay.size)
        if (!DailyUsageCalculator.countsDown(byDay)) return null

        val rate = recentRate(DailyUsageCalculator.intervals(readings)) ?: return null
        val (lastDate, lastValue) = byDay.last()
        val daysSince = lastDate.daysUntil(today).coerceAtLeast(0)
        val left = (lastValue - rate * daysSince).coerceAtLeast(0.0)
        val daysLeft = left / rate
        return RunOutOutlook.Estimate(
            unitsLeft = left,
            perDay = rate,
            daysLeft = daysLeft,
            emptyOn = lastDate.plus(DatePeriod(days = floor(lastValue / rate).toInt())),
            lastReadingOn = lastDate,
            urgency = urgencyFor(daysLeft),
        )
    }

    fun urgencyFor(daysLeft: Double): RunOutUrgency = when {
        daysLeft < 3 -> RunOutUrgency.Critical
        daysLeft >= 7 -> RunOutUrgency.Ok
        else -> RunOutUrgency.Warning
    }

    /** Units a day over [days] days ending [until]: the newest intervals covering at least a week. */
    data class RecentRate(val perDay: Double, val days: Int, val until: LocalDate)

    /** Total used ÷ total days over the newest intervals covering at least a week. */
    fun rateWindow(readings: List<Entry>): RecentRate? = recentWindow(DailyUsageCalculator.intervals(readings))

    internal fun recentRate(intervals: List<DailyUsageCalculator.Interval>): Double? = recentWindow(intervals)?.perDay

    private fun recentWindow(intervals: List<DailyUsageCalculator.Interval>): RecentRate? {
        val until = intervals.lastOrNull()?.end ?: return null
        var used = 0.0
        var days = 0
        for (iv in intervals.asReversed()) {
            val d = iv.start.daysUntil(iv.end)
            used += iv.rate * d
            days += d
            if (days >= RATE_WINDOW_DAYS) break
        }
        return if (days > 0 && used > 0) RecentRate(used / days, days, until) else null
    }
}
