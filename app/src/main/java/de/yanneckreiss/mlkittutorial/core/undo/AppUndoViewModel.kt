package de.yanneckreiss.mlkittutorial.core.undo

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import de.yanneckreiss.mlkittutorial.entry.domain.repository.IEntryRepository
import de.yanneckreiss.mlkittutorial.topup.data.TopUpRepository
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * UNDO for saves made on screens that close on success (top-up, typed reading). Scoped to the
 * activity, so it outlives the screen the snackbar came from.
 */
@HiltViewModel
class AppUndoViewModel @Inject constructor(
    private val entries: IEntryRepository,
    private val topUps: TopUpRepository,
) : ViewModel() {
    fun undoReading(id: Int) {
        viewModelScope.launch { entries.deleteById(id) }
    }

    fun undoTopUp(id: Int) {
        viewModelScope.launch { topUps.delete(id) }
    }
}
