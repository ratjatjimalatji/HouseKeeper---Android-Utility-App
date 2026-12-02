package de.yanneckreiss.mlkittutorial.usage

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import de.yanneckreiss.mlkittutorial.entry.data.local.UtilityType
import de.yanneckreiss.mlkittutorial.entry.domain.repository.IEntryRepository
import de.yanneckreiss.mlkittutorial.topup.data.TopUpRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.datetime.Clock
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import javax.inject.Inject

/** Usage detail for one utility; the `utility` nav argument is a [UtilityType] name. */
@HiltViewModel
class UsageViewModel @Inject constructor(
    entryRepository: IEntryRepository,
    topUpRepository: TopUpRepository,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    val utility: UtilityType = savedStateHandle.get<String>(ARG_UTILITY)
        ?.let { name -> UtilityType.values().firstOrNull { it.name == name } }
        ?: UtilityType.ELECTRICITY

    val uiState: StateFlow<UsageUiState> = combine(entryRepository.getAllEntries(), topUpRepository.topUps) { entries, topUps ->
            buildUsageState(
                entries = entries,
                topUps = topUps,
                utility = utility,
                today = Clock.System.todayIn(TimeZone.currentSystemDefault()),
                nowMillis = System.currentTimeMillis(),
            )
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UsageUiState(utility = utility))

    companion object {
        const val ARG_UTILITY = "utility"
    }
}
