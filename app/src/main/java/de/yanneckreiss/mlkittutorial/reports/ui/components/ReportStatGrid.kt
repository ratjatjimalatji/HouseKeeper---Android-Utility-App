package de.yanneckreiss.mlkittutorial.reports.ui.components

import de.yanneckreiss.mlkittutorial.tariff.measuredUse
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import de.yanneckreiss.mlkittutorial.entry.data.local.UtilityType
import de.yanneckreiss.mlkittutorial.reports.domain.model.MonthOption
import de.yanneckreiss.mlkittutorial.reports.domain.util.DailyUsage
import de.yanneckreiss.mlkittutorial.reports.domain.util.GasReport
import de.yanneckreiss.mlkittutorial.reports.domain.util.ReportConfidence
import de.yanneckreiss.mlkittutorial.reports.domain.util.ReportStats
import de.yanneckreiss.mlkittutorial.reports.domain.util.ReportStatsCalculator
import de.yanneckreiss.mlkittutorial.tariff.UnitRate
import de.yanneckreiss.mlkittutorial.tariff.formatRand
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
    rate: UnitRate? = null,
    daily: DailyUsage? = null,
    onTariff: (() -> Unit)? = null,
) {
    HkStatGrid(reportStatCells(stats, utility, month, rate, daily?.let(::measuredUse), onTariff), modifier, loading)
}

@Composable
fun GasReportStatGrid(
    gas: GasReport,
    month: MonthOption,
    modifier: Modifier = Modifier,
    loading: Boolean = false,
    rate: UnitRate? = null,
    onTariff: (() -> Unit)? = null,
) {
    HkStatGrid(gasStatCells(gas, month, rate, measuredUse(gas.daily), onTariff), modifier, loading)
}

/**
 * Month-end cost (prototype: "R1 080 · R642 so far"; past months "Month cost · At R2.89 / kWh").
 * Without a tariff the cell says "Set a tariff" and opens the Tariffs sheet.
 */
internal fun costCell(use: Double?, soFarUse: Double?, month: MonthOption, rate: UnitRate?, onTariff: (() -> Unit)?): HkStat {
    val label = if (month.isCurrentMonth) "Month-end cost" else "Month cost"
    rate ?: return HkStat(label, null, footer = if (onTariff != null) HkStatFooter.Link("Set a tariff") else HkStatFooter.Note("Set a tariff"), onClick = onTariff)
    val footer = if (month.isCurrentMonth && soFarUse != null) HkStatFooter.Note("${formatRand(soFarUse * rate.perUnit)} so far") else HkStatFooter.Note(rate.note)
    return HkStat(label, use?.let { formatRand(it * rate.perUnit) }, footer = footer, onClick = onTariff)
}

/** Pure mapping from [ReportStats] to grid cells, so the copy is unit-tested. */
internal fun reportStatCells(
    stats: ReportStats,
    utility: UtilityType,
    month: MonthOption,
    rate: UnitRate? = null,
    soFarUse: Double? = null,
    onTariff: (() -> Unit)? = null,
): List<HkStat> {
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

    val cost = costCell(stats.monthUse, soFarUse, month, rate, onTariff)

    val based = HkStat(
        label = "Based on",
        value = stats.readingsInMonth.toString(),
        unit = if (stats.readingsInMonth == 1) "reading" else "readings",
        // With a tariff the prototype shows the rate here; otherwise when the last reading was.
        footer = HkStatFooter.Note(
            rate?.label
                ?: stats.lastReading?.let { "Last: ${it.dayOfMonth} ${Month.of(it.monthNumber).getDisplayName(TextStyle.SHORT, Locale.ENGLISH)}" }
                ?: "None in ${month.displayName.substringBefore(' ')}",
        ),
    )
    return listOf(first, use, cost, based)
}

/**
 * Gas cells (prototype `#reports` › Gas): estimated from cylinder swaps, so "Based on" counts
 * finished cylinders and there's no "vs last month" until swaps are frequent enough to compare.
 */
internal fun gasStatCells(
    gas: GasReport,
    month: MonthOption,
    rate: UnitRate? = null,
    soFarUse: Double? = null,
    onTariff: (() -> Unit)? = null,
): List<HkStat> {
    val confidence = HkStatFooter.Confidence(gas.confidence?.toHk())
    val first = if (month.isCurrentMonth) {
        HkStat("Next 7 days", gas.next7Days?.let(::formatAmount), "kg", confidence)
    } else {
        HkStat("Per day", gas.perDay?.let { String.format(Locale.US, "%.2f", it) }, "kg", confidence)
    }
    val use = HkStat(
        label = if (month.isCurrentMonth) "Month-end use" else "Month use",
        value = gas.monthUse?.let(::formatAmount),
        unit = "kg",
        footer = HkStatFooter.Note(
            when {
                gas.finishedCylinders == 0 -> "Needs a used-up cylinder"
                gas.monthUse == null -> "No cylinder in use"
                else -> "At ${String.format(Locale.US, "%.2f", gas.kgPerDay)} kg/day"
            },
        ),
    )
    val cost = costCell(gas.monthUse, soFarUse, month, rate, onTariff)
    val based = HkStat(
        label = "Based on",
        value = gas.finishedCylinders.toString(),
        unit = if (gas.finishedCylinders == 1) "swap" else "swaps",
        footer = HkStatFooter.Note(rate?.label ?: "Used-up cylinders"),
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
