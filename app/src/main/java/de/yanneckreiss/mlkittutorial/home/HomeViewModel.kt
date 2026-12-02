package de.yanneckreiss.mlkittutorial.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import de.yanneckreiss.mlkittutorial.entry.data.local.Entry
import de.yanneckreiss.mlkittutorial.entry.data.local.UtilityType
import de.yanneckreiss.mlkittutorial.entry.domain.repository.IEntryRepository
import de.yanneckreiss.mlkittutorial.gas.data.GasCylinderRepository
import de.yanneckreiss.mlkittutorial.gas.model.GasCylinder
import de.yanneckreiss.mlkittutorial.gas.model.GasProjection
import de.yanneckreiss.mlkittutorial.reports.domain.util.DailyUsageCalculator
import de.yanneckreiss.mlkittutorial.reports.domain.util.RunOutCalculator
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.datetime.Clock
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor(
    entryRepository: IEntryRepository,
    gasRepository: GasCylinderRepository,
) : ViewModel() {

    val uiState: StateFlow<HomeUiState> = combine(
        entryRepository.getAllEntries(),
        gasRepository.cylinderHistory,
    ) { entries, cylinders ->
        buildHomeState(
            entries = entries,
            cylinders = cylinders,
            today = Clock.System.todayIn(TimeZone.currentSystemDefault()),
            nowMillis = System.currentTimeMillis(),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())
}

/** Pure so it can be unit-tested. Only real readings and saved cylinders count. */
internal fun buildHomeState(
    entries: List<Entry>,
    cylinders: List<GasCylinder>,
    today: LocalDate,
    nowMillis: Long,
): HomeUiState {
    fun Entry.day(): LocalDate? = runCatching { LocalDate.parse(date) }.getOrNull()
    fun Entry.millis(): Long? = timestamp.toLongOrNull()
    fun Entry.sortKey() = (day()?.toEpochDays()?.toLong() ?: 0L) * 100_000_000L + ((millis() ?: 0L) % 86_400_000L)

    fun summary(utility: UtilityType): MeterSummary? {
        val readings = entries.filter { it.detectedUtilityType == utility && it.day() != null }
        val last = readings.maxByOrNull { it.sortKey() } ?: return null
        val recent = DailyUsageCalculator.intervals(readings).takeLast(3)
        return MeterSummary(
            utility = utility,
            lastReading = last,
            lastLogged = relativeWhen(last.day()!!, last.millis(), today, nowMillis),
            perDay = recent.takeIf { it.isNotEmpty() }?.map { it.rate }?.average(),
        )
    }

    val electricity = summary(UtilityType.ELECTRICITY)
    val runOut = electricity?.let {
        RunOutCalculator.outlook(entries.filter { e -> e.detectedUtilityType == UtilityType.ELECTRICITY }, today)
    }

    val active = cylinders.firstOrNull { it.isActive }
    val gas = active?.let { GasSummary(it, GasProjection.project(it, cylinders, today)) }

    val recent = entries
        .filter { it.detectedUtilityType != UtilityType.PROPANE && it.day() != null }
        .sortedByDescending { it.sortKey() }
        .take(3)
        .map { ActivityItem(it.detectedUtilityType, it.meterReading, relativeWhen(it.day()!!, it.millis(), today, nowMillis)) }

    return HomeUiState(
        loading = false,
        electricity = electricity,
        electricityRunOut = runOut,
        water = summary(UtilityType.WATER),
        gas = gas,
        recent = recent,
        today = today,
    )
}
