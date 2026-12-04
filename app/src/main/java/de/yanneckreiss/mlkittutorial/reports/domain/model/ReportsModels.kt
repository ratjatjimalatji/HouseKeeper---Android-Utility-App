package de.yanneckreiss.mlkittutorial.reports.domain.model

import de.yanneckreiss.mlkittutorial.entry.data.local.UtilityType
import de.yanneckreiss.mlkittutorial.export.ExportRow
import de.yanneckreiss.mlkittutorial.export.ReportExport
import de.yanneckreiss.mlkittutorial.reports.domain.util.DailyUsage
import de.yanneckreiss.mlkittutorial.reports.domain.util.GasReport
import de.yanneckreiss.mlkittutorial.reports.domain.util.PeriodEstimate
import de.yanneckreiss.mlkittutorial.reports.domain.util.PeriodPreset
import de.yanneckreiss.mlkittutorial.reports.domain.util.PeriodSelection
import de.yanneckreiss.mlkittutorial.reports.domain.util.ReportStats
import de.yanneckreiss.mlkittutorial.tariff.UnitRate
import kotlinx.datetime.LocalDate

data class MonthOption(
    val monthKey: String, // e.g. "2026-10"
    val displayName: String, // e.g. "October 2026"
    val year: Int,
    val month: Int,
    val isCurrentMonth: Boolean = false
)

data class ReportsUiState(
    val selectedUtility: UtilityType = UtilityType.ELECTRICITY,
    val selectedMonth: MonthOption = MonthOption("2026-10", "October 2026", 2026, 10, true),
    val availableMonths: List<MonthOption> = emptyList(),
    val isLoading: Boolean = false,
    /** One honest value per day for the bar chart (no invented days). */
    val dailyUsage: DailyUsage = DailyUsage(emptyList(), null),
    /** Stat grid figures for electricity / water; null estimates mean "not enough data". */
    val stats: ReportStats = ReportStats(0, null, null, null, null, false, null, null),
    /** Stat grid figures for gas, from cylinder swaps. */
    val gas: GasReport = GasReport(0, null, null, null, null, null, false),
    /** Month-end (current month) or month use per utility tile; null shows "—". */
    val tileValues: Map<UtilityType, Double?> = emptyMap(),
    val period: PeriodSelection = PeriodSelection.Preset(PeriodPreset.Next14),
    val periodEstimate: PeriodEstimate? = null,
    val today: LocalDate = LocalDate(2026, 1, 1),
    /** Readings of the selected utility in the selected month, for the export sheet. */
    val exportRows: List<ExportRow> = emptyList(),
    /** Tariff for the selected utility, or null ("Set a tariff"). */
    val rate: UnitRate? = null,
) {
    /** What the export sheet shares: the selected utility and month. */
    val export: ReportExport
        get() = ReportExport(
            utility = selectedUtility,
            period = selectedMonth.displayName,
            rows = exportRows,
            monthUse = stats.monthUse,
            monthUseIsEstimate = stats.monthUseIsEstimate,
            averagePerDay = stats.averagePerDay,
            daily = dailyUsage,
        )
}
