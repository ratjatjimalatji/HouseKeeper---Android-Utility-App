package de.yanneckreiss.mlkittutorial.tariff

import de.yanneckreiss.mlkittutorial.entry.data.local.Entry
import de.yanneckreiss.mlkittutorial.entry.data.local.UtilityType
import de.yanneckreiss.mlkittutorial.gas.model.GasCylinder
import de.yanneckreiss.mlkittutorial.reports.domain.util.DailyUsage
import de.yanneckreiss.mlkittutorial.reports.domain.util.DailyUsageCalculator
import de.yanneckreiss.mlkittutorial.reports.domain.util.DayKind
import de.yanneckreiss.mlkittutorial.reports.domain.util.GasReportCalculator
import de.yanneckreiss.mlkittutorial.reports.domain.util.ReportStatsCalculator
import de.yanneckreiss.mlkittutorial.topup.data.TopUp
import kotlinx.datetime.LocalDate
import java.time.Month
import java.time.format.TextStyle
import java.util.Locale

/** Use on measured days only (no projected days): what "so far" costs. */
fun measuredUse(d: DailyUsage): Double? = d.days
    .filter { it.kind == DayKind.Normal || it.kind == DayKind.Anomaly }
    .mapNotNull { it.value }
    .takeIf { it.isNotEmpty() }
    ?.sum()

/**
 * Home's month cost row (prototype: "November · Month-end est. R1 080 · R642 +4% vs Oct"):
 * every utility with a tariff and enough data, added up.
 */
data class MonthCost(
    val monthName: String,
    val monthEnd: Double,
    val soFar: Double?,
    /** % change against last month's cost for the same utilities; null when last month can't be priced. */
    val changeVsPrevious: Double?,
    val previousMonthShort: String,
)

object MonthCostCalculator {
    fun calculate(
        entries: List<Entry>,
        cylinders: List<GasCylinder>,
        tariffs: Tariffs,
        topUps: List<TopUp>,
        today: LocalDate,
    ): MonthCost? {
        val y = today.year
        val m = today.monthNumber
        val py = if (m == 1) y - 1 else y
        val pm = if (m == 1) 12 else m - 1
        val activeSize = cylinders.firstOrNull { it.isActive }?.sizeKg

        // (month-end use, so-far use, last month's use) per utility, in its default unit.
        fun uses(u: UtilityType): Triple<Double?, Double?, Double?> = if (u == UtilityType.PROPANE) {
            val now = GasReportCalculator.calculate(cylinders, y, m, today, true)
            val prev = GasReportCalculator.calculate(cylinders, py, pm, today, false)
            // Only a month a cylinder covered day by day compares fairly ("+2900%" otherwise).
            val prevComplete = prev.daily.days.isNotEmpty() && prev.daily.measuredDays == prev.daily.days.size
            Triple(now.monthUse, measuredUse(now.daily), prev.monthUse?.takeIf { prevComplete })
        } else {
            val readings = entries.filter { it.detectedUtilityType == u }
            val now = ReportStatsCalculator.calculate(readings, y, m, today, true)
            val prev = ReportStatsCalculator.calculate(readings, py, pm, today, false)
            // Same rule as Reports' "vs last month": both months need enough readings.
            Triple(now.monthUse, measuredUse(DailyUsageCalculator.calculate(readings, y, m, today)), prev.monthUse?.takeIf { now.changeVsPrevious != null })
        }

        var monthEnd = 0.0
        var soFar = 0.0
        var anySoFar = false
        var priced = 0
        var nowForChange = 0.0
        var prevForChange = 0.0
        var changeOk = true
        for (u in listOf(UtilityType.ELECTRICITY, UtilityType.WATER, UtilityType.PROPANE)) {
            val rate = TariffMath.rateFor(u, tariffs, topUps, activeSize)?.perUnit ?: continue
            val (end, sf, prev) = uses(u)
            if (end == null) continue
            priced++
            monthEnd += end * rate
            if (sf != null) { soFar += sf * rate; anySoFar = true }
            if (prev != null && prev > 0) { nowForChange += end * rate; prevForChange += prev * rate } else changeOk = false
        }
        if (priced == 0) return null
        fun name(month: Int, style: TextStyle) = Month.of(month).getDisplayName(style, Locale.ENGLISH)
        return MonthCost(
            monthName = name(m, TextStyle.FULL),
            monthEnd = monthEnd,
            soFar = soFar.takeIf { anySoFar },
            changeVsPrevious = if (changeOk && prevForChange > 0) (nowForChange - prevForChange) / prevForChange * 100 else null,
            previousMonthShort = name(pm, TextStyle.SHORT),
        )
    }
}
