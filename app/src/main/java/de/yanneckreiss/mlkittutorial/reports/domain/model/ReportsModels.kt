package de.yanneckreiss.mlkittutorial.reports.domain.model

import de.yanneckreiss.mlkittutorial.entry.data.local.UtilityType
import de.yanneckreiss.mlkittutorial.reports.domain.util.DailyUsage
import de.yanneckreiss.mlkittutorial.reports.domain.util.ReportStats
import kotlinx.datetime.LocalDate

data class MonthOption(
    val monthKey: String, // e.g. "2026-10"
    val displayName: String, // e.g. "October 2026"
    val year: Int,
    val month: Int,
    val isCurrentMonth: Boolean = false
)

data class ReportGraphPoint(
    val date: LocalDate,
    val dayLabel: String,
    val value: Double, // Units consumed
    val meterReading: Double? = null,
    val isLoggedReading: Boolean = false, // True if user manually logged a reading on this exact date
    val isProjected: Boolean = false, // True for future days in the month
    val weatherImpactScore: Double = 0.0,
    val notes: String = ""
)

data class ReportsUiState(
    val selectedUtility: UtilityType = UtilityType.PROPANE,
    val selectedMonth: MonthOption = MonthOption("2026-10", "October 2026", 2026, 10, true),
    val availableMonths: List<MonthOption> = emptyList(),
    val graphPoints: List<ReportGraphPoint> = emptyList(),
    val loggedReadingsCount: Int = 0,
    val averageDailyUnits: Double = 0.0,
    val peakDayUnits: Double = 0.0,
    val isLoading: Boolean = false,
    /** One honest value per day for the bar chart (no invented days). */
    val dailyUsage: DailyUsage = DailyUsage(emptyList(), null),
    /** Stat grid figures; null estimates mean "not enough data". */
    val stats: ReportStats = ReportStats(0, null, null, null, null, false, null, null)
)
