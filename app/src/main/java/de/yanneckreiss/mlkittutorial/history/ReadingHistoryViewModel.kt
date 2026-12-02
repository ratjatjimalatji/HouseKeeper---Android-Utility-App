package de.yanneckreiss.mlkittutorial.history

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import de.yanneckreiss.mlkittutorial.entry.data.local.Entry
import de.yanneckreiss.mlkittutorial.entry.data.local.UtilityType
import de.yanneckreiss.mlkittutorial.entry.domain.repository.IEntryRepository
import de.yanneckreiss.mlkittutorial.export.UtilityExportManager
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

/** Reading history (progress 2.10, prototype `#history`). */
@HiltViewModel
class ReadingHistoryViewModel @Inject constructor(
    private val repository: IEntryRepository,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val _utility = MutableStateFlow(
        savedStateHandle.get<String>(ARG_UTILITY)
            ?.let { name -> HistoryUtilities.firstOrNull { it.name == name } }
            ?: UtilityType.ELECTRICITY,
    )

    private var latestEntries: List<Entry> = emptyList()

    /** Row id being deleted; the dialog stays locked until Room confirms. */
    private val _deleting = MutableStateFlow<Int?>(null)
    val deleting: StateFlow<Int?> = _deleting.asStateFlow()

    val uiState: StateFlow<ReadingHistoryUiState> = combine(repository.getAllEntries(), _utility) { entries, utility ->
        latestEntries = entries
        val zone = TimeZone.currentSystemDefault()
        ReadingHistoryUiState(
            loading = false,
            utility = utility,
            rows = buildHistoryRows(entries, utility, Clock.System.todayIn(zone), zone),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ReadingHistoryUiState(utility = _utility.value))

    fun selectUtility(utility: UtilityType) {
        _utility.value = utility
    }

    /** Deletes for good (the prototype confirms first: it can't be undone). [onDone] closes the dialog. */
    fun delete(id: Int, onDone: () -> Unit) {
        if (_deleting.value != null) return
        _deleting.value = id
        viewModelScope.launch {
            try {
                repository.deleteById(id)
            } finally {
                _deleting.value = null
                onDone()
            }
        }
    }

    /** Shares this utility's readings as CSV (the existing exporter; the export sheet is 4.7). */
    fun export(context: Context) {
        val utility = _utility.value
        UtilityExportManager.exportToCsvAndShare(context, latestEntries.filter { it.detectedUtilityType == utility })
    }

    companion object {
        const val ARG_UTILITY = "utility"
    }
}
