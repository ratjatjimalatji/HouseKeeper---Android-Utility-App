package de.yanneckreiss.mlkittutorial.reports.domain.util

import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import kotlinx.datetime.minus
import kotlinx.datetime.plus

/**
 * Custom period (prototype `#period`, spec "Custom period prediction"): expected use for any
 * dates ahead, at the household's recent rate. No weather adjustment and no cost until a tariff
 * exists, so nothing is claimed that the app doesn't know.
 */
enum class PeriodPreset(val label: String) {
    Next7("Next 7 days"),
    Next14("Next 14 days"),
    UntilMonthEnd("Until month-end"),
}

/** What the sheet is showing: a preset, or dates the user picked. */
sealed interface PeriodSelection {
    data class Preset(val preset: PeriodPreset) : PeriodSelection
    data class Dates(val start: LocalDate, val end: LocalDate) : PeriodSelection
}

/** The rate an estimate is built on, and what it's based on (shown under the figures). */
data class PeriodRate(
    val perDay: Double,
    /** Days the rate was measured over (readings), or null for gas (cylinders). */
    val measuredDays: Int?,
    /** Finished cylinders behind a gas rate, or null for readings. */
    val cylinders: Int?,
    val confidence: ReportConfidence?,
    /** Last day the reading rate covers (readings only). */
    val until: LocalDate? = null,
)

data class PeriodEstimate(
    val start: LocalDate,
    val end: LocalDate,
    /** Days in the period, both ends included. */
    val days: Int,
    /** perDay × days; null without a rate. */
    val use: Double?,
    val rate: PeriodRate?,
)

object PeriodEstimator {

    /** Dates for a preset, starting today. */
    fun rangeFor(preset: PeriodPreset, today: LocalDate): Pair<LocalDate, LocalDate> = when (preset) {
        PeriodPreset.Next7 -> today to today.plus(DatePeriod(days = 6))
        PeriodPreset.Next14 -> today to today.plus(DatePeriod(days = 13))
        PeriodPreset.UntilMonthEnd -> today to LocalDate(today.year, today.monthNumber, 1)
            .plus(DatePeriod(months = 1)).minus(DatePeriod(days = 1))
    }

    fun rangeFor(selection: PeriodSelection, today: LocalDate): Pair<LocalDate, LocalDate> = when (selection) {
        is PeriodSelection.Preset -> rangeFor(selection.preset, today)
        is PeriodSelection.Dates -> selection.start to selection.end
    }

    fun estimate(selection: PeriodSelection, today: LocalDate, rate: PeriodRate?): PeriodEstimate {
        val (start, end) = rangeFor(selection, today)
        val days = (start.daysUntil(end) + 1).coerceAtLeast(1)
        return PeriodEstimate(start, end, days, rate?.let { it.perDay * days }, rate)
    }
}
