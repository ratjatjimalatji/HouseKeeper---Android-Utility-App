package de.yanneckreiss.mlkittutorial.reports.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import de.yanneckreiss.mlkittutorial.entry.data.local.Entry
import de.yanneckreiss.mlkittutorial.entry.data.local.UtilityType
import de.yanneckreiss.mlkittutorial.entry.domain.repository.IEntryRepository
import de.yanneckreiss.mlkittutorial.export.ReportExporter
import de.yanneckreiss.mlkittutorial.gas.data.GasCylinderRepository
import de.yanneckreiss.mlkittutorial.gas.model.GasCylinder
import de.yanneckreiss.mlkittutorial.gas.model.GasProjection
import de.yanneckreiss.mlkittutorial.reports.domain.model.MonthOption
import de.yanneckreiss.mlkittutorial.reports.domain.model.ReportsUiState
import de.yanneckreiss.mlkittutorial.reports.domain.util.DailyUsageCalculator
import de.yanneckreiss.mlkittutorial.reports.domain.util.GasReportCalculator
import de.yanneckreiss.mlkittutorial.reports.domain.util.PeriodEstimator
import de.yanneckreiss.mlkittutorial.reports.domain.util.PeriodPreset
import de.yanneckreiss.mlkittutorial.reports.domain.util.PeriodRate
import de.yanneckreiss.mlkittutorial.reports.domain.util.PeriodSelection
import de.yanneckreiss.mlkittutorial.reports.domain.util.ReportConfidence
import de.yanneckreiss.mlkittutorial.reports.domain.util.ReportStatsCalculator
import de.yanneckreiss.mlkittutorial.reports.domain.util.RunOutCalculator
import de.yanneckreiss.mlkittutorial.tariff.TariffMath
import de.yanneckreiss.mlkittutorial.tariff.TariffStore
import de.yanneckreiss.mlkittutorial.tariff.Tariffs
import de.yanneckreiss.mlkittutorial.topup.data.TopUp
import de.yanneckreiss.mlkittutorial.topup.data.TopUpRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.Clock
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.todayIn
import javax.inject.Inject

@HiltViewModel
class ReportsViewModel @Inject constructor(
    private val entryRepository: IEntryRepository,
    private val gasRepository: GasCylinderRepository,
    tariffStore: TariffStore,
    topUpRepository: TopUpRepository,
) : ViewModel() {

    private val today = Clock.System.todayIn(TimeZone.currentSystemDefault())

    // Past 6 months list
    val availableMonths: List<MonthOption> = createAvailableMonthsList(today.year, today.monthNumber)

    private val _selectedUtility = MutableStateFlow(UtilityType.ELECTRICITY)
    val selectedUtility: StateFlow<UtilityType> = _selectedUtility.asStateFlow()

    private val _selectedMonth = MutableStateFlow(availableMonths.first())
    val selectedMonth: MonthOption
        get() = _selectedMonth.value

    private val _period = MutableStateFlow<PeriodSelection>(PeriodSelection.Preset(PeriodPreset.Next14))

    /** null until Room's first emission, so the screen shows skeletons instead of "no readings". */
    private val _rawEntries = MutableStateFlow<List<Entry>?>(null)

    private val selection = combine(_selectedUtility, _selectedMonth, _period) { u, m, p -> Triple(u, m, p) }
    private val prices = combine(tariffStore.tariffs, topUpRepository.topUps) { t, tu -> t to tu }

    val uiState: StateFlow<ReportsUiState> = combine(
        selection,
        _rawEntries,
        gasRepository.cylinderHistory,
        prices,
    ) { (utility, month, period), loaded, cylinders, (tariffs, topUps) ->
        buildReportsState(utility, month, loaded, cylinders, period, availableMonths, today, tariffs, topUps)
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

    fun setPeriod(selection: PeriodSelection) {
        _period.value = selection
    }

    companion object {
        private fun createAvailableMonthsList(currentYear: Int, currentMonth: Int): List<MonthOption> {
            val months = mutableListOf<MonthOption>()
            var y = currentYear
            var m = currentMonth

            for (i in 0 until 6) {
                val monthKey = "$y-${m.toString().padStart(2, '0')}"
                months.add(
                    MonthOption(
                        monthKey = monthKey,
                        displayName = "${getFullMonthName(m)} $y",
                        year = y,
                        month = m,
                        isCurrentMonth = i == 0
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

        private fun getFullMonthName(month: Int): String =
            java.time.Month.of(month).getDisplayName(java.time.format.TextStyle.FULL, java.util.Locale.ENGLISH)
    }
}

/** Pure state builder, so the tile values and period figures are unit-tested. */
internal fun buildReportsState(
    utility: UtilityType,
    month: MonthOption,
    loaded: List<Entry>?,
    cylinders: List<GasCylinder>,
    period: PeriodSelection,
    availableMonths: List<MonthOption>,
    today: LocalDate,
    tariffs: Tariffs = Tariffs(),
    topUps: List<TopUp> = emptyList(),
): ReportsUiState {
    val entries = loaded.orEmpty()
    fun readingsFor(u: UtilityType) = entries.filter { it.detectedUtilityType == u }
    fun statsFor(u: UtilityType) =
        ReportStatsCalculator.calculate(readingsFor(u), month.year, month.month, today, month.isCurrentMonth)

    val gas = GasReportCalculator.calculate(cylinders, month.year, month.month, today, month.isCurrentMonth)
    // Month-end (or month) use per tile; null shows "—".
    val tileValues = mapOf(
        UtilityType.ELECTRICITY to statsFor(UtilityType.ELECTRICITY).monthUse,
        UtilityType.WATER to statsFor(UtilityType.WATER).monthUse,
        UtilityType.PROPANE to gas.monthUse,
    )

    val rate: PeriodRate? = if (utility == UtilityType.PROPANE) {
        GasProjection.kgPerDay(cylinders)?.let { kg ->
            val finished = GasReportCalculator.finishedRates(cylinders).size
            PeriodRate(kg, measuredDays = null, cylinders = finished, confidence = GasReportCalculator.confidenceFor(finished))
        }
    } else {
        val readings = readingsFor(utility)
        RunOutCalculator.rateWindow(readings)?.let { w ->
            // Confidence from the readings the rate is built on (same thresholds as the stat grid).
            // A rate always rests on at least two readings, so it's never "not enough data".
            val from = w.until.minus(DatePeriod(days = w.days))
            val used = readings.mapNotNull { runCatching { LocalDate.parse(it.date) }.getOrNull() }
                .filter { it in from..w.until }.toSet().size
            val confidence = ReportStatsCalculator.confidenceFor(used) ?: ReportConfidence.Low
            PeriodRate(w.perDay, measuredDays = w.days, cylinders = null, confidence = confidence, until = w.until)
        }
    }

    val selected = readingsFor(utility)
    return ReportsUiState(
        selectedUtility = utility,
        selectedMonth = month,
        availableMonths = availableMonths,
        isLoading = loaded == null,
        dailyUsage = DailyUsageCalculator.calculate(selected, month.year, month.month, today),
        stats = statsFor(utility),
        gas = gas,
        tileValues = tileValues,
        period = period,
        periodEstimate = PeriodEstimator.estimate(period, today, rate),
        today = today,
        exportRows = ReportExporter.rowsFor(entries, utility, month.year, month.month),
        rate = TariffMath.rateFor(utility, tariffs, topUps, cylinders.firstOrNull { it.isActive }?.sizeKg),
    )
}
