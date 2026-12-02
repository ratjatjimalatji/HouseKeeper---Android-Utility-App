package de.yanneckreiss.mlkittutorial.topup

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import de.yanneckreiss.mlkittutorial.entry.data.local.UtilityType
import de.yanneckreiss.mlkittutorial.entry.domain.repository.IEntryRepository
import de.yanneckreiss.mlkittutorial.reports.domain.util.RunOutCalculator
import de.yanneckreiss.mlkittutorial.reports.domain.util.RunOutOutlook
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
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import javax.inject.Inject

data class TopUpContext(
    val loading: Boolean = true,
    /** Run-out before this top-up; null when there's no estimate. */
    val outlook: RunOutOutlook? = null,
    val lastTopUp: String? = null,
)

/** Log a top-up (progress 2.9, prototype `#topup`). */
@HiltViewModel
class TopUpViewModel @Inject constructor(
    entryRepository: IEntryRepository,
    private val topUpRepository: TopUpRepository,
) : ViewModel() {

    val context: StateFlow<TopUpContext> = combine(entryRepository.getAllEntries(), topUpRepository.topUps) { entries, topUps ->
        val zone = TimeZone.currentSystemDefault()
        val today = Clock.System.todayIn(zone)
        TopUpContext(
            loading = false,
            outlook = RunOutCalculator.outlook(entries.filter { it.detectedUtilityType == UtilityType.ELECTRICITY }, today, topUps),
            lastTopUp = lastTopUpText(topUps.maxByOrNull { it.timestamp }, today, System.currentTimeMillis()),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TopUpContext())

    private val _saving = MutableStateFlow(false)
    val saving: StateFlow<Boolean> = _saving.asStateFlow()

    /** Saves and hands back the stored top-up (with its id, for UNDO). Ignores taps while saving. */
    fun save(units: Double, amount: Double?, onSaved: (TopUp) -> Unit) {
        if (_saving.value) return
        _saving.value = true
        viewModelScope.launch {
            try {
                val now = System.currentTimeMillis()
                val topUp = TopUp(
                    timestamp = now,
                    date = Clock.System.todayIn(TimeZone.currentSystemDefault()).toString(),
                    unitsKwh = units,
                    amountRand = amount,
                )
                val id = topUpRepository.add(topUp)
                onSaved(topUp.copy(id = id))
            } finally {
                _saving.value = false
            }
        }
    }
}

/** App-wide UNDO for a top-up saved on a screen that has already closed. */
@HiltViewModel
class TopUpUndoViewModel @Inject constructor(private val topUpRepository: TopUpRepository) : ViewModel() {
    fun undo(id: Int) {
        viewModelScope.launch { topUpRepository.delete(id) }
    }
}
