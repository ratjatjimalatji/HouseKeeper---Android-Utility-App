package de.yanneckreiss.mlkittutorial.reports.domain.util

import de.yanneckreiss.mlkittutorial.entry.data.local.Entry
import kotlinx.datetime.LocalDate

enum class ReportConfidence { Low, Medium, High }

/**
 * The figures behind Reports' stat grid, all derived from real readings via [DailyUsage].
 * Every estimate is null when there isn't enough data, so the UI shows "—" instead of a
 * made-up number (design › Charts & stats, spec "Confidence indicator").
 */
data class ReportStats(
    /** Readings dated in this month (distinct days). */
    val readingsInMonth: Int,
    val lastReading: LocalDate?,
    val averagePerDay: Double?,
    /** Average × 7. Only for the current month. */
    val next7Days: Double?,
    /** Measured days + average for the days without a value. */
    val monthUse: Double?,
    /** True when [monthUse] includes estimated days (future or not covered by readings). */
    val monthUseIsEstimate: Boolean,
    /** % change of [monthUse] against the previous month's, when both have enough data. */
    val changeVsPrevious: Double?,
    val confidence: ReportConfidence?,
) {
    val hasEnoughData: Boolean get() = confidence != null
}

object ReportStatsCalculator {

    /** Below this many readings in the month, no estimate is shown (prototype: "Needs 3 readings"). */
    const val MIN_READINGS = 3

    /** Confidence by readings this month: 3–5 low, 6–9 medium, 10+ high. */
    fun confidenceFor(readings: Int): ReportConfidence? = when {
        readings < MIN_READINGS -> null
        readings < 6 -> ReportConfidence.Low
        readings < 10 -> ReportConfidence.Medium
        else -> ReportConfidence.High
    }

    fun calculate(
        readings: List<Entry>,
        year: Int,
        month: Int,
        today: LocalDate,
        isCurrentMonth: Boolean,
    ): ReportStats {
        val usage = DailyUsageCalculator.calculate(readings, year, month, today)
        val days = readingDays(readings).filter { it.year == year && it.monthNumber == month }
        val confidence = confidenceFor(days.size)?.takeIf { usage.averagePerDay != null }
        val monthUse = if (confidence != null) monthUse(usage) else null

        val prevYear = if (month == 1) year - 1 else year
        val prevMonth = if (month == 1) 12 else month - 1
        val prevUsage = DailyUsageCalculator.calculate(readings, prevYear, prevMonth, today)
        val prevDays = readingDays(readings).count { it.year == prevYear && it.monthNumber == prevMonth }
        val prevUse = if (confidenceFor(prevDays) != null && prevUsage.averagePerDay != null) monthUse(prevUsage) else null
        val change = if (monthUse != null && prevUse != null && prevUse > 0) (monthUse - prevUse) / prevUse * 100 else null

        return ReportStats(
            readingsInMonth = days.size,
            lastReading = days.maxOrNull(),
            averagePerDay = usage.averagePerDay?.takeIf { confidence != null },
            next7Days = if (confidence != null && isCurrentMonth) usage.averagePerDay!! * 7 else null,
            monthUse = monthUse,
            monthUseIsEstimate = monthUse != null && usage.days.any { it.kind == DayKind.Projected || it.kind == DayKind.NoData },
            changeVsPrevious = change,
            confidence = confidence,
        )
    }

    private fun monthUse(usage: DailyUsage): Double {
        val avg = usage.averagePerDay ?: return 0.0
        return usage.days.sumOf { d ->
            when (d.kind) {
                DayKind.Normal, DayKind.Anomaly -> d.value ?: 0.0
                DayKind.Projected, DayKind.NoData -> avg
            }
        }
    }

    private fun readingDays(readings: List<Entry>): Set<LocalDate> =
        readings.mapNotNull { runCatching { LocalDate.parse(it.date) }.getOrNull() }.toSet()
}
