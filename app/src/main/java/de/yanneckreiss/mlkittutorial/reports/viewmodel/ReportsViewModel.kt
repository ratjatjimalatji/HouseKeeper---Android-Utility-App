package de.yanneckreiss.mlkittutorial.reports.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import de.yanneckreiss.mlkittutorial.entry.data.local.Entry
import de.yanneckreiss.mlkittutorial.entry.data.local.UtilityType
import de.yanneckreiss.mlkittutorial.entry.domain.repository.IEntryRepository
import de.yanneckreiss.mlkittutorial.gas.data.GasCylinderRepository
import de.yanneckreiss.mlkittutorial.reports.domain.util.DailyUsageCalculator
import de.yanneckreiss.mlkittutorial.reports.domain.util.ReportStatsCalculator
import de.yanneckreiss.mlkittutorial.reports.domain.model.MonthOption
import de.yanneckreiss.mlkittutorial.reports.domain.model.ReportsUiState
import de.yanneckreiss.mlkittutorial.reports.domain.util.TrendsProjectionEngine
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.Clock
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import javax.inject.Inject

@HiltViewModel
class ReportsViewModel @Inject constructor(
    private val entryRepository: IEntryRepository,
    private val gasRepository: GasCylinderRepository,
    private val projectionEngine: TrendsProjectionEngine
) : ViewModel() {

    private val today = Clock.System.todayIn(TimeZone.currentSystemDefault())

    // Past 6 months list
    val availableMonths: List<MonthOption> = createAvailableMonthsList(today.year, today.monthNumber)

    private val _selectedUtility = MutableStateFlow(UtilityType.ELECTRICITY)
    val selectedUtility: StateFlow<UtilityType> = _selectedUtility.asStateFlow()

    private val _selectedMonth = MutableStateFlow(availableMonths.first())
    val selectedMonth: MonthOption
        get() = _selectedMonth.value

    /** null until Room's first emission, so the screen shows skeletons instead of "no readings". */
    private val _rawEntries = MutableStateFlow<List<Entry>?>(null)

    val uiState: StateFlow<ReportsUiState> = combine(
        _selectedUtility,
        _selectedMonth,
        _rawEntries
    ) { utility, month, loaded ->
        val entries = loaded.orEmpty()
        val filteredEntries = entries.filter { entry ->
            entry.detectedUtilityType == utility
        }

        // Generate Graph Points (Logged readings as solid dots, trends between as dotted lines)
        val graphPoints = projectionEngine.generateReportGraphPoints(
            monthOption = month,
            utilityType = utility,
            entries = filteredEntries
        )

        val loggedCount = graphPoints.count { it.isLoggedReading }
        val avgDaily = if (graphPoints.isNotEmpty()) graphPoints.map { it.value }.average() else 0.0
        val peakDaily = if (graphPoints.isNotEmpty()) graphPoints.maxOf { it.value } else 0.0

        ReportsUiState(
            selectedUtility = utility,
            selectedMonth = month,
            availableMonths = availableMonths,
            graphPoints = graphPoints,
            loggedReadingsCount = loggedCount,
            averageDailyUnits = avgDaily,
            peakDayUnits = peakDaily,
            isLoading = loaded == null,
            dailyUsage = DailyUsageCalculator.calculate(filteredEntries, month.year, month.month, today),
            stats = ReportStatsCalculator.calculate(filteredEntries, month.year, month.month, today, month.isCurrentMonth)
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ReportsUiState(isLoading = true)
    )

    init {
        viewModelScope.launch {
            // Only the household's own readings: no sample data, even when the database is empty
            // (progress 8.12), so first run and "not enough data" states stay honest.
            entryRepository.getAllEntries().collect { _rawEntries.value = it }
        }
    }

    fun setUtilityFilter(utilityType: UtilityType) {
        _selectedUtility.value = utilityType
    }

    fun setSelectedMonth(monthOption: MonthOption) {
        _selectedMonth.value = monthOption
    }

    companion object {
        private fun createAvailableMonthsList(currentYear: Int, currentMonth: Int): List<MonthOption> {
            val months = mutableListOf<MonthOption>()
            var y = currentYear
            var m = currentMonth

            for (i in 0 until 6) {
                val isCurrent = (i == 0)
                val monthKey = "$y-${m.toString().padStart(2, '0')}"
                val monthName = getFullMonthName(m)
                months.add(
                    MonthOption(
                        monthKey = monthKey,
                        displayName = "$monthName $y",
                        year = y,
                        month = m,
                        isCurrentMonth = isCurrent
                    )
                )

                m--
                if (m < 1) {
                    m = 12
                    y--
                }
            }
            return months
        }

        private fun getFullMonthName(month: Int): String {
            return when (month) {
                1 -> "January"
                2 -> "February"
                3 -> "March"
                4 -> "April"
                5 -> "May"
                6 -> "June"
                7 -> "July"
                8 -> "August"
                9 -> "September"
                10 -> "October"
                11 -> "November"
                12 -> "December"
                else -> "Month"
            }
        }
    }
}
