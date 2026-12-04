package de.yanneckreiss.mlkittutorial.home

import de.yanneckreiss.mlkittutorial.tariff.MonthCost
import de.yanneckreiss.mlkittutorial.entry.data.local.Entry
import de.yanneckreiss.mlkittutorial.entry.data.local.UtilityType
import de.yanneckreiss.mlkittutorial.gas.model.GasCylinder
import de.yanneckreiss.mlkittutorial.gas.model.GasLevelProjection
import de.yanneckreiss.mlkittutorial.reports.domain.util.RunOutOutlook
import kotlinx.datetime.LocalDate
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.time.Month
import java.time.format.TextStyle
import java.util.Locale

/** The latest reading for a utility, plus its recent daily rate if two readings allow one. */
data class MeterSummary(
    val utility: UtilityType,
    val lastReading: Entry,
    val lastLogged: String,
    /** Units per day over the newest week of readings ([RunOutCalculator.rateWindow]); null without usage. */
    val perDay: Double?,
)

data class GasSummary(
    val cylinder: GasCylinder,
    val projection: GasLevelProjection,
)

/** A reading ("You logged 3 732.8 kWh") or a top-up ("You topped up 120.0 kWh", [value] = units). */
data class ActivityItem(
    val utility: UtilityType,
    val value: Double,
    val whenText: String,
    val isTopUp: Boolean = false,
    val amountRand: Double? = null,
)

data class HomeUiState(
    val loading: Boolean = true,
    val electricity: MeterSummary? = null,
    /** Prepaid run-out hero (1.2); null when there are no electricity readings or the meter counts up. */
    val electricityRunOut: RunOutOutlook? = null,
    val water: MeterSummary? = null,
    val gas: GasSummary? = null,
    val recent: List<ActivityItem> = emptyList(),
    val today: LocalDate? = null,
    /** Month cost row (1.4); null until a tariff and enough readings allow one. */
    val monthCost: MonthCost? = null,
) {
    /** Nothing logged at all: show the first-run invitation (prototype `#eHome`). */
    val isFirstRun: Boolean get() = !loading && electricity == null && water == null && gas == null
}

/**
 * "Just now", "12 min ago", "3 h ago", "Yesterday", "3 days ago", or "12 Nov" after a week.
 * [timestampMillis] is used when known (readings saved by the app); otherwise only the date.
 */
fun relativeWhen(date: LocalDate, timestampMillis: Long?, today: LocalDate, nowMillis: Long): String {
    if (timestampMillis != null && date == today) {
        val minutes = ((nowMillis - timestampMillis) / 60_000).coerceAtLeast(0)
        return when {
            minutes < 2 -> "Just now"
            minutes < 60 -> "$minutes min ago"
            else -> "${minutes / 60} h ago"
        }
    }
    val days = date.toEpochDays().let { today.toEpochDays() - it }
    return when {
        days <= 0 -> "Today"
        days == 1 -> "Yesterday"
        days < 7 -> "$days days ago"
        else -> shortDate(date)
    }
}

fun shortDate(date: LocalDate): String =
    "${date.dayOfMonth} ${Month.of(date.monthNumber).getDisplayName(TextStyle.SHORT, Locale.ENGLISH)}"

/** Meter numbers as in the prototype: space-grouped thousands, one decimal ("3 733.4"). */
fun formatMeter(v: Double): String {
    val symbols = DecimalFormatSymbols(Locale.US).apply { groupingSeparator = ' ' }
    return DecimalFormat("#,##0.0", symbols).format(v)
}
