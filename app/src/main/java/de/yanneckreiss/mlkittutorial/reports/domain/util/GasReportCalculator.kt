package de.yanneckreiss.mlkittutorial.reports.domain.util

import de.yanneckreiss.mlkittutorial.gas.model.GasCylinder
import de.yanneckreiss.mlkittutorial.gas.model.GasProjection
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import kotlinx.datetime.plus

/**
 * Reports figures for gas, from cylinder swaps (prototype `#reports` › Gas: "Estimated from
 * cylinder swaps. Gas use is spread evenly between swaps, so daily changes aren't shown.").
 * Every estimate is null without at least one finished cylinder of known length.
 */
data class GasReport(
    /** Finished cylinders whose length is known (finished date, or the next start). */
    val finishedCylinders: Int,
    /** The household's kg/day (average over finished cylinders). */
    val kgPerDay: Double?,
    val confidence: ReportConfidence?,
    /** Average kg/day over the days in the month a cylinder was in use. */
    val perDay: Double?,
    /** [kgPerDay] × 7, current month only. */
    val next7Days: Double?,
    /** kg used on days a cylinder covered, plus [kgPerDay] for the rest of the current month. */
    val monthUse: Double?,
    val monthUseIsEstimate: Boolean,
    /** One bar per day: the kg/day of the cylinder in use (spread evenly), hatched ahead. */
    val daily: DailyUsage = DailyUsage(emptyList(), null),
) {
    val hasEnoughData: Boolean get() = confidence != null
}

object GasReportCalculator {

    /** Confidence by finished cylinders: 1–2 low, 3–5 medium, 6+ high (prototype: 2 swaps → low). */
    fun confidenceFor(finishedCylinders: Int): ReportConfidence? = when {
        finishedCylinders < 1 -> null
        finishedCylinders < 3 -> ReportConfidence.Low
        finishedCylinders < 6 -> ReportConfidence.Medium
        else -> ReportConfidence.High
    }

    /** Finished cylinders whose length is known, with their kg/day. */
    internal fun finishedRates(cylinders: List<GasCylinder>): List<Triple<GasCylinder, LocalDate, Double>> {
        val all = cylinders.distinctBy { it.id }
        return all.filter { !it.isActive }.mapNotNull { c ->
            val end = GasProjection.endOf(c, all) ?: return@mapNotNull null
            val days = c.usageStartDate.daysUntil(end)
            if (days > 0) Triple(c, end, c.sizeKg.toDouble() / days) else null
        }
    }

    fun calculate(
        cylinders: List<GasCylinder>,
        year: Int,
        month: Int,
        today: LocalDate,
        isCurrentMonth: Boolean,
    ): GasReport {
        val finished = finishedRates(cylinders)
        val confidence = confidenceFor(finished.size)
        val rate = GasProjection.kgPerDay(cylinders)
        if (confidence == null || rate == null) {
            return GasReport(finished.size, rate, null, null, null, null, false)
        }
        val active = cylinders.firstOrNull { it.isActive }

        // kg/day on a given day: the cylinder in use that day (finished: its own rate; active: the average).
        fun kgOn(day: LocalDate): Double? {
            finished.firstOrNull { (c, end, _) -> day >= c.usageStartDate && day < end }?.let { return it.third }
            if (active != null && day >= active.usageStartDate && day <= today) return rate
            return null
        }

        val first = LocalDate(year, month, 1)
        val nextMonth = first.plus(DatePeriod(months = 1))
        var measured = 0.0
        var covered = 0
        var future = 0.0
        val days = mutableListOf<DailyUsageDay>()
        var day = first
        while (day < nextMonth) {
            if (day <= today) {
                val kg = kgOn(day)
                kg?.let { measured += it; covered++ }
                days += DailyUsageDay(day, kg, if (kg != null) DayKind.Normal else DayKind.NoData)
            } else if (isCurrentMonth && active != null) {
                future += rate
                days += DailyUsageDay(day, rate, DayKind.Projected)
            } else {
                days += DailyUsageDay(day, null, DayKind.NoData)
            }
            day = day.plus(DatePeriod(days = 1))
        }
        val hasAny = covered > 0 || future > 0
        return GasReport(
            finishedCylinders = finished.size,
            kgPerDay = rate,
            confidence = confidence,
            perDay = if (covered > 0) measured / covered else null,
            next7Days = if (isCurrentMonth && active != null) rate * 7 else null,
            monthUse = if (hasAny) measured + future else null,
            monthUseIsEstimate = future > 0,
            daily = DailyUsage(days, if (covered > 0) measured / covered else null),
        )
    }
}
