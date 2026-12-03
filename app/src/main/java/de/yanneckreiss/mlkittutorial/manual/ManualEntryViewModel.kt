package de.yanneckreiss.mlkittutorial.manual

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import de.yanneckreiss.mlkittutorial.entry.data.local.Entry
import de.yanneckreiss.mlkittutorial.entry.data.local.UtilityType
import de.yanneckreiss.mlkittutorial.entry.domain.repository.IEntryRepository
import de.yanneckreiss.mlkittutorial.reports.domain.util.RunOutCalculator
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.TimeZone
import javax.inject.Inject

data class ManualEntryUiState(
    val utility: UtilityType = UtilityType.ELECTRICITY,
    val loading: Boolean = true,
    /** Readings of [utility] only. */
    val readings: List<Entry> = emptyList(),
    val direction: MeterDirection = MeterDirection.Unknown,
    val perDay: Double? = null,
)

/** Type a reading (progress 2.7, prototype `#manual`). */
@HiltViewModel
class ManualEntryViewModel @Inject constructor(
    private val repository: IEntryRepository,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    /** Prefill from the scanner ("Type the reading"); empty otherwise. */
    val prefill: String = savedStateHandle.get<String>(ARG_PREFILL).orEmpty()

    private val utility = MutableStateFlow(
        savedStateHandle.get<String>(ARG_UTILITY)
            ?.let { name -> ManualUtilities.firstOrNull { it.name == name } }
            ?: UtilityType.ELECTRICITY,
    )

    val uiState: StateFlow<ManualEntryUiState> = combine(repository.getAllEntries(), utility) { entries, u ->
        val readings = entries.filter { it.detectedUtilityType == u }
        ManualEntryUiState(
            utility = u,
            loading = false,
            readings = readings,
            direction = meterDirection(u, readings),
            perDay = RunOutCalculator.rateWindow(readings)?.perDay,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ManualEntryUiState(utility = utility.value))

    private val _saving = MutableStateFlow(false)
    val saving: StateFlow<Boolean> = _saving.asStateFlow()

    private val _saveFailed = MutableStateFlow(false)
    val saveFailed: StateFlow<Boolean> = _saveFailed.asStateFlow()

    fun selectUtility(u: UtilityType) {
        utility.value = u
    }

    /** Saves the reading taken at [atMillis] and hands back its id (for UNDO). */
    fun save(value: Double, atMillis: Long, zone: TimeZone, onSaved: (id: Int, utility: UtilityType, value: Double) -> Unit) {
        if (_saving.value) return
        _saving.value = true
        _saveFailed.value = false
        val u = uiState.value.utility
        val previous = previousReading(uiState.value.readings, atMillis, zone)
        viewModelScope.launch {
            try {
                val id = repository.insertSingle(manualEntry(u, value, atMillis, zone, previous)).toInt()
                onSaved(id, u, value)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _saveFailed.value = true
            } finally {
                _saving.value = false
            }
        }
    }

    companion object {
        const val ARG_UTILITY = "utility"
        const val ARG_PREFILL = "prefill"
    }
}
