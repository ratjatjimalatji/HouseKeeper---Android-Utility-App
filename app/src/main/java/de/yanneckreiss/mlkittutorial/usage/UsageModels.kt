package de.yanneckreiss.mlkittutorial.usage

import de.yanneckreiss.mlkittutorial.entry.data.local.Entry
import de.yanneckreiss.mlkittutorial.entry.data.local.UtilityType
import de.yanneckreiss.mlkittutorial.home.relativeWhen
import de.yanneckreiss.mlkittutorial.reports.domain.model.MonthOption
import de.yanneckreiss.mlkittutorial.reports.domain.util.DailyUsage
import de.yanneckreiss.mlkittutorial.reports.domain.util.DailyUsageCalculator
import de.yanneckreiss.mlkittutorial.reports.domain.util.DayKind
import de.yanneckreiss.mlkittutorial.reports.domain.util.ReportStats
import de.yanneckreiss.mlkittutorial.reports.domain.util.ReportStatsCalculator
import de.yanneckreiss.mlkittutorial.reports.domain.util.RunOutCalculator
import de.yanneckreiss.mlkittutorial.reports.domain.util.RunOutOutlook
import de.yanneckreiss.mlkittutorial.topup.data.TopUp
import kotlinx.datetime.LocalDate
import java.time.Month
import java.time.format.TextStyle
import java.util.Locale

/** What sits at the top of the Usage screen (prototype `#usageE` / `#usageW` / `#eUsage`). */
sealed interface UsageTop {
    /** Prepaid electricity: the run-out hero. */
    data class RunOut(val estimate: RunOutOutlook.Estimate) : UsageTop

    /** Fewer than 3 readings on different days. */
    data class NeedsReadings(val needs: RunOutOutlook.NeedsReadings) : UsageTop

    /** Water, or electricity on a meter that counts up: per-day and this-month stats. */
    data class Stats(val recent: RunOutCalculator.RecentRate?, val month: ReportStats) : UsageTop
}

/** The highest red bar this month, explained under the chart. */
data class UsageAnomaly(val date: LocalDate, val value: Double, val average: Double) {
    val percentAbove: Int get() = ((value / average - 1) * 100).toInt()
}

data class UsageReading(val value: Double, val whenText: String)

data class UsageUiState(
    val loading: Boolean = true,
    val utility: UtilityType = UtilityType.ELECTRICITY,
    val today: LocalDate? = null,
    val top: UsageTop? = null,
    val month: MonthOption? = null,
    val dailyUsage: DailyUsage? = null,
    val anomaly: UsageAnomaly? = null,
    val latest: List<UsageReading> = emptyList(),
    val lastReadingOn: LocalDate? = null,
)

internal fun currentMonthOption(today: LocalDate): MonthOption {
    val name = Month.of(today.monthNumber).getDisplayName(TextStyle.FULL, Locale.ENGLISH)
    return MonthOption(
        monthKey = "${today.year}-${today.monthNumber.toString().padStart(2, '0')}",
        displayName = "$name ${today.year}",
        year = today.year,
        month = today.monthNumber,
        isCurrentMonth = true,
    )
}

/** Pure, so it's unit-tested. Only this utility's real readings count. */
internal fun buildUsageState(
    entries: List<Entry>,
    utility: UtilityType,
    today: LocalDate,
    nowMillis: Long,
    topUps: List<TopUp> = emptyList(),
): UsageUiState {
    fun Entry.day(): LocalDate? = runCatching { LocalDate.parse(date) }.getOrNull()
    fun Entry.millis(): Long? = timestamp.toLongOrNull()
    fun Entry.sortKey() = (day()?.toEpochDays()?.toLong() ?: 0L) * 100_000_000L + ((millis() ?: 0L) % 86_400_000L)

    val readings = entries.filter { it.detectedUtilityType == utility && it.day() != null }
    val month = currentMonthOption(today)
    val readingDays = DailyUsageCalculator.dailyReadings(readings).size

    val outlook = if (utility == UtilityType.ELECTRICITY) RunOutCalculator.outlook(readings, today, topUps) else null
    val top = when {
        readingDays < RunOutCalculator.MIN_READINGS -> UsageTop.NeedsReadings(RunOutOutlook.NeedsReadings(readingDays))
        outlook is RunOutOutlook.Estimate -> UsageTop.RunOut(outlook)
        else -> UsageTop.Stats(
            RunOutCalculator.rateWindow(readings),
            ReportStatsCalculator.calculate(readings, today.year, today.monthNumber, today, isCurrentMonth = true),
        )
    }

    val daily = DailyUsageCalculator.calculate(readings, today.year, today.monthNumber, today)
    val anomaly = daily.averagePerDay?.let { avg ->
        daily.days.filter { it.kind == DayKind.Anomaly && it.value != null }
            .maxWithOrNull(compareBy({ it.value }, { it.date }))
            ?.let { UsageAnomaly(it.date, it.value!!, avg) }
    }

    val latest = readings.sortedByDescending { it.sortKey() }.take(3).map {
        UsageReading(it.meterReading, relativeWhen(it.day()!!, it.millis(), today, nowMillis))
    }

    return UsageUiState(
        loading = false,
        utility = utility,
        today = today,
        top = top,
        month = month,
        dailyUsage = daily,
        anomaly = anomaly,
        latest = latest,
        lastReadingOn = readings.maxOfOrNull { it.day()!! },
    )
}
