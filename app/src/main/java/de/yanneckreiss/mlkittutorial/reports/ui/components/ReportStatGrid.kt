package de.yanneckreiss.mlkittutorial.reports.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import de.yanneckreiss.mlkittutorial.entry.data.local.UtilityType
import de.yanneckreiss.mlkittutorial.reports.domain.model.MonthOption
import de.yanneckreiss.mlkittutorial.reports.domain.util.ReportConfidence
import de.yanneckreiss.mlkittutorial.reports.domain.util.ReportStats
import de.yanneckreiss.mlkittutorial.reports.domain.util.ReportStatsCalculator
import de.yanneckreiss.mlkittutorial.ui.components.HkConfidence
import de.yanneckreiss.mlkittutorial.ui.components.HkDeltaDirection
import de.yanneckreiss.mlkittutorial.ui.components.HkStat
import de.yanneckreiss.mlkittutorial.ui.components.HkStatFooter
import de.yanneckreiss.mlkittutorial.ui.components.HkStatGrid
import java.time.Month
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/** Reports' stat grid (prototype `#reports`): every cell honest, "—" when there isn't enough data. */
@Composable
fun ReportStatGrid(
    stats: ReportStats,
    utility: UtilityType,
    month: MonthOption,
    modifier: Modifier = Modifier,
    loading: Boolean = false,
) {
    HkStatGrid(reportStatCells(stats, utility, month), modifier, loading)
}

/** Pure mapping from [ReportStats] to grid cells, so the copy is unit-tested. */
internal fun reportStatCells(stats: ReportStats, utility: UtilityType, month: MonthOption): List<HkStat> {
    val unit = utility.defaultUnit
    val prevShort = Month.of(if (month.month == 1) 12 else month.month - 1).getDisplayName(TextStyle.SHORT, Locale.ENGLISH)
    val needs = ReportStatsCalculator.MIN_READINGS - stats.readingsInMonth
    val needsNote = HkStatFooter.Note(
        if (stats.readingsInMonth == 0) "Needs ${ReportStatsCalculator.MIN_READINGS} readings"
        else "Needs ${needs.coerceAtLeast(1)} more reading${if (needs == 1) "" else "s"}",
    )

    val first = if (month.isCurrentMonth) {
        HkStat("Next 7 days", stats.next7Days?.let(::formatAmount), unit, HkStatFooter.Confidence(stats.confidence?.toHk(), stats.readingsInMonth.takeIf { it > 0 }))
    } else {
        HkStat("Per day", stats.averagePerDay?.let(::formatAmount), unit, HkStatFooter.Confidence(stats.confidence?.toHk(), stats.readingsInMonth.takeIf { it > 0 }))
    }

    val useLabel = if (month.isCurrentMonth) "Month-end use" else "Month use"
    val use = HkStat(
        label = useLabel,
        value = stats.monthUse?.let(::formatAmount),
        unit = unit,
        footer = when {
            stats.monthUse == null -> needsNote
            stats.changeVsPrevious != null -> changeFooter(stats.changeVsPrevious, prevShort)
            else -> HkStatFooter.Note("No $prevShort data to compare")
        },
    )

    // There's no tariff in the app yet (meter setup, spec §5), so cost can't be estimated honestly.
    val cost = HkStat("Month-end cost", null, footer = HkStatFooter.Note("Set a tariff"))

    val based = HkStat(
        label = "Based on",
        value = stats.readingsInMonth.toString(),
        unit = if (stats.readingsInMonth == 1) "reading" else "readings",
        footer = HkStatFooter.Note(
            stats.lastReading?.let { "Last: ${it.dayOfMonth} ${Month.of(it.monthNumber).getDisplayName(TextStyle.SHORT, Locale.ENGLISH)}" }
                ?: "None in ${month.displayName.substringBefore(' ')}",
        ),
    )
    return listOf(first, use, cost, based)
}

internal fun changeFooter(percent: Double, prevShort: String): HkStatFooter.Delta {
    val rounded = abs(percent).roundToInt()
    return when {
        rounded == 0 -> HkStatFooter.Delta("Same as $prevShort", HkDeltaDirection.Flat)
        percent > 0 -> HkStatFooter.Delta("$rounded% vs $prevShort", HkDeltaDirection.Up)
        else -> HkStatFooter.Delta("$rounded% vs $prevShort", HkDeltaDirection.Down)
    }
}

/** 87.5 under 100, 386 from 100 up (as in the prototype). */
internal fun formatAmount(v: Double): String =
    if (abs(v) >= 100) v.roundToInt().toString() else String.format(Locale.US, "%.1f", v)

private fun ReportConfidence.toHk() = when (this) {
    ReportConfidence.Low -> HkConfidence.Low
    ReportConfidence.Medium -> HkConfidence.Medium
    ReportConfidence.High -> HkConfidence.High
}
