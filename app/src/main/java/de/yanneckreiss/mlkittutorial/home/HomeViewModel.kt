package de.yanneckreiss.mlkittutorial.home

import de.yanneckreiss.mlkittutorial.tariff.Tariffs
import de.yanneckreiss.mlkittutorial.tariff.TariffStore
import de.yanneckreiss.mlkittutorial.tariff.MonthCostCalculator
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import de.yanneckreiss.mlkittutorial.entry.data.local.Entry
import de.yanneckreiss.mlkittutorial.entry.data.local.UtilityType
import de.yanneckreiss.mlkittutorial.entry.domain.repository.IEntryRepository
import de.yanneckreiss.mlkittutorial.gas.data.GasCylinderRepository
import de.yanneckreiss.mlkittutorial.gas.model.GasCylinder
import de.yanneckreiss.mlkittutorial.gas.model.GasProjection
import de.yanneckreiss.mlkittutorial.reports.domain.util.RunOutCalculator
import de.yanneckreiss.mlkittutorial.topup.data.TopUp
import de.yanneckreiss.mlkittutorial.topup.data.TopUpRepository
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
    topUpRepository: TopUpRepository,
    tariffStore: TariffStore,
) : ViewModel() {

    val uiState: StateFlow<HomeUiState> = combine(
        entryRepository.getAllEntries(),
        gasRepository.cylinderHistory,
        topUpRepository.topUps,
        tariffStore.tariffs,
    ) { entries, cylinders, topUps, tariffs ->
        buildHomeState(
            entries = entries,
            cylinders = cylinders,
            topUps = topUps,
            tariffs = tariffs,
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
    topUps: List<TopUp> = emptyList(),
    tariffs: Tariffs = Tariffs(),
): HomeUiState {
    fun Entry.day(): LocalDate? = runCatching { LocalDate.parse(date) }.getOrNull()
    fun Entry.millis(): Long? = timestamp.toLongOrNull()
    fun Entry.sortKey() = (day()?.toEpochDays()?.toLong() ?: 0L) * 100_000_000L + ((millis() ?: 0L) % 86_400_000L)

    fun summary(utility: UtilityType): MeterSummary? {
        val readings = entries.filter { it.detectedUtilityType == utility && it.day() != null }
        val last = readings.maxByOrNull { it.sortKey() } ?: return null
        return MeterSummary(
            utility = utility,
            lastReading = last,
            lastLogged = relativeWhen(last.day()!!, last.millis(), today, nowMillis),
            // Same rate as the Usage screen and the run-out hero: the newest week of readings.
            perDay = RunOutCalculator.rateWindow(readings)?.perDay,
        )
    }

    val electricity = summary(UtilityType.ELECTRICITY)
    val runOut = electricity?.let {
        RunOutCalculator.outlook(entries.filter { e -> e.detectedUtilityType == UtilityType.ELECTRICITY }, today, topUps)
    }

    val active = cylinders.firstOrNull { it.isActive }
    val gas = active?.let { GasSummary(it, GasProjection.project(it, cylinders, today)) }

    // Readings and top-ups together, newest first (prototype activity card).
    val readingItems = entries
        .filter { it.detectedUtilityType != UtilityType.PROPANE && it.day() != null }
        .map { it.sortKey() to ActivityItem(it.detectedUtilityType, it.meterReading, relativeWhen(it.day()!!, it.millis(), today, nowMillis)) }
    val topUpItems = topUps.mapNotNull { t ->
        val day = runCatching { LocalDate.parse(t.date) }.getOrNull() ?: return@mapNotNull null
        val key = day.toEpochDays().toLong() * 100_000_000L + (t.timestamp % 86_400_000L)
        key to ActivityItem(UtilityType.ELECTRICITY, t.unitsKwh, relativeWhen(day, t.timestamp, today, nowMillis), isTopUp = true, amountRand = t.amountRand)
    }
    val recent = (readingItems + topUpItems).sortedByDescending { it.first }.take(3).map { it.second }

    return HomeUiState(
        loading = false,
        electricity = electricity,
        electricityRunOut = runOut,
        water = summary(UtilityType.WATER),
        gas = gas,
        recent = recent,
        today = today,
        monthCost = MonthCostCalculator.calculate(entries, cylinders, tariffs, topUps, today),
    )
}
