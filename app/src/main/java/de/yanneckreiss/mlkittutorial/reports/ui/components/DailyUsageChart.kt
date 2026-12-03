package de.yanneckreiss.mlkittutorial.reports.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import de.yanneckreiss.mlkittutorial.entry.data.local.UtilityType
import de.yanneckreiss.mlkittutorial.reports.domain.model.MonthOption
import de.yanneckreiss.mlkittutorial.reports.domain.util.DailyUsage
import de.yanneckreiss.mlkittutorial.reports.domain.util.DayKind
import de.yanneckreiss.mlkittutorial.ui.components.HkBar
import de.yanneckreiss.mlkittutorial.ui.components.HkBarChartCard
import de.yanneckreiss.mlkittutorial.ui.components.HkBarKind
import java.util.Locale

/** Reports' daily-usage card (prototype `#reports` / `#usageE`): one bar per day of the month. */
@Composable
fun DailyUsageChart(
    usage: DailyUsage,
    utility: UtilityType,
    month: MonthOption,
    modifier: Modifier = Modifier,
    loading: Boolean = false,
    footnote: (@Composable () -> Unit)? = null,
) {
    // Reset the selection when the month or utility changes.
    var selected by rememberSaveable(month.monthKey, utility) { mutableStateOf<Int?>(null) }
    val unit = utility.defaultUnit
    val bars = usage.days.map { HkBar(it.value, it.kind.toBarKind()) }
    val last = usage.days.size

    HkBarChartCard(
        label = "Daily $unit · ${month.shortName()}",
        bars = bars,
        axisLabels = listOf("01", "10", "20", last.toString()),
        description = chartDescription(usage, unit, month),
        modifier = modifier,
        readout = selected?.let { i -> usage.days.getOrNull(i)?.let { dayReadout(it.date, it.value, it.kind) } }
            ?: usage.averagePerDay?.let { "Avg ${fmt(it)}" },
        average = usage.averagePerDay,
        selectedIndex = selected,
        onSelect = { selected = it },
        loading = loading,
        hasData = usage.hasEnoughData,
        footnote = footnote,
    )
}

private fun DayKind.toBarKind() = when (this) {
    DayKind.Anomaly -> HkBarKind.Anomaly
    DayKind.Projected -> HkBarKind.Projected
    else -> HkBarKind.Normal
}

private fun MonthOption.shortName() = displayName.substringBefore(' ').take(3)

internal fun fmt(v: Double): String = String.format(Locale.US, "%.1f", v)

/** "Tue 18 · 16.4", with "est." for projected days. */
internal fun dayReadout(date: kotlinx.datetime.LocalDate, value: Double?, kind: DayKind): String? {
    value ?: return null
    val dow = date.dayOfWeek.name.take(3).lowercase().replaceFirstChar { it.uppercase() }
    val est = if (kind == DayKind.Projected) " est." else ""
    return "$dow ${date.dayOfMonth} · ${fmt(value)}$est"
}

private fun chartDescription(usage: DailyUsage, unit: String, month: MonthOption): String {
    if (!usage.hasEnoughData) return "Daily $unit in ${month.displayName}: not enough readings yet."
    val measured = usage.days.filter { it.kind == DayKind.Normal || it.kind == DayKind.Anomaly }
    val peak = measured.maxByOrNull { it.value ?: 0.0 }
    val unusual = measured.count { it.kind == DayKind.Anomaly }
    return buildString {
        append("Daily $unit in ${month.displayName}. ")
        usage.averagePerDay?.let { append("Average ${fmt(it)} a day. ") }
        peak?.value?.let { append("Highest ${fmt(it)} on ${peak.date.dayOfMonth} ${month.displayName.substringBefore(' ')}. ") }
        if (unusual > 0) append("$unusual unusual ${if (unusual == 1) "day" else "days"}. ")
        append("Tap a bar to see that day.")
    }
}
